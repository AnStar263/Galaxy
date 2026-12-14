package galaxy.world.blocks.defense;

import arc.*;
import arc.audio.*;
import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.blocks.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Adaptive Phase Armor Wall:
 * - Consumes Psionic Fluid continuously (higher DR -> higher fluid consumption, peaking at 75% DR).
 * - Damage reduction scales dynamically from 10% up to 75% based on hit count inside a 3s window.
 * - Requires a high incoming hit rate (32 hits / 3s) to reach maximum 75% DR.
 * - Upon reaching 75% DR (if off cooldown), projects a small-radius 900-HP hexagonal force field
 *   that consumes power continuously; it vanishes 5s after attacks stop, and if broken (900 damage
 *   absorbed) it enters an 8s cooldown before it can deploy again.
 */
public class AdaptiveArmorWall extends Wall{
    public static final Stat damageReductionStat = new Stat("galaxy-damage-reduction", StatCat.general);
    public static final Stat psionicScaleStat = new Stat("galaxy-psionic-scale", StatCat.general);
    public static final Stat shieldProjStat = new Stat("galaxy-shield-projection", StatCat.general);

    public float minReduction = 0.10f;
    public float maxReduction = 0.75f;
    /** Sliding window duration in ticks (180 ticks = 3 seconds). */
    public float windowTicks = 180f;
    /** Hits within windowTicks required to reach maxReduction. */
    public int maxHitsInWindow = 32;

    /** Dynamic Psionic Fluid usage per tick (0.6/s at 10% DR up to 6.0/s at 75% DR). */
    public float minPsionicUse = 0.01f;
    public float maxPsionicUse = 0.10f;

    /** Small-radius finite-capacity force field activated at max DR. */
    public float shieldRadius = 48f;
    public float shieldHealth = 900f;
    public float shieldHoldTicks = 300f;
    /** Cooldown in ticks (480 ticks = 8 seconds) after the force field is depleted/broken. */
    public float shieldCooldown = 480f;
    public float shieldPowerUse = 4.5f;
    public int shieldSides = 6;
    public Effect absorbEffect = Fx.absorb;
    public Effect shieldBreakEffect = Fx.shieldBreak;
    public Sound shieldHitSound = Sounds.shieldHit;
    public Sound shieldBreakSound = Sounds.shieldBreakSmall;

    public Color lowGlowColor = Color.valueOf("ffd37f");
    public Color highGlowColor = Color.valueOf("fff4cc");
    public TextureRegion glowRegion;

    private final Color tmpGlow = new Color();

    public AdaptiveArmorWall(String name){
        super(name);
        update = true;
        flashHit = true;
        flashColor = Color.valueOf("ffe5a0");
        hasLiquids = true;
        liquidCapacity = 30f;
        outputsLiquid = false;
        hasPower = true;
        consumesPower = true;
        flags = EnumSet.of(BlockFlag.shield);
        clipSize = shieldRadius * 2.6f;

        consume(new ConsumeLiquid(GalaxyLiquids.psionicFluid, minPsionicUse){{
            multiplier = b -> ((AdaptiveArmorWallBuild)b).psionicMultiplier();
        }});

        consume(new ConsumePowerDynamic(shieldPowerUse, b -> ((AdaptiveArmorWallBuild)b).isShieldPowerActive() ? shieldPowerUse : 0f))
            .optional(true, false);
    }

    @Override
    public void init(){
        clipSize = Math.max(clipSize, shieldRadius * 2.6f);
        super.init();
    }

