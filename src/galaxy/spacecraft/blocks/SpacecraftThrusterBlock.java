package galaxy.spacecraft.blocks;

/**
 * Directional (-Y downward nozzle) spacecraft propulsion thruster module.
 */
public class SpacecraftThrusterBlock extends SpacecraftModuleBlock{
    public enum ThrusterType{
        CHEMICAL,
        PSIONIC
    }

    public ThrusterType thrusterType = ThrusterType.CHEMICAL;
    /** Base thrust in kilonewtons (kN) before fuel/atmosphere modifiers. */
    public float baseThrustKn = 280f;
    /** Required empty tiles directly below (-Y) the nozzle to pass assembly clearance. */
    public int nozzleClearance = 3;

    public SpacecraftThrusterBlock(String name){
        super(name);
        moduleCategory = ModuleCategory.THRUSTER;
        rotate = false;
        dryMass = 10f;
        heatResist = 65f;
    }
}
