package galaxy.content;

import arc.graphics.*;
import galaxy.graphics.*;
import mindustry.content.*;
import mindustry.graphics.*;
import mindustry.type.*;

public class GalaxyLiquids{
    public static Liquid
        fuel,
        thermiteFuel,
        ethylene,
        psionicFluid;

    private static class GalaxyLiquid extends Liquid{
        public GalaxyLiquid(String name, Color color){
            super(name, color);
        }

        @Override
        public void createIcons(MultiPacker packer){
            super.createIcons(packer);
            GalaxyContentEmojis.packUiIcon(this, packer);
        }
    }

    public static void load(){
        fuel = new GalaxyLiquid("fuel", Color.valueOf("e5962c")){{
            barColor = Color.valueOf("e5962c");
            temperature = 0.6f;
            viscosity = 0.65f;
            flammability = 2f;
            heatCapacity = 0.5f;
            effect = StatusEffects.melting;
        }};

        thermiteFuel = new GalaxyLiquid("thermite-fuel", Color.valueOf("ff6438")){{
            barColor = Color.valueOf("ff795e");
            temperature = 0.85f;
            viscosity = 0.72f;
            flammability = 3.2f;
            explosiveness = 0.45f;
            heatCapacity = 0.4f;
            effect = StatusEffects.melting;
            lightColor = Color.valueOf("ff8c42").a(0.55f);
        }};

        ethylene = new GalaxyLiquid("ethylene", Color.valueOf("c5e87a")){{
            gas = true;
            barColor = Color.valueOf("a6d663");
            temperature = 0.5f;
            flammability = 1.4f;
            explosiveness = 0.25f;
            heatCapacity = 0.35f;
            coolant = false;
        }};

        psionicFluid = new GalaxyLiquid("psionic-fluid", Color.valueOf("b1eaff")){{
            temperature = 0f;
            viscosity = 0.7f;
            heatCapacity = 1f;
            effect = StatusEffects.freezing;
            lightColor = Color.valueOf("b1eaff").a(0.4f);
        }};
    }
}
