package galaxy.entities.bullet;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * U5-C target-locking continuous energy beam bullet.
 */
public class BeamLockBulletType extends BulletType{
    public float lockRange = 350f;
    public float coneAngle = 30f;
    public float tickDamage = 15f;
    public float tickRadius = 6f;
    public Color arcColor = Color.valueOf("d3806a");

    public BeamLockBulletType(){
        super(0.0001f, 2f);
        lifetime = 40f;
        drawSize = 400f;
        splashDamageRadius = 40f;
        splashDamage = 50f;
        pierce = true;
        collides = false;
        hittable = false;
        absorbable = false;
        keepVelocity = false;
        shootEffect = Fx.none;
        smokeEffect = Fx.none;
        despawnEffect = Fx.none;
    }

    @Override
    protected float calculateRange(){
        return lockRange;
    }

    @Override
    public void update(Bullet b){
        Teamc target = Units.closestTarget(b.team, b.x, b.y, lockRange);
        if(target != null && Angles.angleDist(b.angleTo(target), b.rotation()) < coneAngle){
            if(b.timer(1, 2f)){
                Damage.damage(b.team, target.x(), target.y(), tickRadius, tickDamage);
                Lightning.create(b.team, arcColor, 2f, target.x(), target.y(), Mathf.random(360f), Mathf.random(2, 8));
                hitEffect.at(target.x(), target.y(), b.rotation());
            }
        }
    }

    @Override
    public void draw(Bullet b){
        Teamc target = Units.closestTarget(b.team, b.x, b.y, lockRange);
        if(target != null && Angles.angleDist(b.angleTo(target), b.rotation()) < coneAngle){
            Draw.z(Layer.bullet + 1f);
            Drawf.laser(Core.atlas.find("minelaser"), Core.atlas.find("minelaser-end"),
                b.x, b.y, target.x(), target.y(), 1.25f);
            Draw.reset();
        }
    }
}
