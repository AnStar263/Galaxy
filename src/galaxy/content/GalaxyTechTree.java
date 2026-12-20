package galaxy.content;

import arc.struct.*;
import galaxy.spacecraft.system.*;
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
 * Organized into 8 clean vanilla-style main trunks radiating from root:
 *   1. Mining & Power
 *   2. Smelting, Industry, ISRU & Advanced Fabrication
 *   3. Logistics, Storage & Cores
 *   4. Units & Factories
 *   5. Resources (Items & Liquids)
 *   6. Campaign Sectors
 *   7. Defense Walls & Turrets
 *   8. Recipe Research (Campaign-only MultiRecipeCrafter unlocks)
 */
public class GalaxyTechTree{
    public static void load(){
        TechNode root = nodeRoot("moon", GalaxyBlocks.changelogDatabase, true, () -> {
            // ================================================================
            // 1. Mining & Power Branch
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
            });

            // ================================================================
            // 2. Smelting, Metal Processing, ISRU & Advanced Fabrication Branch
            // ================================================================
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
                    node(GalaxyBlocks.lunarElectrolyzer, () -> {
                        node(GalaxyBlocks.coalLiquefactionCrucible, () -> {});
                        node(GalaxyBlocks.lunarAtmosphericConcentrator, () -> {});
                    });
                    node(GalaxyBlocks.energeticFuelBlender, () -> {});
                    node(GalaxyBlocks.polymerCompressor, () -> {});
                });
                node(GalaxyBlocks.ilmeniteReducer, () -> {});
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
                    node(GalaxySpacecraftBlocks.spacecraftCommandT2, () -> {
                        node(GalaxySpacecraftBlocks.spacecraftCommandT3, () -> {
                            node(GalaxySpacecraftBlocks.spacecraftPsionicThruster, () -> {});
                        });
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
            // 5. Resources Branch (Iron & Copper same tier -> Ilmenite -> Aluminum -> Tin)
            // ================================================================
            nodeProduce(GalaxyItems.iron, () -> {
                // 1) Copper is same-tier starter companion alongside Iron
                nodeProduce(Items.copper, () -> {});

                // 2) Ilmenite — unlocked immediately after Iron; Aluminum & Tin unlock in parallel branches
                nodeProduce(GalaxyItems.ilmenite, () -> {
                    nodeProduce(GalaxyItems.aluminum, () -> {});
                    nodeProduce(GalaxyItems.tin, () -> {
                        nodeProduce(GalaxyItems.tinPlate, () -> {});
                        nodeProduce(GalaxyItems.bronze, () -> {
                            nodeProduce(GalaxyItems.bronzePlate, () -> {});
                        });
                    });
                });

                // 2) Steel -> Processing, Electronics, Bio & Late-Game Fluids
                nodeProduce(GalaxyItems.steel, () -> {
                    nodeProduce(GalaxyItems.steelPlate, () -> {
                        nodeProduce(GalaxyItems.denseSteelPlate, () -> {
                            // Petrochemical & Energetic Fuels (Catalytic Refinery requires Dense Steel Plate)
                            nodeProduce(GalaxyLiquids.fuel, () -> {
                                nodeProduce(GalaxyLiquids.thermiteFuel, () -> {});
                                nodeProduce(GalaxyLiquids.ethylene, () -> {
                                    nodeProduce(GalaxyItems.plastic, () -> {
                                        nodeProduce(GalaxyItems.polyethyleneInsulationPlate, () -> {});
                                    });
                                    nodeProduce(GalaxyItems.bioGel, () -> {});
                                });
                            });
                            // Psionic Fluid (Psionic Extractor requires Dense Steel Plate)
                            nodeProduce(GalaxyLiquids.psionicFluid, () -> {});
                        });

                        // Biochemical Fibers, Paper & Psionics (Biochemical Plant requires Steel Plate)
                        nodeProduce(GalaxyItems.thread, () -> {
                            nodeProduce(GalaxyItems.steelCable, () -> {});
                            nodeProduce(GalaxyItems.paper, () -> {
                                nodeProduce(GalaxyItems.compositeFabric, () -> {
                                    nodeProduce(GalaxyItems.psionicModule, () -> {});
                                });
                            });
                        });
                    });

                    // Wafers, Lithography & Batteries (Wafer Slicer requires Steel)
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
                });

                // 3) Lunar Surface Mineral
                nodeProduce(GalaxyItems.moonSand, () -> {});
            });

            // ================================================================
            // 5. Campaign Sectors Branch (Taiyin / Moon — 12-Sector Multi-Branch Network)
            // Layout: 1 -> 2 -> 3 -> 3 -> 2 -> 1 with cross-branch convergence objectives
            // ================================================================
            node(GalaxySectors.tranquilLanding, Seq.with(
                new SpacecraftLandedObjective(GalaxyPlanets.moon)
            ), () -> {
                // Western Industrial Trunk: Ilmenite Metallurgy -> Tin/Bronze & Petrochemical
                node(GalaxySectors.ilmeniteFoundryYard, Seq.with(
                    new Objectives.SectorComplete(GalaxySectors.tranquilLanding),
                    new Objectives.Research(GalaxyBlocks.steelSmelter),
                    new Objectives.Produce(GalaxyItems.steel)
                ), () -> {
                    // Branch A: Non-Ferrous Metallurgy & Nuclear Heavy Industry
                    node(GalaxySectors.tinCraterBasin, Seq.with(
                        new Objectives.SectorComplete(GalaxySectors.ilmeniteFoundryYard),
                        new Objectives.Produce(GalaxyItems.ilmenite),
                        new Objectives.Research(GalaxyBlocks.ilmeniteReducer),
                        new Objectives.Research(GalaxyBlocks.waferSlicer)
                    ), () -> {
                        node(GalaxySectors.thoriumCaldera, Seq.with(
                            new Objectives.SectorComplete(GalaxySectors.tinCraterBasin),
                            new Objectives.SectorComplete(GalaxySectors.titaniumGorge),
                            new Objectives.Produce(GalaxyItems.tin),
                            new Objectives.Produce(GalaxyItems.bronzePlate),
                            new Objectives.Research(GalaxyBlocks.ultimateSolarPanel)
                        ), () -> {
                            // Endgame Convergence: requires BOTH Thorium Caldera & Psionic Abyss
                            node(GalaxySectors.ringwallBastion, Seq.with(
                                new Objectives.SectorComplete(GalaxySectors.thoriumCaldera),
                                new Objectives.SectorComplete(GalaxySectors.psionicAbyss),
                                new Objectives.Produce(GalaxyLiquids.psionicFluid),
                                new Objectives.Produce(GalaxyItems.psionicModule),
                                new Objectives.Research(GalaxyBlocks.adaptiveArmorWall),
                                new Objectives.Research(GalaxyUnits.psionicFortress)
                            ), () -> {
                                node(GalaxySectors.taiyinApexCitadel, Seq.with(
                                    new Objectives.SectorComplete(GalaxySectors.ringwallBastion),
                                    new Objectives.Research(GalaxyBlocks.heavySteelCore),
                                    new Objectives.Research(GalaxyBlocks.psionicReactor),
                                    new Objectives.Research(GalaxyBlocks.ultimateInjector),
                                    new Objectives.Research(GalaxySpacecraftBlocks.spacecraftCommandT3)
                                ), () -> {});
                            });
                        });
                    });

                    // Branch B: Petrochemical, Spore Bio-Polymers & Psionic Convergence
                    node(GalaxySectors.mareTarFlats, Seq.with(
                        new Objectives.SectorComplete(GalaxySectors.ilmeniteFoundryYard),
                        new Objectives.SectorComplete(GalaxySectors.frostRidgeOutpost),
                        new Objectives.Produce(GalaxyItems.aluminum),
                        new Objectives.Research(GalaxyBlocks.highSpeedStampingPress)
                    ), () -> {
                        node(GalaxySectors.sporeBiodomeRuins, Seq.with(
                            new Objectives.SectorComplete(GalaxySectors.mareTarFlats),
                            new Objectives.SectorComplete(GalaxySectors.tinCraterBasin),
                            new Objectives.Produce(GalaxyLiquids.ethylene),
                            new Objectives.Research(GalaxyBlocks.catalyticRefinery),
                            new Objectives.Research(GalaxyBlocks.droneFactory)
                        ), () -> {
                            node(GalaxySectors.psionicAbyss, Seq.with(
                                new Objectives.SectorComplete(GalaxySectors.sporeBiodomeRuins),
                                new Objectives.SectorComplete(GalaxySectors.shatteredWatchtower),
                                new Objectives.Research(GalaxyBlocks.biochemicalPlant),
                                new Objectives.Research(GalaxyBlocks.compositeFabricWeaver),
                                new Objectives.Research(GalaxyBlocks.psionicExtractor)
                            ), () -> {});
                        });
                    });
                });

                // Eastern Polar & Orbital Assault Trunk: Aluminum/Ice -> Titanium Canyon -> Orbital Watchtower
                node(GalaxySectors.frostRidgeOutpost, Seq.with(
                    new Objectives.SectorComplete(GalaxySectors.tranquilLanding),
                    new Objectives.Research(GalaxyBlocks.steelDrill),
                    new Objectives.Research(GalaxyBlocks.stampingPress),
                    new Objectives.Produce(GalaxyItems.steelPlate)
                ), () -> {
                    // Branch C: Cryo-Canyon Titanium & High-Ground Orbital Raid
                    node(GalaxySectors.titaniumGorge, Seq.with(
                        new Objectives.SectorComplete(GalaxySectors.frostRidgeOutpost),
                        new Objectives.Produce(GalaxyItems.aluminum),
                        new Objectives.Research(GalaxyBlocks.lithographyMachine),
                        new Objectives.Research(GalaxyTurrets.arcMk1)
                    ), () -> {
                        node(GalaxySectors.shatteredWatchtower, Seq.with(
                            new Objectives.SectorComplete(GalaxySectors.titaniumGorge),
                            new Objectives.SectorComplete(GalaxySectors.tinCraterBasin),
                            new Objectives.Produce(GalaxyItems.denseSteelPlate),
                            new Objectives.Research(GalaxyBlocks.taianerPad),
                            new Objectives.Research(GalaxyBlocks.lunarElectrolyzer)
                        ), () -> {});
                    });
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

        // Copper Heat Pipe & Coal Liquefaction Crucible are buildable on ALL planets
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

        // Mount Tier 1 DIY Spacecraft modules onto Serpulo's Launch Pad tech branch (v8 uses Blocks.advancedLaunchPad)
        // so players can build and fly their first rocket before landing on Taiyin.
        TechNode launchPadNode = Blocks.advancedLaunchPad.techNode != null ? Blocks.advancedLaunchPad.techNode : Blocks.launchPad.techNode;
        if(launchPadNode == null && Planets.serpulo.techTree != null){
            TechNode[] found = {null};
            Planets.serpulo.techTree.each(n -> {
                if(n.content == Blocks.advancedLaunchPad || (found[0] == null && n.content == Blocks.launchPad)){
                    found[0] = n;
                }
            });
            launchPadNode = found[0];
        }
        if(launchPadNode != null){
            TechNode dockNode = attachNode(launchPadNode, GalaxySpacecraftBlocks.spacecraftDockyard);
            attachNode(dockNode, GalaxySpacecraftBlocks.rocketLaunchPad);
            attachNode(dockNode, GalaxySpacecraftBlocks.spacecraftLandingBeacon);
            TechNode cmd1 = attachNode(dockNode, GalaxySpacecraftBlocks.spacecraftCommandT1);
            attachNode(cmd1, GalaxySpacecraftBlocks.spacecraftHull);
            attachNode(cmd1, GalaxySpacecraftBlocks.spacecraftHeatShield);
            attachNode(cmd1, GalaxySpacecraftBlocks.spacecraftChemThruster);
        }

        // Ensure all 10 DIY Spacecraft blocks appear in Taiyin's build menu and Core Database tab
        Block[] spaceBlocks = {
            GalaxySpacecraftBlocks.spacecraftDockyard, GalaxySpacecraftBlocks.rocketLaunchPad, GalaxySpacecraftBlocks.spacecraftLandingBeacon,
            GalaxySpacecraftBlocks.spacecraftCommandT1, GalaxySpacecraftBlocks.spacecraftCommandT2, GalaxySpacecraftBlocks.spacecraftCommandT3,
            GalaxySpacecraftBlocks.spacecraftHull, GalaxySpacecraftBlocks.spacecraftHeatShield,
            GalaxySpacecraftBlocks.spacecraftChemThruster, GalaxySpacecraftBlocks.spacecraftPsionicThruster
        };
        for(Block sb : spaceBlocks){
            sb.shownPlanets.add(GalaxyPlanets.moon);
            sb.databaseTabs.add(GalaxyPlanets.moon);
        }

        // Also show lunar environment blocks & ores in Taiyin's planet database tab
        UnlockableContent[] envBlocks = {
            GalaxyBlocks.moonStone, GalaxyBlocks.moonCrater, GalaxyBlocks.moonSandFloor,
            GalaxyBlocks.lunarBasalt, GalaxyBlocks.darkRegolith, GalaxyBlocks.lunarIce,
            GalaxyBlocks.psionicPool, GalaxyBlocks.mareBasalt, GalaxyBlocks.lunarRegolith,
            GalaxyBlocks.psionicStone, GalaxyBlocks.moonStoneWall, GalaxyBlocks.lunarBasaltWall,
            GalaxyBlocks.mareBasaltWall, GalaxyBlocks.lunarRegolithWall, GalaxyBlocks.lunarIceWall,
            GalaxyBlocks.psionicWall, GalaxyBlocks.moonBoulder, GalaxyBlocks.mareBasaltBoulder,
            GalaxyBlocks.lunarBoulder, GalaxyBlocks.lunarIceBoulder, GalaxyBlocks.psionicCrystalBoulder,
            GalaxyBlocks.psionicCrystalTree, GalaxyBlocks.psionicVent,
            GalaxyBlocks.oreIron, GalaxyBlocks.oreAluminum,
            GalaxyBlocks.oreTin, GalaxyBlocks.oreIlmenite
        };
        for(UnlockableContent c : envBlocks){
            c.shownPlanets.add(GalaxyPlanets.moon);
            c.shownPlanets.add(Planets.serpulo);
            c.databaseTabs.add(GalaxyPlanets.moon);
        }
    }

    private static TechNode attachNode(TechNode parent, UnlockableContent content){
        if(content.techNode != null) return content.techNode;
        return new TechNode(parent, content, content.researchRequirements());
    }

    private static void allowVanillaOnMoon(Block... blocks){
        for(Block b : blocks){
            if(b != null){
                b.shownPlanets.add(GalaxyPlanets.moon);
            }
        }
    }
}
