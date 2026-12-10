package galaxy.entities.bullet;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;

public class LineLaserBulletType extends BulletType{
    public Color[] colors = {Color.valueOf("7b68ee55"), Color.valueOf("00ffff"), Color.valueOf("6495ed")};
    public float[] tscales = {1.5f, 1f, 0.825f, 0.2f};
    public float[] lenscales = {1f, 1.25f, 1.4f, 1.45f};
    public float[] strokes = {1.5f, 1f, 0.25f};
    public float length = 350f;
    public float widthScale = 7f;
    /** 0 = single instant hit on init; > 0 = collide every N ticks. */
    public float damageInterval = 0f;
    public boolean largeHit = false;
    public boolean shrinkWithFout = false;
    public boolean pulseWidth = false;
    public float autoAimRange = 0f;
    public float continuousShake = 0f;

    public LineLaserBulletType(float damage){
        super(0.0001f, damage);
        hitSize = 10f;
        lifetime = 30f;
        pierce = true;
        pierceBuilding = true;
        collides = false;
        collidesTiles = false;
        hittable = false;
        absorbable = false;
        keepVelocity = false;
        despawnEffect = Fx.none;
        impact = false;
    }

    @Override
    protected float calculateRange(){
        return Math.max(length, autoAimRange);
    }

    @Override
    public void init(){
        super.init();
        drawSize = Math.max(drawSize, length * 2f + 60f);
    }

    @Override
    public void init(Bullet b){
        super.init(b);
        if(damageInterval <= 0f){
            float ang = resolveAngle(b);
            if(autoAimRange <= 0f || findAutoTarget(b) != null){
                Damage.collideLine(b, b.team, b.x, b.y, ang, length, largeHit);
            }
        }
    }

    @Override
    public void update(Bullet b){
        if(damageInterval > 0f && b.timer(1, damageInterval)){
            float ang = resolveAngle(b);
            if(autoAimRange <= 0f || findAutoTarget(b) != null){
                Damage.collideLine(b, b.team, b.x, b.y, ang, length, largeHit);
            }
        }
        if(continuousShake > 0f){
            Effect.shake(continuousShake, continuousShake, b);
        }
    }

    private Teamc findAutoTarget(Bullet b){
        return Units.closestTarget(b.team, b.x, b.y, autoAimRange);
    }

    private float resolveAngle(Bullet b){
        if(autoAimRange > 0f){
            Teamc target = findAutoTarget(b);
            if(target != null) return b.angleTo(target);
        }
        return b.rotation();
    }

    @Override
    public void draw(Bullet b){
        if(autoAimRange > 0f && findAutoTarget(b) == null) return;

        float ang = resolveAngle(b);
        float baseLen = shrinkWithFout ? length * b.fout() : length * Mathf.curve(b.fin(), 0f, 0.2f);
        float pulse = pulseWidth ? Mathf.absin(Time.time, 0.8f, 1.5f) : 0f;

        for(int s = 0; s < colors.length; s++){
            Color c = colors[s];
            if(pulseWidth){
                Draw.color(Tmp.c1.set(c).mul(1f + Mathf.absin(Time.time, 1f, 0.1f)));
            }else{
                Draw.color(c);
            }
            float sMul = s < strokes.length ? strokes[s] : strokes[strokes.length - 1];
            for(int i = 0; i < tscales.length; i++){
                float lenMul = i < lenscales.length ? lenscales[i] : lenscales[lenscales.length - 1];
                Lines.stroke((widthScale + pulse) * b.fout() * sMul * tscales[i]);
                Lines.lineAngle(b.x, b.y, ang, baseLen * lenMul);
            }
        }
        Drawf.light(b.x, b.y, b.x + Angles.trnsx(ang, baseLen), b.y + Angles.trnsy(ang, baseLen), widthScale * 2f * b.fout(), colors[0], 0.6f);
        Draw.reset();
    }
}
