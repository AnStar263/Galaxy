package galaxy.spacecraft.ui;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;

/**
 * Interactive DIY Spacecraft Dockyard Assembly & Launch Console.
 * Displays real-time aerospace physics (TWR, delta-v, torque balance, thermal shields),
 * lets the player select any destination planet/sector (or stranded rescue target),
 * and triggers atomic launch.
 */
public class SpacecraftConsoleDialog{
    public static void show(Building dock){
        if(dock == null || Vars.headless) return;
        SpacecraftBlueprint bp = SpacecraftAssembler.scan(dock);
        Planet fromPlanet = Vars.state != null && Vars.state.getPlanet() != null ? Vars.state.getPlanet() : mindustry.content.Planets.serpulo;

        BaseDialog dialog = new BaseDialog(tr("galaxy.space.console.title", "Spacecraft Dockyard Console"));
        dialog.addCloseButton();

        Planet[] selectedPlanet = {defaultTargetPlanet(fromPlanet)};
        Sector[] selectedSector = {defaultTargetSector(selectedPlanet[0])};
        SpacecraftInstance[] rescueTarget = {null};
        String[] shipName = {"Galaxy-" + (SpacecraftFleetSystem.getFleet().size + 1)};

        Table body = new Table();
        float paneW = Math.min(760f, Core.graphics.getWidth() / Scl.scl() - 32f);

        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            body.clear();
            Planet destPlanet = selectedPlanet[0];
            if(rescueTarget[0] != null){
                Planet rp = Vars.content.planet(rescueTarget[0].destPlanetName);
                if(rp != null) destPlanet = rp;
            }
            OrbitalMechanics.RouteAnalysis route = OrbitalMechanics.analyzeRoute(bp, fromPlanet, destPlanet);

            // 1. Ship Name & Structural Telemetry
            body.table(Tex.pane, top -> {
                top.margin(10f).left();
                top.table(nr -> {
                    nr.left();
                    nr.add(tr("galaxy.space.ui.ship-name", "Vessel Name:") + " ").left();
                    nr.field(shipName[0], s -> shipName[0] = s).width(220f).left();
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
                    + "  | " + tr("galaxy.space.ui.torque", "Torque") + ": " + trqCol + Math.round(bp.torqueRatio * 100f) + "%[]").left().padTop(4f).row();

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
                    top.add("[accent]* " + tr("galaxy.space.warn.no-turrets", "No mounted turrets detected! Built-in Command defense is weak—mount turrets, walls, and power on the hull.")).wrap().left().padTop(3f).row();
                }

                // Errors & Warnings
                for(String err : bp.errors){
                    top.add("[scarlet]! " + err).wrap().left().padTop(3f).row();
                }
                for(String warn : bp.warnings){
                    top.add("[accent]* " + warn).wrap().left().padTop(3f).row();
                }
                if(!route.navRangeOk){
                    top.add("[scarlet]! " + tr("galaxy.space.err.nav", "Requires Command Tier T" + route.requiredNavTier + " for this planet!")).wrap().left().padTop(3f).row();
                }
                if(!route.dvOk && route.canForceLaunch()){
                    top.add("[scarlet]* " + tr("galaxy.space.warn.fuel-short", "Delta-V deficit: ship will run out of fuel and drift in deep space!")).wrap().left().padTop(3f).row();
                }
                if(!route.heatOk){
                    top.add("[scarlet]* " + tr("galaxy.space.warn.heat-short", "Insufficient reentry shielding: atmospheric landing will burn unshielded modules!")).wrap().left().padTop(3f).row();
                }
            }).growX().row();

            // 2. Destination Planet & Sector Selection
            body.table(Tex.pane, mid -> {
                mid.margin(10f).left();
                mid.add("[accent]" + tr("galaxy.space.ui.dest-select", "Destination Route")).left().row();

                mid.table(plRow -> {
                    plRow.left().defaults().height(34f).pad(3f);
                    for(Planet p : Vars.content.planets()){
                        if(!p.accessible || p.sectors == null || p.sectors.isEmpty()) continue;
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

                // Sector buttons on selectedPlanet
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

                boolean campaignMode = SpacecraftFleetSystem.isCampaignActive();

                // Stranded Rescue Option (Campaign only)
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
            }).growX().padTop(8f).row();

            // 3. Launch Action Buttons
            body.table(acts -> {
                acts.left().defaults().height(46f).padRight(10f).padTop(8f);
                Sector destSec = selectedSector[0];
                if(rescueTarget[0] != null && destSec == null){
                    destSec = InterplanetaryLogisticsSystem.resolveSector(rescueTarget[0].destSectorKey);
                    if(destSec == null) destSec = defaultTargetSector(selectedPlanet[0]);
                }
                final Sector launchTarget = destSec;

                if(!SpacecraftFleetSystem.isCampaignActive()){
                    acts.add("[scarlet]" + tr("galaxy.space.err.campaign-only", "Interplanetary spacecraft launches and fleet management are only available in Campaign mode.")).wrap().left().growX();
                }else{
                    if(route.isReadyForSafeLaunch() && launchTarget != null){
                        String btnTxt = rescueTarget[0] != null
                            ? tr("galaxy.space.btn.launch-rescue", "Launch Rescue")
                            : tr("galaxy.space.btn.launch", "Launch Spacecraft");
                        acts.button(btnTxt, Icon.upOpen, () -> {
                            SpacecraftInstance launched = SpacecraftFleetSystem.launchFromDockyard(dock, bp, shipName[0], launchTarget, false, rescueTarget[0]);
                            dialog.hide();
                            showLaunchToast(launched);
                        }).width(210f);
                    }else if(route.canForceLaunch() && launchTarget != null){
                        acts.button("[scarlet]" + tr("galaxy.space.btn.force-launch", "Emergency Force Launch"), Icon.warning, () -> {
                            Vars.ui.showConfirm(tr("galaxy.space.confirm.force", "Risky launch! Insufficient fuel will strand the ship in deep space; missing heat shields will burn modules on reentry. Proceed?"), () -> {
                                SpacecraftInstance launched = SpacecraftFleetSystem.launchFromDockyard(dock, bp, shipName[0], launchTarget, true, rescueTarget[0]);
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
                    }).width(140f);
                }
            }).left().row();
        };

        refresh[0].run();
        dialog.cont.pane(body).width(paneW).maxHeight(Core.graphics.getHeight() / Scl.scl() * 0.78f);
        dialog.show();
    }

    private static Planet defaultTargetPlanet(Planet current){
        for(Planet p : Vars.content.planets()){
            if(p.accessible && p != current && p.sectors != null && !p.sectors.isEmpty()){
                if(p == galaxy.content.GalaxyPlanets.moon) return p;
            }
        }
        return current != null ? current : mindustry.content.Planets.serpulo;
    }

    private static Sector defaultTargetSector(Planet p){
        Seq<Sector> cand = collectCandidateSectors(p);
        return cand.isEmpty() ? null : cand.first();
    }

    private static Seq<Sector> collectCandidateSectors(Planet p){
        Seq<Sector> out = new Seq<>();
        if(p == null || p.sectors == null) return out;
        // Owned sectors first, then campaign presets, then startSector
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
        String msg = Core.bundle != null && Core.bundle.has("galaxy.space.msg.launched")
            ? Core.bundle.format("galaxy.space.msg.launched", launched.name)
            : launched.name + " launched!";
        Vars.ui.hudfrag.showToast(Icon.upOpen, msg);
    }

    private static String tr(String key, String fallback){
        return Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback;
    }
}
