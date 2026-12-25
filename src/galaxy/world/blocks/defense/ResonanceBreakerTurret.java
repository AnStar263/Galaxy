package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.entities.bullet.*;
import mindustry.*;
import mindustry.entities.bullet.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;

/**
 * 3x3 Fracture (裂谐) — Single-shot high-arc resonance artillery turret on Taiyin's defense branch.
 *
 * <ul>
 *   <li>Prioritizes enemy units afflicted with {@link GalaxyStatusEffects#fieldDissonance} (e.g.
 *       from 4x4 Harmonic turrets), then closest targets.</li>
 *   <li>Launches an air-and-ground parabolic resonance shell with light homing; catching any
 *       dissonant enemy in the impact zone unleashes a circular outward-expanding Forced Resonance
 *       shockwave.</li>
 *   <li>Renders an additive central crystal-core glow that brightens on recoil and animates twin
 *       tuning-fork wings across combat warmup and firing recoil.</li>
 * </ul>
 */
public class ResonanceBreakerTurret extends ItemTurret{
    public static final Stat resonanceSynergyStat = new Stat("galaxy-resonance-synergy", StatCat.function);

    public Color coreIdleColor = Color.valueOf("7ed4ff");
    public Color coreFireColor = Color.valueOf("bf92f9");
    public TextureRegion coreGlowRegion;

    private final Color tmpCoreColor = new Color();

    public ResonanceBreakerTurret(String name){
        super(name);
        // Smart targeting: prioritize Field Dissonance targets first, then closest
        unitSort = (u, sx, sy) -> {
            float score = u.dst2(sx, sy);
            if(u.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                score -= 1_000_000_000f;
            }
            return score;
        };
    }

    @Override
    public void load(){
        super.load();
        coreGlowRegion = Core.atlas.find(name + "-core");
    }

    @Override
    public void setStats(){
        super.setStats();

        stats.add(resonanceSynergyStat, table -> {
            table.row();
            table.add(Core.bundle.get("galaxy.rbreaker.stat.priority"))
                .left().wrap().width(360f).padBottom(4f);
            table.row();

            ammoTypes.each((Item item, BulletType type) -> {
                if(type instanceof ResonanceBreakerBulletType rb){
                    table.add(Core.bundle.format(
                        "galaxy.rbreaker.stat.ammo",
                        item.localizedName,
                        Strings.autoFixed(rb.resonanceDamage, 0),
                        Strings.autoFixed(rb.resonanceRadius / Vars.tilesize, 1),
                        Strings.autoFixed(rb.resonanceSplashDamage, 0)
                    )).left().wrap().width(360f).padBottom(3f);
                    table.row();
                }
            });
        });
    }

    public class ResonanceBreakerBuild extends ItemTurretBuild{
        public float idleGlow = 0f;

        @Override
        public void updateTile(){
            super.updateTile();
            boolean ready = hasAmmo() && efficiency > 0.05f;
            idleGlow = Mathf.lerpDelta(idleGlow, ready ? 1f : 0f, 0.08f);
        }

        @Override
        public void draw(){
            super.draw();

            if(coreGlowRegion != null && coreGlowRegion.found() && (idleGlow > 0.01f || curRecoil > 0.01f)){
                float r = Mathf.clamp(curRecoil);
                float pulse = 0.30f + 0.14f * Mathf.absin(Time.time, 6.5f, 1f);
                float intensity = Math.max(idleGlow * pulse, 0.38f + 0.62f * r);
                tmpCoreColor.set(coreIdleColor).lerp(coreFireColor, Math.max(shootWarmup * 0.45f, r * 0.85f));
                if(r > 0.55f){
                    tmpCoreColor.lerp(Color.white, (r - 0.55f) / 0.45f * 0.50f);
                }
                tmpCoreColor.a = Mathf.clamp(intensity);

                Drawf.additive(
                    coreGlowRegion,
                    tmpCoreColor,
                    x + recoilOffset.x,
                    y + recoilOffset.y,
                    drawrot(),
                    Layer.turretHeat + 0.06f
                );
            }
        }
    }
}
