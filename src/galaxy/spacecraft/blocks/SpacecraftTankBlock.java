package galaxy.spacecraft.blocks;

import arc.*;
import arc.graphics.g2d.*;
import galaxy.spacecraft.physics.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;

/**
 * Pressurized spacecraft propellant tank accepting Oil, Hydrogen, Refined Fuel, Thermite Fuel, or Psionic Fluid.
 */
public class SpacecraftTankBlock extends SpacecraftModuleBlock{
    public TextureRegion bottomRegion;
    public TextureRegion topRegion;

    public SpacecraftTankBlock(String name){
        super(name);
        moduleCategory = ModuleCategory.TANK;
        hasLiquids = true;
        outputsLiquid = true;
        liquidCapacity = 600f;
        dryMass = 8f;
        heatResist = 40f;
    }

    @Override
    public void load(){
        super.load();
        bottomRegion = Core.atlas.find(name + "-bottom");
        topRegion = Core.atlas.find(name + "-top", region);
    }

    public class SpacecraftTankBuild extends Building{
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            if(!OrbitalMechanics.isSupportedPropellant(liquid)) return false;
            return (liquids.currentAmount() <= 0.01f || liquids.current() == liquid) && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void draw(){
            if(bottomRegion != null && bottomRegion.found()){
                Draw.rect(bottomRegion, x, y);
            }
            if(liquids.currentAmount() > 0.01f && liquids.current() != null){
                Draw.color(liquids.current().color, arc.math.Mathf.clamp(liquids.currentAmount() / liquidCapacity));
                Fill.rect(x, y, size * mindustry.Vars.tilesize * 0.68f, size * mindustry.Vars.tilesize * 0.68f);
                Draw.color();
            }
            if(topRegion != null && topRegion.found()){
                Draw.rect(topRegion, x, y);
            }else{
                Draw.rect(region, x, y);
            }
        }
    }
}
