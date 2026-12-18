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
    public boolean ambushEvaded = false;
    public int ambushModulesLost = 0;
    public float ambushSimTickAccum = 0f;
    public SpacecraftBlueprint design = new SpacecraftBlueprint();

    public float progress(){
        if(flightDurationSec <= 0.01f) return 1f;
        return Math.max(0f, Math.min(1f, flightElapsedSec / flightDurationSec));
    }

    public float remainingSec(){
        return Math.max(0f, flightDurationSec - flightElapsedSec);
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
        json.writeValue("aev", ambushEvaded);
        json.writeValue("alost", ambushModulesLost);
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
        s.ambushEvaded = val.getBoolean("aev", false);
        s.ambushModulesLost = Math.max(0, val.getInt("alost", 0));
        s.design = SpacecraftBlueprint.readJson(val.get("bp"));
        return s;
    }
}
