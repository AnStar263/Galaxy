package galaxy.content;

import arc.graphics.*;
import mindustry.content.*;
import mindustry.type.*;

public class GalaxyLiquids{
    public static Liquid
        fuel,
        psionicFluid;

    public static void load(){
        fuel = new Liquid("fuel", Color.valueOf("eee685")){{
            temperature = 0.6f;
            viscosity = 0.65f;
            flammability = 2f;
            heatCapacity = 0.5f;
            effect = StatusEffects.melting;
        }};

        psionicFluid = new Liquid("psionic-fluid", Color.valueOf("b1eaff")){{
            temperature = 0f;
            viscosity = 0.7f;
            flammability = 2f;
            heatCapacity = 1f;
            effect = StatusEffects.freezing;
            lightColor = Color.valueOf("b1eaff").a(0.4f);
        }};
    }
}
