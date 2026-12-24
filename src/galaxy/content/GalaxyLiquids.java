package galaxy.content;

import arc.*;
import arc.graphics.*;
import galaxy.graphics.*;
import galaxy.world.systems.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.meta.*;

public class GalaxyLiquids{
    public static final Stat psionicOzoneReactiveStat = new Stat("galaxy-ozone-reactive", StatCat.general);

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

        psionicFluid = new GalaxyLiquid("psionic-fluid", Color.valueOf("b1eaff")){
            {
                temperature = 0f;
                viscosity = 0.7f;
                heatCapacity = 0f;
                flammability = 0f;
                explosiveness = 0f;
                coolant = false;
                effect = StatusEffects.freezing;
                lightColor = Color.valueOf("b1eaff").a(0.4f);
            }

            @Override
            public boolean canExtinguish(){
                return false;
            }

            @Override
            public void update(Puddle puddle){
                PsionicOzoneSystem.updatePsionicPuddle(puddle);
            }

            @Override
            public float react(Liquid other, float amount, Tile tile, float x, float y){
                if(other == Liquids.ozone){
                    PsionicOzoneSystem.reactWithOzone(tile, x, y, amount);
                    return -amount;
                }
                return super.react(other, amount, tile, x, y);
            }

            @Override
            public void setStats(){
                super.setStats();
                stats.add(psionicOzoneReactiveStat, Core.bundle.get("galaxy.psionic-fluid.stat.ozone"));
            }
        };
    }
}
