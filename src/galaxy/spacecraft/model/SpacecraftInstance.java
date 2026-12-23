package galaxy.spacecraft.model;

import arc.util.serialization.*;

/**
 * A persistent launched DIY spacecraft tracked across the star system by SpacecraftFleetSystem.
 */
public class SpacecraftInstance{
    public enum Status{
        IN_TRANSIT,
        UNDER_ATTACK,
        ORBITING,
        STRANDED,
        RESCUE_IN_TRANSIT
    }

    public String id = "";
    public String name = "Explorer-1";
    public Status status = Status.IN_TRANSIT;
    public String originSectorKey = "";
    public String originPlanetName = "";
    public String destSectorKey = "";
    public String destPlanetName = "";
    public String rescueTargetId = "";

    public float flightDurationSec = 25f;
    public float flightElapsedSec = 0f;
    public float requiredDeltaV = 0f;
    public float ascentDv = 0f;
    public float transferDv = 0f;
    public float landingDv = 0f;
    public float dvBurned = 0f;
    public float initialFuelUnits = 0f;
    public float fuelDeficitUnits = 0f;
    public float strandFraction = 1f;
    public boolean colonizedLaunch = false;
    public float ambushRisk = 0f;
    public boolean ambushPlanned = false;
    public boolean ambushTriggered = false;
    public float ambushTriggerFrac = -1f;
    public float ambushRemainingSec = 0f;
    public float ambushTotalSec = 25f;
    public float ambushSeverity = 1f;
    public int ambushModulesLost = 0;
    public float ambushSimTickAccum = 0f;
    public int ambushTotalWaves = 2;
    public int ambushWavesSpawned = 0;
    public float ambushNextWaveSec = 0f;
    /** Player-controlled main engine throttle in [0.0, 1.0]. 0 = engine cutoff & zero fuel burn. */
    public float engineThrottle = 1.0f;
    /** True if the player's physical mech is riding aboard this spacecraft. */
    public boolean carriesPlayer = false;
    /** Optional launch/target Rocket Launch Pad keys for automated shuttle logistics. */
    public String originPadKey = "";
    public String destPadKey = "";
    /** Optional automated shuttle schedule (null for regular manual flights). */
    public @arc.util.Nullable SpacecraftShuttleRoute shuttle = null;
    public SpacecraftBlueprint design = new SpacecraftBlueprint();

    public boolean isAutomatedShuttle(){
        return shuttle != null && shuttle.enabled && shuttle.isValidBinding();
    }

    public float effectiveThrottle(){
        if(status == Status.STRANDED || status == Status.ORBITING) return 0f;
        return Math.max(0f, Math.min(1f, engineThrottle));
    }

    public float progress(){
        if(flightDurationSec <= 0.01f) return 1f;
        return Math.max(0f, Math.min(1f, flightElapsedSec / flightDurationSec));
    }

    public float remainingSec(){
        float rem = Math.max(0f, flightDurationSec - flightElapsedSec);
        if(status == Status.IN_TRANSIT || status == Status.RESCUE_IN_TRANSIT){
            float thr = effectiveThrottle();
            if(thr <= 0.005f) return -1f;
            return rem / thr;
        }
        return rem;
    }

    public float fuelRatio(){
        if(design == null) return 0f;
        if(initialFuelUnits <= 0.01f) return design.totalFuelUnits > 0.01f ? 1f : 0f;
        return Math.max(0f, Math.min(1f, design.totalFuelUnits / initialFuelUnits));
    }

    public void writeJson(Json json){
        json.writeObjectStart();
        json.writeValue("id", id);
        json.writeValue("name", name);
        json.writeValue("st", status.name());
        json.writeValue("orig", originSectorKey);
        json.writeValue("op", originPlanetName);
        json.writeValue("dest", destSectorKey);
        json.writeValue("dp", destPlanetName);
        json.writeValue("rt", rescueTargetId);
        json.writeValue("dur", flightDurationSec);
        json.writeValue("el", flightElapsedSec);
        json.writeValue("rdv", requiredDeltaV);
        json.writeValue("adv", ascentDv);
        json.writeValue("tdv", transferDv);
        json.writeValue("ldv", landingDv);
        json.writeValue("dvb", dvBurned);
        json.writeValue("ifu", initialFuelUnits);
        json.writeValue("fdef", fuelDeficitUnits);
        json.writeValue("sf", strandFraction);
        json.writeValue("col", colonizedLaunch);
        json.writeValue("ar", ambushRisk);
        json.writeValue("ap", ambushPlanned);
        json.writeValue("at", ambushTriggered);
        json.writeValue("atf", ambushTriggerFrac);
        json.writeValue("arem", ambushRemainingSec);
        json.writeValue("atot", ambushTotalSec);
        json.writeValue("asev", ambushSeverity);
        json.writeValue("alost", ambushModulesLost);
        json.writeValue("atw", ambushTotalWaves);
        json.writeValue("aws", ambushWavesSpawned);
        json.writeValue("anw", ambushNextWaveSec);
        json.writeValue("thr", engineThrottle);
        json.writeValue("cp", carriesPlayer);
        if(originPadKey != null && !originPadKey.isEmpty()) json.writeValue("opk", originPadKey);
        if(destPadKey != null && !destPadKey.isEmpty()) json.writeValue("dpk", destPadKey);
        if(shuttle != null){
            shuttle.writeJson(json, "sh");
        }
        design.writeJson(json, "bp");
        json.writeObjectEnd();
    }

