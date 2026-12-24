package galaxy.world.blocks.defense;

import arc.*;
import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.entities.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.*;
import mindustry.world.meta.*;

/**
 * 2x2 Standing-Wave Barrier Node (驻波屏障节点).
 *
 * <p>Pairs automatically along the 4 cardinal axes (center-to-center span {@link #minSpanTiles}..{@link #maxSpanTiles}
 * tiles) with aligned friendly nodes to project a live sinusoidal standing-wave energy curtain:</p>
 * <ul>
 *   <li><b>Optimal Wavelength Resonance</b>: spans within {@link #optimalMinSpan}..{@link #optimalMaxSpan} tiles
 *       achieve peak standing-wave coupling ({@link #optimalEfficiency}x shield efficiency, contact burn &amp;
 *       repulsion), previewed dynamically during placement.</li>
 *   <li><b>Projectile &amp; Explosion Barrier</b>: intercepts enemy absorbable bullets and nearby explosions while
 *       allowing friendly units and projectiles to pass freely. Damage splits evenly across both endpoint nodes'
 *       shield pools; breaking enters a {@link #cooldownTime} retune cooldown.</li>
 *   <li><b>Intrusion Repulsion &amp; Field Dissonance</b>: enemy units crossing or touching an active curtain
 *       receive {@link GalaxyStatusEffects#fieldDissonance} (setting up Resonance Breaker detonations!),
 *       continuous standing-wave burn, and outward normal repulsion.</li>
 *   <li><b>Optional Psionic Fluid Boost</b>: feeding {@link GalaxyLiquids#psionicFluid} boosts max shield capacity
 *       and regeneration rate by {@link #psionicShieldBoost} and shifts the wave into dual-harmonic cyan-violet.</li>
 *   <li><b>Per-Side Toggle</b>: clicking a node opens a compact 4-way switch to disable individual emitter ports
 *       when desired (saved in blueprints via {@code saveConfig = true}).</li>
 * </ul>
 */
public class StandingWaveNode extends Block{
    public static final Stat spanRangeStat = new Stat("galaxy-wave-span", StatCat.function);
    public static final Stat optimalSpanStat = new Stat("galaxy-wave-optimal", StatCat.function);
    public static final Stat dissonanceFieldStat = new Stat("galaxy-wave-dissonance", StatCat.function);

    /** Minimum & maximum center-to-center span between two aligned 2x2 nodes (in tiles). */
    public int minSpanTiles = 3;
    public int maxSpanTiles = 11;
    /** Optimal resonant half-wavelength span window (inclusive, in tiles). */
    public int optimalMinSpan = 6;
    public int optimalMaxSpan = 8;
    /** Efficiency multiplier inside the optimal resonant wavelength window (1.25 = 125%). */
    public float optimalEfficiency = 1.25f;

    /** Base shield capacity per node (each active curtain splits incoming damage 50/50 across its two nodes). */
    public float shieldHealth = 1400f;
    /** Passive shield recovery per tick while operational (e.g. 2.0f = 120/s). */
    public float shieldRegen = 2.0f;
    /** Retune cooldown in ticks after shield depletion (420 ticks = 7 seconds). */
    public float cooldownTime = 420f;
    /** Shield capacity bonus factor when supplied with optional Psionic Fluid (+40%). */
    public float psionicShieldBoost = 0.40f;
    /** Shield regen bonus factor when supplied with optional Psionic Fluid (+50%). */
    public float psionicRegenBoost = 0.50f;
    /** Optional Psionic Fluid consumption per tick (0.05f = 3/s). */
    public float psionicFluidUse = 0.05f;

    /** Collision half-width of the projected standing-wave curtain in world units. */
    public float curtainHalfWidth = 6.5f;
    /** Continuous armor-piercing damage per second dealt to enemy units crossing the curtain. */
    public float contactDamagePerSec = 52f;
    /** Outward repulsion impulse applied per tick to enemy units touching the curtain. */
    public float contactRepelImpulse = 1.65f;
    /** Shield drain per second while repelling an intruding enemy unit. */
    public float contactShieldDrainPerSec = 36f;
    /** Duration of Field Dissonance applied to enemy units touching the curtain (270 ticks = 4.5s). */
    public float dissonanceDuration = 270f;

