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
import galaxy.graphics.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.blocks.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.meta.*;

/**
 * Reworked 3x3 Psionic Shield Wall ("灵能盾墙"):
 * - Projects an always-on medium hexagonal force field (native {@link ExplosionShield}, intercepting
 *   both enemy bullets and explosions) powered by grid electricity, with optional Psionic Fluid boost.
 * - Absorbed shield damage charges an internal psionic capacitor; upon reaching 100% charge, emits
 *   a Resonance Dissonance Wave dealing area damage and applying Field Dissonance.
 * - Upon shield shatter, discharges all remaining stored charge into a stronger Overload Backlash
 *   Wave before entering a rebuild cooldown.
 * - Can be passively amplified (non-stacking) by nearby {@link PsionicWallUpgrader} towers.
 */
public class PsionicShieldWall extends Wall{
    public static final Stat shieldCapacityStat = new Stat("galaxy-psionic-shield-capacity", StatCat.general);
    public static final Stat shieldWaveStat = new Stat("galaxy-psionic-shield-wave", StatCat.general);
    public static final Stat shieldOverloadStat = new Stat("galaxy-psionic-shield-overload", StatCat.general);

    /** Base hexagonal shield parameters (3x3 front-line heavy shield wall). */
    public float shieldRadius = 64f;          // 8 tiles
    public float shieldHealth = 2400f;        // base max shield HP
    public float shieldRegen = 2f;            // 120/s base shield recovery while intact
    public float brokenCooldown = 600f;       // 10s rebuild cooldown after shatter
    public int shieldSides = 6;
    public float powerUse = 3f;               // 180/s power upkeep

    /** Optional Psionic Fluid boost (4/s): +50% shield HP, +60% shield regen. */
    public float psionicBoostUse = 4f / 60f;
    public float fluidShieldBonus = 0.50f;
    public float fluidRegenBonus = 0.60f;

    /** Non-stacking aura bonuses granted by an active PsionicWallUpgrader in range. */
    public float ampShieldBonus = 0.35f;
    public float ampRegenBonus = 0.35f;
    public float ampChargeBonus = 0.35f;
    public float ampWaveDamageBonus = 0.35f;
    public float ampWaveRadiusBonus = 16f;    // +2 tiles

    /** Psionic charge accumulation & Resonance Dissonance Wave parameters. */
    public float chargeThreshold = 900f;      // damage absorbed per full-charge pulse
    public float chargeDecayDelay = 360f;     // 6s out of combat before gentle decay
    public float chargeDecayPerTick = 0.75f;  // 45/s decay after idle grace
    public float waveCooldownTicks = 20f;     // anti-double-trigger guard
    public float waveRadius = 120f;           // 15 tiles
    public float waveDamage = 180f;
    public float waveDissonanceTicks = 300f;  // 5s Field Dissonance
    public float waveKnockback = 180f;

    /** Shield-break Overload Backlash Wave parameters. */
    public float overloadWaveRadius = 144f;   // 18 tiles
    public float overloadBaseDamage = 220f;
    public float overloadChargeDamage = 240f; // +0..240 scaled by remaining charge -> 220..460 base
    public float overloadDissonanceTicks = 420f; // 7s Field Dissonance
    public float overloadStaggerTicks = 21f;  // 0.35s brief stagger on overload shatter
    public float overloadKnockback = 280f;

    public Effect absorbEffect = GalaxyFx.psionicAbsorb;
    public Effect shieldBreakEffect = Fx.shieldBreak;
    public Sound shieldHitSound = Sounds.shieldHit;
    public Sound waveSound = Sounds.shieldWave;
    public Sound shieldBreakSound = Sounds.shieldBreakSmall;
    public Sound overloadSound = Sounds.shockwaveTower;

    public Color shieldBaseColor = Color.valueOf("82d4ff");
    public Color shieldChargedColor = Color.valueOf("c88eff");
    public Color coreHotColor = Color.valueOf("eef8ff");
    public TextureRegion glowRegion;

    private final Color tmpCol = new Color();

    public PsionicShieldWall(String name){
        super(name);
        update = true;
        flashHit = true;
        flashColor = Color.valueOf("c88eff");
        hasPower = true;
        consumesPower = true;
        hasLiquids = true;
        liquidCapacity = 30f;
        outputsLiquid = false;
        flags = EnumSet.of(BlockFlag.shield);
        clipSize = overloadWaveRadius * 2.5f;

        consumePower(powerUse);
        consumeLiquid(GalaxyLiquids.psionicFluid, psionicBoostUse).boost();
    }

