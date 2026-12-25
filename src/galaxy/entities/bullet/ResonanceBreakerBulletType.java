package galaxy.entities.bullet;

import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * Single-shot lobbing resonance artillery shell for the 3x3 Fracture turret (裂谐).
 *
 * <p>Follows a Ripple-style parabolic arc over obstacles and bursts at the target coordinates
 * against both air and ground enemies (normally interceptable by shields). When the impact splash
 * catches any enemy afflicted with {@link GalaxyStatusEffects#fieldDissonance} (e.g. from Harmonic
 * turrets), it unleashes a pure circular outward-expanding Forced Resonance shockwave centered on
 * the detonation point: all dissonant enemies within {@link #resonanceRadius} suffer heavy
 * armor-piercing resonance damage and refreshed Field Dissonance, while non-dissonant bystanders
 * take mild aftershock damage and brief Field Dissonance.</p>
 */
public class ResonanceBreakerBulletType extends ArtilleryBulletType{
    /** Radius of the circular Forced Resonance shockwave triggered upon hitting dissonant targets. */
    public float resonanceRadius = 76f;
    /** Armor-piercing shockwave damage dealt to every dissonant enemy inside resonanceRadius. */
    public float resonanceDamage = 230f;
    /** Mild aftershock damage dealt to non-dissonant enemies inside resonanceRadius. */
    public float resonanceSplashDamage = 55f;
    /** Brief Field Dissonance duration applied to non-dissonant bystanders caught in the shockwave. */
    public float splashDissonanceDuration = 120f;
    /** Refreshed Field Dissonance duration on resonantly detonated targets. */
    public float refreshDissonanceDuration = 210f;
    /** Brief stagger duration (ticks) reducing shockwave-caught enemies to 10% speed (7.2f = 0.12s). */
    public float resonanceSlowDuration = 7.2f;

    public Color waveColor = Color.valueOf("bf92f9");

    public Sound detonateSound = Sounds.shootArc;
    public float detonateSoundVolume = 0.72f;
    public Sound shockwaveSound = Sounds.explosionArtilleryShockBig;
    public float shockwaveSoundVolume = 0.88f;
    public float resonanceShake = 5.6f;

    public ResonanceBreakerBulletType(float speed, float damage){
        super(speed, damage, "shell");
        collides = false;
        collidesTiles = false;
        collidesAir = true;
        collidesGround = true;
        absorbable = true;
        scaleLife = true;
        knockback = 1.0f;
        status = StatusEffects.none;
        shootEffect = GalaxyFx.resonanceBreakerShoot;
        hitEffect = Fx.none;
        despawnEffect = Fx.none;
        trailEffect = Fx.none;
        hitSound = Sounds.explosionArtillery;
        hitSoundVolume = 0.75f;
        hitShake = 2.2f;
    }

    @Override
    public void draw(Bullet b){
        super.draw(b);

        float arc = 1f + b.fslope() * 0.55f;
        float r = Math.max(width, height) * 0.34f * arc;

        Draw.z(Layer.bullet + 0.5f);
        Draw.blend(Blending.additive);
        Draw.color(waveColor, 0.52f);
        Fill.circle(b.x, b.y, r * 1.35f);
        Draw.color(frontColor, 0.88f);
        Fill.circle(b.x, b.y, r * 0.65f);
        Draw.blend();
        Drawf.light(b.x, b.y, r * 3.8f, waveColor, 0.55f);
        Draw.reset();
    }

    @Override
    public void createSplashDamage(Bullet b, float x, float y){
        if(b.absorbed || splashDamageRadius <= 0f) return;

        // Check whether any enemy inside the impact zone already carries Field Dissonance
        // BEFORE base splash damage runs, so lethal impacts still detonate the shockwave.
        boolean[] hasDissonant = {false};
        float detectR = splashDamageRadius + 24f;
        Units.nearbyEnemies(b.team, x - detectR, y - detectR, detectR * 2f, detectR * 2f, u -> {
            if(hasDissonant[0] || u.dead || !u.isValid() || !u.hittable()) return;
            if(u.isFlying() && !collidesAir) return;
            if(!u.isFlying() && !collidesGround) return;
            if(u.within(x, y, splashDamageRadius + u.hitSize * 0.5f)
                && u.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                hasDissonant[0] = true;
            }
        });

        // Base impact visual (circular blast matching splashDamageRadius)
        GalaxyFx.fractureShellHit.at(x, y, splashDamageRadius, waveColor);

        // Apply standard air & ground artillery splash damage
        super.createSplashDamage(b, x, y);

        // Trigger one circular outward-expanding Forced Resonance shockwave if any dissonant enemy was caught
        if(hasDissonant[0] && b.data != Boolean.TRUE){
            b.data = Boolean.TRUE;
            triggerForcedResonance(b, x, y);
        }
    }

    protected void triggerForcedResonance(Bullet b, float cx, float cy){
        float mult = b.damageMultiplier();

        GalaxyFx.forcedResonanceBurst.at(cx, cy, resonanceRadius, waveColor);
        Effect.shake(resonanceRadius >= 85f ? resonanceShake + 1.2f : resonanceShake, 20f, cx, cy);
        if(shockwaveSound != null && shockwaveSound != Sounds.none){
            shockwaveSound.at(cx, cy, Mathf.random(0.86f, 0.96f), shockwaveSoundVolume);
        }
        if(detonateSound != null && detonateSound != Sounds.none){
            detonateSound.at(cx, cy, Mathf.random(0.84f, 0.96f), detonateSoundVolume);
        }

        if(resonanceRadius <= 0f) return;

        Units.nearbyEnemies(b.team, cx - resonanceRadius, cy - resonanceRadius, resonanceRadius * 2f, resonanceRadius * 2f, other -> {
            if(other.dead || !other.isValid() || !other.hittable()) return;
            if(other.isFlying() && !collidesAir) return;
            if(!other.isFlying() && !collidesGround) return;
            if(!other.within(cx, cy, resonanceRadius + other.hitSize * 0.5f)) return;

            if(other.hasEffect(GalaxyStatusEffects.fieldDissonance)){
                other.damagePierce(resonanceDamage * mult, true);
                other.apply(GalaxyStatusEffects.fieldDissonance, refreshDissonanceDuration);
                GalaxyFx.forcedResonanceTargetRing.at(other.x, other.y, other.hitSize * 0.65f + 6f, waveColor);
            }else if(resonanceSplashDamage > 0f){
                other.damage(resonanceSplashDamage * mult);
                if(splashDissonanceDuration > 0f){
                    other.apply(GalaxyStatusEffects.fieldDissonance, splashDissonanceDuration);
                }
            }

            if(!other.dead && other.isValid() && resonanceSlowDuration > 0f
                && !other.isImmune(GalaxyStatusEffects.resonanceStagger)){
                other.apply(GalaxyStatusEffects.resonanceStagger, resonanceSlowDuration);
                other.vel.scl(0.1f);
            }
        });
    }
}
