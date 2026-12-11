package galaxy.world.consumers;

import arc.*;
import arc.scene.ui.layout.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Dynamic multi-recipe item consumer allowing all vanilla sand-consuming recipes
 * (Silicon Smelter, Silicon Crucible, Silicon Arc Furnace, Kiln, Phase Weaver,
 * Phase Synthesizer, Pyratite Mixer, Slag Centrifuge, Oil Extractor, etc.)
 * to seamlessly accept either standard Sand (Items.sand) or Lunar Moon Sand (GalaxyItems.moonSand).
 */
public class MultiSandConsume extends ConsumeItemDynamic{
    public final ItemStack[] sandRecipe;
    public final ItemStack[] moonSandRecipe;

    public MultiSandConsume(ItemStack[] sandRecipe, ItemStack[] moonSandRecipe){
        super(b -> selectRecipe(b, sandRecipe, moonSandRecipe));
        this.sandRecipe = sandRecipe;
        this.moonSandRecipe = moonSandRecipe;
    }

    private static ItemStack[] selectRecipe(Building build, ItemStack[] sandRecipe, ItemStack[] moonSandRecipe){
        if(build == null || build.items == null) return sandRecipe;
        boolean hasMoon = build.items.has(moonSandRecipe);
        boolean hasSand = build.items.has(sandRecipe);
        if(hasMoon && !hasSand) return moonSandRecipe;
        if(hasSand && !hasMoon) return sandRecipe;
        if(hasMoon){
            // Both recipes ready: consume whichever sand type currently has a higher stock
            return build.items.get(GalaxyItems.moonSand) >= build.items.get(Items.sand) ? moonSandRecipe : sandRecipe;
        }
        // Neither recipe ready yet: preview whichever sand is currently being fed
        return build.items.get(GalaxyItems.moonSand) > build.items.get(Items.sand) ? moonSandRecipe : sandRecipe;
    }

    @Override
    public void apply(Block block){
        super.apply(block);
        for(ItemStack s : sandRecipe){
            block.itemFilter[s.item.id] = true;
        }
        for(ItemStack s : moonSandRecipe){
            block.itemFilter[s.item.id] = true;
        }
    }

    @Override
    public void display(Stats stats){
        stats.add(booster ? Stat.booster : Stat.input, table -> {
            table.row();
            table.table(t -> {
                t.left().defaults().left().padBottom(3f);
                addRecipeRow(t, sandRecipe);
                t.add(Core.bundle.get("galaxy.recipe.or")).color(arc.graphics.Color.lightGray).padLeft(4f).row();
                addRecipeRow(t, moonSandRecipe);
            }).left().padLeft(4f);
        });
    }

    private static void addRecipeRow(Table parent, ItemStack[] stacks){
        parent.table(r -> {
            r.left();
            for(ItemStack stack : stacks){
                r.add(StatValues.displayItem(stack.item, stack.amount, true)).padRight(8f);
            }
        }).left().row();
    }

    private static boolean containsSand(ItemStack[] items){
        if(items == null) return false;
        for(ItemStack s : items){
            if(s.item == Items.sand) return true;
        }
        return false;
    }

    /**
     * Converts any fixed ConsumeItems containing Items.sand on the given block
     * into a dual-recipe MultiSandConsume supporting both Items.sand and GalaxyItems.moonSand.
     */
    public static boolean patchCrafter(Block block){
        if(block == null) return false;
        boolean patched = false;

        while(true){
            ConsumeItems existing = block.findConsumer(c -> c instanceof ConsumeItems ci && containsSand(ci.items));
            if(existing == null) break;

            ItemStack[] sandStacks = existing.items;
            ItemStack[] moonStacks = new ItemStack[sandStacks.length];
            for(int i = 0; i < sandStacks.length; i++){
                ItemStack s = sandStacks[i];
                if(s.item == Items.sand){
                    moonStacks[i] = new ItemStack(GalaxyItems.moonSand, s.amount);
                }else{
                    moonStacks[i] = new ItemStack(s.item, s.amount);
                }
            }

            block.removeConsumers(c -> c == existing);
            MultiSandConsume replacement = new MultiSandConsume(sandStacks, moonStacks);
            replacement.optional = existing.optional;
            replacement.booster = existing.booster;
            replacement.update = existing.update;
            block.consume(replacement);
            patched = true;
        }

        return patched;
    }

    /**
     * Patches every vanilla block that consumes Items.sand in its recipe
     * (Silicon Smelter, Silicon Crucible, Silicon Arc Furnace, Kiln, Phase Weaver,
     * Phase Synthesizer, Pyratite Mixer, Slag Centrifuge, Oil Extractor, etc.).
     */
    public static void patchVanillaSandRecipes(){
        if(Vars.content == null) return;
        for(Block block : Vars.content.blocks()){
            if(block != null && block.minfo.mod == null){
                patchCrafter(block);
            }
        }
    }

    public static void patchVanillaSiliconCrafters(){
        patchVanillaSandRecipes();
    }
}
