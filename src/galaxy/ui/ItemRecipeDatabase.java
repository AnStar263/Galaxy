package galaxy.ui;

import arc.struct.*;
import arc.util.*;
import galaxy.type.*;
import galaxy.world.blocks.production.*;
import galaxy.world.consumers.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.*;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.units.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Builds and caches a complete reverse-lookup recipe index for every Item in the game:
 *   - producedBy: all recipes / mining sources that produce the item
 *   - consumedIn: all recipes / generators / unit factories that consume the item
 *
 * Automatically covers MultiRecipeCrafter, MultiSandConsume, vanilla & mod GenericCrafters,
 * Separators, WallCrafters, Frackers, Drills/Ores, Power Generators, UnitFactories, and Reconstructors.
 */
public class ItemRecipeDatabase{
    public static final int KIND_MINING = 0;
    public static final int KIND_CRAFT = 1;
    public static final int KIND_SEPARATE = 2;
    public static final int KIND_POWER = 3;
    public static final int KIND_UNIT = 4;

    public static class RecipeEntry{
        public final Block block;
        public final int kind;
        public final Seq<Block> miningDrills = new Seq<>();
        public ItemStack[] itemInputs = ItemStack.empty;
        public LiquidStack[] liquidInputs = LiquidStack.empty;
        public UnitType unitInput;
        public ItemStack[] itemOutputs = ItemStack.empty;
        public LiquidStack[] liquidOutputs = LiquidStack.empty;
        public UnitType unitOutput;
        public boolean unitUpgradeGeneric;
        public float powerOutput;
        public float craftTime;
        public boolean chanceOutput;
        public @Nullable RecipeUnlock recipeUnlock;

        public RecipeEntry(Block block, int kind){
            this.block = block;
            this.kind = kind;
        }
    }

    private static boolean built = false;
    private static final ObjectMap<Item, Seq<RecipeEntry>> producedBy = new ObjectMap<>();
    private static final ObjectMap<Item, Seq<RecipeEntry>> consumedIn = new ObjectMap<>();

    public static void invalidate(){
        built = false;
        producedBy.clear();
        consumedIn.clear();
    }

    public static Seq<RecipeEntry> getProducedBy(Item item){
        ensureBuilt();
        Seq<RecipeEntry> list = producedBy.get(item);
        return list != null ? list : Seq.with();
    }

    public static Seq<RecipeEntry> getConsumedIn(Item item){
        ensureBuilt();
        Seq<RecipeEntry> list = consumedIn.get(item);
        return list != null ? list : Seq.with();
    }

