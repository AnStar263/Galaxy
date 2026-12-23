package galaxy.spacecraft.ui;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;
import mindustry.world.blocks.storage.*;

/**
 * Global Spacecraft Fleet Overview & Touchdown Control Dialog + HUD status button.
 */
public class SpacecraftFleetDialog{
    private static boolean hudInstalled = false;

    public static void installHud(){
        if(hudInstalled || Vars.headless) return;
        hudInstalled = true;

        Events.on(mindustry.game.EventType.ClientLoadEvent.class, e -> {
            if(Vars.ui == null || Vars.ui.hudGroup == null) return;
            Table wavesTable = Vars.ui.hudGroup.find("waves");
            Table pill = new Table();
            pill.button("", Icon.upOpen, Styles.clearTogglet, SpacecraftFleetDialog::show)
                .update(b -> {
                    int total = SpacecraftFleetSystem.getFleet().size;
                    int ambush = SpacecraftFleetSystem.getFleet().count(s -> s.status == SpacecraftInstance.Status.UNDER_ATTACK);
                    int ready = SpacecraftFleetSystem.getFleet().count(s -> s.status == SpacecraftInstance.Status.ORBITING);
                    int sos = SpacecraftFleetSystem.getFleet().count(s -> s.status == SpacecraftInstance.Status.STRANDED);
                    String lbl = tr("galaxy.space.hud.fleet", "Fleet") + ": " + total;
                    if(ambush > 0) lbl += " [scarlet](" + tr("galaxy.space.hud.ambush", "AMBUSH") + ":" + ambush + ")";
                    else if(sos > 0) lbl += " [scarlet](SOS:" + sos + ")";
                    else if(ready > 0) lbl += " [accent](" + ready + " OK)";
                    b.setText(lbl);
                }).height(34f).growX().left();
            pill.collapser(c -> {
                c.button(Icon.eye, Styles.clearNonei, () -> SpacecraftSpaceSceneSystem.enterSpaceScene(null))
                    .size(34f)
                    .tooltip(tr("galaxy.space.btn.space-view", "Space View"));
            }, false, () -> !SpacecraftFleetSystem.getFleet().isEmpty() && !SpacecraftSpaceSceneSystem.isInSpaceScene()).height(34f).padLeft(4f);

            if(wavesTable != null){
                wavesTable.row();
                wavesTable.collapser(pill, true, () -> SpacecraftFleetSystem.isCampaignActive() && Vars.ui.hudfrag.shown)
                    .fillX().left().padTop(4f);

                Table remotePill = new Table();
                remotePill.button("", Icon.eye, Styles.clearTogglet, SpacecraftFleetDialog::show)
                    .update(b -> {
                        SpacecraftInstance aboard = SpacecraftFleetSystem.getPlayerAboardShip();
                        if(aboard != null){
                            b.setText("[sky]" + trFmt("galaxy.space.hud.remote-ship",
                                "Remote Oversight · Mech aboard {0}", aboard.name));
                        }else{
                            String locName = SpacecraftFleetSystem.planetDisplayName(SpacecraftFleetSystem.getPlayerLocationPlanet());
                            b.setText("[accent]" + trFmt("galaxy.space.hud.remote-planet",
                                "Remote Oversight · Mech at {0}", locName));
                        }
                    })
                    .tooltip(tr("galaxy.space.hud.remote-tooltip",
                        "Your mech is not on this planet. Board a spacecraft to travel here with your mech."))
                    .height(32f).growX().left();
                wavesTable.row();
                wavesTable.collapser(remotePill, true, () -> SpacecraftFleetSystem.isRemoteOversightActive() && Vars.ui.hudfrag.shown)
                    .fillX().left().padTop(3f);
            }
        });
    }

