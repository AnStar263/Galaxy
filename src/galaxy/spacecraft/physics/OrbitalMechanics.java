package galaxy.spacecraft.physics;

import arc.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.type.*;
import mindustry.world.*;

/**
 * Aerospace physics & orbital flight planner for DIY spacecraft.
 * Integrates PlanetaryGravitySystem, PlanetaryAtmosphereSystem, and Planet orbital radii
 * to compute TWR, Tsiolkovsky delta-v, atmospheric Isp/thrust losses, and reentry ablation.
 */
public class OrbitalMechanics{
    public static final float G0 = 9.80665f;
    public static final float MIN_LAUNCH_TWR = 1.15f;
    public static final float MAX_TORQUE_RATIO = 0.28f;
    public static final float WARN_TORQUE_RATIO = 0.12f;
    public static final float ASCENT_END_FRAC = 0.18f;
    public static final float CRUISE_END_FRAC = 0.80f;

    public static class PropellantSpec{
        public final float thrustMul;
        public final float seaIsp;
        public final float vacIsp;
        public final float massPerUnit;
        public final boolean psionicOnly;

        public PropellantSpec(float thrustMul, float seaIsp, float vacIsp, float massPerUnit, boolean psionicOnly){
            this.thrustMul = thrustMul;
            this.seaIsp = seaIsp;
            this.vacIsp = vacIsp;
            this.massPerUnit = massPerUnit;
            this.psionicOnly = psionicOnly;
        }
    }

    public static class RouteAnalysis{
        public float ascentDv;
        public float transferDv;
        public float landingDv;
        public float torquePenaltyDv;
        public float totalDv;
        public float flightTimeSec;
        public float thermalLoad;
        public int requiredNavTier = 1;
        public float expectedAblationSeverity;
        public float routeCaptureRatio;
        public float ambushRisk;

        public boolean interplanetaryOk = true;
        public boolean navRangeOk;
        public boolean twrOk;
        public boolean dvOk;
        public boolean torqueOk;
        public boolean heatOk;
        public String blockReason = "";

        public boolean isReadyForSafeLaunch(){
            return interplanetaryOk && navRangeOk && twrOk && torqueOk && dvOk && heatOk;
        }

        /** Even if delta-v or heat shield is insufficient, strong-arm emergency launch is allowed if TWR/nav/torque pass! */
        public boolean canForceLaunch(){
            return interplanetaryOk && navRangeOk && twrOk && torqueOk;
        }
    }

    public static PropellantSpec getPropellantSpec(Liquid liq){
        if(liq == null) return null;
        if(liq == Liquids.oil) return new PropellantSpec(0.85f, 500f, 540f, 0.030f, false);
        if(liq == Liquids.hydrogen) return new PropellantSpec(0.95f, 640f, 700f, 0.022f, false);
        if(liq == GalaxyLiquids.fuel) return new PropellantSpec(1.10f, 680f, 740f, 0.028f, false);
        if(liq == GalaxyLiquids.thermiteFuel) return new PropellantSpec(1.45f, 860f, 940f, 0.032f, false);
        if(liq == GalaxyLiquids.psionicFluid) return new PropellantSpec(1.00f, 360f, 1420f, 0.026f, true);
        return null;
    }

    public static boolean isSupportedPropellant(Liquid liq){
        return getPropellantSpec(liq) != null;
    }

    /** Computes available thrust, Isp, mass breakdown, TWR, and Tsiolkovsky delta-v at the departure planet. */
    public static void computeBlueprintKinematics(SpacecraftBlueprint bp, Planet fromPlanet){
        float gRel = PlanetaryGravitySystem.getGravity(fromPlanet);
        double atmo = PlanetaryAtmosphereSystem.getPressureAtm(fromPlanet);
        float atmoFactor = Mathf.clamp((float)Math.min(2.0, atmo), 0f, 2f);
        computeBlueprintKinematics(bp, gRel, atmoFactor);
    }