    public static void ensureBuilt(){
        if(built || Vars.content == null) return;
        built = true;
        producedBy.clear();
        consumedIn.clear();

        // 1. Collect mineable floors/ores and available drills
        Seq<Drill> drills = new Seq<>();
        ObjectMap<Item, Block> oreSource = new ObjectMap<>();

        for(Block b : Vars.content.blocks()){
            if(b == null) continue;
            if(b instanceof Drill d && isVisibleBlock(d)){
                drills.add(d);
            }else if(b instanceof OreBlock ore && ore.itemDrop != null){
                // Prefer OreBlock icon over floor icon for ore items
                if(!oreSource.containsKey(ore.itemDrop)){
                    oreSource.put(ore.itemDrop, ore);
                }
            }else if(b instanceof Floor fl && fl.itemDrop != null && !fl.isLiquid){
                if(!oreSource.containsKey(fl.itemDrop)){
                    oreSource.put(fl.itemDrop, fl);
                }
            }
        }
        drills.sort((a, b) -> {
            int cmp = Integer.compare(a.tier, b.tier);
            if(cmp != 0) return cmp;
            return Integer.compare(a.size, b.size);
        });

        for(ObjectMap.Entry<Item, Block> entry : oreSource.entries()){
            Item item = entry.key;
            Block deposit = entry.value;
            RecipeEntry r = new RecipeEntry(deposit, KIND_MINING);
            r.itemOutputs = new ItemStack[]{new ItemStack(item, 1)};
            for(Drill d : drills){
                if(d.tier >= item.hardness){
                    r.miningDrills.add(d);
                }
            }
            if(r.miningDrills.any()){
                addProduced(item, r);
            }
        }

        // 2. Scan all visible functional blocks
        for(Block b : Vars.content.blocks()){
            if(b == null || !isVisibleBlock(b)) continue;

            if(b instanceof MultiRecipeCrafter mrc){
                indexMultiRecipeCrafter(mrc);
            }else if(b instanceof LithographyMachine lm){
                indexLithographyMachine(lm);
            }else if(b instanceof GenericCrafter gc){
                indexGenericCrafter(gc);
            }else if(b instanceof Separator sep){
                indexSeparator(sep);
            }else if(b instanceof PsionicCrystalHarvester pch){
                indexCrystalHarvester(pch);
            }else if(b instanceof WallCrafter wc){
                indexWallCrafter(wc);
            }else if(b instanceof Fracker fr){
                indexFracker(fr);
            }else if(b instanceof ConsumeGenerator gen){
                indexConsumeGenerator(gen);
            }else if(b instanceof NuclearReactor nr){
                indexNuclearReactor(nr);
            }else if(b instanceof ImpactReactor ir){
                indexImpactReactor(ir);
            }else if(b instanceof UnitFactory uf){
                indexUnitFactory(uf);
            }else if(b instanceof Reconstructor rec){
                indexReconstructor(rec);
            }
        }

        // 3. Sort each item's lists neatly by kind
        for(Seq<RecipeEntry> list : producedBy.values()){
            list.sort((a, b) -> Integer.compare(a.kind, b.kind));
        }
        for(Seq<RecipeEntry> list : consumedIn.values()){
            list.sort((a, b) -> Integer.compare(a.kind, b.kind));
        }
    }

    private static boolean isVisibleBlock(Block b){
        if(b.hideDatabase) return false;
        return b.buildVisibility != BuildVisibility.hidden
            && b.buildVisibility != BuildVisibility.debugOnly
            && b.buildVisibility != BuildVisibility.sandboxOnly
            && b.buildVisibility != BuildVisibility.editorOnly;
    }

    private static void indexMultiRecipeCrafter(MultiRecipeCrafter mrc){
        LiquidStack[] liqIn = extractLiquidInputs(mrc);
        for(MultiRecipeCrafter.Recipe rec : mrc.recipes){
            RecipeEntry e = new RecipeEntry(mrc, KIND_CRAFT);
            e.itemInputs = rec.inputs != null ? rec.inputs : ItemStack.empty;
            if(rec.liquidInputs != null && rec.liquidInputs.length > 0){
                if(liqIn.length == 0){
                    e.liquidInputs = rec.liquidInputs;
                }else{
                    Seq<LiquidStack> merged = new Seq<>(liqIn.length + rec.liquidInputs.length);
                    merged.addAll(liqIn);
                    merged.addAll(rec.liquidInputs);
                    e.liquidInputs = merged.toArray(LiquidStack.class);
                }
            }else{
                e.liquidInputs = liqIn;
            }
            e.itemOutputs = rec.outputs != null ? rec.outputs : ItemStack.empty;
            e.liquidOutputs = rec.liquidOutputs != null ? rec.liquidOutputs : LiquidStack.empty;
            e.craftTime = rec.craftTime;
            e.recipeUnlock = rec.unlock;
            registerEntry(e);
        }
    }

    private static void indexLithographyMachine(LithographyMachine lm){
        for(LithographyMachine.ProcessTier t : lm.tiers){
            RecipeEntry e = new RecipeEntry(lm, KIND_CRAFT);
            e.itemInputs = t.inputs != null ? t.inputs : ItemStack.empty;
            e.liquidInputs = t.waterPerTick > 0f
                ? new LiquidStack[]{new LiquidStack(Liquids.water, t.waterPerTick)}
                : LiquidStack.empty;
            e.itemOutputs = t.output != null ? new ItemStack[]{t.output} : ItemStack.empty;
            e.craftTime = t.craftTime;
            e.recipeUnlock = t.unlock;
            registerEntry(e);
        }
    }

