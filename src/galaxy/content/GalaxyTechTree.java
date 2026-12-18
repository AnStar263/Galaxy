package galaxy.content;

import arc.struct.*;
import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.ctype.*;
import mindustry.game.*;
import mindustry.type.*;
import mindustry.world.*;

import static mindustry.content.TechTree.*;
import static mindustry.type.ItemStack.*;

/**
 * Dedicated Galaxy Mod technology tree hosted on Taiyin (Moon).
 * Organized into 7 clean vanilla-style main trunks radiating from root:
 *   1. Mining, Industry & Power
 *   2. Logistics, Storage & Cores
 *   3. Units & Factories
 *   4. Resources (Items & Liquids)
 *   5. Campaign Sectors
 *   6. Defense Walls & Turrets
 *   7. Recipe Research (Campaign-only MultiRecipeCrafter unlocks)
 */
public class GalaxyTechTree{
    public static void load(){
        TechNode root = nodeRoot("moon", GalaxyBlocks.changelogDatabase, true, () -> {
            // ================================================================
            // 1. Mining, Industry & Power Branch
            // ================================================================
            node(GalaxyBlocks.steelDrill, () -> {
                // Drills & Extraction
                node(GalaxyBlocks.heavySteelDrill, () -> {});
                node(GalaxyBlocks.psionicExtractor, () -> {});

                // Power Generation & Storage
                node(GalaxyBlocks.handGenerator, () -> {
                    node(GalaxyBlocks.fuelGenerator, () -> {
                        node(GalaxyBlocks.ultimateSolarPanel, () -> {});
                    });
                    node(GalaxyBlocks.psionicReactor, () -> {});
                    node(GalaxyBlocks.heavySteelBattery, () -> {});
                });

                // Smelting, Metal Processing, ISRU & Advanced Fabrication
                node(GalaxyBlocks.steelSmelter, () -> {
                    node(GalaxyBlocks.stampingPress, () -> {
                        node(GalaxyBlocks.highSpeedStampingPress, () -> {});
                        node(GalaxyBlocks.batteryManufacturer, () -> {
                            node(GalaxyBlocks.smallBatteryCharger, () -> {});
                        });
                    });
                    node(GalaxyBlocks.alloyRecombiner, () -> {});
                    node(GalaxyBlocks.biochemicalPlant, () -> {
                        node(GalaxyBlocks.steelCableFoundry, () -> {});
                    });
                    node(GalaxyBlocks.waferSlicer, () -> {
                        node(GalaxyBlocks.lithographyMachine, () -> {
                            node(GalaxyBlocks.compositeFabricWeaver, () -> {
                                node(GalaxyBlocks.ultimateInjector, () -> {});
                            });
                        });
                    });
                    node(GalaxyBlocks.catalyticRefinery, () -> {
                        node(GalaxyBlocks.coalLiquefactionCrucible, () -> {});
                        node(GalaxyBlocks.energeticFuelBlender, () -> {});
                        node(GalaxyBlocks.polymerCompressor, () -> {});
                    });
                    node(GalaxyBlocks.ilmeniteReducer, () -> {});
                });
            });

            // ================================================================
            // 2. Logistics, Storage & Core Infrastructure Branch
            // ================================================================
            node(GalaxyBlocks.heavySteelConveyor, () -> {
                node(GalaxyBlocks.heavySteelBridge, () -> {
                    node(GalaxyBlocks.liquidDistributionTower, () -> {});
                    node(GalaxyBlocks.copperHeatPipe, () -> {});
                });
                node(GalaxyBlocks.heavySteelVault, () -> {
                    node(GalaxyBlocks.itemSharingVault, () -> {
                        node(GalaxyBlocks.heavySteelCore, () -> {
                            node(GalaxyUnits.heavySteelMech, () -> {});
                        });
                    });
                    node(GalaxyBlocks.advancedMendProjector, () -> {
                        node(GalaxyBlocks.advancedForceProjector, () -> {});
                        node(GalaxyBlocks.advancedOverdriveProjector, () -> {});
                    });
                    node(GalaxyBlocks.interplanetaryLaunchPad, () -> {
                        node(GalaxyBlocks.interplanetaryLandingPad, () -> {});
                    });
                });
            });

            // ================================================================
            // 3. Units & Factories Branch
            // ================================================================
            node(GalaxyBlocks.droneFactory, () -> {
                // Specialized Mech & Engineering Airship Platforms
                node(GalaxyBlocks.taianerPad, () -> {
                    node(GalaxyBlocks.praskoPad, () -> {
                        node(GalaxyUnits.praskoAirship, () -> {});
                    });
                    node(GalaxyUnits.taianerMech, () -> {});
                });

                // T1-T5 Aerospace Drone Upgrade Chain (via vanilla Reconstructors)
                node(GalaxyUnits.laserDrone, () -> {
                    node(GalaxyUnits.artilleryAirship,
                        with(GalaxyItems.steelPlate, 300, GalaxyItems.wafer, 150, Items.blastCompound, 225),
                        Seq.with(new Objectives.Research(Blocks.additiveReconstructor)), () -> {
                            node(GalaxyUnits.spreader,
                                with(GalaxyItems.denseSteelPlate, 525, GalaxyItems.wafer, 375, GalaxyItems.siliconBattery, 150),
                                Seq.with(new Objectives.Research(Blocks.multiplicativeReconstructor)), () -> {
                                    node(GalaxyUnits.striker,
                                        with(GalaxyItems.denseSteelPlate, 1200, GalaxyItems.wafer, 750, GalaxyItems.compositeFabric, 525, GalaxyItems.psionicModule, 225),
                                        Seq.with(new Objectives.Research(Blocks.exponentialReconstructor)), () -> {
                                            node(GalaxyUnits.eradicator,
                                                with(GalaxyItems.denseSteelPlate, 2400, GalaxyItems.wafer, 1500, GalaxyItems.compositeFabric, 1200, GalaxyItems.psionicModule, 600, GalaxyItems.siliconBattery, 600),
                                                Seq.with(new Objectives.Research(Blocks.tetrativeReconstructor)), () -> {});
                                        });
                                });
                        });
                });

                // Psionic Ground Mech Upgrade Chain (via vanilla Ground Factory & Reconstructors)
                node(GalaxyUnits.psionicDagger, Seq.with(
                    new Objectives.Research(Blocks.groundFactory),
                    new Objectives.Produce(GalaxyLiquids.psionicFluid)
                ), () -> {
                    node(GalaxyUnits.psionicFortress,
                        with(Items.silicon, 1400, Items.titanium, 900, GalaxyItems.denseSteelPlate, 450, GalaxyItems.psionicModule, 30),
                        Seq.with(new Objectives.Research(Blocks.multiplicativeReconstructor)), () -> {
                            node(GalaxyUnits.psionicReign,
                                with(Items.silicon, 4500, Items.plastanium, 3000, Items.surgeAlloy, 2250, GalaxyItems.denseSteelPlate, 900, GalaxyItems.psionicModule, 600),
                                Seq.with(new Objectives.Research(Blocks.tetrativeReconstructor)), () -> {});
                        });
                });

                // Heavy Arc Assault Mech (via vanilla Ground Factory)
                node(GalaxyUnits.magnetoHowl,
                    with(Items.silicon, 900, GalaxyItems.steelPlate, 650, GalaxyItems.bronzePlate, 450, GalaxyItems.wafer, 300),
                    Seq.with(new Objectives.Research(Blocks.groundFactory)), () -> {});
            });

            // ================================================================
            // 4. Resources Branch (All Galaxy Items & Liquids under single root)
            // ================================================================
            nodeProduce(GalaxyItems.iron, () -> {
                // Steel
                nodeProduce(GalaxyItems.steel, () -> {
                    nodeProduce(GalaxyItems.steelPlate, () -> {
                        nodeProduce(GalaxyItems.denseSteelPlate, () -> {});
                    });
                });

                // Non-Ferrous Metals & Lunar Minerals
                nodeProduce(GalaxyItems.aluminum, () -> {});
                nodeProduce(GalaxyItems.tin, () -> {
                    nodeProduce(GalaxyItems.tinPlate, () -> {});
                    nodeProduce(GalaxyItems.bronze, () -> {
                        nodeProduce(GalaxyItems.bronzePlate, () -> {});
                    });
                });

                // Wafers, Lithography & Batteries
                nodeProduce(GalaxyItems.wafer, () -> {
                    nodeProduce(GalaxyItems.circuitBoard, () -> {
                        nodeProduce(GalaxyItems.microchip, () -> {
                            nodeProduce(GalaxyItems.highEndProcessor, () -> {});
                        });
                    });
                    nodeProduce(GalaxyItems.siliconBatteryEmpty, () -> {
                        nodeProduce(GalaxyItems.siliconBattery, () -> {});
                    });
                });

                // Fibers, Paper & Psionics
                nodeProduce(GalaxyItems.thread, () -> {
                    nodeProduce(GalaxyItems.steelCable, () -> {});
                });
                nodeProduce(GalaxyItems.plantFiber, () -> {
                    nodeProduce(GalaxyItems.paper, () -> {
                        nodeProduce(GalaxyItems.compositeFabric, () -> {
                            nodeProduce(GalaxyItems.psionicModule, () -> {});
                        });
                    });
                });

                nodeProduce(GalaxyItems.moonSand, () -> {});
                nodeProduce(GalaxyItems.ilmenite, () -> {});

                // Liquids
                nodeProduce(GalaxyLiquids.fuel, () -> {
                    nodeProduce(GalaxyLiquids.thermiteFuel, () -> {});
                    nodeProduce(GalaxyLiquids.ethylene, () -> {
                        nodeProduce(GalaxyItems.plastic, () -> {});
                        nodeProduce(GalaxyItems.bioGel, () -> {});
                        nodeProduce(GalaxyItems.polyethyleneInsulationPlate, () -> {});
                    });
                });
                nodeProduce(GalaxyLiquids.psionicFluid, () -> {});
            });

            // ================================================================
            // 5. Campaign Sectors Branch (Taiyin / Moon)
            // ================================================================
            node(GalaxySectors.crashLanding, () -> {
                node(GalaxySectors.lunarRift, Seq.with(
                    new Objectives.SectorComplete(GalaxySectors.crashLanding)
                ), () -> {
                    node(GalaxySectors.farSideCitadel, Seq.with(
                        new Objectives.SectorComplete(GalaxySectors.lunarRift)
                    ), () -> {});
                });
            });

            // ================================================================
            // 6. Defense Walls & Turrets Branch
            // ================================================================
            node(GalaxyTurrets.chargeBeamSmall, () -> {
                // Defensive Walls
                node(GalaxyBlocks.steelWall, () -> {
                    node(GalaxyBlocks.largeHeavySteelWall, () -> {
                        node(GalaxyBlocks.lightningCounterWall, () -> {});
                        node(GalaxyBlocks.psionicShieldWall, () -> {
                            node(GalaxyBlocks.psionicWallUpgrader, () -> {});
                        });
                        node(GalaxyBlocks.adaptiveArmorWall, () -> {});
                    });
                });

                // Energy, Arc & Laser Turrets
                node(GalaxyTurrets.arcMk1, () -> {
                    node(GalaxyTurrets.arcMk2, () -> {});
                    node(GalaxyTurrets.arcImpact, () -> {});
                    node(GalaxyTurrets.plasmaCannon, () -> {});
                });
                node(GalaxyTurrets.particleEnergyLauncher, () -> {
                    node(GalaxyTurrets.u5cBeam, () -> {});
                    node(GalaxyTurrets.prismTower, () -> {});
                });
                node(GalaxyTurrets.particleLaser, () -> {
                    node(GalaxyTurrets.thunder, () -> {
                        node(GalaxyTurrets.clusterLaser, () -> {});
                    });
                });

                // Kinetic & Ballistic Turrets
                node(GalaxyTurrets.polaris, () -> {
                    node(GalaxyTurrets.particleProjector, () -> {
                        node(GalaxyTurrets.particleOscillator, () -> {
                            node(GalaxyTurrets.burstScatter, () -> {});
                            node(GalaxyTurrets.seagull, () -> {
                                node(GalaxyTurrets.oryx, () -> {});
                            });
                            node(GalaxyTurrets.concentratedCannon, () -> {});
                        });
                    });
                    node(GalaxyTurrets.tsunami, () -> {});
                    node(GalaxyTurrets.cinder, () -> {});
                });
            });

            // ================================================================
            // 7. Recipe Research Branch (Multi-Recipe Crafter Unlocks, Campaign Only)
            // ================================================================
            node(GalaxyRecipes.recipeBranchRoot, () -> {
                // Smelting & Bronze chain
                node(GalaxyRecipes.smelterCoalSteel, Seq.with(
                    new Objectives.Research(GalaxyBlocks.steelSmelter)
                ), () -> {
                    node(GalaxyRecipes.smelterBronze, Seq.with(
                        new Objectives.Research(GalaxyBlocks.steelSmelter),
                        new Objectives.Produce(GalaxyItems.tin)
                    ), () -> {
                        node(GalaxyRecipes.pressBronzePlate, Seq.with(
                            new Objectives.Research(GalaxyBlocks.stampingPress)
                        ), () -> {});
                    });
                });

                // Stamping Press chain
                node(GalaxyRecipes.pressTinPlate, Seq.with(
                    new Objectives.Research(GalaxyBlocks.stampingPress),
                    new Objectives.Produce(GalaxyItems.tin)
                ), () -> {});

                // Biochemical Plant chain
                node(GalaxyRecipes.bioPaper, Seq.with(
                    new Objectives.Research(GalaxyBlocks.biochemicalPlant)
                ), () -> {
                    node(GalaxyRecipes.bioGel, Seq.with(
                        new Objectives.Research(GalaxyBlocks.biochemicalPlant),
                        new Objectives.Produce(GalaxyLiquids.ethylene)
                    ), () -> {});
                });

                // Polymer Compressor chain
                node(GalaxyRecipes.polymerPlastic, Seq.with(
                    new Objectives.Research(GalaxyBlocks.polymerCompressor)
                ), () -> {
                    node(GalaxyRecipes.polymerInsulation, Seq.with(
                        new Objectives.Research(GalaxyBlocks.polymerCompressor)
                    ), () -> {});
                });
            });
        });

        GalaxyPlanets.moon.techTree = root;
        root.addPlanet(GalaxyPlanets.moon);
        root.addDatabaseTab(GalaxyPlanets.moon);

        // Keep Galaxy blocks, items, liquids, and units buildable on Serpulo saves & custom maps too
        // (while keeping Taiyin sector presets exclusive to Taiyin)
        root.each(node -> {
            if(node.content != null && !(node.content instanceof SectorPreset)){
                node.content.shownPlanets.add(Planets.serpulo);
            }
        });

        // Interplanetary logistics pads, Copper Heat Pipe & Coal Liquefaction Crucible are buildable on ALL planets
        GalaxyBlocks.interplanetaryLaunchPad.shownPlanets.add(Planets.erekir);
        GalaxyBlocks.interplanetaryLandingPad.shownPlanets.add(Planets.erekir);
        GalaxyBlocks.copperHeatPipe.shownPlanets.add(Planets.erekir);
        GalaxyBlocks.coalLiquefactionCrucible.shownPlanets.add(Planets.erekir);

        // Keep ALL vanilla Serpulo blocks, items, liquids, and units available on Taiyin (Moon)
        // (excluding Serpulo SectorPresets so Serpulo campaign sectors never leak onto Moon)
        if(Planets.serpulo.techTree != null){
            Planets.serpulo.techTree.each(node -> {
                if(node.content != null && !(node.content instanceof SectorPreset)){
                    node.content.shownPlanets.add(GalaxyPlanets.moon);
                }
            });
        }
        // Also ensure all Serpulo items, liquids, and sandbox utility blocks are included
        for(Item item : Items.serpuloItems){
            item.shownPlanets.add(GalaxyPlanets.moon);
        }
        Liquids.water.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.slag.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.oil.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.cryofluid.shownPlanets.add(GalaxyPlanets.moon);
        // Keep vanilla Serpulo tech-tree utility blocks available on Taiyin too.
        // Note: Do NOT add Planets to universal sandbox blocks (itemSource/itemVoid/liquidSource/
        // liquidVoid/powerSource/powerVoid/payloadSource/payloadVoid); their shownPlanets is
        // intentionally empty so UnlockableContent.isOnPlanet(...) remains true on ALL planets.
        allowVanillaOnMoon(
            Blocks.mender, Blocks.illuminator, Blocks.incinerator
        );

        // Also show lunar environment blocks & ores in Taiyin's planet database tab
        UnlockableContent[] envBlocks = {
            GalaxyBlocks.moonStone, GalaxyBlocks.moonCrater, GalaxyBlocks.moonSandFloor,
            GalaxyBlocks.lunarBasalt, GalaxyBlocks.darkRegolith, GalaxyBlocks.lunarIce,
            GalaxyBlocks.psionicPool, GalaxyBlocks.moonStoneWall, GalaxyBlocks.lunarBasaltWall,
            GalaxyBlocks.moonBoulder, GalaxyBlocks.oreIron, GalaxyBlocks.oreAluminum,
            GalaxyBlocks.oreTin, GalaxyBlocks.oreIlmenite
        };
        for(UnlockableContent c : envBlocks){
            c.shownPlanets.add(GalaxyPlanets.moon);
            c.shownPlanets.add(Planets.serpulo);
            c.databaseTabs.add(GalaxyPlanets.moon);
        }
    }

    private static void allowVanillaOnMoon(Block... blocks){
        for(Block b : blocks){
            if(b != null){
                b.shownPlanets.add(GalaxyPlanets.moon);
            }
        }
    }
}
