package galaxy.spacecraft.ui;

import arc.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;

/**
 * Interactive 5x5 Rocket Launch Pad Console.
 * Empty pads can pull an assembled spacecraft from a nearby dockyard;
 * loaded pads display full orbital flight analysis, destination selection,
 * boarding toggle, rescue targets, ground unloading, and seamless top-down ignition.
 */
public class SpacecraftLaunchPadDialog{
    public static void show(SpacecraftLaunchPadBlock.LaunchPadBuild pad){
        if(pad == null || Vars.headless) return;
        Planet activePlanet = PlanetaryEnvironment.getActivePlanet();
        final Planet fromPlanet = activePlanet != null ? activePlanet : mindustry.content.Planets.serpulo;

        BaseDialog dialog = new BaseDialog(tr("galaxy.space.pad.title", "Rocket Launch Pad Console"));
        dialog.addCloseButton();

        Planet[] selectedPlanet = {defaultTargetPlanet(fromPlanet)};
        Sector[] selectedSector = {defaultTargetSector(selectedPlanet[0])};
        SpacecraftInstance[] rescueTarget = {null};
        boolean[] boardWithPlayer = {false};
        String[] shipName = {
            pad.loadedShipName != null && !pad.loadedShipName.isEmpty()
                ? pad.loadedShipName
                : ("Galaxy-" + (SpacecraftFleetSystem.getFleet().size + 1))
        };

        Table body = new Table();
        float paneW = Math.min(760f, Core.graphics.getWidth() / Scl.scl() - 32f);

        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            body.clear();
            boolean campaignMode = SpacecraftFleetSystem.isCampaignActive();

            // Case 1: Pad is empty -> allow quick-loading from a nearby Dockyard
            if(!pad.hasLoadedShip()){
                body.table(Tex.pane, box -> {
                    box.margin(14f).left();
                    box.add("[lightgray]" + tr("galaxy.space.pad.empty", "This Rocket Launch Pad is empty. Mount a completed spacecraft from a Spacecraft Dockyard or load one below.")).wrap().left().row();

                    Seq<SpacecraftDockyardBlock.DockyardBuild> docks = SpacecraftFleetSystem.findDockyards(pad);
                    boolean foundAnyValid = false;
                    for(SpacecraftDockyardBlock.DockyardBuild db : docks){
                        SpacecraftBlueprint dbp = SpacecraftAssembler.scan(db);
                        if(!dbp.isValidDesign()) continue;
                        foundAnyValid = true;
                        int dist = Math.round(Mathf.dst(pad.x, pad.y, db.x, db.y) / Vars.tilesize);
                        String btnLabel = tr("galaxy.space.btn.pull-dock", "Load from Nearby Dockyard")
                            + " (T" + dbp.commandTier + " · " + dbp.width + "x" + dbp.height + " · " + dist + ")";
                        box.button(btnLabel, Icon.upload, () -> {
                            String name = "Galaxy-" + (SpacecraftFleetSystem.getFleet().size + 1);
                            if(SpacecraftFleetSystem.mountShipToPad(db, pad, dbp, name)){
                                shipName[0] = name;
                                if(Vars.ui != null && Vars.ui.hudfrag != null){
                                    Vars.ui.hudfrag.showToast(Icon.upload, trFmt("galaxy.space.msg.mounted",
                                        "{0} mounted onto the Rocket Launch Pad! Tap the pad to select destination and launch.", name));
                                }
                                dialog.hide();
                            }
                        }).height(42f).padTop(10f).left().row();
                    }
                    if(!foundAnyValid){
                        box.add("[accent]" + tr("galaxy.space.err.no-modules", "No spacecraft modules adjacent to dockyard.")).wrap().left().padTop(8f).row();
                    }
                }).growX().row();

                if(campaignMode){
                    body.table(acts -> {
                        acts.left().defaults().height(44f).padTop(8f);
                        acts.button(tr("galaxy.space.hud.fleet", "Fleet"), Icon.list, () -> {
                            dialog.hide();
                            SpacecraftFleetDialog.show();
                        }).width(140f);
                    }).left().row();
                }
                return;
            }

            // Case 2: Loaded upright spacecraft ready for route planning & ignition
            SpacecraftBlueprint bp = pad.loadedShip;
            Planet destPlanet = selectedPlanet[0];
            boolean isRescue = rescueTarget[0] != null && rescueTarget[0].status == SpacecraftInstance.Status.STRANDED;
            if(rescueTarget[0] != null){
                Planet rp = Vars.content.planet(rescueTarget[0].destPlanetName);
                if(rp != null) destPlanet = rp;
            }
            OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, destPlanet, isRescue);

