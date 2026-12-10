package galaxy.world.consumers;

import arc.*;
import arc.scene.ui.layout.*;
import galaxy.content.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Dynamic multi-recipe item consumer allowing vanilla silicon crafters
 * (Silicon Smelter, Silicon Crucible, Silicon Arc Furnace) to seamlessly accept
 * either standard Sand (Items.sand) or Lunar Moon Sand (GalaxyItems.moonSand).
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
        stats.add(Stat.input, table -> {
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

    /**
     * Converts a vanilla crafter's fixed ConsumeItems (containing Items.sand)
     * into a dual-recipe MultiSandConsume supporting both Items.sand and GalaxyItems.moonSand.
     */
    public static void patchCrafter(Block block){
        if(block == null) return;
        ConsumeItems existing = block.findConsumer(c -> c instanceof ConsumeItems);
        if(existing == null || existing.items == null) return;

        boolean hasSand = false;
        ItemStack[] sandStacks = existing.items;
        ItemStack[] moonStacks = new ItemStack[sandStacks.length];
        for(int i = 0; i < sandStacks.length; i++){
            ItemStack s = sandStacks[i];
            if(s.item == Items.sand){
                hasSand = true;
                moonStacks[i] = new ItemStack(GalaxyItems.moonSand, s.amount);
            }else{
                moonStacks[i] = new ItemStack(s.item, s.amount);
            }
        }
        if(!hasSand) return;

        block.removeConsumers(c -> c instanceof ConsumeItems);
        block.consume(new MultiSandConsume(sandStacks, moonStacks));
    }

    public static void patchVanillaSiliconCrafters(){
        patchCrafter(Blocks.siliconSmelter);
        patchCrafter(Blocks.siliconCrucible);
        patchCrafter(Blocks.siliconArcFurnace);
    }
}
