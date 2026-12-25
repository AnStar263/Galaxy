package galaxy.entities.bullet;

import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;

/**
 * Conductive energy pulse projectile used by the 4x4 Harmonic turret.
 *
 * When fired while the turret is supplied with optional power, every {@link #chargeShots}-th shot
 * is marked as supercharged ({@code bullet.data == Boolean.TRUE}). On its first hit against an
 * enemy unit or building, it unleashes a MOBA Statikk-Shiv style hopping conductive chain that
 * prioritizes nearby enemy units (falling back to enemy buildings), deals decaying chain damage,
 * spreads {@link #chainStatus} (Field Dissonance), and plays vanilla {@link Sounds#shootArc}.
 */
public class ConductivePulseBulletType extends BasicBulletType{
    /** Number of powered shots required to arm one conductive overload bolt. */
    public int chargeShots = 4;
    /** Maximum number of conductive hops away from the initial impact target. */
    public int chainJumps = 4;
    /** Maximum search distance per conductive hop in world units (8 units = 1 tile). */
    public float chainRange = 72f;
    /** Conductive damage dealt on the first hop. */
    public float chainDamage = 75f;
    /** Multiplicative damage falloff per subsequent hop (e.g. 0.85 -> 100%, 85%, 72%...). */
    public float chainDamageFalloff = 0.85f;
    /** Extra solo-target overload multiplier if no other enemies exist within chainRange. */
    public float soloOverloadMultiplier = 0.5f;
    /** Visual cascade delay between consecutive chain hops in ticks. */
    public float chainHopDelay = 1.4f;
    /** Visual stroke width of the primary conductive arc. */
    public float chainStroke = 3.4f;

    public Color chainColor = Color.valueOf("ffe866");
    public Color chainSecondaryColor = Color.valueOf("ffaa2b");

    /** Vivid yellow shell, core, and trail colors used for conductive lightning-charged bolts. */
    public Color overchargeBackColor = Color.valueOf("ffd23f");
    public Color overchargeFrontColor = Color.valueOf("fff9c4");
    public Color overchargeTrailColor = Color.valueOf("ffe866");

    private static final Object OVERCHARGED_SPENT = new Object();

    public StatusEffect chainStatus = StatusEffects.none;
    public float chainStatusDuration = 180f;

    public Sound chainSound = Sounds.shootArc;
    public float chainSoundVolume = 0.72f;
    public float chainSoundPitchMin = 0.96f;
    public float chainSoundPitchMax = 1.12f;

    public ConductivePulseBulletType(float speed, float damage){
        super(speed, damage);
    }

    public ConductivePulseBulletType(float speed, float damage, String bulletSprite){
        super(speed, damage, bulletSprite);
    }

    public boolean isOvercharged(Bullet b){
        return b != null && b.data == Boolean.TRUE;
    }

    public boolean isYellowBolt(Bullet b){
        return b != null && (b.data == Boolean.TRUE || b.data == OVERCHARGED_SPENT);
    }

    @Override
    public void drawTrail(Bullet b){
        if(trailLength > 0 && b.trail != null){
            float z = Draw.z();
            Draw.z(z - 0.0001f);
            b.trail.draw(isYellowBolt(b) ? overchargeTrailColor : trailColor, trailWidth);
            Draw.z(z);
        }
    }

    @Override
    public void draw(Bullet b){
        if(!isYellowBolt(b)){
            super.draw(b);
            return;
        }

        Color prevBack = backColor;
        Color prevFront = frontColor;
        backColor = overchargeBackColor;
        frontColor = overchargeFrontColor;
        try{
            super.draw(b);
        }finally{
            backColor = prevBack;
            frontColor = prevFront;
        }

        Drawf.light(b.x, b.y, width * 1.9f, overchargeTrailColor, 0.55f);
    }

    @Override
    public void removed(Bullet b){
        if(isYellowBolt(b)){
            Color prevTrail = trailColor;
            trailColor = overchargeTrailColor;
            try{
                super.removed(b);
            }finally{
                trailColor = prevTrail;
            }
            return;
        }
        super.removed(b);
    }

    @Override
    public void hitEntity(Bullet b, Hitboxc entity, float health){
        super.hitEntity(b, entity, health);
        if(isOvercharged(b)){
            b.data = OVERCHARGED_SPENT;
            Healthc primary = entity instanceof Healthc h ? h : null;
            triggerConductiveChain(b, entity.getX(), entity.getY(), primary);
        }
    }

    @Override
    public void hitTile(Bullet b, Building build, float x, float y, float initialHealth, boolean direct){
        super.hitTile(b, build, x, y, initialHealth, direct);
        if(direct && build.team != b.team && isOvercharged(b)){
            b.data = OVERCHARGED_SPENT;
            triggerConductiveChain(b, build.x, build.y, build);
        }
    }

