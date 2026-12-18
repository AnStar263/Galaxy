package galaxy.spacecraft.entities;

import arc.*;
import arc.audio.*;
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
 * Renders live multi-block DIY spacecraft ascending on launch or descending on landing
 * (with atmospheric plasma reentry flames vs vacuum retro-thrust plumes), invoking
 * an atomic completion callback when touchdown finishes.
 */
public class SpacecraftTransitEffect{
    private static final Seq<ActiveTransit> active = new Seq<>();
    private static boolean initialized = false;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> active.clear());
        Events.run(Trigger.update, SpacecraftTransitEffect::updateAll);
        Events.run(Trigger.draw, SpacecraftTransitEffect::drawAll);
    }

    public static void spawnLaunch(SpacecraftBlueprint bp, int originTileX, int originTileY){
        if(Vars.headless || bp == null || bp.tiles.isEmpty()) return;
        ActiveTransit tr = new ActiveTransit(bp.copy(), originTileX, originTileY, true, false, null);
        active.add(tr);
        Sounds.padLaunch.at(tr.baseWorldX(), tr.baseWorldY(), 1.1f);
        Effect.shake(5f, 20f, tr.baseWorldX(), tr.baseWorldY());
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
        ActiveTransit tr = new ActiveTransit(bp.copy(), originTileX, originTileY, false, hasAtmosphere, onTouchdown);
        active.add(tr);
    }

    private static void updateAll(){
        if(Vars.state == null || Vars.state.isPaused()) return;
        for(int i = active.size - 1; i >= 0; i--){
            ActiveTransit tr = active.get(i);
            tr.elapsed += Time.delta / 60f;
            float f = Mathf.clamp(tr.elapsed / tr.duration);

            if(tr.launching){
                if(Mathf.chanceDelta(0.75)){
                    emitExhaust(tr, f, false);
                }
            }else{
                if(Mathf.chanceDelta(0.85)){
                    emitExhaust(tr, 1f - f, tr.hasAtmosphere);
                }
            }

            if(tr.elapsed >= tr.duration){
                active.remove(i);
                if(!tr.launching){
                    Sounds.explosion.at(tr.baseWorldX(), tr.baseWorldY(), 0.7f);
                    Effect.shake(6f, 24f, tr.baseWorldX(), tr.baseWorldY());
                    Fx.scatheExplosion.at(tr.baseWorldX(), tr.baseWorldY());
                    if(tr.onTouchdown != null){
                        tr.onTouchdown.run();
                    }
                }
            }
        }
    }

    private static void emitExhaust(ActiveTransit tr, float thrustPhase, boolean plasmaReentry){
        float alt = tr.launching ? Interp.pow3In.apply(thrustPhase) * 900f : Interp.pow2Out.apply(thrustPhase) * 900f;
        float sway = Mathf.sin(tr.elapsed * 9f) * (1f - thrustPhase) * 4f;
        float baseX = tr.baseWorldX() + sway;
        float baseY = tr.baseWorldY() + alt;

        for(SpacecraftTileData td : tr.bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
            float cxTile = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
            float cyTile = td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f;
            float rx = (cxTile - (tr.bp.width - 1) * 0.5f) * Vars.tilesize;
            float ry = (cyTile - (tr.bp.height - 1) * 0.5f - blk.size * 0.5f) * Vars.tilesize;
            float wx = baseX + rx;
            float wy = baseY + ry;
            if(plasmaReentry && !tr.launching && thrustPhase > 0.35f){
                Fx.fire.at(wx + Mathf.range(6f), wy + Vars.tilesize * tr.bp.height * 0.45f);
            }else if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
                Fx.lancerLaserCharge.at(wx, wy, 270f, Pal.lancerLaser);
            }else{
                Fx.launchPod.at(wx, wy);
            }
        }
    }

    private static void drawAll(){
        if(active.isEmpty()) return;
        float zPrev = Draw.z();
        Draw.z(Layer.flyingUnit + 6f);
        for(ActiveTransit tr : active){
            float f = Mathf.clamp(tr.elapsed / tr.duration);
            float alt = tr.launching ? Interp.pow3In.apply(f) * 900f : Interp.pow2Out.apply(1f - f) * 900f;
            float scale = tr.launching ? (1f + f * 0.35f) : (1.35f - f * 0.35f);
            float alpha = tr.launching ? (1f - Mathf.clamp((f - 0.72f) / 0.28f)) : Mathf.clamp(f / 0.15f);
            float cx = tr.baseWorldX() + Mathf.sin(tr.elapsed * 9f) * 2f;
            float cy = tr.baseWorldY() + alt;

            // Shadow on ground shrinking as altitude rises
            Draw.color(0f, 0f, 0f, 0.35f * alpha * (1f - Math.min(1f, alt / 600f)));
            Fill.rect(tr.baseWorldX(), tr.baseWorldY(), tr.bp.width * Vars.tilesize * 0.9f, tr.bp.height * Vars.tilesize * 0.9f);

            Draw.color(1f, 1f, 1f, alpha);
            for(SpacecraftTileData td : tr.bp.tiles){
                Block blk = Vars.content.block(td.blockName);
                if(blk == null) continue;
                TextureRegion reg = blk instanceof SpacecraftModuleBlock mb ? mb.spacecraftIcon() : blk.fullIcon;
                if(reg == null || !reg.found()) continue;
                float cxTile = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float cyTile = td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float rx = (cxTile - (tr.bp.width - 1) * 0.5f) * Vars.tilesize * scale;
                float ry = (cyTile - (tr.bp.height - 1) * 0.5f) * Vars.tilesize * scale;
                Draw.rect(reg, cx + rx, cy + ry, reg.width * Draw.scl * scale, reg.height * Draw.scl * scale);
            }

            // Thruster plume cones
            for(SpacecraftTileData td : tr.bp.tiles){
                Block blk = Vars.content.block(td.blockName);
                if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
                float cxTile = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float cyTile = td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float rx = (cxTile - (tr.bp.width - 1) * 0.5f) * Vars.tilesize * scale;
                float ry = (cyTile - (tr.bp.height - 1) * 0.5f - blk.size * 0.5f) * Vars.tilesize * scale;
                Color flame = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC
                    ? Color.valueOf("a6e8ff") : Pal.lightPyraFlame;
                Draw.color(flame, 0.85f * alpha);
                float len = (18f + Mathf.sin(Time.time * 0.9f + td.dx) * 5f) * scale;
                Fill.tri(cx + rx - 4f * scale, cy + ry, cx + rx + 4f * scale, cy + ry, cx + rx, cy + ry - len);
            }

            // Atmospheric plasma reentry halo on top nosecone when descending through air
            if(!tr.launching && tr.hasAtmosphere && f < 0.78f){
                float plasmaAlpha = Mathf.clamp((0.78f - f) / 0.5f) * 0.65f;
                Draw.blend(Blending.additive);
                Draw.color(Pal.lightPyraFlame, plasmaAlpha);
                float hw = tr.bp.width * Vars.tilesize * 0.52f * scale;
                float topY = cy + tr.bp.height * Vars.tilesize * 0.45f * scale;
                Fill.tri(cx - hw, topY - 4f * scale, cx + hw, topY - 4f * scale, cx, topY + 12f * scale);
                Draw.blend();
            }
            Draw.color();
        }
        Draw.z(zPrev);
    }

    private static class ActiveTransit{
        final SpacecraftBlueprint bp;
        final int originTileX, originTileY;
        final boolean launching;
        final boolean hasAtmosphere;
        final Runnable onTouchdown;
        final float duration;
        float elapsed;

        ActiveTransit(SpacecraftBlueprint bp, int originTileX, int originTileY, boolean launching, boolean hasAtmosphere, Runnable onTouchdown){
            this.bp = bp;
            this.originTileX = originTileX;
            this.originTileY = originTileY;
            this.launching = launching;
            this.hasAtmosphere = hasAtmosphere;
            this.onTouchdown = onTouchdown;
            this.duration = launching ? 2.4f : 2.6f;
        }

        float baseWorldX(){
            return (originTileX + (bp.width - 1) * 0.5f) * Vars.tilesize;
        }

        float baseWorldY(){
            return (originTileY + (bp.height - 1) * 0.5f) * Vars.tilesize;
        }
    }
}
