package galaxy.spacecraft.blocks;

import arc.graphics.g2d.*;
import mindustry.graphics.*;
import mindustry.world.*;
import mindustry.world.meta.*;

/**
 * Base class for all DIY spacecraft structural, command, tank, cargo, heat-shield, and thruster blocks.
 * Dockyards scan connected SpacecraftModuleBlocks and compute spacecraft mass, aerodynamics, and balance.
 */
public class SpacecraftModuleBlock extends Block{
    public enum ModuleCategory{
        COMMAND, HULL, HEAT_SHIELD, TANK, CARGO, THRUSTER
    }

    /** Custom stat for spacecraft dry mass. */
    public static final Stat dryMassStat = new Stat("galaxy-mass");

    /** Dry structural mass in metric tons (t) per block. */
    public float dryMass = 2.5f;
    /** Thermal protection rating against atmospheric reentry plasma heat. */
    public float heatResist = 25f;
    /** True if this block acts as a dedicated reentry Thermal Protection System (TPS) heat shield. */
    public boolean isHeatShield = false;
    /** Structural category used during assembly validation. */
    public ModuleCategory moduleCategory = ModuleCategory.HULL;

    public SpacecraftModuleBlock(String name){
        super(name);
        solid = true;
        update = true;
        destructible = true;
        rebuildable = true;
        group = BlockGroup.none;
        buildCostMultiplier = 0.8f;
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(dryMassStat, dryMass, StatUnit.none);
    }

    public TextureRegion spacecraftIcon(){
        return fullIcon != null && fullIcon.found() ? fullIcon : region;
    }
}
