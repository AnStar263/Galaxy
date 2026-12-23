package galaxy.spacecraft.system;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.serialization.*;
import galaxy.content.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.entities.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.storage.*;

import java.io.*;

/**
 * Persistent global spacecraft fleet ledger, mission simulation, reentry ablation,
 * rescue missions, and planet colonization gatekeeper (3.B).
 */
public class SpacecraftFleetSystem{
    private static final String SETTINGS_KEY = "galaxy-spacecraft-fleet-v1";

    private static final Seq<SpacecraftInstance> fleet = new Seq<>();
    private static final ObjectMap<String, PadStationRecord> padStations = new ObjectMap<>();
    private static final ObjectSet<String> landedPlanets = new ObjectSet<>();
    private static String pendingColonizeShipId = "";
    private static String playerPlanetName = "";
    private static String playerAboardShipId = "";
    private static float lastRemoteWarnTime = -999f;
    private static String lastNotice = "";
    private static int nextIdSeq = 1;
    private static float shuttleSimAccum = 0f;

    public enum ShuttleReadiness{
        READY,
        DISABLED,
        INVALID_ROUTE,
        WAIT_DEST_MISSING,
        WAIT_DEST_BUSY,
        WAIT_FUEL_OR_DESIGN,
        WAIT_CARGO
    }

    private static boolean initialized = false;
    private static boolean dirty = false;
    private static float saveCooldown = 0f;

    public static void init(){
        if(initialized) return;
        initialized = true;

        load();

        Events.on(WorldLoadEvent.class, e -> {
            // Colonization disembark MUST run before the remote oversight check
            handleWorldLoadColonize();
            handleWorldLoadPlayerPresence();
        });
        Events.on(UnitControlEvent.class, e -> {
            if(e.player == Vars.player && isRemoteOversightActive()){
                suppressPlayerMechForRemoteOversight();
                if(!Vars.headless && Time.time - lastRemoteWarnTime > 180f){
                    lastRemoteWarnTime = Time.time;
                    notifyPlayer(trFmt("galaxy.space.remote.no-control",
                        "Remote Oversight Mode: Your mech is not on this planet. Board a spacecraft to travel here."));
                }
            }
        });
        Events.on(SaveWriteEvent.class, e -> flushIfDirty());
        Events.on(StateChangeEvent.class, e -> flushIfDirty());

        Events.run(Trigger.update, () -> {
            if(isRemoteOversightActive()){
                suppressPlayerMechForRemoteOversight();
            }
            if(isCampaignActive() && Vars.state != null && !Vars.state.isPaused()){
                updateFlights(Time.delta / 60f);
            }
            if(dirty){
                saveCooldown -= Time.delta;
                if(saveCooldown <= 0f){
                    save();
                }
            }
        });
    }

    /** True only when actively inside a real Campaign sector map (never Space Scene, Custom, Sandbox, or Editor). */
    public static boolean isInCampaignSector(){
        return Vars.state != null && Vars.state.isGame()
            && Vars.state.isCampaign()
            && !SpacecraftSpaceSceneSystem.isInSpaceScene()
            && Vars.state.getPlanet() != null;
    }

    /** Ensures the player's physical mech location is initialized on first campaign load without moving an already-placed mech. */
    public static void ensurePlayerPlanetInitialized(@Nullable Planet fallbackPlanet){
        validatePlayerPresenceIntegrity();
        if(playerAboardShipId.isEmpty() && playerPlanetName.isEmpty()){
            Planet safe = (fallbackPlanet != null && fallbackPlanet != GalaxyPlanets.legacyArchive) ? fallbackPlanet : Planets.serpulo;
            playerPlanetName = safe.name;
            markDirty();
        }
    }

    public static String getPlayerLocationPlanetName(){
        validatePlayerPresenceIntegrity();
        return playerPlanetName;
    }

    public static @Nullable Planet getPlayerLocationPlanet(){
        validatePlayerPresenceIntegrity();
        if(!playerAboardShipId.isEmpty() || playerPlanetName.isEmpty()) return null;
        return Vars.content != null ? Vars.content.planet(playerPlanetName) : null;
    }

    public static @Nullable SpacecraftInstance getPlayerAboardShip(){
        validatePlayerPresenceIntegrity();
        return playerAboardShipId.isEmpty() ? null : getById(playerAboardShipId);
    }

    public static boolean isPlayerAboardAnyShip(){
        return getPlayerAboardShip() != null;
    }

    public static boolean isRemoteOversightOnPlanet(@Nullable Planet planet){
        if(planet == null || planet == GalaxyPlanets.legacyArchive) return false;
        validatePlayerPresenceIntegrity();
        if(!playerAboardShipId.isEmpty()) return true;
        if(playerPlanetName.isEmpty()) return false;
        return !planet.name.equals(playerPlanetName);
    }

    public static boolean isRemoteOversightActive(){
        return isInCampaignSector() && isRemoteOversightOnPlanet(Vars.state.getPlanet());
    }

    public static boolean canBoardOnCurrentPlanet(){
        if(!isInCampaignSector()) return false;
        Planet cur = Vars.state.getPlanet();
        if(cur == GalaxyPlanets.legacyArchive) return false;
        ensurePlayerPlanetInitialized(cur);
        return !isRemoteOversightOnPlanet(cur);
    }

    /** Moves the player's physical mech directly to the target planet (used by Dev Tools and safe resets). */
    public static void setPlayerPlanet(@Nullable Planet planet){
        playerAboardShipId = "";
        for(SpacecraftInstance s : fleet){
            s.carriesPlayer = false;
        }
        playerPlanetName = planet != null ? planet.name : Planets.serpulo.name;
        save();
        if(isInCampaignSector() && Vars.state.getPlanet() == planet && Vars.player != null && Vars.player.dead()){
            Vars.player.checkSpawn();
        }
    }

    public static String planetDisplayName(@Nullable Planet p){
        if(p == null) return "Planet";
        return p.localizedName != null && !p.localizedName.isEmpty() ? p.localizedName : p.name;
    }

    private static void validatePlayerPresenceIntegrity(){
        if(!playerAboardShipId.isEmpty() && getById(playerAboardShipId) == null){
            playerAboardShipId = "";
            if(playerPlanetName.isEmpty()){
                playerPlanetName = Planets.serpulo.name;
            }
        }
        if(playerAboardShipId.isEmpty()){
            for(SpacecraftInstance s : fleet){
                if(s != null && s.carriesPlayer){
                    playerAboardShipId = s.id;
                    playerPlanetName = "";
                    break;
                }
            }
        }
    }

    private static void handleWorldLoadPlayerPresence(){
        if(!isInCampaignSector()) return;
        Planet cur = Vars.state.getPlanet();
        ensurePlayerPlanetInitialized(cur);
        if(!isRemoteOversightOnPlanet(cur)) return;

        suppressPlayerMechForRemoteOversight();
        centerCameraOnCoreOrMap();

        if(!Vars.headless && Core.app != null){
            Core.app.post(() -> {
                if(!isRemoteOversightActive()) return;
                suppressPlayerMechForRemoteOversight();
                centerCameraOnCoreOrMap();
            });
        }

        SpacecraftInstance aboard = getPlayerAboardShip();
        if(aboard != null){
            notifyPlayer(trFmt("galaxy.space.remote.entered-ship",
                "Remote Oversight Mode: Your mech is aboard {0}. Direct control is disabled here.",
                aboard.name));
        }else{
            notifyPlayer(trFmt("galaxy.space.remote.entered-planet",
                "Remote Oversight Mode: Your mech is on {0}. Board a spacecraft to bring your mech here.",
                planetDisplayName(getPlayerLocationPlanet())));
        }
    }

    private static void centerCameraOnCoreOrMap(){
        if(Vars.headless || Core.camera == null || Vars.world == null) return;
        CoreBlock.CoreBuild core = Vars.player != null && Vars.player.team() != null ? Vars.player.team().core() : null;
        float cx = core != null ? core.x : Vars.world.unitWidth() * 0.5f;
        float cy = core != null ? core.y : Vars.world.unitHeight() * 0.5f;
        Core.camera.position.set(cx, cy);
    }

    private static void suppressPlayerMechForRemoteOversight(){
        if(Vars.player == null) return;
        Vars.player.deathTimer = 0f;
        if(Vars.control != null && Vars.control.input != null){
            Vars.control.input.controlledType = null;
        }
        if(!Vars.player.dead()){
            Unit u = Vars.player.unit();
            Vars.player.clearUnit();
            if(u != null && u.spawnedByCore()){
                u.remove();
            }
        }
    }

    private static boolean completePlayerDisembark(SpacecraftInstance ship, @Nullable Planet toPlanet){
        boolean wasCarrying = ship != null && (ship.carriesPlayer || ship.id.equals(playerAboardShipId));
        if(!wasCarrying) return false;
        Planet dest = toPlanet != null ? toPlanet : (Vars.content != null ? Vars.content.planet(ship.destPlanetName) : null);
        playerAboardShipId = "";
        playerPlanetName = dest != null ? dest.name
            : (ship.destPlanetName != null && !ship.destPlanetName.isEmpty() ? ship.destPlanetName : Planets.serpulo.name);
        ship.carriesPlayer = false;
        return true;
    }

    private static void handlePlayerShipLost(SpacecraftInstance ship){
        if(ship == null || (!ship.carriesPlayer && !ship.id.equals(playerAboardShipId))) return;
        Planet ret = resolveOriginPlanet(ship);
        if(ret == null) ret = Planets.serpulo;
        playerAboardShipId = "";
        playerPlanetName = ret.name;
        ship.carriesPlayer = false;
        notifyPlayer(trFmt("galaxy.space.msg.escape-pod",
            "Emergency escape pod activated! Your mech ejected from {0} and returned safely to {1}.",
            ship.name, planetDisplayName(ret)));
        if(isInCampaignSector() && Vars.state.getPlanet() == ret && Vars.player != null && Vars.player.dead()){
            Vars.player.checkSpawn();
        }
    }

    /** True only in Campaign sectors or while viewing a campaign spacecraft inside the Deep-Space Scene. */
    public static boolean isCampaignActive(){
        return Vars.state != null && Vars.state.isGame()
            && (Vars.state.isCampaign() || SpacecraftSpaceSceneSystem.isInSpaceScene());
    }

