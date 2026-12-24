package galaxy.content;

import arc.graphics.*;
import galaxy.graphics.*;
import mindustry.graphics.*;
import mindustry.type.*;

public class GalaxyItems{
    public static Item
        iron,
        steel,
        steelPlate,
        denseSteelPlate,
        aluminum,
        tin,
        tinPlate,
        bronze,
        bronzePlate,
        wafer,
        circuitBoard,
        microchip,
        highEndProcessor,
        thread,
        steelCable,
        paper,
        compositeFabric,
        plastic,
        bioGel,
        polyethyleneInsulationPlate,
        siliconBatteryEmpty,
        siliconBattery,
        psionicModule,
        resonantCrystal,
        moonSand,
        ilmenite;

    private static class GalaxyItem extends Item{
        public GalaxyItem(String name, Color color){
            super(name, color);
        }

        @Override
        public void createIcons(MultiPacker packer){
            super.createIcons(packer);
            GalaxyContentEmojis.packUiIcon(this, packer);
        }
    }

    public static void load(){
        iron = new GalaxyItem("iron", Color.valueOf("fcfcfc")){{
            hardness = 1; // Same tier as Copper (Serpulo integration)
            cost = 0.8f;
        }};

        steel = new GalaxyItem("steel", Color.valueOf("5e5e5e")){{
            cost = 1.0f;
        }};

        steelPlate = new GalaxyItem("steel-plate", Color.valueOf("3b3b3b")){{
            cost = 1.2f;
        }};

        denseSteelPlate = new GalaxyItem("dense-steel-plate", Color.valueOf("555555")){{
            cost = 1.6f;
        }};

        aluminum = new GalaxyItem("aluminum", Color.valueOf("e8eef2")){{
            hardness = 4; // Same tier as Thorium (Serpulo integration)
            cost = 0.9f;
        }};

        // Temporarily removed: aluminumCan & oxygenTank (sprite assets preserved)

        tin = new GalaxyItem("tin", Color.valueOf("e0e0e0")){{
            hardness = 3; // Same tier as Titanium (Serpulo integration)
            cost = 0.8f;
        }};

        tinPlate = new GalaxyItem("tin-plate", Color.valueOf("ebebeb")){{
            cost = 1.0f;
        }};

        bronze = new GalaxyItem("bronze", Color.valueOf("eec591")){{
            cost = 1.1f;
        }};

        bronzePlate = new GalaxyItem("bronze-plate", Color.valueOf("eec591")){{
            cost = 1.3f;
        }};

        wafer = new GalaxyItem("wafer", Color.valueOf("7ec8e3")){{
            cost = 1.4f;
        }};

        circuitBoard = new GalaxyItem("circuit-board", Color.valueOf("4fa868")){{
            cost = 1.6f;
        }};

        microchip = new GalaxyItem("microchip", Color.valueOf("66a8ff")){{
            cost = 2.0f;
        }};

        highEndProcessor = new GalaxyItem("high-end-processor", Color.valueOf("c996ff")){{
            cost = 2.5f;
        }};

        thread = new GalaxyItem("thread", Color.valueOf("ffffff")){{
            cost = 0.7f;
        }};

        steelCable = new GalaxyItem("steel-cable", Color.valueOf("828282")){{
            cost = 1.2f;
        }};

        paper = new GalaxyItem("paper", Color.valueOf("d9d9d9")){{
            cost = 0.8f;
        }};

        compositeFabric = new GalaxyItem("composite-fabric", Color.valueOf("c1c1c1")){{
            cost = 1.8f;
        }};

        plastic = new GalaxyItem("plastic", Color.valueOf("dcebe6")){{
            cost = 1.0f;
            flammability = 0.25f;
        }};

        bioGel = new GalaxyItem("bio-gel", Color.valueOf("68dc86")){{
            cost = 1.1f;
            flammability = 0.45f;
        }};

        polyethyleneInsulationPlate = new GalaxyItem("polyethylene-insulation-plate", Color.valueOf("ced8e2")){{
            cost = 1.4f;
        }};

        siliconBatteryEmpty = new GalaxyItem("silicon-battery-empty", Color.valueOf("878787")){{
            cost = 1.3f;
        }};

        siliconBattery = new GalaxyItem("silicon-battery", Color.valueOf("e9a098")){{
            explosiveness = 0.3f;
            radioactivity = 1.8f;
            charge = 1.5f;
            cost = 1.6f;
        }};

        psionicModule = new GalaxyItem("psionic-module", Color.valueOf("b1eaff")){{
            charge = 2.0f;
            cost = 2.5f;
        }};

        resonantCrystal = new GalaxyItem("resonant-crystal", Color.valueOf("bf92f9")){{
            hardness = 5;
            charge = 1.2f;
            cost = 2.0f;
        }};

        moonSand = new GalaxyItem("moon-sand", Color.valueOf("f0ffff")){{
            hardness = 2;
            lowPriority = true;
            buildable = false;
        }};

        // Ilmenite (FeTiO3) — Lunar titanium-iron ore requiring Laser Drill (tier 4)
        ilmenite = new GalaxyItem("ilmenite", Color.valueOf("7688b4")){{
            hardness = 4;
            cost = 1.2f;
        }};
    }
}
