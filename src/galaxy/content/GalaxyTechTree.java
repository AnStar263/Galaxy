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
 * Organized into 6 clean vanilla-style main trunks radiating from root:
 *   1. Logistics, Storage & Cores
 *   2. Mining, Industry & Power
 *   3. Defense Walls & Turrets
 *   4. Units & Factories
 *   5. Campaign Sectors
 *   6. Resources (Items & Liquids)
 */
public class GalaxyTechTree{
    public static void load(){
        TechNode root = nodeRoot("moon", GalaxyBlocks.changelogDatabase, true, () -> {
            // ================================================================
            // 1. Logistics, Storage & Core Infrastructure Branch
            // ================================================================
            node(GalaxyBlocks.heavySteelConveyor, () -> {
                node(GalaxyBlocks.heavySteelBridge, () -> {});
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
            // 2. Mining, Industry & Power Branch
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
                    node(GalaxyBlocks.heavySteelBattery, () -> {});
                    node(GalaxyBlocks.psionicReactor, () -> {});
                });

                // Smelting, Metal Processing, ISRU & Advanced Fabrication
                node(GalaxyBlocks.steelSmelter, () -> {
                    node(GalaxyBlocks.stampingPress, () -> {
                        node(GalaxyBlocks.highSpeedStampingPress, () -> {});
                        node(GalaxyBlocks.batteryManufacturer, () -> {
                            node(GalaxyBlocks.smallBatteryCharger, () -> {});
                        });
                    });
                    node(GalaxyBlocks.ironRoller, () -> {
                        node(GalaxyBlocks.bladeManufacturer, () -> {
                            node(GalaxyBlocks.rotorAssembler, () -> {});
                        });
                    });
                    node(GalaxyBlocks.alloyRecombiner, () -> {});
                    node(GalaxyBlocks.aluminumCanFactory, () -> {
                        node(GalaxyBlocks.oxygenGenerator, () -> {});
                    });
                    node(GalaxyBlocks.ilmeniteReducer, () -> {});
                    node(GalaxyBlocks.oilRefinery, () -> {});
                    node(GalaxyBlocks.webWeaver, () -> {
                        node(GalaxyBlocks.steelCableFoundry, () -> {});
                    });
                    node(GalaxyBlocks.paperMill, () -> {
                        node(GalaxyBlocks.waferSlicer, () -> {
                            node(GalaxyBlocks.lithographyMachine, () -> {
                                node(GalaxyBlocks.compositeFabricWeaver, () -> {
                                    node(GalaxyBlocks.ultimateInjector, () -> {});
                                });
                            });
                        });
                    });
                });
            });

            // ================================================================
            // 3. Defense Walls & Turrets Branch
            // ================================================================
            node(GalaxyTurrets.chargeBeamSmall, () -> {
                // Defensive Walls
                node(GalaxyBlocks.steelWall, () -> {
                    node(GalaxyBlocks.largeHeavySteelWall, () -> {
                        node(GalaxyBlocks.lightningCounterWall, () -> {});
                        node(GalaxyBlocks.psionicShieldWall, () -> {
                            node(GalaxyBlocks.psionicWallUpgrader, () -> {});
                        });
                    });
                });

                // Energy, Arc & Laser Turrets
                node(GalaxyTurrets.arcMk1, () -> {
                    node(GalaxyTurrets.arcMk2, () -> {});
                    node(GalaxyTurrets.plasmaCannon, () -> {});
                    node(GalaxyTurrets.arcImpact, () -> {});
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
                    node(GalaxyTurrets.tsunami, () -> {});
                    node(GalaxyTurrets.particleProjector, () -> {
                        node(GalaxyTurrets.particleOscillator, () -> {
                            node(GalaxyTurrets.burstScatter, () -> {});
                            node(GalaxyTurrets.concentratedCannon, () -> {});
                            node(GalaxyTurrets.seagull, () -> {
                                node(GalaxyTurrets.oryx, () -> {});
                            });
                        });
                    });
                });
            });

            // ================================================================
            // 4. Units & Factories Branch
            // ================================================================
            node(GalaxyBlocks.droneFactory, () -> {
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

                // Specialized Mech & Engineering Airship Platforms
                node(GalaxyBlocks.taianerPad, () -> {
                    node(GalaxyUnits.taianerMech, () -> {});
                    node(GalaxyBlocks.praskoPad, () -> {
                        node(GalaxyUnits.praskoAirship, () -> {});
                    });
                });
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
            // 6. Resources Branch (All Galaxy Items & Liquids under single root)
            // ================================================================
            nodeProduce(GalaxyItems.iron, () -> {
                // Steel & Mechanical Parts
                nodeProduce(GalaxyItems.steel, () -> {
                    nodeProduce(GalaxyItems.steelPlate, () -> {
                        nodeProduce(GalaxyItems.denseSteelPlate, () -> {});
                    });
                });
                nodeProduce(GalaxyItems.ironRod, () -> {
                    nodeProduce(GalaxyItems.ironBlade, () -> {
                        nodeProduce(GalaxyItems.ironRotor, () -> {});
                    });
                });

                // Non-Ferrous Metals & Lunar Minerals
                nodeProduce(GalaxyItems.tin, () -> {
                    nodeProduce(GalaxyItems.tinPlate, () -> {});
                    nodeProduce(GalaxyItems.bronze, () -> {
                        nodeProduce(GalaxyItems.bronzePlate, () -> {});
                    });
                });
                nodeProduce(GalaxyItems.aluminum, () -> {
                    nodeProduce(GalaxyItems.aluminumCan, () -> {
                        nodeProduce(GalaxyItems.oxygenTank, () -> {});
                    });
                });
                nodeProduce(GalaxyItems.moonSand, () -> {});
                nodeProduce(GalaxyItems.ilmenite, () -> {});

                // High-Tech Crystals, Wafers, Lithography & Batteries
                nodeProduce(GalaxyItems.diamond, () -> {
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

                // Liquids
                nodeProduce(GalaxyLiquids.fuel, () -> {});
                nodeProduce(GalaxyLiquids.psionicFluid, () -> {});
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

        // Interplanetary logistics pads are buildable on ALL planets (Serpulo, Taiyin, Erekir, etc.)
        GalaxyBlocks.interplanetaryLaunchPad.shownPlanets.add(Planets.erekir);
        GalaxyBlocks.interplanetaryLandingPad.shownPlanets.add(Planets.erekir);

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
            GalaxyBlocks.oreTin, GalaxyBlocks.oreDiamond, GalaxyBlocks.oreIlmenite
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
