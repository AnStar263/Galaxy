package galaxy.world.blocks.production;

import arc.*;
import arc.math.*;
import mindustry.graphics.*;
import mindustry.logic.*;
import mindustry.ui.*;
import mindustry.world.blocks.heat.*;
import mindustry.world.meta.*;

/**
 * Multi-recipe configurable crafter that also requires thermal input (HeatConsumer),
 * compatible with vanilla heaters/conductors and Galaxy's undirected Copper Heat Pipe.
 *
 * Kept as a dedicated subclass of MultiRecipeCrafter so non-thermal multi-recipe factories
 * do not implement HeatConsumer and will never draw heat from adjacent thermal networks.
 */
public class HeatMultiRecipeCrafter extends MultiRecipeCrafter{
    /** Base heat requirement for 100% efficiency. */
    public float heatRequirement = 10f;
    /** After heat meets heatRequirement, excess heat scales efficiency by this factor. */
    public float overheatScale = 0.5f;
    /** Maximum efficiency reachable via overheating. */
    public float maxEfficiency = 2f;

    public HeatMultiRecipeCrafter(String name){
        super(name);
        buildType = HeatMultiRecipeCrafterBuild::new;
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("heat", (HeatMultiRecipeCrafterBuild entity) ->
            new Bar(
                () -> Core.bundle.format("bar.heatpercent", (int)(entity.heat + 0.01f), (int)(entity.efficiencyScale() * 100 + 0.01f)),
                () -> Pal.lightOrange,
                () -> heatRequirement <= 0f ? 1f : entity.heat / heatRequirement
            )
        );
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.input, heatRequirement, StatUnit.heatUnits);
        stats.add(Stat.maxEfficiency, (int)(maxEfficiency * 100f), StatUnit.percent);
    }

    public class HeatMultiRecipeCrafterBuild extends MultiRecipeCrafterBuild implements HeatConsumer{
        public float[] sideHeat = new float[4];
        public float heat = 0f;

        @Override
        public void updateTile(){
            heat = calculateHeat(sideHeat);
            super.updateTile();
        }

        @Override
        public BlockStatus status(){
            if(heatRequirement > 0f && heat <= 0f && enabled) return BlockStatus.noInput;
            return super.status();
        }

        @Override
        public boolean shouldConsume(){
            return (heatRequirement <= 0f || heat > 0f) && super.shouldConsume();
        }

        @Override
        public float heatRequirement(){
            return heatRequirement;
        }

        @Override
        public float[] sideHeat(){
            return sideHeat;
        }

        @Override
        public float warmupTarget(){
            return heatRequirement <= 0f ? 1f : Mathf.clamp(heat / heatRequirement);
        }

        @Override
        public double sense(LAccess sensor){
            if(sensor == LAccess.heat) return heat;
            return super.sense(sensor);
        }

        @Override
        public float efficiencyScale(){
            if(heatRequirement <= 0f) return 1f;
            float over = Math.max(heat - heatRequirement, 0f);
            return Math.min(Mathf.clamp(heat / heatRequirement) + over / heatRequirement * overheatScale, maxEfficiency);
        }
    }
}
