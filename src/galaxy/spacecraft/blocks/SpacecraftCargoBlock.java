package galaxy.spacecraft.blocks;

import mindustry.gen.*;
import mindustry.type.*;

/**
 * Spacecraft Cargo Hold storing arbitrary mixed items loaded via conveyors and unloaded via unloaders.
 */
public class SpacecraftCargoBlock extends SpacecraftModuleBlock{
    public SpacecraftCargoBlock(String name){
        super(name);
        moduleCategory = ModuleCategory.CARGO;
        hasItems = true;
        itemCapacity = 1200;
        separateItemCapacity = false;
        dryMass = 7f;
        heatResist = 50f;
    }

    public class SpacecraftCargoBuild extends Building{
        @Override
        public boolean acceptItem(Building source, Item item){
            return items.total() < itemCapacity;
        }
    }
}
