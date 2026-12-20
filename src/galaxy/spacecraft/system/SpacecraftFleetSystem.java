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
                    notifyPlayer(trFmt("galaxy.space.msg.arrived",
                        "Spacecraft {0} has arrived in orbit at {1} and is ready to land!",
                        ship.name, InterplanetaryLogisticsSystem.formatTarget(ship.destSectorKey)));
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
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                if(!OrbitalMechanics.isSupportedPropellant(liq)) continue;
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
            Fx.upgradeCore.at(pad.x, pad.y);
            Sounds.door.at(pad.x, pad.y);
        }
        return true;
    }

    /** Unloads a mounted spacecraft from a Rocket Launch Pad back onto nearby clear ground. */
    public static boolean unmountShipFromPad(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null || !pad.hasLoadedShip()) return false;
        SpacecraftBlueprint bp = pad.loadedShip;
        Point2 spot = findClearLandingOrigin(bp, pad.tileX(), pad.tileY());
        if(spot == null) return false;

        placeShipModulesOnWorld(bp, spot.x, spot.y, pad.team);
        pad.clearShip();
        if(!Vars.headless){
            Fx.placeBlock.at(pad.x, pad.y, pad.block.size);
        }
        return true;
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
        if(pad == null || !pad.hasLoadedShip() || destSector == null) return null;
        SpacecraftBlueprint bp = pad.loadedShip;
        Planet fromPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : GalaxyPlanets.moon;
        Planet toPlanet = destSector.planet != null ? destSector.planet : fromPlanet;

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet);
        if(!route.canForceLaunch()) return null;
        if(!forceLaunch && !route.isReadyForSafeLaunch()) return null;

        String finalName = (shipName != null && !shipName.trim().isEmpty()) ? shipName.trim() : pad.loadedShipName;
        SpacecraftInstance inst = createFlightInstance(bp, finalName, fromPlanet, toPlanet, destSector, route, rescueTarget);
        float startDrawSize = pad.rocketDrawSize();
        float padX = pad.x;
        float padY = pad.y;

        fleet.add(inst);
        pad.clearShipForLaunch();
        save();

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

        OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, toPlanet);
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
        Seq<PowerNode.PowerNodeBuild> placedNodes = new Seq<>();

        // Pass 1: Place all hull modules + mounted turrets/walls/power/logistics & restore state
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;
            Tile tile = Vars.world.tile(originTileX + td.dx, originTileY + td.dy);
            if(tile == null) continue;
            tile.setBlock(blk, team, td.rotation);
            if(tile.build != null){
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
                            tile.build.liquids.add(liq, Math.min(blk.liquidCapacity, e.value));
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
                }
            }
        }

        // Pass 2: Auto-link on-board power nodes to mounted turrets, solar panels, batteries & menders
        if(Vars.net != null){
            for(PowerNode.PowerNodeBuild pnb : placedNodes){
                if(pnb != null && pnb.isValid()){
                    pnb.placed();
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
