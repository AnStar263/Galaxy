package galaxy.spacecraft.model;

import arc.struct.*;
import arc.util.*;
import arc.util.serialization.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.physics.*;
import mindustry.*;
import mindustry.type.*;
import mindustry.world.*;

/**
 * Complete physical & structural snapshot of an assembled DIY spacecraft scanned from a dockyard.
 */
public class SpacecraftBlueprint{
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

    /** Total item storage capacity across all dedicated item storage blocks (Containers/Vaults) on the hull. */
    public int totalCargoCapacity(){
        if(Vars.content == null) return 0;
        int cap = 0;
        for(SpacecraftTileData td : tiles){
            Block blk = Vars.content.block(td.blockName);
            if(SpacecraftAssembler.isItemStorageBlock(blk)){
                cap += Math.max(0, blk.itemCapacity);
            }
        }
        return cap;
    }

    /** Current item count stored strictly inside dedicated cargo storage blocks (excludes turret ammo). */
    public int totalStorageCargoItems(){
        if(Vars.content == null) return 0;
        int sum = 0;
        for(SpacecraftTileData td : tiles){
            Block blk = Vars.content.block(td.blockName);
            if(SpacecraftAssembler.isItemStorageBlock(blk)){
                sum += td.totalItems();
            }
        }
        return sum;
    }

    /**
     * Loads up to {@code maxAmount} of {@code itemName} into the spacecraft's dedicated item storage
     * blocks without exceeding each block's real per-item or total storage cap.
     * Returns the exact number of items inserted.
     */
    public int loadCargoItem(String itemName, int maxAmount){
        if(itemName == null || itemName.isEmpty() || maxAmount <= 0 || Vars.content == null) return 0;
        int remaining = maxAmount;
        for(SpacecraftTileData td : tiles){
            if(remaining <= 0) break;
            Block blk = Vars.content.block(td.blockName);
            if(!SpacecraftAssembler.isItemStorageBlock(blk)) continue;
            // Respect per-item cap (blk.itemCapacity) and prevent overstuffing a single storage block past 2x cap total
            int existingItem = td.items.get(itemName, 0);
            int perItemRoom = Math.max(0, blk.itemCapacity - existingItem);
            int totalRoom = Math.max(0, blk.itemCapacity - td.totalItems());
            int room = Math.min(perItemRoom, totalRoom);
            if(room <= 0) continue;
            int add = Math.min(room, remaining);
            td.items.put(itemName, existingItem + add);
            remaining -= add;
        }
        return maxAmount - remaining;
    }

    /**
     * Unloads all items from dedicated cargo storage blocks (leaving turret ammo untouched)
     * into {@code destOut}. Returns total number of items unloaded.
     */
    public int unloadAllCargoItems(ObjectIntMap<String> destOut){
        if(Vars.content == null) return 0;
        int unloaded = 0;
        for(SpacecraftTileData td : tiles){
            Block blk = Vars.content.block(td.blockName);
            if(!SpacecraftAssembler.isItemStorageBlock(blk)) continue;
            if(td.items.size == 0) continue;
            for(ObjectIntMap.Entry<String> e : td.items.entries()){
                if(e.value > 0){
                    if(destOut != null){
                        destOut.put(e.key, destOut.get(e.key, 0) + e.value);
                    }
                    unloaded += e.value;
                }
            }
            td.items.clear();
        }
        return unloaded;
    }

    /** Total propellant capacity across onboard liquid storage blocks not holding non-propellant liquids (e.g. cryofluid). */
    public float totalPropellantCapacity(){
        if(Vars.content == null) return 0f;
        float cap = 0f;
        for(SpacecraftTileData td : tiles){
            Block blk = Vars.content.block(td.blockName);
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            if(holdsNonPropellantLiquid(td)) continue;
            cap += blk.liquidCapacity;
        }
        return cap;
    }

    /**
     * Refuels onboard propellant tanks with up to {@code maxAmount} of {@code liquidName}.
     * Skips tanks dedicated to cryofluid/turret liquids or already holding a different propellant.
     * Returns exact units transferred.
     */
    public float refuelPropellant(String liquidName, float maxAmount){
        return refuelPropellant(liquidName, maxAmount, maxAmount);
    }

