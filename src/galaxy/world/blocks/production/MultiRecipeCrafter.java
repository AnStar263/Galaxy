package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Multi-recipe configurable crafter (e.g. Smelter).
 * Clicking the building opens a compact recipe selector where each row visually displays:
 *   [ItemIcon A] + [ItemIcon B] -> [ItemIcon C]
 * Supports blueprint config copying, save compatibility (revision >= 1), and clean item filtering.
 */
public class MultiRecipeCrafter extends GenericCrafter{
    public Seq<Recipe> recipes = new Seq<>();

    public static class Recipe{
        public final ItemStack[] inputs;
        public final ItemStack[] outputs;
        public final float craftTime;

        public Recipe(ItemStack[] inputs, ItemStack[] outputs, float craftTime){
            this.inputs = inputs;
            this.outputs = outputs;
            this.craftTime = craftTime;
        }

        public Recipe(ItemStack[] inputs, ItemStack output, float craftTime){
            this(inputs, new ItemStack[]{output}, craftTime);
        }

        public boolean usesInput(Item item){
            for(ItemStack s : inputs){
                if(s.item == item) return true;
            }
            return false;
        }
    }

    public MultiRecipeCrafter(String name){
        super(name);
        configurable = true;
        saveConfig = true;
        clearOnDoubleTap = false;

        config(Integer.class, (MultiRecipeCrafterBuild build, Integer index) -> {
            build.setRecipe(index);
        });
        configClear((MultiRecipeCrafterBuild build) -> {
            build.setRecipe(0);
        });
    }

    public void addRecipe(ItemStack[] inputs, ItemStack output, float craftTime){
        recipes.add(new Recipe(inputs, output, craftTime));
    }

    @Override
    public void init(){
        if(recipes.isEmpty()){
            throw new IllegalStateException("MultiRecipeCrafter '" + name + "' requires at least one recipe.");
        }

        // Default outputItems/craftTime fallback for vanilla tooling & stats
        outputItems = recipes.first().outputs;
        craftTime = recipes.first().craftTime;

        // Register dynamic consumer driven by each building's selected recipe
        consume(new ConsumeItemDynamic(b -> {
            if(b instanceof MultiRecipeCrafterBuild mb){
                return mb.currentRecipe().inputs;
            }
            return recipes.first().inputs;
        }){
            @Override
            public void apply(Block block){
                super.apply(block);
                for(Recipe r : recipes){
                    for(ItemStack s : r.inputs){
                        block.itemFilter[s.item.id] = true;
                    }
                }
            }

            @Override
            public void display(Stats stats){
                // Displayed together with outputs in MultiRecipeCrafter.setStats()
            }
        });

        super.init();
    }

    @Override
    public void setStats(){
        super.setStats();
        // Replace single-recipe output/productionTime stats with full multi-recipe table
        stats.remove(Stat.output);
        stats.remove(Stat.productionTime);
        stats.remove(Stat.input);

        stats.add(Stat.output, table -> {
            table.row();
            table.table(list -> {
                list.left().defaults().left().padBottom(4f);
                for(Recipe r : recipes){
                    list.table(Styles.grayPanel, row -> {
                        row.left().margin(5f, 8f, 5f, 8f);
                        buildRecipeRowVisual(row, r, 28f);
                        row.add("  " + Strings.autoFixed(r.craftTime / 60f, 1) + "s")
                            .color(Color.lightGray).padLeft(4f);
                    }).left().growX().row();
                }
            }).left().padLeft(4f);
        });
    }

    @Override
    public boolean outputsItems(){
        return true;
    }

    /** Renders a crisp item icon with a bottom-right outlined quantity badge. */
    private static Stack buildItemStackIcon(ItemStack stack, float iconSize){
        Stack s = new Stack();
        s.add(new Table(o -> {
            o.center();
            o.add(new Image(stack.item.uiIcon)).size(iconSize).scaling(Scaling.fit);
        }));
        if(stack.amount > 0){
            s.add(new Table(t -> {
                t.right().bottom();
                t.add(String.valueOf(stack.amount)).style(Styles.outlineLabel).fontScale(iconSize >= 30f ? 0.85f : 0.72f);
                t.pack();
            }));
        }
        return s;
    }

