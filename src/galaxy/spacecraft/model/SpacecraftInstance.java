package galaxy.spacecraft.model;

import arc.util.serialization.*;

/**
 * A persistent launched DIY spacecraft tracked across the star system by SpacecraftFleetSystem.
 */
public class SpacecraftInstance{
    public enum Status{
        IN_TRANSIT,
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
        s.design = SpacecraftBlueprint.readJson(val.get("bp"));
        return s;
    }
}