    private static void indexGenericCrafter(GenericCrafter gc){
        ItemStack[] itemOuts = gc.outputItems != null ? gc.outputItems
            : (gc.outputItem != null ? new ItemStack[]{gc.outputItem} : ItemStack.empty);
        LiquidStack[] liqOuts = gc.outputLiquids != null ? gc.outputLiquids
            : (gc.outputLiquid != null ? new LiquidStack[]{gc.outputLiquid} : LiquidStack.empty);
        LiquidStack[] liqIns = extractLiquidInputs(gc);

        MultiSandConsume msc = findMultiSand(gc);
        if(msc != null){
            RecipeEntry e1 = new RecipeEntry(gc, KIND_CRAFT);
            e1.itemInputs = msc.sandRecipe;
            e1.liquidInputs = liqIns;
            e1.itemOutputs = itemOuts;
            e1.liquidOutputs = liqOuts;
            e1.craftTime = gc.craftTime;
            registerEntry(e1);

            RecipeEntry e2 = new RecipeEntry(gc, KIND_CRAFT);
            e2.itemInputs = msc.moonSandRecipe;
            e2.liquidInputs = liqIns;
            e2.itemOutputs = itemOuts;
            e2.liquidOutputs = liqOuts;
            e2.craftTime = gc.craftTime;
            registerEntry(e2);
            return;
        }

        ItemStack[] itemIns = extractItemInputs(gc);
        if(itemIns.length == 0 && itemOuts.length == 0) return;

        RecipeEntry e = new RecipeEntry(gc, KIND_CRAFT);
        e.itemInputs = itemIns;
        e.liquidInputs = liqIns;
        e.itemOutputs = itemOuts;
        e.liquidOutputs = liqOuts;
        e.craftTime = gc.craftTime;
        registerEntry(e);
    }

    private static void indexSeparator(Separator sep){
        if(sep.results == null || sep.results.length == 0) return;
        ItemStack[] itemIns = extractItemInputs(sep);
        LiquidStack[] liqIns = extractLiquidInputs(sep);

        // Deduplicate output items for clean display
        Seq<Item> seen = new Seq<>();
        for(ItemStack out : sep.results){
            if(out == null || out.item == null || seen.contains(out.item)) continue;
            seen.add(out.item);

            RecipeEntry e = new RecipeEntry(sep, KIND_SEPARATE);
            e.itemInputs = itemIns;
            e.liquidInputs = liqIns;
            e.itemOutputs = new ItemStack[]{new ItemStack(out.item, 1)};
            e.craftTime = sep.craftTime;
            e.chanceOutput = true;
            addProduced(out.item, e);
        }

        if(itemIns.length > 0){
            RecipeEntry full = new RecipeEntry(sep, KIND_SEPARATE);
            full.itemInputs = itemIns;
            full.liquidInputs = liqIns;
            full.itemOutputs = sep.results;
            full.craftTime = sep.craftTime;
            full.chanceOutput = true;
            for(ItemStack in : itemIns){
                addConsumed(in.item, full);
            }
        }
    }

    private static void indexCrystalHarvester(PsionicCrystalHarvester pch){
        if(pch.targetBlock == null || pch.targetBlock.itemDrop == null) return;
        Item drop = pch.targetBlock.itemDrop;
        RecipeEntry e = new RecipeEntry(pch.targetBlock, KIND_MINING);
        e.miningDrills.add(pch);
        e.itemOutputs = new ItemStack[]{new ItemStack(drop, 1)};
        e.craftTime = pch.drillTime;
        addProduced(drop, e);
    }

    private static void indexWallCrafter(WallCrafter wc){
        if(wc.output == null) return;
        RecipeEntry e = new RecipeEntry(wc, KIND_MINING);
        e.itemOutputs = new ItemStack[]{new ItemStack(wc.output, 1)};
        e.craftTime = wc.drillTime;
        addProduced(wc.output, e);
    }