            body.table(Tex.pane, top -> {
                top.margin(10f).left();
                top.table(nr -> {
                    nr.left();
                    nr.add(tr("galaxy.space.ui.ship-name", "Vessel Name:") + " ").left();
                    nr.field(shipName[0], s -> {
                        shipName[0] = s;
                        pad.loadedShipName = s;
                    }).width(220f).left();
                }).left().row();

                String spanCol = bp.width <= bp.maxSpan && bp.height <= bp.maxSpan ? "[green]" : "[scarlet]";
                String twrCol = route.twrOk ? "[green]" : "[scarlet]";
                String trqCol = bp.torqueRatio <= OrbitalMechanics.WARN_TORQUE_RATIO ? "[green]"
                    : (bp.torqueRatio <= OrbitalMechanics.MAX_TORQUE_RATIO ? "[accent]" : "[scarlet]");
                String dvCol = route.dvOk ? "[green]" : "[scarlet]";
                String heatCol = route.heatOk ? "[green]" : "[scarlet]";

                top.add(tr("galaxy.space.ui.cmd-tier", "Command") + ": [white]T" + bp.commandTier
                    + "  | " + tr("galaxy.space.ui.size", "Hull") + ": " + spanCol + bp.width + "x" + bp.height + "/" + bp.maxSpan + "[]"
                    + "  | " + tr("galaxy.space.ui.mass", "Mass") + ": [white]" + Math.round(bp.dryMass) + "t + "
                    + Math.round(bp.fuelMass) + "t Fuel + " + Math.round(bp.cargoMass) + "t Cargo").wrap().left().padTop(6f).row();

                top.add(tr("galaxy.space.ui.twr", "TWR") + ": " + twrCol + String.format("%.2f", bp.twr) + "[]"
                    + "  | Isp: [white]" + Math.round(bp.effectiveIsp) + "s[]"
                    + "  | " + tr("galaxy.space.ui.torque", "Torque") + ": " + trqCol + Math.round(bp.torqueRatio * 100f) + "%[]"
                    + "  | " + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + bp.totalCargoItems() + "[]").wrap().left().padTop(4f).row();

                top.add(tr("galaxy.space.ui.dv", "Delta-V") + ": " + dvCol + Math.round(bp.availableDeltaV)
                    + " / " + Math.round(route.totalDv) + " m/s[]"
                    + "  (" + Math.round(route.ascentDv) + "+" + Math.round(route.transferDv) + "+" + Math.round(route.landingDv) + ")"
                    + "  | " + tr("galaxy.space.ui.heat", "Heat Shield") + ": " + heatCol + Math.round(bp.leadingShieldCoverage * 100f) + "%[]").wrap().left().padTop(4f).row();

                int capPct = Math.round(route.routeCaptureRatio * 100f);
                int riskPct = Math.round(route.ambushRisk * 100f);
                String riskCol = riskPct <= 10 ? "[green]" : (riskPct <= 30 ? "[accent]" : "[scarlet]");
                String defCol = bp.turretCount > 0 ? "[green]" : (riskPct > 5 ? "[accent]" : "[white]");
                top.add(tr("galaxy.space.ui.route-control", "Sector Control") + ": [white]" + capPct + "%[]"
                    + "  | " + tr("galaxy.space.ui.ambush-risk", "Ambush Risk") + ": " + riskCol + riskPct + "%[]"
                    + "  | " + tr("galaxy.space.ui.defense", "Defense") + ": " + defCol + bp.turretCount + " / " + Math.round(bp.defenseRating) + "[]").left().padTop(4f).row();

                if(bp.turretCount == 0 && route.ambushRisk > 0.05f){
                    top.add("[accent]* " + tr("galaxy.space.warn.no-turrets", "No mounted turrets detected! Built-in Command defense is weak — mount turrets, walls, and power onto the ship hull.")).wrap().left().padTop(3f).row();
                }

                for(String err : bp.errors){
                    top.add("[scarlet]! " + err).wrap().left().padTop(3f).row();
                }
                for(String warn : bp.warnings){
                    top.add("[accent]* " + warn).wrap().left().padTop(3f).row();
                }
                if(!route.interplanetaryOk){
                    top.add("[scarlet]! " + route.blockReason).wrap().left().padTop(3f).row();
                }
                if(!route.navRangeOk){
                    top.add("[scarlet]! " + tr("galaxy.space.err.nav", "Higher Command Tier required for this planet!")).wrap().left().padTop(3f).row();
                }
                if(!route.dvOk && route.canForceLaunch()){
                    top.add("[scarlet]* " + tr("galaxy.space.warn.fuel-short", "Delta-V deficit: ship will run out of fuel and drift in deep space!")).wrap().left().padTop(3f).row();
                }
                if(!route.heatOk){
                    top.add("[scarlet]* " + tr("galaxy.space.warn.heat-short", "Reentry thermal load exceeds shielding; landing will burn unshielded modules!")).wrap().left().padTop(3f).row();
                }
            }).growX().row();

