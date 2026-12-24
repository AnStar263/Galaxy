package galaxy.entities.bullet;

import arc.audio.*;
import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.graphics.*;
import galaxy.world.blocks.defense.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.world.blocks.defense.*;

/**
 * Penetrating resonance-fracture beam bullet for the 3x3 Resonance Breaker (裂谐穿盾炮).
 *
 * <p>Signature dual resonance mechanics:</p>
 * <ul>
 *   <li><b>Shield Fracture (穿盾撕裂)</b>: pierces enemy force fields directly and deals heavy bonus
 *       shield damage against both unit shields ({@code Unit.shield}) and enemy barrier buildings
 *       ({@link ForceProjector.ForceBuild}, {@link AdaptiveArmorWall.AdaptiveArmorWallBuild},
 *       {@link StandingWaveNode.StandingWaveNodeBuild}) along the beam path.</li>
 *   <li><b>Forced Resonance Detonation (强迫共振引爆)</b>: does NOT apply Field Dissonance on its own
 *       before impact; when striking an enemy unit already afflicted with
 *       {@link GalaxyStatusEffects#fieldDissonance} (from Harmonic turrets or Standing-Wave Barrier
 *       Nodes), detonates a forced-resonance shockwave that deals extra armor-piercing damage to
 *       the target and chains lethal piercing resonance bursts into all other dissonant enemies
 *       within {@link #resonanceRadius}.</li>
 * </ul>
 */
public class ResonanceBreakerBulletType extends RailBulletType{
    /** Extra bonus damage stripped directly from enemy unit shields on hit. */
    public float unitShieldBonusDamage = 360f;
    /** Multiplier applied when fracturing enemy ForceProjector / AdaptiveArmor / StandingWave shields along the beam. */
    public float barrierShieldMultiplier = 2.5f;

    /** Additional armor-piercing damage dealt directly to a dissonant primary target upon detonation. */
    public float dissonanceDetonateDamage = 180f;
    /** Radius of the Forced Resonance shockwave around each detonated dissonant enemy. */
    public float resonanceRadius = 76f;
    /** Armor-piercing chain damage dealt to every OTHER dissonant enemy inside resonanceRadius. */
    public float resonanceChainDamage = 175f;
    /** Mild splash damage dealt to non-dissonant nearby enemies inside resonanceRadius (also briefly applies dissonance). */
    public float resonanceSplashDamage = 45f;
    /** Brief Field Dissonance duration applied to non-dissonant bystanders caught in a detonation blast. */
    public float splashDissonanceDuration = 120f;
    /** Refreshed Field Dissonance duration on resonantly chained targets. */
    public float refreshDissonanceDuration = 210f;

    public Color beamColor = Color.valueOf("bf92f9");
    public Color fractureColor = Color.valueOf("7ed4ff");
    public Color resonanceSecondaryColor = Color.valueOf("ffe866");

    public Sound detonateSound = Sounds.shootArc;
    public float detonateSoundVolume = 0.78f;

    public ResonanceBreakerBulletType(){
        super();
        pierceArmor = true;
        status = StatusEffects.none;
        shieldDamageMultiplier = 2.5f;
        shootEffect = GalaxyFx.resonanceBreakerShoot;
        lineEffect = GalaxyFx.resonanceBreakerBeam;
        pierceEffect = GalaxyFx.harmonicHit;
        endEffect = GalaxyFx.harmonicHit;
    }

    @Override
    public void init(Bullet b){
        // Track units already detonated by this single beam so multi-pierce never double-procs on the same unit
        b.data = new ObjectSet<Unit>();
        super.init(b);

        // Fracture any enemy force projectors / adaptive shields / standing-wave barriers intersected by the beam
        float resultLen = b.fdata > 0f ? b.fdata : length;
        fractureEnemyBarriersAlongBeam(b, resultLen);
    }

    @Override
    public void hitEntity(Bullet b, Hitboxc entity, float health){
        if(entity instanceof Unit u && u.team != b.team){
            float mult = b.damageMultiplier();

            // 1. Shield Fracture: strip massive extra unit shield directly
            if(u.shield > 0.001f && unitShieldBonusDamage > 0f){
                float extra = unitShieldBonusDamage * mult;
                float stripped = Math.min(u.shield, extra);
                u.shield -= stripped;
                u.shieldAlpha = 1f;
                GalaxyFx.resonanceShieldFracture.at(u.x, u.y, b.rotation(), fractureColor);
                if(u.shield <= 0.0001f){
                    Fx.unitShieldBreak.at(u.x, u.y, 0f, u.type.shieldColor(u), u);
                    // Shield collapse backlash deals 25% of shattered shield value as piercing damage
                    if(!u.dead && u.isValid() && stripped > 1f){
                        u.damagePierce(stripped * 0.25f, true);
                    }
                }
            }else if(u.shieldAlpha >= 0.95f){
                // Main rail hit shattered the unit's shield right before hitEntity()
                GalaxyFx.resonanceShieldFracture.at(u.x, u.y, b.rotation(), fractureColor);
            }

            // 2. Forced Resonance Detonation: trigger when target already suffers from Field Dissonance
            if(u.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                @SuppressWarnings("unchecked")
                ObjectSet<Unit> detonated = b.data instanceof ObjectSet<?> set ? (ObjectSet<Unit>)set : null;
                if(detonated == null || detonated.add(u)){
                    triggerForcedResonance(b, u, mult);
                }
            }
        }

        // Standard rail piercing attenuation
        handlePierce(b, health, entity.getX(), entity.getY());
    }