    public static void show(){
        if(Vars.headless || !SpacecraftFleetSystem.isCampaignActive()) return;
        BaseDialog dialog = new BaseDialog(tr("galaxy.space.fleet.title", "Interplanetary Spacecraft Fleet"));
        dialog.addCloseButton();

        Runnable[] rebuildRef = new Runnable[1];
        rebuildRef[0] = () -> {
            dialog.cont.clear();
            float paneW = Math.min(720f, Core.graphics.getWidth() / Scl.scl() - 36f);
            dialog.cont.pane(list -> {
                list.top().left().defaults().pad(6f).growX();
                Seq<SpacecraftInstance> fleet = SpacecraftFleetSystem.getFleet();
                Seq<PadStationRecord> dockedShuttles = SpacecraftFleetSystem.getPadStations()
                    .select(rec -> rec.hasDockedShuttle() && rec.dockedRoute != null && rec.dockedRoute.enabled);

                if(fleet.isEmpty() && dockedShuttles.isEmpty()){
                    list.add(tr("galaxy.space.fleet.empty", "No active spacecraft in transit or orbit. Build a Spacecraft Dockyard to launch one!")).color(Color.lightGray).pad(20f);
                    return;
                }

                for(SpacecraftInstance ship : fleet){
                    list.table(Tex.pane, card -> {
                        card.margin(10f).left();
                        card.table(hdr -> {
                            hdr.left();
                            String aboardBadge = ship.carriesPlayer
                                ? "  [sky][" + tr("galaxy.space.badge.mech-aboard", "MECH ABOARD") + "][]"
                                : "";
                            String shuttleBadge = ship.isAutomatedShuttle()
                                ? "  [sky][" + tr("galaxy.space.badge.shuttle", "AUTO SHUTTLE") + "][]"
                                : "";
                            hdr.add("[accent]" + ship.name + "[]  [lightgray](" + ship.id + ")" + aboardBadge + shuttleBadge).left().growX();
                            hdr.add(statusBadge(ship)).right();
                        }).growX().row();

                        String destLabel = ship.destSectorKey != null && !ship.destSectorKey.isEmpty()
                            ? InterplanetaryLogisticsSystem.formatTarget(ship.destSectorKey)
                            : ship.destPlanetName;
                        if(ship.isAutomatedShuttle()){
                            String destPadLabel = SpacecraftFleetSystem.formatStationLabel(ship.destPadKey);
                            card.add("[sky]" + SpacecraftFleetSystem.formatStationLabel(ship.originPadKey)
                                + " -> " + destPadLabel
                                + "  [lightgray](" + trFmt("galaxy.space.shuttle.trips", "Trips: {0} · Delivered: {1}",
                                    ship.shuttle.completedTrips, ship.shuttle.totalItemsDelivered) + ")").wrap().left().padTop(3f).row();
                        }
                        card.label(() -> "[lightgray]" + tr("galaxy.space.ui.dest", "Destination") + ": [white]" + destLabel
                            + "  [lightgray]| " + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + ship.design.totalCargoItems()
                            + "  [lightgray]| " + tr("galaxy.space.ui.fuel", "Fuel") + ": [white]" + Math.round(ship.design.totalFuelUnits)
                            + (ship.initialFuelUnits > 0.1f ? " (" + Math.round(ship.fuelRatio() * 100f) + "%)" : "")).left().padTop(4f).row();

                        if(ship.status == SpacecraftInstance.Status.IN_TRANSIT || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT){
                            card.add(new Bar(
                                () -> Math.round(ship.progress() * 100f) + "% (" + SpacecraftSpaceViewDialog.formatDuration(ship.remainingSec())
                                    + " · " + Strings.autoFixed(SpacecraftSpaceViewDialog.computeFlightSpeedKms(ship), 1) + " km/s)",
                                () -> ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT ? Pal.heal : Pal.accent,
                                ship::progress
                            )).height(16f).growX().padTop(6f).row();
                        }else if(ship.status == SpacecraftInstance.Status.UNDER_ATTACK){
                            card.add(new Bar(
                                () -> tr("galaxy.space.status.ambush", "UNDER ATTACK") + " · "
                                    + SpacecraftSpaceViewDialog.formatDuration(ship.ambushRemainingSec),
                                () -> Pal.remove,
                                () -> Mathf.clamp(ship.ambushRemainingSec / Math.max(1f, ship.ambushTotalSec))
                            )).height(16f).growX().padTop(6f).row();
                            card.add("[scarlet]" + tr("galaxy.space.fleet.ambush-hint", "Enemy raiders intercepted this vessel! Enter Space View to defend.")).wrap().left().padTop(4f).row();
                        }else if(ship.status == SpacecraftInstance.Status.STRANDED){
                            card.add("[scarlet]" + tr("galaxy.space.fleet.stranded-hint", "Out of fuel in deep space! Launch a rescue spacecraft targeting this ship.")).wrap().left().padTop(4f).row();
                        }

                        if(ship.status == SpacecraftInstance.Status.IN_TRANSIT
                            || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT
                            || ship.status == SpacecraftInstance.Status.UNDER_ATTACK){
                            card.table(thrRow -> {
                                thrRow.left();
                                thrRow.label(() -> {
                                    int pct = Math.round(ship.engineThrottle * 100f);
                                    String col = pct <= 0 ? "[lightgray]" : (pct >= 80 ? "[accent]" : "[green]");
                                    String extra = pct <= 0 ? " (" + tr("galaxy.space.throttle.hold", "HOLD") + ")" : "";
                                    return "[lightgray]" + tr("galaxy.space.ui.throttle", "Engine Power") + ": " + col + pct + "%" + extra + "[]";
                                }).minWidth(135f).left().padRight(8f);
                                Slider sl = new Slider(0f, 100f, 5f, false);
                                sl.setValue(Math.round(ship.engineThrottle * 100f));
                                sl.changed(() -> SpacecraftFleetSystem.setEngineThrottle(ship, sl.getValue() / 100f));
                                thrRow.add(sl).width(180f).left();
                            }).left().padTop(6f).row();
                        }

                        card.table(btns -> {
                            btns.left().defaults().height(38f).padRight(8f).padTop(6f);
                            btns.button(tr("galaxy.space.btn.space-view", "Space View"), Icon.eye, () -> {
                                dialog.hide();
                                SpacecraftSpaceSceneSystem.enterSpaceScene(ship);
                            }).width(145f);
                            if(ship.status == SpacecraftInstance.Status.ORBITING){
                                Planet curPlanet = Vars.state != null ? Vars.state.getPlanet() : null;
                                Planet destPlanet = Vars.content.planet(ship.destPlanetName);
                                if(curPlanet != null && destPlanet == curPlanet){
                                    btns.button(tr("galaxy.space.btn.land-auto", "Auto Land"), Icon.downOpen, () -> {
                                        Point2 spot = findAutoBeaconOrCoreSpot(ship);
                                        if(spot != null){
                                            SpacecraftFleetSystem.landShipAt(ship, spot.x, spot.y, Vars.player.team());
                                            dialog.hide();
                                        }else{
                                            Vars.ui.showInfo(tr("galaxy.space.err.no-space", "No clear landing space near beacon or core; try Manual Touchdown!"));
                                        }
                                    }).width(160f);

                                    btns.button(tr("galaxy.space.btn.land-pick", "Pick Spot"), Icon.map, () -> {
                                        dialog.hide();
                                        SpacecraftLandingController.startManualLanding(ship);
                                    }).width(150f);
                                }

                                Sector targetSec = InterplanetaryLogisticsSystem.resolveSector(ship.destSectorKey);
                                if(targetSec != null && Vars.state != null && Vars.state.getSector() != targetSec){
                                    btns.button(tr("galaxy.space.btn.travel-land", "Travel & Land"), Icon.planet, () -> {
                                        dialog.hide();
                                        SpacecraftFleetSystem.colonizeSectorWithShip(ship, targetSec);
                                    }).width(170f);
                                }
                            }

                            if(ship.isAutomatedShuttle()){
                                btns.button(tr("galaxy.space.shuttle.pause-btn", "Stop Auto"), Icon.pause, () -> {
                                    SpacecraftFleetSystem.cancelShuttleForShip(ship);
                                    rebuildRef[0].run();
                                }).width(135f);
                            }

                            btns.button(tr("galaxy.space.btn.abandon", "Scrap"), Icon.trash, () -> {
                                String confirmMsg = ship.carriesPlayer
                                    ? tr("galaxy.space.confirm.abandon-manned",
                                        "Your mech is aboard this spacecraft! Scrapping will trigger the emergency escape pod and return your mech to its origin planet. Proceed?")
                                    : tr("galaxy.space.confirm.abandon", "Confirm abandoning/scrapping this spacecraft?");
                                Vars.ui.showConfirm(confirmMsg, () -> {
                                    SpacecraftFleetSystem.abandonShip(ship);
                                    rebuildRef[0].run();
                                });
                            }).width(110f);
                        }).left().row();
                    }).growX().row();
                }

                // Docked Autonomous Shuttles across all planets (including off-planet ports)
                if(!dockedShuttles.isEmpty()){
                    list.add("[sky]" + tr("galaxy.space.shuttle.docked-header", "Docked Autonomous Shuttles")).left().padTop(8f).row();
                    for(PadStationRecord rec : dockedShuttles){
                        list.table(Tex.pane, card -> {
                            card.margin(10f).left();
                            String destPadKey = rec.dockedRoute.currentDestPadKey();
                            SpacecraftFleetSystem.ShuttleReadiness st = SpacecraftFleetSystem.evaluateShuttleReadiness(
                                rec.dockedShip, rec.dockedRoute, rec.padKey, rec.dockedWaitSec);
                            card.table(hdr -> {
                                hdr.left();
                                hdr.add("[accent]" + rec.dockedShipName + "[]  [sky][" + tr("galaxy.space.badge.shuttle", "AUTO SHUTTLE") + "][]").left().growX();
                                hdr.add("[lightgray]" + tr("galaxy.space.shuttle.docked", "DOCKED")).right();
                            }).growX().row();

                            card.add("[white]" + SpacecraftFleetSystem.formatStationLabel(rec.padKey)
                                + " -> " + SpacecraftFleetSystem.formatStationLabel(destPadKey)).wrap().left().padTop(3f).row();
                            card.add("[lightgray]" + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]"
                                + rec.dockedShip.totalStorageCargoItems() + "/" + rec.dockedShip.totalCargoCapacity()
                                + "  [lightgray]| " + tr("galaxy.space.ui.fuel", "Fuel") + ": [white]"
                                + Math.round(rec.dockedShip.totalFuelUnits) + "/" + Math.round(rec.dockedShip.totalPropellantCapacity())
                                + "  [lightgray]| " + trFmt("galaxy.space.shuttle.trips", "Trips: {0} · Delivered: {1}",
                                    rec.dockedRoute.completedTrips, rec.dockedRoute.totalItemsDelivered)).wrap().left().padTop(3f).row();
                            card.add(SpacecraftLaunchPadDialog.formatReadinessText(st, rec.dockedShip, rec.dockedRoute))
                                .wrap().left().padTop(3f).row();

                            card.button(tr("galaxy.space.shuttle.pause-btn", "Stop Auto"), Icon.pause, () -> {
                                SpacecraftFleetSystem.cancelShuttleOnStation(rec);
                                rebuildRef[0].run();
                            }).size(145f, 36f).left().padTop(6f).row();
                        }).growX().row();
                    }
                }
            }).width(paneW).maxHeight(Core.graphics.getHeight() / Scl.scl() * 0.72f);
        };

