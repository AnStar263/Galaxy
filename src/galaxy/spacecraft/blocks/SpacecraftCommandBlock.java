package galaxy.spacecraft.blocks;

import arc.struct.*;
import mindustry.world.meta.*;

/**
 * Spacecraft Command & Avionics Module.
 * Exactly one command block is required per spacecraft; its tier governs max hull span and navigation range:
 *   - Tier 1: 11x11 span, local / parent-moon flights (Serpulo <-> Taiyin)
 *   - Tier 2: 17x17 span, intra-solar-system flights (including Erekir & future planets)
 *   - Tier 3: 25x25 span, deep-space / cross-star flights (third-party planet mods)
 */
public class SpacecraftCommandBlock extends SpacecraftModuleBlock{
    public int tier = 1;
    public int maxSpan = 11;
    /** 1 = parent-moon, 2 = same star system, 3 = deep space / all mods. */
    public int navRange = 1;

    public SpacecraftCommandBlock(String name){
        super(name);
        moduleCategory = ModuleCategory.COMMAND;
        dryMass = 14f;
        heatResist = 80f;
        flags = EnumSet.of(BlockFlag.core);
    }
}