    /**
     * Refuels onboard propellant tanks with up to {@code maxAmount} of {@code liquidName}.
     * Pass 1 tops up matching or empty tanks. Pass 2 allows cross-planet propellant switching
     * (e.g., residual Serpulo thermite-fuel -> Lunar hydrogen) ONLY within the same thruster class
     * when the pad holds strictly more local propellant ({@code sourceAvailable > existing + 50f})
     * and the tank is not already nearly full, never touching cryofluid or other non-propellant tanks.
     */
    public float refuelPropellant(String liquidName, float maxAmount, float sourceAvailable){
        if(liquidName == null || liquidName.isEmpty() || maxAmount <= 0.001f || Vars.content == null) return 0f;
        Liquid liq = Vars.content.liquid(liquidName);
        OrbitalMechanics.PropellantSpec targetSpec = OrbitalMechanics.getPropellantSpec(liq);
        if(targetSpec == null) return 0f;

        float remaining = maxAmount;
        // Pass 1: Fill empty tanks or tanks already holding this exact propellant
        for(SpacecraftTileData td : tiles){
            if(remaining <= 0.001f) break;
            Block blk = Vars.content.block(td.blockName);
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            if(holdsNonPropellantLiquid(td)) continue;

            boolean hasOtherPropellant = false;
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                if(e.value > 0.1f && !liquidName.equals(e.key)){
                    hasOtherPropellant = true;
                    break;
                }
            }
            if(hasOtherPropellant) continue;

            float existing = td.liquids.get(liquidName, 0f);
            float space = Math.max(0f, blk.liquidCapacity - existing);
            if(space <= 0.01f) continue;
            float add = Math.min(space, remaining);
            td.liquids.put(liquidName, existing + add);
            remaining -= add;
        }

        // Pass 2: Safe same-class cross-planet propellant flush if no matching tank had room
        if(remaining > 0.001f && hasCompatibleThruster(targetSpec.psionicOnly)){
            for(SpacecraftTileData td : tiles){
                if(remaining <= 0.001f) break;
                Block blk = Vars.content.block(td.blockName);
                if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
                if(holdsNonPropellantLiquid(td)) continue;

                float otherTotal = 0f;
                boolean sameClassOnly = true;
                for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                    if(e.value <= 0.1f) continue;
                    if(liquidName.equals(e.key)){
                        sameClassOnly = false;
                        break;
                    }
                    Liquid otherLiq = Vars.content.liquid(e.key);
                    OrbitalMechanics.PropellantSpec otherSpec = OrbitalMechanics.getPropellantSpec(otherLiq);
                    if(otherSpec == null || otherSpec.psionicOnly != targetSpec.psionicOnly){
                        sameClassOnly = false;
                        break;
                    }
                    otherTotal += e.value;
                }
                if(!sameClassOnly || otherTotal <= 0.1f) continue;
                // Only flush residual fuel when the tank is partially depleted and the pad can genuinely top it up
                if(otherTotal < blk.liquidCapacity * 0.85f && sourceAvailable > otherTotal + 50f){
                    td.liquids.clear();
                    float add = Math.min(blk.liquidCapacity, remaining);
                    td.liquids.put(liquidName, add);
                    remaining -= add;
                }
            }
        }
        return maxAmount - remaining;
    }

    private boolean hasCompatibleThruster(boolean psionicOnly){
        if(Vars.content == null) return false;
        for(SpacecraftTileData td : tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk instanceof SpacecraftThrusterBlock tb){
                boolean isPsi = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC;
                if(isPsi == psionicOnly) return true;
            }
        }
        return false;
    }

    private static boolean holdsNonPropellantLiquid(SpacecraftTileData td){
        for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
            if(e.value <= 0.01f) continue;
            Liquid l = Vars.content != null ? Vars.content.liquid(e.key) : null;
            if(l != null && !OrbitalMechanics.isSupportedPropellant(l)){
                return true;
            }
        }
        return false;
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