    public Color wavePrimaryColor = Color.valueOf("bf92f9");
    public Color waveBoostColor = Color.valueOf("7ed4ff");
    public Color waveOptimalColor = Color.valueOf("ffe866");

    public Sound absorbSound = Sounds.shieldHit;
    public Sound breakSound = Sounds.shieldBreakSmall;

    public TextureRegion bottomRegion;
    public TextureRegion glowRegion;
    public TextureRegion portRegion;

    private final Color tmpCol = new Color();
    private final Color tmpCol2 = new Color();

    private static final int[] DIR_X = {1, 0, -1, 0};
    private static final int[] DIR_Y = {0, 1, 0, -1};
    private static final float[] DIR_ROT = {0f, 90f, 180f, 270f};
    private static final String[] DIR_LABELS = {"→", "↑", "←", "↓"};

    public StandingWaveNode(String name){
        super(name);
        size = 2;
        update = true;
        solid = true;
        destructible = true;
        hasPower = true;
        consumesPower = true;
        hasLiquids = true;
        liquidCapacity = 24f;
        outputsLiquid = false;
        configurable = true;
        saveConfig = true;
        clearOnDoubleTap = false;
        priority = TargetPriority.wall;
        flags = EnumSet.of(BlockFlag.shield);

        config(Integer.class, (StandingWaveNodeBuild build, Integer mask) -> {
            build.setBlockedMask(mask & 0xF);
        });
        configClear((StandingWaveNodeBuild build) -> {
            build.setBlockedMask(0);
        });
    }

    @Override
    public void init(){
        clipSize = Math.max(clipSize, maxSpanTiles * Vars.tilesize * 2.4f);
        if(psionicFluidUse > 0f){
            consumeLiquid(GalaxyLiquids.psionicFluid, psionicFluidUse).boost();
        }
        super.init();
    }

    @Override
    public void load(){
        super.load();
        bottomRegion = Core.atlas.find(name + "-bottom");
        glowRegion = Core.atlas.find(name + "-glow");
        portRegion = Core.atlas.find(name + "-port");
    }

    @Override
    public TextureRegion[] icons(){
        if(bottomRegion != null && bottomRegion.found()){
            return new TextureRegion[]{bottomRegion, region};
        }
        return super.icons();
    }

    /** Returns standing-wave resonant coupling multiplier for a given center-to-center tile span. */
    public float spanEfficiency(int spanTiles){
        if(spanTiles < minSpanTiles || spanTiles > maxSpanTiles) return 0f;
        if(spanTiles >= optimalMinSpan && spanTiles <= optimalMaxSpan){
            return optimalEfficiency;
        }
        int distFromSweet = spanTiles < optimalMinSpan
            ? (optimalMinSpan - spanTiles)
            : (spanTiles - optimalMaxSpan);
        if(distFromSweet == 1) return 1.05f;
        if(distFromSweet == 2) return 0.90f;
        return 0.78f;
    }

