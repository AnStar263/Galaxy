package galaxy.content;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import galaxy.graphics.*;
import galaxy.world.blocks.defense.*;
import galaxy.world.blocks.distribution.*;
import galaxy.world.blocks.effect.*;
import galaxy.world.blocks.liquid.*;
import galaxy.world.blocks.power.*;
import galaxy.world.blocks.production.*;
import galaxy.world.consumers.*;
import galaxy.world.draw.*;
import mindustry.content.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.environment.*;
import mindustry.world.blocks.heat.HeatProducer;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.storage.*;
import mindustry.world.blocks.units.*;
import mindustry.world.consumers.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

import static mindustry.type.ItemStack.*;

public class GalaxyBlocks{
    // Environment & Ores
    public static Block
        moonStone,
        moonCrater,
        moonSandFloor,
        lunarBasalt,
        darkRegolith,
        lunarIce,
        psionicPool,
        mareBasalt,
        lunarRegolith,
        psionicStone,
        moonStoneWall,
        lunarBasaltWall,
        mareBasaltWall,
        lunarRegolithWall,
        lunarIceWall,
        psionicWall,
        moonBoulder,
        mareBasaltBoulder,
        lunarBoulder,
        lunarIceBoulder,
        psionicCrystalBoulder,
        psionicCrystalTree,
        oreIron,
        oreAluminum,
        oreTin,
        oreIlmenite;

    // Production
    public static Block
        steelDrill,
        heavySteelDrill,
        psionicExtractor,
        psionicCrystalHarvester,
        aerobicGreenhouse;

    // Distribution & Liquids
    public static Block
        heavySteelConveyor,
        heavySteelBridge,
        mixedItemPipe,
        liquidDistributionTower,
        copperHeatPipe;

    // Power
    public static Block
        handGenerator,
        fuelGenerator,
        ultimateSolarPanel,
        ambientThermalGenerator,
        psionicReactor,
        heavySteelBattery;

    // Heat
    public static Block
        powerHeater,
        largePowerHeater;

    // Crafters
    public static Block
        steelSmelter,
        stampingPress,
        highSpeedStampingPress,
        waferSlicer,
        lithographyMachine,
        alloyRecombiner,
        batteryManufacturer,
        smallBatteryCharger,
        steelCableFoundry,
        compositeFabricWeaver,
        catalyticRefinery,
        coalLiquefactionCrucible,
        lunarElectrolyzer,
        lunarAtmosphericConcentrator,
        energeticFuelBlender,
        polymerCompressor,
        biochemicalPlant,
        ultimateInjector,
        ilmeniteReducer,
        regolithSmelter;

    // Defense
    public static Block
        steelWall,
        adaptiveArmorWall,
        largeHeavySteelWall,
        lightningCounterWall,
        psionicShieldWall;

    // Effect, Storage, Cores & Special
    public static Block
        heavySteelVault,
        heavySteelCore,
        advancedMendProjector,
        advancedForceProjector,
        changelogDatabase,
        psionicWallUpgrader;

    // Unit Factories
    public static Block
        droneFactory,
        taianerPad,
        praskoPad;