    public static Seq<SpacecraftInstance> getFleet(){
        return fleet;
    }

    public static String getLastNotice(){
        return lastNotice;
    }

    public static void clearNotice(){
        lastNotice = "";
    }

    public static @Nullable SpacecraftInstance getById(String id){
        if(id == null || id.isEmpty()) return null;
        return fleet.find(s -> id.equals(s.id));
    }

    /** True if player has landed a DIY spacecraft on the given planet OR already owns an existing base (legacy compat). */
    public static boolean hasLandedOn(@Nullable Planet planet){
        if(planet == null) return false;
        if(landedPlanets.contains(planet.name)) return true;
        if(planet.sectors != null){
            for(Sector s : planet.sectors){
                if(s.hasBase()) return true;
            }
        }
        return false;
    }

    public static void markPlanetLanded(@Nullable Planet planet){
        if(planet == null) return;
        if(landedPlanets.add(planet.name)){
            markDirty();
            save();
        }
    }

    /** Adjusts the ship's in-flight main engine throttle in [0.0, 1.0]. */
    public static void setEngineThrottle(@Nullable SpacecraftInstance ship, float throttle){
        if(ship == null) return;
        float clamped = Mathf.clamp(throttle, 0f, 1f);
        if(Math.abs(ship.engineThrottle - clamped) > 0.001f){
            ship.engineThrottle = clamped;
            markDirty();
        }
    }

    /** Advances all active flights, ambushes & rescue missions cleanly in real time. */
    public static void updateFlights(float dtSec){
        if(dtSec <= 0f) return;
        boolean changed = false;
        for(int i = fleet.size - 1; i >= 0; i--){
            SpacecraftInstance ship = fleet.get(i);
            if(ship.status != SpacecraftInstance.Status.IN_TRANSIT
                && ship.status != SpacecraftInstance.Status.UNDER_ATTACK
                && ship.status != SpacecraftInstance.Status.RESCUE_IN_TRANSIT){
                continue;
            }
            changed = true;

            if(ship.status == SpacecraftInstance.Status.IN_TRANSIT){
                float throttle = ship.effectiveThrottle();
                float effectiveDt = dtSec * throttle;
                if(effectiveDt <= 0f) continue;

                float prevElapsed = ship.flightElapsedSec;
                float prevP = ship.progress();
                float nextElapsed = Math.min(ship.flightDurationSec, prevElapsed + effectiveDt);
                float nextP = ship.flightDurationSec > 0.01f ? Mathf.clamp(nextElapsed / ship.flightDurationSec) : 1f;

                boolean willAmbush = ship.ambushPlanned && !ship.ambushTriggered && nextP >= ship.ambushTriggerFrac;
                float targetP = willAmbush ? Math.max(prevP, ship.ambushTriggerFrac) : nextP;
                float targetElapsed = willAmbush ? (ship.flightDurationSec * targetP) : nextElapsed;

                if(burnFlightFuelStep(ship, prevP, targetP, true)){
                    save();
                    continue;
                }

                ship.flightElapsedSec = targetElapsed;
                if(willAmbush){
                    triggerAmbush(ship);
                    continue;
                }
                if(ship.flightElapsedSec >= ship.flightDurationSec){
                    ship.flightElapsedSec = ship.flightDurationSec;
                    ship.status = SpacecraftInstance.Status.ORBITING;
                    ship.fuelDeficitUnits = 0f;
                    if(!ship.isAutomatedShuttle()){
                        notifyPlayer(trFmt("galaxy.space.msg.arrived",
                            "Spacecraft {0} has arrived in orbit at {1} and is ready to land!",
                            ship.name, InterplanetaryLogisticsSystem.formatTarget(ship.destSectorKey)));
                    }
                    save();
                }
            }else if(ship.status == SpacecraftInstance.Status.UNDER_ATTACK){
                float throttle = ship.effectiveThrottle();
                float prevP = ship.progress();
                if(throttle > 0f){
                    ship.flightElapsedSec = Math.min(ship.flightDurationSec * 0.96f,
                        ship.flightElapsedSec + dtSec * 0.25f * throttle);
                    float nextP = ship.progress();
                    if(nextP > prevP){
                        burnFlightFuelStep(ship, prevP, nextP, false);
                    }
                }
                ship.ambushRemainingSec -= dtSec;

                boolean liveCombat = !Vars.headless
                    && SpacecraftSpaceSceneSystem.isInSpaceScene()
                    && SpacecraftSpaceSceneSystem.getActiveShip() == ship;
                if(!liveCombat){
                    ship.ambushSimTickAccum += dtSec;
                    while(ship.ambushSimTickAccum >= 2.5f && ship.status == SpacecraftInstance.Status.UNDER_ATTACK){
                        ship.ambushSimTickAccum -= 2.5f;
                        if(applyBackgroundAmbushHit(ship)){
                            break;
                        }
                    }
                }
                if(ship.status == SpacecraftInstance.Status.UNDER_ATTACK && ship.ambushRemainingSec <= 0f){
                    resolveAmbushSurvived(ship);
                }
            }else if(ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT){
                float throttle = ship.effectiveThrottle();
                float effectiveDt = dtSec * throttle;
                if(effectiveDt <= 0f) continue;

                float prevP = ship.progress();
                float nextElapsed = Math.min(ship.flightDurationSec, ship.flightElapsedSec + effectiveDt);
                float nextP = ship.flightDurationSec > 0.01f ? Mathf.clamp(nextElapsed / ship.flightDurationSec) : 1f;

                if(burnFlightFuelStep(ship, prevP, nextP, true)){
                    save();
                    continue;
                }

                ship.flightElapsedSec = nextElapsed;
                if(ship.flightElapsedSec >= ship.flightDurationSec){
                    ship.flightElapsedSec = ship.flightDurationSec;
                    SpacecraftInstance stranded = getById(ship.rescueTargetId);
                    if(stranded != null && stranded.status == SpacecraftInstance.Status.STRANDED){
                        refuelStrandedShip(ship, stranded);
                        stranded.status = SpacecraftInstance.Status.ORBITING;
                        stranded.fuelDeficitUnits = 0f;
                        ship.destSectorKey = stranded.destSectorKey;
                        ship.destPlanetName = stranded.destPlanetName;
                        ship.status = SpacecraftInstance.Status.ORBITING;
                        notifyPlayer(trFmt("galaxy.space.msg.rescued",
                            "Rescue complete! {0} refueled stranded vessel {1}; both ships are now orbiting {2}.",
                            ship.name, stranded.name, InterplanetaryLogisticsSystem.formatTarget(stranded.destSectorKey)));
                    }else{
                        ship.status = SpacecraftInstance.Status.ORBITING;
                    }
                    save();
                }
            }
        }
        if(changed && !dirty){
            dirty = true;
            saveCooldown = 120f;
        }
        updateShuttleNetwork(dtSec);
    }

    // =========================================================================
    // Automated Interplanetary Shuttle Network & Pad Station Registry
    // =========================================================================

    public static Seq<PadStationRecord> getPadStations(){
        Seq<PadStationRecord> out = new Seq<>();
        for(PadStationRecord rec : padStations.values()){
            if(rec != null && rec.padKey != null && !rec.padKey.isEmpty()){
                out.add(rec);
            }
        }
        out.sort((a, b) -> a.padKey.compareTo(b.padKey));
        return out;
    }

    public static Seq<PadStationRecord> getRemotePadStationsFor(@Nullable Planet fromPlanet){
        Seq<PadStationRecord> out = new Seq<>();
        String fromName = fromPlanet != null ? fromPlanet.name : "";
        for(PadStationRecord rec : padStations.values()){
            if(rec == null || rec.padKey == null || rec.padKey.isEmpty()) continue;
            if(!fromName.isEmpty() && fromName.equals(rec.planetName)) continue;
            Sector sec = InterplanetaryLogisticsSystem.resolveSector(rec.sectorKey);
            if(sec != null && !sec.hasBase()) continue;
            out.add(rec);
        }
        out.sort((a, b) -> a.stationName.compareToIgnoreCase(b.stationName));
        return out;
    }

    public static @Nullable PadStationRecord getPadStation(@Nullable String padKey){
        if(padKey == null || padKey.isEmpty()) return null;
        return padStations.get(padKey);
    }

    public static String formatStationLabel(@Nullable String padKey){
        if(padKey == null || padKey.isEmpty()) return "-";
        PadStationRecord rec = padStations.get(padKey);
        if(rec == null) return padKey;
        String secLabel = InterplanetaryLogisticsSystem.formatTarget(rec.sectorKey);
        if(rec.stationName != null && !rec.stationName.isEmpty()){
            return rec.stationName + " (" + secLabel + ")";
        }
        return secLabel;
    }

    public static @Nullable Seq<String> findExpectedOutboundFilterForPad(String padKey){
        if(padKey == null || padKey.isEmpty()) return null;
        for(SpacecraftInstance s : fleet){
            if(s != null && s.isAutomatedShuttle() && (padKey.equals(s.shuttle.homePadKey) || padKey.equals(s.shuttle.targetPadKey))){
                return s.shuttle.filterForPad(padKey);
            }
        }
        for(PadStationRecord rec : new ObjectMap.Values<>(padStations)){
            if(rec != null && rec.dockedRoute != null && rec.dockedRoute.enabled
                && (padKey.equals(rec.dockedRoute.homePadKey) || padKey.equals(rec.dockedRoute.targetPadKey))){
                return rec.dockedRoute.filterForPad(padKey);
            }
        }
        return null;
    }

    public static @Nullable SpacecraftLaunchPadBlock.LaunchPadBuild findLivePadByKey(@Nullable String padKey){
        if(padKey == null || padKey.isEmpty() || !isInCampaignSector() || Vars.world == null) return null;
        PadStationRecord rec = padStations.get(padKey);
        if(rec == null) return null;
        Sector curSec = Vars.state.getSector();
        if(curSec == null || !InterplanetaryLogisticsSystem.sectorKey(curSec).equals(rec.sectorKey)) return null;
        Building b = Vars.world.build(rec.tilePos);
        return b instanceof SpacecraftLaunchPadBlock.LaunchPadBuild lp && lp.isValid() ? lp : null;
    }

