package galaxy.content;

import arc.struct.*;
import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.ctype.*;
import mindustry.game.*;
import mindustry.type.*;

import static mindustry.content.TechTree.*;
import static mindustry.type.ItemStack.*;

/**
 * Integrates the Galaxy Mod technology tree cleanly into Serpulo's TechTree rooted at coreShard.
 */
public class GalaxyTechTree{
    public static void load(){
        TechNode root = Blocks.coreShard.techNode;
        if(root == null) return;

        // Core & Logistics branch
        addNode(root, GalaxyBlocks.changelogDatabase, () -> {
            // Production & Drills
            addNode(GalaxyBlocks.ironDrill, () -> {
                addNode(GalaxyBlocks.heavySteelDrill, () -> {});
            });

            // Distribution
            addNode(GalaxyBlocks.heavySteelConveyor, () -> {
                addNode(GalaxyBlocks.heavySteelBridge, () -> {});
            });

            // Smelting & Metal Processing
            addNode(GalaxyBlocks.steelSmelter, () -> {
                addNode(GalaxyBlocks.steelCompressor, () -> {
                    addNode(GalaxyBlocks.steelPlateCompressor, () -> {});
                });
                addNode(GalaxyBlocks.ironRoller, () -> {
                    addNode(GalaxyBlocks.bladeManufacturer, () -> {
                        addNode(GalaxyBlocks.rotorAssembler, () -> {});
                    });
                });
                addNode(GalaxyBlocks.bronzeFoundry, () -> {
                    addNode(GalaxyBlocks.bronzeCompressor, () -> {});
                    addNode(GalaxyBlocks.alloyRecombiner, () -> {});
                });
                addNode(GalaxyBlocks.tinCompressor, () -> {
                    addNode(GalaxyBlocks.batteryManufacturer, () -> {
                        addNode(GalaxyBlocks.smallBatteryCharger, () -> {});
                    });
                });
                addNode(GalaxyBlocks.aluminumCanFactory, () -> {
                    addNode(GalaxyBlocks.oxygenGenerator, () -> {});
                });
                addNode(GalaxyBlocks.oilRefinery, () -> {});
            });

            // Fiber, Paper, Wafers & Psionics
            addNode(GalaxyBlocks.webWeaver, () -> {
                addNode(GalaxyBlocks.steelCableFoundry, () -> {});
            });
            addNode(GalaxyBlocks.paperMill, () -> {
                addNode(GalaxyBlocks.primaryWaferSynthesizer, () -> {
                    addNode(GalaxyBlocks.advancedWaferSynthesizer, () -> {
                        addNode(GalaxyBlocks.compositeFabricWeaver, () -> {
                            addNode(GalaxyBlocks.ultimateInjector, () -> {});
                        });
                    });
                });
            });
            addNode(GalaxyBlocks.psionicExtractor, () -> {});

            // Power
            addNode(GalaxyBlocks.handGenerator, () -> {
                addNode(GalaxyBlocks.fuelGenerator, () -> {
                    addNode(GalaxyBlocks.ultimateSolarPanel, () -> {});
                });
                addNode(GalaxyBlocks.heavySteelBattery, () -> {});
                addNode(GalaxyBlocks.psionicReactor, () -> {});
            });

            // Defense Walls
            addNode(GalaxyBlocks.steelWall, () -> {
                addNode(GalaxyBlocks.largeHeavySteelWall, () -> {
                    addNode(GalaxyBlocks.lightningCounterWall, () -> {});
                    addNode(GalaxyBlocks.psionicShieldWall, () -> {
                        addNode(GalaxyBlocks.psionicWallUpgrader, () -> {});
                    });
                });
            });

            // Cores, Storage & Projectors
            addNode(GalaxyBlocks.heavySteelVault, () -> {});
            addNode(GalaxyBlocks.itemSharingVault, () -> {
                addNode(GalaxyBlocks.heavySteelCore, () -> {
                    addNode(GalaxyUnits.heavySteelMech, () -> {});
                    addNode(GalaxyBlocks.taianerPad, () -> {
                        addNode(GalaxyUnits.taianerMech, () -> {});
                        addNode(GalaxyBlocks.praskoPad, () -> {
                            addNode(GalaxyUnits.praskoAirship, () -> {});
                        });
                    });
                });
            });
            addNode(GalaxyBlocks.advancedMendProjector, () -> {
                addNode(GalaxyBlocks.advancedForceProjector, () -> {});
                addNode(GalaxyBlocks.advancedOverdriveProjector, () -> {});
            });

            // Units Factory & T1-T5 Upgrade Chain
            addNode(GalaxyBlocks.droneFactory, () -> {
                addNode(GalaxyUnits.laserDrone, () -> {
                    addNode(GalaxyUnits.artilleryAirship,
                        with(GalaxyItems.steelPlate, 300, GalaxyItems.primaryWafer, 150, Items.blastCompound, 225),
                        Seq.with(new Objectives.Research(Blocks.additiveReconstructor)), () -> {
                            addNode(GalaxyUnits.spreader,
                                with(GalaxyItems.denseSteelPlate, 525, GalaxyItems.advancedWafer, 375, GalaxyItems.siliconBattery, 150),
                                Seq.with(new Objectives.Research(Blocks.multiplicativeReconstructor)), () -> {
                                    addNode(GalaxyUnits.striker,
                                        with(GalaxyItems.denseSteelPlate, 1200, GalaxyItems.advancedWafer, 750, GalaxyItems.compositeFabric, 525, GalaxyItems.psionicModule, 225),
                                        Seq.with(new Objectives.Research(Blocks.exponentialReconstructor)), () -> {
                                            addNode(GalaxyUnits.eradicator,
                                                with(GalaxyItems.denseSteelPlate, 2400, GalaxyItems.advancedWafer, 1500, GalaxyItems.compositeFabric, 1200, GalaxyItems.psionicModule, 600, GalaxyItems.siliconBattery, 600),
                                                Seq.with(new Objectives.Research(Blocks.tetrativeReconstructor)), () -> {});
                                        });
                                });
                        });
                });
            });

            // Turrets - Energy & Arc branch
            addNode(GalaxyTurrets.chargeBeamSmall, () -> {
                addNode(GalaxyTurrets.arcMk1, () -> {
                    addNode(GalaxyTurrets.arcMk2, () -> {});
                    addNode(GalaxyTurrets.plasmaCannon, () -> {});
                });
                addNode(GalaxyTurrets.arcImpact, () -> {});
                addNode(GalaxyTurrets.particleEnergyLauncher, () -> {});
                addNode(GalaxyTurrets.u5cBeam, () -> {});
                addNode(GalaxyTurrets.particleLaser, () -> {
                    addNode(GalaxyTurrets.thunder, () -> {
                        addNode(GalaxyTurrets.clusterLaser, () -> {});
                    });
                });
            });

            // Turrets - Kinetic & Ballistic branch
            addNode(GalaxyTurrets.polaris, () -> {
                addNode(GalaxyTurrets.tsunami, () -> {});
                addNode(GalaxyTurrets.particleProjector, () -> {
                    addNode(GalaxyTurrets.particleOscillator, () -> {
                        addNode(GalaxyTurrets.burstScatter, () -> {});
                        addNode(GalaxyTurrets.concentratedCannon, () -> {});
                        addNode(GalaxyTurrets.seagull, () -> {
                            addNode(GalaxyTurrets.oryx, () -> {});
                        });
                    });
                });
            });

            // Resources (Items & Liquids)
            addNodeProduce(GalaxyItems.iron, () -> {
                addNodeProduce(GalaxyItems.steel, () -> {
                    addNodeProduce(GalaxyItems.steelPlate, () -> {
                        addNodeProduce(GalaxyItems.denseSteelPlate, () -> {});
                    });
                });
                addNodeProduce(GalaxyItems.ironRod, () -> {
                    addNodeProduce(GalaxyItems.ironBlade, () -> {
                        addNodeProduce(GalaxyItems.ironRotor, () -> {});
                    });
                });
            });
            addNodeProduce(GalaxyItems.tin, () -> {
                addNodeProduce(GalaxyItems.tinPlate, () -> {});
                addNodeProduce(GalaxyItems.bronze, () -> {
                    addNodeProduce(GalaxyItems.bronzePlate, () -> {});
                });
            });
            addNodeProduce(GalaxyItems.aluminum, () -> {
                addNodeProduce(GalaxyItems.aluminumCan, () -> {
                    addNodeProduce(GalaxyItems.oxygenTank, () -> {});
                });
            });
            addNodeProduce(GalaxyItems.diamond, () -> {
                addNodeProduce(GalaxyItems.primaryWafer, () -> {
                    addNodeProduce(GalaxyItems.advancedWafer, () -> {});
                    addNodeProduce(GalaxyItems.siliconBatteryEmpty, () -> {
                        addNodeProduce(GalaxyItems.siliconBattery, () -> {});
                    });
                });
            });
            addNodeProduce(GalaxyItems.thread, () -> {
                addNodeProduce(GalaxyItems.steelCable, () -> {});
            });
            addNodeProduce(GalaxyItems.paper, () -> {
                addNodeProduce(GalaxyItems.compositeFabric, () -> {
                    addNodeProduce(GalaxyItems.psionicModule, () -> {});
                });
            });
            addNodeProduce(GalaxyItems.moonSand, () -> {});
            addNodeProduce(GalaxyLiquids.fuel, () -> {});
            addNodeProduce(GalaxyLiquids.psionicFluid, () -> {});
        });
    }

    private static TechNode currentParent;

    private static void addNode(TechNode parent, UnlockableContent content, Runnable children){
        TechNode prev = currentParent;
        TechNode node = new TechNode(parent, content, content.researchRequirements());
        currentParent = node;
        children.run();
        currentParent = prev;
    }

    private static void addNode(UnlockableContent content, Runnable children){
        addNode(currentParent, content, children);
    }

    private static void addNode(UnlockableContent content, ItemStack[] requirements, Seq<Objectives.Objective> objectives, Runnable children){
        TechNode prev = currentParent;
        TechNode node = new TechNode(currentParent, content, requirements);
        node.objectives = objectives;
        currentParent = node;
        children.run();
        currentParent = prev;
    }

    private static void addNodeProduce(UnlockableContent content, Runnable children){
        TechNode prev = currentParent;
        TechNode node = new TechNode(currentParent, content, ItemStack.empty);
        node.objectives = Seq.with(new Objectives.Produce(content));
        currentParent = node;
        children.run();
        currentParent = prev;
    }
}