        rebuildRef[0].run();
        dialog.buttons.button(tr("galaxy.space.btn.refresh", "Refresh"), Icon.refresh, rebuildRef[0]).size(140f, 48f);
        dialog.show();
    }

    static Point2 findAutoBeaconOrCoreSpot(SpacecraftInstance ship){
        if(Vars.player == null || Vars.world == null) return null;
        for(var b : Vars.player.team().data().buildings){
            if(b instanceof SpacecraftLandingBeaconBlock.BeaconBuild){
                Point2 p = SpacecraftFleetSystem.findClearLandingOrigin(ship.design, b.tileX(), b.tileY());
                if(p != null) return p;
            }
        }
        CoreBlock.CoreBuild core = Vars.player.team().core();
        if(core != null){
            return SpacecraftFleetSystem.findClearLandingOrigin(ship.design, core.tileX(), core.tileY());
        }
        return SpacecraftFleetSystem.findClearLandingOrigin(ship.design, Vars.world.width() / 2, Vars.world.height() / 2);
    }

    private static String statusBadge(SpacecraftInstance ship){
        return switch(ship.status){
            case IN_TRANSIT -> "[accent]" + tr("galaxy.space.status.transit", "IN TRANSIT");
            case UNDER_ATTACK -> "[scarlet]" + tr("galaxy.space.status.ambush", "UNDER ATTACK");
            case ORBITING -> "[green]" + tr("galaxy.space.status.orbiting", "ORBITING");
            case STRANDED -> "[scarlet]" + tr("galaxy.space.status.stranded", "STRANDED SOS");
            case RESCUE_IN_TRANSIT -> "[sky]" + tr("galaxy.space.status.rescue", "RESCUE EN ROUTE");
        };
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
