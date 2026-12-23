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
 * Galaxy Mod technology tree layout across Serpulo and Taiyin (Moon):
 *
 * <ul>
 *   <li><b>Serpulo ({@code Planets.serpulo.techTree})</b>: hosts all non-psionic Galaxy technologies
 *       natively integrated under matching vanilla Serpulo branches — Iron/Tin/Aluminum ores and
 *       metallurgy, petrochemical/polymer/bio-chemical/electrolysis/thermal-heating industry,
 *       semiconductors &amp; lithography, drills, power &amp; storage, heavy steel logistics/cores/projectors,
 *       T1/T2 DIY spacecraft, non-psionic walls, all 20 Galaxy turrets, non-psionic units/factories,
 *       and all 8 multi-recipe unlocks.</li>
 *   <li><b>Taiyin / Moon ({@code GalaxyPlanets.moon.techTree})</b>: strictly focused on Psionic
 *       technologies (fluid, modules, extractor, injector, reactor, adaptive &amp; shield walls,
 *       T3 warp command core, psionic thruster, psionic ground mechs, and psionic-infused T4/T5
 *       aerospace cruisers), lunar-exclusive natural minerals/ISRU (Ilmenite, Ilmenite Reducer,
 *       Moon Sand), and the 12-sector Taiyin campaign network.</li>
 * </ul>
 */
