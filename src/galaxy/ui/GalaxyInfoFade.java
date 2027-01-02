package galaxy.ui;

import arc.*;
import arc.math.*;
import arc.scene.*;
import arc.scene.actions.*;
import arc.scene.event.*;
import arc.scene.ui.layout.*;
import mindustry.*;
import mindustry.ui.*;

/**
 * Single-instance top fade info banner matching {@code Vars.ui.showInfoFade}.
 * Immediately removes any previous active banner before adding the new one so
 * rapid clicks (e.g. locked recipe buttons) never produce overlapping text.
 */
public final class GalaxyInfoFade{
    private static Table activeTable;

    private GalaxyInfoFade(){}

    public static void show(String info){
        show(info, 7f);
    }

    public static void show(String info, float duration){
        if(Vars.headless || Core.scene == null || info == null) return;
        if(activeTable != null){
            activeTable.clearActions();
            activeTable.remove();
            activeTable = null;
        }

        Element cinfo = Core.scene.find("coreinfo");
        Table table = new Table();
        table.touchable = Touchable.disabled;
        table.setFillParent(true);
        if(cinfo != null && cinfo.visible && Vars.state != null && !Vars.state.isMenu()){
            table.marginTop(cinfo.getPrefHeight() / Scl.scl() / 2f);
        }
        table.actions(
            Actions.fadeOut(duration, Interp.fade),
            Actions.run(() -> {
                if(activeTable == table){
                    activeTable = null;
                }
            }),
            Actions.remove()
        );
        table.top().add(info).style(Styles.outlineLabel).padTop(10f);
        Core.scene.add(table);
        activeTable = table;
    }
}
