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
import mindustry.entities.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * Renders top-down +Z vertical-perspective liftoff & touchdown for DIY spacecraft
 * using dedicated vertical rocket launch vehicles (T1/T2/T3) rising out of pad deluge
 * steam with volumetric 3D underside depth, 225-deg solar shadow separation, smooth
 * concentric thruster glow, and atmospheric reentry plasma dome.
 */
public class SpacecraftTransitEffect{
    private static final Seq<ActiveTransit> active = new Seq<>();
    private static boolean initialized = false;
    private static final Color tmpCol = new Color();
    private static final Color psionicGlow = Color.valueOf("7fd8ff");

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> active.clear());
        Events.run(Trigger.update, SpacecraftTransitEffect::updateAll);
        Events.run(Trigger.draw, SpacecraftTransitEffect::drawAll);
    }

    public static float verticalRocketDrawSize(@Nullable SpacecraftBlueprint bp){
        if(bp == null) return 28f;
        if(bp.commandTier >= 3) return 38f;
        if(bp.commandTier == 2) return 34f;
        return 28f;
    }

    public static void spawnLaunch(SpacecraftBlueprint bp, int originTileX, int originTileY){
        if(Vars.headless || bp == null || bp.tiles.isEmpty()) return;
        float wx = (originTileX + (bp.width - 1) * 0.5f) * Vars.tilesize;
        float wy = (originTileY + (bp.height - 1) * 0.5f) * Vars.tilesize;
        float drawSz = verticalRocketDrawSize(bp);
        ActiveTransit tr = new ActiveTransit(bp.copy(), wx, wy, drawSz, true, false, false, null);
        active.add(tr);
        Sounds.padLaunch.at(tr.baseWorldX(), tr.baseWorldY(), 1.0f);
        Effect.shake(6f, 26f, tr.baseWorldX(), tr.baseWorldY());
    }

    /** Seamless top-down vertical liftoff starting directly from the Rocket Launch Pad at exact draw size & position. */
    public static void spawnLaunchFromPad(SpacecraftBlueprint bp, float worldX, float worldY, float startDrawSize){
        if(Vars.headless || bp == null || bp.tiles.isEmpty()) return;
        ActiveTransit tr = new ActiveTransit(bp.copy(), worldX, worldY, startDrawSize, true, true, false, null);
        active.add(tr);
        Sounds.padLaunch.at(worldX, worldY, 1.0f);
        Effect.shake(6f, 26f, worldX, worldY);
    }

    public static void spawnLanding(SpacecraftBlueprint bp, int originTileX, int originTileY, boolean hasAtmosphere, Runnable onTouchdown){
        if(Vars.headless){
            if(onTouchdown != null) onTouchdown.run();
            return;
        }
        if(bp == null || bp.tiles.isEmpty()){
            if(onTouchdown != null) onTouchdown.run();
            return;
        }
        float wx = (originTileX + (bp.width - 1) * 0.5f) * Vars.tilesize;
        float wy = (originTileY + (bp.height - 1) * 0.5f) * Vars.tilesize;
        float drawSz = verticalRocketDrawSize(bp);
        ActiveTransit tr = new ActiveTransit(bp.copy(), wx, wy, drawSz, false, false, hasAtmosphere, onTouchdown);
        active.add(tr);
    }

    /** Vertical top-down touchdown directly onto the exact center of a 5x5 Rocket Launch Pad. */
    public static void spawnLandingOntoPad(SpacecraftBlueprint bp, float padWorldX, float padWorldY, boolean hasAtmosphere, Runnable onTouchdown){
        if(Vars.headless || bp == null || bp.tiles.isEmpty()){
            if(onTouchdown != null) onTouchdown.run();
            return;
        }
        float drawSz = verticalRocketDrawSize(bp);
        ActiveTransit tr = new ActiveTransit(bp.copy(), padWorldX, padWorldY, drawSz, false, true, hasAtmosphere, onTouchdown);
        active.add(tr);
    }

    private static void updateAll(){
        if(Vars.state == null || Vars.state.isPaused()) return;
        for(int i = active.size - 1; i >= 0; i--){
            ActiveTransit tr = active.get(i);
            tr.elapsed += Time.delta / 60f;
            float f = Mathf.clamp(tr.elapsed / tr.duration);

            if(tr.launching){
                updateLaunchParticles(tr, f);
            }else{
                updateLandingParticles(tr, f);
            }

            if(tr.elapsed >= tr.duration){
                active.remove(i);
                if(!tr.launching){
                    Sounds.explosion.at(tr.baseWorldX(), tr.baseWorldY(), 0.72f);
                    Effect.shake(7f, 28f, tr.baseWorldX(), tr.baseWorldY());
                    Fx.scatheExplosion.at(tr.baseWorldX(), tr.baseWorldY());
                    if(tr.onTouchdown != null){
                        tr.onTouchdown.run();
                    }
                }
            }
        }
    }

    private static void updateLaunchParticles(ActiveTransit tr, float f){
        float lift = Mathf.clamp((f - 0.22f) / 0.78f);
        float zProg = Interp.pow3In.apply(lift);
        float cx = tr.shipWorldX(lift, true);
        float cy = tr.shipWorldY(lift, true);

        // Dense pad deluge steam & radial blast smoke during ignition and early liftoff
        if(f < 0.42f){
            float ign = Mathf.clamp(f / 0.24f);
            if(Mathf.chanceDelta(0.45 + 0.45 * ign)){
                float ang = Mathf.random(360f);
                float dist = tr.baseDrawSize * (0.28f + ign * 0.65f);
                Tmp.v1.trns(ang, dist);
                Fx.rocketSmokeLarge.at(tr.baseWorldX() + Tmp.v1.x, tr.baseWorldY() + Tmp.v1.y, ign * 0.7f);
            }
            if(f < 0.28f && Mathf.chanceDelta(0.22)){
                Effect.shake(2.5f * ign, 8f, tr.baseWorldX(), tr.baseWorldY());
            }
        }

        // High-altitude engine exhaust trail column
        if(tr.smokeInterval.get(3.0f - zProg * 1.8f)){
            float r = tr.baseDrawSize * (0.14f + zProg * 0.16f);
            Fx.rocketSmokeLarge.at(cx + Mathf.range(r), cy + Mathf.range(r), lift);
            if(tr.hasPsionic && Mathf.chance(0.4)){
                Fx.lancerLaserCharge.at(cx + Mathf.range(r * 0.5f), cy + Mathf.range(r * 0.5f), 270f, psionicGlow);
            }
        }
    }

    private static void updateLandingParticles(ActiveTransit tr, float f){
        float rem = 1f - f;
        float cx = tr.shipWorldX(rem, false);
        float cy = tr.shipWorldY(rem, false);

        if(tr.smokeInterval.get(2.6f)){
            if(tr.hasAtmosphere && f < 0.72f){
                Fx.fire.at(cx + Mathf.range(tr.baseDrawSize * 0.35f), cy + Mathf.range(tr.baseDrawSize * 0.35f));
                Fx.rocketSmokeLarge.at(cx + Mathf.range(tr.baseDrawSize * 0.4f), cy + Mathf.range(tr.baseDrawSize * 0.4f), f);
            }else if(f > 0.62f){
                float ang = Mathf.random(360f);
                float ring = tr.baseDrawSize * (0.35f + (1f - rem) * 0.55f);
                Tmp.v1.trns(ang, ring);
                Fx.rocketSmokeLarge.at(tr.baseWorldX() + Tmp.v1.x, tr.baseWorldY() + Tmp.v1.y, 0.5f);
            }
        }
    }

    private static void drawAll(){
        if(active.isEmpty()) return;
        float zPrev = Draw.z();

        for(ActiveTransit tr : active){
            float f = Mathf.clamp(tr.elapsed / tr.duration);
            if(tr.launching){
                drawLaunch(tr, f);
            }else{
                drawLanding(tr, f);
            }
        }

        Draw.reset();
        Draw.z(zPrev);
    }

    private static void drawLaunch(ActiveTransit tr, float f){
        float ign = Mathf.clamp(f / 0.22f);
        float emerge = tr.fromPad ? 1f : Mathf.clamp(f / 0.16f);
        float lift = Mathf.clamp((f - 0.22f) / 0.78f);
        float zProg = Interp.pow3In.apply(lift);

        float alpha = emerge * (1f - Mathf.clamp(Interp.pow2In.apply(Mathf.clamp((f - 0.75f) / 0.25f))));
        float scale = 1f + zProg * 2.0f;
        float rumble = f < 0.30f ? (1.2f * ign) : (0.4f * (1f - lift));
        float cx = tr.shipWorldX(lift, true) + Mathf.range(rumble);
        float cy = tr.shipWorldY(lift, true) + Mathf.range(rumble);
        float drawSize = tr.baseDrawSize * scale;
        float rot = zProg * 45f;

        TextureRegion rocket = resolveVerticalRocketRegion(tr.bp);
        if(rocket == null) return;

        // 1. Concentric pad deluge shockwave ring
        if(f < 0.48f){
            float wave = Mathf.clamp(f / 0.48f);
            Draw.z(Layer.effect);
            Draw.blend(Blending.additive);
            float baseRad = tr.baseDrawSize * (0.48f + wave * 1.1f);
            Draw.color(Pal.lightPyraFlame, (1f - wave) * 0.50f);
            Lines.stroke(3.2f * (1f - wave * 0.5f));
            Lines.circle(tr.baseWorldX(), tr.baseWorldY(), baseRad);
            Draw.blend();
        }

        // 2. 225-deg solar shadow silhouette separating across ground as Z-altitude rises
        Tmp.v1.trns(225f, zProg * 260f);
        drawRocketShadow(rocket, cx + Tmp.v1.x, cy + Tmp.v1.y, drawSize, rot, 0.26f * alpha * (1f - zProg * 0.45f));

        // 3. Soft concentric radial thruster bloom beneath vehicle (no harsh cross-spikes)
        drawConcentricEngineGlow(tr, cx, cy, drawSize, alpha, Math.max(ign, 0.9f));

        // 4. Volumetric 3D underside depth stack + crisp top vertical rocket sprite
        drawVolumetricRocket(rocket, cx, cy, drawSize, scale, rot, alpha);
    }

    private static void drawLanding(ActiveTransit tr, float f){
        float rem = 1f - f;
        float zProg = Interp.pow3Out.apply(rem);
        float alpha = Mathf.clamp(f / 0.14f);
        float settleFade = f > 0.88f ? (1f - Mathf.clamp((f - 0.88f) / 0.12f) * 0.25f) : 1f;
        float scale = 1f + zProg * 1.9f;
        float cx = tr.shipWorldX(rem, false);
        float cy = tr.shipWorldY(rem, false);
        float drawSize = tr.baseDrawSize * scale;
        float rot = zProg * 45f;

        TextureRegion rocket = resolveVerticalRocketRegion(tr.bp);
        if(rocket == null) return;

        // 1. Ground shockwave ring on final touchdown
        if(f > 0.70f){
            float wave = Mathf.clamp((f - 0.70f) / 0.30f);
            Draw.z(Layer.effect);
            Draw.blend(Blending.additive);
            float baseRad = tr.baseDrawSize * (0.42f + wave * 1.05f);
            Draw.color(Pal.lightPyraFlame, (1f - wave) * 0.45f);
            Lines.stroke(3f * (1f - wave * 0.5f));
            Lines.circle(tr.baseWorldX(), tr.baseWorldY(), baseRad);
            Draw.blend();
        }

        // 2. Converging 225-deg ground shadow
        Tmp.v1.trns(225f, zProg * 240f);
        drawRocketShadow(rocket, cx + Tmp.v1.x, cy + Tmp.v1.y, drawSize, rot, 0.26f * alpha * (1f - zProg * 0.4f));

        // 3. Concentric retro-thruster bloom beneath vehicle
        float retroIntensity = f > 0.58f ? Mathf.clamp((f - 0.58f) / 0.25f) : 0.40f;
        drawConcentricEngineGlow(tr, cx, cy, drawSize, alpha * settleFade, retroIntensity);

        // 4. Volumetric 3D vertical rocket vehicle
        drawVolumetricRocket(rocket, cx, cy, drawSize, scale, rot, alpha * settleFade);

        // 5. Blazing atmospheric reentry plasma dome wrapping descending vehicle
        if(tr.hasAtmosphere && f < 0.76f){
            float heatAlpha = Mathf.clamp((0.76f - f) / 0.45f) * 0.72f * alpha;
            float radius = drawSize * 0.62f;
            Draw.z(Layer.weather);
            Draw.blend(Blending.additive);
            Fill.light(cx, cy, 14, radius * 1.30f, tmpCol.set(Pal.lightPyraFlame).a(heatAlpha * 0.80f), Color.clear);
            Draw.color(Pal.lightPyraFlame, heatAlpha);
            Lines.stroke(3.0f * scale);
            Lines.circle(cx, cy, radius * 0.78f);
            Draw.blend();
        }
    }

    public static TextureRegion resolveVerticalRocketRegion(SpacecraftBlueprint bp){
        if(Core.atlas == null) return null;
        String name = bp.commandTier >= 3 ? "galaxy-rocket-vertical-t3"
            : (bp.commandTier == 2 ? "galaxy-rocket-vertical-t2" : "galaxy-rocket-vertical-t1");
        if(Core.atlas.has(name)){
            return Core.atlas.find(name);
        }
        // Headless/fallback
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(blk instanceof SpacecraftCommandBlock && blk.fullIcon != null && blk.fullIcon.found()){
                return blk.fullIcon;
            }
        }
        return null;
    }

    private static void drawRocketShadow(TextureRegion rocket, float sx, float sy, float drawSize, float rot, float shadowAlpha){
        if(shadowAlpha <= 0.01f) return;
        Draw.z(Layer.flyingUnit + 1f);
        Draw.color(0f, 0f, 0f, shadowAlpha);
        Draw.rect(rocket, sx, sy, drawSize, drawSize, rot);
        Draw.color();
    }

    private static void drawConcentricEngineGlow(ActiveTransit tr, float cx, float cy, float drawSize, float alpha, float intensity){
        if(intensity <= 0.02f) return;
        Color glowCol = tr.hasPsionic ? psionicGlow : Pal.engine;
        Draw.z(Layer.effect + 0.001f);
        Draw.blend(Blending.additive);

        // Soft ambient plume glow wider than rocket fairing (shows cleanly around all sides of the top-down hull)
        float outerRad = drawSize * (0.72f + 0.16f * Mathf.sin(Time.time * 0.5f));
        Fill.light(cx, cy, 16, outerRad, tmpCol.set(glowCol).a(0.62f * alpha * intensity), Color.clear);

        float innerRad = drawSize * 0.42f;
        Fill.light(cx, cy, 14, innerRad, tmpCol.set(Color.white).a(0.45f * alpha * intensity), Color.clear);

        // Subtle flickering nozzle edge ring
        Draw.color(glowCol, 0.52f * alpha * intensity);
        Lines.stroke(drawSize * 0.045f);
        Lines.circle(cx, cy, drawSize * (0.30f + 0.03f * Mathf.sin(Time.time * 0.9f)));

        Draw.blend();
        Draw.color();
    }

    private static void drawVolumetricRocket(TextureRegion rocket, float cx, float cy, float drawSize, float scale, float rot, float alpha){
        Draw.z(Layer.weather - 1f);

        // 3 darkened volumetric underside slices shifted along 225-deg depth axis for tangible 3D fuselage height
        float thickness = Math.max(0f, (scale - 1f) * 5.0f);
        if(thickness > 0.35f){
            for(int layer = 3; layer >= 1; layer--){
                Tmp.v1.trns(225f, thickness * (layer / 3f));
                float shade = 0.25f + 0.15f * (3 - layer);
                Draw.color(shade, shade, shade + 0.04f, alpha);
                Draw.rect(rocket, cx + Tmp.v1.x, cy + Tmp.v1.y, drawSize, drawSize, rot);
            }
        }

        // Bright sunlit upper rocket fairing
        Draw.color(1f, 1f, 1f, alpha);
        Draw.rect(rocket, cx, cy, drawSize, drawSize, rot);
        Draw.color();
    }

    private static class ActiveTransit{
        final SpacecraftBlueprint bp;
        final float originWorldX, originWorldY;
        final boolean launching;
        final boolean fromPad;
        final boolean hasAtmosphere;
        final Runnable onTouchdown;
        final float duration;
        final float baseDrawSize;
        final boolean hasPsionic;
        final Interval smokeInterval = new Interval();
        float elapsed;

        ActiveTransit(SpacecraftBlueprint bp, float originWorldX, float originWorldY, float baseDrawSize,
                      boolean launching, boolean fromPad, boolean hasAtmosphere, Runnable onTouchdown){
            this.bp = bp;
            this.originWorldX = originWorldX;
            this.originWorldY = originWorldY;
            this.launching = launching;
            this.fromPad = fromPad;
            this.hasAtmosphere = hasAtmosphere;
            this.onTouchdown = onTouchdown;
            this.duration = launching ? 4.6f : 4.8f;
            this.baseDrawSize = Math.max(24f, baseDrawSize);

            boolean psi = false;
            if(Vars.content != null){
                for(SpacecraftTileData td : bp.tiles){
                    Block blk = Vars.content.block(td.blockName);
                    if(blk instanceof SpacecraftThrusterBlock tb && tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
                        psi = true;
                        break;
                    }
                }
            }
            this.hasPsionic = psi;
        }

        float baseWorldX(){
            return originWorldX;
        }

        float baseWorldY(){
            return originWorldY;
        }

        float shipWorldX(float lift, boolean launch){
            float f = launch ? Interp.pow2In.apply(lift) : Interp.pow2Out.apply(lift);
            return baseWorldX() + f * 22f;
        }

        float shipWorldY(float lift, boolean launch){
            float f = launch ? Interp.pow4In.apply(lift) : Interp.pow3Out.apply(lift);
            return baseWorldY() + f * 135f;
        }
    }
}