    @Override
    public void init(){
        clipSize = Math.max(clipSize, Math.max(shieldRadius, overloadWaveRadius + ampWaveRadiusBonus) * 2.5f);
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

        stats.add(shieldCapacityStat, Core.bundle.format(
            "galaxy.psionic.stat.shield",
            Math.round(shieldHealth),
            Strings.autoFixed(shieldRadius / Vars.tilesize, 1),
            Math.round(shieldRegen * 60f),
            Math.round(brokenCooldown / 60f)
        ));
        stats.add(shieldWaveStat, Core.bundle.format(
            "galaxy.psionic.stat.wave",
            Math.round(chargeThreshold),
            Math.round(waveDamage),
            Strings.autoFixed(waveRadius / Vars.tilesize, 1),
            Math.round(waveDissonanceTicks / 60f)
        ));
        stats.add(shieldOverloadStat, Core.bundle.format(
            "galaxy.psionic.stat.overload",
            Math.round(overloadBaseDamage),
            Math.round(overloadBaseDamage + overloadChargeDamage),
            Strings.autoFixed(overloadWaveRadius / Vars.tilesize, 1),
            Math.round(overloadDissonanceTicks / 60f)
        ));

        stats.remove(Stat.booster);
        stats.add(Stat.booster, table -> {
            table.row();
            table.table(Styles.grayPanel, box -> {
                box.left().margin(6f, 10f, 6f, 10f);
                box.image(GalaxyLiquids.psionicFluid.uiIcon).size(26f).padRight(6f);
                box.add(GalaxyLiquids.psionicFluid.localizedName).color(Color.white).padRight(8f);
                box.add(Strings.autoFixed(psionicBoostUse * 60f, 1) + StatUnit.perSecond.localized())
                    .color(Color.lightGray).padRight(10f);
                box.add(Core.bundle.format(
                    "galaxy.psionic.stat.fluid-boost",
                    Math.round(fluidShieldBonus * 100f),
                    Math.round(fluidRegenBonus * 100f)
                )).color(Pal.accent);
            }).left().padTop(2f);
        });
    }