    private static void indexFracker(Fracker fr){
        LiquidStack[] liqIns = extractLiquidInputs(fr);
        LiquidStack[] liqOuts = fr.result != null
            ? new LiquidStack[]{new LiquidStack(fr.result, fr.pumpAmount)}
            : LiquidStack.empty;

        MultiSandConsume msc = findMultiSand(fr);
        if(msc != null){
            RecipeEntry e1 = new RecipeEntry(fr, KIND_CRAFT);
            e1.itemInputs = msc.sandRecipe;
            e1.liquidInputs = liqIns;
            e1.liquidOutputs = liqOuts;
            e1.craftTime = fr.itemUseTime;
            registerEntry(e1);

            RecipeEntry e2 = new RecipeEntry(fr, KIND_CRAFT);
            e2.itemInputs = msc.moonSandRecipe;
            e2.liquidInputs = liqIns;
            e2.liquidOutputs = liqOuts;
            e2.craftTime = fr.itemUseTime;
            registerEntry(e2);
            return;
        }

        ItemStack[] itemIns = extractItemInputs(fr);
        if(itemIns.length == 0) return;
        RecipeEntry e = new RecipeEntry(fr, KIND_CRAFT);
        e.itemInputs = itemIns;
        e.liquidInputs = liqIns;
        e.liquidOutputs = liqOuts;
        e.craftTime = fr.itemUseTime;
        registerEntry(e);
    }

    private static void indexConsumeGenerator(ConsumeGenerator gen){
        LiquidStack[] liqIns = extractLiquidInputs(gen);
        LiquidStack[] liqOuts = gen.outputLiquid != null
            ? new LiquidStack[]{gen.outputLiquid}
            : LiquidStack.empty;

        ItemStack[] directIns = extractItemInputs(gen);
        if(directIns.length > 0){
            RecipeEntry e = new RecipeEntry(gen, KIND_POWER);
            e.itemInputs = directIns;
            e.liquidInputs = liqIns;
            e.liquidOutputs = liqOuts;
            e.powerOutput = gen.powerProduction * 60f;
            e.craftTime = gen.itemDuration;
            registerEntry(e);
            return;
        }

        // Check item filters (e.g. flammable / radioactive fuel for Combustion, Steam, RTG Generators)
        if(gen.filterItem != null){
            for(Item item : Vars.content.items()){
                if(item != null && !item.hidden && gen.filterItem.filter.get(item)){
                    RecipeEntry e = new RecipeEntry(gen, KIND_POWER);
                    e.itemInputs = new ItemStack[]{new ItemStack(item, 1)};
                    e.liquidInputs = liqIns;
                    e.liquidOutputs = liqOuts;
                    e.powerOutput = gen.powerProduction * 60f;
                    e.craftTime = gen.itemDuration;
                    addConsumed(item, e);
                }
            }
        }
    }

    private static void indexNuclearReactor(NuclearReactor nr){
        ItemStack[] itemIns = extractItemInputs(nr);
        if(itemIns.length == 0 && nr.fuelItem != null){
            itemIns = new ItemStack[]{new ItemStack(nr.fuelItem, 1)};
        }
        if(itemIns.length == 0) return;
        RecipeEntry e = new RecipeEntry(nr, KIND_POWER);
        e.itemInputs = itemIns;
        e.liquidInputs = extractLiquidInputs(nr);
        e.powerOutput = nr.powerProduction * 60f;
        e.craftTime = nr.itemDuration;
        registerEntry(e);
    }

    private static void indexImpactReactor(ImpactReactor ir){
        ItemStack[] itemIns = extractItemInputs(ir);
        if(itemIns.length == 0) return;
        RecipeEntry e = new RecipeEntry(ir, KIND_POWER);
        e.itemInputs = itemIns;
        e.liquidInputs = extractLiquidInputs(ir);
        e.powerOutput = ir.powerProduction * 60f;
        e.craftTime = ir.itemDuration;
        registerEntry(e);
    }

    private static void indexUnitFactory(UnitFactory uf){
        if(uf.plans == null) return;
        for(UnitFactory.UnitPlan plan : uf.plans){
            if(plan == null || plan.unit == null || plan.requirements == null || plan.requirements.length == 0) continue;
            RecipeEntry e = new RecipeEntry(uf, KIND_UNIT);
            e.itemInputs = plan.requirements;
            e.unitOutput = plan.unit;
            e.craftTime = plan.time;
            for(ItemStack in : plan.requirements){
                addConsumed(in.item, e);
            }
        }
    }

