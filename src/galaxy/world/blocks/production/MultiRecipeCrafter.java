package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.type.*;
import galaxy.ui.*;
import mindustry.*;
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

    protected boolean hasDynamicLiquids = false;
    protected boolean hasDynamicLiquidOutputs = false;
    protected boolean hasAnyItemOutputs = false;
    protected boolean hasDynamicPower = false;

    public static class Recipe{
        public final ItemStack[] inputs;
        public final LiquidStack[] liquidInputs;
        public final ItemStack[] outputs;
        public final LiquidStack[] liquidOutputs;
        public final float craftTime;
        /** Per-recipe power consumption per tick (power/s = powerUsage * 60f). Negative means inherit block default. */
        public final float powerUsage;
        /** Optional campaign-only tech-tree unlock; null means always unlocked by default. */
        public @Nullable RecipeUnlock unlock;

        public Recipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack[] outputs, LiquidStack[] liquidOutputs, float craftTime, float powerUsage){
            this.inputs = inputs != null ? inputs : ItemStack.empty;
            this.liquidInputs = liquidInputs != null ? liquidInputs : LiquidStack.empty;
            this.outputs = outputs != null ? outputs : ItemStack.empty;
            this.liquidOutputs = liquidOutputs != null ? liquidOutputs : LiquidStack.empty;
            this.craftTime = craftTime;
            this.powerUsage = powerUsage;
        }

        public Recipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack[] outputs, LiquidStack[] liquidOutputs, float craftTime){
            this(inputs, liquidInputs, outputs, liquidOutputs, craftTime, -1f);
        }

        public Recipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack[] outputs, float craftTime){
            this(inputs, liquidInputs, outputs, LiquidStack.empty, craftTime);
        }

        public Recipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack output, float craftTime){
            this(inputs, liquidInputs, new ItemStack[]{output}, LiquidStack.empty, craftTime);
        }

        public Recipe(ItemStack[] inputs, ItemStack[] outputs, float craftTime){
            this(inputs, LiquidStack.empty, outputs, LiquidStack.empty, craftTime);
        }

        public Recipe(ItemStack[] inputs, ItemStack output, float craftTime){
            this(inputs, LiquidStack.empty, new ItemStack[]{output}, LiquidStack.empty, craftTime);
        }

        public boolean usesInput(Item item){
            for(ItemStack s : inputs){
                if(s.item == item) return true;
            }
            return false;
        }

        public boolean usesLiquid(Liquid liquid){
            for(LiquidStack s : liquidInputs){
                if(s.liquid == liquid) return true;
            }
            return false;
        }

        public boolean outputsLiquid(Liquid liquid){
            for(LiquidStack s : liquidOutputs){
                if(s.liquid == liquid) return true;
            }
            return false;
        }

        /** True in custom/sandbox modes, or when no unlock is required, or once researched in campaign. */
        public boolean isUnlocked(){
            return unlock == null || unlock.isAvailable();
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
            build.setRecipe(firstUnlockedRecipeIndex());
        });
    }

    public void addRecipe(ItemStack[] inputs, ItemStack output, float craftTime){
        recipes.add(new Recipe(inputs, output, craftTime));
    }

    public void addRecipe(ItemStack[] inputs, ItemStack output, float craftTime, float powerUsage){
        recipes.add(new Recipe(inputs, LiquidStack.empty, new ItemStack[]{output}, LiquidStack.empty, craftTime, powerUsage));
    }

    public void addRecipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack output, float craftTime){
        recipes.add(new Recipe(inputs, liquidInputs, output, craftTime));
    }

    public void addRecipe(ItemStack[] inputs, LiquidStack[] liquidInputs, LiquidStack liquidOutput, float craftTime){
        recipes.add(new Recipe(inputs, liquidInputs, ItemStack.empty, new LiquidStack[]{liquidOutput}, craftTime));
    }

    public void addRecipe(ItemStack[] inputs, LiquidStack[] liquidInputs, ItemStack[] outputs, LiquidStack[] liquidOutputs, float craftTime){
        recipes.add(new Recipe(inputs, liquidInputs, outputs, liquidOutputs, craftTime));
    }

    public void bindRecipeUnlock(int index, RecipeUnlock unlock){
        if(index >= 0 && index < recipes.size && unlock != null){
            recipes.get(index).unlock = unlock;
            unlock.bind(this, index);
        }
    }

    public boolean isRecipeUnlocked(int index){
        return index >= 0 && index < recipes.size && recipes.get(index).isUnlocked();
    }

    public int firstUnlockedRecipeIndex(){
        for(int i = 0; i < recipes.size; i++){
            if(recipes.get(i).isUnlocked()) return i;
        }
        return 0;
    }

    @Override
    public void init(){
        if(recipes.isEmpty()){
            throw new IllegalStateException("MultiRecipeCrafter '" + name + "' requires at least one recipe.");
        }

        hasDynamicLiquids = false;
        hasDynamicLiquidOutputs = false;
        hasAnyItemOutputs = false;
        hasDynamicPower = false;
        for(Recipe r : recipes){
            if(r.liquidInputs.length > 0){
                hasDynamicLiquids = true;
            }
            if(r.liquidOutputs.length > 0){
                hasDynamicLiquidOutputs = true;
            }
            if(r.outputs.length > 0){
                hasAnyItemOutputs = true;
            }
            if(r.powerUsage >= 0f){
                hasDynamicPower = true;
            }
        }
        if(hasDynamicLiquids || hasDynamicLiquidOutputs){
            hasLiquids = true;
        }
        if(hasDynamicLiquidOutputs){
            outputsLiquid = true;
        }

        // Default outputItems/outputLiquids/craftTime fallback for vanilla tooling & stats
        if(recipes.first().outputs.length > 0){
            outputItems = recipes.first().outputs;
        }
        if(recipes.first().liquidOutputs.length > 0){
            outputLiquids = recipes.first().liquidOutputs;
        }
        craftTime = recipes.first().craftTime;

        // Register dynamic item consumer driven by each building's selected recipe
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

        // Register dynamic liquid consumer when any recipe consumes liquids or gases
        if(hasDynamicLiquids){
            hasLiquids = true;
            consume(new Consume(){
                @Override
                public void apply(Block block){
                    block.hasLiquids = true;
                    for(Recipe r : recipes){
                        for(LiquidStack s : r.liquidInputs){
                            if(s.liquid.id < block.liquidFilter.length){
                                block.liquidFilter[s.liquid.id] = true;
                            }
                        }
                    }
                }

                @Override
                public void build(Building build, Table table){
                    LiquidStack[][] current = {reqs(build)};
                    table.table(cont -> {
                        table.update(() -> {
                            LiquidStack[] next = reqs(build);
                            if(current[0] != next){
                                rebuild(build, cont, next);
                                current[0] = next;
                            }
                        });
                        rebuild(build, cont, current[0]);
                    });
                }

                private LiquidStack[] reqs(Building build){
                    return build instanceof MultiRecipeCrafterBuild mb
                        ? mb.currentRecipe().liquidInputs
                        : recipes.first().liquidInputs;
                }

                private void rebuild(Building build, Table table, LiquidStack[] list){
                    table.clear();
                    int i = 0;
                    for(LiquidStack stack : list){
                        table.add(new ReqImage(stack.liquid.uiIcon,
                            () -> build.liquids != null && build.liquids.get(stack.liquid) > 0f))
                            .size(Vars.iconMed).padRight(8f);
                        if(++i % 4 == 0) table.row();
                    }
                }

                @Override
                public void update(Building build){
                    float mult = multiplier.get(build);
                    for(LiquidStack stack : reqs(build)){
                        build.liquids.remove(stack.liquid, stack.amount * build.edelta() * mult);
                    }
                }

                @Override
                public float efficiency(Building build){
                    LiquidStack[] list = reqs(build);
                    if(list.length == 0) return 1f;
                    float mult = multiplier.get(build);
                    float ed = build.edelta() * build.efficiencyScale();
                    if(ed <= 0.00000001f) return 0f;
                    float min = 1f;
                    for(LiquidStack stack : list){
                        min = Math.min(build.liquids.get(stack.liquid) / (stack.amount * ed * mult), min);
                    }
                    return min;
                }

                @Override
                public void display(Stats stats){
                    // Displayed together with outputs in MultiRecipeCrafter.setStats()
                }
            });
        }

        if(hasDynamicPower){
            consume(new ConsumePowerDynamic(0f, b -> {
                if(b instanceof MultiRecipeCrafterBuild mb){
                    float p = mb.currentRecipe().powerUsage;
                    return p > 0f ? p : 0f;
                }
                float p = recipes.first().powerUsage;
                return p > 0f ? p : 0f;
            }){
                @Override
                public float efficiency(Building build){
                    return requestedPower(build) <= 0f ? 1f : super.efficiency(build);
                }

                @Override
                public void display(Stats stats){
                    // Displayed per recipe in MultiRecipeCrafter.setStats()
                }
            });
        }

        super.init();
    }

    @Override
    public void setBars(){
        super.setBars();
        if(hasDynamicLiquids || hasDynamicLiquidOutputs){
            removeBar("liquid");
            Seq<Liquid> seen = new Seq<>();
            for(Recipe r : recipes){
                for(LiquidStack s : r.liquidInputs){
                    if(s != null && s.liquid != null && !seen.contains(s.liquid)){
                        seen.add(s.liquid);
                        addLiquidBar(s.liquid);
                    }
                }
                for(LiquidStack s : r.liquidOutputs){
                    if(s != null && s.liquid != null && !seen.contains(s.liquid)){
                        seen.add(s.liquid);
                        addLiquidBar(s.liquid);
                    }
                }
            }
        }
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
                    boolean unlocked = r.isUnlocked();
                    list.table(Styles.grayPanel, row -> {
                        row.left().margin(5f, 8f, 5f, 8f);
                        if(!unlocked){
                            row.image(Icon.lock).color(Pal.remove).size(18f).padRight(6f);
                        }
                        row.table(flow -> {
                            flow.left();
                            buildRecipeRowVisual(flow, r, 28f);
                        }).color(unlocked ? Color.white : Color.gray);
                        row.add("  " + Strings.autoFixed(r.craftTime / 60f, 1) + "s")
                            .color(unlocked ? Color.lightGray : Pal.gray).padLeft(4f);
                        if(!unlocked){
                            row.add(" [" + Core.bundle.get("galaxy.recipe.locked") + "]")
                                .color(Pal.remove).fontScale(0.82f).padLeft(6f);
                        }
                    }).left().growX().row();
                }
            }).left().padLeft(4f);
        });
    }

    @Override
    public boolean outputsItems(){
        return hasAnyItemOutputs;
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

    /** Renders a crisp liquid/gas icon with a bottom-right outlined rate badge. */
    private static Stack buildLiquidStackIcon(LiquidStack stack, float iconSize){
        Stack s = new Stack();
        s.add(new Table(o -> {
            o.center();
            o.add(new Image(stack.liquid.uiIcon)).size(iconSize).scaling(Scaling.fit);
        }));
        if(stack.amount > 0f){
            s.add(new Table(t -> {
                t.right().bottom();
                t.add(Strings.autoFixed(stack.amount * 60f, 1) + "/s").style(Styles.outlineLabel)
                    .color(Color.lightGray).fontScale(iconSize >= 30f ? 0.75f : 0.65f);
                t.pack();
            }));
        }
        return s;
    }

    /** Renders `[Icon A] + [Icon B] -> [Icon C]` cleanly using item & liquid icons. */
    public static void buildRecipeRowVisual(Table row, Recipe r, float iconSize){
        boolean first = true;
        for(ItemStack in : r.inputs){
            if(!first){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            row.add(buildItemStackIcon(in, iconSize)).size(iconSize);
            first = false;
        }
        for(LiquidStack lin : r.liquidInputs){
            if(!first){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            row.add(buildLiquidStackIcon(lin, iconSize)).size(iconSize);
            first = false;
        }

        row.image(Icon.rightSmall).color(Pal.accent).size(18f).padLeft(8f).padRight(8f);

        boolean firstOut = true;
        for(int i = 0; i < r.outputs.length; i++){
            if(!firstOut){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            ItemStack out = r.outputs[i];
            row.add(buildItemStackIcon(out, iconSize)).size(iconSize);
            firstOut = false;
        }
        for(int i = 0; i < r.liquidOutputs.length; i++){
            if(!firstOut){
                row.add("+").color(Pal.lightishGray).padLeft(5f).padRight(5f);
            }
            LiquidStack lout = r.liquidOutputs[i];
            row.add(buildLiquidStackIcon(lout, iconSize)).size(iconSize);
            firstOut = false;
        }
        if(r.powerUsage > 0f){
            row.image(Icon.powerSmall).color(Pal.power).size(Math.max(12f, iconSize * 0.52f)).padLeft(8f).padRight(2f);
            row.add(Strings.autoFixed(r.powerUsage * 60f, 0) + "/s").color(Pal.power).fontScale(iconSize >= 30f ? 0.78f : 0.70f);
        }
    }

    public class MultiRecipeCrafterBuild extends GenericCrafterBuild{
        public int recipeIndex = 0;

        @Override
        public void placed(){
            super.placed();
            if(!isRecipeUnlocked(recipeIndex)){
                recipeIndex = firstUnlockedRecipeIndex();
            }
        }

        public Recipe currentRecipe(){
            if(recipeIndex < 0 || recipeIndex >= recipes.size || !recipes.get(recipeIndex).isUnlocked()){
                recipeIndex = firstUnlockedRecipeIndex();
            }
            return recipes.get(recipeIndex);
        }

        public void setRecipe(int index){
            int clamped = Mathf.clamp(index, 0, recipes.size - 1);
            if(!recipes.get(clamped).isUnlocked()){
                if(!isRecipeUnlocked(recipeIndex)){
                    recipeIndex = firstUnlockedRecipeIndex();
                    progress = 0f;
                }
                return;
            }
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
        public boolean acceptLiquid(Building source, Liquid liquid){
            if(hasDynamicLiquids){
                return currentRecipe().usesLiquid(liquid) && liquids.get(liquid) < liquidCapacity;
            }
            return super.acceptLiquid(source, liquid);
        }

        @Override
        public boolean shouldConsume(){
            Recipe r = currentRecipe();
            for(ItemStack out : r.outputs){
                if(items.get(out.item) + out.amount > itemCapacity){
                    return false;
                }
            }
            if(!ignoreLiquidFullness && r.liquidOutputs.length > 0){
                boolean allFull = true;
                for(LiquidStack lout : r.liquidOutputs){
                    if(liquids.get(lout.liquid) < liquidCapacity - 0.001f){
                        allFull = false;
                        break;
                    }
                }
                if(allFull){
                    return false;
                }
            }
            return enabled;
        }

        @Override
        public float getProgressIncrease(float baseTime){
            float ed = edelta();
            if(ed <= 0.000001f) return 0f;
            Recipe r = currentRecipe();
            if(ignoreLiquidFullness || r.liquidOutputs.length == 0){
                return 1f / baseTime * ed;
            }
            float scaling = 1f, max = 1f;
            for(LiquidStack output : r.liquidOutputs){
                float value = (liquidCapacity - liquids.get(output.liquid)) / (output.amount * ed);
                scaling = Math.min(scaling, value);
                max = Math.max(max, value);
            }
            return (1f / baseTime * ed) * (dumpExtraLiquid ? Math.min(max, 1f) : Math.max(0f, scaling));
        }

        @Override
        public void updateTile(){
            Recipe r = currentRecipe();

            if(efficiency > 0f){
                progress += getProgressIncrease(r.craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                if(r.liquidOutputs.length > 0){
                    float inc = getProgressIncrease(1f);
                    for(LiquidStack lout : r.liquidOutputs){
                        handleLiquid(this, lout.liquid, Math.min(lout.amount * inc, liquidCapacity - liquids.get(lout.liquid)));
                    }
                }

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
            Recipe r = currentRecipe();

            // Continuously output active recipe liquids every frame
            if(hasDynamicLiquidOutputs && liquids != null){
                for(LiquidStack lout : r.liquidOutputs){
                    dumpLiquid(lout.liquid, 2f);
                }
                for(int i = 0; i < recipes.size; i++){
                    Recipe other = recipes.get(i);
                    for(LiquidStack lout : other.liquidOutputs){
                        if(!r.outputsLiquid(lout.liquid) && !r.usesLiquid(lout.liquid) && liquids.get(lout.liquid) > 0.001f){
                            dumpLiquid(lout.liquid, 2f);
                        }
                    }
                }
            }

            if(!timer(timerDump, dumpTime / timeScale)) return;

            // First dump item outputs of the active recipe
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
                    boolean unlocked = r.isUnlocked();
                    if(unlocked){
                        panel.button(btn -> {
                            btn.left().margin(4f, 8f, 4f, 8f);
                            buildRecipeRowVisual(btn, r, 32f);
                        }, Styles.flatTogglet, () -> {
                            configure(idx);
                            deselect();
                        }).checked(b -> recipeIndex == idx).height(44f).row();
                    }else{
                        panel.button(btn -> {
                            btn.left().margin(4f, 8f, 4f, 8f);
                            btn.image(Icon.lock).color(Pal.remove).size(20f).padRight(8f);
                            btn.table(flow -> {
                                flow.left();
                                buildRecipeRowVisual(flow, r, 28f);
                            }).color(new Color(0.55f, 0.55f, 0.55f, 0.72f));
                            btn.add(Core.bundle.get("galaxy.recipe.locked"))
                                .color(Pal.gray).fontScale(0.78f).padLeft(10f);
                        }, Styles.flatt, () -> {
                            if(Vars.ui != null && r.unlock != null){
                                boolean isMoon = r.unlock.techNode != null
                                    && GalaxyPlanets.moon != null
                                    && GalaxyPlanets.moon.techTree != null
                                    && r.unlock.techNode.rootNode == GalaxyPlanets.moon.techTree;
                                GalaxyInfoFade.show(Core.bundle.format(
                                    isMoon ? "galaxy.recipe.locked-tip-moon" : "galaxy.recipe.locked-tip",
                                    r.unlock.localizedName
                                ));
                            }
                        }).height(44f).row();
                    }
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
