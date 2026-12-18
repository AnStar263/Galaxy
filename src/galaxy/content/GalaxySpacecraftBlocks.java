package galaxy.content;

import galaxy.spacecraft.blocks.*;
import mindustry.content.*;
import mindustry.type.*;
import mindustry.world.*;

import static mindustry.type.ItemStack.*;

/**
 * Registry for all 12 DIY Spacecraft modules, dockyard, and landing beacon blocks.
 */
public class GalaxySpacecraftBlocks{
    public static Block
        spacecraftDockyard,
        spacecraftLandingBeacon,
        spacecraftCommandT1,
        spacecraftCommandT2,
        spacecraftCommandT3,
        spacecraftHull,
        spacecraftHeatShield,
        spacecraftFuelTank,
        spacecraftCargoBay,
        spacecraftChemThruster,
        spacecraftRcsThruster,
        spacecraftPsionicThruster;

    public static void load(){
        // ============================================================
        // Tier 1: Serpulo-compatible starter aerospace modules (unlocks Taiyin entry)
        // ============================================================
        spacecraftDockyard = new SpacecraftDockyardBlock("spacecraft-dockyard"){{
            requirements(Category.effect, with(
                Items.titanium, 120,
                Items.silicon, 100,
                Items.plastanium, 80,
                Items.surgeAlloy, 40
            ));
            health = 1200;
        }};

        spacecraftLandingBeacon = new SpacecraftLandingBeaconBlock("spacecraft-landing-beacon"){{
            requirements(Category.effect, with(
                Items.titanium, 60,
                Items.silicon, 50,
                Items.metaglass, 40
            ));
            health = 520;
        }};

        spacecraftCommandT1 = new SpacecraftCommandBlock("spacecraft-command-t1"){{
            requirements(Category.effect, with(
                Items.silicon, 100,
                Items.metaglass, 60,
                Items.plastanium, 60,
                Items.surgeAlloy, 30
            ));
            size = 2;
            health = 800;
            tier = 1;
            maxSpan = 11;
            navRange = 1;
            dryMass = 10f;
            heatResist = 65f;
        }};

        spacecraftHull = new SpacecraftModuleBlock("spacecraft-hull"){{
            requirements(Category.effect, with(
                Items.titanium, 12,
                Items.plastanium, 6
            ));
            moduleCategory = ModuleCategory.HULL;
            size = 1;
            health = 420;
            dryMass = 2.5f;
            heatResist = 20f;
        }};

        spacecraftHeatShield = new SpacecraftModuleBlock("spacecraft-heat-shield"){{
            requirements(Category.effect, with(
                Items.metaglass, 12,
                Items.plastanium, 10,
                Items.phaseFabric, 4
            ));
            moduleCategory = ModuleCategory.HEAT_SHIELD;
            isHeatShield = true;
            size = 1;
            health = 780;
            dryMass = 3.0f;
            heatResist = 110f;
        }};

        spacecraftFuelTank = new SpacecraftTankBlock("spacecraft-fuel-tank"){{
            requirements(Category.effect, with(
                Items.titanium, 45,
                Items.metaglass, 35,
                Items.plastanium, 25
            ));
            size = 2;
            health = 620;
            liquidCapacity = 600f;
            dryMass = 5.0f;
            heatResist = 35f;
        }};

        spacecraftCargoBay = new SpacecraftCargoBlock("spacecraft-cargo-bay"){{
            requirements(Category.effect, with(
                Items.titanium, 50,
                Items.plastanium, 35,
                Items.silicon, 30
            ));
            size = 2;
            health = 680;
            itemCapacity = 1200;
            dryMass = 4.5f;
            heatResist = 40f;
        }};

        spacecraftChemThruster = new SpacecraftThrusterBlock("spacecraft-chem-thruster"){{
            requirements(Category.effect, with(
                Items.titanium, 60,
                Items.silicon, 50,
                Items.plastanium, 40,
                Items.thorium, 30
            ));
            thrusterType = ThrusterType.CHEMICAL;
            size = 2;
            health = 640;
            baseThrustKn = 750f;
            nozzleClearance = 3;
            dryMass = 7.0f;
            heatResist = 55f;
        }};

        spacecraftRcsThruster = new SpacecraftThrusterBlock("spacecraft-rcs-thruster"){{
            requirements(Category.effect, with(
                Items.titanium, 20,
                Items.silicon, 20,
                Items.metaglass, 12
            ));
            thrusterType = ThrusterType.RCS;
            size = 1;
            health = 280;
            baseThrustKn = 120f;
            torqueAssist = 650f;
            nozzleClearance = 1;
            dryMass = 2.0f;
            heatResist = 30f;
        }};

        // ============================================================
        // Tier 2 & 3: Taiyin deep-space aerospace upgrades
        // ============================================================
        spacecraftCommandT2 = new SpacecraftCommandBlock("spacecraft-command-t2"){{
            requirements(Category.effect, with(
                GalaxyItems.denseSteelPlate, 60,
                GalaxyItems.aluminum, 80,
                GalaxyItems.microchip, 25,
                GalaxyItems.siliconBattery, 20
            ));
            size = 3;
            health = 1600;
            tier = 2;
            maxSpan = 17;
            navRange = 2;
            dryMass = 18f;
            heatResist = 110f;
        }};

        spacecraftCommandT3 = new SpacecraftCommandBlock("spacecraft-command-t3"){{
            requirements(Category.effect, with(
                GalaxyItems.denseSteelPlate, 120,
                GalaxyItems.highEndProcessor, 15,
                GalaxyItems.psionicModule, 25,
                Items.phaseFabric, 50
            ));
            size = 3;
            health = 2600;
            tier = 3;
            maxSpan = 25;
            navRange = 3;
            dryMass = 24f;
            heatResist = 150f;
        }};

        spacecraftPsionicThruster = new SpacecraftThrusterBlock("spacecraft-psionic-thruster"){{
            requirements(Category.effect, with(
                GalaxyItems.denseSteelPlate, 50,
                GalaxyItems.psionicModule, 12,
                GalaxyItems.microchip, 12
            ));
            thrusterType = ThrusterType.PSIONIC;
            size = 2;
            health = 820;
            baseThrustKn = 480f;
            nozzleClearance = 3;
            dryMass = 6.5f;
            heatResist = 75f;
        }};

        Block[] all = {
            spacecraftDockyard, spacecraftLandingBeacon,
            spacecraftCommandT1, spacecraftCommandT2, spacecraftCommandT3,
            spacecraftHull, spacecraftHeatShield, spacecraftFuelTank, spacecraftCargoBay,
            spacecraftChemThruster, spacecraftRcsThruster, spacecraftPsionicThruster
        };
        for(Block b : all){
            b.shownPlanets.addAll(Planets.serpulo, Planets.erekir);
        }
    }
}