    public static void pullRegistryIntoLivePad(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null) return;
        String key = pad.getPadKey();
        if(key.isEmpty()) return;
        PadStationRecord rec = padStations.get(key);
        if(rec != null){
            pad.applyExternalSyncFromRecord(rec);
            syncLivePadToRegistry(pad, false);
        }else{
            syncLivePadToRegistry(pad, true);
        }
    }

    public static void syncLivePadToRegistry(SpacecraftLaunchPadBlock.LaunchPadBuild pad, boolean saveNow){
        if(pad == null || Vars.state == null || !Vars.state.isCampaign()) return;
        String key = pad.getPadKey();
        if(key.isEmpty()) return;
        Sector sec = Vars.state.getSector();
        if(sec == null || sec.planet == null) return;

        PadStationRecord rec = padStations.get(key);
        if(rec == null){
            rec = new PadStationRecord();
            rec.padKey = key;
            padStations.put(key, rec);
        }
        // Pull any freshly arrived background inbound items before overwriting metadata
        if(rec.inboundItems.size > 0){
            boolean coreFb = pad.shuttleRoute == null || pad.shuttleRoute.unloadToCoreFallback;
            pad.receiveDeliveredCargo(rec.inboundItems, coreFb);
            rec.inboundItems.clear();
        }
        rec.planetName = sec.planet.name;
        rec.sectorKey = InterplanetaryLogisticsSystem.sectorKey(sec);
        rec.tilePos = pad.pos();
        rec.stationName = pad.displayStationName();
        rec.occupied = pad.hasLoadedShip();
        rec.pendingWorldSync = false;

        rec.outboundItems.clear();
        for(ObjectIntMap.Entry<Item> e : pad.outboundBuffer.entries()){
            if(e.key != null && e.value > 0) rec.outboundItems.put(e.key.name, e.value);
        }
        if(pad.liquids != null && pad.liquids.currentAmount() > 0.01f && pad.liquids.current() != null){
            rec.outboundFuelLiquid = pad.liquids.current().name;
            rec.outboundFuelAmount = pad.liquids.currentAmount();
        }else{
            rec.outboundFuelAmount = 0f;
        }
        rec.itemRatePerSec.clear();
        for(ObjectFloatMap.Entry<String> e : pad.getMeasuredItemRates().entries()){
            if(e.value > 0.005f) rec.itemRatePerSec.put(e.key, e.value);
        }
        rec.fuelRatePerSec = pad.getMeasuredFuelRate();

        if(pad.hasLoadedShip()){
            rec.dockedShip = pad.loadedShip.copy();
            rec.dockedShipName = pad.loadedShipName != null ? pad.loadedShipName : "";
            rec.dockedRoute = pad.shuttleRoute != null ? pad.shuttleRoute.copy() : null;
            rec.dockedWaitSec = pad.shuttleDwellSec;
        }else{
            rec.dockedShip = null;
            rec.dockedShipName = "";
            rec.dockedRoute = null;
            rec.dockedWaitSec = 0f;
        }

        if(saveNow){
            save();
        }else{
            markDirty();
        }
    }

    public static void unregisterPadStation(String padKey){
        if(padKey == null || padKey.isEmpty()) return;
        if(padStations.remove(padKey) != null){
            // Pause any active shuttle referencing the demolished pad so it stays safe in orbit/pad
            for(SpacecraftInstance s : fleet){
                if(s != null && s.shuttle != null && (padKey.equals(s.shuttle.homePadKey) || padKey.equals(s.shuttle.targetPadKey))){
                    s.shuttle.enabled = false;
                }
            }
            for(PadStationRecord rec : padStations.values()){
                if(rec != null && rec.dockedRoute != null
                    && (padKey.equals(rec.dockedRoute.homePadKey) || padKey.equals(rec.dockedRoute.targetPadKey))){
                    rec.dockedRoute.enabled = false;
                }
            }
            save();
        }
    }

    public static ShuttleReadiness evaluateShuttleReadiness(
        @Nullable SpacecraftBlueprint bp,
        @Nullable SpacecraftShuttleRoute route,
        @Nullable String originPadKey,
        float dwellSec
    ){
        if(bp == null || bp.tiles.isEmpty() || route == null || !route.enabled) return ShuttleReadiness.DISABLED;
        if(!route.isValidBinding()) return ShuttleReadiness.INVALID_ROUTE;

        // Ensure heading aligns with actual origin pad
        if(originPadKey != null && originPadKey.equals(route.homePadKey)){
            route.headingToTarget = true;
        }else if(originPadKey != null && originPadKey.equals(route.targetPadKey)){
            route.headingToTarget = false;
        }

        String destKey = route.currentDestPadKey();
        PadStationRecord destRec = padStations.get(destKey);
        if(destRec == null) return ShuttleReadiness.WAIT_DEST_MISSING;
        if(!destRec.isAvailableForArrival("")) return ShuttleReadiness.WAIT_DEST_BUSY;

        PadStationRecord origRec = padStations.get(originPadKey);
        Planet fromPlanet = origRec != null && Vars.content != null ? Vars.content.planet(origRec.planetName) : null;
        if(fromPlanet == null && Vars.state != null) fromPlanet = Vars.state.getPlanet();
        Planet toPlanet = Vars.content != null ? Vars.content.planet(destRec.planetName) : null;
        if(fromPlanet == null || toPlanet == null || fromPlanet == toPlanet) return ShuttleReadiness.INVALID_ROUTE;

        OrbitalMechanics.RouteAnalysis analysis = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet, false);
        if(!analysis.isReadyForSafeLaunch()){
            return ShuttleReadiness.WAIT_FUEL_OR_DESIGN;
        }

        int cargoCap = bp.totalCargoCapacity();
        int cargoNow = bp.totalStorageCargoItems();
        if(cargoCap > 0 && route.minCargoFraction > 0.001f){
            float frac = (float)cargoNow / cargoCap;
            boolean timedOut = route.maxWaitSec > 0.5f && dwellSec >= route.maxWaitSec && cargoNow > 0;
            if(frac + 0.0001f < route.minCargoFraction && !timedOut){
                return ShuttleReadiness.WAIT_CARGO;
            }
        }
        // Minimum dwell cooldown (8s) so player can inspect or click a just-landed shuttle
        if(dwellSec < 8f){
            return ShuttleReadiness.WAIT_CARGO;
        }
        return ShuttleReadiness.READY;
    }

    public static @Nullable SpacecraftInstance tryAutoLaunchFromLivePad(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null || !pad.hasActiveShuttle() || pad.assemblyAnimating) return null;
        String origKey = pad.getPadKey();
        if(origKey.isEmpty()) return null;

        ShuttleReadiness status = evaluateShuttleReadiness(pad.loadedShip, pad.shuttleRoute, origKey, pad.shuttleDwellSec);
        if(status != ShuttleReadiness.READY) return null;

        String destKey = pad.shuttleRoute.currentDestPadKey();
        PadStationRecord destRec = padStations.get(destKey);
        if(destRec == null) return null;
        Sector destSec = InterplanetaryLogisticsSystem.resolveSector(destRec.sectorKey);
        if(destSec == null) return null;

        SpacecraftShuttleRoute routeCopy = pad.shuttleRoute.copy();
        String shipName = pad.loadedShipName;
        SpacecraftInstance inst = launchFromPad(pad, shipName, destSec, false, null, false);
        if(inst == null) return null;

        inst.originPadKey = origKey;
        inst.destPadKey = destKey;
        inst.shuttle = routeCopy;
        destRec.reservedByShipId = inst.id;
        syncLivePadToRegistry(pad, true);
        return inst;
    }

    private static @Nullable SpacecraftInstance launchShuttleFromBackgroundStation(PadStationRecord origRec){
        if(origRec == null || !origRec.hasDockedShuttle() || origRec.dockedRoute == null || !origRec.dockedRoute.enabled) return null;
        String destKey = origRec.dockedRoute.currentDestPadKey();
        PadStationRecord destRec = padStations.get(destKey);
        if(destRec == null || !destRec.isAvailableForArrival("")) return null;

        Planet fromPlanet = Vars.content != null ? Vars.content.planet(origRec.planetName) : null;
        Planet toPlanet = Vars.content != null ? Vars.content.planet(destRec.planetName) : null;
        Sector destSec = InterplanetaryLogisticsSystem.resolveSector(destRec.sectorKey);
        if(fromPlanet == null || toPlanet == null || fromPlanet == toPlanet || destSec == null) return null;

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(origRec.dockedShip, fromPlanet, toPlanet, false);
        if(!route.isReadyForSafeLaunch()) return null;

        SpacecraftInstance inst = createFlightInstance(origRec.dockedShip, origRec.dockedShipName, fromPlanet, toPlanet, destSec, route, null);
        inst.originSectorKey = origRec.sectorKey;
        inst.originPadKey = origRec.padKey;
        inst.destPadKey = destKey;
        inst.shuttle = origRec.dockedRoute.copy();

        fleet.add(inst);
        destRec.reservedByShipId = inst.id;

        origRec.dockedShip = null;
        origRec.dockedShipName = "";
        origRec.dockedRoute = null;
        origRec.dockedWaitSec = 0f;
        origRec.occupied = false;
        origRec.pendingWorldSync = true;
        save();
        return inst;
    }

    public static void updateShuttleNetwork(float dtSec){
        if(dtSec <= 0f) return;
        shuttleSimAccum += dtSec;
        if(shuttleSimAccum < 0.5f) return;
        float step = shuttleSimAccum;
        shuttleSimAccum = 0f;

        boolean changed = false;

        // 0. Clear stale pad reservations whose ships no longer exist in fleet
        Seq<PadStationRecord> stationSnapshot = getPadStations();
        for(PadStationRecord rec : stationSnapshot){
            if(rec != null && rec.reservedByShipId != null && !rec.reservedByShipId.isEmpty()){
                if(getById(rec.reservedByShipId) == null){
                    rec.reservedByShipId = "";
                    changed = true;
                }
            }
        }

        // 1. Auto-dock arriving automated shuttles that reached ORBITING
        for(int i = fleet.size - 1; i >= 0; i--){
            SpacecraftInstance ship = fleet.get(i);
            if(ship == null || ship.status != SpacecraftInstance.Status.ORBITING || !ship.isAutomatedShuttle()) continue;

            String destKey = (ship.destPadKey != null && !ship.destPadKey.isEmpty())
                ? ship.destPadKey : ship.shuttle.currentDestPadKey();
            PadStationRecord destRec = padStations.get(destKey);
            if(destRec == null){
                ship.shuttle.enabled = false;
                notifyPlayer(trFmt("galaxy.space.shuttle.pad-missing",
                    "Shuttle {0}: target launch pad no longer exists; paused in orbit for manual landing.", ship.name));
                changed = true;
                continue;
            }
            if(!destRec.isAvailableForArrival(ship.id)){
                continue;
            }

            if(dockArrivingShuttle(ship, destRec)){
                changed = true;
            }
        }

        // 2. Simulate off-planet pads: accumulate measured real feed rates, load docked shuttles & auto-launch
        for(PadStationRecord rec : stationSnapshot){
            if(rec == null || rec.padKey == null || rec.padKey.isEmpty()) continue;
            // Live pads on the currently loaded map simulate directly inside LaunchPadBuild.updateTile()
            if(findLivePadByKey(rec.padKey) != null) continue;

            Sector sec = InterplanetaryLogisticsSystem.resolveSector(rec.sectorKey);
            if(sec != null && !sec.hasBase()) continue;

            // Accumulate measured outbound item feed rates (0 rate -> 0 items added!)
            int curTotal = rec.totalOutboundItems();
            if(curTotal < SpacecraftLaunchPadBlock.OUTBOUND_TOTAL_CAP && rec.itemRatePerSec.size > 0){
                for(ObjectFloatMap.Entry<String> e : rec.itemRatePerSec.entries()){
                    if(e.value <= 0.005f || curTotal >= SpacecraftLaunchPadBlock.OUTBOUND_TOTAL_CAP) continue;
                    int existing = rec.outboundItems.get(e.key, 0);
                    if(existing >= SpacecraftLaunchPadBlock.OUTBOUND_PER_ITEM_CAP) continue;
                    float acc = rec.bgItemCarry.get(e.key, 0f) + e.value * step;
                    int whole = (int)Math.floor(acc);
                    if(whole > 0){
                        int add = Math.min(whole, Math.min(
                            SpacecraftLaunchPadBlock.OUTBOUND_PER_ITEM_CAP - existing,
                            SpacecraftLaunchPadBlock.OUTBOUND_TOTAL_CAP - curTotal
                        ));
                        if(add > 0){
                            rec.outboundItems.put(e.key, existing + add);
                            curTotal += add;
                            rec.pendingWorldSync = true;
                            changed = true;
                        }
                        acc -= whole;
                    }
                    rec.bgItemCarry.put(e.key, acc);
                }
            }

            // Accumulate measured propellant feed rate
            if(rec.fuelRatePerSec > 0.01f && rec.outboundFuelLiquid != null && !rec.outboundFuelLiquid.isEmpty()
                && rec.outboundFuelAmount < 2400f){
                rec.outboundFuelAmount = Math.min(2400f, rec.outboundFuelAmount + rec.fuelRatePerSec * step);
                rec.pendingWorldSync = true;
                changed = true;
            }

            // Background docked shuttle loading, refueling & auto-launch
            if(rec.hasDockedShuttle() && rec.dockedRoute != null && rec.dockedRoute.enabled){
                rec.dockedWaitSec += step;
                boolean shipMutated = false;

                Seq<String> filter = rec.dockedRoute.filterForPad(rec.padKey);
                int itemBudget = Math.max(10, Math.round(240f * step));
                Seq<String> outKeys = new Seq<>();
                for(ObjectIntMap.Entry<String> e : rec.outboundItems.entries()){
                    if(e.key != null && e.value > 0) outKeys.add(e.key);
                }
                for(String itemKey : outKeys){
                    if(itemBudget <= 0) break;
                    int avail = rec.outboundItems.get(itemKey, 0);
                    if(avail <= 0) continue;
                    if(filter != null && !filter.isEmpty() && !filter.contains(itemKey)) continue;
                    int want = Math.min(itemBudget, avail);
                    int loaded = rec.dockedShip.loadCargoItem(itemKey, want);
                    if(loaded > 0){
                        int left = avail - loaded;
                        if(left <= 0){
                            rec.outboundItems.remove(itemKey, 0);
                        }else{
                            rec.outboundItems.put(itemKey, left);
                        }
                        itemBudget -= loaded;
                        shipMutated = true;
                    }
                }

                if(rec.outboundFuelAmount > 0.1f && rec.outboundFuelLiquid != null && !rec.outboundFuelLiquid.isEmpty()){
                    float offer = Math.min(rec.outboundFuelAmount, 400f * step);
                    float added = rec.dockedShip.refuelPropellant(rec.outboundFuelLiquid, offer, rec.outboundFuelAmount);
                    if(added > 0.001f){
                        rec.outboundFuelAmount = Math.max(0f, rec.outboundFuelAmount - added);
                        shipMutated = true;
                    }
                }

                if(shipMutated){
                    Planet p = Vars.content != null ? Vars.content.planet(rec.planetName) : null;
                    OrbitalMechanics.computeBlueprintKinematics(rec.dockedShip, p != null ? p : Planets.serpulo);
                    rec.pendingWorldSync = true;
                    changed = true;
                }

                if(evaluateShuttleReadiness(rec.dockedShip, rec.dockedRoute, rec.padKey, rec.dockedWaitSec) == ShuttleReadiness.READY){
                    if(launchShuttleFromBackgroundStation(rec) != null){
                        changed = true;
                    }
                }
            }
        }

        if(changed){
            markDirty();
        }
    }

    private static boolean dockArrivingShuttle(SpacecraftInstance ship, PadStationRecord destRec){
        Planet toPlanet = Vars.content != null ? Vars.content.planet(destRec.planetName) : null;
        if(toPlanet == null) toPlanet = Vars.content != null ? Vars.content.planet(ship.destPlanetName) : null;
        boolean hasAtmo = toPlanet != null && PlanetaryAtmosphereSystem.getPressureAtm(toPlanet) >= 0.15;

        int ablated = toPlanet != null ? OrbitalMechanics.applyReentryAblation(ship.design, toPlanet) : 0;
        if(toPlanet != null) markPlanetLanded(toPlanet);

        ObjectIntMap<String> delivered = new ObjectIntMap<>();
        int deliveredCount = ship.design.unloadAllCargoItems(delivered);
        if(toPlanet != null){
            OrbitalMechanics.computeBlueprintKinematics(ship.design, toPlanet);
        }

        SpacecraftShuttleRoute nextRoute = ship.shuttle.copy();
        nextRoute.completedTrips++;
        nextRoute.totalItemsDelivered += deliveredCount;
        nextRoute.headingToTarget = destRec.padKey.equals(nextRoute.homePadKey);

        fleet.remove(ship, true);
        destRec.reservedByShipId = "";
        destRec.occupied = true;

        SpacecraftLaunchPadBlock.LaunchPadBuild livePad = findLivePadByKey(destRec.padKey);
        if(livePad != null){
            final SpacecraftBlueprint finalBp = ship.design.copy();
            final String shipName = ship.name;
            destRec.dockedShip = finalBp.copy();
            destRec.dockedShipName = shipName;
            destRec.dockedRoute = nextRoute.copy();
            destRec.dockedWaitSec = 0f;
            destRec.pendingWorldSync = false;
            save();

            SpacecraftTransitEffect.spawnLandingOntoPad(finalBp, livePad.x, livePad.y, hasAtmo, () -> {
                if(livePad.isValid() && !livePad.hasLoadedShip()){
                    livePad.mountShip(finalBp, shipName, nextRoute);
                    livePad.receiveDeliveredCargo(delivered, nextRoute.unloadToCoreFallback);
                    syncLivePadToRegistry(livePad, true);
                }else{
                    // Fallback if pad was removed mid-descent
                    for(ObjectIntMap.Entry<String> e : delivered.entries()){
                        destRec.inboundItems.put(e.key, destRec.inboundItems.get(e.key, 0) + e.value);
                    }
                    destRec.dockedShip = finalBp.copy();
                    destRec.dockedRoute = nextRoute.copy();
                    destRec.pendingWorldSync = true;
                    save();
                }
                notifyPlayer(trFmt("galaxy.space.shuttle.arrived-pad",
                    "Shuttle {0} landed at {1} (delivered {2} items).",
                    shipName, destRec.stationName, deliveredCount));
            });
            return true;
        }

        // Background planet docking
        for(ObjectIntMap.Entry<String> e : delivered.entries()){
            destRec.inboundItems.put(e.key, destRec.inboundItems.get(e.key, 0) + e.value);
        }
        destRec.dockedShip = ship.design.copy();
        destRec.dockedShipName = ship.name;
        destRec.dockedRoute = nextRoute;
        destRec.dockedWaitSec = 0f;
        destRec.pendingWorldSync = true;
        if(ablated > 0){
            notifyPlayer(trFmt("galaxy.space.msg.ablated",
                "Spacecraft {0} suffered atmospheric reentry ablation ({1} unshielded modules damaged/lost)!",
                ship.name, ablated));
        }
        save();
        return true;
    }

    public static void cancelShuttleForShip(@Nullable SpacecraftInstance ship){
        if(ship == null) return;
        if(ship.shuttle != null) ship.shuttle.enabled = false;
        releasePadReservation(ship);
        save();
    }

    public static void cancelShuttleOnStation(@Nullable PadStationRecord rec){
        if(rec == null || rec.dockedRoute == null) return;
        rec.dockedRoute.enabled = false;
        rec.pendingWorldSync = true;
        SpacecraftLaunchPadBlock.LaunchPadBuild live = findLivePadByKey(rec.padKey);
        if(live != null && live.shuttleRoute != null){
            live.shuttleRoute.enabled = false;
            rec.pendingWorldSync = false;
        }
        save();
    }

    private static void releasePadReservation(@Nullable SpacecraftInstance ship){
        if(ship == null || ship.id == null || ship.id.isEmpty()) return;
        for(PadStationRecord rec : new ObjectMap.Values<>(padStations)){
            if(rec != null && ship.id.equals(rec.reservedByShipId)){
                rec.reservedByShipId = "";
            }
        }
    }

    /** Triggers an enemy interception ambush on an in-transit spacecraft. */
    public static void triggerAmbush(SpacecraftInstance ship){
        if(ship == null) return;
        int tier = ship.design != null ? Math.max(1, ship.design.commandTier) : 1;
        ship.ambushPlanned = false;
        ship.ambushTriggered = true;
        ship.status = SpacecraftInstance.Status.UNDER_ATTACK;
        ship.ambushTotalWaves = Mathf.clamp(1 + tier + (ship.ambushSeverity >= 1.15f ? 1 : 0), 2, 4);
        ship.ambushWavesSpawned = 0;
        ship.ambushNextWaveSec = 0f;
        ship.ambushTotalSec = ship.ambushTotalWaves * 13f + 8f;
        ship.ambushRemainingSec = ship.ambushTotalSec;
        ship.ambushModulesLost = 0;
        ship.ambushSimTickAccum = 0f;
        notifyPlayer(trFmt("galaxy.space.msg.ambush-start",
            "ALERT: Spacecraft {0} is under enemy ambush in deep space! Enter Space View to defend!",
            ship.name));
        save();
    }

    /**
     * Burns flight propellant continuously in real time across [p0, p1] using the exact 3-phase
     * delta-v schedule (ascent atmosphere -> deep-space vacuum -> destination atmosphere).
     * Returns true if the ship ran out of fuel mid-step and transitioned to STRANDED.
     */
    private static boolean burnFlightFuelStep(SpacecraftInstance ship, float p0, float p1, boolean canStrand){
        if(ship == null || ship.design == null || p1 <= p0) return false;
        float dvNeededTotal = ship.ascentDv + ship.transferDv + ship.landingDv;
        if(dvNeededTotal <= 0.01f) return false;
        if(ship.dvBurned >= ship.requiredDeltaV - 0.1f) return false;

        Planet orig = resolveOriginPlanet(ship);
        Planet dest = Vars.content != null ? Vars.content.planet(ship.destPlanetName) : null;
        float origG = PlanetaryGravitySystem.getGravity(orig);
        float origAtmo = Mathf.clamp((float)Math.min(2.0, PlanetaryAtmosphereSystem.getPressureAtm(orig)), 0f, 2f);
        float destG = PlanetaryGravitySystem.getGravity(dest != null ? dest : orig);
        float destAtmo = Mathf.clamp((float)Math.min(2.0, PlanetaryAtmosphereSystem.getPressureAtm(dest != null ? dest : orig)), 0f, 2f);

        float[] bounds = {0f, OrbitalMechanics.ASCENT_END_FRAC, OrbitalMechanics.CRUISE_END_FRAC, 1f};
        boolean liveInSpace = !Vars.headless
            && SpacecraftSpaceSceneSystem.isInSpaceScene()
            && SpacecraftSpaceSceneSystem.getActiveShip() == ship;

        for(int s = 0; s < 3; s++){
            float segLo = Math.max(p0, bounds[s]);
            float segHi = Math.min(p1, bounds[s + 1]);
            if(segHi <= segLo) continue;

            float dvSeg = OrbitalMechanics.phaseDvDelta(ship.ascentDv, ship.transferDv, ship.landingDv, segLo, segHi);
            if(dvSeg <= 0.0001f) continue;

            float gRel = s == 0 ? origG : (s == 1 ? 0.1f : destG);
            float atmo = s == 0 ? origAtmo : (s == 1 ? 0f : destAtmo);

            OrbitalMechanics.computeBlueprintKinematics(ship.design, gRel, atmo);
            float availDv = ship.design.availableDeltaV;

            if(dvSeg > availDv + 1.0f){
                if(!canStrand){
                    OrbitalMechanics.consumeFuelAt(ship.design, gRel, atmo, dvSeg);
                    ship.dvBurned = Math.min(ship.requiredDeltaV, ship.dvBurned + availDv);
                    if(liveInSpace) SpacecraftSpaceSceneSystem.syncFuelToWorld(ship);
                    return false;
                }
                float pEmpty = OrbitalMechanics.findProgressForDv(ship.ascentDv, ship.transferDv, ship.landingDv, segLo, availDv);
                float dvAtEmpty = OrbitalMechanics.phaseDvDelta(ship.ascentDv, ship.transferDv, ship.landingDv, segLo, pEmpty);
                ship.dvBurned = Math.min(ship.requiredDeltaV, ship.dvBurned + dvAtEmpty);
                float remainingDv = Math.max(0f, ship.requiredDeltaV - ship.dvBurned);
                float deficit = OrbitalMechanics.estimateFuelDeficitAt(ship.design, gRel, atmo, remainingDv);
                OrbitalMechanics.consumeFuelAt(ship.design, gRel, atmo, availDv + 100f);

                ship.flightElapsedSec = ship.flightDurationSec * pEmpty;
                ship.strandFraction = pEmpty;
                ship.fuelDeficitUnits = Math.max(1f, deficit);
                ship.status = SpacecraftInstance.Status.STRANDED;
                if(liveInSpace) SpacecraftSpaceSceneSystem.syncFuelToWorld(ship);
                notifyPlayer(trFmt("galaxy.space.msg.stranded",
                    "Mayday! Spacecraft {0} ran out of fuel mid-flight and is stranded in deep space (needs {1} fuel rescue)!",
                    ship.name, Math.round(ship.fuelDeficitUnits)));
                return true;
            }

            OrbitalMechanics.consumeFuelAt(ship.design, gRel, atmo, Math.min(dvSeg, availDv));
            ship.dvBurned = Math.min(ship.requiredDeltaV, ship.dvBurned + dvSeg);
        }

        if(liveInSpace){
            SpacecraftSpaceSceneSystem.syncFuelToWorld(ship);
        }
        return false;
    }

    private static @Nullable Planet resolveOriginPlanet(SpacecraftInstance ship){
        if(Vars.content != null && ship.originPlanetName != null && !ship.originPlanetName.isEmpty()){
            Planet p = Vars.content.planet(ship.originPlanetName);
            if(p != null) return p;
        }
        Sector orig = InterplanetaryLogisticsSystem.resolveSector(ship.originSectorKey);
        return orig != null ? orig.planet : GalaxyPlanets.moon;
    }

    /** Resolves ambush victory and resumes interplanetary cruise. */
    public static void resolveAmbushSurvived(SpacecraftInstance ship){
        if(ship == null || ship.status != SpacecraftInstance.Status.UNDER_ATTACK) return;
        ship.status = SpacecraftInstance.Status.IN_TRANSIT;
        ship.ambushRemainingSec = 0f;
        recalcFuelUnits(ship.design);
        if(ship.ambushModulesLost <= 0){
            notifyPlayer(trFmt("galaxy.space.msg.ambush-survived",
                "Spacecraft {0} repelled the ambush intact and resumed transit!",
                ship.name));
        }else{
            notifyPlayer(trFmt("galaxy.space.msg.ambush-survived-damaged",
                "Spacecraft {0} broke free from the ambush ({1} modules lost) and resumed transit.",
                ship.name, ship.ambushModulesLost));
        }
        save();
    }

    /** Permanently removes a spacecraft whose command module was destroyed during an ambush. */
    public static void destroyShipInAmbush(SpacecraftInstance ship){
        if(ship == null) return;
        fleet.remove(ship, true);
        releasePadReservation(ship);
        notifyPlayer(trFmt("galaxy.space.msg.ambush-destroyed",
            "MAYDAY LOST: Spacecraft {0} was destroyed in deep-space ambush!",
            ship.name));
        handlePlayerShipLost(ship);
        save();
    }

    /** Simulates one raid salvo against an unattended ship; returns true if the ship was destroyed. */
    private static boolean applyBackgroundAmbushHit(SpacecraftInstance ship){
        if(ship.design == null || ship.design.tiles.isEmpty()){
            destroyShipInAmbush(ship);
            return true;
        }
        Seq<SpacecraftTileData> armorTargets = new Seq<>();
        Seq<SpacecraftTileData> utilityTargets = new Seq<>();
        Seq<SpacecraftTileData> cmdTargets = new Seq<>();

        for(SpacecraftTileData td : ship.design.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(blk instanceof SpacecraftCommandBlock){
                cmdTargets.add(td);
            }else if(blk instanceof Wall || (blk instanceof SpacecraftModuleBlock mb
                && (mb.moduleCategory == SpacecraftModuleBlock.ModuleCategory.HULL
                    || mb.moduleCategory == SpacecraftModuleBlock.ModuleCategory.HEAT_SHIELD))){
                armorTargets.add(td);
            }else{
                utilityTargets.add(td);
            }
        }

        Seq<SpacecraftTileData> pool = !armorTargets.isEmpty() ? armorTargets
            : (!utilityTargets.isEmpty() ? utilityTargets : cmdTargets);
        if(pool.isEmpty()){
            destroyShipInAmbush(ship);
            return true;
        }

        SpacecraftTileData target = pool.random();
        float dr = ship.design != null ? ship.design.defenseRating : 0f;
        float defenseMul = dr <= 5f ? 0.55f : (0.70f + Math.min(3.5f, dr / 25f));
        float sev = Math.max(0.4f, ship.ambushSeverity);
        float dmgFrac = Mathf.random(0.16f, 0.34f) * sev / defenseMul;
        if(dr > 5f){
            // Mounted turrets & defenses actively speed up repelling raiders in background combat
            ship.ambushRemainingSec = Math.max(0f, ship.ambushRemainingSec - Math.min(2.2f, dr / 35f));
        }
        target.healthFrac -= dmgFrac;
        if(target.healthFrac <= 0.05f){
            ship.design.tiles.remove(target, true);
            ship.ambushModulesLost++;
            recalcFuelUnits(ship.design);
        }

        boolean hasCmd = false;
        for(SpacecraftTileData td : ship.design.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(blk instanceof SpacecraftCommandBlock){
                hasCmd = true;
                break;
            }
        }
        if(!hasCmd){
            destroyShipInAmbush(ship);
            return true;
        }
        return false;
    }

    private static void recalcFuelUnits(@Nullable SpacecraftBlueprint bp){
        recalcFuelUnits(bp, null);
    }

    private static void recalcFuelUnits(@Nullable SpacecraftBlueprint bp, @Nullable Planet envPlanet){
        if(bp == null) return;
        float sum = 0f;
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                if(OrbitalMechanics.isSupportedPropellant(liq)){
                    sum += Math.max(0f, e.value);
                }
            }
        }
        bp.totalFuelUnits = sum;
        if(envPlanet != null){
            OrbitalMechanics.computeBlueprintKinematics(bp, envPlanet);
        }else{
            OrbitalMechanics.computeBlueprintKinematics(bp, 0.1f, 0f);
        }
    }

    private static void refuelStrandedShip(SpacecraftInstance rescuer, SpacecraftInstance stranded){
        // Transfer 45% of rescuer's actual remaining fuel (minimum 300 emergency fuel if T3 warp core) into stranded tanks
        String emergencyLiquid = Liquids.oil.name;
        float transferred = 0f;
        for(SpacecraftTileData td : rescuer.design.tiles){
            Block b = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(b)) continue;
            Seq<String> liqKeys = new Seq<>();
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                if(e.key != null && e.value > 20f) liqKeys.add(e.key);
            }
            for(String lk : liqKeys){
                Liquid liq = Vars.content != null ? Vars.content.liquid(lk) : null;
                if(!OrbitalMechanics.isSupportedPropellant(liq)) continue;
                float amt = td.liquids.get(lk, 0f);
                if(amt > 20f){
                    float give = amt * 0.45f;
                    td.liquids.put(lk, amt - give);
                    transferred += give;
                    emergencyLiquid = lk;
                }
            }
        }
        float emergencyCredit = Math.max(transferred, Math.max(300f, stranded.fuelDeficitUnits * 0.5f));
        for(SpacecraftTileData td : stranded.design.tiles){
            Block b = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(b)) continue;
            boolean hasNonPropellant = false;
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                if(liq != null && e.value > 0.01f && !OrbitalMechanics.isSupportedPropellant(liq)){
                    hasNonPropellant = true;
                    break;
                }
            }
            if(hasNonPropellant) continue;
            float existing = td.liquids.get(emergencyLiquid, 0f);
            float space = Math.max(0f, b.liquidCapacity - existing);
            float add = Math.min(space, emergencyCredit);
            if(add > 0f){
                td.liquids.put(emergencyLiquid, existing + add);
                emergencyCredit -= add;
            }
        }
        recalcFuelUnits(rescuer.design);
        recalcFuelUnits(stranded.design);
    }

    /** Finds all empty valid 5x5 Rocket Launch Pads on the same team, sorted nearest first. */
    public static Seq<SpacecraftLaunchPadBlock.LaunchPadBuild> findAvailableLaunchPads(Building reference){
        Seq<SpacecraftLaunchPadBlock.LaunchPadBuild> out = new Seq<>();
        if(reference == null || reference.team == null || reference.team.data() == null) return out;
        for(Building b : reference.team.data().buildings){
            if(b instanceof SpacecraftLaunchPadBlock.LaunchPadBuild pad && pad.isValid() && !pad.hasLoadedShip()){
                out.add(pad);
            }
        }
        out.sort((a, b) -> Float.compare(Mathf.dst2(reference.x, reference.y, a.x, a.y),
            Mathf.dst2(reference.x, reference.y, b.x, b.y)));
        return out;
    }

    /** Finds all valid Spacecraft Dockyards on the same team, sorted nearest first. */
    public static Seq<SpacecraftDockyardBlock.DockyardBuild> findDockyards(Building reference){
        Seq<SpacecraftDockyardBlock.DockyardBuild> out = new Seq<>();
        if(reference == null || reference.team == null || reference.team.data() == null) return out;
        for(Building b : reference.team.data().buildings){
            if(b instanceof SpacecraftDockyardBlock.DockyardBuild db && db.isValid()){
                out.add(db);
            }
        }
        out.sort((a, b) -> Float.compare(Mathf.dst2(reference.x, reference.y, a.x, a.y),
            Mathf.dst2(reference.x, reference.y, b.x, b.y)));
        return out;
    }

    /**
     * Transfers an assembled spacecraft from a Dockyard onto an empty 5x5 Rocket Launch Pad
     * in upright top-down vertical configuration, removing the ground ship blocks cleanly.
     */
    public static boolean mountShipToPad(
        Building dock,
        SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        SpacecraftBlueprint bp,
        String shipName
    ){
        if(dock == null || pad == null || pad.hasLoadedShip() || bp == null || !bp.isValidDesign()) return false;
        SpacecraftBlueprint snap = bp.copy();
        String cleanName = (shipName != null && !shipName.trim().isEmpty())
            ? shipName.trim()
            : ("Galaxy-" + (fleet.size + 1));

        if(Vars.world != null && Vars.world.tiles != null){
            for(SpacecraftTileData td : bp.tiles){
                Tile t = Vars.world.tile(bp.originX + td.dx, bp.originY + td.dy);
                if(t != null && t.build != null && t.build != dock && t.build != pad && t.build.block.name.equals(td.blockName)){
                    t.remove();
                }
            }
        }

        pad.mountShip(snap, cleanName);
        if(!Vars.headless){
            SpacecraftAssemblyEffect.spawn(dock, pad, snap);
        }
        return true;
    }

    public static final float PAD_UNLOAD_RANGE_TILES = 28f;

    /** True if placing bp at (originTileX, originTileY) keeps its center within PAD_UNLOAD_RANGE_TILES of pad. */
    public static boolean isWithinPadUnloadRange(
        @Nullable SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        @Nullable SpacecraftBlueprint bp,
        int originTileX,
        int originTileY
    ){
        if(pad == null || bp == null) return false;
        float shipCx = (originTileX + (bp.width - 1) * 0.5f) * Vars.tilesize;
        float shipCy = (originTileY + (bp.height - 1) * 0.5f) * Vars.tilesize;
        return Mathf.within(pad.x, pad.y, shipCx, shipCy, PAD_UNLOAD_RANGE_TILES * Vars.tilesize);
    }

    /** Unloads a mounted spacecraft from a Rocket Launch Pad onto an explicit clear tile origin within range. */
    public static boolean unmountShipFromPadAt(
        SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        int originTileX,
        int originTileY
    ){
        if(pad == null || !pad.isValid() || !pad.hasLoadedShip()) return false;
        SpacecraftBlueprint bp = pad.loadedShip;
        if(!isWithinPadUnloadRange(pad, bp, originTileX, originTileY)) return false;
        if(!canPlaceShipAt(bp, originTileX, originTileY)) return false;

        placeShipModulesOnWorld(bp, originTileX, originTileY, pad.team);
        pad.clearShip();
        if(!Vars.headless){
            float cx = (originTileX + (bp.width - 1) * 0.5f) * Vars.tilesize;
            float cy = (originTileY + (bp.height - 1) * 0.5f) * Vars.tilesize;
            Fx.placeBlock.at(cx, cy, Math.max(bp.width, bp.height));
            Sounds.blockPlace3.at(cx, cy, 0.9f, 0.7f);
        }
        return true;
    }

    /** Unloads a mounted spacecraft from a Rocket Launch Pad back onto nearby clear ground within range. */
    public static boolean unmountShipFromPad(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null || !pad.hasLoadedShip()) return false;
        SpacecraftBlueprint bp = pad.loadedShip;
        Point2 spot = findClearLandingOrigin(bp, pad.tileX(), pad.tileY());
        if(spot == null || !isWithinPadUnloadRange(pad, bp, spot.x, spot.y)) return false;
        return unmountShipFromPadAt(pad, spot.x, spot.y);
    }

    /**
     * Launches a spacecraft currently mounted upright on a 5x5 Rocket Launch Pad:
     * registers the instance in fleet with full onboard fuel intact, clears the pad,
     * persists Core.settings, and plays a seamless top-down vertical liftoff animation.
     */
    public static @Nullable SpacecraftInstance launchFromPad(
        SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        String shipName,
        Sector destSector,
        boolean forceLaunch,
        @Nullable SpacecraftInstance rescueTarget
    ){
        return launchFromPad(pad, shipName, destSector, forceLaunch, rescueTarget, false);
    }

    /**
     * Launches a spacecraft currently mounted upright on a 5x5 Rocket Launch Pad,
     * optionally carrying the player's physical mech to the destination planet.
     */
    public static @Nullable SpacecraftInstance launchFromPad(
        SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        String shipName,
        Sector destSector,
        boolean forceLaunch,
        @Nullable SpacecraftInstance rescueTarget,
        boolean boardWithPlayer
    ){
        if(pad == null || !pad.hasLoadedShip() || destSector == null) return null;
        SpacecraftBlueprint bp = pad.loadedShip;
        Planet fromPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : GalaxyPlanets.moon;
        Planet toPlanet = destSector.planet != null ? destSector.planet : fromPlanet;
        boolean isRescue = rescueTarget != null && rescueTarget.status == SpacecraftInstance.Status.STRANDED;
        if(!isRescue && (fromPlanet == null || toPlanet == null || fromPlanet == toPlanet)) return null;

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet, isRescue);
        if(!route.canForceLaunch()) return null;
        if(!forceLaunch && !route.isReadyForSafeLaunch()) return null;

        String finalName = (shipName != null && !shipName.trim().isEmpty()) ? shipName.trim() : pad.loadedShipName;
        SpacecraftInstance inst = createFlightInstance(bp, finalName, fromPlanet, toPlanet, destSector, route, rescueTarget);
        ensurePlayerPlanetInitialized(fromPlanet);
        boolean actualBoard = boardWithPlayer && !isRemoteOversightOnPlanet(fromPlanet);
        if(actualBoard){
            inst.carriesPlayer = true;
            playerAboardShipId = inst.id;
            playerPlanetName = "";
        }

        float startDrawSize = pad.rocketDrawSize();
        float padX = pad.x;
        float padY = pad.y;

        fleet.add(inst);
        pad.clearShipForLaunch();
        save();

        if(actualBoard){
            suppressPlayerMechForRemoteOversight();
        }
        SpacecraftTransitEffect.spawnLaunchFromPad(inst.design, padX, padY, startDrawSize);
        return inst;
    }

    private static SpacecraftInstance createFlightInstance(
        SpacecraftBlueprint bp,
        String shipName,
        Planet fromPlanet,
        Planet toPlanet,
        Sector destSector,
        OrbitalMechanics.RouteAnalysis route,
        @Nullable SpacecraftInstance rescueTarget
    ){
        SpacecraftBlueprint snap = bp.copy();
        OrbitalMechanics.computeBlueprintKinematics(snap, fromPlanet);
        float baseDvSum = Math.max(0.01f, route.ascentDv + route.transferDv + route.landingDv);
        float torqueScale = route.totalDv / baseDvSum;
        float projectedDeficit = OrbitalMechanics.estimateFuelDeficit(snap, fromPlanet, route.totalDv);

        SpacecraftInstance inst = new SpacecraftInstance();
        inst.id = "SHIP-" + Integer.toHexString(nextIdSeq++).toUpperCase();
        inst.name = (shipName != null && !shipName.trim().isEmpty()) ? shipName.trim() : inst.id;
        inst.originSectorKey = InterplanetaryLogisticsSystem.sectorKey(Vars.state != null ? Vars.state.getSector() : null);
        inst.originPlanetName = fromPlanet != null ? fromPlanet.name : "";
        inst.destSectorKey = InterplanetaryLogisticsSystem.sectorKey(destSector);
        inst.destPlanetName = toPlanet.name;
        inst.flightDurationSec = Math.max(20f, route.flightTimeSec);
        inst.flightElapsedSec = 0f;
        inst.ascentDv = route.ascentDv * torqueScale;
        inst.transferDv = route.transferDv * torqueScale;
        inst.landingDv = route.landingDv * torqueScale;
        inst.requiredDeltaV = route.totalDv;
        inst.dvBurned = 0f;
        inst.initialFuelUnits = snap.totalFuelUnits;
        inst.fuelDeficitUnits = projectedDeficit;
        inst.strandFraction = projectedDeficit > 0.1f
            ? OrbitalMechanics.findProgressForDv(inst.ascentDv, inst.transferDv, inst.landingDv, 0f, snap.availableDeltaV)
            : 1f;
        inst.colonizedLaunch = !destSector.hasBase();
        inst.ambushRisk = route.ambushRisk;
        inst.ambushSeverity = Mathf.lerp(1.45f, 0.65f, route.routeCaptureRatio);
        inst.engineThrottle = 1.0f;
        inst.design = snap;

        if(rescueTarget != null && rescueTarget.status == SpacecraftInstance.Status.STRANDED){
            inst.status = SpacecraftInstance.Status.RESCUE_IN_TRANSIT;
            inst.rescueTargetId = rescueTarget.id;
            inst.destSectorKey = rescueTarget.destSectorKey;
            inst.destPlanetName = rescueTarget.destPlanetName;
            inst.flightDurationSec = 150f;
            inst.fuelDeficitUnits = 0f;
        }else{
            inst.status = SpacecraftInstance.Status.IN_TRANSIT;
            inst.ambushPlanned = inst.ambushRisk > 0.001f && Mathf.chance(inst.ambushRisk);
            if(inst.ambushPlanned){
                float maxFrac = inst.fuelDeficitUnits > 0.1f ? Math.min(0.52f, inst.strandFraction - 0.08f) : 0.76f;
                if(maxFrac <= 0.24f){
                    inst.ambushPlanned = false;
                }else{
                    inst.ambushTriggerFrac = Mathf.random(0.22f, maxFrac);
                }
            }
        }
        return inst;
    }

    /**
     * Atomically launches a scanned DIY spacecraft directly from its dockyard (legacy/test helper).
     */
    public static @Nullable SpacecraftInstance launchFromDockyard(
        Building dock,
        SpacecraftBlueprint bp,
        String shipName,
        Sector destSector,
        boolean forceLaunch,
        @Nullable SpacecraftInstance rescueTarget
    ){
        if(dock == null || bp == null || !bp.isValidDesign() || destSector == null) return null;
        Planet fromPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : GalaxyPlanets.moon;
        Planet toPlanet = destSector.planet != null ? destSector.planet : fromPlanet;
        boolean isRescue = rescueTarget != null && rescueTarget.status == SpacecraftInstance.Status.STRANDED;
        if(!isRescue && (fromPlanet == null || toPlanet == null || fromPlanet == toPlanet)) return null;

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet, isRescue);
        if(!route.canForceLaunch()) return null;
        if(!forceLaunch && !route.isReadyForSafeLaunch()) return null;

        SpacecraftInstance inst = createFlightInstance(bp, shipName, fromPlanet, toPlanet, destSector, route, rescueTarget);

        fleet.add(inst);
        if(Vars.world != null && Vars.world.tiles != null){
            for(SpacecraftTileData td : bp.tiles){
                Tile t = Vars.world.tile(bp.originX + td.dx, bp.originY + td.dy);
                if(t != null && t.build != null && t.build != dock && t.build.block.name.equals(td.blockName)){
                    t.remove();
                }
            }
        }
        save();

        SpacecraftTransitEffect.spawnLaunch(inst.design, bp.originX, bp.originY);
        return inst;
    }

    /** Checks whether a spacecraft blueprint fits completely onto clear ground at (originTileX, originTileY). */
    public static boolean canPlaceShipAt(SpacecraftBlueprint bp, int originTileX, int originTileY){
        if(bp == null || bp.tiles.isEmpty() || Vars.world == null || Vars.world.tiles == null) return false;
        for(SpacecraftTileData td : bp.tiles){
            Block b = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(b == null) continue;
            int cx = originTileX + td.dx;
            int cy = originTileY + td.dy;
            int x0 = cx + b.sizeOffset;
            int y0 = cy + b.sizeOffset;
            for(int tx = x0; tx < x0 + b.size; tx++){
                for(int ty = y0; ty < y0 + b.size; ty++){
                    Tile t = Vars.world.tile(tx, ty);
                    if(t == null || t.solid() || t.block() != Blocks.air) return false;
                    if(t.floor() != null && t.floor().isDeep()) return false;
                }
            }
        }
        return true;
    }

    /** Spirals outward from (nearX, nearY) to find the nearest valid flat landing origin. */
    public static @Nullable Point2 findClearLandingOrigin(SpacecraftBlueprint bp, int nearX, int nearY){
        if(bp == null) return null;
        int ox0 = nearX - bp.width / 2;
        int oy0 = nearY - bp.height / 2;
        if(canPlaceShipAt(bp, ox0, oy0)) return new Point2(ox0, oy0);

        for(int radius = 1; radius <= 48; radius += 2){
            for(int dx = -radius; dx <= radius; dx += 2){
                for(int dy = -radius; dy <= radius; dy += 2){
                    if(Math.max(Math.abs(dx), Math.abs(dy)) < radius - 1) continue;
                    int tx = ox0 + dx;
                    int ty = oy0 + dy;
                    if(canPlaceShipAt(bp, tx, ty)){
                        return new Point2(tx, ty);
                    }
                }
            }
        }
        return null;
    }

    /**
     * Lands an orbiting spacecraft physically back onto the current map at (originTileX, originTileY):
     * applies reentry ablation (if landing in atmosphere without adequate heat shields),
     * removes the instance from orbit immediately, plays descent animation, and restores surviving modules + cargo.
     */
    public static boolean landShipAt(SpacecraftInstance ship, int originTileX, int originTileY, Team team){
        if(ship == null || ship.status != SpacecraftInstance.Status.ORBITING) return false;
        if(!canPlaceShipAt(ship.design, originTileX, originTileY)) return false;

        Planet toPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : Vars.content.planet(ship.destPlanetName);
        boolean hasAtmo = toPlanet != null && PlanetaryAtmosphereSystem.getPressureAtm(toPlanet) >= 0.15;

        // 1. Apply atmospheric reentry plasma ablation if under-shielded
        int ablatedCount = toPlanet != null ? OrbitalMechanics.applyReentryAblation(ship.design, toPlanet) : 0;

        // 2. Mark planet unlocked/landed, transfer player mech if aboard, & atomically remove ship from orbital queue
        if(toPlanet != null) markPlanetLanded(toPlanet);
        final boolean playerDisembarked = completePlayerDisembark(ship, toPlanet);
        fleet.remove(ship);
        save();

        final SpacecraftBlueprint finalBp = ship.design.copy();
        final String shipName = ship.name;
        final Planet finalToPlanet = toPlanet;
        SpacecraftTransitEffect.spawnLanding(finalBp, originTileX, originTileY, hasAtmo, () -> {
            placeShipModulesOnWorld(finalBp, originTileX, originTileY, team);
            if(playerDisembarked){
                if(isInCampaignSector() && Vars.player != null && Vars.player.dead() && !isRemoteOversightActive()){
                    Vars.player.checkSpawn();
                }
                notifyPlayer(trFmt("galaxy.space.msg.player-arrived",
                    "Arrived on {1} aboard {0}! Your mech has deployed.",
                    shipName, planetDisplayName(finalToPlanet)));
            }else if(ablatedCount > 0){
                notifyPlayer(trFmt("galaxy.space.msg.ablated",
                    "Spacecraft {0} suffered atmospheric reentry ablation ({1} unshielded modules damaged/lost)!",
                    shipName, ablatedCount));
            }else{
                notifyPlayer(trFmt("galaxy.space.msg.landed",
                    "Spacecraft {0} touched down safely!",
                    shipName));
            }
        });
        return true;
    }

    public static void placeShipModulesOnWorld(SpacecraftBlueprint bp, int originTileX, int originTileY, Team team){
        if(Vars.world == null || Vars.world.tiles == null || bp == null) return;
        Seq<Building> placedBuildings = new Seq<>();
        Seq<PowerNode.PowerNodeBuild> placedNodes = new Seq<>();
        Seq<SpacecraftTileData> placedNodeData = new Seq<>();

        // Pass 1: Place all hull modules + mounted turrets/walls/power/logistics & restore state
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;
            Tile tile = Vars.world.tile(originTileX + td.dx, originTileY + td.dy);
            if(tile == null) continue;
            tile.setBlock(blk, team, td.rotation);
            if(tile.build != null){
                placedBuildings.add(tile.build);
                tile.build.health = Math.max(1f, tile.build.maxHealth * Mathf.clamp(td.healthFrac, 0.05f, 1f));
                if(tile.build instanceof ItemTurret.ItemTurretBuild itb){
                    for(ObjectIntMap.Entry<String> e : td.items.entries()){
                        Item item = Vars.content.item(e.key);
                        if(item != null && e.value > 0){
                            int accept = itb.acceptStack(item, e.value, null);
                            if(accept > 0){
                                itb.handleStack(item, accept, null);
                            }
                        }
                    }
                }else if(tile.build.items != null){
                    boolean coreLinked = tile.build instanceof StorageBlock.StorageBuild sb && sb.linkedCore != null;
                    for(ObjectIntMap.Entry<String> e : td.items.entries()){
                        Item item = Vars.content.item(e.key);
                        if(item != null && e.value > 0){
                            if(coreLinked){
                                tile.build.items.add(item, e.value);
                            }else{
                                tile.build.items.set(item, e.value);
                            }
                        }
                    }
                }
                if(tile.build.liquids != null){
                    for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                        Liquid liq = Vars.content.liquid(e.key);
                        if(liq != null && e.value > 0.001f){
                            tile.build.liquids.set(liq, Math.min(blk.liquidCapacity, e.value));
                        }
                    }
                }
                if(tile.build.power != null && blk.consPower != null && blk.consPower.buffered){
                    tile.build.power.status = Mathf.clamp(td.powerStored, 0f, 1f);
                }
                if(td.configItem != null && !td.configItem.isEmpty()){
                    Item cfgItem = Vars.content.item(td.configItem);
                    if(cfgItem != null){
                        tile.build.configured(null, cfgItem);
                    }
                }
                if(tile.build instanceof PowerNode.PowerNodeBuild pnb){
                    placedNodes.add(pnb);
                    placedNodeData.add(td);
                }
            }
        }

        // Pass 2: Merge adjacent proximity power graphs immediately (even while world.isGenerating() is true)
        for(Building b : placedBuildings){
            if(b != null && b.isValid()){
                b.updateProximity();
            }
        }

        // Pass 3: Restore exact saved PowerNode links (or direct onboard fallback without relying on Vars.indexer)
        for(int i = 0; i < placedNodes.size; i++){
            PowerNode.PowerNodeBuild pnb = placedNodes.get(i);
            SpacecraftTileData td = placedNodeData.get(i);
            if(pnb == null || !pnb.isValid() || !(pnb.block instanceof PowerNode pn)) continue;

            if(td.powerLinks.size >= 2){
                for(int li = 0; li + 1 < td.powerLinks.size; li += 2){
                    int rx = td.powerLinks.get(li);
                    int ry = td.powerLinks.get(li + 1);
                    Building other = Vars.world.build(pnb.tileX() + rx, pnb.tileY() + ry);
                    if(other != null && other.power != null
                        && !pnb.power.links.contains(other.pos())
                        && pn.linkValid(pnb, other)){
                        pnb.configured(null, other.pos());
                    }
                }
            }else if(pnb.power.links.size == 0){
                for(Building other : placedBuildings){
                    if(other == null || other == pnb || other.power == null) continue;
                    if(pnb.power.links.size >= pn.maxNodes) break;
                    if(!pnb.power.links.contains(other.pos()) && pn.linkValid(pnb, other)){
                        pnb.configured(null, other.pos());
                    }
                }
            }
        }

        for(Building b : placedBuildings){
            if(b != null && b.isValid() && b.power != null && b.power.graph != null){
                b.power.graph.update();
            }
        }
    }

    /** Launches player directly into an uncaptured target sector to pioneer it via an orbiting DIY spacecraft! */
    public static boolean colonizeSectorWithShip(SpacecraftInstance ship, Sector targetSector){
        if(ship == null || targetSector == null || ship.status != SpacecraftInstance.Status.ORBITING) return false;
        if(targetSector.planet != null){
            markPlanetLanded(targetSector.planet);
        }
        ship.destSectorKey = InterplanetaryLogisticsSystem.sectorKey(targetSector);
        pendingColonizeShipId = ship.id;
        save();

        if(!Vars.headless && Vars.control != null){
            Sector origin = InterplanetaryLogisticsSystem.resolveSector(ship.originSectorKey);
            Vars.control.playSector(origin, targetSector);
        }
        return true;
    }

    private static void handleWorldLoadColonize(){
        if(pendingColonizeShipId == null || pendingColonizeShipId.isEmpty()) return;
        SpacecraftInstance ship = getById(pendingColonizeShipId);
        pendingColonizeShipId = "";
        save();
        if(ship == null || Vars.state == null || Vars.state.rules == null) return;

        Team team = Vars.state.rules.defaultTeam;
        CoreBlock.CoreBuild core = team.core();
        int nearX = core != null ? core.tileX() : Vars.world.width() / 2;
        int nearY = core != null ? core.tileY() : Vars.world.height() / 2;

        // First empty core items if needed? Add any overflow into core cleanly, or land intact ship nearby!
        Point2 spot = findClearLandingOrigin(ship.design, nearX + 10, nearY);
        if(spot == null) spot = findClearLandingOrigin(ship.design, nearX, nearY);
        if(spot != null){
            landShipAt(ship, spot.x, spot.y, team);
        }else if(core != null){
            // Fallback: unload all cargo safely into newly dropped core so nothing is lost
            Planet toPlanet = Vars.state.getPlanet();
            OrbitalMechanics.applyReentryAblation(ship.design, toPlanet);
            for(SpacecraftTileData td : ship.design.tiles){
                for(ObjectIntMap.Entry<String> e : td.items.entries()){
                    Item item = Vars.content.item(e.key);
                    if(item != null && e.value > 0) core.items.add(item, e.value);
                }
            }
            boolean playerDisembarked = completePlayerDisembark(ship, toPlanet);
            fleet.remove(ship);
            save();
            if(playerDisembarked){
                if(isInCampaignSector() && Vars.player != null && Vars.player.dead() && !isRemoteOversightActive()){
                    Vars.player.checkSpawn();
                }
                notifyPlayer(trFmt("galaxy.space.msg.player-arrived",
                    "Arrived on {1} aboard {0}! Your mech has deployed.",
                    ship.name, planetDisplayName(toPlanet)));
            }else{
                notifyPlayer("Cargo unloaded into core (landing zone obstructed).");
            }
        }
    }

    public static void abandonShip(SpacecraftInstance ship){
        if(ship == null) return;
        fleet.remove(ship);
        releasePadReservation(ship);
        handlePlayerShipLost(ship);
        save();
    }

    private static void notifyPlayer(String text){
        lastNotice = text;
        if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null){
            Vars.ui.hudfrag.showToast(text);
        }
    }

    private static String trFmt(String key, String fallback, Object... args){
        if(Core.bundle != null && Core.bundle.has(key)){
            return Core.bundle.format(key, args);
        }
        String s = fallback;
        for(int i = 0; i < args.length; i++){
            s = s.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return s;
    }

    public static void markDirty(){
        dirty = true;
        saveCooldown = 120f;
    }

    private static void flushIfDirty(){
        if(dirty) save();
    }

    public static void save(){
        if(Core.settings == null) return;
        dirty = false;
        saveCooldown = 0f;

        StringWriter sw = new StringWriter();
        JsonWriter jw = new JsonWriter(sw);
        jw.setOutputType(JsonWriter.OutputType.json);
        Json json = new Json(JsonWriter.OutputType.json);
        json.setWriter(jw);
        json.writeObjectStart();
        json.writeValue("nextId", nextIdSeq);
        json.writeValue("pendingCol", pendingColonizeShipId);
        json.writeValue("pPl", playerPlanetName);
        json.writeValue("pShip", playerAboardShipId);
        json.writeArrayStart("landed");
        for(String p : landedPlanets){
            json.writeValue(p);
        }
        json.writeArrayEnd();
        json.writeArrayStart("fleet");
        for(int i = 0; i < fleet.size; i++){
            fleet.get(i).writeJson(json);
        }
        json.writeArrayEnd();
        json.writeArrayStart("pads");
        for(PadStationRecord rec : new ObjectMap.Values<>(padStations)){
            if(rec != null && rec.padKey != null && !rec.padKey.isEmpty()){
                rec.writeJson(json);
            }
        }
        json.writeArrayEnd();
        json.writeObjectEnd();

        Core.settings.put(SETTINGS_KEY, sw.toString());
        Core.settings.forceSave();
    }

    public static void load(){
        fleet.clear();
        padStations.clear();
        landedPlanets.clear();
        pendingColonizeShipId = "";
        playerPlanetName = "";
        playerAboardShipId = "";
        if(Core.settings == null) return;

        String raw = Core.settings.getString(SETTINGS_KEY, "");
        if(raw == null || raw.isEmpty()) return;
        try{
            JsonValue root = new JsonReader().parse(raw);
            if(root == null) return;
            nextIdSeq = Math.max(1, root.getInt("nextId", 1));
            pendingColonizeShipId = root.getString("pendingCol", "");
            playerPlanetName = root.getString("pPl", "");
            playerAboardShipId = root.getString("pShip", "");
            JsonValue lArr = root.get("landed");
            if(lArr != null){
                for(JsonValue c = lArr.child; c != null; c = c.next){
                    String p = c.asString();
                    if(p != null && !p.isEmpty()) landedPlanets.add(p);
                }
            }
            JsonValue fArr = root.get("fleet");
            if(fArr != null){
                for(JsonValue c = fArr.child; c != null; c = c.next){
                    SpacecraftInstance inst = SpacecraftInstance.readJson(c);
                    if(!inst.id.isEmpty()) fleet.add(inst);
                }
            }
            JsonValue pArr = root.get("pads");
            if(pArr != null){
                for(JsonValue c = pArr.child; c != null; c = c.next){
                    PadStationRecord rec = PadStationRecord.readJson(c);
                    if(!rec.padKey.isEmpty()) padStations.put(rec.padKey, rec);
                }
            }
            validatePlayerPresenceIntegrity();
        }catch(Throwable t){
            Log.err("Failed to parse spacecraft fleet settings; resetting safely", t);
        }
    }

    /** Test-only reset helper. */
    public static void resetForTest(){
        fleet.clear();
        padStations.clear();
        landedPlanets.clear();
        pendingColonizeShipId = "";
        playerPlanetName = "";
        playerAboardShipId = "";
        lastRemoteWarnTime = -999f;
        lastNotice = "";
        nextIdSeq = 1;
        shuttleSimAccum = 0f;
        dirty = false;
        if(Core.settings != null){
            Core.settings.remove(SETTINGS_KEY);
        }
    }
}