    public static void load(){
        // ============================================================
        // Environment & Ores
        // ============================================================
        moonStoneWall = new StaticWall("moon-stone-wall"){{
            variants = 3;
            mapColor = Color.valueOf("8a8c95");
        }};

        lunarBasaltWall = new StaticWall("lunar-basalt-wall"){{
            variants = 3;
            mapColor = Color.valueOf("484b57");
        }};

        moonBoulder = new Prop("moon-boulder"){{
            variants = 2;
            mapColor = Color.valueOf("989aa4");
        }};

        mareBasaltWall = new StaticWall("mare-basalt-wall"){{
            variants = 3;
            mapColor = Color.valueOf("525562");
        }};

        lunarRegolithWall = new StaticWall("lunar-regolith-wall"){{
            variants = 3;
            mapColor = Color.valueOf("7f828c");
        }};

        lunarIceWall = new StaticWall("lunar-ice-wall"){{
            variants = 3;
            mapColor = Color.valueOf("a8c5d8");
        }};

        psionicWall = new StaticWall("psionic-wall"){{
            variants = 3;
            mapColor = Color.valueOf("5c507a");
        }};

        mareBasaltBoulder = new Prop("mare-basalt-boulder"){{
            variants = 2;
            mapColor = Color.valueOf("575a67");
        }};

        lunarBoulder = new Prop("lunar-boulder"){{
            variants = 2;
            mapColor = Color.valueOf("9799a3");
        }};

        lunarIceBoulder = new Prop("lunar-ice-boulder"){{
            variants = 2;
            mapColor = Color.valueOf("a9c5d8");
        }};

        psionicCrystalBoulder = new Prop("psionic-crystal-boulder"){{
            variants = 2;
            mapColor = Color.valueOf("a17ccd");
        }};

        moonStone = new Floor("moon-stone", 4){{
            playerUnmineable = false;
            attributes.set(Attribute.water, -0.99f);
            wall = moonStoneWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("a1a3ae");
        }};

        moonCrater = new Floor("moon-crater", 4){{
            attributes.set(Attribute.water, -0.99f);
            wall = moonStoneWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("858791");
        }};

        moonSandFloor = new Floor("moon-sand-floor", 3){{
            itemDrop = GalaxyItems.moonSand;
            playerUnmineable = false;
            attributes.set(Attribute.water, -0.99f);
            wall = moonStoneWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("c1bfb6");
        }};

        lunarBasalt = new Floor("lunar-basalt", 4){{
            attributes.set(Attribute.water, -0.99f);
            wall = lunarBasaltWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("565966");
        }};

        darkRegolith = new Floor("dark-regolith", 4){{
            itemDrop = Items.sand;
            playerUnmineable = true;
            attributes.set(Attribute.water, -0.99f);
            wall = lunarBasaltWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("767986");
        }};

        lunarIce = new Floor("lunar-ice", 3){{
            dragMultiplier = 0.45f;
            attributes.set(Attribute.water, 0.85f);
            wall = lunarIceWall;
            decoration = lunarIceBoulder;
            mapColor = Color.valueOf("b6d1e1");
        }};

        psionicPool = new Floor("psionic-pool", 3){{
            isLiquid = true;
            liquidDrop = GalaxyLiquids.psionicFluid;
            liquidMultiplier = 0.6f;
            speedMultiplier = 0.65f;
            status = StatusEffects.wet;
            statusDuration = 90f;
            cacheLayer = CacheLayer.water;
            albedo = 0.7f;
            mapColor = Color.valueOf("8762b3");
        }};

        mareBasalt = new Floor("mare-basalt", 3){{
            attributes.set(Attribute.water, -0.99f);
            wall = mareBasaltWall;
            decoration = mareBasaltBoulder;
            mapColor = Color.valueOf("4a4d58");
        }};

        lunarRegolith = new Floor("lunar-regolith", 3){{
            attributes.set(Attribute.water, -0.99f);
            wall = lunarRegolithWall;
            decoration = lunarBoulder;
            mapColor = Color.valueOf("898c95");
        }};

        psionicStone = new Floor("psionic-stone", 3){{
            attributes.set(Attribute.water, -0.99f);
            wall = psionicWall;
            decoration = psionicCrystalBoulder;
            mapColor = Color.valueOf("4f4764");
        }};

        psionicCrystalTree = new TreeBlock("psionic-crystal-tree"){{
            itemDrop = GalaxyItems.resonantCrystal;
            playerUnmineable = true;
            mapColor = Color.valueOf("ba93e6");
        }};

        oreIron = new OreBlock("ore-iron", GalaxyItems.iron){{
            variants = 1;
            oreDefault = true;
            oreThreshold = 0.816f;
            oreScale = 23.6f;
        }};

        oreAluminum = new OreBlock("ore-aluminum", GalaxyItems.aluminum){{
            variants = 2;
            oreDefault = true;
            oreThreshold = 0.885f;
            oreScale = 25.45f;
        }};

        oreTin = new OreBlock("ore-tin", GalaxyItems.tin){{
            variants = 4;
            oreDefault = true;
            oreThreshold = 0.868f;
            oreScale = 24.95f;
        }};

        oreIlmenite = new OreBlock("ore-ilmenite", GalaxyItems.ilmenite){{
            variants = 3;
        }};

        // ============================================================
        // Drills & Liquid Pump
        // ============================================================
        steelDrill = new Drill("steel-drill"){{
            requirements(Category.production, with(
                GalaxyItems.steel, 24,
                Items.copper, 16,
                Items.lead, 36
            ));
            size = 2;
            health = 400;
            tier = 3;
            // Nerfed to 3/4 (0.75x) of previous mining speed across all ore hardness tiers
            drillTime = 200f * 4f / 3f;
            hardnessDrillMultiplier = 50f * 4f / 3f;
            consumeLiquid(Liquids.water, 0.07f).boost();
        }};

        heavySteelDrill = new Drill("heavy-steel-drill"){{
            requirements(Category.production, with(
                GalaxyItems.compositeFabric, 30,
                GalaxyItems.denseSteelPlate, 45,
                Items.surgeAlloy, 70,
                GalaxyItems.steelPlate, 45
            ));
            size = 4;
            tier = 4;
            drillTime = 150f;
            warmupSpeed = 0.03f;
            liquidCapacity = 30f;
            drawRim = true;
            rotateSpeed = 4f;
            consumePower(8f);
            consumeLiquid(Liquids.water, 0.3333333f).boost();
        }};

        psionicExtractor = new PsionicExtractor("psionic-extractor"){{
            requirements(Category.production, with(
                GalaxyItems.denseSteelPlate, 36,
                GalaxyItems.steel, 54,
                GalaxyItems.wafer, 24
            ));
            size = 2;
            health = 250;
            pumpAmount = 0.0666667f;
            result = GalaxyLiquids.psionicFluid;
            liquidCapacity = 30f;
            consumePower(2f);
        }};

        psionicCrystalHarvester = new PsionicCrystalHarvester("psionic-crystal-harvester"){{
            requirements(Category.production, with(
                GalaxyItems.denseSteelPlate, 30,
                GalaxyItems.steelPlate, 45,
                GalaxyItems.wafer, 25,
                Items.metaglass, 30
            ));
            targetBlock = psionicCrystalTree;
            size = 2;
            health = 460;
            tier = 5;
            range = 5;
            drillTime = 150f;
            itemCapacity = 20;
            liquidCapacity = 24f;
            optionalBoostIntensity = 1.5f;
            consumePower(2f);
            consumeLiquid(Liquids.cryofluid, 0.06f).boost();
        }};

        // ============================================================
        // Aerobic Greenhouse (2x2 sealed ozone + water spore cultivator)
        // Operates without Env.spores (works on Taiyin/Moon too), consumes
        // 24/s Water + 2/s Ozone (1 Electrolyzer feeds 2 Greenhouses) to
        // produce 0.9/s Spore Pods, and accepts Bio-Gel (+240% / 10s).
        // ============================================================
        aerobicGreenhouse = new AerobicGreenhouse("aerobic-greenhouse"){{
            requirements(Category.production, with(
                Items.metaglass, 35,
                Items.silicon, 30,
                GalaxyItems.steelPlate, 25,
                GalaxyItems.bronzePlate, 15
            ));
            size = 2;
            health = 320;
            craftTime = 200f; // 0.9/s base (3 per 3.33s, 1.5x vanilla Cultivator's 0.6/s)
            outputItem = new ItemStack(Items.sporePod, 3);
            craftEffect = Fx.none;
            updateEffect = Fx.none;
            ambientSound = Sounds.loopCultivator;
            ambientSoundVolume = 0.08f;

            consumePower(2.5f); // 150/s
            consumeLiquids(LiquidStack.with(
                Liquids.water, 24f / 60f,
                Liquids.ozone, 2f / 60f
            ));
        }};

        // ============================================================
        // Distribution
        // ============================================================
        heavySteelConveyor = new Conveyor("heavy-steel-conveyor"){{
            requirements(Category.distribution, with(
                GalaxyItems.steelPlate, 3,
                GalaxyItems.bronzePlate, 2
            ));
            health = 260;
            speed = 0.12f;
            displayedSpeed = 16.8f;
        }};

        heavySteelBridge = new BufferedItemBridge("heavy-steel-bridge"){{
            requirements(Category.distribution, with(
                Items.lead, 5,
                Items.copper, 6,
                GalaxyItems.denseSteelPlate, 4,
                GalaxyItems.wafer, 3
            ));
            range = 16;
            health = 130;
            speed = 74f;
            bufferCapacity = 20;
            unloadable = false;
            hasPower = true;
            consumePower(0.6f);
        }};

        mixedItemPipe = new UndirectedMixedItemPipe("mixed-item-pipe"){{
            requirements(Category.distribution, with(
                Items.metaglass, 4,
                GalaxyItems.steelPlate, 2,
                GalaxyItems.bronzePlate, 2,
                GalaxyItems.wafer, 1
            ));
            health = 180;
            maxPacketsPerTile = 10;
            itemsPerSecond = 60f;
            travelTilesPerSecond = 12f;
            consumePower(3f / 60f);
        }};

        liquidDistributionTower = new LiquidDistributionTower("liquid-distribution-tower"){{
            requirements(Category.liquid, with(
                GalaxyItems.denseSteelPlate, 45,
                GalaxyItems.bronzePlate, 40,
                GalaxyItems.microchip, 20,
                Items.metaglass, 60,
                Items.titanium, 50
            ));
            size = 3;
            health = 720;
            range = 144f;
            liquidCapacity = 600f;
            transferPerTick = 3f;
            maxPerTargetPerTick = 1f;
            consumePower(3.5f);
        }};

        copperHeatPipe = new CopperHeatPipe("copper-heat-pipe"){{
            requirements(Category.distribution, with(
                Items.copper, 4,
                Items.graphite, 2
            ));
            health = 75;
            visualMaxHeat = 15f;
        }};

        // ============================================================
        // Power
        // ============================================================
        handGenerator = new HandGenerator("hand-generator"){{
            requirements(Category.power, with(
                Items.copper, 30,
                GalaxyItems.iron, 20,
                Items.lead, 40
            ));
            health = 150;
            size = 2;
        }};

        fuelGenerator = new MultiFuelGenerator("fuel-generator"){{
            requirements(Category.power, with(
                GalaxyItems.denseSteelPlate, 70,
                Items.metaglass, 65,
                GalaxyItems.wafer, 40,
                GalaxyItems.bronzePlate, 60,
                Items.silicon, 30
            ));
            size = 2;
            health = 320;
            hasLiquids = true;
            liquidCapacity = 30f;
            powerProduction = 30f; // 1,800/s base (Refined Fuel = 100%)
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.05f;
            generateEffectRange = 4.5f;
            fuelSparkChance = 0.015f;

            // Petrochemical fuels scaled strictly by flammability / 2.0 (12/s unified consumption)
            addFuel(Liquids.oil,               0.60f, Color.valueOf("c87a3b"), Color.valueOf("d48c46"), 0.38f, true,  false);
            addFuel(GalaxyLiquids.ethylene,    0.70f, Color.valueOf("a6e870"), Color.valueOf("c5f598"), 0.45f, false, false);
            addFuel(GalaxyLiquids.fuel,        1.00f, Color.valueOf("ffaa3b"), Color.valueOf("ffd280"), 0.52f, false, false);
            addFuel(GalaxyLiquids.thermiteFuel,1.60f, Color.valueOf("ff8442"), Color.valueOf("ffaa55"), 0.65f, false, true);
            consumeMultiFuel(12f / 60f);

            drawer = new DrawMulti(new DrawDefault(), new DrawLiquidRegion());
        }};

        ultimateSolarPanel = new SolarBatteryPanel("ultimate-solar-panel"){{
            requirements(Category.power, with(
                Items.lead, 30,
                Items.silicon, 70,
                GalaxyItems.wafer, 25,
                GalaxyItems.denseSteelPlate, 35
            ));
            health = 690;
            size = 4;
            powerProduction = 18f;
            consumePowerBuffered(40000f);
        }};

        ambientThermalGenerator = new AmbientThermalGenerator("ambient-thermal-generator"){{
            requirements(Category.power, with(
                GalaxyItems.steelPlate, 50,
                Items.titanium, 45,
                GalaxyItems.aluminum, 40,
                Items.metaglass, 40,
                Items.silicon, 45
            ));
            size = 3;
            health = 780;
            powerProduction = 16f; // 960/s peak lunar-night ΔT output
            chargeThresholdC = 25f;
            chargeFullRefTempC = 105f;
            fullChargeSeconds = 72f;
            dischargeThresholdC = 0f;
            coldRampSpanC = 35f;
            fullOutputDeltaTC = 240f;
            fullDischargeSeconds = 260f;
            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.045f;
        }};

        psionicReactor = new ImpactReactor("psionic-reactor"){{
            requirements(Category.power, with(
                GalaxyItems.denseSteelPlate, 50,
                GalaxyItems.wafer, 40,
                GalaxyItems.bronzePlate, 25,
                GalaxyItems.psionicModule, 45,
                GalaxyItems.compositeFabric, 20
            ));
            size = 6;
            health = 3200;
            liquidCapacity = 120f;
            itemCapacity = 10;
            powerProduction = 900f;
            itemDuration = 140f;
            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawPlasma(){{
                    plasma1 = Color.valueOf("b1eaff");
                    plasma2 = Color.valueOf("6ed0f3");
                }},
                new DrawDefault()
            );
            consumePower(120f);
            consumeItems(with(GalaxyItems.siliconBattery, 1, GalaxyItems.psionicModule, 1));
            consumeLiquid(GalaxyLiquids.psionicFluid, 0.3f);
        }};

        heavySteelBattery = new Battery("heavy-steel-battery"){{
            requirements(Category.power, with(
                GalaxyItems.bronzePlate, 100,
                GalaxyItems.steelPlate, 30,
                GalaxyItems.wafer, 50
            ));
            health = 560;
            size = 3;
            consumePowerBuffered(600000f);
        }};

        // ============================================================
        // Heat
        // ============================================================
        powerHeater = new HeatProducer("power-heater") {{
            requirements(Category.crafting,with(GalaxyItems.bronzePlate,20,GalaxyItems.steelPlate,10,GalaxyItems.aluminum,8));
            size = 1;
            health = 320;
            consumePower(0.8f);
            heatOutput = 2;
            drawer = makeHeaterDrawer(22f);
        }};

        largePowerHeater = new HeatProducer("large-power-heater") {{
            requirements(Category.crafting, with(
                GalaxyItems.bronzePlate, 180,
                GalaxyItems.steelPlate, 90,
                GalaxyItems.aluminum, 72
            ));
            size = 3;
            health = 960;
            consumePower(7.2f);
            heatOutput = 18;
            drawer = makeHeaterDrawer(54f);
        }};

        // ============================================================
        // Crafters (20 factories)
        // ============================================================
        steelSmelter = new MultiRecipeCrafter("steel-smelter"){{
            requirements(Category.crafting, with(
                Items.copper, 40,
                Items.graphite, 20,
                Items.lead, 30,
                GalaxyItems.iron, 25
            ));
            health = 230;
            size = 2;
            itemCapacity = 16;
            updateEffect = Fx.smeltsmoke;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.07f;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            // Recipe 1 (starter, no power): 1 Iron + 1 Coal -> 1 Steel
            addRecipe(with(GalaxyItems.iron, 1, Items.coal, 1), new ItemStack(GalaxyItems.steel, 1), 60f, 0f);
            // Recipe 2 (electric, unlocked later): 2 Iron -> 2 Steel (480/s power)
            addRecipe(with(GalaxyItems.iron, 2), new ItemStack(GalaxyItems.steel, 2), 60f, 8f);
            // Recipe 3: 3 Copper + 1 Tin -> 4 Bronze (240/s power)
            addRecipe(with(Items.copper, 3, GalaxyItems.tin, 1), new ItemStack(GalaxyItems.bronze, 4), 90f, 4f);
        }};