    @Override
    public void load(){
        super.load();
        glowRegion = Core.atlas.find(name + "-glow");
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(damageReductionStat, Core.bundle.format(
            "galaxy.adaptive.stat",
            Math.round(minReduction * 100f),
            Math.round(maxReduction * 100f),
            maxHitsInWindow,
            Math.round(windowTicks / 60f)
        ));
        stats.add(psionicScaleStat, Core.bundle.format(
            "galaxy.adaptive.psionic-stat",
            Strings.autoFixed(minPsionicUse * 60f, 1),
            Strings.autoFixed(maxPsionicUse * 60f, 1),
            Math.round(maxReduction * 100f)
        ));
        stats.add(shieldProjStat, Core.bundle.format(
            "galaxy.adaptive.shield-stat",
            Strings.autoFixed(shieldRadius / Vars.tilesize, 1),
            Math.round(shieldHealth),
            Math.round(shieldHoldTicks / 60f),
            Math.round(shieldCooldown / 60f)
        ));
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("adaptive-dr", (AdaptiveArmorWallBuild b) -> new Bar(
            () -> Core.bundle.get("galaxy.adaptive.reduction") + " " + Math.round(b.currentReduction() * 100f) + "%",
            () -> b.hasPsionic()
                ? tmpGlow.set(lowGlowColor).lerp(highGlowColor, b.adaptationRatio())
                : Color.darkGray,
            () -> maxReduction > 0f ? b.currentReduction() / maxReduction : 0f
        ));
        addBar("adaptive-shield", (AdaptiveArmorWallBuild b) -> new Bar(
            () -> {
                if(b.shieldActive){
                    return Core.bundle.format(
                        "galaxy.adaptive.shield-active",
                        Math.round(b.remainingShield()),
                        Math.round(shieldHealth),
                        Strings.autoFixed(b.shieldTimer / 60f, 1)
                    );
                }
                if(b.shieldCooldownTimer > 0f){
                    return Core.bundle.format(
                        "galaxy.adaptive.shield-cooldown",
                        Strings.autoFixed(b.shieldCooldownTimer / 60f, 1)
                    );
                }
                return Core.bundle.get("galaxy.adaptive.shield-idle");
            },
            () -> b.shieldCooldownTimer > 0f && !b.shieldActive
                ? Pal.remove
                : tmpGlow.set(lowGlowColor).lerp(highGlowColor, 0.65f),
            () -> {
                if(b.shieldActive && shieldHealth > 0f){
                    return Mathf.clamp(b.remainingShield() / shieldHealth);
                }
                if(b.shieldCooldownTimer > 0f && shieldCooldown > 0f){
                    return Mathf.clamp(1f - b.shieldCooldownTimer / shieldCooldown);
                }
                return 0f;
            }
        ));
    }

    public class AdaptiveArmorWallBuild extends WallBuild implements ExplosionShield{
        private final float[] hitTimes = new float[64];
        private int hitHead = 0;
        private int hitCount = 0;

        public boolean shieldActive = false;
        public float shieldTimer = 0f;
        public float shieldBuildup = 0f;
        public float shieldCooldownTimer = 0f;
        public float shieldRadScale = 0f;
        public float shieldHit = 0f;
        public float visualCharge = 0f;

        private final Cons<Bullet> shieldConsumer = bullet -> {
            if(bullet.team != team && bullet.type.absorbable && !bullet.absorbed && shieldActive){
                float r = realRadius();
                if(r > 1f && Intersector.isInRegularPolygon(shieldSides, x, y, r, 0f, bullet.x, bullet.y)){
                    bullet.absorb();
                    shieldHitSound.at(bullet.x, bullet.y, 1f + Mathf.range(0.1f), 0.7f);
                    absorbEffect.at(bullet);
                    shieldHit = 1f;
                    recordHit(Time.time);
                    damageShield(bullet.type.shieldDamage(bullet));
                    if(shieldActive){
                        shieldTimer = shieldHoldTicks;
                    }
                }
            }
        };

        private void pruneHits(float now){
            if(hitCount > 0 && hitTimes[hitHead] > now){
                hitHead = 0;
                hitCount = 0;
                return;
            }
            while(hitCount > 0 && now - hitTimes[hitHead] > windowTicks){
                hitHead = (hitHead + 1) % hitTimes.length;
                hitCount--;
            }
        }

        private void recordHit(float now){
            pruneHits(now);
            if(hitCount == hitTimes.length){
                hitHead = (hitHead + 1) % hitTimes.length;
                hitCount--;
            }
            int tail = (hitHead + hitCount) % hitTimes.length;
            hitTimes[tail] = now;
            hitCount++;
        }

        public boolean hasPsionic(){
            return liquids != null && liquids.get(GalaxyLiquids.psionicFluid) > 0.001f;
        }

        public int recentHitCount(){
            pruneHits(Time.time);
            return hitCount;
        }

        public float adaptationRatio(){
            int n = recentHitCount();
            if(n <= 1) return 0f;
            return Mathf.clamp((n - 1f) / Math.max(1f, maxHitsInWindow - 1f), 0f, 1f);
        }

        public float currentReduction(){
            if(!hasPsionic()) return 0f;
            return Mathf.lerp(minReduction, maxReduction, adaptationRatio());
        }

        public float psionicMultiplier(){
            if(!hasPsionic()) return 0f;
            float base = Math.max(0.0001f, minPsionicUse);
            return Mathf.lerp(minPsionicUse, maxPsionicUse, adaptationRatio()) / base;
        }

        public boolean isShieldPowerActive(){
            return shieldActive && hasPsionic();
        }

        public float remainingShield(){
            return Math.max(0f, shieldHealth - shieldBuildup);
        }

        public void damageShield(float dmg){
            if(!shieldActive || dmg <= 0f) return;
            shieldBuildup += dmg;
            if(shieldBuildup >= shieldHealth){
                float r = Math.max(realRadius(), shieldRadius * 0.5f);
                if(shieldBreakEffect != null){
                    shieldBreakEffect.at(x, y, r, team != null ? team.color : lowGlowColor);
                }
                if(shieldBreakSound != null){
                    shieldBreakSound.at(x, y);
                }
                shieldActive = false;
                shieldTimer = 0f;
                shieldBuildup = 0f;
                shieldCooldownTimer = shieldCooldown;
            }
        }