            // Destination Planet & Sector Selection
            body.table(Tex.pane, mid -> {
                mid.margin(10f).left();
                mid.add("[accent]" + tr("galaxy.space.ui.dest-select", "Destination Planet & Landing Zone")).left().row();

                boolean[] anyDestPlanet = {false};
                mid.table(plRow -> {
                    plRow.left().defaults().height(34f).pad(3f);
                    for(Planet p : Vars.content.planets()){
                        if(p == fromPlanet || !p.accessible || p.sectors == null || p.sectors.isEmpty()) continue;
                        anyDestPlanet[0] = true;
                        String pn = p.localizedName != null ? p.localizedName : p.name;
                        boolean sel = selectedPlanet[0] == p && rescueTarget[0] == null;
                        plRow.button(sel ? "[accent]" + pn : pn, Styles.togglet, () -> {
                            rescueTarget[0] = null;
                            selectedPlanet[0] = p;
                            selectedSector[0] = defaultTargetSector(p);
                            refresh[0].run();
                        }).checked(sel).minWidth(100f);
                    }
                }).left().padTop(4f).row();
                if(!anyDestPlanet[0] && rescueTarget[0] == null){
                    mid.add("[scarlet]" + tr("galaxy.space.err.same-planet", "Same-planet flights are disabled; select another planet.")).wrap().left().padTop(4f).row();
                }

                if(selectedPlanet[0] != null && rescueTarget[0] == null){
                    Seq<Sector> cand = collectCandidateSectors(selectedPlanet[0]);
                    mid.table(secRow -> {
                        secRow.left().defaults().height(34f).pad(3f);
                        int col = 0;
                        for(Sector s : cand){
                            boolean sel = selectedSector[0] == s;
                            String label = (s.hasBase() ? "[green]" : "[white]") + s.name();
                            secRow.button(label, Styles.togglet, () -> {
                                selectedSector[0] = s;
                                refresh[0].run();
                            }).checked(sel).minWidth(130f);
                            if(++col % 4 == 0) secRow.row();
                        }
                    }).left().padTop(4f).row();
                }

                Seq<SpacecraftInstance> stranded = campaignMode
                    ? SpacecraftFleetSystem.getFleet().select(s -> s.status == SpacecraftInstance.Status.STRANDED)
                    : new Seq<>();
                if(!stranded.isEmpty()){
                    mid.add("[scarlet]" + tr("galaxy.space.ui.rescue-list", "Distress Signals (Select to Launch Rescue)") + ":").left().padTop(8f).row();
                    mid.table(rRow -> {
                        rRow.left().defaults().height(34f).pad(3f);
                        for(SpacecraftInstance st : stranded){
                            boolean sel = rescueTarget[0] == st;
                            rRow.button((sel ? "[accent]" : "[scarlet]") + st.name, Styles.togglet, () -> {
                                rescueTarget[0] = sel ? null : st;
                                refresh[0].run();
                            }).checked(sel).minWidth(140f);
                        }
                    }).left().padTop(4f).row();
                }

                if(campaignMode){
                    boolean canBoard = SpacecraftFleetSystem.canBoardOnCurrentPlanet();
                    if(!canBoard){
                        boardWithPlayer[0] = false;
                        mid.add("[lightgray]* " + tr("galaxy.space.pad.remote-unmanned",
                            "Remote Oversight Mode: your mech is not on this planet; only unmanned launches are available here."))
                            .wrap().left().padTop(8f).row();
                    }else{
                        String boardLbl = boardWithPlayer[0]
                            ? "[sky]" + tr("galaxy.space.pad.board-selected", "Boarding: Your mech will ride this spacecraft to the destination")
                            : tr("galaxy.space.pad.board-toggle", "Board Spacecraft (Bring Your Mech)");
                        mid.button(boardLbl, Icon.units, Styles.togglet, () -> {
                            boardWithPlayer[0] = !boardWithPlayer[0];
                            refresh[0].run();
                        }).checked(boardWithPlayer[0]).height(38f).minWidth(290f).left().padTop(8f).row();
                    }
                }
            }).growX().padTop(8f).row();

