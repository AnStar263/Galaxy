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
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;

/**
 * 3x3 Resonance Breaker (裂谐穿盾炮) — Precision charge-beam shield-fracturing & Forced Resonance
 * detonator turret on Taiyin's psionic defense branch.
 *
 * <ul>
 *   <li>Prioritizes enemy units afflicted with {@link GalaxyStatusEffects#fieldDissonance}, then
 *       shielded units, then closest targets.</li>
 *   <li>Fires a penetrating resonance beam that shatters shields and detonates dissonant enemies
 *       into cascading secondary resonance bursts.</li>
 *   <li>Renders an additive central prism-core glow that intensifies smoothly while charging and
 *       animates twin articulated tuning-fork resonance wings.</li>
 * </ul>
 */
public class ResonanceBreakerTurret extends ItemTurret{
    public static final Stat resonanceSynergyStat = new Stat("galaxy-resonance-synergy", StatCat.function);

    public Color coreIdleColor = Color.valueOf("7ed4ff");
    public Color coreChargeColor = Color.valueOf("bf92f9");
    public TextureRegion coreGlowRegion;

    private final Color tmpCoreColor = new Color();

    public ResonanceBreakerTurret(String name){
        super(name);
        // Smart targeting: strongly prioritize Field Dissonance targets, then shielded targets, then closest
        unitSort = (u, sx, sy) -> {
            float score = u.dst2(sx, sy);
            if(u.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                score -= 1_000_000_000f;
            }
            if(u.shield > 1f){
                score -= 250_000_000f;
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
                        Strings.autoFixed(rb.unitShieldBonusDamage, 0),
                        Strings.autoFixed(rb.barrierShieldMultiplier, 1),
                        Strings.autoFixed(rb.dissonanceDetonateDamage, 0),
                        Strings.autoFixed(rb.resonanceChainDamage, 0),
                        Strings.autoFixed(rb.resonanceRadius / Vars.tilesize, 1)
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

            if(coreGlowRegion != null && coreGlowRegion.found() && (idleGlow > 0.01f || charge > 0.01f)){
                float c = Mathf.clamp(charge);
                float pulse = 0.28f + 0.14f * Mathf.absin(Time.time, 6.5f, 1f);
                float intensity = Math.max(idleGlow * pulse, 0.35f + 0.65f * c);
                tmpCoreColor.set(coreIdleColor).lerp(coreChargeColor, c * 0.85f);
                if(c > 0.72f){
                    tmpCoreColor.lerp(Color.white, (c - 0.72f) / 0.28f * 0.55f);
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