    protected void triggerForcedResonance(Bullet b, Unit primary, float mult){
        float cx = primary.x;
        float cy = primary.y;

        // Extra armor-piercing fracture damage on the primary dissonant target
        if(!primary.dead && primary.isValid() && dissonanceDetonateDamage > 0f){
            primary.damagePierce(dissonanceDetonateDamage * mult, true);
        }

        // Visual + audio shockwave feedback
        GalaxyFx.forcedResonanceBurst.at(cx, cy, resonanceRadius, beamColor);
        if(detonateSound != null && detonateSound != Sounds.none){
            detonateSound.at(cx, cy, Mathf.random(0.92f, 1.08f), detonateSoundVolume);
        }

        if(resonanceRadius <= 0f) return;

        // Propagate forced resonance to nearby enemy units
        Units.nearbyEnemies(b.team, cx - resonanceRadius, cy - resonanceRadius, resonanceRadius * 2f, resonanceRadius * 2f, other -> {
            if(other == primary || other.dead || !other.isValid() || !other.hittable()) return;
            if(other.isFlying() && !collidesAir) return;
            if(!other.isFlying() && !collidesGround) return;
            float maxR = resonanceRadius + other.hitSize * 0.5f;
            if(!other.within(cx, cy, maxR)) return;

            if(other.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                // Resonant chain detonation! High armor-piercing damage + shield shred + harmonic link beam
                if(other.shield > 0.001f){
                    float shred = Math.min(other.shield, resonanceChainDamage * 0.8f * mult);
                    other.shield -= shred;
                    other.shieldAlpha = 1f;
                    if(other.shield <= 0.0001f){
                        Fx.unitShieldBreak.at(other.x, other.y, 0f, other.type.shieldColor(other), other);
                    }
                }
                other.damagePierce(resonanceChainDamage * mult, true);
                other.apply(GalaxyStatusEffects.fieldDissonance, refreshDissonanceDuration);
                GalaxyFx.forcedResonanceLink.at(
                    cx, cy, 0f, beamColor,
                    new GalaxyFx.ConductiveArcData(other.x, other.y, resonanceSecondaryColor, 2.8f)
                );
                GalaxyFx.resonanceShieldFracture.at(other.x, other.y, Angles.angle(cx, cy, other.x, other.y), beamColor);
            }else if(resonanceSplashDamage > 0f){
                // Non-dissonant nearby enemy takes mild splash and gets tagged with brief Field Dissonance
                other.damage(resonanceSplashDamage * mult);
                if(splashDissonanceDuration > 0f){
                    other.apply(GalaxyStatusEffects.fieldDissonance, splashDissonanceDuration);
                }
            }
        });
    }

    /**
     * Scans enemy barrier buildings intersecting the beam segment and strips massive shield integrity
     * directly so enemy ForceProjectors, AdaptiveArmorWalls, and StandingWaveNodes crumble under fire.
     */
    protected void fractureEnemyBarriersAlongBeam(Bullet b, float beamLen){
        if(Vars.indexer == null || beamLen <= 1f) return;

        float x1 = b.x;
        float y1 = b.y;
        float x2 = x1 + Angles.trnsx(b.rotation(), beamLen);
        float y2 = y1 + Angles.trnsy(b.rotation(), beamLen);
        float midX = (x1 + x2) * 0.5f;
        float midY = (y1 + y2) * 0.5f;
        float searchRad = beamLen * 0.5f + 160f;
        float shieldDmg = damage * b.damageMultiplier() * barrierShieldMultiplier;

        Vars.indexer.allBuildings(midX, midY, searchRad, build -> {
            if(build == null || build.team == b.team || build.dead || !build.isValid()) return;

            if(build instanceof ForceProjector.ForceBuild fb && !fb.broken){
                float r = fb.realRadius();
                if(r > 1f && distanceSegmentPointSq(x1, y1, x2, y2, fb.x, fb.y) <= r * r){
                    fb.hit = 1f;
                    fb.buildup += shieldDmg;
                    ForceProjector fp = (ForceProjector)fb.block;
                    float cap = fp.shieldHealth + fp.phaseShieldBoost * fb.phaseHeat;
                    GalaxyFx.resonanceShieldFracture.at(fb.x, fb.y, b.rotation(), fractureColor);
                    if(fb.buildup >= cap && !fb.broken){
                        fb.broken = true;
                        fb.buildup = fp.shieldHealth;
                        fp.shieldBreakEffect.at(fb.x, fb.y, r, fb.team.color, fp);
                    }
                }
            }else if(build instanceof AdaptiveArmorWall.AdaptiveArmorWallBuild ab && ab.shieldActive){
                float r = ab.realRadius();
                if(r > 1f && distanceSegmentPointSq(x1, y1, x2, y2, ab.x, ab.y) <= r * r){
                    ab.shieldHit = 1f;
                    ab.damageShield(shieldDmg);
                    GalaxyFx.resonanceShieldFracture.at(ab.x, ab.y, b.rotation(), fractureColor);
                }
            }else if(build instanceof StandingWaveNode.StandingWaveNodeBuild sw && !sw.broken){
                float r = 20f;
                if(distanceSegmentPointSq(x1, y1, x2, y2, sw.x, sw.y) <= r * r){
                    sw.damageNodeShield(shieldDmg);
                    GalaxyFx.resonanceShieldFracture.at(sw.x, sw.y, b.rotation(), fractureColor);
                }
            }
        });
    }

    private static float distanceSegmentPointSq(float ax, float ay, float bx, float by, float px, float py){
        float dx = bx - ax;
        float dy = by - ay;
        float len2 = dx * dx + dy * dy;
        if(len2 <= 0.0001f) return Mathf.dst2(ax, ay, px, py);
        float t = Mathf.clamp(((px - ax) * dx + (py - ay) * dy) / len2, 0f, 1f);
        float cx = ax + dx * t;
        float cy = ay + dy * t;
        return Mathf.dst2(cx, cy, px, py);
    }
}
