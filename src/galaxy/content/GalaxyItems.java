package galaxy.content;

import arc.graphics.*;
import mindustry.type.*;

public class GalaxyItems{
    public static Item
        iron,
        steel,
        steelPlate,
        denseSteelPlate,
        aluminum,
        aluminumCan,
        oxygenTank,
        tin,
        tinPlate,
        bronze,
        bronzePlate,
        diamond,
        wafer,
        circuitBoard,
        microchip,
        highEndProcessor,
        ironRod,
        ironBlade,
        ironRotor,
        thread,
        steelCable,
        plantFiber,
        paper,
        compositeFabric,
        siliconBatteryEmpty,
        siliconBattery,
        psionicModule,
        moonSand,
        ilmenite;

    public static void load(){
        iron = new Item("iron", Color.valueOf("fcfcfc")){{
            hardness = 2;
            cost = 0.8f;
        }};

        steel = new Item("steel", Color.valueOf("5e5e5e")){{
            cost = 1.0f;
        }};

        steelPlate = new Item("steel-plate", Color.valueOf("3b3b3b")){{
            cost = 1.2f;
        }};

        denseSteelPlate = new Item("dense-steel-plate", Color.valueOf("555555")){{
            cost = 1.6f;
        }};

        aluminum = new Item("aluminum", Color.valueOf("e8eef2")){{
            hardness = 3;
            cost = 0.9f;
        }};

        aluminumCan = new Item("aluminum-can", Color.valueOf("ffffff")){{
            cost = 1.0f;
        }};

        oxygenTank = new Item("oxygen-tank", Color.valueOf("b8f0ff")){{
            cost = 1.2f;
        }};

        tin = new Item("tin", Color.valueOf("e0e0e0")){{
            hardness = 2;
            cost = 0.8f;
        }};

        tinPlate = new Item("tin-plate", Color.valueOf("ebebeb")){{
            cost = 1.0f;
        }};

        bronze = new Item("bronze", Color.valueOf("eec591")){{
            cost = 1.1f;
        }};

        bronzePlate = new Item("bronze-plate", Color.valueOf("eec591")){{
            cost = 1.3f;
        }};

        diamond = new Item("diamond", Color.valueOf("87cefa")){{
            hardness = 4;
            cost = 1.5f;
        }};

        wafer = new Item("wafer", Color.valueOf("7ec8e3")){{
            cost = 1.4f;
        }};

        circuitBoard = new Item("circuit-board", Color.valueOf("4fa868")){{
            cost = 1.6f;
        }};

        microchip = new Item("microchip", Color.valueOf("66a8ff")){{
            cost = 2.0f;
        }};

        highEndProcessor = new Item("high-end-processor", Color.valueOf("c996ff")){{
            cost = 2.5f;
        }};

        ironRod = new Item("iron-rod", Color.valueOf("fffafa")){{
            cost = 1.0f;
        }};

        ironBlade = new Item("iron-blade", Color.valueOf("f0f0f0")){{
            cost = 1.1f;
        }};

        ironRotor = new Item("iron-rotor", Color.valueOf("d1d1d1")){{
            cost = 1.3f;
        }};

        thread = new Item("thread", Color.valueOf("ffffff")){{
            cost = 0.7f;
        }};

        steelCable = new Item("steel-cable", Color.valueOf("828282")){{
            cost = 1.2f;
        }};

        plantFiber = new Item("plant-fiber", Color.valueOf("d3d3d3")){{
            cost = 0.6f;
        }};

        paper = new Item("paper", Color.valueOf("d9d9d9")){{
            cost = 0.8f;
        }};

        compositeFabric = new Item("composite-fabric", Color.valueOf("c1c1c1")){{
            cost = 1.8f;
        }};

        siliconBatteryEmpty = new Item("silicon-battery-empty", Color.valueOf("878787")){{
            cost = 1.3f;
        }};

        siliconBattery = new Item("silicon-battery", Color.valueOf("e9a098")){{
            explosiveness = 0.3f;
            radioactivity = 1.8f;
            charge = 1.5f;
            cost = 1.6f;
        }};

        psionicModule = new Item("psionic-module", Color.valueOf("b1eaff")){{
            charge = 2.0f;
            cost = 2.5f;
        }};

        moonSand = new Item("moon-sand", Color.valueOf("f0ffff")){{
            hardness = 2;
            lowPriority = true;
            buildable = false;
        }};

        // Ilmenite (FeTiO3) — Lunar titanium-iron ore requiring Laser Drill (tier 4)
        ilmenite = new Item("ilmenite", Color.valueOf("7688b4")){{
            hardness = 4;
            cost = 1.2f;
        }};
    }
}