    protected void triggerConductiveChain(Bullet b, float startX, float startY, @Nullable Healthc primaryTarget){
        if(chainJumps <= 0 || chainRange <= 0f) return;

        ObjectSet<Healthc> visited = new ObjectSet<>();
        if(primaryTarget != null){
            visited.add(primaryTarget);
        }

        // Play iconic vanilla Arc sound once at chain origin
        if(chainSound != null && chainSound != Sounds.none){
            chainSound.at(startX, startY, Mathf.random(chainSoundPitchMin, chainSoundPitchMax), chainSoundVolume);
        }
        GalaxyFx.conductiveNodeHit.at(startX, startY, b.rotation(), chainColor);

        float curX = startX;
        float curY = startY;
        float mult = b.damageMultiplier();
        int jumps = 0;

        for(int hop = 0; hop < chainJumps; hop++){
            Healthc next = findNextTarget(b, curX, curY, visited);
            if(next == null) break;

            float nextX = next.getX();
            float nextY = next.getY();

            // Respect laser/lightning-absorbing enemy walls (e.g. Plastanium Wall)
            Building absorber = Damage.findAbsorber(b.team, curX, curY, nextX, nextY);
            if(absorber != null){
                scheduleArcEffect(hop, curX, curY, absorber.x, absorber.y, Math.max(1.2f, chainStroke * 0.75f));
                jumps++;
                break;
            }

            visited.add(next);
            float hopDmg = chainDamage * Mathf.pow(chainDamageFalloff, hop) * mult;

            if(next instanceof Unit u){
                u.damage(hopDmg);
                if(chainStatus != null && chainStatus != StatusEffects.none){
                    u.apply(chainStatus, chainStatusDuration);
                }
            }else if(next instanceof Building build){
                build.damage(b.team, hopDmg * b.buildingDamageMultiplier);
            }

            float stroke = Math.max(2.2f, chainStroke * (1f - hop * 0.05f));
            scheduleArcEffect(hop, curX, curY, nextX, nextY, stroke);

            curX = nextX;
            curY = nextY;
            jumps++;
        }

        // Single-target Boss feedback: if no neighboring enemy existed, discharge a focused overload arc on primary
        if(jumps == 0){
            GalaxyFx.conductiveSoloBurst.at(startX, startY, b.rotation(), chainColor);
            if(primaryTarget != null && soloOverloadMultiplier > 0f){
                float soloDmg = chainDamage * soloOverloadMultiplier * mult;
                if(primaryTarget instanceof Unit u && !u.dead && u.isValid()){
                    u.damage(soloDmg);
                    if(chainStatus != null && chainStatus != StatusEffects.none){
                        u.apply(chainStatus, chainStatusDuration);
                    }
                }else if(primaryTarget instanceof Building build && !build.dead && build.isValid()){
                    build.damage(b.team, soloDmg * b.buildingDamageMultiplier);
                }
            }
        }
    }

    protected void scheduleArcEffect(int hop, float fromX, float fromY, float toX, float toY, float stroke){
        float delay = hop * chainHopDelay;
        Color primary = chainColor;
        Color secondary = chainSecondaryColor;
        Runnable spawn = () -> {
            GalaxyFx.conductiveArcChain.at(
                fromX, fromY, 0f, primary,
                new GalaxyFx.ConductiveArcData(toX, toY, secondary, stroke)
            );
            GalaxyFx.conductiveNodeHit.at(toX, toY, 0f, primary);
        };
        if(delay <= 0.01f){
            spawn.run();
        }else{
            Time.run(delay, spawn);
        }
    }

    /**
     * Finds the closest unvisited enemy within {@link #chainRange}, prioritizing units first
     * and falling back to buildings if no valid unit is within jump distance.
     */
    protected @Nullable Healthc findNextTarget(Bullet b, float cx, float cy, ObjectSet<Healthc> visited){
        final Unit[] bestUnit = {null};
        final float[] bestUnitDst2 = {Float.MAX_VALUE};

        Units.nearbyEnemies(b.team, cx - chainRange, cy - chainRange, chainRange * 2f, chainRange * 2f, u -> {
            if(u.dead || !u.isValid() || !u.hittable() || visited.contains(u)) return;
            if(u.isFlying() && !collidesAir) return;
            if(!u.isFlying() && !collidesGround) return;
            float maxD = chainRange + u.hitSize * 0.5f;
            float d2 = Mathf.dst2(cx, cy, u.x, u.y);
            if(d2 <= maxD * maxD && d2 < bestUnitDst2[0]){
                bestUnitDst2[0] = d2;
                bestUnit[0] = u;
            }
        });

        if(bestUnit[0] != null) return bestUnit[0];
        if(!collidesGround && !collidesTiles) return null;

        final Building[] bestBuild = {null};
        final float[] bestBuildDst2 = {Float.MAX_VALUE};

        Vars.indexer.allBuildings(cx, cy, chainRange, build -> {
            if(build.team == b.team || build.dead || !build.isValid() || visited.contains(build)) return;
            float d2 = Mathf.dst2(cx, cy, build.x, build.y);
            if(d2 < bestBuildDst2[0]){
                bestBuildDst2[0] = d2;
                bestBuild[0] = build;
            }
        });

        return bestBuild[0];
    }
}
