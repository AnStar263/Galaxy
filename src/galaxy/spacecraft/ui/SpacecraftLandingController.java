package galaxy.spacecraft.ui;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.system.*;
import mindustry.*;
import mindustry.core.*;
import mindustry.game.EventType.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * Interactive manual touchdown site selector showing live green/red spacecraft footprint preview.
 */
public class SpacecraftLandingController{
    private static SpacecraftInstance activeShip = null;
    private static boolean initialized = false;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> activeShip = null);
        Events.run(Trigger.update, SpacecraftLandingController::update);
        Events.run(Trigger.draw, SpacecraftLandingController::draw);
    }

    public static void startManualLanding(SpacecraftInstance ship){
        if(ship == null || ship.status != SpacecraftInstance.Status.ORBITING) return;
        activeShip = ship;
        if(Vars.ui != null && Vars.ui.hudfrag != null){
            Vars.ui.hudfrag.showToast(Core.bundle.has("galaxy.space.ui.pick-landing")
                ? Core.bundle.get("galaxy.space.ui.pick-landing")
                : "Click an open area on the map to land (Right-click / ESC to cancel)");
        }
    }

    public static boolean isSelecting(){
        return activeShip != null;
    }

    public static void cancel(){
        activeShip = null;
    }

    private static void update(){
        if(activeShip == null || Vars.headless) return;
        if(Vars.state == null || !Vars.state.isGame()){
            activeShip = null;
            return;
        }
        if(Core.input.keyTap(KeyCode.escape) || Core.input.keyTap(KeyCode.mouseRight)){
            activeShip = null;
            return;
        }
        if(Core.input.keyTap(KeyCode.mouseLeft) && !Core.scene.hasMouse()){
            int mx = World.toTile(Core.input.mouseWorldX());
            int my = World.toTile(Core.input.mouseWorldY());
            int ox = mx - activeShip.design.width / 2;
            int oy = my - activeShip.design.height / 2;
            if(SpacecraftFleetSystem.canPlaceShipAt(activeShip.design, ox, oy)){
                SpacecraftInstance ship = activeShip;
                activeShip = null;
                SpacecraftFleetSystem.landShipAt(ship, ox, oy, Vars.player.team());
            }
        }
    }

    private static void draw(){
        if(activeShip == null || Vars.headless || Vars.world == null) return;
        int mx = World.toTile(Core.input.mouseWorldX());
        int my = World.toTile(Core.input.mouseWorldY());
        int ox = mx - activeShip.design.width / 2;
        int oy = my - activeShip.design.height / 2;
        boolean ok = SpacecraftFleetSystem.canPlaceShipAt(activeShip.design, ox, oy);
        Color col = ok ? Pal.heal : Pal.remove;

        float zPrev = Draw.z();
        Draw.z(Layer.overlayUI);
        for(SpacecraftTileData td : activeShip.design.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(blk == null) continue;
            float cx = (ox + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float cy = (oy + td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
            float sz = blk.size * Vars.tilesize;
            Draw.color(col, 0.28f);
            Fill.rect(cx, cy, sz, sz);
            Draw.color(col, 0.9f);
            Lines.stroke(1.5f);
            Lines.rect(cx - sz * 0.5f, cy - sz * 0.5f, sz, sz);
        }
        Draw.color();
        Draw.z(zPrev);
    }
}