        public float realRadius(){
            float pwr = power != null ? power.status : 0f;
            return shieldRadius * shieldRadScale * pwr;
        }

        @Override
        public float handleDamage(float amount){
            if(amount <= 0f) return 0f;
            recordHit(Time.time);
            if(!hasPsionic()){
                shieldActive = false;
                shieldTimer = 0f;
                shieldBuildup = 0f;
                return super.handleDamage(amount);
            }
            float ratio = adaptationRatio();
            if(shieldActive){
                shieldTimer = shieldHoldTicks;
            }else if(ratio >= 1f - 0.0001f && shieldCooldownTimer <= 0f){
                shieldBuildup = 0f;
                shieldActive = true;
                shieldTimer = shieldHoldTicks;
            }
            float reduction = Mathf.lerp(minReduction, maxReduction, ratio);
            visualCharge = Math.max(visualCharge, ratio);
            return super.handleDamage(amount * (1f - reduction));
        }

        @Override
        public void updateTile(){
            super.updateTile();

            if(shieldCooldownTimer > 0f){
                shieldCooldownTimer = Math.max(0f, shieldCooldownTimer - delta());
            }

            boolean hasFluid = hasPsionic();
            if(!hasFluid){
                shieldActive = false;
                shieldTimer = 0f;
                shieldBuildup = 0f;
            }else if(shieldActive){
                shieldTimer -= delta();
                if(shieldTimer <= 0f){
                    shieldActive = false;
                    shieldTimer = 0f;
                    shieldBuildup = 0f;
                }
            }

            boolean powered = power != null && power.status > 0.01f;
            float targetRad = (shieldActive && hasFluid && powered) ? 1f : 0f;
            shieldRadScale = Mathf.lerpDelta(shieldRadScale, targetRad, 0.14f);
            shieldHit = Math.max(0f, shieldHit - delta() / 10f);

            float r = realRadius();
            if(r > 1f && Groups.bullet != null){
                Groups.bullet.intersect(x - r, y - r, r * 2f, r * 2f, shieldConsumer);
            }

            float targetCharge = hasFluid ? adaptationRatio() : 0f;
            visualCharge = Mathf.approachDelta(visualCharge, targetCharge, targetCharge > visualCharge ? 0.12f : 0.03f);
        }

        @Override
        public boolean absorbExplosion(float ex, float ey, float damage){
            float r = realRadius();
            if(shieldActive && r > 1f && Intersector.isInRegularPolygon(shieldSides, x, y, r, 0f, ex, ey)){
                absorbEffect.at(ex, ey);
                shieldHit = 1f;
                recordHit(Time.time);
                damageShield(damage);
                if(shieldActive){
                    shieldTimer = shieldHoldTicks;
                }
                return true;
            }
            return false;
        }

        @Override
        public void draw(){
            super.draw();
            if(glowRegion != null && glowRegion.found() && (visualCharge > 0.01f || shieldActive)){
                float g = shieldActive ? Math.max(visualCharge, 0.85f) : visualCharge;
                Draw.blend(Blending.additive);
                tmpGlow.set(lowGlowColor).lerp(highGlowColor, g);
                Draw.color(tmpGlow, 0.18f + 0.72f * g);
                Draw.rect(glowRegion, x, y);
                Draw.blend();
                Draw.reset();
            }

            float r = realRadius();
            if(r > 0.5f){
                float prevZ = Draw.z();
                tmpGlow.set(team.color).lerp(highGlowColor, 0.55f);
                Draw.color(tmpGlow, Color.white, Mathf.clamp(shieldHit));
                if(Vars.renderer != null && Vars.renderer.animateShields){
                    Draw.z(Layer.shields + 0.001f * shieldHit);
                    Fill.poly(x, y, shieldSides, r, 0f);
                }else{
                    Draw.z(Layer.shields);
                    Lines.stroke(1.5f);
                    Draw.alpha(0.11f + 0.08f * Mathf.clamp(shieldHit));
                    Fill.poly(x, y, shieldSides, r, 0f);
                    Draw.alpha(1f);
                    Lines.poly(x, y, shieldSides, r, 0f);
                }
                Draw.reset();
                Draw.z(prevZ);
            }
        }

        @Override
        public byte version(){
            return 2;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.bool(shieldActive);
            write.f(shieldTimer);
            write.f(shieldBuildup);
            write.f(shieldCooldownTimer);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                shieldActive = read.bool();
                shieldTimer = read.f();
            }else{
                shieldActive = false;
                shieldTimer = 0f;
            }
            if(revision >= 2){
                shieldBuildup = read.f();
                shieldCooldownTimer = read.f();
            }else{
                shieldBuildup = 0f;
                shieldCooldownTimer = 0f;
            }
        }
    }
}