public class GalaxyTechTree{
    public static void load(){
        // ================================================================
        // 1. Integrate ALL non-psionic Galaxy tech into Serpulo's TechTree
        //    (must run before Taiyin's tree so cross-planet Objectives
        //     reference final Serpulo TechNodes cleanly)
        // ================================================================
        integrateSerpuloNonPsionicTech();

        // ================================================================
        // 2. Build Taiyin (Moon) TechTree — Psionic, Lunar ISRU & 12 Sectors
        // ================================================================
        TechNode root = buildTaiyinTechTree();

        // Keep Taiyin's own tech tree nodes strictly in Taiyin's database tab during loadContent();
        // cross-planet buildability (Serpulo/Moon/Erekir shownPlanets) is added in GalaxyMod.init()
        // AFTER Vars.content.init() so UnlockableContent.init() does not pollute databaseTabs.
        GalaxyPlanets.moon.techTree = root;
        root.addPlanet(GalaxyPlanets.moon);
        root.addDatabaseTab(GalaxyPlanets.moon);

        // Changelog Database is always unlocked and visible in Serpulo's Core Database tab too
        GalaxyBlocks.changelogDatabase.databaseTabs.add(Planets.serpulo);

        // Show lunar environment blocks & ores in Taiyin's planet database tab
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
            c.databaseTabs.add(GalaxyPlanets.moon);
        }
        // Iron, Tin, and Aluminum ores are native to Serpulo as well
        GalaxyBlocks.oreIron.shownPlanets.add(Planets.serpulo);
        GalaxyBlocks.oreTin.shownPlanets.add(Planets.serpulo);
        GalaxyBlocks.oreAluminum.shownPlanets.add(Planets.serpulo);
        GalaxyBlocks.oreIron.databaseTabs.add(Planets.serpulo);
        GalaxyBlocks.oreTin.databaseTabs.add(Planets.serpulo);
        GalaxyBlocks.oreAluminum.databaseTabs.add(Planets.serpulo);
    }

    /**
     * Builds Taiyin (Moon)'s focused technology tree:
     *   1. Psionic Industry, Power, Defense & T3 Interstellar Spacecraft
     *   2. Psionic Resources & Psionic Combat Formations (Ground Mechs + T4/T5 Cruisers)
     *   3. Lunar Natural Minerals & In-Situ Resource Utilization (Ilmenite, Moon Sand)
     *   4. Taiyin 12-Sector Nonlinear Campaign Network
     */
    private static TechNode buildTaiyinTechTree(){
        return nodeRoot("moon", GalaxyBlocks.changelogDatabase, true, () -> {
            // ================================================================
            // 1. Psionic Extraction, Synthesis, Power, Defense & T3 Spacecraft
            // ================================================================
            node(GalaxyBlocks.psionicExtractor, () -> {
                node(GalaxyBlocks.ultimateInjector, Seq.with(
                    new Objectives.Produce(GalaxyLiquids.psionicFluid)
                ), () -> {
                    node(GalaxyBlocks.psionicReactor, () -> {});
                    node(GalaxyBlocks.psionicShieldWall, () -> {
                        node(GalaxyBlocks.psionicWallUpgrader, () -> {});
                    });
                    node(GalaxySpacecraftBlocks.spacecraftPsionicThruster, () -> {
                        node(GalaxySpacecraftBlocks.spacecraftCommandT3, Seq.with(
                            new Objectives.Research(GalaxySpacecraftBlocks.spacecraftCommandT2)
                        ), () -> {});
                    });
                });

                node(GalaxyBlocks.adaptiveArmorWall, Seq.with(
                    new Objectives.Produce(GalaxyLiquids.psionicFluid)
                ), () -> {});
            });

            // ================================================================
            // 2. Psionic Resources & Psionic Combat Formations
            // ================================================================
            nodeProduce(GalaxyLiquids.psionicFluid, () -> {
                nodeProduce(GalaxyItems.psionicModule, () -> {
                    // T4/T5 Psionic-Infused Aerospace Cruisers (upgrade from Serpulo's Spreader)
                    node(GalaxyUnits.striker,
                        with(GalaxyItems.denseSteelPlate, 1200, GalaxyItems.wafer, 750, GalaxyItems.compositeFabric, 525, GalaxyItems.psionicModule, 225),
                        Seq.with(
                            new Objectives.Research(GalaxyUnits.spreader),
                            new Objectives.Research(Blocks.exponentialReconstructor)
                        ), () -> {
                            node(GalaxyUnits.eradicator,
                                with(GalaxyItems.denseSteelPlate, 2400, GalaxyItems.wafer, 1500, GalaxyItems.compositeFabric, 1200, GalaxyItems.psionicModule, 600, GalaxyItems.siliconBattery, 600),
                                Seq.with(new Objectives.Research(Blocks.tetrativeReconstructor)), () -> {});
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
            });

            // ================================================================
            // 3. Lunar Natural Minerals & In-Situ Resource Utilization (ISRU)
            // ================================================================
            nodeProduce(GalaxyItems.ilmenite, () -> {
                node(GalaxyBlocks.ilmeniteReducer, () -> {});
            });
            nodeProduce(GalaxyItems.moonSand, () -> {});

            // ================================================================
            // 4. Campaign Sectors Branch (Taiyin / Moon — 12-Sector Multi-Branch Network)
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
        });
    }

    /**
     * Mounts all non-psionic Galaxy Mod technologies onto Serpulo's native TechTree
     * under matching vanilla progression branches, and registers them in Serpulo's
     * item list and Core Database tab while keeping them buildable on Taiyin too.
     */
    private static void integrateSerpuloNonPsionicTech(){
        if(Planets.serpulo == null || Planets.serpulo.techTree == null) return;

        // ----------------------------------------------------------------
        // 1. Register all 22 non-psionic Galaxy items in Items.serpuloItems
        // ----------------------------------------------------------------
        Item[] serpuloGalaxyItems = {
            GalaxyItems.iron,
            GalaxyItems.steel,
            GalaxyItems.steelPlate,
            GalaxyItems.denseSteelPlate,
            GalaxyItems.tin,
            GalaxyItems.tinPlate,
            GalaxyItems.bronze,
            GalaxyItems.bronzePlate,
            GalaxyItems.aluminum,
            GalaxyItems.wafer,
            GalaxyItems.circuitBoard,
            GalaxyItems.microchip,
            GalaxyItems.highEndProcessor,
            GalaxyItems.siliconBatteryEmpty,
            GalaxyItems.siliconBattery,
            GalaxyItems.thread,
            GalaxyItems.steelCable,
            GalaxyItems.paper,
            GalaxyItems.compositeFabric,
            GalaxyItems.plastic,
            GalaxyItems.bioGel,
            GalaxyItems.polyethyleneInsulationPlate
        };
        for(Item item : serpuloGalaxyItems){
            if(!Items.serpuloItems.contains(item)){
                Items.serpuloItems.add(item);
            }
        }

        // ----------------------------------------------------------------
        // 2. Resources Branch (22 Items + 3 Liquids)
        //    Iron = Copper tier | Tin = Titanium tier | Aluminum = Thorium tier
        // ----------------------------------------------------------------
        TechNode copperNode = findInTree(Planets.serpulo.techTree, Items.copper);
        if(copperNode != null){
            TechNode ironNode = mountSerpuloProduce(copperNode, GalaxyItems.iron);
            TechNode steelNode = mountSerpuloProduce(ironNode, GalaxyItems.steel);
            TechNode steelPlateNode = mountSerpuloProduce(steelNode, GalaxyItems.steelPlate);
            mountSerpuloProduce(steelPlateNode, GalaxyItems.denseSteelPlate);

            TechNode waferNode = mountSerpuloProduce(steelNode, GalaxyItems.wafer);
            TechNode circuitNode = mountSerpuloProduce(waferNode, GalaxyItems.circuitBoard);
            TechNode microchipNode = mountSerpuloProduce(circuitNode, GalaxyItems.microchip);
            mountSerpuloProduce(microchipNode, GalaxyItems.highEndProcessor);

            TechNode emptyBatNode = mountSerpuloProduce(waferNode, GalaxyItems.siliconBatteryEmpty);
            mountSerpuloProduce(emptyBatNode, GalaxyItems.siliconBattery);
        }

        TechNode titaniumNode = findInTree(Planets.serpulo.techTree, Items.titanium);
        if(titaniumNode != null){
            TechNode tinNode = mountSerpuloProduce(titaniumNode, GalaxyItems.tin);
            mountSerpuloProduce(tinNode, GalaxyItems.tinPlate);
            TechNode bronzeNode = mountSerpuloProduce(tinNode, GalaxyItems.bronze);
            mountSerpuloProduce(bronzeNode, GalaxyItems.bronzePlate);
        }

        TechNode thoriumNode = findInTree(Planets.serpulo.techTree, Items.thorium);
        if(thoriumNode != null){
            mountSerpuloProduce(thoriumNode, GalaxyItems.aluminum);
        }

        TechNode oilNode = findInTree(Planets.serpulo.techTree, Liquids.oil);
        if(oilNode != null){
            TechNode fuelNode = mountSerpuloProduce(oilNode, GalaxyLiquids.fuel);
            mountSerpuloProduce(fuelNode, GalaxyLiquids.thermiteFuel);

            TechNode ethyleneNode = mountSerpuloProduce(oilNode, GalaxyLiquids.ethylene);
            TechNode plasticNode = mountSerpuloProduce(ethyleneNode, GalaxyItems.plastic);
            mountSerpuloProduce(plasticNode, GalaxyItems.polyethyleneInsulationPlate);
            mountSerpuloProduce(ethyleneNode, GalaxyItems.bioGel);
        }

        TechNode sporeNode = findInTree(Planets.serpulo.techTree, Items.sporePod);
        if(sporeNode != null){
            TechNode threadNode = mountSerpuloProduce(sporeNode, GalaxyItems.thread);
            mountSerpuloProduce(threadNode, GalaxyItems.steelCable);

            TechNode paperNode = mountSerpuloProduce(sporeNode, GalaxyItems.paper);
            mountSerpuloProduce(paperNode, GalaxyItems.compositeFabric);
        }

        // ----------------------------------------------------------------
        // 3. Mining & Drills (2 blocks)
        // ----------------------------------------------------------------
        TechNode pneumaticDrillNode = findInTree(Planets.serpulo.techTree, Blocks.pneumaticDrill);
        if(pneumaticDrillNode != null){
            mountSerpuloNode(pneumaticDrillNode, GalaxyBlocks.steelDrill, Seq.with(new Objectives.Produce(GalaxyItems.steel)));
        }

        TechNode blastDrillNode = findInTree(Planets.serpulo.techTree, Blocks.blastDrill);
        if(blastDrillNode != null){
            mountSerpuloNode(blastDrillNode, GalaxyBlocks.heavySteelDrill);
        }

        // ----------------------------------------------------------------
        // 4. Power Generation & Storage (4 blocks)
        // ----------------------------------------------------------------
        TechNode combustionNode = findInTree(Planets.serpulo.techTree, Blocks.combustionGenerator);
        if(combustionNode != null){
            mountSerpuloNode(combustionNode, GalaxyBlocks.handGenerator);
        }

        TechNode steamGenNode = findInTree(Planets.serpulo.techTree, Blocks.steamGenerator);
        if(steamGenNode != null){
            mountSerpuloNode(steamGenNode, GalaxyBlocks.fuelGenerator);
        }

        TechNode largeSolarNode = findInTree(Planets.serpulo.techTree, Blocks.largeSolarPanel);
        if(largeSolarNode != null){
            mountSerpuloNode(largeSolarNode, GalaxyBlocks.ultimateSolarPanel);
        }

        TechNode largeBatteryNode = findInTree(Planets.serpulo.techTree, Blocks.batteryLarge);
        if(largeBatteryNode != null){
            mountSerpuloNode(largeBatteryNode, GalaxyBlocks.heavySteelBattery);
        }

        // ----------------------------------------------------------------
        // 5. Smelting, Industry, Electronics, Bio, Petrochemical & Recipes
        //    (17 crafters + 8 multi-recipe research unlocks)
        // ----------------------------------------------------------------
        TechNode smelterAnchor = findInTree(Planets.serpulo.techTree, Blocks.siliconSmelter);
        if(smelterAnchor == null){
            smelterAnchor = findInTree(Planets.serpulo.techTree, Blocks.graphitePress);
        }
        if(smelterAnchor != null){
            TechNode smelterNode = mountSerpuloNode(
                smelterAnchor,
                GalaxyBlocks.steelSmelter,
                Seq.with(new Objectives.Produce(GalaxyItems.iron))
            );
            TechNode pressNode = mountSerpuloNode(
                smelterNode,
                GalaxyBlocks.stampingPress,
                Seq.with(new Objectives.Produce(GalaxyItems.steel))
            );
            mountSerpuloNode(
                pressNode,
                GalaxyBlocks.highSpeedStampingPress,
                Seq.with(new Objectives.Produce(GalaxyItems.steelPlate))
            );

            TechNode batFabNode = mountSerpuloNode(pressNode, GalaxyBlocks.batteryManufacturer);
            mountSerpuloNode(batFabNode, GalaxyBlocks.smallBatteryCharger);
        }

        TechNode surgeSmelterNode = findInTree(Planets.serpulo.techTree, Blocks.surgeSmelter);
        if(surgeSmelterNode != null){
            mountSerpuloNode(surgeSmelterNode, GalaxyBlocks.alloyRecombiner);
        }

        TechNode cryoMixerNode = findInTree(Planets.serpulo.techTree, Blocks.cryofluidMixer);
        if(cryoMixerNode != null){
            TechNode waferSlicerNode = mountSerpuloNode(
                cryoMixerNode,
                GalaxyBlocks.waferSlicer,
                Seq.with(new Objectives.Produce(GalaxyItems.steel))
            );
            mountSerpuloNode(waferSlicerNode, GalaxyBlocks.lithographyMachine);
        }

        TechNode sporePressNode = findInTree(Planets.serpulo.techTree, Blocks.sporePress);
        if(sporePressNode != null){
            TechNode bioPlantNode = mountSerpuloNode(sporePressNode, GalaxyBlocks.biochemicalPlant);
            mountSerpuloNode(bioPlantNode, GalaxyBlocks.steelCableFoundry);
        }

        TechNode phaseWeaverNode = findInTree(Planets.serpulo.techTree, Blocks.phaseWeaver);
        if(phaseWeaverNode != null){
            mountSerpuloNode(phaseWeaverNode, GalaxyBlocks.compositeFabricWeaver);
        }

        TechNode plastCompNode = findInTree(Planets.serpulo.techTree, Blocks.plastaniumCompressor);
        if(plastCompNode != null){
            TechNode refineryNode = mountSerpuloNode(plastCompNode, GalaxyBlocks.catalyticRefinery);
            mountSerpuloNode(refineryNode, GalaxyBlocks.polymerCompressor);

            TechNode electroNode = mountSerpuloNode(refineryNode, GalaxyBlocks.lunarElectrolyzer);
            mountSerpuloNode(electroNode, GalaxyBlocks.coalLiquefactionCrucible);
            mountSerpuloNode(electroNode, GalaxyBlocks.lunarAtmosphericConcentrator);

            mountSerpuloNode(refineryNode, GalaxyBlocks.energeticFuelBlender);
        }

        // ----------------------------------------------------------------
        // 6. Logistics, Liquids, Thermal Network, Storage, Cores, Projectors
        //    & DIY Spacecraft T1/T2
        // ----------------------------------------------------------------
        TechNode tiConvNode = findInTree(Planets.serpulo.techTree, Blocks.titaniumConveyor);
        if(tiConvNode != null){
            TechNode heavyConvNode = mountSerpuloNode(tiConvNode, GalaxyBlocks.heavySteelConveyor);
            mountSerpuloNode(heavyConvNode, GalaxyBlocks.heavySteelBridge);
        }
        // Undirected Mixed Pipe is excluded from campaign tech tree for now (custom / sandbox / editor only)
        registerSerpuloVisibility(GalaxyBlocks.mixedItemPipe);

        TechNode itemBridgeNode = findInTree(Planets.serpulo.techTree, Blocks.itemBridge);
        if(itemBridgeNode != null){
            TechNode heatPipeNode = mountSerpuloNode(itemBridgeNode, GalaxyBlocks.copperHeatPipe);
            TechNode heaterNode = mountSerpuloNode(heatPipeNode, GalaxyBlocks.powerHeater);
            mountSerpuloNode(heaterNode, GalaxyBlocks.largePowerHeater);
        }

        TechNode phaseConduitNode = findInTree(Planets.serpulo.techTree, Blocks.phaseConduit);
        if(phaseConduitNode != null){
            mountSerpuloNode(phaseConduitNode, GalaxyBlocks.liquidDistributionTower);
        }

        TechNode vaultNode = findInTree(Planets.serpulo.techTree, Blocks.vault);
        if(vaultNode != null){
            TechNode heavyVaultNode = mountSerpuloNode(vaultNode, GalaxyBlocks.heavySteelVault);
            mountSerpuloNode(heavyVaultNode, GalaxyBlocks.itemSharingVault);
        }

        TechNode coreNucleusNode = findInTree(Planets.serpulo.techTree, Blocks.coreNucleus);
        if(coreNucleusNode != null){
            mountSerpuloNode(coreNucleusNode, GalaxyBlocks.heavySteelCore);
        }
        // Heavy Steel Mech is Heavy Steel Core's native core unit (not listed on the TechTree,
        // matching vanilla Alpha/Beta/Gamma): auto-unlocked with Heavy Steel Core & spawned on core respawn.
        registerSerpuloVisibility(GalaxyUnits.heavySteelMech);

        TechNode mendProjNode = findInTree(Planets.serpulo.techTree, Blocks.mendProjector);
        if(mendProjNode != null){
            mountSerpuloNode(mendProjNode, GalaxyBlocks.advancedMendProjector);
        }

        TechNode forceProjNode = findInTree(Planets.serpulo.techTree, Blocks.forceProjector);
        if(forceProjNode != null){
            mountSerpuloNode(forceProjNode, GalaxyBlocks.advancedForceProjector);
        }

        TechNode overdriveProjNode = findInTree(Planets.serpulo.techTree, Blocks.overdriveProjector);
        if(overdriveProjNode != null){
            mountSerpuloNode(overdriveProjNode, GalaxyBlocks.advancedOverdriveProjector);
        }

        // DIY Spacecraft T1 & T2 mounted under Serpulo's Launch Pad branch
        TechNode launchPadNode = findInTree(Planets.serpulo.techTree, Blocks.advancedLaunchPad);
        if(launchPadNode == null){
            launchPadNode = findInTree(Planets.serpulo.techTree, Blocks.launchPad);
        }
        if(launchPadNode != null){
            TechNode dockNode = mountSerpuloNode(launchPadNode, GalaxySpacecraftBlocks.spacecraftDockyard);
            mountSerpuloNode(dockNode, GalaxySpacecraftBlocks.rocketLaunchPad);
            mountSerpuloNode(dockNode, GalaxySpacecraftBlocks.spacecraftLandingBeacon);
            TechNode cmd1 = mountSerpuloNode(dockNode, GalaxySpacecraftBlocks.spacecraftCommandT1);
            mountSerpuloNode(cmd1, GalaxySpacecraftBlocks.spacecraftHull);
            mountSerpuloNode(cmd1, GalaxySpacecraftBlocks.spacecraftHeatShield);
            mountSerpuloNode(cmd1, GalaxySpacecraftBlocks.spacecraftChemThruster);
            mountSerpuloNode(cmd1, GalaxySpacecraftBlocks.spacecraftCommandT2);
        }

        // ----------------------------------------------------------------
        // 7. Defense Walls (non-psionic) & All 20 Turrets
        // ----------------------------------------------------------------
        TechNode thoriumWallLargeNode = findInTree(Planets.serpulo.techTree, Blocks.thoriumWallLarge);
        if(thoriumWallLargeNode != null){
            TechNode steelWallNode = mountSerpuloNode(thoriumWallLargeNode, GalaxyBlocks.steelWall);
            TechNode heavyWallNode = mountSerpuloNode(steelWallNode, GalaxyBlocks.largeHeavySteelWall);
            mountSerpuloNode(heavyWallNode, GalaxyBlocks.lightningCounterWall);
        }

        TechNode arcNode = findInTree(Planets.serpulo.techTree, Blocks.arc);
        if(arcNode != null){
            TechNode arc1Node = mountSerpuloNode(arcNode, GalaxyTurrets.arcMk1);
            mountSerpuloNode(arc1Node, GalaxyTurrets.arcMk2);
            mountSerpuloNode(arc1Node, GalaxyTurrets.arcImpact);
            mountSerpuloNode(arc1Node, GalaxyTurrets.plasmaCannon);
        }

        TechNode lancerNode = findInTree(Planets.serpulo.techTree, Blocks.lancer);
        if(lancerNode != null){
            TechNode chargeBeamNode = mountSerpuloNode(lancerNode, GalaxyTurrets.chargeBeamSmall);

            TechNode particleEnergyNode = mountSerpuloNode(chargeBeamNode, GalaxyTurrets.particleEnergyLauncher);
            mountSerpuloNode(particleEnergyNode, GalaxyTurrets.u5cBeam);
            mountSerpuloNode(particleEnergyNode, GalaxyTurrets.prismTower);

            TechNode particleLaserNode = mountSerpuloNode(chargeBeamNode, GalaxyTurrets.particleLaser);
            TechNode thunderNode = mountSerpuloNode(particleLaserNode, GalaxyTurrets.thunder);
            mountSerpuloNode(thunderNode, GalaxyTurrets.clusterLaser);
        }

        TechNode rippleNode = findInTree(Planets.serpulo.techTree, Blocks.ripple);
        if(rippleNode != null){
            TechNode polarisNode = mountSerpuloNode(rippleNode, GalaxyTurrets.polaris);
            TechNode projNode = mountSerpuloNode(polarisNode, GalaxyTurrets.particleProjector);
            TechNode oscNode = mountSerpuloNode(projNode, GalaxyTurrets.particleOscillator);
            mountSerpuloNode(oscNode, GalaxyTurrets.burstScatter);
            TechNode seagullNode = mountSerpuloNode(oscNode, GalaxyTurrets.seagull);
            mountSerpuloNode(seagullNode, GalaxyTurrets.oryx);
            mountSerpuloNode(oscNode, GalaxyTurrets.concentratedCannon);

            mountSerpuloNode(polarisNode, GalaxyTurrets.tsunami);
        }

        TechNode scorchNode = findInTree(Planets.serpulo.techTree, Blocks.scorch);
        if(scorchNode != null){
            mountSerpuloNode(scorchNode, GalaxyTurrets.cinder);
        }

        // ----------------------------------------------------------------
        // 8. Non-Psionic Units & Unit Factories (3 factories + 6 units)
        //    (heavySteelMech is already mounted under heavySteelCore above)
        // ----------------------------------------------------------------
        TechNode groundFactoryNode = findInTree(Planets.serpulo.techTree, Blocks.groundFactory);
        if(groundFactoryNode != null){
            mountSerpuloNode(
                groundFactoryNode,
                GalaxyUnits.magnetoHowl,
                with(Items.silicon, 900, GalaxyItems.steelPlate, 650, GalaxyItems.bronzePlate, 450, GalaxyItems.wafer, 300),
                Seq.with(new Objectives.Research(Blocks.groundFactory))
            );
        }

        TechNode airFactoryNode = findInTree(Planets.serpulo.techTree, Blocks.airFactory);
        if(airFactoryNode != null){
            TechNode droneFacNode = mountSerpuloNode(airFactoryNode, GalaxyBlocks.droneFactory);

            TechNode taianerPadNode = mountSerpuloNode(droneFacNode, GalaxyBlocks.taianerPad);
            mountSerpuloNode(taianerPadNode, GalaxyUnits.taianerMech);
            TechNode praskoPadNode = mountSerpuloNode(taianerPadNode, GalaxyBlocks.praskoPad);
            mountSerpuloNode(praskoPadNode, GalaxyUnits.praskoAirship);

            TechNode droneNode = mountSerpuloNode(droneFacNode, GalaxyUnits.laserDrone);
            TechNode artAirshipNode = mountSerpuloNode(
                droneNode,
                GalaxyUnits.artilleryAirship,
                with(GalaxyItems.steelPlate, 300, GalaxyItems.wafer, 150, Items.blastCompound, 225),
                Seq.with(new Objectives.Research(Blocks.additiveReconstructor))
            );
            mountSerpuloNode(
                artAirshipNode,
                GalaxyUnits.spreader,
                with(GalaxyItems.denseSteelPlate, 525, GalaxyItems.wafer, 375, GalaxyItems.siliconBattery, 150),
                Seq.with(new Objectives.Research(Blocks.multiplicativeReconstructor))
            );
        }

        // ----------------------------------------------------------------
        // 9. Standalone Recipe Research Branch (dedicated trunk off Serpulo root)
        // ----------------------------------------------------------------
        TechNode recipeRoot = mountSerpuloNode(
            Planets.serpulo.techTree,
            GalaxyRecipes.recipeBranchRoot,
            ItemStack.empty,
            null
        );
        if(recipeRoot != null){
            // Smelting & Bronze chain
            TechNode coalSteelNode = mountSerpuloNode(
                recipeRoot,
                GalaxyRecipes.smelterCoalSteel,
                Seq.with(new Objectives.Research(GalaxyBlocks.steelSmelter))
            );
            TechNode bronzeSmeltNode = mountSerpuloNode(
                coalSteelNode,
                GalaxyRecipes.smelterBronze,
                Seq.with(new Objectives.Research(GalaxyBlocks.steelSmelter), new Objectives.Produce(GalaxyItems.tin))
            );
            mountSerpuloNode(
                bronzeSmeltNode,
                GalaxyRecipes.pressBronzePlate,
                Seq.with(new Objectives.Research(GalaxyBlocks.stampingPress))
            );

            // Stamping Press chain
            mountSerpuloNode(
                recipeRoot,
                GalaxyRecipes.pressTinPlate,
                Seq.with(new Objectives.Research(GalaxyBlocks.stampingPress), new Objectives.Produce(GalaxyItems.tin))
            );

            // Biochemical Plant chain
            TechNode bioPaperNode = mountSerpuloNode(
                recipeRoot,
                GalaxyRecipes.bioPaper,
                Seq.with(new Objectives.Research(GalaxyBlocks.biochemicalPlant))
            );
            mountSerpuloNode(
                bioPaperNode,
                GalaxyRecipes.bioGel,
                Seq.with(new Objectives.Research(GalaxyBlocks.biochemicalPlant), new Objectives.Produce(GalaxyLiquids.ethylene))
            );

            // Polymer Compressor chain
            TechNode polyPlasticNode = mountSerpuloNode(
                recipeRoot,
                GalaxyRecipes.polymerPlastic,
                Seq.with(new Objectives.Research(GalaxyBlocks.polymerCompressor))
            );
            mountSerpuloNode(
                polyPlasticNode,
                GalaxyRecipes.polymerInsulation,
                Seq.with(new Objectives.Research(GalaxyBlocks.polymerCompressor))
            );
        }
    }

    private static TechNode findInTree(TechNode root, UnlockableContent target){
        if(root == null || target == null) return null;
        TechNode[] found = {null};
        root.each(n -> {
            if(found[0] == null && n.content == target){
                found[0] = n;
            }
        });
        return found[0];
    }

    private static TechNode mountSerpuloProduce(TechNode parent, UnlockableContent content){
        TechNode existing = findInTree(Planets.serpulo.techTree, content);
        if(existing != null) return existing;
        TechNode node = new TechNode(parent, content, ItemStack.empty);
        node.objectives.add(new Objectives.Produce(content));
        registerSerpuloVisibility(content);
        return node;
    }

    private static TechNode mountSerpuloNode(TechNode parent, UnlockableContent content){
        return mountSerpuloNode(parent, content, content.researchRequirements(), null);
    }

    private static TechNode mountSerpuloNode(TechNode parent, UnlockableContent content, Seq<Objectives.Objective> objectives){
        return mountSerpuloNode(parent, content, content.researchRequirements(), objectives);
    }

    private static TechNode mountSerpuloNode(
        TechNode parent,
        UnlockableContent content,
        ItemStack[] requirements,
        Seq<Objectives.Objective> objectives
    ){
        TechNode existing = findInTree(Planets.serpulo.techTree, content);
        if(existing != null) return existing;
        TechNode node = new TechNode(parent, content, requirements != null ? requirements : ItemStack.empty);
        if(objectives != null){
            node.objectives.addAll(objectives);
        }
        registerSerpuloVisibility(content);
        return node;
    }

    private static void registerSerpuloVisibility(UnlockableContent content){
        if(content == null) return;
        content.shownPlanets.add(Planets.serpulo);
        if(!content.hideDatabase){
            content.databaseTabs.add(Planets.serpulo);
        }
    }

    /**
     * Grants cross-planet build visibility AFTER {@code Vars.content.init()} so
     * {@code UnlockableContent.init()} does not copy cross-planet {@code shownPlanets}
     * entries into unrelated Core Database planet tabs.
     */
    public static void applyCrossPlanetVisibility(){
        // 1. Keep Taiyin non-sector content (Psionic blocks/items/liquids/units & lunar env)
        //    usable on Serpulo saves and custom maps without polluting Serpulo's database tab.
        if(GalaxyPlanets.moon != null && GalaxyPlanets.moon.techTree != null){
            GalaxyPlanets.moon.techTree.each(node -> {
                if(node.content != null && !(node.content instanceof SectorPreset)){
                    node.content.shownPlanets.add(Planets.serpulo);
                }
            });
        }
        UnlockableContent[] lunarEnvBlocks = {
            GalaxyBlocks.moonStone, GalaxyBlocks.moonCrater, GalaxyBlocks.moonSandFloor,
            GalaxyBlocks.lunarBasalt, GalaxyBlocks.darkRegolith, GalaxyBlocks.lunarIce,
            GalaxyBlocks.psionicPool, GalaxyBlocks.mareBasalt, GalaxyBlocks.lunarRegolith,
            GalaxyBlocks.psionicStone, GalaxyBlocks.moonStoneWall, GalaxyBlocks.lunarBasaltWall,
            GalaxyBlocks.mareBasaltWall, GalaxyBlocks.lunarRegolithWall, GalaxyBlocks.lunarIceWall,
            GalaxyBlocks.psionicWall, GalaxyBlocks.moonBoulder, GalaxyBlocks.mareBasaltBoulder,
            GalaxyBlocks.lunarBoulder, GalaxyBlocks.lunarIceBoulder, GalaxyBlocks.psionicCrystalBoulder,
            GalaxyBlocks.psionicCrystalTree, GalaxyBlocks.psionicVent,
            GalaxyBlocks.oreIlmenite
        };
        for(UnlockableContent c : lunarEnvBlocks){
            if(c != null) c.shownPlanets.add(Planets.serpulo);
        }

        // 2. Keep all Serpulo items/liquids/utility blocks usable on Taiyin (Moon)
        if(Planets.serpulo != null && Planets.serpulo.techTree != null){
            Planets.serpulo.techTree.each(node -> {
                if(node.content != null && !(node.content instanceof SectorPreset)){
                    node.content.shownPlanets.add(GalaxyPlanets.moon);
                }
            });
        }
        if(GalaxyUnits.heavySteelMech != null){
            GalaxyUnits.heavySteelMech.shownPlanets.add(GalaxyPlanets.moon);
        }
        if(GalaxyBlocks.mixedItemPipe != null){
            GalaxyBlocks.mixedItemPipe.shownPlanets.add(GalaxyPlanets.moon);
        }
        for(Item item : Items.serpuloItems){
            item.shownPlanets.add(GalaxyPlanets.moon);
        }
        Liquids.water.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.slag.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.oil.shownPlanets.add(GalaxyPlanets.moon);
        Liquids.cryofluid.shownPlanets.add(GalaxyPlanets.moon);
        allowVanillaOnMoon(Blocks.mender, Blocks.illuminator, Blocks.incinerator);

        // 3. Universal thermal/spacecraft blocks buildable across Serpulo, Taiyin, and Erekir
        GalaxyBlocks.copperHeatPipe.shownPlanets.add(Planets.erekir);
        GalaxyBlocks.coalLiquefactionCrucible.shownPlanets.add(Planets.erekir);
        Block[] spaceBlocks = {
            GalaxySpacecraftBlocks.spacecraftDockyard, GalaxySpacecraftBlocks.rocketLaunchPad, GalaxySpacecraftBlocks.spacecraftLandingBeacon,
            GalaxySpacecraftBlocks.spacecraftCommandT1, GalaxySpacecraftBlocks.spacecraftCommandT2, GalaxySpacecraftBlocks.spacecraftCommandT3,
            GalaxySpacecraftBlocks.spacecraftHull, GalaxySpacecraftBlocks.spacecraftHeatShield,
            GalaxySpacecraftBlocks.spacecraftChemThruster, GalaxySpacecraftBlocks.spacecraftPsionicThruster
        };
        for(Block sb : spaceBlocks){
            if(sb != null){
                sb.shownPlanets.addAll(Planets.serpulo, GalaxyPlanets.moon, Planets.erekir);
            }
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
