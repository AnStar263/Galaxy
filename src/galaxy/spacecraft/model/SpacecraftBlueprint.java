package galaxy.spacecraft.model;

import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.serialization.*;
import galaxy.spacecraft.blocks.*;
import mindustry.*;
import mindustry.world.*;

/**
 * Complete physical & structural snapshot of an assembled DIY spacecraft scanned from a dockyard.
 */
public class SpacecraftBlueprint{
    public static final int CURRENT_VERSION = 2;

    public int blueprintVersion = CURRENT_VERSION;
    public transient boolean migratedLegacyThrusters = false;
    public int originX, originY, width, height;
    public int commandTier = 0, maxSpan = 0, navRange = 0;
    public int commandDx = 0, commandDy = 0;

    public float dryMass, fuelMass, cargoMass, wetMass;
    public float comX, comY, cotX;
    public float rawTorqueOffset, torqueRatio;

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
        c.blueprintVersion = blueprintVersion;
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
        json.writeValue("bv", blueprintVersion);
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
        bp.blueprintVersion = val.getInt("bv", 1);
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
        if(bp.blueprintVersion < CURRENT_VERSION){
            migrateLegacyThrusterRotations(bp);
            bp.blueprintVersion = CURRENT_VERSION;
        }
        return bp;
    }

    private static boolean isLegacyThrusterTile(SpacecraftTileData td, Block blk){
        if(blk instanceof SpacecraftThrusterBlock) return true;
        if(td == null || td.blockName == null) return false;
        return td.blockName.equals("galaxy-spacecraft-chem-thruster")
            || td.blockName.equals("galaxy-spacecraft-psionic-thruster")
            || td.blockName.equals("spacecraft-chem-thruster")
            || td.blockName.equals("spacecraft-psionic-thruster");
    }

    /**
     * Migrates pre-V2.2.0 blueprints where thrusters had {@code rotate = false} (saved as r=0 meaning -Y downward)
     * to the 4-way rotation convention (r=3 for -Y downward), while preserving intentional V2.2.0 +X horizontal designs.
     */
    private static boolean migrateLegacyThrusterRotations(SpacecraftBlueprint bp){
        if(bp == null || bp.tiles.isEmpty()) return false;

        IntSet occupied = new IntSet();
        IntSet nonThrusterOccupied = new IntSet();
        Seq<SpacecraftTileData> thrusters = new Seq<>();

        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            boolean isThr = isLegacyThrusterTile(td, blk);
            int size = blk != null ? blk.size : (isThr ? 2 : 1);
            int off = blk != null ? blk.sizeOffset : 0;
            int x0 = td.dx + off;
            int y0 = td.dy + off;
            for(int tx = x0; tx < x0 + size; tx++){
                for(int ty = y0; ty < y0 + size; ty++){
                    int packed = Point2.pack(tx, ty);
                    occupied.add(packed);
                    if(!isThr){
                        nonThrusterOccupied.add(packed);
                    }
                }
            }
            if(isThr){
                thrusters.add(td);
            }
        }

        if(thrusters.isEmpty()) return false;
        for(SpacecraftTileData td : thrusters){
            if(Mathf.mod(td.rotation, 4) != 0) return false;
        }

        boolean allDownClear = true;
        boolean anyRightBlocked = false;
        boolean anyHasBlockAbove = false;
        boolean anyHasNonThrusterLeft = false;

        for(SpacecraftTileData td : thrusters){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            int size = blk != null ? blk.size : 2;
            int off = blk != null ? blk.sizeOffset : 0;
            int clearance = (blk instanceof SpacecraftThrusterBlock tb && tb.nozzleClearance > 0)
                ? tb.nozzleClearance : 3;
            int x0 = td.dx + off;
            int x1 = x0 + size - 1;
            int y0 = td.dy + off;
            int y1 = y0 + size - 1;

            for(int x = x0; x <= x1; x++){
                for(int step = 1; step <= clearance; step++){
                    if(occupied.contains(Point2.pack(x, y0 - step))){
                        allDownClear = false;
                    }
                }
                if(occupied.contains(Point2.pack(x, y1 + 1))){
                    anyHasBlockAbove = true;
                }
            }
            for(int y = y0; y <= y1; y++){
                for(int step = 1; step <= clearance; step++){
                    if(occupied.contains(Point2.pack(x1 + step, y))){
                        anyRightBlocked = true;
                    }
                }
                if(nonThrusterOccupied.contains(Point2.pack(x0 - 1, y))){
                    anyHasNonThrusterLeft = true;
                }
            }
        }

        if(allDownClear && (anyRightBlocked || anyHasBlockAbove || !anyHasNonThrusterLeft)){
            for(SpacecraftTileData td : thrusters){
                td.rotation = 3;
            }
            bp.migratedLegacyThrusters = true;
            return true;
        }
        return false;
    }
}