            // Launch & Unmount Action Buttons
            body.table(acts -> {
                acts.left().defaults().height(46f).padRight(10f).padTop(8f);
                Sector destSec = selectedSector[0];
                if(rescueTarget[0] != null && destSec == null){
                    destSec = InterplanetaryLogisticsSystem.resolveSector(rescueTarget[0].destSectorKey);
                    if(destSec == null) destSec = defaultTargetSector(selectedPlanet[0]);
                }
                final Sector launchTarget = destSec;

                if(!campaignMode){
                    acts.add("[scarlet]" + tr("galaxy.space.err.campaign-only", "Interplanetary spacecraft launches and fleet management are only available in Campaign mode.")).wrap().left().growX();
                }else{
                    if(route.isReadyForSafeLaunch() && launchTarget != null){
                        String btnTxt = rescueTarget[0] != null
                            ? tr("galaxy.space.btn.launch-rescue", "Launch Rescue")
                            : tr("galaxy.space.btn.launch", "Launch Spacecraft");
                        acts.button(btnTxt, Icon.upOpen, () -> {
                            SpacecraftInstance launched = SpacecraftFleetSystem.launchFromPad(pad, shipName[0], launchTarget, false, rescueTarget[0], boardWithPlayer[0]);
                            dialog.hide();
                            showLaunchToast(launched);
                        }).width(210f);
                    }else if(route.canForceLaunch() && launchTarget != null){
                        acts.button("[scarlet]" + tr("galaxy.space.btn.force-launch", "Emergency Force Launch"), Icon.warning, () -> {
                            Vars.ui.showConfirm(tr("galaxy.space.confirm.force", "Risky launch! Insufficient fuel will strand the ship in deep space; missing heat shields will burn modules on reentry. Proceed?"), () -> {
                                SpacecraftInstance launched = SpacecraftFleetSystem.launchFromPad(pad, shipName[0], launchTarget, true, rescueTarget[0], boardWithPlayer[0]);
                                dialog.hide();
                                showLaunchToast(launched);
                            });
                        }).width(240f);
                    }else{
                        acts.add("[scarlet]" + tr("galaxy.space.err.blocked", "Launch Blocked: ") + route.blockReason).left();
                    }

                    acts.button(tr("galaxy.space.hud.fleet", "Fleet"), Icon.list, () -> {
                        dialog.hide();
                        SpacecraftFleetDialog.show();
                    }).width(120f);
                }

                acts.button(tr("galaxy.space.btn.unmount-pad", "Unload to Ground"), Icon.downOpen, () -> {
                    dialog.hide();
                    SpacecraftLandingController.startManualPadUnload(pad);
                }).width(170f);
            }).left().row();
        };

        refresh[0].run();
        dialog.cont.pane(body).width(paneW).maxHeight(Core.graphics.getHeight() / Scl.scl() * 0.78f);
        dialog.show();
    }

    private static Planet defaultTargetPlanet(Planet current){
        Planet firstOther = null;
        for(Planet p : Vars.content.planets()){
            if(p != current && p.accessible && p.sectors != null && !p.sectors.isEmpty()){
                if(p == galaxy.content.GalaxyPlanets.moon) return p;
                if(firstOther == null) firstOther = p;
            }
        }
        if(current != mindustry.content.Planets.serpulo && mindustry.content.Planets.serpulo.accessible
            && mindustry.content.Planets.serpulo.sectors != null && !mindustry.content.Planets.serpulo.sectors.isEmpty()){
            return mindustry.content.Planets.serpulo;
        }
        return firstOther;
    }

    private static Sector defaultTargetSector(Planet p){
        Seq<Sector> cand = collectCandidateSectors(p);
        return cand.isEmpty() ? null : cand.first();
    }

    private static Seq<Sector> collectCandidateSectors(Planet p){
        Seq<Sector> out = new Seq<>();
        if(p == null || p.sectors == null) return out;
        for(Sector s : p.sectors){
            if(s.hasBase()) out.add(s);
        }
        for(Sector s : p.sectors){
            if(s.preset != null && !out.contains(s)) out.add(s);
        }
        Sector start = p.getStartSector();
        if(start != null && !out.contains(start)) out.add(start);
        if(out.size > 8) out.truncate(8);
        return out;
    }

    private static void showLaunchToast(SpacecraftInstance launched){
        if(launched == null || Vars.ui == null || Vars.ui.hudfrag == null) return;
        String msg = launched.carriesPlayer
            ? trFmt("galaxy.space.msg.launched-manned",
                "Boarded {0} and lifted off! Your mech will deploy upon landing.", launched.name)
            : trFmt("galaxy.space.msg.launched", "{0} launched!", launched.name);
        Vars.ui.hudfrag.showToast(Icon.upOpen, msg);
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