    public boolean isOptimalSpan(int spanTiles){
        return spanTiles >= optimalMinSpan && spanTiles <= optimalMaxSpan;
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.shieldHealth, shieldHealth, StatUnit.none);
        stats.add(Stat.cooldownTime, cooldownTime / 60f, StatUnit.seconds);
        stats.add(spanRangeStat, Core.bundle.format("galaxy.swave.stat.span", minSpanTiles, maxSpanTiles));
        stats.add(optimalSpanStat, Core.bundle.format(
            "galaxy.swave.stat.optimal",
            optimalMinSpan,
            optimalMaxSpan,
            Math.round(optimalEfficiency * 100f)
        ));
        stats.add(dissonanceFieldStat, Core.bundle.format(
            "galaxy.swave.stat.dissonance",
            Strings.autoFixed(contactDamagePerSec, 0),
            Strings.autoFixed(dissonanceDuration / 60f, 1),
            Math.round(psionicShieldBoost * 100f)
        ));
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("swave-shield", (StandingWaveNodeBuild b) -> new Bar(
            () -> {
                if(b.broken){
                    return Core.bundle.format("galaxy.swave.bar.cooldown", Strings.autoFixed(b.cooldownTimer / 60f, 1));
                }
                return Core.bundle.format(
                    "galaxy.swave.bar.shield",
                    Math.round(b.remainingShield()),
                    Math.round(b.maxShield()),
                    b.activeLinkCount()
                );
            },
            () -> b.broken ? Pal.remove : (b.isPsionicBoosted() ? waveBoostColor : wavePrimaryColor),
            () -> {
                if(b.broken){
                    return cooldownTime > 0f ? Mathf.clamp(1f - b.cooldownTimer / cooldownTime) : 0f;
                }
                float cap = b.maxShield();
                return cap > 0f ? Mathf.clamp(b.remainingShield() / cap) : 0f;
            }
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        if(Vars.world == null || Vars.player == null) return;

        float wx = x * Vars.tilesize + offset;
        float wy = y * Vars.tilesize + offset;
        Team team = Vars.player.team();
        int bestSpan = -1;
        float bestEff = 0f;
        int foundLinks = 0;

        for(int dir = 0; dir < 4; dir++){
            StandingWaveNodeBuild partner = findPartnerFromTile(x, y, dir, team, 0);
            if(partner != null){
                int span = Math.abs(partner.tileX() - x) + Math.abs(partner.tileY() - y);
                float eff = spanEfficiency(span);
                foundLinks++;
                if(eff > bestEff){
                    bestEff = eff;
                    bestSpan = span;
                }
                Color lineCol = isOptimalSpan(span) ? waveOptimalColor : waveBoostColor;
                Drawf.dashLine(lineCol, wx, wy, partner.x, partner.y);
                Drawf.circles(partner.x, partner.y, 10f, lineCol);
            }else{
                // Draw subtle max-reach cardinal guides so players can align optimal 6-8 tile spans effortlessly
                float optX = wx + DIR_X[dir] * (optimalMinSpan + optimalMaxSpan) * 0.5f * Vars.tilesize;
                float optY = wy + DIR_Y[dir] * (optimalMinSpan + optimalMaxSpan) * 0.5f * Vars.tilesize;
                float maxX = wx + DIR_X[dir] * maxSpanTiles * Vars.tilesize;
                float maxY = wy + DIR_Y[dir] * maxSpanTiles * Vars.tilesize;
                Lines.stroke(1f);
                Draw.color(Pal.gray, 0.35f);
                Lines.dashLine(wx, wy, maxX, maxY, maxSpanTiles);
                Draw.color(waveOptimalColor, 0.55f);
                Lines.poly(optX, optY, 4, 3.2f, 45f);
                Draw.reset();
            }
        }

        if(foundLinks > 0){
            int pct = Math.round(bestEff * 100f);
            String label = isOptimalSpan(bestSpan)
                ? Core.bundle.format("galaxy.swave.place.optimal", bestSpan, pct)
                : Core.bundle.format("galaxy.swave.place.linked", bestSpan, pct);
            drawPlaceText(label, x, y, isOptimalSpan(bestSpan) ? waveOptimalColor : waveBoostColor, valid);
        }
    }

    /**
     * Scans along a single cardinal direction from a 2x2 origin tile {@code (tx, ty)} for the nearest
     * axis-aligned friendly {@link StandingWaveNodeBuild} within {@code [minSpanTiles, maxSpanTiles]}
     * with clear line-of-sight across the exact 2-tile-wide corridor between the two footprints.
     *
     * <p>A 2x2 building at origin {@code (tx, ty)} occupies {@code [tx..tx+1] x [ty..ty+1]}:
     * <ul>
     *   <li>Positive axis ({@code +X / +Y}): open corridor slices lie at offsets {@code 2 .. dist - 1}.</li>
     *   <li>Negative axis ({@code -X / -Y}): open corridor slices lie at offsets {@code 1 .. dist - 2}.</li>
     * </ul>
     * Both directions inspect the exact same corridor slices, guaranteeing 100% symmetric pairing.</p>
     */
    protected @Nullable StandingWaveNodeBuild findPartnerFromTile(int tx, int ty, int dir, Team team, int selfBlockedMask){
        if((selfBlockedMask & (1 << dir)) != 0 || Vars.world == null) return null;
        int dx = DIR_X[dir];
        int dy = DIR_Y[dir];
        int oppBit = 1 << ((dir + 2) & 3);
        boolean positive = dx > 0 || dy > 0;

        // First corridor slice strictly outside our own 2x2 footprint
        int checkedStep = positive ? 1 : 0;

        for(int dist = minSpanTiles; dist <= maxSpanTiles; dist++){
            // Last corridor slice strictly before a partner whose origin sits at (tx + dx*dist, ty + dy*dist)
            int neededStep = positive ? (dist - 1) : (dist - 2);
            while(checkedStep < neededStep){
                checkedStep++;
                int cx = tx + dx * checkedStep;
                int cy = ty + dy * checkedStep;
                if(isCorridorBlocked(cx, cy, dx, dy, team)){
                    return null;
                }
            }

            int px = tx + dx * dist;
            int py = ty + dy * dist;
            Tile t = Vars.world.tile(px, py);
            if(t == null) break;

            if(t.build instanceof StandingWaveNodeBuild other && other.team == team && other.isValid()){
                boolean aligned = (dy == 0 && other.tileY() == ty && other.tileX() == px)
                    || (dx == 0 && other.tileX() == tx && other.tileY() == py);
                if(aligned){
                    return (other.blockedMask & oppBit) == 0 ? other : null;
                }
            }
        }
        return null;
    }

    private static boolean isCorridorBlocked(int cx, int cy, int dx, int dy, Team team){
        // Check both tiles spanning the 2-tile-wide corridor
        int px = dy != 0 ? 1 : 0;
        int py = dx != 0 ? 1 : 0;
        return isTileBlocking(Vars.world.tile(cx, cy), team)
            && isTileBlocking(Vars.world.tile(cx + px, cy + py), team);
    }

    private static boolean isTileBlocking(@Nullable Tile t, Team team){
        if(t == null) return true;
        if(t.build == null){
            return t.solid();
        }
        return t.build.team != team && t.block().solid;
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

    public class StandingWaveNodeBuild extends Building implements ExplosionShield{
        public final StandingWaveNodeBuild[] links = new StandingWaveNodeBuild[4];
        public final int[] linkSpans = new int[4];
        public final float[] linkStrength = new float[4];
        public final float[] linkHit = new float[4];

        public int blockedMask = 0;
        public float shieldBuildup = 0f;
        public boolean broken = false;
        public float cooldownTimer = 0f;
        public float coreGlow = 0f;
        private transient int linkScanTicker = 0;

        public boolean isPsionicBoosted(){
            return liquids != null && liquids.get(GalaxyLiquids.psionicFluid) > 0.001f;
        }

        public float maxShield(){
            return shieldHealth * (isPsionicBoosted() ? (1f + psionicShieldBoost) : 1f);
        }

        public float remainingShield(){
            return broken ? 0f : Math.max(0f, maxShield() - shieldBuildup);
        }

        public boolean canProject(){
            return enabled && !broken && isValid() && (cheating() || (power != null && power.status > 0.1f));
        }

        @Override
        public boolean shouldAmbientSound(){
            return canProject() && activeLinkCount() > 0;
        }

        public int activeLinkCount(){
            int c = 0;
            for(int dir = 0; dir < 4; dir++){
                if(links[dir] != null && links[dir].isValid() && linkStrength[dir] > 0.05f){
                    c++;
                }
            }
            return c;
        }

        public void setBlockedMask(int newMask){
            StandingWaveNodeBuild[] prev = new StandingWaveNodeBuild[4];
            System.arraycopy(links, 0, prev, 0, 4);
            blockedMask = newMask & 0xF;
            refreshLinks();
            for(StandingWaveNodeBuild p : prev){
                if(p != null && p.isValid()){
                    p.refreshLinks();
                }
            }
            notifyPotentialPartners();
        }

        public void refreshLinks(){
            int tx = tileX();
            int ty = tileY();
            for(int dir = 0; dir < 4; dir++){
                StandingWaveNodeBuild partner = findPartnerFromTile(tx, ty, dir, team, blockedMask);
                links[dir] = partner;
                if(partner != null){
                    linkSpans[dir] = Math.abs(partner.tileX() - tx) + Math.abs(partner.tileY() - ty);
                }else{
                    linkSpans[dir] = 0;
                }
            }
        }

        public void damageNodeShield(float dmg){
            if(broken || dmg <= 0f) return;
            shieldBuildup += dmg;
            float cap = maxShield();
            if(shieldBuildup >= cap){
                broken = true;
                shieldBuildup = cap;
                cooldownTimer = cooldownTime;
                GalaxyFx.standingWaveBreak.at(x, y, 0f, isPsionicBoosted() ? waveBoostColor : wavePrimaryColor);
                if(breakSound != null && breakSound != Sounds.none){
                    breakSound.at(x, y);
                }
            }
        }

        @Override
        public void placed(){
            super.placed();
            refreshLinks();
            notifyPotentialPartners();
        }

        @Override
        public void onRemoved(){
            StandingWaveNodeBuild[] prev = new StandingWaveNodeBuild[4];
            System.arraycopy(links, 0, prev, 0, 4);
            for(int dir = 0; dir < 4; dir++){
                links[dir] = null;
                linkStrength[dir] = 0f;
            }
            super.onRemoved();
            // Refresh former partners both immediately and next tick once the removed tile has cleared
            for(StandingWaveNodeBuild p : prev){
                if(p != null && p.isValid()){
                    p.refreshLinks();
                }
            }
            Time.run(1f, () -> {
                for(StandingWaveNodeBuild p : prev){
                    if(p != null && p.isValid()){
                        p.refreshLinks();
                    }
                }
            });
        }

        private void notifyPotentialPartners(){
            for(int dir = 0; dir < 4; dir++){
                StandingWaveNodeBuild p = links[dir];
                if(p != null && p.isValid()){
                    p.refreshLinks();
                }
            }
        }

        @Override
        public void updateTile(){
            // Periodically rescan cardinal corridors (every 20 ticks, staggered by pos)
            if((linkScanTicker++ + (pos() & 15)) % 20 == 0){
                refreshLinks();
            }

            // Cooldown / passive regeneration
            if(broken){
                cooldownTimer -= delta();
                if(cooldownTimer <= 0f){
                    broken = false;
                    cooldownTimer = 0f;
                    shieldBuildup = 0f;
                }
            }else if(shieldBuildup > 0f && canProject()){
                float bestEff = 1f;
                for(int dir = 0; dir < 4; dir++){
                    if(links[dir] != null){
                        bestEff = Math.max(bestEff, spanEfficiency(linkSpans[dir]));
                    }
                }
                float boostMul = isPsionicBoosted() ? (1f + psionicRegenBoost) : 1f;
                float pwr = cheating() ? 1f : (power != null ? power.status : 0f);
                shieldBuildup = Math.max(0f, shieldBuildup - shieldRegen * bestEff * boostMul * pwr * delta());
            }

            // Update each directional curtain's visual strength & canonical collision physics
            boolean selfReady = canProject();
            boolean anyActive = false;

            for(int dir = 0; dir < 4; dir++){
                StandingWaveNodeBuild partner = links[dir];
                if(partner != null && (!partner.isValid() || partner.team != team)){
                    links[dir] = null;
                    partner = null;
                }
                boolean active = selfReady && partner != null && partner.canProject();
                float target = active ? 1f : 0f;
                linkStrength[dir] = Mathf.lerpDelta(linkStrength[dir], target, active ? 0.14f : 0.22f);
                if(linkHit[dir] > 0f){
                    linkHit[dir] = Math.max(0f, linkHit[dir] - delta() / 10f);
                }
                if(active){
                    anyActive = true;
                    // Canonical owner (dir 0 = +X, dir 1 = +Y, i.e. pos() < partner.pos()) runs curtain collision once
                    if(pos() < partner.pos() && linkStrength[dir] > 0.35f){
                        updateCurtainPhysics(dir, partner);
                    }
                }
            }

            coreGlow = Mathf.lerpDelta(coreGlow, selfReady ? (anyActive ? 1f : 0.45f) : 0f, 0.10f);
        }

        private void updateCurtainPhysics(int dir, StandingWaveNodeBuild partner){
            int oppDir = (dir + 2) & 3;
            float ax = x + DIR_X[dir] * 7.5f;
            float ay = y + DIR_Y[dir] * 7.5f;
            float bx = partner.x - DIR_X[dir] * 7.5f;
            float by = partner.y - DIR_Y[dir] * 7.5f;

            float minX = Math.min(ax, bx);
            float maxX = Math.max(ax, bx);
            float minY = Math.min(ay, by);
            float maxY = Math.max(ay, by);

            int span = linkSpans[dir];
            float eff = Math.max(0.5f, spanEfficiency(span));
            boolean boosted = isPsionicBoosted() || partner.isPsionicBoosted();
            Color hitColor = boosted ? waveBoostColor : wavePrimaryColor;

            // 1. Absorb enemy bullets colliding with the standing-wave curtain
            if(Groups.bullet != null){
                float pad = curtainHalfWidth + 4f;
                float hitR2 = curtainHalfWidth * curtainHalfWidth;
                Groups.bullet.intersect(
                    minX - pad, minY - pad,
                    (maxX - minX) + pad * 2f, (maxY - minY) + pad * 2f,
                    bullet -> {
                        if(bullet.team == team || !bullet.type.absorbable || bullet.absorbed) return;
                        if(broken || partner.broken) return;
                        if(distanceSegmentPointSq(ax, ay, bx, by, bullet.x, bullet.y) <= hitR2){
                            bullet.absorb();
                            GalaxyFx.standingWaveAbsorb.at(bullet.x, bullet.y, DIR_ROT[dir], hitColor);
                            if(absorbSound != null && absorbSound != Sounds.none){
                                absorbSound.at(bullet.x, bullet.y, 1.05f + Mathf.range(0.12f), 0.38f);
                            }
                            linkHit[dir] = 1f;
                            partner.linkHit[oppDir] = 1f;

                            float scaledDmg = bullet.type.shieldDamage(bullet) / eff;
                            damageNodeShield(scaledDmg * 0.5f);
                            partner.damageNodeShield(scaledDmg * 0.5f);
                        }
                    }
                );
            }

            if(broken || partner.broken) return;

            // 2. Repel & inflict Field Dissonance on enemy units pushing into the curtain
            float uPad = 26f;
            float nx = -DIR_Y[dir];
            float ny = DIR_X[dir];
            float dt = delta();
            float tickDmg = (contactDamagePerSec / 60f) * eff * dt;
            float tickDrain = (contactShieldDrainPerSec / 60f) * dt;

            Units.nearbyEnemies(
                team,
                minX - uPad, minY - uPad,
                (maxX - minX) + uPad * 2f, (maxY - minY) + uPad * 2f,
                u -> {
                    if(u.dead || !u.isValid() || !u.hittable() || broken || partner.broken) return;
                    float touchR = u.hitSize * 0.5f + curtainHalfWidth * 0.85f;
                    if(distanceSegmentPointSq(ax, ay, bx, by, u.x, u.y) <= touchR * touchR){
                        // Apply Field Dissonance (feeds directly into Resonance Breaker detonations!)
                        u.apply(GalaxyStatusEffects.fieldDissonance, dissonanceDuration);
                        // Continuous high-frequency standing-wave burn
                        u.damagePierce(tickDmg, false);
                        // Push enemy gently back along the curtain normal
                        float side = (u.x - ax) * nx + (u.y - ay) * ny;
                        float sign = side >= 0f ? 1f : -1f;
                        float repel = contactRepelImpulse * eff * (u.isFlying() ? 0.85f : 1.0f) * dt;
                        u.impulse(nx * sign * repel, ny * sign * repel);

                        linkHit[dir] = Math.max(linkHit[dir], 0.55f);
                        partner.linkHit[oppDir] = Math.max(partner.linkHit[oppDir], 0.55f);
                        damageNodeShield(tickDrain * 0.5f);
                        partner.damageNodeShield(tickDrain * 0.5f);
                    }
                }
            );
        }

        @Override
        public boolean absorbExplosion(float ex, float ey, float damage){
            if(!canProject()) return false;
            float expPad2 = (curtainHalfWidth + 6f) * (curtainHalfWidth + 6f);
            for(int dir = 0; dir < 4; dir++){
                StandingWaveNodeBuild partner = links[dir];
                if(partner == null || !partner.canProject() || linkStrength[dir] < 0.35f) continue;

                float ax = x + DIR_X[dir] * 7.5f;
                float ay = y + DIR_Y[dir] * 7.5f;
                float bx = partner.x - DIR_X[dir] * 7.5f;
                float by = partner.y - DIR_Y[dir] * 7.5f;
                if(distanceSegmentPointSq(ax, ay, bx, by, ex, ey) <= expPad2){
                    int oppDir = (dir + 2) & 3;
                    float eff = Math.max(0.5f, spanEfficiency(linkSpans[dir]));
                    GalaxyFx.standingWaveAbsorb.at(ex, ey, DIR_ROT[dir], waveBoostColor);
                    linkHit[dir] = 1f;
                    partner.linkHit[oppDir] = 1f;
                    float scaled = damage / eff;
                    damageNodeShield(scaled * 0.5f);
                    partner.damageNodeShield(scaled * 0.5f);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void buildConfiguration(Table table){
            table.table(Styles.black6, panel -> {
                panel.margin(6f);
                panel.add(Core.bundle.get("galaxy.swave.cfg.title"))
                    .color(Pal.accent).fontScale(0.86f).colspan(3).padBottom(4f).row();

                // Row 1: North (dir=1)
                panel.add().size(38f);
                addDirToggle(panel, 1);
                panel.add().size(38f).row();

                // Row 2: West (dir=2), Center Reset, East (dir=0)
                addDirToggle(panel, 2);
                panel.button(Icon.refreshSmall, Styles.clearNonei, () -> configure(0))
                    .size(38f).tooltip(Core.bundle.get("galaxy.swave.cfg.reset"));
                addDirToggle(panel, 0);
                panel.row();

                // Row 3: South (dir=3)
                panel.add().size(38f);
                addDirToggle(panel, 3);
                panel.add().size(38f);
            });
        }

        private void addDirToggle(Table panel, int dir){
            int bit = 1 << dir;
            panel.button(DIR_LABELS[dir], Styles.flatTogglet, () -> {
                configure(blockedMask ^ bit);
            }).checked(b -> (blockedMask & bit) == 0).size(38f).pad(2f);
        }

        @Override
        public Object config(){
            return blockedMask;
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            for(int dir = 0; dir < 4; dir++){
                StandingWaveNodeBuild p = links[dir];
                if(p != null && p.isValid()){
                    Color col = isOptimalSpan(linkSpans[dir]) ? waveOptimalColor : waveBoostColor;
                    Drawf.dashLine(col, x, y, p.x, p.y);
                }
            }
        }

        @Override
        public void draw(){
            if(bottomRegion != null && bottomRegion.found()){
                Draw.rect(bottomRegion, x, y);
            }
            Draw.rect(region, x, y);

            float prevZ = Draw.z();
            boolean boosted = isPsionicBoosted();

            // 1. Additive node core & active directional port glow on Layer.blockAdditive (never leaks SpriteCache!)
            if(coreGlow > 0.01f){
                Draw.z(Layer.blockAdditive);
                Draw.blend(Blending.additive);

                if(glowRegion != null && glowRegion.found()){
                    float pulse = 0.72f + 0.28f * Mathf.absin(Time.time + pos() * 3f, 5.5f, 1f);
                    tmpCol.set(wavePrimaryColor).lerp(waveBoostColor, boosted ? 0.65f : 0.2f);
                    Draw.color(tmpCol, Mathf.clamp(coreGlow * pulse));
                    Draw.rect(glowRegion, x, y);
                }

                if(portRegion != null && portRegion.found()){
                    for(int dir = 0; dir < 4; dir++){
                        float s = linkStrength[dir];
                        if(s > 0.02f){
                            boolean opt = isOptimalSpan(linkSpans[dir]);
                            tmpCol.set(boosted ? waveBoostColor : wavePrimaryColor);
                            if(opt) tmpCol.lerp(waveOptimalColor, 0.25f);
                            Draw.color(tmpCol, Mathf.clamp(s * (0.78f + 0.22f * linkHit[dir])));
                            Draw.rect(portRegion, x, y, DIR_ROT[dir]);
                        }
                    }
                }

                Draw.blend();
                Draw.color();
            }

            // 2. Canonical sinusoidal standing-wave curtains (drawn once per link by node with smaller pos())
            for(int dir = 0; dir < 2; dir++){
                StandingWaveNodeBuild partner = links[dir];
                float str = linkStrength[dir];
                if(partner == null || !partner.isValid() || str <= 0.02f) continue;
                if(pos() >= partner.pos()) continue;
                drawStandingWaveCurtain(dir, partner, str);
            }

            Draw.reset();
            Draw.z(prevZ);
        }

        private void drawStandingWaveCurtain(int dir, StandingWaveNodeBuild partner, float strength){
            float ax = x + DIR_X[dir] * 7.5f;
            float ay = y + DIR_Y[dir] * 7.5f;
            float bx = partner.x - DIR_X[dir] * 7.5f;
            float by = partner.y - DIR_Y[dir] * 7.5f;

            float dx = bx - ax;
            float dy = by - ay;
            float len = Mathf.len(dx, dy);
            if(len < 2f) return;

            float nx = -dy / len;
            float ny = dx / len;
            int span = linkSpans[dir];
            boolean optimal = isOptimalSpan(span);
            boolean boosted = isPsionicBoosted() || partner.isPsionicBoosted();
            float hit = Math.max(linkHit[dir], partner.linkHit[(dir + 2) & 3]);

            // Integer number of half-wavelengths produces true stationary nodes and oscillating antinodes!
            int halfWaves = Math.max(2, Math.min(6, span - 1));
            int segs = Math.max(10, halfWaves * 7);
            float osc = Mathf.sin(Time.time * (optimal ? 0.34f : 0.26f) + (pos() & 7) * 0.9f);
            float amp = (optimal ? 3.8f : 3.0f) * strength * (1f + hit * 0.55f);

            tmpCol.set(wavePrimaryColor).lerp(waveBoostColor, boosted ? 0.55f : 0.15f);
            if(hit > 0.01f) tmpCol.lerp(Color.white, hit * 0.6f);

            tmpCol2.set(waveBoostColor).lerp(optimal ? waveOptimalColor : wavePrimaryColor, optimal ? 0.35f : 0.2f);
            if(hit > 0.01f) tmpCol2.lerp(Color.white, hit * 0.5f);

            // Outer translucent barrier band (normal blend so curtain stays readable on bright lunar regolith)
            Draw.z(Layer.shields);
            Draw.color(tmpCol, (0.24f + 0.18f * hit) * strength);
            Lines.stroke((curtainHalfWidth * 1.45f) * strength);
            Lines.line(ax, ay, bx, by, false);

            // Dual counter-phase standing waves on additive layer
            Draw.z(Layer.shields + 0.25f);
            Draw.blend(Blending.additive);

            // Wave A (+osc)
            Draw.color(tmpCol, (0.85f + 0.15f * hit) * strength);
            Lines.stroke((2.0f + 0.8f * hit) * strength);
            drawStandingSine(ax, ay, dx, dy, nx, ny, segs, halfWaves, amp * osc);

            // Wave B (-osc, complementary harmonic phase)
            Draw.color(tmpCol2, (0.78f + 0.20f * hit) * strength);
            Lines.stroke((1.5f + 0.6f * hit) * strength);
            drawStandingSine(ax, ay, dx, dy, nx, ny, segs, halfWaves, -amp * osc);

            // Crisp bright centerline filament
            Draw.color(Color.white, (0.58f + 0.38f * hit) * strength);
            Lines.stroke((0.9f + 0.7f * hit) * strength);
            Lines.line(ax, ay, bx, by, false);

            // Stationary nodal diamond anchors at each zero-crossing point
            for(int n = 1; n < halfWaves; n++){
                float t = (float)n / halfWaves;
                float px = ax + dx * t;
                float py = ay + dy * t;
                Draw.color(optimal ? waveOptimalColor : Color.white, 0.85f * strength);
                Fill.poly(px, py, 4, (2.2f + 1.0f * hit) * strength, 45f);
            }

            Draw.blend();
            Drawf.light(ax, ay, bx, by, 14f * strength, tmpCol, 0.55f * strength);
            Draw.color();
        }

        private void drawStandingSine(
            float ax, float ay, float dx, float dy, float nx, float ny,
            int segs, int halfWaves, float signedAmp
        ){
            float px = ax, py = ay;
            for(int i = 1; i <= segs; i++){
                float t = (float)i / segs;
                float off = Mathf.sin(t * halfWaves * Mathf.pi) * signedAmp;
                float cx = ax + dx * t + nx * off;
                float cy = ay + dy * t + ny * off;
                Lines.line(px, py, cx, cy, false);
                px = cx;
                py = cy;
            }
        }

        @Override
        public void drawLight(){
            if(coreGlow > 0.05f){
                Drawf.light(x, y, 24f * coreGlow, isPsionicBoosted() ? waveBoostColor : wavePrimaryColor, 0.45f * coreGlow);
            }
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.b(blockedMask);
            write.f(shieldBuildup);
            write.bool(broken);
            write.f(cooldownTimer);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                blockedMask = read.b() & 0xF;
                shieldBuildup = read.f();
                broken = read.bool();
                cooldownTimer = read.f();
            }else{
                blockedMask = 0;
                shieldBuildup = 0f;
                broken = false;
                cooldownTimer = 0f;
            }
        }
    }
}
