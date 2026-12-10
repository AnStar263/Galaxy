package galaxy.world.consumers;

import arc.struct.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.units.*;
import mindustry.world.blocks.units.Reconstructor.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Dynamic item consumer for Reconstructor blocks that switches required items
 * based on the incoming UnitType payload while keeping vanilla recipes intact.
 */
public class DynamicReconstructorConsume extends ConsumeItemDynamic{
    public final ItemStack[] defaultItems;
    public final ObjectMap<UnitType, ItemStack[]> customRecipes;

    public DynamicReconstructorConsume(ItemStack[] defaultItems, ObjectMap<UnitType, ItemStack[]> customRecipes){
        super(build -> resolveItems(build, defaultItems, customRecipes));
        this.defaultItems = defaultItems;
        this.customRecipes = customRecipes;
    }

    private static ItemStack[] resolveItems(Building build, ItemStack[] defaultItems, ObjectMap<UnitType, ItemStack[]> customRecipes){
        if(build instanceof ReconstructorBuild rb && rb.payload != null && rb.payload.unit != null){
            ItemStack[] custom = customRecipes.get(rb.payload.unit.type);
            if(custom != null){
                return custom;
            }
        }
        return defaultItems;
    }

    @Override
    public void apply(Block block){
        super.apply(block);
        multiplier = b -> Vars.state.rules.unitCost(b.team);
        registerStacks(block, defaultItems);
        for(ItemStack[] stacks : customRecipes.values()){
            registerStacks(block, stacks);
        }
    }

    private void registerStacks(Block block, ItemStack[] stacks){
        for(ItemStack stack : stacks){
            if(block.itemFilter != null && stack.item.id < block.itemFilter.length){
                block.itemFilter[stack.item.id] = true;
            }
            if(block instanceof Reconstructor rec && rec.capacities != null && stack.item.id < rec.capacities.length){
                int cap = stack.amount * 2;
                rec.capacities[stack.item.id] = Math.max(rec.capacities[stack.item.id], cap);
                rec.itemCapacity = Math.max(rec.itemCapacity, cap);
            }
        }
    }

    @Override
    public void display(Stats stats){
        stats.add(Stat.input, StatValues.items(false, defaultItems));
        customRecipes.each((fromUnit, stacks) -> {
            stats.add(Stat.input, table -> {
                table.row();
                table.table(t -> {
                    t.left();
                    t.image(fromUnit.uiIcon).size(24f).padRight(4f);
                    t.add(fromUnit.localizedName + " -> ").color(Pal.accent).padRight(6f);
                    for(ItemStack stack : stacks){
                        t.add(StatValues.stack(stack)).padRight(6f);
                    }
                }).left().padTop(2f);
            });
        });
    }
}
