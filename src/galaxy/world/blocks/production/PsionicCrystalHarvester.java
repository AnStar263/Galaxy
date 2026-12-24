package galaxy.world.blocks.production;

import arc.*;
import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import galaxy.audio.*;
import mindustry.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * Directional twin-beam resonance harvester strictly tuned to extract Resonant Crystal
 * from natural lunar Psionic Crystal Trees ({@code psionic-crystal-tree}).
 *
 * Extends {@link BeamDrill} while restricting targeting strictly to {@link #targetBlock}
 * so regular walls/ores are never harvested, overriding {@link #setStats()} for clean Core
 * Database display, and providing layered psionic beam rendering (under-canopy penetrating
 * twin shafts with traveling energy pulses, over-canopy resonance impact bloom & harmonic
 * rings, and refined crystalline diamond motes).
 */
public class PsionicCrystalHarvester extends BeamDrill{
    /** Only solid tiles whose block matches this tree block can be harvested. */
    public @Nullable Block targetBlock;

    /** Inward world-unit offset from the block's outer edge to anchor the beam start-cap on the dark nozzle opening. */
    public float nozzleInset = 0.75f;
    /** Number of ultra-fine luminous crystal slivers emitted per active nozzle alongside diamond motes. */
    public int sparkSlivers = 3;

    /** Cryo-psionic beam mix-tint color when boosted by cryofluid. */
    public Color boostGlowColor = Color.valueOf("7ae2ff");
    /** Traveling beam energy pulse colors (normal psionic purple -> cryo-psionic cyan-violet). */
    public Color pulseColor = Color.valueOf("dfbfff");
    public Color boostPulseColor = Color.valueOf("d6f4ff");
    /** Over-canopy resonance ring & mid-impact halo colors (normal -> boost). */
    public Color resonanceColor = Color.valueOf("c88eff");
    public Color boostResonanceColor = Color.valueOf("7ae2ff");
    /** Over-canopy impact outer aura colors (normal -> boost). */
    public Color impactAuraColor = Color.valueOf("8c52e0");
    public Color boostImpactAuraColor = Color.valueOf("5a96ff");
    /** Over-canopy impact hot core & pulse spine colors (normal -> boost). */
    public Color impactCoreColor = Color.valueOf("faf2ff");
    public Color boostImpactCoreColor = Color.valueOf("f0faff");

    /** Base continuous resonance hum volume at full warmup and full active beams. */
    public float workLoopVolume = 0.14f;
    /** Volume multiplier when only a single beam is active (linearly scales up to 1f at full beams). */
    public float singleBeamVolumeScale = 0.70f;
    /**
     * Base loop pitch kept slightly off 1.0f because SoundControl.updateLoops() skips
     * Core.audio.setPitch() when pitch is within 0.001f of 1.0f, ensuring pitch always
     * resets cleanly after cryofluid boost ends.
     */
    public float baseLoopPitch = 0.992f;
    /** Raised loop pitch when cryofluid-boosted. */
    public float boostLoopPitch = 1.135f;
    /** Subtle volume lift when cryofluid-boosted. */
    public float boostLoopVolumeScale = 1.10f;

    /** Subtle extraction micro-chime volume when a crystal is harvested. */
    public float harvestChimeVolume = 0.13f;
    /** Base pitch of the extraction micro-chime. */
    public float harvestChimeBasePitch = 1.0f;
    /** Brighter chime pitch under cryofluid boost. */
    public float harvestChimeBoostPitch = 1.18f;
    /** Symmetric random pitch variance applied to each extraction micro-chime. */
    public float harvestChimePitchRange = 0.04f;
    /** Minimum Sound.calcFalloff required before playing the chime or consuming global cooldown. */
    public float harvestChimeMinFalloff = 0.25f;
    /** Global cooldown in ticks (~0.25s) shared across all harvesters to prevent cluster spam. */
    public float harvestChimeCooldown = 15f;

    private static float lastHarvestChimeTime = -9999f;

    public PsionicCrystalHarvester(String name){
        super(name);
        buildType = PsionicCrystalHarvesterBuild::new;

        // Disable inherited BeamDrill ambientThread loop (fixed pitch=1f) so updateTile()
        // drives Vars.control.sound.loop(...) directly with dynamic pitch and warmup scaling.
        ambientSound = Sounds.none;
        ambientSoundVolume = 0f;

        laserWidth = 0.54f;
        pulseIntensity = 0.05f;
        glowIntensity = 0.18f;
        glowScl = 3.2f;

        sparks = 5;
        sparkRange = 10f;
        sparkLife = 28f;
        sparkRecurrence = 3.8f;
        sparkSpread = 52f;

        sparkColor = Color.valueOf("dfbfff");
        glowColor = Color.valueOf("c88eff");
        heatColor = new Color(0.784f, 0.557f, 1.0f, 0.90f);
        boostHeatColor = Color.valueOf("7ae2ff");
    }

    public boolean isValidTarget(@Nullable Tile tile){
        if(tile == null || !tile.solid()) return false;
        if(targetBlock != null && tile.block() != targetBlock) return false;
        Item drop = tile.wallDrop();
        return drop != null
            && drop.hardness <= tier
            && (blockedItems == null || !blockedItems.contains(drop));
    }

    @Override
    public void setStats(){
        super.setStats();

        stats.remove(Stat.drillTier);
        stats.add(Stat.drillTier, StatValues.drillables(drillTime, 0f, size, drillMultipliers, b ->
            b != null
            && (targetBlock == null || b == targetBlock)
            && b.itemDrop != null
            && b.itemDrop.hardness <= tier
            && (blockedItems == null || !blockedItems.contains(b.itemDrop))
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        Item item = null;
        int count = 0;

        for(int i = 0; i < size; i++){
            nearbySide(x, y, rotation, i, Tmp.p1);

            int j = 0;
            Item found = null;
            for(; j < range; j++){
                int rx = Tmp.p1.x + Geometry.d4x(rotation) * j;
                int ry = Tmp.p1.y + Geometry.d4y(rotation) * j;
                Tile other = world.tile(rx, ry);
                if(other != null && other.solid()){
                    if(isValidTarget(other)){
                        found = other.wallDrop();
                        count++;
                    }
                    break;
                }
            }

            if(found != null){
                item = found;
            }

            int len = Math.min(j, range - 1);
            Drawf.dashLine(
                found == null ? Pal.remove : Pal.placing,
                Tmp.p1.x * tilesize,
                Tmp.p1.y * tilesize,
                (Tmp.p1.x + Geometry.d4x(rotation) * len) * tilesize,
                (Tmp.p1.y + Geometry.d4y(rotation) * len) * tilesize
            );
        }

        if(item != null){
            float width = drawPlaceText(Core.bundle.formatFloat("bar.drillspeed", 60f / getDrillTime(item) * count, 2), x, y, valid);
            float dx = x * tilesize + offset - width / 2f - 4f;
            float dy = y * tilesize + offset + size * tilesize / 2f + 5f;
            float s = iconSmall / 4f;
            Draw.mixcol(Color.darkGray, 1f);
            Draw.rect(item.fullIcon, dx, dy - 1f, s, s);
            Draw.reset();
            Draw.rect(item.fullIcon, dx, dy, s, s);
        }
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation){
        for(int i = 0; i < size; i++){
            nearbySide(tile.x, tile.y, rotation, i, Tmp.p1);
            for(int j = 0; j < range; j++){
                Tile other = world.tile(Tmp.p1.x + Geometry.d4x(rotation) * j, Tmp.p1.y + Geometry.d4y(rotation) * j);
                if(other != null && other.solid()){
                    if(isValidTarget(other)){
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    public class PsionicCrystalHarvesterBuild extends BeamDrillBuild{
        /** Smooth phase accumulators so boost speed shifts never jump visually. */
        public float pulsePhase;
        public float ringPhase;
        /** Per-tick flag set by produced() to deduplicate simultaneous dual-beam harvests. */
        private boolean harvestedThisTick;

        @Override
        public void produced(Item item, int amount){
            super.produced(item, amount);
            if(amount > 0){
                harvestedThisTick = true;
            }
        }

        @Override
        public void updateTile(){
            harvestedThisTick = false;
            super.updateTile();
            boolean harvested = harvestedThisTick;
            harvestedThisTick = false;

            if(warmup > 0.001f){
                float speedMul = Mathf.lerp(1f, 1.5f, boostWarmup);
                pulsePhase = (pulsePhase + delta() * 0.015f * speedMul) % 1f;
                ringPhase = (ringPhase + delta() * 0.017f * speedMul) % 1f;
            }

            if(!Vars.headless && Vars.state != null && !Vars.state.isPaused() && !isPayload()){
                updateAudio(harvested);
            }
        }

        protected void updateAudio(boolean harvested){
            float clampedBoost = Mathf.clamp(boostWarmup);

            Sound loop = GalaxySounds.loopCrystalHarvester;
            if(warmup > 0.005f
                && facingAmount > 0
                && loop != null
                && loop != Sounds.none
                && Vars.control != null
                && Vars.control.sound != null){
                float beamT = size <= 1 ? 1f : Mathf.clamp((facingAmount - 1f) / (float)(size - 1));
                float beamFactor = Mathf.lerp(singleBeamVolumeScale, 1f, beamT);
                float effFactor = Mathf.lerp(0.55f, 1f, Mathf.clamp(efficiency));
                float boostVol = Mathf.lerp(1f, boostLoopVolumeScale, clampedBoost);
                float loopVol = workLoopVolume * warmup * beamFactor * effFactor * boostVol;
                float loopPitch = Mathf.lerp(baseLoopPitch, boostLoopPitch, clampedBoost);

                if(loopVol > 0.0005f){
                    Vars.control.sound.loop(loop, this, loopVol, loopPitch);
                }
            }

            if(harvested && harvestChimeVolume > 0.0005f){
                Sound chime = GalaxySounds.crystalHarvestChime;
                if(chime != null
                    && chime != Sounds.none
                    && Core.camera != null
                    && (Time.time < lastHarvestChimeTime || Time.time - lastHarvestChimeTime >= harvestChimeCooldown)
                    && chime.calcFalloff(x, y) >= harvestChimeMinFalloff){
                    float pitch = Mathf.lerp(harvestChimeBasePitch, harvestChimeBoostPitch, clampedBoost)
                        + Mathf.range(harvestChimePitchRange);
                    chime.at(x, y, pitch, harvestChimeVolume);
                    lastHarvestChimeTime = Time.time;
                }
            }
        }

        @Override
        protected void updateFacing(){
            lastItem = null;
            int dx = Geometry.d4x(rotation), dy = Geometry.d4y(rotation);
            facingAmount = 0;

            for(int p = 0; p < size; p++){
                Point2 l = lasers[p];
                Tile dest = null;
                for(int i = 0; i < range; i++){
                    int rx = l.x + dx * i, ry = l.y + dy * i;
                    Tile other = world.tile(rx, ry);
                    if(other != null && other.solid()){
                        if(isValidTarget(other)){
                            facingAmount++;
                            lastItem = other.wallDrop();
                            dest = other;
                        }
                        break;
                    }
                }
                facing[p] = dest;
            }
        }

        @Override
        public void draw(){
            Draw.rect(block.region, x, y);
            Draw.rect(topRegion, x, y, rotdeg());

            if(isPayload()) return;

            if(warmup > 0.001f){
                float prevZ = Draw.z();
                Point2 dir = Geometry.d4(rotation);
                int ddx = Geometry.d4x(rotation + 1), ddy = Geometry.d4y(rotation + 1);
                float beamRot = rotdeg();
                int idSeed = id & 0x7fffffff;

                for(int i = 0; i < size; i++){
                    Tile face = facing[i];
                    if(face == null) continue;
                    Item drop = face.wallDrop();
                    if(drop == null) continue;
                    Point2 p = lasers[i];
                    if(p == null) continue;

                    float lx = face.worldx() - (dir.x / 2f) * tilesize;
                    float ly = face.worldy() - (dir.y / 2f) * tilesize;
                    int tileDist = Math.abs(p.x - face.x) + Math.abs(p.y - face.y);

                    float breathSeed = i * 5f + (idSeed % 13) * 9f;
                    float width = (laserWidth + Mathf.absin(Time.time + breathSeed, glowScl, pulseIntensity)) * warmup;

                    // 1. Under-canopy penetrating beam (Layer.power - 1, strictly below TreeBlock at Layer.power + 1)
                    Draw.z(Layer.power - 1);
                    Draw.color();
                    Color mixTint = Tmp.c2.set(glowColor).lerp(boostGlowColor, boostWarmup);
                    Draw.mixcol(mixTint, Mathf.absin(Time.time + breathSeed, glowScl, glowIntensity));

                    float lsx = (p.x - dir.x / 2f) * tilesize - dir.x * nozzleInset;
                    float lsy = (p.y - dir.y / 2f) * tilesize - dir.y * nozzleInset;

                    if(tileDist == 0){
                        Draw.scl(width);

                        if(boostWarmup < 0.99f){
                            Draw.alpha(1f - boostWarmup);
                            Draw.rect(laserCenter, lx, ly);
                        }

                        if(boostWarmup > 0.01f){
                            Draw.alpha(boostWarmup);
                            Draw.rect(laserCenterBoost, lx, ly);
                        }

                        Draw.scl();
                    }else{
                        if(boostWarmup < 0.99f){
                            Draw.alpha(1f - boostWarmup);
                            Drawf.laser(laser, laserEnd, laserEnd, lsx, lsy, lx, ly, width, false);
                        }

                        if(boostWarmup > 0.01f){
                            Draw.alpha(boostWarmup);
                            Drawf.laser(laserBoost, laserEndBoost, laserEndBoost, lsx, lsy, lx, ly, width, false);
                        }
                    }

                    Draw.color();
                    Draw.mixcol();

                    // Palette-matched lunar night light (replaces vanilla orange Drawf.laser light)
                    Color lightCol = Tmp.c2.set(resonanceColor).lerp(boostResonanceColor, boostWarmup);
                    if(tileDist == 0){
                        Drawf.light(lx, ly, 24f * warmup, lightCol, 0.36f * warmup);
                    }else{
                        Drawf.light(lsx, lsy, lx, ly, 24f * warmup, lightCol, 0.28f * warmup);
                        Drawf.light(lx, ly, 20f * warmup, lightCol, 0.26f * warmup);
                    }

                    // 2. Subtle traveling energy pulse nodes along the shaft (Layer.power - 0.9f, distance > 0 only)
                    if(tileDist > 0){
                        float beamLen = Mathf.dst(lsx, lsy, lx, ly);
                        int pulseCount = tileDist <= 1 ? 2 : 3;
                        float margin = Math.min(beamLen * 0.16f, 2.0f);
                        float maxHalfLen = Math.min(2.3f, beamLen * 0.24f);

                        Color outerPulseCol = Tmp.c1.set(pulseColor).lerp(boostPulseColor, boostWarmup);
                        Color innerPulseCol = Tmp.c2.set(impactCoreColor).lerp(boostImpactCoreColor, boostWarmup);

                        Draw.z(Layer.power - 0.9f);
                        Draw.blend(Blending.additive);

                        for(int pIdx = 0; pIdx < pulseCount; pIdx++){
                            float t = Mathf.mod(pulsePhase + pIdx / (float)pulseCount + i * 0.37f + (idSeed % 11) * 0.13f, 1f);
                            float slope = Mathf.slope(t);
                            float env = slope * slope * (3f - 2f * slope);
                            if(env <= 0.01f) continue;

                            float distAlong = Mathf.lerp(margin, beamLen - margin, t);
                            float px = lsx + dir.x * distAlong;
                            float py = lsy + dir.y * distAlong;

                            float scaleFactor = 0.72f + 0.28f * env;
                            float outerW = width * 4.2f * scaleFactor;
                            float outerL = maxHalfLen * scaleFactor;
                            float innerW = width * 1.9f * scaleFactor;
                            float innerL = maxHalfLen * 0.65f * scaleFactor;

                            Draw.color(outerPulseCol, 0.34f * env * warmup);
                            Drawf.tri(px, py, outerW, outerL, beamRot);
                            Drawf.tri(px, py, outerW, outerL, beamRot + 180f);

                            Draw.color(innerPulseCol, 0.48f * env * warmup);
                            Drawf.tri(px, py, innerW, innerL, beamRot);
                            Drawf.tri(px, py, innerW, innerL, beamRot + 180f);
                        }

                        Draw.blend();
                        Draw.color();
                    }

                    // 3. Over-canopy resonance impact bloom & harmonic rings (Layer.power + 1.5f, above TreeBlock)
                    Draw.z(Layer.power + 1.5f);
                    Draw.blend(Blending.additive);

                    float impactPulse = 1f + Mathf.sin(Time.time + i * 7f + (idSeed % 13) * 11f, 4.5f, 0.11f);
                    Color auraCol = Tmp.c1.set(impactAuraColor).lerp(boostImpactAuraColor, boostWarmup);
                    Color ringCol = Tmp.c2.set(resonanceColor).lerp(boostResonanceColor, boostWarmup);
                    Color coreCol = Tmp.c3.set(impactCoreColor).lerp(boostImpactCoreColor, boostWarmup);

                    // Soft compact impact bloom visible through the overhanging crystal crown without washing out spires
                    Draw.color(auraCol, 0.09f * warmup);
                    Fill.circle(lx, ly, 3.2f * warmup * impactPulse);

                    Draw.color(ringCol, 0.15f * warmup);
                    Fill.circle(lx, ly, 2.0f * warmup * impactPulse);

                    Draw.color(coreCol, 0.28f * warmup);
                    float starW = 0.65f * warmup;
                    float starL = 2.3f * warmup * impactPulse;
                    for(int k = 0; k < 4; k++){
                        Drawf.tri(lx, ly, starW, starL, beamRot + k * 90f);
                    }

                    Draw.color(coreCol, 0.42f * warmup);
                    Fill.circle(lx, ly, 1.0f * warmup * (0.94f + 0.06f * impactPulse));

                    // Two phase-staggered delicate expanding psionic resonance rings
                    for(int rIdx = 0; rIdx < 2; rIdx++){
                        float prog = Mathf.mod(ringPhase + rIdx * 0.5f + i * 0.23f + (idSeed % 7) * 0.11f, 1f);
                        float eased = Interp.pow2Out.apply(prog);
                        float radius = Mathf.lerp(1.3f, 5.4f, eased) * (0.4f + 0.6f * warmup);
                        float stroke = Mathf.lerp(0.65f, 0.16f, prog) * warmup;
                        float fadeIn = Mathf.clamp(prog / 0.12f);
                        float ringAlpha = 0.46f * warmup * fadeIn * Mathf.pow(1f - prog, 1.5f);

                        if(ringAlpha > 0.005f && stroke > 0.05f){
                            Lines.stroke(stroke);
                            Draw.color(ringCol, ringAlpha);
                            Lines.circle(lx, ly, radius);
                        }
                    }

                    Lines.stroke(1f);
                    Draw.blend();
                    Draw.color();

                    // 4. Refined crystalline diamond motes & ultra-fine luminous slivers (Layer.effect)
                    if(Lod.l2){
                        Draw.z(Layer.effect);
                        Draw.blend(Blending.additive);
                        rand.setState(i, id);
                        Color dropCol = drop.color;
                        Color sparkStart = Tmp.c3.set(sparkColor).lerp(boostResonanceColor, boostWarmup);

                        for(int j = 0; j < sparks; j++){
                            float fin = (Time.time / sparkLife + rand.random(sparkRecurrence + 1f)) % sparkRecurrence;
                            float or = rand.range(2.1f);
                            float ang = beamRot + rand.range(sparkSpread * 1.15f);
                            float distMul = 0.72f + rand.random(0.45f);
                            float baseRad = 0.38f + rand.random(0.32f);
                            float spinVel = rand.range(85f);

                            if(fin <= 1f){
                                float env = Mathf.slope(fin);
                                float dist = sparkRange * distMul * Interp.pow2Out.apply(fin);
                                Tmp.v1.trns(ang, dist);

                                Color result = Tmp.c1.set(sparkStart).lerp(dropCol, fin);
                                Draw.color(result.r, result.g, result.b, 0.85f * env * Lod.alpha2 * warmup);
                                Fill.poly(lx + Tmp.v1.x + or * ddx, ly + Tmp.v1.y + or * ddy, 4, baseRad * env * warmup, ang + fin * spinVel);
                            }
                        }

                        Lines.stroke(0.45f * warmup);
                        for(int s = 0; s < sparkSlivers; s++){
                            float fin = (Time.time / (sparkLife * 0.82f) + rand.random(sparkRecurrence + 1f)) % sparkRecurrence;
                            float or = rand.range(1.8f);
                            float ang = beamRot + rand.range(sparkSpread);
                            float sliverMul = 1.6f + rand.random(1.1f);

                            if(fin <= 1f){
                                float env = Mathf.slope(fin);
                                float dist = sparkRange * 1.12f * Interp.pow2Out.apply(fin);
                                float sliverLen = sliverMul * env * warmup;
                                if(sliverLen > 0.08f){
                                    Tmp.v1.trns(ang, dist);
                                    Color result = Tmp.c1.set(sparkStart).lerp(dropCol, fin);
                                    Draw.color(result.r, result.g, result.b, 0.82f * env * Lod.alpha2 * warmup);
                                    Lines.lineAngle(lx + Tmp.v1.x + or * ddx, ly + Tmp.v1.y + or * ddy, ang, sliverLen);
                                }
                            }
                        }

                        Lines.stroke(1f);
                        Draw.blend();
                        Draw.reset();
                    }
                }

                // 5. Block additive glow (Layer.blockAdditive)
                if(glowRegion.found()){
                    Draw.z(Layer.blockAdditive);
                    Draw.blend(Blending.additive);
                    float glowAlpha = warmup * heatColor.a * (1f - heatPulse + Mathf.absin(Time.time + (idSeed % 13) * 7f, heatPulseScl, heatPulse));
                    Draw.color(Tmp.c1.set(heatColor).lerp(boostHeatColor, boostWarmup), glowAlpha);
                    Draw.rect(glowRegion, x, y, rotdeg());
                    Draw.blend();
                    Draw.color();
                }

                Draw.z(prevZ);
            }

            Draw.blend();
            Draw.reset();
        }
    }
}