    public static SpacecraftInstance readJson(JsonValue val){
        SpacecraftInstance s = new SpacecraftInstance();
        if(val == null) return s;
        s.id = val.getString("id", "");
        s.name = val.getString("name", "Explorer");
        try{
            s.status = Status.valueOf(val.getString("st", Status.ORBITING.name()));
        }catch(IllegalArgumentException e){
            s.status = Status.ORBITING;
        }
        s.originSectorKey = val.getString("orig", "");
        s.originPlanetName = val.getString("op", "");
        s.destSectorKey = val.getString("dest", "");
        s.destPlanetName = val.getString("dp", "");
        s.rescueTargetId = val.getString("rt", "");
        s.flightDurationSec = val.getFloat("dur", 25f);
        s.flightElapsedSec = val.getFloat("el", 0f);
        s.requiredDeltaV = val.getFloat("rdv", 0f);
        boolean hasRealtimeBurn = val.has("dvb");
        if(val.has("adv") || val.has("tdv") || val.has("ldv")){
            s.ascentDv = Math.max(0f, val.getFloat("adv", 0f));
            s.transferDv = Math.max(0f, val.getFloat("tdv", 0f));
            s.landingDv = Math.max(0f, val.getFloat("ldv", 0f));
        }else if(s.requiredDeltaV > 0.01f){
            s.ascentDv = s.requiredDeltaV * 0.45f;
            s.transferDv = s.requiredDeltaV * 0.35f;
            s.landingDv = s.requiredDeltaV * 0.20f;
        }
        s.design = SpacecraftBlueprint.readJson(val.get("bp"));
        if(hasRealtimeBurn){
            s.dvBurned = Math.max(0f, val.getFloat("dvb", 0f));
            s.initialFuelUnits = Math.max(0f, val.getFloat("ifu", s.design.totalFuelUnits));
        }else{
            // Legacy save compatibility: prior versions deducted the entire trip's fuel upfront on launch
            s.dvBurned = s.requiredDeltaV;
            s.initialFuelUnits = s.design.totalFuelUnits;
        }
        s.fuelDeficitUnits = val.getFloat("fdef", 0f);
        s.strandFraction = val.getFloat("sf", 1f);
        s.colonizedLaunch = val.getBoolean("col", false);
        s.ambushRisk = val.getFloat("ar", 0f);
        s.ambushPlanned = val.getBoolean("ap", false);
        s.ambushTriggered = val.getBoolean("at", false);
        s.ambushTriggerFrac = val.getFloat("atf", -1f);
        s.ambushRemainingSec = val.getFloat("arem", 0f);
        s.ambushTotalSec = Math.max(1f, val.getFloat("atot", 25f));
        s.ambushSeverity = Math.max(0.25f, val.getFloat("asev", 1f));
        // Note: legacy "aev" (ambushEvaded) is intentionally ignored for backward save compatibility
        s.ambushModulesLost = Math.max(0, val.getInt("alost", 0));
        s.ambushTotalWaves = Math.max(1, val.getInt("atw", 2));
        s.ambushWavesSpawned = Math.max(0, val.getInt("aws", 0));
        s.ambushNextWaveSec = Math.max(0f, val.getFloat("anw", 0f));
        s.engineThrottle = Math.max(0f, Math.min(1f, val.getFloat("thr", 1.0f)));
        s.carriesPlayer = val.getBoolean("cp", false);
        s.originPadKey = val.getString("opk", "");
        s.destPadKey = val.getString("dpk", "");
        if(val.has("sh")){
            s.shuttle = SpacecraftShuttleRoute.readJson(val.get("sh"));
        }
        return s;
    }
}
