package galaxy.world.meta;

import arc.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.*;
import mindustry.world.blocks.storage.*;

/**
 * Reusable optional build-material framework for Galaxy Mod blocks.
 * Players can toggle optional add-on materials from the collapsible list in the
 * bottom-right placement panel before placing, or retrofit them in-place via the
 * building configuration panel.
 *
 * Mandatory Block.requirements remain static; optional materials are consumed on
 * placeEnded() / retrofit and refunded once upon genuine deconstruction (never on
 * enemy destruction or cancelled deconstruction).
 */
public final class OptionalBuildMaterials{
    private static final ObjectIntMap<Block> selectedMasks = new ObjectIntMap<>();
    private static boolean registered = false;

    public static class OptionalMaterial{
        public final String id;
        public final int bitIndex;
        public final ItemStack cost;
        public final @Nullable String nameKey;
        public final String descKey;

        public OptionalMaterial(String id, int bitIndex, ItemStack cost, @Nullable String nameKey, String descKey){
            this.id = id;
            this.bitIndex = bitIndex;
            this.cost = cost;
            this.nameKey = nameKey;
            this.descKey = descKey;
        }

        public int bit(){
            return 1 << bitIndex;
        }

        public int scaledAmount(){
            float mult = Vars.state != null && Vars.state.rules != null ? Vars.state.rules.buildCostMultiplier : 1f;
            return Math.round(cost.amount * mult);
        }

        public String displayName(){
            if(nameKey != null && !nameKey.isEmpty() && Core.bundle != null && Core.bundle.has(nameKey)){
                return Core.bundle.get(nameKey);
            }
            return cost.item.localizedName;
        }

        public String description(){
            return Core.bundle != null ? Core.bundle.get(descKey, descKey) : descKey;
        }
    }

    public interface OptionalBuildMaterialBlock{
        Seq<OptionalMaterial> optionalMaterials();
    }

    public interface OptionalBuildMaterialBuild{
        int getInstalledOptionalMask();
        void setInstalledOptionalMask(int mask);
        OptionalBuildMaterialBlock optionalMaterialBlock();
    }

    private OptionalBuildMaterials(){
    }

    public static void init(){
        if(registered) return;
        registered = true;

        Events.on(WorldLoadEvent.class, e -> clearSelections());
        Events.on(ResetEvent.class, e -> clearSelections());
        Events.on(BlockBuildEndEvent.class, e -> {
            if(!e.breaking || e.tile == null) return;

            if(e.tile.build instanceof OptionalBuildMaterialBuild ob){
                // Instant deconstruction path
                refundInstalled(ob, e.team);
            }else if(e.tile.build instanceof ConstructBlock.ConstructBuild cb && cb.prevBuild != null){
                // Normal deconstruction finish path
                for(Building prev : cb.prevBuild){
                    if(prev instanceof OptionalBuildMaterialBuild ob){
                        refundInstalled(ob, e.team);
                    }
                }
            }
        });
    }

    public static int getSelectedMask(@Nullable Block block){
        return block == null ? 0 : selectedMasks.get(block, 0);
    }

    public static boolean isSelected(@Nullable Block block, @Nullable OptionalMaterial mat){
        return block != null && mat != null && (getSelectedMask(block) & mat.bit()) != 0;
    }

    public static void toggleSelected(@Nullable Block block, @Nullable OptionalMaterial mat){
        if(block == null || mat == null) return;
        int mask = getSelectedMask(block) ^ mat.bit();
        selectedMasks.put(block, mask);
    }

    public static void setSelectedMask(@Nullable Block block, int mask){
        if(block == null) return;
        selectedMasks.put(block, mask);
    }

    public static int countSelected(@Nullable OptionalBuildMaterialBlock block){
        if(block == null) return 0;
        int mask = getSelectedMask(block instanceof Block b ? b : null);
        int count = 0;
        for(OptionalMaterial mat : block.optionalMaterials()){
            if((mask & mat.bit()) != 0) count++;
        }
        return count;
    }

    public static void clearSelections(){
        selectedMasks.clear();
    }

    public static boolean isInfinite(@Nullable Team team){
        if(Vars.state == null || Vars.state.rules == null) return false;
        return Vars.state.rules.infiniteResources || (team != null && Vars.state.rules.isInfiniteResources(team));
    }

    public static boolean canAfford(@Nullable Team team, OptionalMaterial mat){
        if(isInfinite(team)) return true;
        if(team == null) return false;
        CoreBlock.CoreBuild core = team.core();
        return core != null && core.items != null && core.items.has(mat.cost.item, mat.scaledAmount());
    }

    public static boolean tryConsumeFromCore(@Nullable Team team, OptionalMaterial mat){
        if(isInfinite(team)) return true;
        if(team == null) return false;
        CoreBlock.CoreBuild core = team.core();
        int amt = mat.scaledAmount();
        if(core == null || core.items == null || !core.items.has(mat.cost.item, amt)){
            return false;
        }
        core.items.remove(mat.cost.item, amt);
        return true;
    }

    public static void refundInstalled(OptionalBuildMaterialBuild ob, @Nullable Team team){
        if(ob == null) return;
        int mask = ob.getInstalledOptionalMask();
        if(mask == 0) return;
        // Clear immediately to guarantee no double refunds
        ob.setInstalledOptionalMask(0);

        if(isInfinite(team) || team == null || Vars.state == null || Vars.state.rules == null) return;
        CoreBlock.CoreBuild core = team.core();
        if(core == null || core.items == null) return;

        OptionalBuildMaterialBlock block = ob.optionalMaterialBlock();
        if(block == null) return;

        float refundMul = Vars.state.rules.deconstructRefundMultiplier;
        for(OptionalMaterial mat : block.optionalMaterials()){
            if((mask & mat.bit()) != 0 && mat.cost.item.unlockedNowHost()){
                int refund = Math.round(mat.scaledAmount() * refundMul);
                int accepting = Mathf.clamp(refund, 0, Math.max(0, core.storageCapacity - core.items.get(mat.cost.item)));
                if(accepting > 0){
                    core.items.add(mat.cost.item, accepting);
                }
            }
        }
    }
}
