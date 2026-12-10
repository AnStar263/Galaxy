package galaxy.entities.bullet;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * Custom homing missile / energy orb with optional lightning trails, custom FX trails,
 * custom geometric draw modes, and Eradicator-style target-lock laser beams.
 */
public class HomingTrailMissileBulletType extends MissileBulletType{
    public float homingDelay = 20f;
    public float customHomingRange = 720f;
    public float customHomingSlerp = 0.1f;

    public float trailTick = 4f;
    public Effect customTrailEffect = Fx.none;

    public boolean emitLightning = false;
    public float lightningTick = 4f;
    public Color arcColor = Color.valueOf("f99e76");
    public float arcDamage = 45f;
    public int arcLength = 4;
    public float arcAngleOffset = 3f;

    /** Eradicator lock-on laser beam + reticle + tick damage. */
    public boolean lockBeamMode = false;

    /** Optional geometric draw mode instead of sprite. */
    public int drawPolySides = 0;
    public float drawPolyRadius = 0f;
    public boolean drawOrb = false;
    public float orbOuterRadius = 7f;
    public float orbInnerRadius = 3.725f;

    /** Optional sub-bullet spawning while flying (used by Spreader). */
    public @Nullable BulletType spawnBullet = null;
    public float spawnInterval = 20f;
    public Effect spawnEffect = Fx.none;

    public HomingTrailMissileBulletType(float speed, float damage, String sprite){
        super(speed, damage, sprite);
        // Disable built-in homing so our exact delayed slerp homing controls steering cleanly.
        homingPower = 0f;
        trailChance = 0f;
        trailEffect = Fx.none;
    }

    public HomingTrailMissileBulletType(float speed, float damage){
        this(speed, damage, "missile");
    }

    @Override
    public void update(Bullet b){
        if(emitLightning && b.timer(1, lightningTick)){
            Lightning.create(b.team, arcColor, arcDamage, b.x, b.y, b.rotation() + arcAngleOffset, arcLength);
            if(customTrailEffect != Fx.none){
                customTrailEffect.at(b.x, b.y, b.rotation());
            }
        }else if(!emitLightning && customTrailEffect != Fx.none && b.timer(1, trailTick)){
            customTrailEffect.at(b.x, b.y, b.rotation());
        }

        if(spawnBullet != null && b.timer(2, spawnInterval)){
            if(spawnEffect != Fx.none) spawnEffect.at(b.x, b.y, b.rotation());
            spawnBullet.create(b, b.team, b.x, b.y, b.rotation());
        }

        if(customHomingRange > 0f && b.time >= homingDelay){
            Teamc target = Units.closestTarget(b.team, b.x, b.y, customHomingRange);
            if(target != null){
                b.vel.setAngle(Mathf.slerpDelta(b.vel.angle(), b.angleTo(target), customHomingSlerp));
                if(lockBeamMode && Angles.angleDist(b.angleTo(target), b.rotation()) < 30f && b.timer(3, 2f)){
                    Damage.damage(b.team, target.x(), target.y(), 6f, 15f);
                    Lightning.create(b.team, arcColor, 2f, target.x(), target.y(), Mathf.random(360f), Mathf.random(2, 4));
                }
            }
        }
    }

    @Override
    public void draw(Bullet b){
        if(drawOrb){
            Draw.color(backColor);
            Fill.circle(b.x, b.y, orbOuterRadius);
            Draw.color(frontColor);
            Fill.circle(b.x, b.y, orbInnerRadius);
            Draw.reset();
            return;
        }
        if(drawPolySides > 0){
            Draw.color(frontColor);
            Fill.poly(b.x, b.y, drawPolySides, drawPolyRadius);
            Draw.reset();
            return;
        }

        if(lockBeamMode){
            Draw.color(backColor);
            Lines.stroke(b.fout() * 4f);
            Lines.poly(b.x, b.y, 24, 32f);
            Teamc target = Units.closestTarget(b.team, b.x, b.y, 450f);
            if(target != null){
                if(Angles.angleDist(b.angleTo(target), b.rotation()) < 30f){
                    Drawf.laser(Core.atlas.find("minelaser"), Core.atlas.find("minelaser-end"),
                        b.x, b.y, target.x(), target.y(), 1.25f);
                }
                float tM = Time.time * 1.5f;
                Draw.color(backColor);
                Drawf.tri(target.x(), target.y(), 5f, 15f, 180f - tM);
                Drawf.tri(target.x(), target.y(), 5f, 15f, -tM);
                Drawf.tri(target.x(), target.y(), 5f, 15f, 90f + tM);
                Drawf.tri(target.x(), target.y(), 5f, 15f, 270f + tM);
            }
            Draw.reset();
            return;
        }

        super.draw(b);
    }
}