    private static void indexReconstructor(Reconstructor rec){
        LiquidStack[] liqIns = extractLiquidInputs(rec);
        DynamicReconstructorConsume drc = null;
        for(Consume c : rec.consumers){
            if(c instanceof DynamicReconstructorConsume found){
                drc = found;
                break;
            }
        }

        if(drc != null){
            // 1. Default shared upgrade recipe (one compact entry instead of duplicating 15 vanilla units)
            if(drc.defaultItems != null && drc.defaultItems.length > 0){
                RecipeEntry def = new RecipeEntry(rec, KIND_UNIT);
                def.itemInputs = drc.defaultItems;
                def.liquidInputs = liqIns;
                def.unitUpgradeGeneric = true;
                def.craftTime = rec.constructTime;
                for(ItemStack in : drc.defaultItems){
                    addConsumed(in.item, def);
                }
            }
            // 2. Specific custom upgrade pairs (e.g. Galaxy T1-T5 aerospace drone upgrades)
            for(UnitType[] pair : rec.upgrades){
                if(pair == null || pair.length < 2) continue;
                ItemStack[] custom = drc.customRecipes.get(pair[0]);
                if(custom != null && custom.length > 0){
                    RecipeEntry e = new RecipeEntry(rec, KIND_UNIT);
                    e.unitInput = pair[0];
                    e.itemInputs = custom;
                    e.liquidInputs = liqIns;
                    e.unitOutput = pair[1];
                    e.craftTime = rec.constructTime;
                    for(ItemStack in : custom){
                        addConsumed(in.item, e);
                    }
                }
            }
            return;
        }

        ItemStack[] itemIns = extractItemInputs(rec);
        if(itemIns.length == 0) return;
        RecipeEntry e = new RecipeEntry(rec, KIND_UNIT);
        e.itemInputs = itemIns;
        e.liquidInputs = liqIns;
        e.unitUpgradeGeneric = true;
        e.craftTime = rec.constructTime;
        for(ItemStack in : itemIns){
            addConsumed(in.item, e);
        }
    }

    private static MultiSandConsume findMultiSand(Block b){
        for(Consume c : b.consumers){
            if(c instanceof MultiSandConsume msc && !c.booster && !c.optional){
                return msc;
            }
        }
        return null;
    }

    private static ItemStack[] extractItemInputs(Block b){
        Seq<ItemStack> out = new Seq<>();
        for(Consume c : b.consumers){
            if(c.booster || c.optional) continue;
            if(c instanceof ConsumeItems ci && ci.items != null){
                for(ItemStack s : ci.items){
                    if(s != null && s.item != null) out.add(s);
                }
            }
        }
        return out.toArray(ItemStack.class);
    }

    private static LiquidStack[] extractLiquidInputs(Block b){
        Seq<LiquidStack> out = new Seq<>();
        for(Consume c : b.consumers){
            if(c.booster || c.optional) continue;
            if(c instanceof ConsumeLiquid cl && cl.liquid != null){
                out.add(new LiquidStack(cl.liquid, cl.amount));
            }else if(c instanceof ConsumeLiquids cls && cls.liquids != null){
                for(LiquidStack s : cls.liquids){
                    if(s != null && s.liquid != null) out.add(s);
                }
            }
        }
        return out.toArray(LiquidStack.class);
    }

    private static void registerEntry(RecipeEntry e){
        if(e.itemInputs != null){
            Seq<Item> seen = new Seq<>();
            for(ItemStack in : e.itemInputs){
                if(in != null && in.item != null && !seen.contains(in.item)){
                    seen.add(in.item);
                    addConsumed(in.item, e);
                }
            }
        }
        if(e.itemOutputs != null){
            Seq<Item> seen = new Seq<>();
            for(ItemStack out : e.itemOutputs){
                if(out != null && out.item != null && !seen.contains(out.item)){
                    seen.add(out.item);
                    addProduced(out.item, e);
                }
            }
        }
    }

    private static void addProduced(Item item, RecipeEntry entry){
        producedBy.get(item, Seq::new).add(entry);
    }

    private static void addConsumed(Item item, RecipeEntry entry){
        consumedIn.get(item, Seq::new).add(entry);
    }
}
