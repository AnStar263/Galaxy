package galaxy.content;

import galaxy.type.*;
import galaxy.world.blocks.production.*;
import mindustry.content.*;

import static mindustry.type.ItemStack.*;

/**
 * Campaign-only recipe unlocks for MultiRecipeCrafter facilities and LithographyMachine process
 * nodes, organized under a dedicated Recipe Research branch in GalaxyTechTree.
 *
 * Default unlocked starter recipes (no RecipeUnlock bound, 1 per multi-recipe facility):
 *   - Metal Smelter:       1 Iron + 1 Coal -> 1 Steel (no power)
 *   - Stamping Press:      2 Steel -> 1 Steel Plate
 *   - High-Speed Press:    2 Steel Plate + 1 Surge Alloy -> 2 Dense Steel Plate
 *   - Biochemical Plant:   3 Spore Pod -> 2 Thread
 *   - Polymer Compressor:  2 Iron + Ethylene -> 2 Plastanium
 *   - Lithography Machine: 100nm (2 Wafer + 1 Tin + 12/s Water -> 1 Circuit Board)
 *   - Ultimate Injector:   Psionic Module
 *
 * All other multi-recipe / process-node options start locked in campaign mode and unlock via
 * Serpulo's or Taiyin's dedicated Recipe Research tech branch.
 * In custom / sandbox / non-campaign games, every recipe is unlocked by default.
 */
public class GalaxyRecipes{
    public static RecipeUnlock
        recipeBranchRoot,
        taiyinRecipeBranchRoot,
        smelterCoalSteel,
        smelterBronze,
        pressTinPlate,
        pressBronzePlate,
        bioPaper,
        bioGel,
        polymerPlastic,
        polymerInsulation,
        litho10nm,
        litho1nm,
        injectorResonantCrystal;

    public static void load(){
        // Root hub node of Serpulo's Recipe Research tech tree branch (always visible/unlocked)
        recipeBranchRoot = new RecipeUnlock("recipe-branch-root", null){
            {
                alwaysUnlocked = true;
                customSpriteName = "galaxy-recipe-branch";
            }

            @Override
            public boolean showUnlock(){
                return false;
            }
        };

        // Root hub node of Taiyin's standalone Recipe Research tech tree branch (always visible/unlocked)
        taiyinRecipeBranchRoot = new RecipeUnlock("taiyin-recipe-branch-root", null){
            {
                alwaysUnlocked = true;
                customSpriteName = "galaxy-recipe-branch";
            }

            @Override
            public boolean showUnlock(){
                return false;
            }
        };

        // 1. Metal Smelter (recipe 0 = 1 Iron + 1 Coal -> 1 Steel, no power, stays unlocked by default)
        smelterCoalSteel = new RecipeUnlock(
            "recipe-coal-steel",
            GalaxyItems.steel,
            with(GalaxyItems.iron, 120, Items.coal, 120, GalaxyItems.steel, 40)
        );
        bind(GalaxyBlocks.steelSmelter, 1, smelterCoalSteel);

        smelterBronze = new RecipeUnlock(
            "recipe-bronze-smelting",
            GalaxyItems.bronze,
            with(Items.copper, 150, GalaxyItems.tin, 80, GalaxyItems.steel, 60)
        );
        bind(GalaxyBlocks.steelSmelter, 2, smelterBronze);

        // 2. Stamping Press (recipe 0 = 2 Steel -> 1 Steel Plate stays unlocked by default)
        pressTinPlate = new RecipeUnlock(
            "recipe-tin-plate",
            GalaxyItems.tinPlate,
            with(GalaxyItems.tin, 140, GalaxyItems.steelPlate, 60)
        );
        bind(GalaxyBlocks.stampingPress, 1, pressTinPlate);

        pressBronzePlate = new RecipeUnlock(
            "recipe-bronze-plate",
            GalaxyItems.bronzePlate,
            with(GalaxyItems.bronze, 160, GalaxyItems.steelPlate, 80)
        );
        bind(GalaxyBlocks.stampingPress, 2, pressBronzePlate);

        // 3. Biochemical Plant (recipe 1 = 3 Spore Pod -> 2 Thread stays unlocked by default;
        //    indices are preserved unchanged for full save compatibility)
        bioPaper = new RecipeUnlock(
            "recipe-paper-making",
            GalaxyItems.paper,
            with(Items.sporePod, 120, GalaxyItems.thread, 80, Items.silicon, 100)
        );
        bind(GalaxyBlocks.biochemicalPlant, 2, bioPaper);

        bioGel = new RecipeUnlock(
            "recipe-bio-gel",
            GalaxyItems.bioGel,
            with(Items.sporePod, 180, GalaxyItems.steelPlate, 100, Items.plastanium, 120)
        );
        bind(GalaxyBlocks.biochemicalPlant, 0, bioGel);

        // 4. Polymer Compressor (recipe 0 = 2 Iron + Ethylene -> 2 Plastanium stays unlocked by default)
        polymerPlastic = new RecipeUnlock(
            "recipe-plastic-synthesis",
            GalaxyItems.plastic,
            with(Items.plastanium, 150, Items.titanium, 180, Items.silicon, 160)
        );
        bind(GalaxyBlocks.polymerCompressor, 1, polymerPlastic);

        polymerInsulation = new RecipeUnlock(
            "recipe-polyethylene-insulation",
            GalaxyItems.polyethyleneInsulationPlate,
            with(GalaxyItems.plastic, 140, GalaxyItems.aluminum, 180, Items.coal, 200)
        );
        bind(GalaxyBlocks.polymerCompressor, 2, polymerInsulation);

        // 5. Lithography Machine (tier 0 = 100nm Circuit Board stays unlocked by default)
        litho10nm = new RecipeUnlock(
            "recipe-litho-10nm",
            GalaxyItems.microchip,
            with(GalaxyItems.wafer, 250, GalaxyItems.circuitBoard, 200, GalaxyItems.denseSteelPlate, 150)
        );
        bind(GalaxyBlocks.lithographyMachine, 1, litho10nm);

        litho1nm = new RecipeUnlock(
            "recipe-litho-1nm",
            GalaxyItems.highEndProcessor,
            with(GalaxyItems.wafer, 400, GalaxyItems.microchip, 250, GalaxyItems.compositeFabric, 200)
        );
        bind(GalaxyBlocks.lithographyMachine, 2, litho1nm);

        // 6. Ultimate Injector (recipe 0 = Psionic Module stays unlocked by default;
        //    recipe 1 = Resonant Crystal synthesis unlocks on Taiyin after Psionic Abyss)
        injectorResonantCrystal = new RecipeUnlock(
            "recipe-resonant-crystal",
            GalaxyItems.resonantCrystal,
            with(GalaxyItems.moonSand, 300, GalaxyItems.microchip, 120, GalaxyItems.resonantCrystal, 80)
        );
        bind(GalaxyBlocks.ultimateInjector, 1, injectorResonantCrystal);
    }

    private static void bind(mindustry.world.Block block, int recipeIndex, RecipeUnlock unlock){
        if(block instanceof MultiRecipeCrafter mrc){
            mrc.bindRecipeUnlock(recipeIndex, unlock);
        }else if(block instanceof LithographyMachine lm){
            lm.bindTierUnlock(recipeIndex, unlock);
        }
    }
}
