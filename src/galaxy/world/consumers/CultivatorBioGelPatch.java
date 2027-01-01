package galaxy.world.consumers;

import arc.math.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.blocks.production.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Patches vanilla Cultivator (Blocks.cultivator) so feeding Bio-Gel acts as an optional booster
 * providing a +240% efficiency boost (10 seconds per Bio-Gel), while keeping vanilla saves
 * and schematics 100% compatible. Also exposes {@link #createBioGelBooster()} for shared reuse
 * by {@link galaxy.world.blocks.production.AerobicGreenhouse}.
 */
public final class CultivatorBioGelPatch{
    public static final float BOOST_DURATION = 600f; // 10 seconds at 60 fps
    public static final float BOOST_BONUS = 2.40f;   // +240% efficiency

    private CultivatorBioGelPatch(){
    }

    /** Creates the shared Bio-Gel optional booster consumer (+240% efficiency for 10s per Bio-Gel). */
    public static ConsumeItems createBioGelBooster(){
        ConsumeItems bioBoost = new ConsumeItems(ItemStack.with(GalaxyItems.bioGel, 1)){
            @Override
            public void trigger(Building build){
                // Bio-Gel is consumed on a 10-second boost timer rather than once per Spore Pod craft.
            }

            @Override
            public void display(Stats stats){
                stats.add(Stat.booster, StatValues.itemBoosters("+{0}%", BOOST_DURATION, BOOST_BONUS * 100f, 0f, items));
            }
        };
        bioBoost.boost();
        return bioBoost;
    }

    public static void patch(){
        if(!(Blocks.cultivator instanceof AttributeCrafter cult)) return;

        cult.consume(createBioGelBooster());

        cult.buildType = () -> cult.new AttributeCrafterBuild(){
            public float bioGelTimer = 0f;

            @Override
            public void updateTile(){
                if(efficiency > 0f){
                    if(bioGelTimer <= 0f && items != null && items.has(GalaxyItems.bioGel, 1)){
                        items.remove(GalaxyItems.bioGel, 1);
                        bioGelTimer = BOOST_DURATION;
                    }
                    if(bioGelTimer > 0f){
                        bioGelTimer = Math.max(0f, bioGelTimer - delta());
                        if(wasVisible && Mathf.chanceDelta(0.08f)){
                            GalaxyFx.bioGelBoost.at(x + Mathf.range(5f), y + Mathf.range(5f));
                        }
                    }
                }
                super.updateTile();
            }

            @Override
            public float efficiencyMultiplier(){
                return super.efficiencyMultiplier() + (bioGelTimer > 0f ? BOOST_BONUS : 0f);
            }
        };
    }
}