    /** Computes available thrust, Isp, mass breakdown, TWR, and Tsiolkovsky delta-v for an explicit gravity & atmosphere. */
    public static void computeBlueprintKinematics(SpacecraftBlueprint bp, float gRel, float atmoFactor){
        atmoFactor = Mathf.clamp(atmoFactor, 0f, 2f);

        float fuelM = 0f;
        float cargoM = 0f;
        float fuelUnits = 0f;
        float chemFuelUnits = 0f;
        float psionicUnits = 0f;

        // Weighted chemical fuel properties
        float chemThrustSum = 0f, chemIspSum = 0f;

        for(SpacecraftTileData td : bp.tiles){
            for(ObjectIntMap.Entry<String> e : td.items.entries()){
                cargoM += Math.max(0, e.value) * 0.0018f;
            }
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                float amt = Math.max(0f, e.value);
                if(amt <= 0.001f) continue;
                Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                PropellantSpec sp = getPropellantSpec(liq);
                if(sp == null) continue;
                fuelUnits += amt;
                fuelM += amt * sp.massPerUnit;
                float localIsp = Mathf.lerp(sp.vacIsp, sp.seaIsp, Math.min(1f, atmoFactor));
                if(sp.psionicOnly){
                    psionicUnits += amt;
                }else{
                    chemFuelUnits += amt;
                    chemThrustSum += amt * sp.thrustMul;
                    chemIspSum += amt * localIsp;
                }
            }
        }

        float chemThrustMul = chemFuelUnits > 0.01f ? (chemThrustSum / chemFuelUnits) : 0f;
        float chemIsp = chemFuelUnits > 0.01f ? (chemIspSum / chemFuelUnits) : 0f;

