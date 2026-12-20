package galaxy.spacecraft.entities;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * 6-stage cinematic DIY spacecraft assembly-to-launch-pad transfer animation:
 *   1. Dockyard 4 vertices shoot luminous tether beams to the ship bounding rectangle's 4 vertices.
 *   2. The ship rectangular region charges into a dazzling solid pure-color highlight.
 *   3. The highlight rectangle releases tethers and levitates upward off the ground (+Z parallax + shadow).
 *   4. While floating, the highlight compresses non-uniformly to the exact 5x5 Rocket Launch Pad square.
 *   5. The luminous square glides across to the Rocket Launch Pad with afterimage echoes and lowers flush.
 *   6. The pure-color highlight dims and fades away, unveiling the 3D vertical rocket mounted on the pad.
 */
public class SpacecraftAssemblyEffect{
    private static final float T_TETHER = 0.65f;
    private static final float T_GLOW = 0.80f;
    private static final float T_LIFT = 0.75f;
    private static final float T_SHRINK = 0.90f;
    private static final float T_REVEAL = 1.05f;
    private static final float LIFT_Z = 26f;

    private static final Color GLOW_SOLID = Color.valueOf("e8f8ff");
    private static final Color GLOW_TETHER = Color.valueOf("8be4ff");
    private static final Color GLOW_WHITE = Color.white;
    private static final Color tmpCol = new Color();

