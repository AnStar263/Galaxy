package galaxy.content;

import arc.graphics.*;
import galaxy.graphics.*;
import mindustry.type.*;

public class GalaxyStatusEffects{
    public static StatusEffect
        plasmaBurn,
        electroShock,
        ironImpact,
        fieldDissonance,
        resonanceStagger;

    public static void load(){
        plasmaBurn = new StatusEffect("plasma-burn"){{
            color = Color.valueOf("e4743a");
            damage = 1f;
            damageMultiplier = 0.8f;
            speedMultiplier = 0.6f;
            effect = GalaxyFx.plasmaBurnEffect;
        }};

        electroShock = new StatusEffect("electro-shock"){{
            color = Color.valueOf("b4e6ff");
            damage = 10f;
            damageMultiplier = 0.8f;
            speedMultiplier = 0.6f;
            effect = GalaxyFx.electroShockEffect;
        }};

        ironImpact = new StatusEffect("iron-impact"){{
            color = Color.valueOf("d8dde2");
            speedMultiplier = 0.9f;
        }};

        fieldDissonance = new StatusEffect("field-dissonance"){{
            color = Color.valueOf("bf92f9");
            speedMultiplier = 0.75f;
            damageMultiplier = 0.85f;
            effect = GalaxyFx.fieldDissonanceEffect;
            effectChance = 0.14f;
        }};

        resonanceStagger = new StatusEffect("resonance-stagger"){{
            color = Color.valueOf("bf92f9");
            speedMultiplier = 0.1f;
            show = false;
        }};
    }
}