        float totalThrust = 0f;
        float weightedIsp = 0f;
        float cotWeightedSum = 0f;

        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
            float centerDx = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
            float effThrust = 0f;
            float thrIsp = 0f;
            if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.CHEMICAL){
                if(chemFuelUnits > 0.01f){
                    float atmoDecay = Math.max(0.72f, 1f - atmoFactor * 0.12f);
                    effThrust = tb.baseThrustKn * chemThrustMul * atmoDecay * td.healthFrac;
                    thrIsp = chemIsp;
                }
            }else if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
                if(psionicUnits > 0.01f){
                    float atmoThrottle = Mathf.lerp(1f, 0.35f, Math.min(1f, atmoFactor));
                    effThrust = tb.baseThrustKn * atmoThrottle * td.healthFrac;
                    thrIsp = Mathf.lerp(1420f, 360f, Math.min(1f, atmoFactor));
                }
            }

            if(effThrust > 0f){
                totalThrust += effThrust;
                weightedIsp += effThrust * thrIsp;
                cotWeightedSum += effThrust * centerDx;
            }
        }

        bp.fuelMass = fuelM;
        bp.cargoMass = cargoM;
        bp.wetMass = Math.max(1f, bp.dryMass + fuelM + cargoM);
        bp.totalFuelUnits = fuelUnits;
        bp.totalThrustKn = totalThrust;
        bp.effectiveIsp = totalThrust > 0.01f ? (weightedIsp / totalThrust) : 0f;

        if(totalThrust > 0.01f){
            bp.cotX = cotWeightedSum / totalThrust;
            float rawOffset = Math.abs(bp.cotX - bp.comX);
            bp.rawTorqueOffset = rawOffset;
            bp.torqueRatio = rawOffset / Math.max(1f, bp.width * 0.5f);
        }else{
            bp.cotX = bp.comX;
            bp.rawTorqueOffset = 0f;
            bp.torqueRatio = 0f;
        }

        float weightKn = Math.max(0.1f, bp.wetMass * Math.max(0.05f, gRel) * G0);
        bp.twr = totalThrust / weightKn;

        float dryPlusCargo = Math.max(1f, bp.dryMass + cargoM);
        if(fuelM > 0.001f && bp.effectiveIsp > 1f){
            bp.availableDeltaV = bp.effectiveIsp * G0 * (float)Math.log(bp.wetMass / dryPlusCargo);
        }else{
            bp.availableDeltaV = 0f;
        }
    }

    /** Analyzes route delta-v, duration, torque stability, and atmospheric reentry heating from A -> B. */
    public static RouteAnalysis analyzeRoute(SpacecraftBlueprint bp, Planet fromPlanet, Planet toPlanet){
        return analyzeRoute(bp, fromPlanet, toPlanet, false);
    }

    /** Analyzes route delta-v, duration, torque stability, and atmospheric reentry heating from A -> B. */
    public static RouteAnalysis analyzeRoute(SpacecraftBlueprint bp, Planet fromPlanet, Planet toPlanet, boolean isRescue){
        computeBlueprintKinematics(bp, fromPlanet);
        RouteAnalysis r = new RouteAnalysis();
        r.interplanetaryOk = isRescue || (fromPlanet != null && toPlanet != null && fromPlanet != toPlanet);

        float gFrom = PlanetaryGravitySystem.getGravity(fromPlanet);
        double pFrom = PlanetaryAtmosphereSystem.getPressureAtm(fromPlanet);
        float gTo = PlanetaryGravitySystem.getGravity(toPlanet);
        double pTo = PlanetaryAtmosphereSystem.getPressureAtm(toPlanet);

        float atmoFrom = Mathf.clamp((float)Math.min(2.0, pFrom), 0f, 2f);
        r.ascentDv = gFrom * 1500f + atmoFrom * 500f;

        if(!r.interplanetaryOk){
            r.transferDv = 0f;
            r.flightTimeSec = 0f;
            r.requiredNavTier = 1;
        }else if(fromPlanet == toPlanet){
            r.transferDv = 800f;
            r.flightTimeSec = 150f;
            r.requiredNavTier = 1;
        }else if(fromPlanet != null && toPlanet != null && (fromPlanet.parent == toPlanet || toPlanet.parent == fromPlanet)){
            r.transferDv = 800f;
            r.flightTimeSec = 240f;
            r.requiredNavTier = 1;
        }else if(sameStarSystem(fromPlanet, toPlanet)){
            float rA = fromPlanet != null ? fromPlanet.orbitRadius : 10f;
            float rB = toPlanet != null ? toPlanet.orbitRadius : 20f;
            r.transferDv = 1600f + Math.min(1200f, Math.abs(rA - rB) * 65f);
            r.flightTimeSec = 480f;
            r.requiredNavTier = 2;
        }else{
            r.transferDv = 3200f;
            r.flightTimeSec = 720f;
            r.requiredNavTier = 3;
        }

        if(pTo >= 0.15){
            // Atmospheric aerobraking saves landing fuel, but generates plasma thermal load
            r.landingDv = 250f;
            r.thermalLoad = bp.wetMass * (float)Math.min(2.0, pTo) * 1.1f;
            if(bp.leadingShieldCoverage >= 0.75f && bp.totalHeatResist >= r.thermalLoad){
                r.expectedAblationSeverity = 0f;
                r.heatOk = true;
            }else{
                float covDef = Math.max(0f, 0.75f - bp.leadingShieldCoverage) / 0.75f;
                float resDef = r.thermalLoad > 0.01f ? Math.max(0f, (r.thermalLoad - bp.totalHeatResist) / r.thermalLoad) : 0f;
                r.expectedAblationSeverity = Mathf.clamp(Math.max(covDef, resDef), 0.15f, 1f);
                r.heatOk = false;
            }
        }else{
            // Vacuum propulsive soft landing
            r.landingDv = gTo * 1400f;
            r.thermalLoad = 0f;
            r.expectedAblationSeverity = 0f;
            r.heatOk = true;
        }

        float baseDv = r.ascentDv + r.transferDv + r.landingDv;
        r.torquePenaltyDv = bp.torqueRatio > WARN_TORQUE_RATIO ? baseDv * 0.12f : 0f;
        r.totalDv = baseDv + r.torquePenaltyDv;

        r.navRangeOk = bp.navRange >= r.requiredNavTier;
        r.twrOk = bp.twr >= MIN_LAUNCH_TWR;
        r.torqueOk = bp.torqueRatio <= MAX_TORQUE_RATIO;
        r.dvOk = bp.availableDeltaV >= r.totalDv;
        r.routeCaptureRatio = computeRouteCaptureRatio(fromPlanet, toPlanet);
        r.ambushRisk = computeAmbushChance(fromPlanet, toPlanet);

        if(!bp.isValidDesign()){
            r.blockReason = bp.errors.size > 0 ? bp.errors.first() : "Invalid design";
        }else if(!r.interplanetaryOk){
            r.blockReason = Core.bundle != null && Core.bundle.has("galaxy.space.err.same-planet")
                ? Core.bundle.get("galaxy.space.err.same-planet")
                : "Same-planet flights are disabled; select another planet";
        }else if(!r.navRangeOk){
            r.blockReason = "Nav tier T" + r.requiredNavTier + " required";
        }else if(!r.twrOk){
            r.blockReason = "TWR < 1.15";
        }else if(!r.torqueOk){
            r.blockReason = "CoM/CoT torque imbalance";
        }
        return r;
    }

    /** Computes fraction of sectors captured on a planet in [0, 1]. */
    public static float getPlanetCaptureRatio(@Nullable Planet planet){
        if(planet == null || planet.sectors == null || planet.sectors.isEmpty()) return 0f;
        int captured = 0;
        for(Sector s : planet.sectors){
            if(s != null && (s.isCaptured() || (s.info != null && s.info.wasCaptured && !s.isAttacked()))){
                captured++;
            }
        }
        return Mathf.clamp((float)captured / planet.sectors.size, 0f, 1f);
    }

    /** Weighted route security based on origin (35%) and destination (65%) planet capture coverage. */
    public static float computeRouteCaptureRatio(@Nullable Planet fromPlanet, @Nullable Planet toPlanet){
        if(fromPlanet == toPlanet) return getPlanetCaptureRatio(toPlanet);
        return Mathf.clamp(0.35f * getPlanetCaptureRatio(fromPlanet) + 0.65f * getPlanetCaptureRatio(toPlanet), 0f, 1f);
    }

    /**
     * Computes probability [0, 0.55] of an enemy deep-space raid during transit.
     * Higher sector conquest along the route lowers raid frequency, reaching 0% once 100% captured.
     */
    public static float computeAmbushChance(@Nullable Planet fromPlanet, @Nullable Planet toPlanet){
        float cap = computeRouteCaptureRatio(fromPlanet, toPlanet);
        if(cap >= 0.999f) return 0f;
        return Mathf.lerp(0.55f, 0.03f, Mathf.pow(cap, 0.85f));
    }

    /** Integrates the piecewise-linear delta-v required between progress fractions [p0, p1]. */
    public static float phaseDvDelta(float ascentDv, float transferDv, float landingDv, float p0, float p1){
        p0 = Mathf.clamp(p0, 0f, 1f);
        p1 = Mathf.clamp(p1, 0f, 1f);
        if(p1 <= p0) return 0f;
        float dv = 0f;
        float a = Math.max(0f, Math.min(p1, ASCENT_END_FRAC) - Math.max(p0, 0f));
        if(a > 0f) dv += a * (ascentDv / ASCENT_END_FRAC);
        float c = Math.max(0f, Math.min(p1, CRUISE_END_FRAC) - Math.max(p0, ASCENT_END_FRAC));
        if(c > 0f) dv += c * (transferDv / (CRUISE_END_FRAC - ASCENT_END_FRAC));
        float l = Math.max(0f, Math.min(p1, 1f) - Math.max(p0, CRUISE_END_FRAC));
        if(l > 0f) dv += l * (landingDv / (1f - CRUISE_END_FRAC));
        return dv;
    }

    /** Returns the progress fraction >= p0 at which targetDv has been expended across the 3 flight phases. */
    public static float findProgressForDv(float ascentDv, float transferDv, float landingDv, float p0, float targetDv){
        p0 = Mathf.clamp(p0, 0f, 1f);
        if(targetDv <= 0f) return p0;
        float rem = targetDv;

        if(p0 < ASCENT_END_FRAC){
            float availFrac = ASCENT_END_FRAC - p0;
            float segDv = availFrac * (ascentDv / ASCENT_END_FRAC);
            if(rem <= segDv + 0.001f){
                return segDv <= 0.001f ? ASCENT_END_FRAC : Math.min(ASCENT_END_FRAC, p0 + availFrac * (rem / segDv));
            }
            rem -= segDv;
            p0 = ASCENT_END_FRAC;
        }
        if(p0 < CRUISE_END_FRAC){
            float span = CRUISE_END_FRAC - ASCENT_END_FRAC;
            float availFrac = CRUISE_END_FRAC - p0;
            float segDv = availFrac * (transferDv / span);
            if(rem <= segDv + 0.001f){
                return segDv <= 0.001f ? CRUISE_END_FRAC : Math.min(CRUISE_END_FRAC, p0 + availFrac * (rem / segDv));
            }
            rem -= segDv;
            p0 = CRUISE_END_FRAC;
        }
        if(p0 < 1f){
            float span = 1f - CRUISE_END_FRAC;
            float availFrac = 1f - p0;
            float segDv = availFrac * (landingDv / span);
            if(rem <= segDv + 0.001f){
                return segDv <= 0.001f ? 1f : Math.min(1f, p0 + availFrac * (rem / segDv));
            }
        }
        return 1f;
    }

    /** Non-mutating Tsiolkovsky estimate of additional fuel units required to supply dvNeeded from current tanks. */
    public static float estimateFuelDeficit(SpacecraftBlueprint bp, Planet fromPlanet, float dvNeeded){
        float gRel = PlanetaryGravitySystem.getGravity(fromPlanet);
        double atmo = PlanetaryAtmosphereSystem.getPressureAtm(fromPlanet);
        return estimateFuelDeficitAt(bp, gRel, Mathf.clamp((float)Math.min(2.0, atmo), 0f, 2f), dvNeeded);
    }

    /** Non-mutating Tsiolkovsky estimate of additional fuel units required for explicit gravity & atmosphere. */
    public static float estimateFuelDeficitAt(SpacecraftBlueprint bp, float gRel, float atmoFactor, float dvNeeded){
        computeBlueprintKinematics(bp, gRel, atmoFactor);
        if(dvNeeded <= 0.1f) return 0f;
        if(bp.availableDeltaV >= dvNeeded) return 0f;

        float dryPlusCargo = Math.max(1f, bp.dryMass + bp.cargoMass);
        float isp = bp.effectiveIsp > 50f ? bp.effectiveIsp : 520f;
        float ve = Math.max(100f, isp * G0);
        double reqFuelMass = dryPlusCargo * Math.expm1(Math.min(4.0, dvNeeded / ve));
        double deficitMass = Math.max(0.0, reqFuelMass - bp.fuelMass);
        double avgMassPerUnit = (bp.totalFuelUnits > 0.1f && bp.fuelMass > 0.001f)
            ? (bp.fuelMass / bp.totalFuelUnits) : 0.028;
        float deficitUnits = (float)(deficitMass / Math.max(0.005, avgMassPerUnit));
        return Math.min(20000f, Math.max(1f, deficitUnits));
    }

    /** Burns the proportional fuel fraction required for dvBurned out of all stored propellants on the ship. */
    public static float consumeFuelForFlight(SpacecraftBlueprint bp, Planet fromPlanet, float dvBurned){
        float gRel = PlanetaryGravitySystem.getGravity(fromPlanet);
        double atmo = PlanetaryAtmosphereSystem.getPressureAtm(fromPlanet);
        return consumeFuelAt(bp, gRel, Mathf.clamp((float)Math.min(2.0, atmo), 0f, 2f), dvBurned);
    }

    /**
     * Burns the proportional fuel fraction required for dvBurned under explicit gravity & atmosphere.
     * Uses double-precision expm1 so continuous per-frame burning has negligible numerical drift.
     */
    public static float consumeFuelAt(SpacecraftBlueprint bp, float gRel, float atmoFactor, float dvBurned){
        computeBlueprintKinematics(bp, gRel, atmoFactor);
        if(dvBurned <= 0.0001f) return 0f;
        if(bp.wetMass <= 1f || bp.fuelMass <= 0.001f){
            return estimateFuelDeficitAt(bp, gRel, atmoFactor, dvBurned);
        }
        if(dvBurned > bp.availableDeltaV + 0.001f){
            float deficitUnits = estimateFuelDeficitAt(bp, gRel, atmoFactor, dvBurned);
            for(SpacecraftTileData td : bp.tiles){
                Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
                ObjectFloatMap<String> keep = new ObjectFloatMap<>();
                for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                    Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                    if(liq != null && !isSupportedPropellant(liq) && e.value > 0.01f){
                        keep.put(e.key, e.value);
                    }
                }
                td.liquids.clear();
                td.liquids.putAll(keep);
            }
            computeBlueprintKinematics(bp, gRel, atmoFactor);
            return Math.max(1f, deficitUnits);
        }

        // Required propellant mass from inverted Tsiolkovsky using high-precision expm1 for tiny per-frame steps
        double ve = Math.max(100.0, bp.effectiveIsp * G0);
        double burnedFrac = -Math.expm1(-dvBurned / ve);
        double targetPostMass = bp.wetMass * (1.0 - burnedFrac);
        double burnedFuelMass = Math.max(0.0, Math.min(bp.fuelMass, bp.wetMass - targetPostMass));
        float keepFrac = Mathf.clamp((float)(1.0 - (burnedFuelMass / bp.fuelMass)), 0f, 1f);

        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            ObjectFloatMap<String> next = new ObjectFloatMap<>();
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid liq = Vars.content != null ? Vars.content.liquid(e.key) : null;
                if(liq != null && !isSupportedPropellant(liq)){
                    if(e.value > 0.01f) next.put(e.key, e.value);
                    continue;
                }
                float rem = e.value * keepFrac;
                if(rem > 0.01f) next.put(e.key, rem);
            }
            td.liquids.clear();
            td.liquids.putAll(next);
        }
        computeBlueprintKinematics(bp, gRel, atmoFactor);
        return 0f;
    }

    /**
     * Applies real atmospheric reentry plasma ablation when landing on an atmosphere-bearing planet
     * with insufficient heat shield coverage or thermal resistance. Never destroys the command pod
     * unless severity reaches >= 0.98 with zero heat shields.
     */
    public static int applyReentryAblation(SpacecraftBlueprint bp, Planet toPlanet){
        double pTo = PlanetaryAtmosphereSystem.getPressureAtm(toPlanet);
        if(pTo < 0.15) return 0;

        float thermalLoad = bp.wetMass * (float)Math.min(2.0, pTo) * 1.1f;
        if(bp.leadingShieldCoverage >= 0.75f && bp.totalHeatResist >= thermalLoad){
            return 0;
        }

        float covDef = Math.max(0f, 0.75f - bp.leadingShieldCoverage) / 0.75f;
        float resDef = thermalLoad > 0.01f ? Math.max(0f, (thermalLoad - bp.totalHeatResist) / thermalLoad) : 0f;
        float severity = Mathf.clamp(Math.max(covDef, resDef), 0.15f, 1f);

        // Find top-most (highest dy) non-command, non-heat-shield tiles exposed to reentry shockwave
        Seq<SpacecraftTileData> candidates = new Seq<>();
        for(SpacecraftTileData td : bp.tiles){
            Block b = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(b instanceof SpacecraftCommandBlock) continue;
            if(b instanceof SpacecraftModuleBlock mb && mb.isHeatShield) continue;
            candidates.add(td);
        }
        // Sort highest dy first (outer leading edge takes plasma brunt)
        candidates.sort((a, b) -> Integer.compare(b.dy, a.dy));

        int hitCount = Math.max(1, Math.min(candidates.size, Math.round(candidates.size * severity * 0.45f)));
        int damagedOrDestroyed = 0;
        for(int i = 0; i < hitCount; i++){
            SpacecraftTileData td = candidates.get(i);
            float dmg = 0.45f + severity * 0.70f;
            td.healthFrac -= dmg;
            damagedOrDestroyed++;
            if(td.healthFrac <= 0.05f){
                bp.tiles.remove(td);
            }
        }
        return damagedOrDestroyed;
    }

    public static boolean sameStarSystem(Planet a, Planet b){
        if(a == null || b == null) return false;
        return rootStar(a) == rootStar(b);
    }

    private static Planet rootStar(Planet p){
        Planet cur = p;
        for(int i = 0; i < 8 && cur.parent != null; i++){
            cur = cur.parent;
        }
        return cur;
    }
}
