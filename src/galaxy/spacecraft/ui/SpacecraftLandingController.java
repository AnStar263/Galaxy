package galaxy.spacecraft.ui;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.util.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.system.*;
import mindustry.*;
import mindustry.core.*;
import mindustry.game.EventType.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * Interactive blueprint-style placement controller for:
 *   1. Manual orbital spacecraft touchdown (unlimited range on target map).
 *   2. Manual Rocket Launch Pad unloading (restricted to PAD_UNLOAD_RANGE_TILES around the pad).
 */
public class SpacecraftLandingController{
    private static @Nullable SpacecraftInstance activeShip = null;
    private static @Nullable SpacecraftLaunchPadBlock.LaunchPadBuild activePad = null;
    private static boolean initialized = false;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> cancel());
        Events.run(Trigger.update, SpacecraftLandingController::update);
        Events.run(Trigger.draw, SpacecraftLandingController::draw);
    }

    public static void startManualLanding(SpacecraftInstance ship){
        if(ship == null || ship.status != SpacecraftInstance.Status.ORBITING) return;
        activePad = null;
        activeShip = ship;
        clearSelectedBuildBlock();
        showToastKey("galaxy.space.ui.pick-landing",
            "Click an open area on the map to land (Right-click / ESC to cancel)");
    }

    public static void startManualPadUnload(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null || !pad.isValid() || !pad.hasLoadedShip()) return;
        activeShip = null;
        activePad = pad;
        clearSelectedBuildBlock();
        showToastKey("galaxy.space.ui.pick-unload",
            "Click clear ground within Launch Pad range to unload spacecraft (Right-click / ESC to cancel)");
    }

    public static boolean isSelecting(){
        return activeShip != null || activePad != null;
    }

    public static void cancel(){
        activeShip = null;
        activePad = null;
    }

    private static @Nullable SpacecraftBlueprint currentBlueprint(){
        if(activePad != null && activePad.isValid() && activePad.hasLoadedShip()){
            return activePad.loadedShip;
        }
        if(activeShip != null){
            return activeShip.design;
        }
        return null;
    }

    private static void clearSelectedBuildBlock(){
        if(Vars.control != null && Vars.control.input != null){
            Vars.control.input.block = null;
        }
    }

    private static void showToastKey(String key, String fallback){
        if(Vars.ui != null && Vars.ui.hudfrag != null){
            Vars.ui.hudfrag.showToast(Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback);
        }
    }

    private static void update(){
        if(!isSelecting() || Vars.headless) return;
        if(Vars.state == null || !Vars.state.isGame()){
            cancel();
            return;
        }
        if(activePad != null && (!activePad.isValid() || !activePad.hasLoadedShip())){
            cancel();
            return;
        }
        clearSelectedBuildBlock();

        if(Core.input.keyTap(KeyCode.escape) || Core.input.keyTap(KeyCode.mouseRight)){
            cancel();
            return;
        }
        if(Core.input.keyTap(KeyCode.mouseLeft) && !Core.scene.hasMouse()){
            SpacecraftBlueprint bp = currentBlueprint();
            if(bp == null){
                cancel();
                return;
            }
            int mx = World.toTile(Core.input.mouseWorldX());
            int my = World.toTile(Core.input.mouseWorldY());
            int ox = mx - bp.width / 2;
            int oy = my - bp.height / 2;

            if(activePad != null){
                if(!SpacecraftFleetSystem.isWithinPadUnloadRange(activePad, bp, ox, oy)){
                    showToastKey("galaxy.space.err.unload-range",
                        "Placement is outside Rocket Launch Pad unload range!");
                    return;
                }
                if(SpacecraftFleetSystem.unmountShipFromPadAt(activePad, ox, oy)){
                    cancel();
                    showToastKey("galaxy.space.msg.unmounted",
                        "Spacecraft unloaded onto open ground.");
                }
            }else if(activeShip != null){
                if(SpacecraftFleetSystem.canPlaceShipAt(bp, ox, oy)){
                    SpacecraftInstance ship = activeShip;
                    cancel();
                    SpacecraftFleetSystem.landShipAt(ship, ox, oy, Vars.player.team());
                }
            }
        }
    }

    private static void draw(){
        if(!isSelecting() || Vars.headless || Vars.world == null) return;
        SpacecraftBlueprint bp = currentBlueprint();
        if(bp == null) return;

        int mx = World.toTile(Core.input.mouseWorldX());
        int my = World.toTile(Core.input.mouseWorldY());
        int ox = mx - bp.width / 2;
        int oy = my - bp.height / 2;

        boolean inRange = activePad == null || SpacecraftFleetSystem.isWithinPadUnloadRange(activePad, bp, ox, oy);
        boolean spaceOk = SpacecraftFleetSystem.canPlaceShipAt(bp, ox, oy);
        boolean allOk = inRange && spaceOk;
        Color overallCol = allOk ? Pal.heal : Pal.remove;

        float zPrev = Draw.z();

        // Draw allowed unload range ring & guide line when unloading from a Rocket Launch Pad
        if(activePad != null){
            float rangeWorld = SpacecraftFleetSystem.PAD_UNLOAD_RANGE_TILES * Vars.tilesize;
            float shipCx = (ox + (bp.width - 1) * 0.5f) * Vars.tilesize;
            float shipCy = (oy + (bp.height - 1) * 0.5f) * Vars.tilesize;
            Draw.z(Layer.overlayUI - 0.1f);
            Drawf.dashCircle(activePad.x, activePad.y, rangeWorld, inRange ? Pal.accent : Pal.remove);
            Drawf.dashLine(allOk ? Pal.heal : Pal.remove, activePad.x, activePad.y, shipCx, shipCy);
        }

        // Blueprint-style block sprite ghost preview with per-tile obstruction highlights
        Draw.z(Layer.overlayUI);
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;

            boolean blocked = !inRange || !isTileFootprintClear(blk, ox + td.dx, oy + td.dy);
            float cx = (ox + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float cy = (oy + td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float sz = blk.size * Vars.tilesize;

            TextureRegion reg = blk instanceof SpacecraftModuleBlock mb ? mb.spacecraftIcon() : blk.fullIcon;
            if(reg != null && reg.found()){
                float rot = blk.rotate ? td.rotation * 90f : 0f;
                if(blocked){
                    Draw.color(1f, 0.45f, 0.45f, 0.58f);
                }else{
                    Draw.color(1f, 1f, 1f, 0.68f);
                }
                Draw.rect(reg, cx, cy, sz, sz, rot);
            }

            Color tileCol = blocked ? Pal.remove : Pal.heal;
            Draw.color(tileCol, blocked ? 0.28f : 0.14f);
            Fill.rect(cx, cy, sz, sz);
            Draw.color(tileCol, blocked ? 0.92f : 0.50f);
            Lines.stroke(blocked ? 1.4f : 1.0f);
            Lines.rect(cx - sz * 0.5f, cy - sz * 0.5f, sz, sz);
        }

        // Outer bounding box outline
        float bx0 = (ox - 0.5f) * Vars.tilesize;
        float by0 = (oy - 0.5f) * Vars.tilesize;
        Draw.color(overallCol, 0.90f);
        Lines.stroke(1.6f);
        Lines.rect(bx0, by0, bp.width * Vars.tilesize, bp.height * Vars.tilesize);

        Draw.color();
        Draw.z(zPrev);
    }

    private static boolean isTileFootprintClear(Block blk, int centerTx, int centerTy){
        int bx0 = centerTx + blk.sizeOffset;
        int by0 = centerTy + blk.sizeOffset;
        for(int x = bx0; x < bx0 + blk.size; x++){
            for(int y = by0; y < by0 + blk.size; y++){
                Tile t = Vars.world.tile(x, y);
                if(t == null || t.solid() || t.build != null || t.floor().isDeep()){
                    return false;
                }
            }
        }
        return true;
    }
}
