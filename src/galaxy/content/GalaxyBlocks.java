package galaxy.content;

import arc.graphics.*;
import arc.struct.*;
import galaxy.world.blocks.campaign.*;
import galaxy.world.blocks.defense.*;
import galaxy.world.blocks.effect.*;
import galaxy.world.blocks.power.*;
import galaxy.world.consumers.*;
import galaxy.world.draw.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.environment.*;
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
        moonStoneWall,
        lunarBasaltWall,
        moonBoulder,
        oreIron,
        oreAluminum,
        oreTin,
        oreDiamond,
        oreIlmenite;

    // Production
    public static Block
        steelDrill,
        heavySteelDrill,
        psionicExtractor;

    // Distribution
    public static Block
        heavySteelConveyor,
        heavySteelBridge;

    // Power
    public static Block
        handGenerator,
        fuelGenerator,
        ultimateSolarPanel,
        psionicReactor,
        heavySteelBattery;

    // Crafters
    public static Block
        steelSmelter,
        steelCompressor,
        steelPlateCompressor,
        tinCompressor,
        bronzeFoundry,
        bronzeCompressor,
        ironRoller,
        bladeManufacturer,
        rotorAssembler,
        aluminumCanFactory,
        oxygenGenerator,
        primaryWaferSynthesizer,
        advancedWaferSynthesizer,
        alloyRecombiner,
        batteryManufacturer,
        smallBatteryCharger,
        webWeaver,
        steelCableFoundry,
        paperMill,
        compositeFabricWeaver,
        oilRefinery,
        ultimateInjector,
        ilmeniteReducer;

    // Defense
    public static Block
        steelWall,
        largeHeavySteelWall,
        lightningCounterWall,
        psionicShieldWall;

    // Effect, Storage, Cores & Special
    public static Block
        heavySteelVault,
        itemSharingVault,
        heavySteelCore,
        advancedMendProjector,
        advancedForceProjector,
        advancedOverdriveProjector,
        changelogDatabase,
        psionicWallUpgrader,
        interplanetaryLaunchPad,
        interplanetaryLandingPad;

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

        moonSandFloor = new Floor("moon-sand-floor", 4){{
            itemDrop = GalaxyItems.moonSand;
            playerUnmineable = false;
            attributes.set(Attribute.water, -0.99f);
            wall = moonStoneWall;
            decoration = moonBoulder;
            mapColor = Color.valueOf("babdc9");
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

        lunarIce = new Floor("lunar-ice", 4){{
            dragMultiplier = 0.45f;
            attributes.set(Attribute.water, 0.85f);
            wall = moonStoneWall;
            mapColor = Color.valueOf("b6cad8");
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
            mapColor = Color.valueOf("5b4496");
        }};

        oreIron = new OreBlock("ore-iron", GalaxyItems.iron){{
            variants = 1;
        }};

        oreAluminum = new OreBlock("ore-aluminum", GalaxyItems.aluminum){{
            variants = 2;
        }};

        oreTin = new OreBlock("ore-tin", GalaxyItems.tin){{
            variants = 4;
        }};

        oreDiamond = new OreBlock("ore-diamond", GalaxyItems.diamond){{
            variants = 3;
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
            drillTime = 200f;
            consumeLiquid(Liquids.water, 0.07f).boost();
        }};

        heavySteelDrill = new Drill("heavy-steel-drill"){{
            requirements(Category.production, with(
                GalaxyItems.compositeFabric, 30,
                GalaxyItems.denseSteelPlate, 45,
                Items.surgeAlloy, 70,
                GalaxyItems.ironRod, 20,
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

        psionicExtractor = new SolidPump("psionic-extractor"){{
            requirements(Category.production, with(
                GalaxyItems.denseSteelPlate, 36,
                GalaxyItems.steel, 54,
                GalaxyItems.primaryWafer, 24
            ));
            size = 2;
            health = 250;
            pumpAmount = 0.0666667f;
            result = GalaxyLiquids.psionicFluid;
            liquidCapacity = 30f;
            consumePower(2f);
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
                GalaxyItems.primaryWafer, 3
            ));
            range = 16;
            health = 130;
            speed = 74f;
            bufferCapacity = 20;
            unloadable = false;
            hasPower = true;
            consumePower(0.6f);
        }};

        // ============================================================
        // Power
        // ============================================================
        handGenerator = new HandGenerator("hand-generator"){{
            requirements(Category.power, with(
                Items.copper, 36,
                Items.lead, 54
            ));
            health = 150;
            size = 2;
        }};

        fuelGenerator = new ConsumeGenerator("fuel-generator"){{
            requirements(Category.power, with(
                GalaxyItems.denseSteelPlate, 70,
                Items.metaglass, 65,
                GalaxyItems.primaryWafer, 40,
                GalaxyItems.bronzePlate, 60,
                Items.silicon, 30
            ));
            size = 2;
            health = 320;
            hasLiquids = true;
            powerProduction = 15f;
            consumeLiquid(GalaxyLiquids.fuel, 0.16f);
            drawer = new DrawMulti(new DrawDefault(), new DrawLiquidRegion(GalaxyLiquids.fuel));
        }};

        ultimateSolarPanel = new SolarGenerator("ultimate-solar-panel"){{
            requirements(Category.power, with(
                Items.lead, 30,
                Items.silicon, 70,
                GalaxyItems.advancedWafer, 25,
                GalaxyItems.denseSteelPlate, 35
            ));
            health = 690;
            size = 4;
            powerProduction = 18f;
        }};

        psionicReactor = new ImpactReactor("psionic-reactor"){{
            requirements(Category.power, with(
                GalaxyItems.denseSteelPlate, 50,
                GalaxyItems.advancedWafer, 40,
                GalaxyItems.bronzePlate, 25,
                GalaxyItems.psionicModule, 45,
                GalaxyItems.ironRotor, 15,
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
                GalaxyItems.primaryWafer, 50
            ));
            health = 560;
            size = 3;
            consumePowerBuffered(600000f);
        }};

        // ============================================================
        // Crafters (22 factories)
        // ============================================================
        steelSmelter = new GenericCrafter("steel-smelter"){{
            requirements(Category.crafting, with(
                Items.copper, 40,
                Items.graphite, 20,
                Items.lead, 30,
                GalaxyItems.iron, 25
            ));
            health = 230;
            size = 2;
            itemCapacity = 10;
            craftTime = 60f;
            updateEffect = Fx.smeltsmoke;
            ambientSound = Sounds.loopSmelter;
            ambientSoundVolume = 0.07f;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(4f);
            consumeItem(GalaxyItems.iron, 2);
            outputItem = new ItemStack(GalaxyItems.steel, 2);
        }};

        steelCompressor = new GenericCrafter("steel-compressor"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.silicon, 40,
                Items.copper, 20
            ));
            health = 300;
            size = 2;
            itemCapacity = 80;
            craftTime = 120f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawFrameSequence("", 10, 9.2f);
            consumeItem(GalaxyItems.steel, 2);
            outputItem = new ItemStack(GalaxyItems.steelPlate, 1);
        }};

        steelPlateCompressor = new GenericCrafter("steel-plate-compressor"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.copper, 20,
                Items.titanium, 25,
                GalaxyItems.steelPlate, 20
            ));
            health = 300;
            size = 3;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumeItems(with(GalaxyItems.steelPlate, 2, Items.surgeAlloy, 1));
            outputItem = new ItemStack(GalaxyItems.denseSteelPlate, 2);
        }};

        tinCompressor = new GenericCrafter("tin-compressor"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                GalaxyItems.tin, 35,
                Items.titanium, 20
            ));
            health = 300;
            size = 2;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawRegion("-mid"),
                new DrawRegion("-top"),
                new DrawFrameSequence("-frame", 5, 5.2f)
            );
            consumeItem(GalaxyItems.tin, 2);
            outputItem = new ItemStack(GalaxyItems.tinPlate, 1);
        }};

        bronzeFoundry = new GenericCrafter("bronze-foundry"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.silicon, 40,
                GalaxyItems.steelPlate, 25
            ));
            health = 300;
            size = 2;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(3.5f);
            consumeItems(with(Items.copper, 3, GalaxyItems.tin, 1, Items.coal, 1));
            outputItem = new ItemStack(GalaxyItems.bronze, 4);
        }};

        bronzeCompressor = new GenericCrafter("bronze-compressor"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                GalaxyItems.aluminum, 25,
                GalaxyItems.steelPlate, 20
            ));
            health = 300;
            size = 3;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawRegion("-rotator", 3f, true),
                new DrawRegion("-top")
            );
            consumeItem(GalaxyItems.bronze, 2);
            outputItem = new ItemStack(GalaxyItems.bronzePlate, 1);
        }};

        ironRoller = new GenericCrafter("iron-roller"){{
            requirements(Category.crafting, with(
                GalaxyItems.iron, 35,
                GalaxyItems.steel, 10,
                Items.copper, 75,
                Items.titanium, 20
            ));
            health = 150;
            size = 2;
            itemCapacity = 12;
            craftTime = 65f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawRegion("-rotator", 3f, true),
                new DrawRegion("-top")
            );
            consumePower(5.4f);
            consumeItem(GalaxyItems.iron, 3);
            outputItem = new ItemStack(GalaxyItems.ironRod, 1);
        }};

        bladeManufacturer = new GenericCrafter("blade-manufacturer"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 40,
                GalaxyItems.iron, 25,
                Items.titanium, 20,
                Items.plastanium, 25
            ));
            health = 230;
            size = 2;
            itemCapacity = 15;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(4.5f);
            consumeItem(GalaxyItems.ironRod, 3);
            outputItem = new ItemStack(GalaxyItems.ironBlade, 1);
        }};

        rotorAssembler = new GenericCrafter("rotor-assembler"){{
            requirements(Category.crafting, with(
                GalaxyItems.steelPlate, 15,
                GalaxyItems.ironRod, 10,
                GalaxyItems.steel, 20
            ));
            health = 250;
            size = 3;
            itemCapacity = 12;
            craftTime = 90f;
            updateEffect = Fx.spawn;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(3f);
            consumeItems(with(GalaxyItems.ironBlade, 4, GalaxyItems.ironRod, 1));
            outputItem = new ItemStack(GalaxyItems.ironRotor, 1);
        }};

        aluminumCanFactory = new GenericCrafter("aluminum-can-factory"){{
            requirements(Category.crafting, with(
                Items.copper, 25,
                GalaxyItems.aluminum, 25,
                GalaxyItems.steel, 25,
                Items.graphite, 25
            ));
            health = 310;
            size = 2;
            itemCapacity = 12;
            craftTime = 60f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(3f);
            consumeItem(GalaxyItems.aluminum, 2);
            outputItem = new ItemStack(GalaxyItems.aluminumCan, 1);
        }};

        oxygenGenerator = new GenericCrafter("oxygen-generator"){{
            requirements(Category.crafting, with(
                Items.lead, 21,
                GalaxyItems.steelPlate, 15,
                GalaxyItems.aluminum, 20
            ));
            health = 310;
            size = 2;
            itemCapacity = 10;
            hasLiquids = true;
            craftTime = 75f;
            updateEffect = Fx.producesmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame(Color.valueOf("96cdcd")));
            consumePower(2.5f);
            consumeItem(GalaxyItems.aluminumCan, 1);
            consumeLiquid(Liquids.water, 0.25f);
            outputItem = new ItemStack(GalaxyItems.oxygenTank, 1);
        }};

        primaryWaferSynthesizer = new GenericCrafter("primary-wafer-synthesizer"){{
            requirements(Category.crafting, with(
                Items.silicon, 30,
                GalaxyItems.steel, 20,
                Items.copper, 25,
                Items.lead, 30
            ));
            health = 260;
            size = 2;
            itemCapacity = 10;
            craftTime = 120f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(1f);
            consumeItems(with(Items.silicon, 2, GalaxyItems.diamond, 1));
            outputItem = new ItemStack(GalaxyItems.primaryWafer, 1);
        }};

        advancedWaferSynthesizer = new GenericCrafter("advanced-wafer-synthesizer"){{
            requirements(Category.crafting, with(
                Items.silicon, 30,
                GalaxyItems.steel, 20,
                GalaxyItems.denseSteelPlate, 20,
                GalaxyItems.bronzePlate, 20
            ));
            health = 260;
            size = 2;
            itemCapacity = 10;
            craftTime = 90f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(2f);
            consumeItems(with(Items.silicon, 2, GalaxyItems.primaryWafer, 2, Items.thorium, 1));
            outputItem = new ItemStack(GalaxyItems.advancedWafer, 2);
        }};

        alloyRecombiner = new GenericCrafter("alloy-recombiner"){{
            requirements(Category.crafting, with(
                Items.silicon, 30,
                GalaxyItems.steelPlate, 20,
                GalaxyItems.primaryWafer, 20,
                Items.thorium, 70
            ));
            health = 260;
            size = 3;
            itemCapacity = 20;
            craftTime = 70f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumePower(4f);
            consumeItems(with(GalaxyItems.bronzePlate, 2, GalaxyItems.primaryWafer, 1));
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
            consumeItems(with(Items.silicon, 2, GalaxyItems.primaryWafer, 2, GalaxyItems.tinPlate, 1));
            outputItem = new ItemStack(GalaxyItems.siliconBatteryEmpty, 1);
        }};

        smallBatteryCharger = new GenericCrafter("small-battery-charger"){{
            requirements(Category.crafting, with(
                GalaxyItems.steel, 30,
                Items.silicon, 40,
                GalaxyItems.primaryWafer, 25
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

        webWeaver = new GenericCrafter("web-weaver"){{
            requirements(Category.crafting, with(
                Items.graphite, 40,
                Items.metaglass, 20,
                GalaxyItems.iron, 30
            ));
            health = 190;
            size = 2;
            itemCapacity = 15;
            craftTime = 60f;
            updateEffect = Fx.smeltsmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame());
            consumeItem(Items.sporePod, 3);
            outputItem = new ItemStack(GalaxyItems.thread, 2);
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

        paperMill = new GenericCrafter("paper-mill"){{
            requirements(Category.crafting, with(
                Items.lead, 20,
                GalaxyItems.steelPlate, 15,
                GalaxyItems.aluminum, 20,
                GalaxyItems.tin, 10
            ));
            health = 420;
            size = 2;
            itemCapacity = 15;
            hasLiquids = true;
            craftTime = 80f;
            updateEffect = Fx.producesmoke;
            drawer = new DrawMulti(new DrawDefault(), new DrawFlame(Color.white));
            consumePower(2f);
            consumeItem(Items.sporePod, 2);
            consumeLiquid(Liquids.water, 0.25f);
            outputItem = new ItemStack(GalaxyItems.paper, 2);
        }};

        compositeFabricWeaver = new GenericCrafter("composite-fabric-weaver"){{
            requirements(Category.crafting, with(
                Items.metaglass, 40,
                Items.phaseFabric, 35,
                GalaxyItems.denseSteelPlate, 45,
                GalaxyItems.advancedWafer, 10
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

        oilRefinery = new GenericCrafter("oil-refinery"){{
            requirements(Category.crafting, with(
                Items.copper, 30,
                Items.plastanium, 45,
                GalaxyItems.steelPlate, 60,
                GalaxyItems.tinPlate, 45
            ));
            size = 3;
            health = 450;
            hasLiquids = true;
            liquidCapacity = 60f;
            craftTime = 120f;
            drawer = new DrawMulti(
                new DrawRegion("-bottom"),
                new DrawRegion("-rotator", 3f, true),
                new DrawRegion("-top")
            );
            consumePower(3f);
            consumeLiquid(Liquids.oil, 0.17f);
            outputLiquid = new LiquidStack(GalaxyLiquids.fuel, 0.15f);
        }};

        ultimateInjector = new GenericCrafter("ultimate-injector"){{
            requirements(Category.crafting, with(
                Items.copper, 70,
                Items.lead, 60,
                Items.metaglass, 40,
                Items.phaseFabric, 35,
                GalaxyItems.denseSteelPlate, 50,
                GalaxyItems.advancedWafer, 10,
                GalaxyItems.bronzePlate, 25
            ));
            health = 600;
            size = 5;
            itemCapacity = 80;
            hasLiquids = true;
            liquidCapacity = 60f;
            buildCostMultiplier = 0.75f;
            craftTime = 210f;
            drawer = DrawFrameSequence.synced("", 54, 0.20f, 0.05f);
            consumePower(30f);
            consumeItems(with(
                GalaxyItems.denseSteelPlate, 1,
                GalaxyItems.siliconBattery, 5,
                GalaxyItems.compositeFabric, 2
            ));
            consumeLiquid(GalaxyLiquids.psionicFluid, 0.4f);
            outputItem = new ItemStack(GalaxyItems.psionicModule, 1);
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
            health = 4000;
            size = 3;
        }};

        // ============================================================
        // Storage, Cores, Projectors & Special Blocks
        // ============================================================
        heavySteelVault = new StorageBlock("heavy-steel-vault"){{
            requirements(Category.effect, with(
                GalaxyItems.steel, 60,
                GalaxyItems.advancedWafer, 60,
                GalaxyItems.denseSteelPlate, 40
            ));
            size = 4;
            health = 3250;
            itemCapacity = 1800;
        }};

        itemSharingVault = new CoreBlock("item-sharing-vault"){{
            requirements(Category.effect, with(
                Items.plastanium, 120,
                GalaxyItems.advancedWafer, 45,
                GalaxyItems.steelPlate, 90,
                GalaxyItems.aluminum, 60,
                GalaxyItems.tinPlate, 80
            ));
            size = 3;
            health = 2400;
            itemCapacity = 600;
            unitType = UnitTypes.alpha;
            unitCapModifier = 4;
            requiresCoreZone = false;
        }};

        heavySteelCore = new CoreBlock("heavy-steel-core"){{
            requirements(Category.effect, with(
                GalaxyItems.denseSteelPlate, 120,
                Items.graphite, 150,
                Items.plastanium, 110,
                Items.silicon, 80,
                Items.surgeAlloy, 140,
                GalaxyItems.bronzePlate, 120,
                GalaxyItems.advancedWafer, 70
            ));
            size = 4;
            health = 8000;
            itemCapacity = 18000;
            unitType = GalaxyUnits.heavySteelMech;
            unitCapModifier = 16;
        }};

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
            consumeItem(GalaxyItems.advancedWafer).boost();
        }};

        advancedForceProjector = new ForceProjector("advanced-force-projector"){{
            requirements(Category.effect, with(
                Items.silicon, 60,
                Items.metaglass, 45,
                GalaxyItems.primaryWafer, 60,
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
            consumeItem(GalaxyItems.advancedWafer).boost();
        }};

        advancedOverdriveProjector = new OverdriveProjector("advanced-overdrive-projector"){{
            requirements(Category.effect, with(
                Items.surgeAlloy, 20,
                Items.graphite, 40,
                GalaxyItems.steelCable, 60,
                GalaxyItems.bronzePlate, 25,
                Items.thorium, 30
            ));
            size = 3;
            health = 780;
            range = 115f;
            speedBoost = 1.9f;
            speedBoostPhase = 0.8f;
            useTime = 360f;
            phaseRangeBoost = 35f;
            reload = 60f;
            buildCostMultiplier = 0.75f;
            consumePower(5.5f);
            consumeItem(GalaxyItems.advancedWafer).boost();
        }};

        changelogDatabase = new ChangelogBlock("changelog-database"){{
            requirements(Category.effect, with(Items.copper, 1));
            health = 450;
            size = 2;
            alwaysUnlocked = true;
        }};

        psionicWallUpgrader = new PsionicWallUpgrader("psionic-wall-upgrader"){{
            requirements(Category.effect, with(
                GalaxyItems.psionicModule, 25,
                GalaxyItems.compositeFabric, 40
            ));
            health = 450;
            size = 2;
        }};

        // ============================================================
        // Unit Factories (adapted from v5 UnitFactory & MechPad)
        // ============================================================
        droneFactory = new UnitFactory("drone-factory"){{
            requirements(Category.units, with(
                Items.graphite, 30,
                GalaxyItems.primaryWafer, 20,
                GalaxyItems.steelPlate, 45,
                GalaxyItems.bronzePlate, 40
            ));
            health = 700;
            size = 3;
            consumePower(8.5f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.laserDrone, 60f * 25f, with(
                    GalaxyItems.primaryWafer, 10,
                    GalaxyItems.siliconBattery, 5
                ))
            );
        }};

        // T1 -> T5 unit upgrade chain via vanilla reconstructors with dynamic per-unit recipes
        registerDynamicUpgrade((Reconstructor)Blocks.additiveReconstructor,
            GalaxyUnits.laserDrone, GalaxyUnits.artilleryAirship,
            with(
                GalaxyItems.steelPlate, 20,
                GalaxyItems.primaryWafer, 10,
                Items.blastCompound, 15
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.multiplicativeReconstructor,
            GalaxyUnits.artilleryAirship, GalaxyUnits.spreader,
            with(
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.advancedWafer, 25,
                GalaxyItems.siliconBattery, 10
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.exponentialReconstructor,
            GalaxyUnits.spreader, GalaxyUnits.striker,
            with(
                GalaxyItems.denseSteelPlate, 80,
                GalaxyItems.advancedWafer, 50,
                GalaxyItems.compositeFabric, 35,
                GalaxyItems.psionicModule, 15
            ));

        registerDynamicUpgrade((Reconstructor)Blocks.tetrativeReconstructor,
            GalaxyUnits.striker, GalaxyUnits.eradicator,
            with(
                GalaxyItems.denseSteelPlate, 160,
                GalaxyItems.advancedWafer, 100,
                GalaxyItems.compositeFabric, 80,
                GalaxyItems.psionicModule, 40,
                GalaxyItems.siliconBattery, 40
            ));

        taianerPad = new UnitFactory("taianer-pad"){{
            requirements(Category.units, with(
                GalaxyItems.bronzePlate, 50,
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.advancedWafer, 20,
                GalaxyItems.steelCable, 30
            ));
            health = 680;
            size = 3;
            consumePower(3f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.taianerMech, 60f * 15f, with(
                    GalaxyItems.steelPlate, 25,
                    GalaxyItems.primaryWafer, 15,
                    Items.silicon, 30
                ))
            );
        }};

        praskoPad = new UnitFactory("prasko-pad"){{
            requirements(Category.units, with(
                GalaxyItems.bronzePlate, 50,
                GalaxyItems.denseSteelPlate, 35,
                GalaxyItems.advancedWafer, 20,
                GalaxyItems.compositeFabric, 25
            ));
            health = 680;
            size = 3;
            consumePower(3f);
            plans = Seq.with(
                new UnitPlan(GalaxyUnits.praskoAirship, 60f * 15f, with(
                    GalaxyItems.steelPlate, 25,
                    GalaxyItems.primaryWafer, 15,
                    GalaxyItems.compositeFabric, 10
                ))
            );
        }};

        // ============================================================
        // Lunar ISRU Processing — Ilmenite Reduction Furnace (3x3)
        // Reduces Lunar Ilmenite (FeTiO3) into Titanium, Iron, and Water.
        // Continues operating even if any individual output (Ti, Fe, or Water) is full!
        // ============================================================
        ilmeniteReducer = new GenericCrafter("ilmenite-reducer"){{
            requirements(Category.crafting, with(
                Items.titanium, 60,
                Items.silicon, 60,
                Items.metaglass, 40,
                GalaxyItems.steelPlate, 45,
                GalaxyItems.bronzePlate, 30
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
        }};

        // Upgrade vanilla silicon crafters into multi-recipe crafters accepting both Sand and Moon Sand
        MultiSandConsume.patchVanillaSiliconCrafters();

        // ============================================================
        // Interplanetary Logistics (5x5 Launch Pad & Landing Pad)
        // Supports cross-planet item delivery across any captured bases.
        // ============================================================
        interplanetaryLaunchPad = new InterplanetaryLaunchPad("interplanetary-launch-pad"){{
            requirements(Category.effect, with(
                Items.titanium, 300,
                Items.silicon, 350,
                GalaxyItems.denseSteelPlate, 120,
                GalaxyItems.steelCable, 120,
                GalaxyItems.advancedWafer, 80
            ));
            size = 5;
            health = 1800;
            itemCapacity = 250;
            launchTime = 60f * 20f;
            hasPower = true;
            consumePower(12f);
        }};

        interplanetaryLandingPad = new InterplanetaryLandingPad("interplanetary-landing-pad"){{
            requirements(Category.effect, with(
                Items.titanium, 250,
                Items.silicon, 250,
                GalaxyItems.denseSteelPlate, 100,
                GalaxyItems.steelCable, 80,
                GalaxyItems.primaryWafer, 80
            ));
            size = 5;
            health = 1800;
            itemCapacity = 250;
            arrivalDuration = 150f;
            cooldownTime = 120f;
            hasPower = true;
            consumePower(6f);
        }};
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
}
