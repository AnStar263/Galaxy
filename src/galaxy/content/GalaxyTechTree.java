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
 */
public class GalaxyTechTree{
    public static void load(){
        TechNode root = nodeRoot("moon", GalaxyBlocks.changelogDatabase, true, () -> {
            // Campaign Sectors on Taiyin (Moon) — 3 progressive sectors
            node(GalaxySectors.crashLanding, () -> {
                node(GalaxySectors.lunarRift, Seq.with(
                    new Objectives.SectorComplete(GalaxySectors.crashLanding)
                ), () -> {
                    node(GalaxySectors.farSideCitadel, Seq.with(
                        new Objectives.SectorComplete(GalaxySectors.lunarRift)
                    ), () -> {});
                });
            });

            // Production & Drills
            node(GalaxyBlocks.ironDrill, () -> {
                node(GalaxyBlocks.heavySteelDrill, () -> {});
            });

            // Distribution
            node(GalaxyBlocks.heavySteelConveyor, () -> {
                node(GalaxyBlocks.heavySteelBridge, () -> {});
            });

            // Smelting & Metal Processing
            node(GalaxyBlocks.steelSmelter, () -> {
                node(GalaxyBlocks.steelCompressor, () -> {
                    node(GalaxyBlocks.steelPlateCompressor, () -> {});
                });
                node(GalaxyBlocks.ironRoller, () -> {
                    node(GalaxyBlocks.bladeManufacturer, () -> {
                        node(GalaxyBlocks.rotorAssembler, () -> {});
                    });
                });
                node(GalaxyBlocks.bronzeFoundry, () -> {
                    node(GalaxyBlocks.bronzeCompressor, () -> {});
                    node(GalaxyBlocks.alloyRecombiner, () -> {});
                });
                node(GalaxyBlocks.tinCompressor, () -> {
                    node(GalaxyBlocks.batteryManufacturer, () -> {
                        node(GalaxyBlocks.smallBatteryCharger, () -> {});
                    });
                });
                node(GalaxyBlocks.aluminumCanFactory, () -> {
                    node(GalaxyBlocks.oxygenGenerator, () -> {});
                });
                node(GalaxyBlocks.oilRefinery, () -> {});
            });

            // Fiber, Paper, Wafers & Psionics
            node(GalaxyBlocks.webWeaver, () -> {
                node(GalaxyBlocks.steelCableFoundry, () -> {});
            });
            node(GalaxyBlocks.paperMill, () -> {
                node(GalaxyBlocks.primaryWaferSynthesizer, () -> {
                    node(GalaxyBlocks.advancedWaferSynthesizer, () -> {
                        node(GalaxyBlocks.compositeFabricWeaver, () -> {
                            node(GalaxyBlocks.ultimateInjector, () -> {});
                        });
                    });
                });
            });
            node(GalaxyBlocks.psionicExtractor, () -> {});

            // Power
            node(GalaxyBlocks.handGenerator, () -> {
                node(GalaxyBlocks.fuelGenerator, () -> {
                    node(GalaxyBlocks.ultimateSolarPanel, () -> {});
                });
                node(GalaxyBlocks.heavySteelBattery, () -> {});
                node(GalaxyBlocks.psionicReactor, () -> {});
            });

            // Defense Walls
            node(GalaxyBlocks.steelWall, () -> {
                node(GalaxyBlocks.largeHeavySteelWall, () -> {
                    node(GalaxyBlocks.lightningCounterWall, () -> {});
                    node(GalaxyBlocks.psionicShieldWall, () -> {
                        node(GalaxyBlocks.psionicWallUpgrader, () -> {});
                    });
                });
            });

            // Cores, Storage & Projectors
            node(GalaxyBlocks.heavySteelVault, () -> {});
            node(GalaxyBlocks.itemSharingVault, () -> {
                node(GalaxyBlocks.heavySteelCore, () -> {
                    node(GalaxyUnits.heavySteelMech, () -> {});
                    node(GalaxyBlocks.taianerPad, () -> {
                        node(GalaxyUnits.taianerMech, () -> {});
                        node(GalaxyBlocks.praskoPad, () -> {
                            node(GalaxyUnits.praskoAirship, () -> {});
                        });
                    });
                });
            });
            node(GalaxyBlocks.advancedMendProjector, () -> {
                node(GalaxyBlocks.advancedForceProjector, () -> {});
                node(GalaxyBlocks.advancedOverdriveProjector, () -> {});
            });

            // Units Factory & T1-T5 Upgrade Chain
            node(GalaxyBlocks.droneFactory, () -> {
                node(GalaxyUnits.laserDrone, () -> {
                    node(GalaxyUnits.artilleryAirship,
                        with(GalaxyItems.steelPlate, 300, GalaxyItems.primaryWafer, 150, Items.blastCompound, 225),
                        Seq.with(new Objectives.Research(Blocks.additiveReconstructor)), () -> {
                            node(GalaxyUnits.spreader,
                                with(GalaxyItems.denseSteelPlate, 525, GalaxyItems.advancedWafer, 375, GalaxyItems.siliconBattery, 150),
                                Seq.with(new Objectives.Research(Blocks.multiplicativeReconstructor)), () -> {
                                    node(GalaxyUnits.striker,
                                        with(GalaxyItems.denseSteelPlate, 1200, GalaxyItems.advancedWafer, 750, GalaxyItems.compositeFabric, 525, GalaxyItems.psionicModule, 225),
                                        Seq.with(new Objectives.Research(Blocks.exponentialReconstructor)), () -> {
                                            node(GalaxyUnits.eradicator,
                                                with(GalaxyItems.denseSteelPlate, 2400, GalaxyItems.advancedWafer, 1500, GalaxyItems.compositeFabric, 1200, GalaxyItems.psionicModule, 600, GalaxyItems.siliconBattery, 600),
                                                Seq.with(new Objectives.Research(Blocks.tetrativeReconstructor)), () -> {});
                                        });
                                });
                        });
                });
            });

            // Turrets - Energy & Arc branch
            node(GalaxyTurrets.chargeBeamSmall, () -> {
                node(GalaxyTurrets.arcMk1, () -> {
                    node(GalaxyTurrets.arcMk2, () -> {});
                    node(GalaxyTurrets.plasmaCannon, () -> {});
                });
                node(GalaxyTurrets.arcImpact, () -> {});
                node(GalaxyTurrets.particleEnergyLauncher, () -> {});
                node(GalaxyTurrets.u5cBeam, () -> {});
                node(GalaxyTurrets.particleLaser, () -> {
                    node(GalaxyTurrets.thunder, () -> {
                        node(GalaxyTurrets.clusterLaser, () -> {});
                    });
                });
            });

            // Turrets - Kinetic & Ballistic branch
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

            // Resources (Items & Liquids)
            nodeProduce(GalaxyItems.iron, () -> {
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
            });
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
            nodeProduce(GalaxyItems.diamond, () -> {
                nodeProduce(GalaxyItems.primaryWafer, () -> {
                    nodeProduce(GalaxyItems.advancedWafer, () -> {});
                    nodeProduce(GalaxyItems.siliconBatteryEmpty, () -> {
                        nodeProduce(GalaxyItems.siliconBattery, () -> {});
                    });
                });
            });
            nodeProduce(GalaxyItems.thread, () -> {
                nodeProduce(GalaxyItems.steelCable, () -> {});
            });
            nodeProduce(GalaxyItems.paper, () -> {
                nodeProduce(GalaxyItems.compositeFabric, () -> {
                    nodeProduce(GalaxyItems.psionicModule, () -> {});
                });
            });
            nodeProduce(GalaxyItems.moonSand, () -> {});
            nodeProduce(GalaxyLiquids.fuel, () -> {});
            nodeProduce(GalaxyLiquids.psionicFluid, () -> {});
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

        // Make essential Serpulo infrastructure & vanilla reconstructors buildable on Taiyin
        allowVanillaOnMoon(
            Blocks.conveyor, Blocks.titaniumConveyor, Blocks.plastaniumConveyor, Blocks.armoredConveyor,
            Blocks.junction, Blocks.itemBridge, Blocks.phaseConveyor, Blocks.router, Blocks.distributor,
            Blocks.sorter, Blocks.invertedSorter, Blocks.overflowGate, Blocks.underflowGate, Blocks.unloader, Blocks.massDriver,
            Blocks.mechanicalPump, Blocks.rotaryPump, Blocks.impulsePump, Blocks.conduit, Blocks.pulseConduit,
            Blocks.platedConduit, Blocks.liquidRouter, Blocks.liquidContainer, Blocks.liquidTank, Blocks.liquidJunction,
            Blocks.bridgeConduit, Blocks.phaseConduit,
            Blocks.mechanicalDrill, Blocks.pneumaticDrill, Blocks.laserDrill, Blocks.blastDrill, Blocks.waterExtractor, Blocks.oilExtractor,
            Blocks.powerNode, Blocks.powerNodeLarge, Blocks.surgeTower, Blocks.diode, Blocks.battery, Blocks.batteryLarge,
            Blocks.combustionGenerator, Blocks.thermalGenerator, Blocks.steamGenerator, Blocks.differentialGenerator,
            Blocks.rtgGenerator, Blocks.solarPanel, Blocks.largeSolarPanel, Blocks.thoriumReactor, Blocks.impactReactor,
            Blocks.graphitePress, Blocks.multiPress, Blocks.siliconSmelter, Blocks.siliconCrucible, Blocks.kiln,
            Blocks.plastaniumCompressor, Blocks.phaseWeaver, Blocks.surgeSmelter, Blocks.pyratiteMixer, Blocks.blastMixer,
            Blocks.cryofluidMixer, Blocks.melter, Blocks.separator, Blocks.disassembler, Blocks.sporePress, Blocks.pulverizer,
            Blocks.coalCentrifuge, Blocks.cultivator,
            Blocks.coreShard, Blocks.coreFoundation, Blocks.coreNucleus, Blocks.container, Blocks.vault,
            Blocks.mendProjector, Blocks.overdriveProjector, Blocks.overdriveDome, Blocks.forceProjector, Blocks.shockMine,
            Blocks.additiveReconstructor, Blocks.multiplicativeReconstructor, Blocks.exponentialReconstructor, Blocks.tetrativeReconstructor,
            Blocks.payloadConveyor, Blocks.payloadRouter, Blocks.repairPoint, Blocks.repairTurret,
            Blocks.duo, Blocks.scatter, Blocks.scorch, Blocks.hail, Blocks.wave, Blocks.lancer, Blocks.arc,
            Blocks.parallax, Blocks.swarmer, Blocks.salvo, Blocks.segment, Blocks.tsunami, Blocks.fuse, Blocks.ripple,
            Blocks.cyclone, Blocks.foreshadow, Blocks.spectre, Blocks.meltdown,
            Blocks.copperWall, Blocks.copperWallLarge, Blocks.titaniumWall, Blocks.titaniumWallLarge,
            Blocks.plastaniumWall, Blocks.plastaniumWallLarge, Blocks.thoriumWall, Blocks.thoriumWallLarge,
            Blocks.phaseWall, Blocks.phaseWallLarge, Blocks.surgeWall, Blocks.surgeWallLarge, Blocks.door, Blocks.doorLarge
        );

        // Also show new lunar environment blocks in Taiyin's planet database tab
        UnlockableContent[] envBlocks = {
            GalaxyBlocks.moonStone, GalaxyBlocks.moonCrater, GalaxyBlocks.moonSandFloor,
            GalaxyBlocks.lunarBasalt, GalaxyBlocks.darkRegolith, GalaxyBlocks.lunarIce,
            GalaxyBlocks.psionicPool, GalaxyBlocks.moonStoneWall, GalaxyBlocks.lunarBasaltWall,
            GalaxyBlocks.moonBoulder, GalaxyBlocks.oreIron, GalaxyBlocks.oreAluminum,
            GalaxyBlocks.oreTin, GalaxyBlocks.oreDiamond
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
