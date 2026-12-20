package galaxy.spacecraft.ui;

import arc.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.system.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;

/**
 * Interactive DIY Spacecraft Dockyard Assembly Console.
 * Scans connected spacecraft modules, shows structural/kinematics telemetry,
 * and mounts completed vessels upright onto an empty 5x5 Rocket Launch Pad.
 */
public class SpacecraftConsoleDialog{
    public static void show(Building dock){
        if(dock == null || Vars.headless) return;
        SpacecraftBlueprint bp = SpacecraftAssembler.scan(dock);
        Planet fromPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : mindustry.content.Planets.serpulo;
        OrbitalMechanics.computeBlueprintKinematics(bp, fromPlanet);

        Seq<SpacecraftLaunchPadBlock.LaunchPadBuild> availablePads = SpacecraftFleetSystem.findAvailableLaunchPads(dock);
        SpacecraftLaunchPadBlock.LaunchPadBuild[] selectedPad = {availablePads.isEmpty() ? null : availablePads.first()};
        String[] shipName = {"Galaxy-" + (SpacecraftFleetSystem.getFleet().size + 1)};

        BaseDialog dialog = new BaseDialog(tr("galaxy.space.console.title", "Spacecraft Dockyard Console"));
        dialog.addCloseButton();

        Table body = new Table();
        float paneW = Math.min(760f, Core.graphics.getWidth() / Scl.scl() - 32f);

        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            body.clear();

            // 1. Ship Name & Structural Telemetry
            body.table(Tex.pane, top -> {
                top.margin(10f).left();
                top.table(nr -> {
                    nr.left();
                    nr.add(tr("galaxy.space.ui.ship-name", "Vessel Name:") + " ").left();
                    nr.field(shipName[0], s -> shipName[0] = s).width(220f).left();
                }).left().row();

                String spanCol = bp.width <= bp.maxSpan && bp.height <= bp.maxSpan ? "[green]" : "[scarlet]";
                String twrCol = bp.twr >= OrbitalMechanics.MIN_LAUNCH_TWR ? "[green]" : "[scarlet]";
                String trqCol = bp.torqueRatio <= OrbitalMechanics.WARN_TORQUE_RATIO ? "[green]"
                    : (bp.torqueRatio <= OrbitalMechanics.MAX_TORQUE_RATIO ? "[accent]" : "[scarlet]");
                String heatCol = bp.leadingShieldCoverage >= 0.75f ? "[green]" : "[accent]";
                String defCol = bp.turretCount > 0 ? "[green]" : "[accent]";

                top.add(tr("galaxy.space.ui.cmd-tier", "Command") + ": [white]T" + bp.commandTier
                    + "  | " + tr("galaxy.space.ui.size", "Hull") + ": " + spanCol + bp.width + "x" + bp.height + "/" + bp.maxSpan + "[]"
                    + "  | " + tr("galaxy.space.ui.mass", "Mass") + ": [white]" + Math.round(bp.dryMass) + "t + "
                    + Math.round(bp.fuelMass) + "t Fuel + " + Math.round(bp.cargoMass) + "t Cargo").wrap().left().padTop(6f).row();

                top.add(tr("galaxy.space.ui.twr", "TWR") + ": " + twrCol + String.format("%.2f", bp.twr) + "[]"
                    + "  | Isp: [white]" + Math.round(bp.effectiveIsp) + "s[]"
                    + "  | " + tr("galaxy.space.ui.torque", "Torque") + ": " + trqCol + Math.round(bp.torqueRatio * 100f) + "%[]"
                    + "  | " + tr("galaxy.space.ui.dv", "Delta-V") + ": [white]" + Math.round(bp.availableDeltaV) + " m/s[]").wrap().left().padTop(4f).row();

                top.add(tr("galaxy.space.ui.heat", "Heat Shield") + ": " + heatCol + Math.round(bp.leadingShieldCoverage * 100f) + "%[]"
                    + "  | " + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + bp.totalCargoItems() + "[]"
                    + "  | " + tr("galaxy.space.ui.defense", "Defense") + ": " + defCol + bp.turretCount + " / " + Math.round(bp.defenseRating) + "[]").left().padTop(4f).row();

                for(String err : bp.errors){
                    top.add("[scarlet]! " + err).wrap().left().padTop(3f).row();
                }
                for(String warn : bp.warnings){
                    top.add("[accent]* " + warn).wrap().left().padTop(3f).row();
                }
            }).growX().row();

            // 2. Mount onto Empty 5x5 Rocket Launch Pad
            body.table(Tex.pane, mid -> {
                mid.margin(10f).left();
                mid.add("[accent]" + tr("galaxy.space.pad.select", "Select Empty Rocket Launch Pad")).left().row();

                if(availablePads.isEmpty()){
                    mid.add("[scarlet]! " + tr("galaxy.space.pad.none", "No empty 5x5 Rocket Launch Pad found! Build one from the Rocketry tab to mount and launch this vessel.")).wrap().left().padTop(6f).row();
                }else{
                    mid.table(pRow -> {
                        pRow.left().defaults().height(36f).pad(3f);
                        int col = 0;
                        for(SpacecraftLaunchPadBlock.LaunchPadBuild pad : availablePads){
                            boolean sel = selectedPad[0] == pad;
                            int distTiles = Math.round(Mathf.dst(dock.x, dock.y, pad.x, pad.y) / Vars.tilesize);
                            String lbl = (sel ? "[accent]" : "[white]") + "(" + pad.tileX() + "," + pad.tileY() + ") · "
                                + trFmt("galaxy.space.pad.dist", "{0} tiles", distTiles);
                            pRow.button(lbl, Styles.togglet, () -> {
                                selectedPad[0] = pad;
                                refresh[0].run();
                            }).checked(sel).minWidth(175f);
                            if(++col % 3 == 0) pRow.row();
                        }
                    }).left().padTop(6f).row();
                }
            }).growX().padTop(8f).row();

            // 3. Action Buttons
            body.table(acts -> {
                acts.left().defaults().height(46f).padRight(10f).padTop(8f);
                if(bp.isValidDesign() && selectedPad[0] != null){
                    acts.button(tr("galaxy.space.btn.mount-pad", "Mount onto Launch Pad"), Icon.upload, () -> {
                        String finalName = shipName[0] != null && !shipName[0].trim().isEmpty() ? shipName[0].trim() : ("Galaxy-" + (SpacecraftFleetSystem.getFleet().size + 1));
                        if(SpacecraftFleetSystem.mountShipToPad(dock, selectedPad[0], bp, finalName)){
                            dialog.hide();
                            if(Vars.ui != null && Vars.ui.hudfrag != null){
                                Vars.ui.hudfrag.showToast(Icon.upload, trFmt("galaxy.space.msg.mounted",
                                    "{0} mounted onto the Rocket Launch Pad! Tap the pad to select destination and launch.", finalName));
                            }
                        }
                    }).width(245f);
                }else if(!bp.isValidDesign()){
                    acts.add("[scarlet]" + tr("galaxy.space.err.blocked", "Launch Blocked: ") + (bp.errors.size > 0 ? bp.errors.first() : "Invalid design")).wrap().left();
                }

                if(SpacecraftFleetSystem.isCampaignActive()){
                    acts.button(tr("galaxy.space.hud.fleet", "Fleet"), Icon.list, () -> {
                        dialog.hide();
                        SpacecraftFleetDialog.show();
                    }).width(140f);
                }
            }).left().row();
        };

        refresh[0].run();
        dialog.cont.pane(body).width(paneW).maxHeight(Core.graphics.getHeight() / Scl.scl() * 0.78f);
        dialog.show();
    }

    private static String tr(String key, String fallback){
        return Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback;
    }

    private static String trFmt(String key, String fallback, Object... args){
        if(Core.bundle != null && Core.bundle.has(key)){
            return Core.bundle.format(key, args);
        }
        String s = fallback;
        for(int i = 0; i < args.length; i++){
            s = s.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return s;
    }
}
