package galaxy.spacecraft.model;

import arc.struct.*;
import arc.util.*;
import arc.util.serialization.*;

/**
 * Complete physical & structural snapshot of an assembled DIY spacecraft scanned from a dockyard.
 */
public class SpacecraftBlueprint{
    public int originX, originY, width, height;
    public int commandTier = 0, maxSpan = 0, navRange = 0;
    public int commandDx = 0, commandDy = 0;

    public float dryMass, fuelMass, cargoMass, wetMass;
    public float comX, comY, cotX;
    public float rawTorqueOffset, rcsAuthority, torqueRatio;

    public float totalThrustKn;
    public float twr;
    public float effectiveIsp;
    public float availableDeltaV;
    public float totalFuelUnits;

    public float leadingShieldCoverage;
    public float totalHeatResist;
    public int turretCount;
    public float defenseRating;

    public final Seq<String> errors = new Seq<>();
    public final Seq<String> warnings = new Seq<>();
    public final IntSeq errorTilePositions = new IntSeq();
    public final Seq<SpacecraftTileData> tiles = new Seq<>();

    public boolean isValidDesign(){
        return errors.isEmpty() && tiles.size > 0 && commandTier > 0;
    }

    public int totalCargoItems(){
        int total = 0;
        for(SpacecraftTileData td : tiles){
            total += td.totalItems();
        }
        return total;
    }

    public SpacecraftBlueprint copy(){
        SpacecraftBlueprint c = new SpacecraftBlueprint();
        c.originX = originX;
        c.originY = originY;
        c.width = width;
        c.height = height;
        c.commandTier = commandTier;
        c.maxSpan = maxSpan;
        c.navRange = navRange;
        c.commandDx = commandDx;
        c.commandDy = commandDy;
        c.dryMass = dryMass;
        c.fuelMass = fuelMass;
        c.cargoMass = cargoMass;
        c.wetMass = wetMass;
        c.comX = comX;
        c.comY = comY;
        c.cotX = cotX;
        c.rawTorqueOffset = rawTorqueOffset;
        c.rcsAuthority = rcsAuthority;
        c.torqueRatio = torqueRatio;
        c.totalThrustKn = totalThrustKn;
        c.twr = twr;
        c.effectiveIsp = effectiveIsp;
        c.availableDeltaV = availableDeltaV;
        c.totalFuelUnits = totalFuelUnits;
        c.leadingShieldCoverage = leadingShieldCoverage;
        c.totalHeatResist = totalHeatResist;
        c.turretCount = turretCount;
        c.defenseRating = defenseRating;
        for(SpacecraftTileData td : tiles){
            c.tiles.add(td.copy());
        }
        return c;
    }

    public void writeJson(Json json){
        writeJson(json, null);
    }

    public void writeJson(Json json, String fieldName){
        if(fieldName != null) json.writeObjectStart(fieldName);
        else json.writeObjectStart();
        json.writeValue("w", width);
        json.writeValue("h", height);
        json.writeValue("ct", commandTier);
        json.writeValue("ms", maxSpan);
        json.writeValue("nr", navRange);
        json.writeValue("cdx", commandDx);
        json.writeValue("cdy", commandDy);
        json.writeValue("dm", dryMass);
        json.writeValue("fm", fuelMass);
        json.writeValue("cm", cargoMass);
        json.writeValue("wm", wetMass);
        json.writeValue("comX", comX);
        json.writeValue("comY", comY);
        json.writeValue("cotX", cotX);
        json.writeValue("tr", torqueRatio);
        json.writeValue("rcs", rcsAuthority);
        json.writeValue("thr", totalThrustKn);
        json.writeValue("isp", effectiveIsp);
        json.writeValue("dv", availableDeltaV);
        json.writeValue("fu", totalFuelUnits);
        json.writeValue("lsc", leadingShieldCoverage);
        json.writeValue("hr", totalHeatResist);
        json.writeValue("tc", turretCount);
        json.writeValue("dr", defenseRating);
        json.writeArrayStart("tiles");
        for(SpacecraftTileData td : tiles){
            td.writeJson(json);
        }
        json.writeArrayEnd();
        json.writeObjectEnd();
    }

    public static SpacecraftBlueprint readJson(JsonValue val){
        SpacecraftBlueprint bp = new SpacecraftBlueprint();
        if(val == null) return bp;
        bp.width = val.getInt("w", 1);
        bp.height = val.getInt("h", 1);
        bp.commandTier = val.getInt("ct", 1);
        bp.maxSpan = val.getInt("ms", 11);
        bp.navRange = val.getInt("nr", 1);
        bp.commandDx = val.getInt("cdx", 0);
        bp.commandDy = val.getInt("cdy", 0);
        bp.dryMass = val.getFloat("dm", 10f);
        bp.fuelMass = val.getFloat("fm", 0f);
        bp.cargoMass = val.getFloat("cm", 0f);
        bp.wetMass = val.getFloat("wm", bp.dryMass);
        bp.comX = val.getFloat("comX", bp.width / 2f);
        bp.comY = val.getFloat("comY", bp.height / 2f);
        bp.cotX = val.getFloat("cotX", bp.comX);
        bp.torqueRatio = val.getFloat("tr", 0f);
        bp.rcsAuthority = val.getFloat("rcs", 0f);
        bp.totalThrustKn = val.getFloat("thr", 0f);
        bp.effectiveIsp = val.getFloat("isp", 260f);
        bp.availableDeltaV = val.getFloat("dv", 0f);
        bp.totalFuelUnits = val.getFloat("fu", 0f);
        bp.leadingShieldCoverage = val.getFloat("lsc", 0f);
        bp.totalHeatResist = val.getFloat("hr", 0f);
        bp.turretCount = Math.max(0, val.getInt("tc", 0));
        bp.defenseRating = Math.max(0f, val.getFloat("dr", 0f));
        JsonValue arr = val.get("tiles");
        if(arr != null){
            for(JsonValue c = arr.child; c != null; c = c.next){
                bp.tiles.add(SpacecraftTileData.readJson(c));
            }
        }
        return bp;
    }
}
