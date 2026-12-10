package galaxy.entities.bullet;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;

/**
 * Hexagonal bullet-absorbing psionic shield projectile spawned by PsionicShieldWall.
 */
public class PsionicShieldBulletType extends BulletType{
    public float baseRadius = 180f;
    public Color shieldColor = Color.valueOf("9400d3");

    public PsionicShieldBulletType(){
        super(0f, 0f);
        lifetime = 80f;
        pierce = true;
        collides = false;
        hittable = false;
        absorbable = false;
        keepVelocity = false;
        despawnEffect = Fx.none;
        hitEffect = Fx.none;
        shootEffect = Fx.none;
        smokeEffect = Fx.none;
    }

    @Override
    public void init(){
        super.init();
        drawSize = baseRadius * 2.5f;
    }

    private float radiusFor(Bullet b){
        float scale = b.data instanceof Float ? (Float)b.data : 1f;
        return baseRadius * scale;
    }

    @Override
    public void update(Bullet b){
        float r = radiusFor(b) * b.fout();
        if(r <= 1f) return;
        Groups.bullet.intersect(b.x - r, b.y - r, r * 2f, r * 2f, other -> {
            if(other.team != b.team && other.type.absorbable
                && Intersector.isInsideHexagon(b.x, b.y, r * 2f, other.x, other.y)){
                other.absorb();
                hitEffect.at(other.x, other.y);
            }
        });
    }

    @Override
    public void draw(Bullet b){
        float maxR = radiusFor(b) * 0.525f;
        Draw.color(shieldColor);
        Lines.stroke(b.fout() * 3f);
        Lines.poly(b.x, b.y, 6, maxR * b.fin() * b.fin());
        Draw.alpha(b.fout() * b.fout() * 0.3f);
        Lines.poly(b.x, b.y, 6, maxR * b.fin() * b.fin());
        Fill.poly(b.x, b.y, 6, maxR * b.fout() * b.fout());
        Draw.reset();
    }
}