    /** Renders `[Icon A] + [Icon B] -> [Icon C]` cleanly using item icons & vector arrow icon. */
    public static void buildRecipeRowVisual(Table row, Recipe r, float iconSize){
        for(int i = 0; i < r.inputs.length; i++){
            if(i > 0){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            ItemStack in = r.inputs[i];
            row.add(buildItemStackIcon(in, iconSize)).size(iconSize);
        }

        row.image(Icon.rightSmall).color(Pal.accent).size(18f).padLeft(8f).padRight(8f);

        for(int i = 0; i < r.outputs.length; i++){
            if(i > 0){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            ItemStack out = r.outputs[i];
            row.add(buildItemStackIcon(out, iconSize)).size(iconSize);
        }
    }

    public class MultiRecipeCrafterBuild extends GenericCrafterBuild{
        public int recipeIndex = 0;

        public Recipe currentRecipe(){
            if(recipeIndex < 0 || recipeIndex >= recipes.size){
                recipeIndex = 0;
            }
            return recipes.get(recipeIndex);
        }

        public void setRecipe(int index){
            int clamped = Mathf.clamp(index, 0, recipes.size - 1);
            if(clamped != recipeIndex){
                recipeIndex = clamped;
                progress = 0f;
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            Recipe r = currentRecipe();
            return r.usesInput(item) && items.get(item) < getMaximumAccepted(item);
        }

        @Override
        public boolean shouldConsume(){
            Recipe r = currentRecipe();
            for(ItemStack out : r.outputs){
                if(items.get(out.item) + out.amount > itemCapacity){
                    return false;
                }
            }
            return enabled;
        }

        @Override
        public void updateTile(){
            Recipe r = currentRecipe();

            if(efficiency > 0f){
                progress += getProgressIncrease(r.craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                if(wasVisible && Mathf.chanceDelta(updateEffectChance)){
                    updateEffect.at(x + Mathf.range(size * updateEffectSpread), y + Mathf.range(size * updateEffectSpread));
                }
            }else{
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            totalProgress += warmup * Time.delta;

            if(progress >= 1f){
                craft();
            }

            dumpOutputs();
        }

        @Override
        public void craft(){
            Recipe r = currentRecipe();
            consume();

            for(ItemStack out : r.outputs){
                for(int j = 0; j < out.amount; j++){
                    offload(out.item);
                }
            }

            if(wasVisible){
                craftEffect.at(x, y);
            }
            progress %= 1f;
        }

        @Override
        public void dumpOutputs(){
            if(!timer(timerDump, dumpTime / timeScale)) return;

            Recipe r = currentRecipe();
            // First dump outputs of the active recipe
            for(ItemStack out : r.outputs){
                int count = Math.max(1, out.amount);
                for(int i = 0; i < count; i++){
                    if(!dump(out.item)) break;
                }
            }

            // Also gently clear leftover items from a previously selected recipe so switching never clogs
            if(items.total() > 0){
                for(int i = 0; i < recipes.size; i++){
                    Recipe other = recipes.get(i);
                    for(ItemStack out : other.outputs){
                        if(items.has(out.item) && !r.usesInput(out.item)){
                            dump(out.item);
                        }
                    }
                    for(ItemStack in : other.inputs){
                        if(items.has(in.item) && !r.usesInput(in.item)){
                            dump(in.item);
                        }
                    }
                }
            }
        }

        @Override
        public void buildConfiguration(Table table){
            table.table(Styles.black6, panel -> {
                panel.margin(6f);
                panel.defaults().growX().pad(2f);

                for(int i = 0; i < recipes.size; i++){
                    final int idx = i;
                    Recipe r = recipes.get(i);
                    panel.button(btn -> {
                        btn.left().margin(4f, 8f, 4f, 8f);
                        buildRecipeRowVisual(btn, r, 32f);
                    }, Styles.flatTogglet, () -> {
                        configure(idx);
                        deselect();
                    }).checked(b -> recipeIndex == idx).height(44f).row();
                }
            });
        }

        @Override
        public void display(Table table){
            super.display(table);
            table.row();
            table.table(info -> {
                info.left().margin(4f);
                info.add(Core.bundle.get("galaxy.recipe.current")).color(Pal.accent).padRight(6f);
                buildRecipeRowVisual(info, currentRecipe(), 24f);
            }).left();
        }

        @Override
        public Object config(){
            return recipeIndex;
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.b(recipeIndex);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                recipeIndex = Mathf.clamp(read.b(), 0, Math.max(0, recipes.size - 1));
            }else{
                recipeIndex = 0;
            }
        }
    }
}
