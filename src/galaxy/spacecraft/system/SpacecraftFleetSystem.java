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
import mindustry.world.blocks.storage.*;

import java.io.*;

/**
 * Persistent global spacecraft fleet ledger, mission simulation, reentry ablation,
 * rescue missions, and planet colonization gatekeeper (3.B).
 */
public class SpacecraftFleetSystem{
    private static final String SETTINGS_KEY = "galaxy-spacecraft-fleet-v1";

    private static final Seq<SpacecraftInstance> fleet = new Seq<>();
    private static final ObjectSet<String> landedPlanets = new ObjectSet<>();
    private static String pendingColonizeShipId = "";
    private static String lastNotice = "";
    private static int nextIdSeq = 1;

    private static boolean initialized = false;
    private static boolean dirty = false;
    private static float saveCooldown = 0f;

    public static void init(){
        if(initialized) return;
        initialized = true;

        load();

        Events.on(WorldLoadEvent.class, e -> handleWorldLoadColonize());
        Events.on(SaveWriteEvent.class, e -> flushIfDirty());
        Events.on(StateChangeEvent.class, e -> flushIfDirty());

        Events.run(Trigger.update, () -> {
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
                ship.flightElapsedSec += dtSec;
                if(ship.ambushPlanned && !ship.ambushTriggered && ship.progress() >= ship.ambushTriggerFrac){
                    triggerAmbush(ship);
                    continue;
                }
                if(ship.fuelDeficitUnits > 0.1f && ship.progress() >= ship.strandFraction){
                    ship.status = SpacecraftInstance.Status.STRANDED;
                    ship.flightElapsedSec = ship.flightDurationSec * ship.strandFraction;
                    notifyPlayer(trFmt("galaxy.space.msg.stranded",
                        "Mayday! Spacecraft {0} ran out of fuel mid-flight and is stranded in deep space (needs {1} fuel rescue)!",
                        ship.name, Math.round(ship.fuelDeficitUnits)));
                    save();
                    continue;
                }
                if(ship.flightElapsedSec >= ship.flightDurationSec){
                    ship.flightElapsedSec = ship.flightDurationSec;
                    ship.status = SpacecraftInstance.Status.ORBITING;
                    notifyPlayer(trFmt("galaxy.space.msg.arrived",
                        "Spacecraft {0} has arrived in orbit at {1} and is ready to land!",
                        ship.name, InterplanetaryLogisticsSystem.formatTarget(ship.destSectorKey)));
                    save();
                }
            }else if(ship.status == SpacecraftInstance.Status.UNDER_ATTACK){
                ship.flightElapsedSec = Math.min(ship.flightDurationSec * 0.96f,
                    ship.flightElapsedSec + dtSec * (ship.ambushEvaded ? 0.65f : 0.25f));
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
                ship.flightElapsedSec += dtSec;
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
    }

    /** Triggers an enemy interception ambush on an in-transit spacecraft. */
    public static void triggerAmbush(SpacecraftInstance ship){
        if(ship == null) return;
        ship.ambushPlanned = false;
        ship.ambushTriggered = true;
        ship.status = SpacecraftInstance.Status.UNDER_ATTACK;
        ship.ambushTotalSec = 25f;
        ship.ambushRemainingSec = 25f;
        ship.ambushEvaded = false;
        ship.ambushModulesLost = 0;
        ship.ambushSimTickAccum = 0f;
        notifyPlayer(trFmt("galaxy.space.msg.ambush-start",
            "ALERT: Spacecraft {0} is under enemy ambush in deep space! Enter Space View to defend or burn fuel to evade!",
            ship.name));
        save();
    }

    /** Consumes 12% stored fuel for an emergency evasive burn, sharply reducing raid duration & background damage. */
    public static boolean triggerEvasiveBurn(SpacecraftInstance ship){
        if(ship == null || ship.status != SpacecraftInstance.Status.UNDER_ATTACK || ship.ambushEvaded) return false;
        if(ship.design != null){
            ObjectFloatMap<String> next = new ObjectFloatMap<>();
            for(SpacecraftTileData td : ship.design.tiles){
                next.clear();
                for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                    float rem = Math.max(0f, e.value * 0.88f);
                    if(rem > 0.01f) next.put(e.key, rem);
                }
                td.liquids.clear();
                td.liquids.putAll(next);
            }
            recalcFuelUnits(ship.design);
        }
        ship.ambushEvaded = true;
        ship.ambushRemainingSec = Math.max(3f, ship.ambushRemainingSec * 0.40f);
        notifyPlayer(trFmt("galaxy.space.msg.ambush-evade",
            "{0} executed emergency evasive burn! Raiders are losing lock.",
            ship.name));
        save();
        return true;
    }

    /** Resolves ambush victory / escape and resumes interplanetary cruise. */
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
        notifyPlayer(trFmt("galaxy.space.msg.ambush-destroyed",
            "MAYDAY LOST: Spacecraft {0} was destroyed in deep-space ambush!",
            ship.name));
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
            }else if(blk instanceof SpacecraftModuleBlock mb
                && (mb.moduleCategory == SpacecraftModuleBlock.ModuleCategory.HULL
                    || mb.moduleCategory == SpacecraftModuleBlock.ModuleCategory.HEAT_SHIELD)){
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
        float tierDefense = ship.design.commandTier >= 3 ? 2.0f : (ship.design.commandTier == 2 ? 1.45f : 1.0f);
        float evadeMul = ship.ambushEvaded ? 0.45f : 1.0f;
        float sev = Math.max(0.4f, ship.ambushSeverity);
        float dmgFrac = Mathf.random(0.16f, 0.34f) * sev * evadeMul / tierDefense;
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
        if(bp == null) return;
        float sum = 0f;
        for(SpacecraftTileData td : bp.tiles){
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                sum += Math.max(0f, e.value);
            }
        }
        bp.totalFuelUnits = sum;
    }

    private static void refuelStrandedShip(SpacecraftInstance rescuer, SpacecraftInstance stranded){
        // Transfer 50% of rescuer's stored fuel (minimum 300 emergency fuel generated if T3 warp core) into stranded tanks
        String emergencyLiquid = Liquids.oil.name;
        float transferred = 0f;
        for(SpacecraftTileData td : rescuer.design.tiles){
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                if(e.value > 20f){
                    float give = e.value * 0.45f;
                    e.value -= give;
                    transferred += give;
                    emergencyLiquid = e.key;
                }
            }
        }
        float emergencyCredit = Math.max(transferred, Math.max(300f, stranded.fuelDeficitUnits * 0.5f));
        for(SpacecraftTileData td : stranded.design.tiles){
            Block b = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(b instanceof SpacecraftTankBlock){
                float add = Math.min(b.liquidCapacity, emergencyCredit);
                if(add > 0f){
                    td.liquids.put(emergencyLiquid, add);
                    emergencyCredit -= add;
                }
            }
        }
    }

    /**
     * Atomically launches a scanned DIY spacecraft from its dockyard:
     * burns flight propellant, removes all ship blocks from the ground, registers the instance in fleet,
     * spawns the ascending launch visual, and immediately persists Core.settings.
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

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet);
        if(!route.canForceLaunch()) return null;
        if(!forceLaunch && !route.isReadyForSafeLaunch()) return null;

        // 1. Copy snapshot and burn propellant
        SpacecraftBlueprint snap = bp.copy();
        float deficit = OrbitalMechanics.consumeFuelForFlight(snap, fromPlanet, route.totalDv);

        SpacecraftInstance inst = new SpacecraftInstance();
        inst.id = "SHIP-" + Integer.toHexString(nextIdSeq++).toUpperCase();
        inst.name = (shipName != null && !shipName.trim().isEmpty()) ? shipName.trim() : inst.id;
        inst.originSectorKey = InterplanetaryLogisticsSystem.sectorKey(Vars.state != null ? Vars.state.getSector() : null);
        inst.originPlanetName = fromPlanet != null ? fromPlanet.name : "";
        inst.destSectorKey = InterplanetaryLogisticsSystem.sectorKey(destSector);
        inst.destPlanetName = toPlanet.name;
        inst.flightDurationSec = Math.max(20f, route.flightTimeSec);
        inst.flightElapsedSec = 0f;
        inst.requiredDeltaV = route.totalDv;
        inst.fuelDeficitUnits = deficit;
        inst.strandFraction = deficit > 0.1f ? 0.60f : 1f;
        inst.colonizedLaunch = !destSector.hasBase();
        inst.ambushRisk = route.ambushRisk;
        inst.ambushSeverity = Mathf.lerp(1.45f, 0.65f, route.routeCaptureRatio);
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

        // 2. Atomically add to persistent ledger and clear physical blocks from map
        fleet.add(inst);
        if(Vars.world != null && Vars.world.tiles != null){
            for(SpacecraftTileData td : bp.tiles){
                Tile t = Vars.world.tile(bp.originX + td.dx, bp.originY + td.dy);
                if(t != null && t.build != null && t.build.block instanceof SpacecraftModuleBlock){
                    t.remove();
                }
            }
        }
        save();

        // 3. Spawn ascending entity animation
        SpacecraftTransitEffect.spawnLaunch(snap, bp.originX, bp.originY);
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

        // 2. Mark planet unlocked/landed & atomically remove ship from orbital queue before world placement
        if(toPlanet != null) markPlanetLanded(toPlanet);
        fleet.remove(ship);
        save();

        final SpacecraftBlueprint finalBp = ship.design.copy();
        final String shipName = ship.name;
        SpacecraftTransitEffect.spawnLanding(finalBp, originTileX, originTileY, hasAtmo, () -> {
            placeShipModulesOnWorld(finalBp, originTileX, originTileY, team);
            if(ablatedCount > 0){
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
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;
            Tile tile = Vars.world.tile(originTileX + td.dx, originTileY + td.dy);
            if(tile == null) continue;
            tile.setBlock(blk, team, td.rotation);
            if(tile.build != null){
                tile.build.health = Math.max(1f, tile.build.maxHealth * Mathf.clamp(td.healthFrac, 0.05f, 1f));
                if(tile.build.items != null){
                    for(ObjectIntMap.Entry<String> e : td.items.entries()){
                        Item item = Vars.content.item(e.key);
                        if(item != null && e.value > 0){
                            tile.build.items.set(item, e.value);
                        }
                    }
                }
                if(tile.build.liquids != null){
                    for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                        Liquid liq = Vars.content.liquid(e.key);
                        if(liq != null && e.value > 0.001f){
                            tile.build.liquids.add(liq, Math.min(blk.liquidCapacity, e.value));
                        }
                    }
                }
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
            fleet.remove(ship);
            save();
            notifyPlayer("Cargo unloaded into core (landing zone obstructed).");
        }
    }

    public static void abandonShip(SpacecraftInstance ship){
        if(ship == null) return;
        fleet.remove(ship);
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
        json.writeArrayStart("landed");
        for(String p : landedPlanets){
            json.writeValue(p);
        }
        json.writeArrayEnd();
        json.writeArrayStart("fleet");
        for(SpacecraftInstance s : fleet){
            s.writeJson(json);
        }
        json.writeArrayEnd();
        json.writeObjectEnd();

        Core.settings.put(SETTINGS_KEY, sw.toString());
        Core.settings.forceSave();
    }

    public static void load(){
        fleet.clear();
        landedPlanets.clear();
        pendingColonizeShipId = "";
        if(Core.settings == null) return;

        String raw = Core.settings.getString(SETTINGS_KEY, "");
        if(raw == null || raw.isEmpty()) return;
        try{
            JsonValue root = new JsonReader().parse(raw);
            if(root == null) return;
            nextIdSeq = Math.max(1, root.getInt("nextId", 1));
            pendingColonizeShipId = root.getString("pendingCol", "");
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
        }catch(Throwable t){
            Log.err("Failed to parse spacecraft fleet settings; resetting safely", t);
        }
    }

    /** Test-only reset helper. */
    public static void resetForTest(){
        fleet.clear();
        landedPlanets.clear();
        pendingColonizeShipId = "";
        lastNotice = "";
        nextIdSeq = 1;
        dirty = false;
        if(Core.settings != null){
            Core.settings.remove(SETTINGS_KEY);
        }
    }
}