        stampingPress = new MultiRecipeCrafter("stamping-press"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.silicon, 40,
                Items.copper, 20
            ));
            health = 300;
            size = 2;
            itemCapacity = 80;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawFrameSequence("", 10, 9.2f);
            // Recipe 1: 2 Steel -> 1 Steel Plate
            addRecipe(with(GalaxyItems.steel, 2), new ItemStack(GalaxyItems.steelPlate, 1), 120f);
            // Recipe 2: 2 Tin -> 1 Tin Plate
            addRecipe(with(GalaxyItems.tin, 2), new ItemStack(GalaxyItems.tinPlate, 1), 90f);
            // Recipe 3: 2 Bronze -> 1 Bronze Plate
            addRecipe(with(GalaxyItems.bronze, 2), new ItemStack(GalaxyItems.bronzePlate, 1), 90f);
        }};

        highSpeedStampingPress = new MultiRecipeCrafter("high-speed-stamping-press"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.copper, 20,
                Items.titanium, 25,
                GalaxyItems.steelPlate, 20
            ));
            health = 300;
            size = 3;
            itemCapacity = 20;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            // Recipe 1: 2 Steel Plate + 1 Surge Alloy -> 2 Dense Steel Plate
            addRecipe(with(GalaxyItems.steelPlate, 2, Items.surgeAlloy, 1), new ItemStack(GalaxyItems.denseSteelPlate, 2), 90f);
        }};

        // Temporarily removed: aluminumCanFactory (sprite assets preserved)

        waferSlicer = new GenericCrafter("wafer-slicer"){{
            requirements(Category.crafting, with(
                Items.silicon, 30,
                GalaxyItems.steel, 20,
                Items.copper, 25,
                Items.lead, 30
            ));
            health = 280;
            size = 2;
            itemCapacity = 16;
            hasLiquids = true;
            liquidCapacity = 30f;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame(Color.valueOf("88d8ff")));
            consumePower(2f);
            consumeItem(Items.silicon, 3);
            consumeLiquid(Liquids.cryofluid, 0.1f);
            outputItem = new ItemStack(GalaxyItems.wafer, 2);
        }};

        lithographyMachine = new LithographyMachine("lithography-machine"){{
            requirements(Category.crafting, with(
                GalaxyItems.steelPlate, 40,
                GalaxyItems.wafer, 30,
                Items.silicon, 60,
                Items.metaglass, 40
            ));
            health = 420;
            size = 3;
            itemCapacity = 24;
            hasLiquids = true;
            liquidCapacity = 60f;
            updateEffect = Fx.none;
            craftEffect = Fx.none;
            // Tier 0: 100nm -> Circuit Board (unlocked by default; Tin droplet EUV plasma source)
            addTier(
                "100nm",
                with(GalaxyItems.wafer, 2, GalaxyItems.tin, 1),
                0.2f,
                4f,
                new ItemStack(GalaxyItems.circuitBoard, 1),
                90f,
                Color.valueOf("7ef5a2")
            );
            // Tier 1: 10nm -> Microchip (campaign-locked via GalaxyRecipes.litho10nm)
            addTier(
                "10nm",
                with(GalaxyItems.wafer, 3, GalaxyItems.tin, 2),
                0.3f,
                7f,
                new ItemStack(GalaxyItems.microchip, 1),
                120f,
                Color.valueOf("6ed8ff")
            );
            // Tier 2: 1nm -> High-End Processor (campaign-locked via GalaxyRecipes.litho1nm)
            addTier(
                "1nm",
                with(GalaxyItems.wafer, 4, GalaxyItems.tin, 3),
                0.4f,
                12f,
                new ItemStack(GalaxyItems.highEndProcessor, 1),
                150f,
                Color.valueOf("d28cff")
            );
            // Optional build material: Polyethylene Insulation Plate enables all-day operation (>30°C)
            addThermalInsulationMaterial(
                GalaxyItems.polyethyleneInsulationPlate,
                20,
                "galaxy.opt.polyethylene-insulation.desc"
            );
        }};

        alloyRecombiner = new GenericCrafter("alloy-recombiner"){{
            requirements(Category.crafting, with(
                Items.silicon, 30,
                GalaxyItems.steelPlate, 20,
                GalaxyItems.wafer, 20,
                Items.thorium, 70
            ));
            health = 260;
            size = 3;
            itemCapacity = 20;
            craftTime = 70f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(4f);
            consumeItems(with(GalaxyItems.bronzePlate, 2, GalaxyItems.wafer, 1));
            outputItem = new ItemStack(Items.surgeAlloy, 3);
        }};

        batteryManufacturer = new GenericCrafter("battery-manufacturer"){{
            requirements(Category.crafting, with(
                Items.lead, 25,
                GalaxyItems.steel, 25,
                Items.graphite, 25,
                Items.silicon, 30,
                GalaxyItems.steelPlate, 25
            ));
            health = 310;
            size = 2;
            itemCapacity = 12;
            craftTime = 60f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(3f);
            consumeItems(with(Items.silicon, 2, GalaxyItems.wafer, 2, GalaxyItems.tinPlate, 1));
            outputItem = new ItemStack(GalaxyItems.siliconBatteryEmpty, 1);
        }};

        smallBatteryCharger = new GenericCrafter("small-battery-charger"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.silicon, 40,
                GalaxyItems.wafer, 25
            ));
            health = 300;
            size = 2;
            craftTime = 1200f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(15f);
            consumeItem(GalaxyItems.siliconBatteryEmpty, 1);
            outputItem = new ItemStack(GalaxyItems.siliconBattery, 1);
        }};

        steelCableFoundry = new GenericCrafter("steel-cable-foundry"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.lead, 20,
                Items.graphite, 25
            ));
            health = 300;
            size = 2;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumeItems(with(GalaxyItems.thread, 2, GalaxyItems.steel, 1));
            outputItem = new ItemStack(GalaxyItems.steelCable, 2);
        }};

        compositeFabricWeaver = new GenericCrafter("composite-fabric-weaver"){{
            requirements(Category.crafting, with(
                Items.metaglass, 40,
                Items.phaseFabric, 35,
                GalaxyItems.denseSteelPlate, 45,
                GalaxyItems.wafer, 10
            ));
            health = 600;
            size = 3;
            buildCostMultiplier = 0.75f;
            craftTime = 80f;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(6f);
            consumeItems(with(GalaxyItems.denseSteelPlate, 1, GalaxyItems.paper, 3, Items.phaseFabric, 1));
            outputItem = new ItemStack(GalaxyItems.compositeFabric, 2);
        }};

        catalyticRefinery = new GenericCrafter("catalytic-refinery"){{
            requirements(Category.crafting, with(
                Items.plastanium, 120,
                Items.metaglass, 100,
                Items.silicon, 110,
                GalaxyItems.denseSteelPlate, 90,
                GalaxyItems.bronzePlate, 80
            ));
            size = 5;
            health = 1400;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            itemCapacity = 30;
            liquidCapacity = 120f;
            craftTime = 60f;
            rotate = true;
            invertFlip = true;
            quickRotate = true;
            ignoreLiquidFullness = true;
            dumpExtraLiquid = true;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.09f;
            updateEffect = GalaxyFx.refineryExhaust;
            updateEffectChance = 0.22f;
            updateEffectSpread = 2.6f;
            craftEffect = GalaxyFx.refineryFlare;

            consumePower(8f);
            consumeLiquids(LiquidStack.with(Liquids.oil, 36f / 60f, Liquids.water, 24f / 60f));

            outputItem = new ItemStack(Items.coal, 2);
            outputLiquids = LiquidStack.with(GalaxyLiquids.ethylene, 24f / 60f, GalaxyLiquids.fuel, 30f / 60f);
            liquidOutputDirections = new int[]{0, 1, 2, 3};

            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawLiquidTile(Liquids.oil, 13.5f){{ alpha = 0.85f; }},
                new DrawLiquidTile(GalaxyLiquids.fuel, 13.5f){{ alpha = 0.72f; }},
                new DrawRegion("-rotator", -2.2f, true),
                new DrawBubbles(Color.valueOf("e5962c")){{
                    fill = true;
                    sides = 8;
                    recurrence = 2.6f;
                    spread = 4.4f;
                    radius = 1.65f;
                    amount = 18;
                    timeScl = 22f;
                }},
                new DrawBlock(){
                    @Override
                    public void draw(Building build){
                        float w = build.warmup();
                        if(w <= 0.01f) return;

                        // 1. 4 diagonal furnace fireboxes with asynchronous organic flame flicker
                        float[][] burners = {{-8.75f, 8.75f}, {8.75f, 8.75f}, {-8.75f, -8.75f}, {8.75f, -8.75f}};
                        float[] angles = {45f, -45f, -45f, 45f};
                        for(int i = 0; i < 4; i++){
                            float bx = build.x + burners[i][0];
                            float by = build.y + burners[i][1];
                            float phase = Time.time * 0.28f + i * 2.13f + build.id * 0.71f;
                            float flicker = 0.65f + 0.35f * Mathf.sin(phase) * Mathf.cos(phase * 0.63f + i);
                            float intensity = w * flicker;

                            Draw.color(Color.valueOf("d94e1f"), 0.78f * intensity);
                            Fill.rect(bx, by, 3.0f, 1.8f, angles[i]);
                            Draw.color(Color.valueOf("ffaa38"), 0.88f * intensity);
                            Fill.rect(bx, by, 2.0f * (0.8f + 0.2f * flicker), 1.1f, angles[i]);
                            Draw.color(Color.valueOf("fff0b0"), 0.75f * intensity);
                            Fill.circle(bx, by, 0.55f * intensity);
                        }

                        // 2. Functional cardinal sight-glass fluid indicators (adjacent sides 0/1 = Ethylene, 2/3 = Refined Fuel)
                        float ethLevel = build.liquids != null ? Mathf.clamp(build.liquids.get(GalaxyLiquids.ethylene) / build.block.liquidCapacity, 0.25f, 1f) : 0.5f;
                        float fuelLevel = build.liquids != null ? Mathf.clamp(build.liquids.get(GalaxyLiquids.fuel) / build.block.liquidCapacity, 0.25f, 1f) : 0.5f;

                        drawSightGlass(build.x, build.y, (0 + build.rotation) % 4, Color.valueOf("b8e868"), 0.72f * w * ethLevel);
                        drawSightGlass(build.x, build.y, (1 + build.rotation) % 4, Color.valueOf("b8e868"), 0.72f * w * ethLevel);
                        drawSightGlass(build.x, build.y, (2 + build.rotation) % 4, Color.valueOf("e5962c"), 0.78f * w * fuelLevel);
                        drawSightGlass(build.x, build.y, (3 + build.rotation) % 4, Color.valueOf("e5962c"), 0.78f * w * fuelLevel);
                        Draw.reset();
                    }

                    private void drawSightGlass(float cx, float cy, int dir, Color col, float alpha){
                        float ox = Geometry.d4x(dir) * 12.25f;
                        float oy = Geometry.d4y(dir) * 12.25f;
                        boolean horiz = (dir % 2 == 1);
                        float rw = horiz ? 3.8f : 2.1f;
                        float rh = horiz ? 2.1f : 3.8f;
                        Draw.color(col, alpha);
                        Fill.rect(cx + ox, cy + oy, rw, rh);
                    }

                    @Override
                    public void drawLight(Building build){
                        float w = build.warmup();
                        if(w <= 0.01f) return;
                        Drawf.light(build.x, build.y, 46f * w, Color.valueOf("ff9438"), 0.45f * w);
                    }
                },
                new DrawRegion("-top")
            );

            buildType = () -> new GenericCrafterBuild(){
                @Override
                public boolean shouldConsume(){
                    return enabled && (
                        items.get(Items.coal) < itemCapacity
                        || liquids.get(GalaxyLiquids.ethylene) < liquidCapacity - 0.001f
                        || liquids.get(GalaxyLiquids.fuel) < liquidCapacity - 0.001f
                    );
                }

                @Override
                public void craft(){
                    consume();

                    if(outputItems != null){
                        if(outputAccumulator == null || outputAccumulator.length != outputItems.length){
                            outputAccumulator = new float[outputItems.length];
                        }
                        for(int i = 0; i < outputItems.length; i++){
                            ItemStack output = outputItems[i];
                            outputAccumulator[i] += scaleOutput(output.amount);
                            int floored = arc.math.Mathf.floor(outputAccumulator[i]);
                            outputAccumulator[i] -= floored;

                            for(int j = 0; j < floored; j++){
                                if(!put(output.item) && items.get(output.item) < itemCapacity){
                                    items.add(output.item, 1);
                                }
                            }
                        }
                    }

                    if(wasVisible){
                        craftEffect.at(x, y);
                    }
                    progress %= 1f;
                }

                @Override
                public void dumpOutputs(){
                    if(outputItems != null && timer(timerDump, dumpTime / timeScale)){
                        for(ItemStack output : outputItems){
                            int amount = Math.max(1, Mathf.round(scaleOutput(output.amount)));
                            for(int i = 0; i < amount; i++){
                                if(!dump(output.item)) break;
                            }
                        }
                    }

                    dumpLiquid(GalaxyLiquids.ethylene, 2f, 0);
                    dumpLiquid(GalaxyLiquids.ethylene, 2f, 1);
                    dumpLiquid(GalaxyLiquids.fuel, 2f, 2);
                    dumpLiquid(GalaxyLiquids.fuel, 2f, 3);
                }
            };
        }

        @Override
        public void drawOverlay(float x, float y, int rotation){
            for(int dir = 0; dir < 4; dir++){
                Liquid out = dir < 2 ? GalaxyLiquids.ethylene : GalaxyLiquids.fuel;
                Draw.rect(
                    out.fullIcon,
                    x + Geometry.d4x(dir + rotation) * (size * mindustry.Vars.tilesize / 2f + 4f),
                    y + Geometry.d4y(dir + rotation) * (size * mindustry.Vars.tilesize / 2f + 4f),
                    8f, 8f
                );
            }
        }
        };

        // ============================================================
        // Coal Liquefaction Crucible (3x3 HeatCrafter)
        // Mass & energy conservation verified against ALL vanilla & mod recipes:
        //   Input:  4/s Coal (2 per 0.5s) + 6/s Hydrogen (1x vanilla Electrolyzer)
        //           + 12 Heat (via Copper Heat Pipe / heaters) + 180/s Power
        //   Output: 9/s Oil (4x crucibles = 36/s Oil = 1x Catalytic Refinery)
        //   Conservation checks:
        //     - vs Coal Centrifuge (3 Oil -> 1 Coal): 9/s Oil -> 3/s Coal < 4/s input (-25% net loss)
        //     - vs Catalytic Refinery (36/s Oil -> 2/s Coal): 16/s Coal in -> 2/s Coal back (-14/s net)
        //     - vs Electrolyzer + Electric Heater + Refinery + Fuel Gen:
        //         3040/s total power consumed > 2812.5/s fuel power generated (no power loop)
        // ============================================================
        coalLiquefactionCrucible = new HeatCrafter("coal-liquefaction-crucible"){{
            requirements(Category.crafting, with(
                Items.graphite, 65,
                Items.silicon, 70,
                Items.metaglass, 60,
                GalaxyItems.steelPlate, 55,
                GalaxyItems.bronzePlate, 40
            ));
            size = 3;
            health = 720;
            craftTime = 30f;
            itemCapacity = 24;
            liquidCapacity = 60f;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            heatRequirement = 12f;
            overheatScale = 0.5f;
            maxEfficiency = 2f;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.08f;
            craftEffect = Fx.coalSmeltsmoke;
            updateEffect = Fx.smeltsmoke;
            updateEffectChance = 0.08f;

            consumePower(3f);
            consumeItem(Items.coal, 2);
            consumeLiquid(Liquids.hydrogen, 6f / 60f);

            outputLiquid = new LiquidStack(Liquids.oil, 9f / 60f);

            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawLiquidTile(Liquids.hydrogen, 5.2f){{ alpha = 0.85f; }},
                new DrawLiquidRegion(Liquids.oil),
                new DrawDefault(),
                new DrawGlowRegion("-top"){{
                    color = Color.white;
                    alpha = 0.85f;
                    glowScale = 7f;
                    glowIntensity = 0.45f;
                }},
                new DrawHeatInput("-heat-input"),
                new DrawHeatRegion("-heat"){{
                    color = Color.valueOf("ff6e30");
                    pulse = 0.25f;
                    pulseScl = 10f;
                }}
            );
        }};

        // ============================================================
        // Taiyin Electrolyzer (3x3 GenericCrafter)
        // Reuses vanilla Erekir Electrolyzer visuals & mechanics with
        // Serpulo/Taiyin build materials; leaves vanilla Erekir block untouched.
        // ============================================================
        lunarElectrolyzer = new GenericCrafter("lunar-electrolyzer"){{
            requirements(Category.crafting, with(
                Items.graphite, 40,
                Items.silicon, 50,
                GalaxyItems.steelPlate, 50,
                GalaxyItems.bronzePlate, 35
            ));
            size = 3;
            health = 860;
            craftTime = 10f;
            itemCapacity = 0;
            liquidCapacity = 50f;
            hasItems = false;
            hasLiquids = true;
            hasPower = true;
            rotate = true;
            outputsLiquid = true;
            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.08f;

            consumePower(1f);
            consumeLiquid(Liquids.water, 10f / 60f);

            outputLiquids = LiquidStack.with(
                Liquids.ozone, 4f / 60f,
                Liquids.hydrogen, 6f / 60f
            );
            liquidOutputDirections = new int[]{1, 3};

            drawer = new DrawMulti(
                new DrawRegion(){
                    @Override
                    public void load(Block block){
                        region = Core.atlas.find("electrolyzer-bottom");
                    }
                },
                new DrawLiquidTile(Liquids.water, 2f),
                new DrawBubbles(Color.valueOf("7693e3")){{
                    sides = 10;
                    recurrence = 3f;
                    spread = 6f;
                    radius = 1.5f;
                    amount = 20;
                }},
                new DrawRegion(){
                    @Override
                    public void load(Block block){
                        region = Core.atlas.find("electrolyzer");
                    }
                },
                new DrawLiquidOutputs(){
                    @Override
                    public void load(Block block){
                        GenericCrafter gc = expectCrafter(block);
                        if(gc.outputLiquids == null) return;
                        liquidOutputRegions = new TextureRegion[2][gc.outputLiquids.length];
                        for(int i = 0; i < gc.outputLiquids.length; i++){
                            for(int side = 1; side <= 2; side++){
                                liquidOutputRegions[side - 1][i] = Core.atlas.find("electrolyzer-" + gc.outputLiquids[i].liquid.name + "-output" + side);
                            }
                        }
                    }
                },
                new DrawGlowRegion("-glow"){{
                    alpha = 0.7f;
                    color = Color.valueOf("c4bdf3");
                    glowIntensity = 0.3f;
                    glowScale = 6f;
                    layer = Layer.block + 1f;
                }
                    @Override
                    public void load(Block block){
                        region = Core.atlas.find("electrolyzer-glow");
                    }
                }
            );
        }
            @Override
            public void load(){
                super.load();
                region = Core.atlas.find("electrolyzer");
                fullIcon = Core.atlas.find("electrolyzer-full", region);
                uiIcon = Core.atlas.find("electrolyzer-ui", fullIcon);
            }

            @Override
            public TextureRegion[] icons(){
                TextureRegion main = Core.atlas.find("electrolyzer-full", Core.atlas.find("electrolyzer"));
                return new TextureRegion[]{main};
            }
        };

        // ============================================================
        // Taiyin Atmospheric Concentrator (3x3 PlanetaryAtmosphericConcentrator)
        // Collects gases according to active planet atmosphere (Taiyin vacuum -> none).
        // Leaves vanilla Erekir Blocks.atmosphericConcentrator completely untouched.
        // ============================================================
        lunarAtmosphericConcentrator = new PlanetaryAtmosphericConcentrator("lunar-atmospheric-concentrator"){{
            requirements(Category.crafting, with(
                Items.silicon, 150,
                Items.metaglass, 60,
                GalaxyItems.steelPlate, 80,
                GalaxyItems.aluminum, 60
            ));
            size = 3;
            health = 755;
            liquidCapacity = 60f;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.06f;

            consumePower(2f);
        }};

        // ============================================================
        // Energetic Fuel Blender (3x3 HeatMultiRecipeCrafter)
        // Currently holds 1 starter recipe (reserved for future energetic fuels):
        //   2 Aluminum / 1.0s + 18/s Refined Fuel + 8 Heat -> 18/s Thermite Fuel
        // Center chamber & all 4 corner angled glass windows share the same
        // live working-state liquid & pulse layer underneath the main shell.
        // ============================================================
        energeticFuelBlender = new HeatMultiRecipeCrafter("energetic-fuel-blender"){{
            requirements(Category.crafting, with(
                Items.metaglass, 65,
                Items.silicon, 60,
                Items.titanium, 70,
                GalaxyItems.steelPlate, 55,
                GalaxyItems.bronzePlate, 45
            ));
            size = 3;
            health = 700;
            itemCapacity = 24;
            liquidCapacity = 80f;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            heatRequirement = 8f;
            overheatScale = 0.5f;
            maxEfficiency = 2f;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.08f;
            craftEffect = Fx.none;
            updateEffect = Fx.smeltsmoke;
            updateEffectChance = 0.06f;

            consumePower(4f);
            // Recipe 0: 2 Aluminum (2/s) + 18/s Refined Fuel -> 18/s Thermite Fuel (1.0s)
            addRecipe(
                with(GalaxyItems.aluminum, 2),
                LiquidStack.with(GalaxyLiquids.fuel, 18f / 60f),
                new LiquidStack(GalaxyLiquids.thermiteFuel, 18f / 60f),
                60f
            );

            drawer = new DrawMulti(new DrawBlock(){
                TextureRegion bottom, rotator, main, heat;
                final Color brightTint = Color.valueOf("fff0c2");

                @Override
                public void load(Block block){
                    bottom = Core.atlas.find(block.name + "-bottom");
                    rotator = Core.atlas.find(block.name + "-rotator");
                    main = Core.atlas.find(block.name);
                    heat = Core.atlas.find(block.name + "-heat");
                }

                @Override
                public TextureRegion[] icons(Block block){
                    return new TextureRegion[]{bottom, rotator, main};
                }

                @Override
                public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
                    float px = plan.drawx(), py = plan.drawy();
                    if(bottom != null && bottom.found()) Draw.rect(bottom, px, py);
                    if(rotator != null && rotator.found()) Draw.rect(rotator, px, py);
                    if(main != null && main.found()) Draw.rect(main, px, py);
                }

                @Override
                public void draw(Building build){
                    float bx = build.x, by = build.y;
                    if(bottom != null && bottom.found()) Draw.rect(bottom, bx, by);

                    // 1. Submerged dark-steel impeller rotates ON the chamber floor, underneath the liquid & glass dome
                    if(rotator != null && rotator.found()){
                        Draw.rect(rotator, bx, by, build.totalProgress() * 3.8f);
                    }

                    // Resolve active recipe output liquid (defaults to Thermite Fuel)
                    Liquid outLiq = GalaxyLiquids.thermiteFuel;
                    if(build instanceof MultiRecipeCrafter.MultiRecipeCrafterBuild mb){
                        MultiRecipeCrafter.Recipe r = mb.currentRecipe();
                        if(r.liquidOutputs.length > 0 && r.liquidOutputs[0].liquid != null){
                            outLiq = r.liquidOutputs[0].liquid;
                        }
                    }

                    float w = Mathf.clamp(build.warmup(), 0f, 1f);
                    float fill = build.liquids != null ? Mathf.clamp(build.liquids.get(outLiq) / build.block.liquidCapacity, 0f, 1f) : 0f;
                    float inFill = build.liquids != null ? Mathf.clamp(build.liquids.get(GalaxyLiquids.fuel) / build.block.liquidCapacity, 0f, 1f) : 0f;
                    float visualFill = Math.max(fill, Math.max(inFill * 0.45f, w * 0.85f));
                    float pulse = 0.5f + 0.5f * Mathf.sin(Time.time * 0.14f + build.id * 1.7f);

                    // 2. Semi-transparent liquid & working-state pulse layer drawn OVER the rotator (submerging it)
                    //    while spanning BOTH center circle and all 4 corner glass windows simultaneously
                    if(visualFill > 0.01f){
                        mindustry.world.blocks.liquid.LiquidBlock.drawTiledFrames(
                            size, bx, by, 2.0f, outLiq, visualFill * (0.24f + 0.38f * w)
                        );
                    }
                    if(w > 0.01f){
                        float span = size * mindustry.Vars.tilesize - 4.0f;
                        Tmp.c1.set(outLiq.color).lerp(brightTint, 0.22f + 0.14f * pulse);
                        Draw.color(Tmp.c1, w * (0.20f + 0.10f * pulse));
                        Fill.rect(bx, by, span, span);

                        // Subtle additive energetic glow inside center and all 4 corner glass windows simultaneously
                        Draw.blend(Blending.additive);
                        Draw.color(Tmp.c1, w * (0.16f + 0.09f * pulse));
                        Fill.rect(bx, by, span, span);
                        Draw.blend();
                        Draw.color();
                    }

                    // 3. Main 96x96 hull with 2px inner window shadow + translucent glass glaze & specular glare on top
                    if(main != null && main.found()){
                        Draw.rect(main, bx, by);
                    }

                    // 4. Top additive energetic halo across center ring, manifolds, and all 4 corner glass frames
                    float heatFrac = (build instanceof HeatMultiRecipeCrafter.HeatMultiRecipeCrafterBuild hb && hb.heatRequirement() > 0f)
                        ? Mathf.clamp(hb.heat / hb.heatRequirement(), 0f, 1f) : 0f;
                    float glowStrength = Math.max(w, heatFrac * 0.65f);
                    if(glowStrength > 0.01f && heat != null && heat.found()){
                        Draw.z(Layer.blockAdditive);
                        Draw.blend(Blending.additive);
                        Tmp.c1.set(outLiq.color).lerp(brightTint, 0.25f * pulse);
                        Draw.color(Tmp.c1, glowStrength * (0.68f + 0.18f * pulse));
                        Draw.rect(heat, bx, by);
                        Draw.blend();
                        Draw.color();
                        Drawf.light(bx, by, 28f * glowStrength, outLiq.color, 0.55f * glowStrength);
                        Draw.z(Layer.block);
                    }
                }
            }, new DrawHeatInput("-heat-input"));
        }};

        polymerCompressor = new MultiRecipeCrafter("polymer-compressor"){{
            requirements(Category.crafting, with(
                Items.silicon, 80,
                Items.titanium, 90,
                Items.metaglass, 60,
                GalaxyItems.steelPlate, 50,
                GalaxyItems.bronzePlate, 40
            ));
            size = 3;
            health = 720;
            itemCapacity = 24;
            liquidCapacity = 60f;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.06f;
            updateEffect = GalaxyFx.polymerHiss;
            updateEffectChance = 0.10f;
            updateEffectSpread = 1.0f;
            craftEffect = GalaxyFx.polymerCompress;

            consumePower(4.5f);
            // Recipe 0: Ethylene (12/s) + 2 Iron -> 2 Plastanium / 1.0s
            addRecipe(with(GalaxyItems.iron, 2), LiquidStack.with(GalaxyLiquids.ethylene, 12f / 60f), new ItemStack(Items.plastanium, 2), 60f);
            // Recipe 1: Ethylene (12/s) + Water (12/s) -> 2 Plastic / 1.0s
            addRecipe(ItemStack.empty, LiquidStack.with(GalaxyLiquids.ethylene, 12f / 60f, Liquids.water, 12f / 60f), new ItemStack(GalaxyItems.plastic, 2), 60f);
            // Recipe 2: Ethylene (12/s) + 2 Coal + 2 Aluminum -> 2 Polyethylene Insulation Plate / 1.5s
            addRecipe(with(Items.coal, 2, GalaxyItems.aluminum, 2), LiquidStack.with(GalaxyLiquids.ethylene, 12f / 60f), new ItemStack(GalaxyItems.polyethyleneInsulationPlate, 2), 90f);

            drawer = new DrawBlock(){
                TextureRegion full, base, pistonN, pistonS, pistonE, pistonW;

                @Override
                public void load(Block block){
                    full = Core.atlas.find(block.name);
                    base = Core.atlas.find(block.name + "-base");
                    pistonN = Core.atlas.find(block.name + "-piston-n");
                    pistonS = Core.atlas.find(block.name + "-piston-s");
                    pistonE = Core.atlas.find(block.name + "-piston-e");
                    pistonW = Core.atlas.find(block.name + "-piston-w");
                }

                @Override
                public TextureRegion[] icons(Block block){
                    return new TextureRegion[]{full};
                }

                @Override
                public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
                    Draw.rect(full, plan.drawx(), plan.drawy());
                }

                @Override
                public void draw(Building build){
                    Draw.rect(base, build.x, build.y);

                    float p = build.progress();
                    float w = build.warmup();
                    float disp;
                    if(p < 0.65f){
                        disp = 0.75f * Interp.sineOut.apply(p / 0.65f) * w;
                    }else if(p < 0.86f){
                        disp = Mathf.lerp(0.75f, -1.25f, Interp.pow3In.apply((p - 0.65f) / 0.21f)) * w;
                    }else if(p < 0.94f){
                        disp = -1.25f * w;
                    }else{
                        disp = Mathf.lerp(-1.25f, 0f, (p - 0.94f) / 0.06f) * w;
                    }

                    // Recessed hydraulic drive shafts behind displaced chevron pistons
                    if(Math.abs(disp) > 0.02f){
                        Draw.color(Color.valueOf("4a4b53"));
                        Fill.rect(build.x, build.y + 8.0f + disp * 0.5f, 1.5f, 2.5f + Math.abs(disp));
                        Fill.rect(build.x, build.y - 8.0f - disp * 0.5f, 1.5f, 2.5f + Math.abs(disp));
                        Fill.rect(build.x + 8.0f + disp * 0.5f, build.y, 2.5f + Math.abs(disp), 1.5f);
                        Fill.rect(build.x - 8.0f - disp * 0.5f, build.y, 2.5f + Math.abs(disp), 1.5f);
                        Draw.color();
                    }

                    Draw.rect(pistonN, build.x, build.y + disp);
                    Draw.rect(pistonS, build.x, build.y - disp);
                    Draw.rect(pistonE, build.x + disp, build.y);
                    Draw.rect(pistonW, build.x - disp, build.y);

                    if(w > 0.01f){
                        int idx = build instanceof MultiRecipeCrafterBuild mb ? mb.recipeIndex : 0;
                        Color tint = idx == 0 ? Color.valueOf("c5f06a") : idx == 1 ? Color.valueOf("dcf5ed") : Color.valueOf("ced8e2");
                        float pulse = p >= 0.65f ? Mathf.clamp((p - 0.65f) / 0.25f) : (0.18f + 0.22f * (p / 0.65f));
                        Draw.blend(Blending.additive);
                        Draw.color(tint, (0.20f + 0.45f * pulse) * w);
                        Fill.poly(build.x, build.y, 8, 2.2f + 0.6f * pulse, 22.5f);
                        Draw.blend();
                        Draw.reset();
                    }
                }

                @Override
                public void drawLight(Building build){
                    float w = build.warmup();
                    if(w <= 0.01f) return;
                    int idx = build instanceof MultiRecipeCrafterBuild mb ? mb.recipeIndex : 0;
                    Color tint = idx == 0 ? Color.valueOf("c5f06a") : idx == 1 ? Color.valueOf("dcf5ed") : Color.valueOf("ced8e2");
                    float pulse = build.progress() >= 0.65f ? 1f : 0.45f;
                    Drawf.light(build.x, build.y, 28f * w, tint, 0.35f * w * pulse);
                }
            };
        }};

        biochemicalPlant = new MultiRecipeCrafter("biochemical-plant"){{
            requirements(Category.crafting, with(
                Items.metaglass, 40,
                Items.silicon, 50,
                GalaxyItems.steelPlate, 40,
                GalaxyItems.aluminum, 35,
                GalaxyItems.tin, 25
            ));
            size = 2;
            health = 480;
            itemCapacity = 20;
            liquidCapacity = 50f;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            ambientSound = Sounds.loopBio;
            ambientSoundVolume = 0.08f;
            updateEffect = GalaxyFx.bioCultureBubble;
            updateEffectChance = 0.14f;
            updateEffectSpread = 1.6f;
            craftEffect = GalaxyFx.bioCultureHarvest;

            consumePower(3.5f);
            // Recipe 0: Ethylene (24/s) + 2 Spore Pod -> 1 Bio-Gel / 6.0s
            addRecipe(with(Items.sporePod, 2), LiquidStack.with(GalaxyLiquids.ethylene, 24f / 60f), new ItemStack(GalaxyItems.bioGel, 1), 360f);
            // Recipe 1: 3 Spore Pod -> 2 Thread / 1.0s
            addRecipe(with(Items.sporePod, 3), new ItemStack(GalaxyItems.thread, 2), 60f);
            // Recipe 2: 2 Spore Pod + Water (15/s) -> 2 Paper / 1.33s
            addRecipe(with(Items.sporePod, 2), LiquidStack.with(Liquids.water, 0.25f), new ItemStack(GalaxyItems.paper, 2), 80f);

            drawer = new DrawBlock(){
                final Color[] matrixDark = {
                    Color.valueOf("34805a"),
                    Color.valueOf("5a6e68"),
                    Color.valueOf("4c7e8c")
                };
                final Color[] matrixBright = {
                    Color.valueOf("68dc86"),
                    Color.valueOf("cfe6de"),
                    Color.valueOf("c8eef7")
                };
                final Color sporeDark = Color.valueOf("5a3ca8");
                final Color sporeBright = Color.valueOf("8a66e4");
                TextureRegion full, bottom, top;

                @Override
                public void load(Block block){
                    full = Core.atlas.find(block.name);
                    bottom = Core.atlas.find(block.name + "-bottom");
                    top = Core.atlas.find(block.name + "-top");
                }

                @Override
                public TextureRegion[] icons(Block block){
                    return new TextureRegion[]{full};
                }

                @Override
                public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
                    Draw.rect(full, plan.drawx(), plan.drawy());
                }

                @Override
                public void draw(Building build){
                    Draw.rect(bottom, build.x, build.y);

                    float w = build.warmup();
                    if(w > 0.01f){
                        int idx = build instanceof MultiRecipeCrafterBuild mb ? Mathf.clamp(mb.recipeIndex, 0, 2) : 0;
                        float bx = build.x;
                        float by = build.y;
                        float p = build.progress();
                        float breath = 0.5f + 0.5f * Mathf.sin(Time.time * 0.08f + build.id * 0.7f);

                        // Central diamond reaction matrix tinted by active biochemical recipe
                        Draw.color(matrixDark[idx], 0.88f * w);
                        Fill.square(bx, by, 3.0f, 45f);
                        Draw.color(matrixBright[idx], (0.52f + 0.36f * breath) * w);
                        Fill.square(bx, by, 2.2f + 0.45f * breath, 45f);

                        // 3 orbiting purple spore nuclei inside the diamond chamber
                        float swell = 0.78f + 0.35f * Mathf.clamp(p);
                        for(int i = 0; i < 3; i++){
                            float ang = Time.time * (1.25f + i * 0.35f) + i * 120f + build.id * 37f;
                            float rad = (0.7f + 0.45f * (i % 2)) * (0.8f + 0.2f * breath);
                            float nx = bx + Angles.trnsx(ang, rad);
                            float ny = by + Angles.trnsy(ang, rad);
                            float nr = (i == 0 ? 0.95f : 0.65f) * swell;

                            Draw.color(sporeDark, 0.90f * w);
                            Fill.circle(nx, ny, nr);
                            Draw.color(sporeBright, 0.95f * w);
                            Fill.circle(nx, ny, nr * 0.60f);
                        }

                        // 4 corner circular domes with staggered peristaltic nutrient pulses
                        float[][] corners = {{-5.375f, 5.375f}, {5.375f, 5.375f}, {-5.375f, -5.375f}, {5.375f, -5.375f}};
                        for(int i = 0; i < 4; i++){
                            float pulse = 0.5f + 0.5f * Mathf.sin(Time.time * 0.14f - i * 1.57f + build.id);
                            Draw.color(matrixBright[idx], (0.45f + 0.45f * pulse) * w);
                            Fill.circle(bx + corners[i][0], by + corners[i][1], 1.15f);
                            Draw.color(sporeBright, 0.50f * (1f - pulse) * w);
                            Fill.circle(bx + corners[i][0], by + corners[i][1], 0.55f);
                        }
                        Draw.reset();
                    }

                    Draw.rect(top, build.x, build.y);
                }

                @Override
                public void drawLight(Building build){
                    float w = build.warmup();
                    if(w <= 0.01f) return;
                    int idx = build instanceof MultiRecipeCrafterBuild mb ? Mathf.clamp(mb.recipeIndex, 0, 2) : 0;
                    Drawf.light(build.x, build.y, 26f * w, matrixBright[idx], 0.40f * w);
                }
            };
        }};

        ultimateInjector = new MultiRecipeCrafter("ultimate-injector"){{
            requirements(Category.crafting, with(
                Items.copper, 70,
                Items.lead, 60,
                Items.metaglass, 40,
                Items.phaseFabric, 35,
                GalaxyItems.denseSteelPlate, 50,
                GalaxyItems.wafer, 10,
                GalaxyItems.bronzePlate, 25
            ));
            health = 600;
            size = 5;
            itemCapacity = 80;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            liquidCapacity = 60f;
            buildCostMultiplier = 0.75f;
            drawer = DrawFrameSequence.synced("", 54, 0.20f, 0.05f);
            consumePower(30f);

            // Recipe 0 (default unlocked): 1 Dense Steel Plate + 5 Silicon Battery + 2 Composite Fabric
            //   + 24/s Psionic Fluid -> 1 Psionic Module / 3.5s
            addRecipe(
                with(
                    GalaxyItems.denseSteelPlate, 1,
                    GalaxyItems.siliconBattery, 5,
                    GalaxyItems.compositeFabric, 2
                ),
                LiquidStack.with(GalaxyLiquids.psionicFluid, 24f / 60f),
                new ItemStack(GalaxyItems.psionicModule, 1),
                210f
            );
            // Recipe 1 (campaign-locked until capturing Psionic Abyss via GalaxyRecipes.injectorResonantCrystal):
            //   6 Moon Sand + 2 Microchip + 18/s Psionic Fluid -> 4 Resonant Crystal / 2.0s (2.0/s)
            addRecipe(
                with(
                    GalaxyItems.moonSand, 6,
                    GalaxyItems.microchip, 2
                ),
                LiquidStack.with(GalaxyLiquids.psionicFluid, 18f / 60f),
                new ItemStack(GalaxyItems.resonantCrystal, 4),
                120f
            );
        }};

        // ============================================================
        // Defense Walls
        // ============================================================
        steelWall = new Wall("steel-wall"){{
            requirements(Category.defense, with(
                GalaxyItems.steelPlate, 36,
                GalaxyItems.steel, 54,
                Items.titanium, 24,
                Items.thorium, 56
            ));
            health = 4300;
            size = 2;
        }};

        adaptiveArmorWall = new AdaptiveArmorWall("adaptive-armor-wall"){{
            requirements(Category.defense, with(
                GalaxyItems.denseSteelPlate, 28,
                GalaxyItems.compositeFabric, 24,
                GalaxyItems.circuitBoard, 16,
                Items.phaseFabric, 16
            ));
            health = 6500;
            size = 3;
            minReduction = 0.10f;
            maxReduction = 0.75f;
            windowTicks = 180f;
            maxHitsInWindow = 32;
            minPsionicUse = 0.01f;
            maxPsionicUse = 0.10f;
            shieldRadius = 48f;
            shieldHealth = 900f;
            shieldHoldTicks = 300f;
            shieldCooldown = 480f;
            shieldPowerUse = 4.5f;
        }};

        largeHeavySteelWall = new Wall("large-heavy-steel-wall"){{
            requirements(Category.defense, with(
                Items.copper, 24,
                Items.titanium, 18,
                Items.thorium, 36,
                Items.surgeAlloy, 40,
                GalaxyItems.denseSteelPlate, 36,
                GalaxyItems.bronzePlate, 48,
                GalaxyItems.steelCable, 26,
                Items.metaglass, 15,
                GalaxyItems.steel, 18
            ));
            health = 8200;
            size = 2;
        }};

        lightningCounterWall = new LightningCounterWall("lightning-counter-wall"){{
            requirements(Category.defense, with(
                Items.thorium, 66,
                Items.surgeAlloy, 80,
                GalaxyItems.denseSteelPlate, 66,
                GalaxyItems.bronzePlate, 88,
                GalaxyItems.steelCable, 46,
                Items.metaglass, 25,
                GalaxyItems.steel, 28,
                GalaxyItems.compositeFabric, 55
            ));
            health = 8200;
            size = 3;
        }};

        psionicShieldWall = new PsionicShieldWall("psionic-shield-wall"){{
            requirements(Category.defense, with(
                GalaxyItems.siliconBattery, 22,
                GalaxyItems.psionicModule, 44,
                GalaxyItems.compositeFabric, 55
            ));
            health = 5400;
            size = 3;
            shieldRadius = 64f;
            shieldHealth = 2400f;
            shieldRegen = 2f;
            brokenCooldown = 600f;
            chargeThreshold = 900f;
            waveRadius = 120f;
            waveDamage = 180f;
            waveDissonanceTicks = 300f;
            overloadWaveRadius = 144f;
            overloadBaseDamage = 220f;
            overloadChargeDamage = 240f;
            overloadDissonanceTicks = 420f;
        }};

        // ============================================================
        // Storage, Cores, Projectors & Special Blocks
        // ============================================================
        heavySteelVault = new StorageBlock("heavy-steel-vault"){{
            requirements(Category.effect, with(
                GalaxyItems.steel, 60,
                GalaxyItems.wafer, 60,
                GalaxyItems.denseSteelPlate, 40
            ));
            size = 4;
            health = 3250;
            itemCapacity = 1800;
        }};

        // Temporarily removed: itemSharingVault (sprite assets preserved)

        heavySteelCore = new CoreBlock("heavy-steel-core"){
            {
                requirements(Category.effect, with(
                    GalaxyItems.denseSteelPlate, 120,
                    Items.graphite, 150,
                    Items.plastanium, 110,
                    Items.silicon, 80,
                    Items.surgeAlloy, 140,
                    GalaxyItems.bronzePlate, 120,
                    GalaxyItems.wafer, 70
                ));
                size = 4;
                health = 8000;
                itemCapacity = 18000;
                unitType = GalaxyUnits.heavySteelMech;
                unitCapModifier = 16;
            }

            @Override
            public void onUnlock(){
                super.onUnlock();
                if(unitType != null){
                    unitType.unlock();
                }
            }
        };

        advancedMendProjector = new MendProjector("advanced-mend-projector"){{
            requirements(Category.effect, with(
                Items.silicon, 70,
                Items.titanium, 30,
                Items.thorium, 25,
                GalaxyItems.denseSteelPlate, 30,
                GalaxyItems.steelCable, 25
            ));
            health = 600;
            size = 2;
            baseColor = Color.valueOf("698b69");
            phaseBoost = 25f;
            reload = 220f;
            range = 100f;
            healPercent = 20f;
            phaseRangeBoost = 40f;
            useTime = 540f;
            buildCostMultiplier = 0.75f;
            consumePower(4.5f);
            consumeItem(GalaxyItems.wafer).boost();
        }};

        advancedForceProjector = new ForceProjector("advanced-force-projector"){{
            requirements(Category.effect, with(
                Items.silicon, 60,
                Items.metaglass, 45,
                GalaxyItems.wafer, 60,
                GalaxyItems.denseSteelPlate, 40,
                GalaxyItems.bronzePlate, 45,
                GalaxyItems.steelCable, 60
            ));
            size = 3;
            health = 1500;
            phaseUseTime = 400f;
            phaseRadiusBoost = 65f;
            radius = 160f;
            shieldHealth = 6000f;
            cooldownNormal = 0.8f;
            cooldownBrokenBase = 0.42f;
            consumePower(6.9f);
            consumeItem(GalaxyItems.wafer).boost();
        }};

        // Temporarily removed: advancedOverdriveProjector (sprite assets preserved)

        changelogDatabase = new ChangelogBlock("changelog-database"){{
            requirements(Category.effect, with(Items.copper, 1));
            health = 450;
            size = 2;
            alwaysUnlocked = true;
        }};

        psionicWallUpgrader = new PsionicWallUpgrader("psionic-wall-upgrader"){{
            requirements(Category.effect, with(
                GalaxyItems.psionicModule, 25,
                GalaxyItems.resonantCrystal, 20,
                GalaxyItems.compositeFabric, 40
            ));
            health = 450;
            size = 2;
            boostRange = 128f;
        }};

        // ============================================================
        // Unit Factories (adapted from v5 UnitFactory & MechPad)
        // ============================================================
        droneFactory = new UnitFactory("drone-factory"){{
            requirements(Category.units, with(
                Items.graphite, 30,
                GalaxyItems.wafer, 20,
                GalaxyItems.steelPlate, 45,
                GalaxyItems.bronzePlate, 40
            ));
            health = 700;
            size = 3;
            consumePower(8.5f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.laserDrone, 60f * 25f, with(
                    GalaxyItems.wafer, 10,
                    GalaxyItems.siliconBattery, 5
                ))
            );
        }};

        // T1 -> T5 unit upgrade chain via vanilla reconstructors with dynamic per-unit recipes
        registerDynamicUpgrade((Reconstructor)Blocks.additiveReconstructor,
            GalaxyUnits.laserDrone, GalaxyUnits.artilleryAirship,
            with(
                GalaxyItems.steelPlate, 20,
                GalaxyItems.wafer, 10,
                Items.blastCompound, 15
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.multiplicativeReconstructor,
            GalaxyUnits.artilleryAirship, GalaxyUnits.spreader,
            with(
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.wafer, 25,
                GalaxyItems.siliconBattery, 10
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.exponentialReconstructor,
            GalaxyUnits.spreader, GalaxyUnits.striker,
            with(
                GalaxyItems.denseSteelPlate, 80,
                GalaxyItems.wafer, 50,
                GalaxyItems.compositeFabric, 35,
                GalaxyItems.psionicModule, 15
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.tetrativeReconstructor,
            GalaxyUnits.striker, GalaxyUnits.eradicator,
            with(
                GalaxyItems.denseSteelPlate, 160,
                GalaxyItems.wafer, 100,
                GalaxyItems.compositeFabric, 80,
                GalaxyItems.psionicModule, 40,
                GalaxyItems.siliconBattery, 40
            ));

        // Psionic reinforced vanilla ground mech line (Moon / Taiyin)
        UnitFactory groundFactory = (UnitFactory)Blocks.groundFactory;
        groundFactory.liquidCapacity = Math.max(groundFactory.liquidCapacity, 60f);
        groundFactory.consume(new UnitPlanConsumeLiquid(GalaxyUnits.psionicDagger, GalaxyLiquids.psionicFluid, 0.1f));
        groundFactory.plans.add(
            new UnitFactory.UnitPlan(GalaxyUnits.psionicDagger, 60f * 20f, with(
                Items.silicon, 15,
                GalaxyItems.steelPlate, 10
            )),
            new UnitFactory.UnitPlan(GalaxyUnits.magnetoHowl, 60f * 35f, with(
                Items.silicon, 60,
                GalaxyItems.steelPlate, 45,
                GalaxyItems.bronzePlate, 30,
                GalaxyItems.wafer, 20
            ))
        );

        registerDynamicUpgrade((Reconstructor)Blocks.multiplicativeReconstructor,
            GalaxyUnits.psionicDagger, GalaxyUnits.psionicFortress,
            with(
                Items.silicon, 140,
                Items.titanium, 90,
                GalaxyItems.denseSteelPlate, 45,
                GalaxyItems.psionicModule, 3
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.tetrativeReconstructor,
            GalaxyUnits.psionicFortress, GalaxyUnits.psionicReign,
            with(
                Items.silicon, 900,
                Items.plastanium, 600,
                Items.surgeAlloy, 450,
                GalaxyItems.denseSteelPlate, 180,
                GalaxyItems.psionicModule, 120
            ));

        taianerPad = new UnitFactory("taianer-pad"){{
            requirements(Category.units, with(
                GalaxyItems.bronzePlate, 50,
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.wafer, 20,
                GalaxyItems.steelCable, 30
            ));
            health = 680;
            size = 3;
            consumePower(3f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.taianerMech, 60f * 15f, with(
                    GalaxyItems.steelPlate, 25,
                    GalaxyItems.wafer, 15,
                    Items.silicon, 30
                ))
            );
        }};

        praskoPad = new UnitFactory("prasko-pad"){{
            requirements(Category.units, with(
                GalaxyItems.bronzePlate, 50,
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.wafer, 20,
                GalaxyItems.compositeFabric, 25
            ));
            health = 680;
            size = 3;
            consumePower(3f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.praskoAirship, 60f * 15f, with(
                    GalaxyItems.steelPlate, 25,
                    GalaxyItems.wafer, 15,
                    GalaxyItems.compositeFabric, 10
                ))
            );
        }};

        // ============================================================
        // Lunar ISRU Processing — Ilmenite Reduction Furnace (3x3)
        // Reduces Lunar Ilmenite (FeTiO3) into Titanium, Iron, and Water.
        // Continues operating even if any individual output (Ti, Fe, or Water) is full!
        // Optional Hydrogen boost (+120% speed) models real FeTiO3 + H2 reduction.
        // ============================================================
        ilmeniteReducer = new GenericCrafter("ilmenite-reducer"){{
            requirements(Category.crafting, with(
                Items.silicon, 60,
                Items.metaglass, 40,
                GalaxyItems.steelPlate, 45
            ));
            size = 3;
            health = 680;
            craftTime = 75f;
            itemCapacity = 20;
            liquidCapacity = 60f;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            ignoreLiquidFullness = true;
            dumpExtraLiquid = true;
            outputItems = with(
                Items.titanium, 1,
                GalaxyItems.iron, 1
            );
            outputLiquid = new LiquidStack(Liquids.water, 0.25f);
            craftEffect = Fx.steam;
            updateEffect = Fx.pulverizeSmall;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.08f;

            consumePower(2.8f);
            consumeItem(GalaxyItems.ilmenite, 2);
            consumeLiquid(Liquids.hydrogen, 6f / 60f).boost();

            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawLiquidTile(Liquids.water, 7f),
                new DrawRegion("-rotator", 2.8f, true),
                new DrawDefault(),
                new DrawGlowRegion("-glow"){{
                    color = Color.white;
                    alpha = 0.90f;
                    glowScale = 8f;
                    glowIntensity = 0.55f;
                }}
            );

            buildType = () -> new GenericCrafterBuild(){
                @Override
                public boolean acceptLiquid(Building source, Liquid liquid){
                    return liquid == Liquids.hydrogen && liquids.get(Liquids.hydrogen) < liquidCapacity;
                }

                @Override
                public float efficiencyScale(){
                    return 1f + optionalEfficiency * 1.2f;
                }

                @Override
                public boolean shouldConsume(){
                    // Never stall when any single output (Titanium, Iron, or Water) is full
                    return enabled;
                }

                @Override
                public void craft(){
                    consume();

                    if(outputItems != null){
                        if(outputAccumulator == null || outputAccumulator.length != outputItems.length){
                            outputAccumulator = new float[outputItems.length];
                        }
                        for(int i = 0; i < outputItems.length; i++){
                            ItemStack output = outputItems[i];
                            outputAccumulator[i] += scaleOutput(output.amount);
                            int floored = arc.math.Mathf.floor(outputAccumulator[i]);
                            outputAccumulator[i] -= floored;

                            for(int j = 0; j < floored; j++){
                                // Try outputting directly to adjacent belt/storage; store only if below capacity
                                if(!put(output.item) && items.get(output.item) < itemCapacity){
                                    items.add(output.item, 1);
                                }
                            }
                        }
                    }

                    if(wasVisible){
                        craftEffect.at(x, y);
                    }
                    progress %= 1f;
                }
            };
        }
        @Override
        public void setStats(){
            super.setStats();
            stats.add(Stat.boostEffect, 2.2f, StatUnit.timesSpeed);
        }
        };

        // ============================================================
        // Lunar ISRU Processing — Molten Regolith Electrolytic Smelter (3x3 HeatCrafter)
        // Extracts Silicon directly from Moon Sand via Molten Regolith Electrolysis (MRE)
        // requiring both 12 Heat (up to 200% overheat via Copper Heat Pipes / Power Heaters)
        // and high electrical power, with zero Coal or Slag byproduct (preventing Slag
        // separation into Copper/Lead on Taiyin). Lower throughput & higher energy cost
        // than imported-Coal Silicon Crucibles to reward interplanetary logistics
        // while preventing coal-less lunar bases from soft-locking.
        // ============================================================
        regolithSmelter = new HeatCrafter("regolith-smelter"){{
            requirements(Category.crafting, with(
                GalaxyItems.steelPlate, 45,
                Items.titanium, 40,
                GalaxyItems.aluminum, 35,
                Items.metaglass, 35,
                Items.silicon, 40
            ));
            size = 3;
            health = 740;
            craftTime = 120f;
            itemCapacity = 24;
            hasPower = true;
            hasItems = true;
            hasLiquids = false;
            heatRequirement = 12f;
            overheatScale = 0.5f;
            maxEfficiency = 2f;
            outputItem = new ItemStack(Items.silicon, 2);
            craftEffect = Fx.smeltsmoke;
            updateEffect = Fx.fireSmoke;
            updateEffectChance = 0.08f;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.09f;

            consumePower(7.5f);
            consumeItem(GalaxyItems.moonSand, 6);

            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawArcSmelt(){{
                    particleRad = 5.5f;
                }},
                new DrawDefault(),
                new DrawGlowRegion("-top"){{
                    color = Color.valueOf("ffb870");
                    alpha = 0.85f;
                    glowScale = 6f;
                    glowIntensity = 0.50f;
                }},
                new DrawHeatRegion("-heat"){{
                    color = Color.valueOf("ff6e30");
                    pulse = 0.25f;
                    pulseScl = 10f;
                }},
                new DrawHeatInput("-heat-input")
            );
        }};

        // Upgrade all vanilla sand-consuming recipes into dual-recipe crafters accepting both Sand and Moon Sand
        MultiSandConsume.patchVanillaSandRecipes();

        // Allow Bio-Gel to boost vanilla Cultivator efficiency by +240%
        CultivatorBioGelPatch.patch();
    }

    private static void registerDynamicUpgrade(Reconstructor rec, UnitType from, UnitType to, ItemStack[] customItems){
        rec.addUpgrade(from, to);

        DynamicReconstructorConsume existing = rec.findConsumer(c -> c instanceof DynamicReconstructorConsume);
        if(existing != null){
            existing.customRecipes.put(from, customItems);
            return;
        }

        ConsumeItems vanilla = rec.findConsumer(c -> c instanceof ConsumeItems);
        ItemStack[] defaults = vanilla != null ? vanilla.items : ItemStack.empty;
        rec.removeConsumers(c -> c instanceof ConsumeItems);

        ObjectMap<UnitType, ItemStack[]> map = new ObjectMap<>();
        map.put(from, customItems);
        rec.consume(new DynamicReconstructorConsume(defaults, map));
    }

    private static DrawBlock makeHeaterDrawer(float lightRadius){
        return new DrawMulti(
            new DrawDefault(),
            new DrawHeatOutput(){{
                heatColor = new Color(1f, 0.45f, 0.16f, 0.78f);
                heatPulse = 0.22f;
                heatPulseScl = 9f;
            }},
            new DrawBlock(){
                TextureRegion heat;
                final Color incandescent = Color.valueOf("ffd27d");
                final Color lightCol = Color.valueOf("ff8533");

                @Override
                public void load(Block block){
                    heat = Core.atlas.find(block.name + "-heat");
                }

                @Override
                public void draw(Building build){
                    if(heat == null || !heat.found()) return;
                    float frac = build instanceof HeatProducer.HeatProducerBuild hb ? Mathf.clamp(hb.heatFrac(), 0f, 1f) : 0f;
                    if(frac <= 0.01f) return;

                    float pulse = 0.86f + 0.14f * Mathf.absin(9f, 1f);
                    Draw.z(Layer.blockAdditive);
                    Draw.blend(Blending.additive);
                    Draw.color(incandescent, frac * 0.35f * pulse);
                    Draw.rect(heat, build.x, build.y, build.rotdeg());
                    Draw.blend();
                    Draw.color();
                    Draw.z(Layer.block);
                }

                @Override
                public void drawLight(Building build){
                    float frac = build instanceof HeatProducer.HeatProducerBuild hb ? Mathf.clamp(hb.heatFrac(), 0f, 1f) : 0f;
                    if(frac <= 0.01f) return;
                    Drawf.light(build.x, build.y, lightRadius * frac, lightCol, 0.5f * frac);
                }
            }
        );
    }
}