    @Override
    public void setBars(){
        super.setBars();

        addBar("psionic-shield", (PsionicShieldWallBuild b) -> new Bar(
            () -> {
                if(b.broken){
                    return Core.bundle.format(
                        "galaxy.psionic.bar.broken",
                        Strings.fixed(b.brokenTimer / 60f, 1)
                    );
                }
                return Core.bundle.format(
                    "galaxy.psionic.bar.shield",
                    Math.round(b.remainingShield()),
                    Math.round(b.maxShieldHealth())
                );
            },
            () -> b.broken
                ? Pal.remove
                : tmpCol.set(shieldBaseColor).lerp(shieldChargedColor, b.chargeRatio() * 0.55f),
            () -> {
                if(b.broken){
                    return brokenCooldown > 0f ? Mathf.clamp(1f - b.brokenTimer / brokenCooldown) : 0f;
                }
                float max = b.maxShieldHealth();
                return max > 0f ? Mathf.clamp(b.remainingShield() / max) : 0f;
            }
        ));

        addBar("psionic-charge", (PsionicShieldWallBuild b) -> new Bar(
            () -> Core.bundle.format(
                "galaxy.psionic.bar.charge",
                Math.round(b.chargeRatio() * 100f)
            ),
            () -> tmpCol.set(shieldBaseColor).lerp(shieldChargedColor, 0.35f + 0.65f * b.chargeRatio()),
            b::chargeRatio
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        float cx = x * Vars.tilesize + offset;
        float cy = y * Vars.tilesize + offset;
        Drawf.dashCircle(cx, cy, shieldRadius, shieldBaseColor);
        Draw.color(shieldChargedColor, 0.38f);
        Lines.stroke(1.1f);
        Lines.dashCircle(cx, cy, waveRadius);
        Draw.reset();
    }

    public class PsionicShieldWallBuild extends WallBuild implements ExplosionShield{
        public float shieldBuildup = 0f;
        public boolean broken = false;
        public float brokenTimer = 0f;
        public float charge = 0f;
        public float timeSinceAbsorb = 0f;
        public float waveCooldown = 0f;

        /** Smoothly tracked optional Psionic Fluid boost [0, 1]. */
        public float fluidBoostWarmup = 0f;
        /** Non-stacking highest active PsionicWallUpgrader aura factor [0, 1]. */
        public float amplifierFactor = 0f;
        public float amplifierTimer = 0f;
        /** Smooth visual state. */
        public float radScale = 0f;
        public float shieldHit = 0f;
        public float waveFlash = 0f;

        private final Cons<Bullet> shieldConsumer = bullet -> {
            if(bullet.team != team && bullet.type.absorbable && !bullet.absorbed && !broken){
                float r = realRadius();
                if(r > 1f && Intersector.isInRegularPolygon(shieldSides, x, y, r, 0f, bullet.x, bullet.y)){
                    bullet.absorb();
                    shieldHitSound.at(bullet.x, bullet.y, 1f + Mathf.range(0.1f), 0.72f);
                    if(absorbEffect != null){
                        absorbEffect.at(bullet.x, bullet.y);
                    }
                    shieldHit = 1f;
                    absorbShieldDamage(bullet.type.shieldDamage(bullet));
                }
            }
        };

        /** Called by nearby PsionicWallUpgrader towers; strictly non-stacking (keeps highest factor). */
        public void applyAmplifierPulse(float factor){
            float f = Mathf.clamp(factor, 0f, 1f);
            if(f > 0.01f){
                amplifierFactor = Math.max(amplifierFactor, f);
                amplifierTimer = 28f;
            }
        }

        public boolean isAmplified(){
            return amplifierTimer > 0f && amplifierFactor > 0.01f;
        }

        public float activeAmpFactor(){
            return isAmplified() ? amplifierFactor : 0f;
        }

        public float maxShieldHealth(){
            return shieldHealth * (1f + fluidShieldBonus * fluidBoostWarmup + ampShieldBonus * activeAmpFactor());
        }

        public float remainingShield(){
            if(broken) return 0f;
            return Math.max(0f, maxShieldHealth() - shieldBuildup);
        }

        public float chargeRatio(){
            return chargeThreshold > 0f ? Mathf.clamp(charge / chargeThreshold) : 0f;
        }

        public float realRadius(){
            return shieldRadius * radScale;
        }

        @Override
        public boolean shouldConsume(){
            return enabled;
        }

        public void absorbShieldDamage(float dmg){
            if(broken || dmg <= 0f) return;

            timeSinceAbsorb = 0f;
            float amp = activeAmpFactor();
            float gainMul = 1f + ampChargeBonus * amp;
            charge = Math.min(chargeThreshold * 1.25f, charge + dmg * gainMul);

            float maxHp = maxShieldHealth();
            shieldBuildup += dmg;

            if(shieldBuildup >= maxHp){
                shatterShield();
                return;
            }

            if(charge >= chargeThreshold && waveCooldown <= 0f){
                triggerDissonanceWave();
            }
        }

        private void triggerDissonanceWave(){
            float amp = activeAmpFactor();
            float rad = waveRadius + ampWaveRadiusBonus * amp;
            float dmg = waveDamage * (1f + ampWaveDamageBonus * amp);

            charge = Math.max(0f, charge - chargeThreshold);
            waveCooldown = waveCooldownTicks;
            waveFlash = 1f;

            if(GalaxyFx.psionicShieldWave != null){
                GalaxyFx.psionicShieldWave.at(x, y, rad, shieldChargedColor);
            }
            if(waveSound != null){
                waveSound.at(x, y, 1.0f + Mathf.range(0.06f), 0.78f);
            }

            applyWaveToEnemies(rad, dmg, waveDissonanceTicks, 0f, waveKnockback);
        }

        private void shatterShield(){
            float amp = activeAmpFactor();
            float chargeFrac = chargeRatio();
            float rad = overloadWaveRadius + ampWaveRadiusBonus * amp;
            float dmg = (overloadBaseDamage + overloadChargeDamage * chargeFrac) * (1f + ampWaveDamageBonus * amp);

            float visualR = Math.max(realRadius(), shieldRadius * 0.65f);
            if(shieldBreakEffect != null){
                shieldBreakEffect.at(x, y, visualR, shieldChargedColor);
            }
            if(GalaxyFx.psionicShieldOverload != null){
                GalaxyFx.psionicShieldOverload.at(x, y, rad, shieldChargedColor);
            }
            if(shieldBreakSound != null){
                shieldBreakSound.at(x, y);
            }
            if(overloadSound != null){
                overloadSound.at(x, y, 0.96f, 0.85f);
            }

            broken = true;
            brokenTimer = brokenCooldown;
            shieldBuildup = 0f;
            charge = 0f;
            waveFlash = 1.2f;

            applyWaveToEnemies(rad, dmg, overloadDissonanceTicks, overloadStaggerTicks, overloadKnockback);
        }

        private void applyWaveToEnemies(float rad, float dmg, float dissonanceTicks, float staggerTicks, float knockback){
            if(team == null) return;
            Units.nearbyEnemies(team, x, y, rad, u -> {
                if(u == null || u.dead || !u.isAdded()) return;
                if(!u.within(x, y, rad + u.hitSize * 0.5f)) return;

                u.damage(dmg);
                if(GalaxyStatusEffects.fieldDissonance != null && dissonanceTicks > 0f){
                    u.apply(GalaxyStatusEffects.fieldDissonance, dissonanceTicks);
                }
                if(GalaxyStatusEffects.resonanceStagger != null && staggerTicks > 0f){
                    u.apply(GalaxyStatusEffects.resonanceStagger, staggerTicks);
                }
                if(knockback > 0f){
                    Tmp.v1.set(u.x - x, u.y - y);
                    if(Tmp.v1.isZero(0.01f)) Tmp.v1.trns(Mathf.random(360f), 1f);
                    else Tmp.v1.nor();
                    u.impulse(Tmp.v1.scl(knockback));
                }
                if(GalaxyFx.psionicHitSmall != null){
                    GalaxyFx.psionicHitSmall.at(u.x, u.y, u.angleTo(x, y) + 180f);
                }
            });
        }

        @Override
        public void updateTile(){
            super.updateTile();

            float d = delta();
            if(waveCooldown > 0f) waveCooldown = Math.max(0f, waveCooldown - d);
            if(shieldHit > 0f) shieldHit = Math.max(0f, shieldHit - d / 10f);
            if(waveFlash > 0f) waveFlash = Math.max(0f, waveFlash - d / 24f);

            if(amplifierTimer > 0f){
                amplifierTimer -= d;
                if(amplifierTimer <= 0f){
                    amplifierTimer = 0f;
                    amplifierFactor = 0f;
                }
            }

            float targetFluid = (enabled && efficiency > 0.01f) ? Mathf.clamp(optionalEfficiency) : 0f;
            fluidBoostWarmup = Mathf.approachDelta(fluidBoostWarmup, targetFluid, 0.04f);

            float eff = enabled ? Mathf.clamp(efficiency) : 0f;
            float amp = activeAmpFactor();

            if(broken){
                if(eff > 0.01f){
                    float rebuildMul = 1f + 0.35f * fluidBoostWarmup + 0.25f * amp;
                    brokenTimer -= d * eff * rebuildMul;
                    if(brokenTimer <= 0f){
                        broken = false;
                        brokenTimer = 0f;
                        shieldBuildup = 0f;
                    }
                }
            }else if(eff > 0.01f){
                if(shieldBuildup > 0f){
                    float regenMul = 1f + fluidRegenBonus * fluidBoostWarmup + ampRegenBonus * amp;
                    shieldBuildup = Math.max(0f, shieldBuildup - shieldRegen * regenMul * eff * d);
                }
                if(charge >= chargeThreshold && waveCooldown <= 0f){
                    triggerDissonanceWave();
                }
            }

            // Gentle out-of-combat charge decay so unused energy bleeds off cleanly between waves
            timeSinceAbsorb += d;
            if(timeSinceAbsorb > chargeDecayDelay && charge > 0f){
                charge = Math.max(0f, charge - chargeDecayPerTick * d);
            }

            // Keep shieldBuildup clamped if maxShieldHealth drops after fluid/amp fades
            if(!broken){
                float maxHp = maxShieldHealth();
                if(shieldBuildup > maxHp - 1f){
                    shieldBuildup = Math.max(0f, maxHp - 1f);
                }
            }

            float targetRad = (!broken && enabled && eff > 0.01f) ? eff : 0f;
            radScale = Mathf.lerpDelta(radScale, targetRad, 0.12f);

            float r = realRadius();
            if(!broken && r > 1f && Groups.bullet != null){
                Groups.bullet.intersect(x - r, y - r, r * 2f, r * 2f, shieldConsumer);
            }
        }

        @Override
        public boolean absorbExplosion(float ex, float ey, float damage){
            float r = realRadius();
            if(!broken && r > 1f && Intersector.isInRegularPolygon(shieldSides, x, y, r, 0f, ex, ey)){
                if(absorbEffect != null){
                    absorbEffect.at(ex, ey);
                }
                shieldHit = 1f;
                absorbShieldDamage(damage);
                return true;
            }
            return false;
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            float amp = activeAmpFactor();
            Drawf.dashCircle(x, y, shieldRadius, broken ? Pal.remove : shieldBaseColor);
            Draw.color(shieldChargedColor, 0.45f);
            Lines.stroke(1.1f);
            Lines.dashCircle(x, y, waveRadius + ampWaveRadiusBonus * amp);
            Draw.reset();
        }

        @Override
        public void draw(){
            super.draw();

            float prevZ = Draw.z();
            float ch = chargeRatio();
            float activeAlpha = broken ? 0f : Mathf.clamp(radScale);

            // 1. Block psionic core & charge luminescence on Layer.blockAdditive
            if(activeAlpha > 0.02f || ch > 0.02f || waveFlash > 0.02f){
                Draw.z(Layer.blockAdditive);
                Draw.blend(Blending.additive);

                float pulse = 0.88f + 0.12f * Mathf.sin(Time.time + (id & 0xFF) * 9f, 10f - 4f * ch, 1f);
                Color coreCol = Tmp.c1.set(shieldBaseColor).lerp(shieldChargedColor, ch).lerp(coreHotColor, Math.min(1f, waveFlash * 0.7f));

                if(glowRegion != null && glowRegion.found()){
                    float gAlpha = (0.18f * activeAlpha + 0.62f * ch + 0.35f * waveFlash) * pulse;
                    Draw.color(coreCol, Mathf.clamp(gAlpha, 0f, 0.92f));
                    Draw.rect(glowRegion, x, y);
                }else{
                    // Clean procedural central core crystal & charge-progress hex ring (works seamlessly on current sprite)
                    float coreRad = 3.2f + 1.8f * ch + 1.4f * waveFlash;
                    Draw.color(coreCol, Mathf.clamp((0.28f * activeAlpha + 0.58f * ch + 0.35f * waveFlash) * pulse, 0f, 0.95f));
                    Fill.poly(x, y, 4, coreRad, 45f);

                    Draw.color(Color.white, Mathf.clamp((0.18f * activeAlpha + 0.48f * ch + 0.40f * waveFlash) * pulse, 0f, 0.90f));
                    Fill.poly(x, y, 4, coreRad * 0.52f, 45f);

                    if(ch > 0.02f || isAmplified()){
                        Lines.stroke(0.9f + 0.7f * ch);
                        Draw.color(coreCol, Mathf.clamp((0.22f + 0.58f * ch) * pulse, 0f, 0.85f));
                        Lines.poly(x, y, 6, 7.6f + 1.4f * ch, Time.time * (0.4f + 0.8f * ch));
                    }
                }

                Draw.blend();
                Draw.color();
            }

            // 2. Native hexagonal force field on Layer.shields
            float r = realRadius();
            if(r > 0.5f){
                tmpCol.set(shieldBaseColor).lerp(shieldChargedColor, ch * 0.75f);
                if(team != null){
                    tmpCol.lerp(team.color, 0.20f);
                }
                Draw.color(tmpCol, Color.white, Mathf.clamp(shieldHit));
                if(Vars.renderer != null && Vars.renderer.animateShields){
                    Draw.z(Layer.shields + 0.001f * shieldHit);
                    Fill.poly(x, y, shieldSides, r, 0f);
                }else{
                    Draw.z(Layer.shields);
                    Lines.stroke(1.5f);
                    Draw.alpha(0.10f + 0.07f * ch + 0.08f * Mathf.clamp(shieldHit));
                    Fill.poly(x, y, shieldSides, r, 0f);
                    Draw.alpha(0.85f + 0.15f * ch);
                    Lines.poly(x, y, shieldSides, r, 0f);
                }
                Draw.reset();
            }

            Draw.z(prevZ);
        }

        @Override
        public void drawLight(){
            super.drawLight();
            float ch = chargeRatio();
            float str = broken ? 0.12f : (0.35f + 0.45f * ch + 0.25f * waveFlash) * radScale;
            if(str > 0.02f){
                Color c = Tmp.c1.set(shieldBaseColor).lerp(shieldChargedColor, ch);
                Drawf.light(x, y, 36f + 24f * ch, c, 0.55f * Mathf.clamp(str, 0f, 1f));
            }
        }

        @Override
        public byte version(){
            return 2;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(shieldBuildup);
            write.bool(broken);
            write.f(brokenTimer);
            write.f(charge);
            write.f(fluidBoostWarmup);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision < 2){
                // Legacy v0 PsionicShieldWallBuild layout: (int level, boolean hpUpgraded, boolean counterUpgraded)
                read.i();
                read.bool();
                read.bool();
                shieldBuildup = 0f;
                broken = false;
                brokenTimer = 0f;
                charge = 0f;
                fluidBoostWarmup = 0f;
            }else{
                shieldBuildup = Math.max(0f, read.f());
                broken = read.bool();
                brokenTimer = Math.max(0f, read.f());
                charge = Math.max(0f, read.f());
                fluidBoostWarmup = Mathf.clamp(read.f(), 0f, 1f);
            }
        }
    }
}