    private static final Seq<ActiveAssembly> active = new Seq<>();
    private static boolean initialized = false;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> {
            for(ActiveAssembly a : active){
                if(a.pad != null) a.pad.assemblyAnimating = false;
            }
            active.clear();
        });
        Events.run(Trigger.update, SpacecraftAssemblyEffect::updateAll);
        Events.run(Trigger.draw, SpacecraftAssemblyEffect::drawAll);
    }

    /**
     * Non-uniform compression curve mapping u in [0, 1] -> [0, 1]:
     * slow magnetic compression buildup -> rapid accelerated shrink burst -> cushioned settle.
     */
    public static float nonUniformShrinkFrac(float u){
        u = Mathf.clamp(u, 0f, 1f);
        if(u < 0.65f){
            float t = u / 0.65f;
            return 0.80f * Mathf.pow(t, 3.2f);
        }
        float t = (u - 0.65f) / 0.35f;
        return 0.80f + 0.20f * Interp.pow2Out.apply(t);
    }

    public static void spawn(
        @Nullable Building dock,
        @Nullable SpacecraftLaunchPadBlock.LaunchPadBuild pad,
        @Nullable SpacecraftBlueprint bp
    ){
        if(Vars.headless || dock == null || pad == null || bp == null || bp.tiles.isEmpty()) return;
        cancelForPad(pad);

        pad.beginAssemblyAnimation();
        ActiveAssembly a = new ActiveAssembly(dock, pad, bp.copy());
        active.add(a);
        Sounds.shootLaser.at(a.dockX, a.dockY, 1.25f, 0.55f);
    }

    public static void cancelForPad(@Nullable SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null) return;
        for(int i = active.size - 1; i >= 0; i--){
            if(active.get(i).pad == pad){
                active.remove(i);
            }
        }
        pad.assemblyAnimating = false;
    }

    public static boolean isAnimatingForPad(@Nullable SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null) return false;
        for(int i = 0; i < active.size; i++){
            if(active.get(i).pad == pad) return true;
        }
        return false;
    }

    private static void updateAll(){
        if(Vars.state == null || Vars.state.isPaused() || active.isEmpty()) return;
        float dt = Time.delta / 60f;

        for(int i = active.size - 1; i >= 0; i--){
            ActiveAssembly a = active.get(i);
            if(a.pad == null || !a.pad.isValid() || !a.pad.hasLoadedShip()){
                if(a.pad != null) a.pad.assemblyAnimating = false;
                active.remove(i);
                continue;
            }

            a.elapsed += dt;
            int prevStage = a.lastSoundStage;
            int curStage = a.stageIndex();

            if(curStage > prevStage){
                a.lastSoundStage = curStage;
                switch(curStage){
                    case 1 -> Sounds.chargeLancer.at(a.shipCx, a.shipCy, 0.95f, 0.60f);
                    case 2 -> Sounds.shieldWave.at(a.shipCx, a.shipCy, 1.15f, 0.55f);
                    case 3 -> Sounds.healWave.at(a.shipCx, a.shipCy, 1.35f, 0.50f);
                    case 5 -> Sounds.door.at(a.padX, a.padY, 0.95f, 0.80f);
                }
            }

            if(a.elapsed >= a.totalDuration){
                a.pad.assemblyAnimating = false;
                a.pad.mountAnim = 1f;
                Fx.upgradeCore.at(a.padX, a.padY);
                Sounds.blockPlace3.at(a.padX, a.padY, 0.95f, 0.65f);
                active.remove(i);
            }
        }
    }

    private static void drawAll(){
        if(active.isEmpty()) return;
        float zPrev = Draw.z();

        for(ActiveAssembly a : active){
            drawAssembly(a);
        }

        Draw.reset();
        Draw.z(zPrev);
    }

    private static void drawAssembly(ActiveAssembly a){
        float t = a.elapsed;

        if(t < a.tGlowEnd){
            // Stages 1 & 2: ground ship snapshot intact beneath beams / highlight charge
            drawShipSnapshot(a);
        }

        if(t < a.tTetherEnd){
            // Stage 1: 4 dockyard corner beams shoot to ship bounding rectangle corners
            float u = Mathf.clamp(t / T_TETHER);
            float e = Interp.pow2Out.apply(u);
            drawCornerTethers(a, e, 1f, false);
            drawCornerLocks(a, e * 0.85f);
        }else if(t < a.tGlowEnd){
            // Stage 2: Tethers stay locked & pulsing while ship rectangle charges solid white-cyan
            float u = Mathf.clamp((t - a.tTetherEnd) / T_GLOW);
            float glow = Interp.pow2In.apply(u);
            drawCornerTethers(a, 1f, 0.85f + 0.15f * Mathf.sin(Time.time * 0.6f), true);
            drawCornerLocks(a, 0.95f);
            drawGlowingRect(a.shipCx, a.shipCy, a.shipW, a.shipH, 0f, glow, 0.35f + 0.65f * glow, false);
        }else if(t < a.tLiftEnd){
            // Stage 3: Tethers retract & solid glowing rectangle floats upward off the ground
            float u = Mathf.clamp((t - a.tGlowEnd) / T_LIFT);
            float tetherFade = 1f - Mathf.clamp(u / 0.40f);
            if(tetherFade > 0.01f){
                drawCornerTethers(a, 1f, tetherFade, false);
            }
            float zH = LIFT_Z * Interp.pow2Out.apply(u);
            float scale = 1f + 0.05f * Interp.pow2Out.apply(u);
            drawFloatingRectShadow(a.shipCx, a.shipCy, a.shipW * scale, a.shipH * scale, zH, 0.28f * Interp.pow2Out.apply(u));
            drawGlowingRect(a.shipCx, a.shipCy + zH * 0.55f, a.shipW * scale, a.shipH * scale, zH, 1f, 1f, true);
        }else if(t < a.tShrinkEnd){
            // Stage 4: Non-uniform compression while hovering -> exact 5x5 Rocket Launch Pad square
            float u = Mathf.clamp((t - a.tLiftEnd) / T_SHRINK);
            float s = nonUniformShrinkFrac(u);
            float bob = Mathf.sin((t - a.tLiftEnd) * 7f) * 0.7f;
            float zH = LIFT_Z + bob;
            float curW = Mathf.lerp(a.shipW * 1.05f, a.padSize, s);
            float curH = Mathf.lerp(a.shipH * 1.05f, a.padSize, s);

            drawFloatingRectShadow(a.shipCx, a.shipCy, curW, curH, zH, 0.28f);
            drawGlowingRect(a.shipCx, a.shipCy + zH * 0.55f, curW, curH, zH, 1f, 1f, true);

            // Inward-contracting magnetic compression border ring
            float ringW = curW + (1f - s) * 18f;
            float ringH = curH + (1f - s) * 18f;
            Draw.z(Layer.effect + 0.3f);
            Draw.blend(Blending.additive);
            Draw.color(GLOW_TETHER, (1f - u * 0.45f) * 0.78f);
            Lines.stroke(1.6f + (1f - s) * 1.4f);
            Lines.rect(a.shipCx - ringW * 0.5f, a.shipCy + zH * 0.55f - ringH * 0.5f, ringW, ringH);
            Draw.blend();
        }else if(t < a.tMoveEnd){
            // Stage 5: Glide pure-color square to the Rocket Launch Pad with echoes, lowering flush on arrival
            float u = Mathf.clamp((t - a.tShrinkEnd) / a.tMove);
            float posE = Interp.smoother.apply(u);
            float zH = u > 0.70f ? LIFT_Z * (1f - Interp.pow2In.apply((u - 0.70f) / 0.30f)) : LIFT_Z;
            float curX = Mathf.lerp(a.shipCx, a.padX, posE);
            float curY = Mathf.lerp(a.shipCy, a.padY, posE);

            // 3 translucent motion afterimage echoes trailing along the glide path
            Draw.z(Layer.effect + 0.05f);
            Draw.blend(Blending.additive);
            for(int k = 3; k >= 1; k--){
                float eu = Math.max(0f, u - k * 0.055f);
                float ee = Interp.smoother.apply(eu);
                float ez = eu > 0.70f ? LIFT_Z * (1f - Interp.pow2In.apply((eu - 0.70f) / 0.30f)) : LIFT_Z;
                float ex = Mathf.lerp(a.shipCx, a.padX, ee);
                float ey = Mathf.lerp(a.shipCy, a.padY, ee) + ez * 0.55f;
                float ea = (0.28f - k * 0.065f) * Mathf.clamp(u / 0.12f);
                Draw.color(GLOW_TETHER, ea);
                Fill.rect(ex, ey, a.padSize * (1f - k * 0.04f), a.padSize * (1f - k * 0.04f));
            }
            Draw.blend();

            if(zH > 0.3f){
                drawFloatingRectShadow(curX, curY, a.padSize, a.padSize, zH, 0.28f * (zH / LIFT_Z));
            }
            drawGlowingRect(curX, curY + zH * 0.55f, a.padSize, a.padSize, zH, 1f, 1f, true);
        }else{
            // Stage 6: Square dims & fades away on pad, revealing the 3D vertical rocket underneath
            float u = Mathf.clamp((t - a.tMoveEnd) / T_REVEAL);
            float rocketAlpha = Mathf.clamp((u - 0.05f) / 0.45f);
            float squareAlpha = 1f - Interp.pow2Out.apply(u);

            TextureRegion rocket = SpacecraftTransitEffect.resolveVerticalRocketRegion(a.bp);
            float drawSz = SpacecraftTransitEffect.verticalRocketDrawSize(a.bp);
            if(rocket != null && rocket.found() && rocketAlpha > 0.01f){
                Draw.z(Layer.blockOver - 0.1f);
                Draw.color(0f, 0f, 0f, 0.28f * rocketAlpha);
                Draw.rect(rocket, a.padX - 1.5f, a.padY - 1.5f, drawSz, drawSz, 0f);

                Draw.z(Layer.blockOver);
                Draw.color(1f, 1f, 1f, rocketAlpha);
                Draw.rect(rocket, a.padX, a.padY, drawSz, drawSz, 0f);
            }

            if(squareAlpha > 0.01f){
                // Smoothly dim pure bright flash down to soft fading pale glow
                float brightness = Mathf.lerp(1.0f, 0.55f, u);
                Draw.z(Layer.blockOver + 0.1f);
                Draw.color(GLOW_SOLID.r * brightness, GLOW_SOLID.g * brightness, GLOW_SOLID.b * brightness, squareAlpha);
                Fill.rect(a.padX, a.padY, a.padSize, a.padSize);

                Draw.blend(Blending.additive);
                Fill.light(a.padX, a.padY, 12, a.padSize * 0.85f, tmpCol.set(GLOW_TETHER).a(0.50f * squareAlpha), Color.clear);
                Draw.color(GLOW_WHITE, 0.90f * squareAlpha);
                Lines.stroke(1.8f);
                Lines.rect(a.padX - a.padSize * 0.5f, a.padY - a.padSize * 0.5f, a.padSize, a.padSize);
                Draw.blend();
            }
        }

        Draw.color();
    }

    private static void drawShipSnapshot(ActiveAssembly a){
        if(Vars.content == null) return;
        Draw.z(Layer.block);
        Draw.color();
        for(SpacecraftTileData td : a.bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;
            TextureRegion reg = blk instanceof SpacecraftModuleBlock mb ? mb.spacecraftIcon() : blk.fullIcon;
            if(reg == null || !reg.found()) continue;
            float wx = (a.bp.originX + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float wy = (a.bp.originY + td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float rot = blk.rotate ? td.rotation * 90f : 0f;
            Draw.rect(reg, wx, wy, blk.size * Vars.tilesize, blk.size * Vars.tilesize, rot);
        }
    }

    private static void drawCornerTethers(ActiveAssembly a, float reachFrac, float alpha, boolean ripple){
        Draw.z(Layer.effect + 0.15f);
        Draw.blend(Blending.additive);

        for(int k = 0; k < 4; k++){
            float x0 = a.dockCornersX[k];
            float y0 = a.dockCornersY[k];
            float x1 = Mathf.lerp(x0, a.shipCornersX[k], reachFrac);
            float y1 = Mathf.lerp(y0, a.shipCornersY[k], reachFrac);

            Draw.color(GLOW_TETHER, 0.72f * alpha);
            Lines.stroke(3.2f);
            Lines.line(x0, y0, x1, y1);

            Draw.color(GLOW_WHITE, 0.95f * alpha);
            Lines.stroke(1.3f);
            Lines.line(x0, y0, x1, y1);

            // Glowing anchor spark at beam origin & advancing tip
            Draw.color(GLOW_TETHER, 0.85f * alpha);
            Fill.circle(x0, y0, 2.2f);
            Draw.color(GLOW_WHITE, alpha);
            Fill.circle(x1, y1, 2.4f);

            if(ripple){
                float p = (Time.time * 0.045f + k * 0.25f) % 1f;
                float px = Mathf.lerp(x0, x1, p);
                float py = Mathf.lerp(y0, y1, p);
                Draw.color(GLOW_WHITE, alpha);
                Fill.circle(px, py, 2.1f);
            }
        }

        Draw.blend();
        Draw.color();
    }

    private static void drawCornerLocks(ActiveAssembly a, float alpha){
        Draw.z(Layer.effect + 0.1f);
        Draw.blend(Blending.additive);
        Draw.color(GLOW_TETHER, 0.75f * alpha);
        Lines.stroke(1.8f);
        Lines.rect(a.shipX0, a.shipY0, a.shipW, a.shipH);
        Draw.blend();
        Draw.color();
    }

    private static void drawFloatingRectShadow(float cx, float cy, float w, float h, float zHeight, float alpha){
        if(alpha <= 0.01f) return;
        Tmp.v1.trns(225f, zHeight * 0.65f);
        Draw.z(Layer.flyingUnit + 0.5f);
        Draw.color(0f, 0f, 0f, alpha);
        Fill.rect(cx + Tmp.v1.x, cy + Tmp.v1.y, w, h);
        Draw.color();
    }

    private static void drawGlowingRect(float cx, float cy, float w, float h, float zHeight, float fillAlpha, float haloIntensity, boolean elevated){
        Draw.z(elevated ? Layer.weather - 0.5f : Layer.effect + 0.18f);

        // Soft additive bloom halo around the luminous pure-color block
        Draw.blend(Blending.additive);
        float haloRad = Math.max(w, h) * 0.85f;
        Fill.light(cx, cy, 14, haloRad, tmpCol.set(GLOW_TETHER).a(0.45f * haloIntensity), Color.clear);
        Draw.blend();

        // Crisp solid pure-color highlight fill
        Draw.color(GLOW_SOLID, fillAlpha);
        Fill.rect(cx, cy, w, h);

        // Bright pure-white outer rim
        Draw.color(GLOW_WHITE, Math.min(1f, fillAlpha * 0.95f + 0.05f));
        Lines.stroke(elevated ? 2.0f : 1.6f);
        Lines.rect(cx - w * 0.5f, cy - h * 0.5f, w, h);
        Draw.color();
    }

    private static class ActiveAssembly{
        final SpacecraftLaunchPadBlock.LaunchPadBuild pad;
        final SpacecraftBlueprint bp;
        final float dockX, dockY;
        final float shipX0, shipY0, shipW, shipH, shipCx, shipCy;
        final float padX, padY, padSize;
        final float[] dockCornersX = new float[4];
        final float[] dockCornersY = new float[4];
        final float[] shipCornersX = new float[4];
        final float[] shipCornersY = new float[4];

        final float tTetherEnd;
        final float tGlowEnd;
        final float tLiftEnd;
        final float tShrinkEnd;
        final float tMove;
        final float tMoveEnd;
        final float totalDuration;

        float elapsed = 0f;
        int lastSoundStage = 0;

        ActiveAssembly(Building dock, SpacecraftLaunchPadBlock.LaunchPadBuild pad, SpacecraftBlueprint bp){
            this.pad = pad;
            this.bp = bp;
            this.dockX = dock.x;
            this.dockY = dock.y;
            float dockHalf = dock.block.size * Vars.tilesize * 0.5f;

            this.shipX0 = (bp.originX - 0.5f) * Vars.tilesize;
            this.shipY0 = (bp.originY - 0.5f) * Vars.tilesize;
            this.shipW = bp.width * Vars.tilesize;
            this.shipH = bp.height * Vars.tilesize;
            this.shipCx = shipX0 + shipW * 0.5f;
            this.shipCy = shipY0 + shipH * 0.5f;

            this.padX = pad.x;
            this.padY = pad.y;
            this.padSize = pad.block.size * Vars.tilesize;

            // Match BL, BR, TR, TL vertex order cleanly so tether beams never needlessly cross
            dockCornersX[0] = dockX - dockHalf; dockCornersY[0] = dockY - dockHalf;
            dockCornersX[1] = dockX + dockHalf; dockCornersY[1] = dockY - dockHalf;
            dockCornersX[2] = dockX + dockHalf; dockCornersY[2] = dockY + dockHalf;
            dockCornersX[3] = dockX - dockHalf; dockCornersY[3] = dockY + dockHalf;

            shipCornersX[0] = shipX0;         shipCornersY[0] = shipY0;
            shipCornersX[1] = shipX0 + shipW; shipCornersY[1] = shipY0;
            shipCornersX[2] = shipX0 + shipW; shipCornersY[2] = shipY0 + shipH;
            shipCornersX[3] = shipX0;         shipCornersY[3] = shipY0 + shipH;

            float dst = Mathf.dst(shipCx, shipCy, padX, padY);
            this.tMove = Mathf.clamp(0.75f + dst / 320f, 0.85f, 1.65f);
            this.tTetherEnd = T_TETHER;
            this.tGlowEnd = tTetherEnd + T_GLOW;
            this.tLiftEnd = tGlowEnd + T_LIFT;
            this.tShrinkEnd = tLiftEnd + T_SHRINK;
            this.tMoveEnd = tShrinkEnd + tMove;
            this.totalDuration = tMoveEnd + T_REVEAL;
        }

        int stageIndex(){
            if(elapsed < tTetherEnd) return 0;
            if(elapsed < tGlowEnd) return 1;
            if(elapsed < tLiftEnd) return 2;
            if(elapsed < tShrinkEnd) return 3;
            if(elapsed < tMoveEnd) return 4;
            return 5;
        }
    }
}
