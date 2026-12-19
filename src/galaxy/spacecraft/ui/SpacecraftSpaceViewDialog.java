package galaxy.spacecraft.ui;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.event.*;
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
import mindustry.world.*;

/**
 * Interactive real-time Deep-Space Spacecraft Scene Viewer.
 * Allows players to watch any DIY spacecraft live as it accelerates out of orbit,
 * cruises through interplanetary space, brakes for orbit insertion, coasts in orbit,
 * or emits SOS distress pulses while stranded.
 */
public class SpacecraftSpaceViewDialog{
    public static void show(@Nullable SpacecraftInstance initialShip){
        if(Vars.headless || Vars.ui == null) return;

        Seq<SpacecraftInstance> fleet = SpacecraftFleetSystem.getFleet();
        if(fleet.isEmpty()){
            SpacecraftFleetDialog.show();
            return;
        }

        final SpacecraftInstance[] activeShip = {resolveInitialShip(fleet, initialShip)};
        final SpacecraftInstance.Status[] lastObservedStatus = {activeShip[0].status};

        BaseDialog dialog = new BaseDialog(tr("galaxy.space.view.title", "Deep-Space Spacecraft View")){
            {
                shouldPause = false;
            }
        };
        dialog.addCloseButton();

        SpaceSceneElement sceneView = new SpaceSceneElement(activeShip);

        Table root = dialog.cont;
        root.clear();
        root.margin(4f);

        final Table topBar = new Table(Tex.pane);
        final Table telemetryBar = new Table(Tex.pane);
        final Table actionBar = new Table();

        final Runnable[] rebuildInfo = new Runnable[1];
        rebuildInfo[0] = () -> {
            SpacecraftInstance ship = activeShip[0];
            if(ship == null || !fleet.contains(ship, true)){
                if(fleet.isEmpty()){
                    dialog.hide();
                    return;
                }
                ship = fleet.first();
                activeShip[0] = ship;
            }
            lastObservedStatus[0] = ship.status;
            final SpacecraftInstance curShip = ship;

            topBar.clear();
            topBar.margin(6f, 10f, 6f, 10f);
            topBar.left();

            if(fleet.size > 1){
                topBar.button(Icon.left, Styles.clearNonei, () -> {
                    int idx = fleet.indexOf(curShip, true);
                    int nextIdx = (idx - 1 + fleet.size) % fleet.size;
                    activeShip[0] = fleet.get(nextIdx);
                    sceneView.resetCameraForShip(activeShip[0]);
                    rebuildInfo[0].run();
                }).size(34f).padRight(4f);

                topBar.button(Icon.right, Styles.clearNonei, () -> {
                    int idx = fleet.indexOf(curShip, true);
                    int nextIdx = (idx + 1) % fleet.size;
                    activeShip[0] = fleet.get(nextIdx);
                    sceneView.resetCameraForShip(activeShip[0]);
                    rebuildInfo[0].run();
                }).size(34f).padRight(8f);
            }

            topBar.add("[accent]" + curShip.name + "[] [lightgray](" + curShip.id + ")").left().padRight(12f);
            topBar.label(() -> phaseLabel(activeShip[0])).left().growX();

            topBar.table(zoomBtns -> {
                zoomBtns.right().defaults().size(32f).padLeft(4f);
                zoomBtns.button("-", Styles.cleart, () -> sceneView.adjustZoom(-0.22f));
                zoomBtns.button("+", Styles.cleart, () -> sceneView.adjustZoom(0.22f));
                zoomBtns.button(Icon.refresh, Styles.clearNonei, () -> sceneView.resetCameraForShip(activeShip[0]))
                    .tooltip(tr("galaxy.space.view.reset", "Reset View"));
            }).right().row();

            String origPlanet = resolveOriginPlanetName(curShip);
            String origLabel = planetDisplayName(origPlanet);
            String destLabel = planetDisplayName(curShip.destPlanetName);
            String destSectorLabel = curShip.destSectorKey != null && !curShip.destSectorKey.isEmpty()
                ? InterplanetaryLogisticsSystem.formatTarget(curShip.destSectorKey)
                : destLabel;

            topBar.table(routeRow -> {
                routeRow.left();
                routeRow.add("[lightgray]" + origLabel + "  ->  [white]" + destSectorLabel).left().padRight(12f);
                routeRow.add(new Bar(
                    () -> {
                        SpacecraftInstance s = activeShip[0];
                        if(s == null) return "";
                        if(s.status == SpacecraftInstance.Status.ORBITING){
                            return tr("galaxy.space.status.orbiting", "ORBITING") + " · "
                                + Strings.autoFixed(computeFlightSpeedKms(s), 1) + " km/s";
                        }
                        if(s.status == SpacecraftInstance.Status.STRANDED){
                            return tr("galaxy.space.status.stranded", "STRANDED SOS") + " · "
                                + Math.round(s.progress() * 100f) + "%";
                        }
                        if(s.status == SpacecraftInstance.Status.UNDER_ATTACK){
                            return tr("galaxy.space.status.ambush", "UNDER ATTACK") + " · "
                                + formatDuration(s.ambushRemainingSec);
                        }
                        return Math.round(s.progress() * 100f) + "% · "
                            + formatDuration(s.remainingSec()) + " · "
                            + Strings.autoFixed(computeFlightSpeedKms(s), 1) + " km/s";
                    },
                    () -> {
                        SpacecraftInstance s = activeShip[0];
                        if(s == null) return Pal.accent;
                        return switch(s.status){
                            case ORBITING -> Pal.heal;
                            case STRANDED, UNDER_ATTACK -> Pal.remove;
                            case RESCUE_IN_TRANSIT -> Color.sky;
                            case IN_TRANSIT -> Pal.accent;
                        };
                    },
                    () -> activeShip[0] != null ? activeShip[0].progress() : 0f
                )).height(18f).growX();
            }).colspan(fleet.size > 1 ? 5 : 3).growX().padTop(6f);

            telemetryBar.clear();
            telemetryBar.margin(5f, 10f, 5f, 10f);
            telemetryBar.left();
            telemetryBar.label(() -> {
                SpacecraftInstance s = activeShip[0];
                if(s == null || s.design == null) return "";
                return "[lightgray]" + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + s.design.totalCargoItems()
                    + "   [lightgray]| " + tr("galaxy.space.ui.fuel", "Fuel") + ": [white]" + Math.round(s.design.totalFuelUnits)
                    + (s.initialFuelUnits > 0.1f ? " (" + Math.round(s.fuelRatio() * 100f) + "%)" : "")
                    + "   [lightgray]| " + tr("galaxy.space.view.mass", "Mass") + ": [white]" + Strings.autoFixed(s.design.wetMass, 1) + "t"
                    + "   [lightgray]| " + tr("galaxy.space.view.shield", "Shield") + ": [white]" + Math.round(s.design.leadingShieldCoverage * 100f) + "%";
            }).left().growX();
            telemetryBar.add("[lightgray]" + tr("galaxy.space.view.controls", "Drag to Pan · Scroll to Zoom")).right();

            actionBar.clear();
            actionBar.left().defaults().height(40f).padRight(8f);
            if(curShip.status == SpacecraftInstance.Status.ORBITING){
                Planet curPlanet = Vars.state != null ? Vars.state.getPlanet() : null;
                Planet destPlanet = Vars.content != null ? Vars.content.planet(curShip.destPlanetName) : null;
                if(curPlanet != null && destPlanet == curPlanet){
                    actionBar.button(tr("galaxy.space.btn.land-auto", "Auto Land"), Icon.downOpen, () -> {
                        Point2 spot = SpacecraftFleetDialog.findAutoBeaconOrCoreSpot(curShip);
                        if(spot != null){
                            SpacecraftFleetSystem.landShipAt(curShip, spot.x, spot.y, Vars.player.team());
                            dialog.hide();
                        }else{
                            Vars.ui.showInfo(tr("galaxy.space.err.no-space", "No clear landing space near beacon or core; try Manual Touchdown!"));
                        }
                    }).width(160f);

                    actionBar.button(tr("galaxy.space.btn.land-pick", "Pick Spot"), Icon.map, () -> {
                        dialog.hide();
                        SpacecraftLandingController.startManualLanding(curShip);
                    }).width(150f);
                }

                Sector targetSec = InterplanetaryLogisticsSystem.resolveSector(curShip.destSectorKey);
                if(targetSec != null && Vars.state != null && Vars.state.getSector() != targetSec){
                    actionBar.button(tr("galaxy.space.btn.travel-land", "Travel & Land"), Icon.planet, () -> {
                        dialog.hide();
                        SpacecraftFleetSystem.colonizeSectorWithShip(curShip, targetSec);
                    }).width(170f);
                }
            }

            actionBar.button(tr("galaxy.space.view.back-fleet", "Fleet List"), Icon.list, () -> {
                dialog.hide();
                SpacecraftFleetDialog.show();
            }).width(150f);
        };

        float dlgW = Math.min(860f, Core.graphics.getWidth() / Scl.scl() - 36f);
        float sceneH = Math.max(240f, Math.min(460f, Core.graphics.getHeight() / Scl.scl() * 0.52f));

        root.add(topBar).width(dlgW).growX().row();
        root.add(sceneView).width(dlgW).height(sceneH).padTop(6f).padBottom(6f).row();
        root.add(telemetryBar).width(dlgW).growX().row();
        root.add(actionBar).width(dlgW).left().padTop(6f);

        root.update(() -> {
            SpacecraftInstance s = activeShip[0];
            if(s == null || !fleet.contains(s, true)){
                if(fleet.isEmpty()){
                    dialog.hide();
                    return;
                }
                activeShip[0] = fleet.first();
                sceneView.resetCameraForShip(activeShip[0]);
                rebuildInfo[0].run();
            }else if(s.status != lastObservedStatus[0]){
                rebuildInfo[0].run();
            }
        });

        sceneView.resetCameraForShip(activeShip[0]);
        rebuildInfo[0].run();
        dialog.show();
    }

    private static SpacecraftInstance resolveInitialShip(Seq<SpacecraftInstance> fleet, @Nullable SpacecraftInstance requested){
        if(requested != null && fleet.contains(requested, true)) return requested;
        for(SpacecraftInstance s : fleet){
            if(s.status == SpacecraftInstance.Status.IN_TRANSIT || s.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT){
                return s;
            }
        }
        for(SpacecraftInstance s : fleet){
            if(s.status == SpacecraftInstance.Status.STRANDED) return s;
        }
        return fleet.first();
    }

    /** Formats remaining flight time concisely as m:ss (e.g. 90s -> "1:30"). */
    public static String formatDuration(float seconds){
        int total = Math.max(0, Mathf.ceil(seconds));
        int min = total / 60;
        int sec = total % 60;
        return min + ":" + (sec < 10 ? "0" : "") + sec;
    }

    /** Computes realistic apparent orbital/interplanetary flight speed in km/s for the space viewer telemetry. */
    public static float computeFlightSpeedKms(@Nullable SpacecraftInstance ship){
        if(ship == null) return 0f;
        if(ship.status == SpacecraftInstance.Status.STRANDED) return 0.4f;
        if(ship.status == SpacecraftInstance.Status.ORBITING) return 7.8f;
        if(ship.status == SpacecraftInstance.Status.UNDER_ATTACK) return ship.ambushEvaded ? 22.0f : 14.5f;

        int tier = ship.design != null ? ship.design.commandTier : 1;
        float peak = ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT
            ? 38.5f
            : (tier >= 3 ? 64.0f : (tier == 2 ? 36.0f : 18.5f));
        float p = ship.progress();
        if(p < 0.18f){
            return Mathf.lerp(2.2f, peak, Mathf.clamp(p / 0.18f));
        }
        if(p <= 0.80f){
            return peak + Mathf.sin(p * 12f) * 0.4f;
        }
        return Mathf.lerp(peak, 7.8f, Mathf.clamp((p - 0.80f) / 0.20f));
    }

    private static String phaseLabel(@Nullable SpacecraftInstance ship){
        if(ship == null) return "";
        return switch(ship.status){
            case UNDER_ATTACK -> "[scarlet]" + tr("galaxy.space.phase.ambush", "Deep-Space Ambush!");
            case ORBITING -> "[green]" + tr("galaxy.space.phase.orbiting", "Orbital Standby");
            case STRANDED -> "[scarlet]" + tr("galaxy.space.phase.stranded", "Deep Space Adrift (SOS)");
            case RESCUE_IN_TRANSIT -> "[sky]" + tr("galaxy.space.phase.rescue", "Rescue Intercept Burn");
            case IN_TRANSIT -> {
                float p = ship.progress();
                if(p < 0.18f) yield "[accent]" + tr("galaxy.space.phase.burn", "Departure Acceleration Burn");
                if(p <= 0.80f) yield "[sky]" + tr("galaxy.space.phase.cruise", "Deep-Space Transfer Cruise");
                yield "[gold]" + tr("galaxy.space.phase.brake", "Retrograde Orbit Insertion");
            }
        };
    }

    private static String resolveOriginPlanetName(SpacecraftInstance ship){
        if(ship.originPlanetName != null && !ship.originPlanetName.isEmpty()){
            return ship.originPlanetName;
        }
        Sector originSec = InterplanetaryLogisticsSystem.resolveSector(ship.originSectorKey);
        if(originSec != null && originSec.planet != null){
            return originSec.planet.name;
        }
        return "serpulo";
    }

    private static String planetDisplayName(String planetName){
        if(planetName == null || planetName.isEmpty()) return "?";
        Planet p = Vars.content != null ? Vars.content.planet(planetName) : null;
        return p != null ? p.localizedName : planetName;
    }

    private static Color planetAccentColor(String planetName, Color out, Color fallback){
        Planet p = (planetName != null && Vars.content != null) ? Vars.content.planet(planetName) : null;
        if(p != null && p.iconColor != null){
            out.set(p.iconColor);
        }else{
            out.set(fallback);
        }
        return out;
    }

    private static String tr(String key, String fallback){
        return Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback;
    }

    /**
     * Custom Arc 2D canvas rendering deep-space starfields, dynamic receding/approaching planets,
     * 1:1 assembled multi-block spacecraft hull, live chemical/psionic/RCS exhaust plumes, and pan/zoom camera.
     */
    private static class SpaceSceneElement extends Element{
        private static final int STAR_COUNT = 160;
        private static final int PARTICLE_POOL = 120;
        private static final float SHIP_ANGLE_BASE = -45f; // Nose points upper-right (+X, +Y)
        private static final float SHIP_TILE_PX = 18f;

        private final SpacecraftInstance[] shipRef;
        private final float[] starX = new float[STAR_COUNT];
        private final float[] starY = new float[STAR_COUNT];
        private final float[] starLayer = new float[STAR_COUNT];
        private final float[] starAlpha = new float[STAR_COUNT];
        private final float[] starPhase = new float[STAR_COUNT];

        private final float[] pX = new float[PARTICLE_POOL];
        private final float[] pY = new float[PARTICLE_POOL];
        private final float[] pVx = new float[PARTICLE_POOL];
        private final float[] pVy = new float[PARTICLE_POOL];
        private final float[] pLife = new float[PARTICLE_POOL];
        private final float[] pMaxLife = new float[PARTICLE_POOL];
        private final float[] pSize = new float[PARTICLE_POOL];
        private final Color[] pCol = new Color[PARTICLE_POOL];
        private int particleCursor = 0;
        private float emitAccum = 0f;

        private float camX = 0f, camY = 0f, zoom = 1f;
        private float lastDragX, lastDragY;
        private float sceneTime = 0f;

        private final Color tmpOrigCol = new Color();
        private final Color tmpDestCol = new Color();
        private final Vec2 tmpVec = new Vec2();

        SpaceSceneElement(SpacecraftInstance[] shipRef){
            this.shipRef = shipRef;
            Rand rng = new Rand(20261218L);
            for(int i = 0; i < STAR_COUNT; i++){
                starX[i] = rng.random(1f);
                starY[i] = rng.random(1f);
                starLayer[i] = rng.chance(0.20) ? 2f : (rng.chance(0.45) ? 1f : 0f);
                starAlpha[i] = rng.random(0.35f, 0.95f);
                starPhase[i] = rng.random(Mathf.PI2);
            }
            for(int i = 0; i < PARTICLE_POOL; i++){
                pCol[i] = new Color(Color.white);
            }

            addListener(new InputListener(){
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button){
                    lastDragX = x;
                    lastDragY = y;
                    return true;
                }

                @Override
                public void touchDragged(InputEvent event, float x, float y, int pointer){
                    camX = Mathf.clamp(camX + (x - lastDragX), -280f, 280f);
                    camY = Mathf.clamp(camY + (y - lastDragY), -220f, 220f);
                    lastDragX = x;
                    lastDragY = y;
                }

                @Override
                public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY){
                    adjustZoom(-amountY * 0.14f);
                    return true;
                }

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Element fromActor){
                    if(Core.scene != null){
                        Core.scene.setScrollFocus(SpaceSceneElement.this);
                    }
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Element toActor){
                    if(Core.scene != null && (toActor == null || !toActor.isDescendantOf(SpaceSceneElement.this))){
                        if(Core.scene.getScrollFocus() == SpaceSceneElement.this){
                            Core.scene.setScrollFocus(null);
                        }
                    }
                }
            });
        }

        void adjustZoom(float delta){
            zoom = Mathf.clamp(zoom + delta, 0.45f, 2.8f);
        }

        void resetCameraForShip(@Nullable SpacecraftInstance ship){
            camX = 0f;
            camY = 0f;
            if(ship != null && ship.design != null){
                int maxDim = Math.max(ship.design.width, ship.design.height);
                zoom = Mathf.clamp(11f / Math.max(5f, maxDim), 0.55f, 1.35f);
            }else{
                zoom = 1f;
            }
            for(int i = 0; i < PARTICLE_POOL; i++){
                pLife[i] = 0f;
            }
        }

        @Override
        public void act(float delta){
            super.act(delta);
            sceneTime += delta;

            SpacecraftInstance ship = shipRef[0];
            if(ship == null) return;

            float speedFactor = scrollFactor(ship);
            float dirX = -0.7071f;
            float dirY = -0.7071f;

            // Advance 3-layer parallax starfield
            for(int i = 0; i < STAR_COUNT; i++){
                float layerMult = starLayer[i] == 2f ? 0.34f : (starLayer[i] == 1f ? 0.14f : 0.045f);
                float v = speedFactor * layerMult * delta;
                starX[i] = (starX[i] + dirX * v) % 1f;
                starY[i] = (starY[i] + dirY * v) % 1f;
                if(starX[i] < 0f) starX[i] += 1f;
                if(starY[i] < 0f) starY[i] += 1f;
            }

            // Advance pooled thruster exhaust particles
            for(int i = 0; i < PARTICLE_POOL; i++){
                if(pLife[i] <= 0f) continue;
                pLife[i] -= delta;
                pX[i] += pVx[i] * delta;
                pY[i] += pVy[i] * delta;
            }

            // Spawn fresh exhaust particles matching active propulsion phase
            if(ship.design != null && ship.status != SpacecraftInstance.Status.STRANDED){
                float rate = ship.status == SpacecraftInstance.Status.ORBITING
                    ? 4f
                    : (ship.progress() > 0.80f ? 22f : 55f);
                emitAccum += rate * delta;
                while(emitAccum >= 1f){
                    emitAccum -= 1f;
                    spawnExhaustParticle(ship);
                }
            }
        }

        private float scrollFactor(SpacecraftInstance ship){
            if(ship.status == SpacecraftInstance.Status.STRANDED) return 0.04f;
            if(ship.status == SpacecraftInstance.Status.ORBITING) return 0.16f;
            float p = ship.progress();
            float base = ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT ? 0.85f : 0.65f;
            if(p < 0.18f) return Mathf.lerp(0.18f, base, p / 0.18f);
            if(p <= 0.80f) return base;
            return Mathf.lerp(base, 0.22f, (p - 0.80f) / 0.20f);
        }

        private void spawnExhaustParticle(SpacecraftInstance ship){
            SpacecraftBlueprint bp = ship.design;
            if(bp == null || bp.tiles.isEmpty()) return;

            float angle = computeShipAngle(ship);
            float centerX = (bp.width - 1) * 0.5f;
            float centerY = (bp.height - 1) * 0.5f;
            float tileStep = SHIP_TILE_PX * zoom;

            // Collect valid thruster tile dynamically (small loop <= ~25 thrusters)
            SpacecraftTileData picked = null;
            Block pickedBlk = null;
            int seen = 0;
            for(SpacecraftTileData td : bp.tiles){
                Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                if(blk instanceof SpacecraftThrusterBlock){
                    seen++;
                    if(Mathf.random(seen) < 1f){
                        picked = td;
                        pickedBlk = blk;
                    }
                }
            }
            if(picked == null || !(pickedBlk instanceof SpacecraftThrusterBlock tb)) return;

            boolean orbiting = ship.status == SpacecraftInstance.Status.ORBITING;
            if(orbiting && tb.thrusterType != SpacecraftThrusterBlock.ThrusterType.RCS) return;

            float cxTile = picked.dx + pickedBlk.sizeOffset + (pickedBlk.size - 1) * 0.5f;
            float cyTile = picked.dy + pickedBlk.sizeOffset + (pickedBlk.size - 1) * 0.5f;
            float lx = (cxTile - centerX) * tileStep;
            float ly = (cyTile - centerY - pickedBlk.size * 0.55f) * tileStep;
            tmpVec.set(lx, ly).rotate(angle);

            int idx = particleCursor;
            particleCursor = (particleCursor + 1) % PARTICLE_POOL;
            pX[idx] = tmpVec.x + Mathf.range(3f * zoom);
            pY[idx] = tmpVec.y + Mathf.range(3f * zoom);

            // Exhaust shoots opposite to ship nose (-Y rotated by angle)
            tmpVec.set(0f, -1f).rotate(angle + Mathf.range(10f));
            float speed = (tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS ? 75f : 155f) * zoom;
            pVx[idx] = tmpVec.x * speed;
            pVy[idx] = tmpVec.y * speed;
            pMaxLife[idx] = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS ? 0.35f : 0.55f;
            pLife[idx] = pMaxLife[idx];
            pSize[idx] = (tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS ? 3.2f : 5.5f) * zoom;
            if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
                pCol[idx].set(Color.valueOf("9be7ff"));
            }else if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS){
                pCol[idx].set(Color.white);
            }else{
                pCol[idx].set(Pal.lightPyraFlame);
            }
        }

        private float computeShipAngle(SpacecraftInstance ship){
            if(ship.status == SpacecraftInstance.Status.STRANDED){
                return SHIP_ANGLE_BASE + Mathf.sin(sceneTime * 0.85f) * 14f;
            }
            if(ship.status == SpacecraftInstance.Status.ORBITING){
                return SHIP_ANGLE_BASE + Mathf.sin(sceneTime * 1.1f) * 2.5f;
            }
            return SHIP_ANGLE_BASE + Mathf.sin(sceneTime * 18f) * 0.6f;
        }

        @Override
        public void draw(){
            if(!clipBegin(x, y, width, height)) return;

            SpacecraftInstance ship = shipRef[0];
            String origName = ship != null ? resolveOriginPlanetName(ship) : "serpulo";
            String destName = ship != null ? ship.destPlanetName : "galaxy-moon";
            planetAccentColor(origName, tmpOrigCol, Pal.accent);
            planetAccentColor(destName, tmpDestCol, Color.lightGray);

            // 1. Deep-space background + subtle dual-planet nebula glow
            Draw.color(0.02f, 0.03f, 0.06f, parentAlpha);
            Fill.rect(x + width * 0.5f, y + height * 0.5f, width, height);

            Draw.blend(Blending.additive);
            Draw.color(tmpOrigCol, 0.06f * parentAlpha);
            Fill.circle(x + width * 0.20f, y + height * 0.24f, Math.max(width, height) * 0.34f);
            Draw.color(tmpDestCol, 0.07f * parentAlpha);
            Fill.circle(x + width * 0.82f, y + height * 0.78f, Math.max(width, height) * 0.36f);
            Draw.blend();

            // 2. Viewport frame border
            Draw.color(Pal.gray, 0.55f * parentAlpha);
            Lines.stroke(Scl.scl(1.5f));
            Lines.rect(x + 1f, y + 1f, width - 2f, height - 2f);

            float speedFactor = ship != null ? scrollFactor(ship) : 0.1f;

            // 3. 3-layer parallax starfield
            for(int i = 0; i < STAR_COUNT; i++){
                float sx = x + starX[i] * width;
                float sy = y + starY[i] * height;
                float twinkle = 0.75f + 0.25f * Mathf.sin(sceneTime * 2.5f + starPhase[i]);
                float a = starAlpha[i] * twinkle * parentAlpha;

                if(starLayer[i] == 2f && speedFactor > 0.25f){
                    float streakLen = Scl.scl(8f + speedFactor * 26f);
                    Draw.color(Color.white, a * 0.85f);
                    Lines.stroke(Scl.scl(1.4f));
                    Lines.line(sx, sy, sx - 0.7071f * streakLen, sy - 0.7071f * streakLen);
                }else{
                    float r = Scl.scl(starLayer[i] == 0f ? 1.0f : 1.7f);
                    Draw.color(Color.white, a);
                    Fill.circle(sx, sy, r);
                }
            }

            if(ship != null){
                // 4. Receding origin planet & approaching destination planet
                drawPlanets(ship);

                float angle = computeShipAngle(ship);
                float bobY = (ship.status == SpacecraftInstance.Status.ORBITING
                    ? Mathf.sin(sceneTime * 1.4f) * 5f
                    : Mathf.sin(sceneTime * 11f) * 1.1f);
                float shipCx = x + width * 0.5f + camX;
                float shipCy = y + height * 0.5f + camY + bobY;

                // 5. Exhaust particle stream (behind hull)
                Draw.blend(Blending.additive);
                for(int i = 0; i < PARTICLE_POOL; i++){
                    if(pLife[i] <= 0f) continue;
                    float frac = Mathf.clamp(pLife[i] / Math.max(0.01f, pMaxLife[i]));
                    Draw.color(pCol[i], frac * 0.75f * parentAlpha);
                    Fill.circle(shipCx + pX[i], shipCy + pY[i], pSize[i] * (0.45f + 0.55f * frac));
                }
                Draw.blend();

                // 6. Thruster flame cones + 1:1 multi-block hull
                drawShipAndPlumes(ship, shipCx, shipCy, angle);
            }

            Draw.color();
            Draw.blend();
            clipEnd();
        }

        private void drawPlanets(SpacecraftInstance ship){
            float p = ship.progress();

            // Departure planet receding to bottom-left during initial 48% of flight
            if((ship.status == SpacecraftInstance.Status.IN_TRANSIT || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p < 0.48f){
                float t = Mathf.clamp(p / 0.48f);
                float rad = Scl.scl(Mathf.lerp(130f, 24f, Interp.pow2Out.apply(t))) * (0.7f + 0.3f * zoom);
                float px = x + width * Mathf.lerp(0.16f, 0.05f, t) + camX * 0.15f;
                float py = y + height * Mathf.lerp(0.20f, 0.06f, t) + camY * 0.15f;
                float alpha = (1f - Mathf.clamp((t - 0.65f) / 0.35f)) * parentAlpha;
                drawPlanetBody(px, py, rad, tmpOrigCol, alpha);
            }

            // Destination planet growing cleanly in upper-right on approach, or dominating background in orbit
            if(ship.status == SpacecraftInstance.Status.ORBITING){
                float rad = Scl.scl(150f) * (0.75f + 0.25f * zoom);
                float px = x + width * 0.84f + camX * 0.12f;
                float py = y + height * 0.18f + camY * 0.12f;
                drawPlanetBody(px, py, rad, tmpDestCol, parentAlpha);
            }else if((ship.status == SpacecraftInstance.Status.IN_TRANSIT || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p > 0.40f){
                float t = Mathf.clamp((p - 0.40f) / 0.60f);
                float rad = Scl.scl(Mathf.lerp(16f, 138f, Interp.pow2In.apply(t))) * (0.72f + 0.28f * zoom);
                float px = x + width * Mathf.lerp(0.92f, 0.83f, t) + camX * 0.12f;
                float py = y + height * Mathf.lerp(0.86f, 0.72f, t) + camY * 0.12f;
                float alpha = Mathf.clamp(t / 0.20f) * parentAlpha;
                drawPlanetBody(px, py, rad, tmpDestCol, alpha);
            }
        }

        private void drawPlanetBody(float px, float py, float radius, Color baseColor, float alpha){
            Draw.blend(Blending.additive);
            Draw.color(baseColor, 0.18f * alpha);
            Fill.circle(px, py, radius * 1.24f);
            Draw.blend();

            Draw.color(baseColor.r * 0.72f, baseColor.g * 0.74f, baseColor.b * 0.78f, alpha);
            Fill.circle(px, py, radius);

            // Subtle illuminated crescent rim
            Draw.color(baseColor, 0.92f * alpha);
            Fill.circle(px - radius * 0.08f, py + radius * 0.08f, radius * 0.86f);

            // Subtle surface shading bands
            Draw.color(baseColor.r * 0.55f, baseColor.g * 0.55f, baseColor.b * 0.62f, 0.35f * alpha);
            Fill.circle(px + radius * 0.22f, py - radius * 0.18f, radius * 0.26f);
            Fill.circle(px - radius * 0.28f, py + radius * 0.20f, radius * 0.18f);
        }

        private void drawShipAndPlumes(SpacecraftInstance ship, float shipCx, float shipCy, float angle){
            SpacecraftBlueprint bp = ship.design;
            if(bp == null || bp.tiles.isEmpty()) return;

            float tileStep = Scl.scl(SHIP_TILE_PX) * zoom;
            float centerX = (bp.width - 1) * 0.5f;
            float centerY = (bp.height - 1) * 0.5f;
            float p = ship.progress();
            boolean firingMain = (ship.status == SpacecraftInstance.Status.IN_TRANSIT || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT)
                && p <= 0.82f;
            boolean firingBrake = (ship.status == SpacecraftInstance.Status.IN_TRANSIT || ship.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT)
                && p > 0.82f;

            // 1. Thruster flame cones behind hull
            if(ship.status != SpacecraftInstance.Status.STRANDED){
                Draw.blend(Blending.additive);
                for(SpacecraftTileData td : bp.tiles){
                    Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                    if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;

                    boolean rcs = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS;
                    if(ship.status == SpacecraftInstance.Status.ORBITING && !rcs) continue;
                    if(!firingMain && !firingBrake && !rcs) continue;

                    float cxTile = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
                    float cyTile = td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f;
                    float lx = (cxTile - centerX) * tileStep;
                    float ly = (cyTile - centerY - blk.size * 0.52f) * tileStep;
                    tmpVec.set(lx, ly).rotate(angle);
                    float nx = shipCx + tmpVec.x;
                    float ny = shipCy + tmpVec.y;

                    float plumeLen;
                    if(rcs){
                        float pulse = 0.5f + 0.5f * Mathf.sin(sceneTime * 11f + td.dx);
                        plumeLen = tileStep * (firingBrake ? 1.1f : 0.65f) * pulse;
                    }else{
                        float mul = firingBrake ? 0.45f : 1.0f;
                        plumeLen = tileStep * (1.8f + Mathf.sin(sceneTime * 28f + td.dx) * 0.35f) * mul;
                    }

                    tmpVec.set(0f, -plumeLen).rotate(angle);
                    float tipX = nx + tmpVec.x;
                    float tipY = ny + tmpVec.y;

                    float hw = tileStep * (rcs ? 0.16f : 0.34f);
                    tmpVec.set(hw, 0f).rotate(angle);

                    Color outer = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC
                        ? Color.valueOf("7fd8ff")
                        : (rcs ? Color.lightGray : Pal.lightPyraFlame);
                    Draw.color(outer, 0.72f * parentAlpha);
                    Fill.tri(nx - tmpVec.x, ny - tmpVec.y, nx + tmpVec.x, ny + tmpVec.y, tipX, tipY);

                    Draw.color(Color.white, 0.85f * parentAlpha);
                    Fill.tri(
                        nx - tmpVec.x * 0.45f, ny - tmpVec.y * 0.45f,
                        nx + tmpVec.x * 0.45f, ny + tmpVec.y * 0.45f,
                        nx + (tipX - nx) * 0.55f, ny + (tipY - ny) * 0.55f
                    );
                }
                Draw.blend();
            }

            // 2. Render every spacecraft module 1:1
            float cmdWorldX = shipCx, cmdWorldY = shipCy;
            for(SpacecraftTileData td : bp.tiles){
                Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                if(blk == null) continue;
                TextureRegion reg = blk instanceof SpacecraftModuleBlock mb ? mb.spacecraftIcon() : blk.fullIcon;
                if(reg == null || !reg.found()) continue;

                float cxTile = td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float cyTile = td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f;
                float lx = (cxTile - centerX) * tileStep;
                float ly = (cyTile - centerY) * tileStep;
                tmpVec.set(lx, ly).rotate(angle);
                float wx = shipCx + tmpVec.x;
                float wy = shipCy + tmpVec.y;

                if(blk instanceof SpacecraftCommandBlock){
                    cmdWorldX = wx;
                    cmdWorldY = wy;
                }

                // Tint damaged/ablated modules toward scorched orange-gray
                float hp = Mathf.clamp(td.healthFrac, 0.1f, 1f);
                if(hp < 0.99f){
                    Draw.color(1f, 0.55f + 0.45f * hp, 0.45f + 0.55f * hp, parentAlpha);
                }else{
                    Draw.color(1f, 1f, 1f, parentAlpha);
                }

                float sizePx = blk.size * tileStep;
                Draw.rect(reg, wx, wy, sizePx, sizePx, angle);
            }

            // 3. Expanding crimson SOS beacon pulse rings when stranded in deep space
            if(ship.status == SpacecraftInstance.Status.STRANDED){
                float phase = (sceneTime * 0.55f) % 1f;
                float maxR = tileStep * Math.max(bp.width, bp.height) * 0.95f;
                Lines.stroke(Scl.scl(2.2f));
                Draw.color(Pal.remove, (1f - phase) * 0.85f * parentAlpha);
                Lines.circle(cmdWorldX, cmdWorldY, tileStep * 0.6f + phase * maxR);

                float phase2 = (phase + 0.5f) % 1f;
                Draw.color(Pal.remove, (1f - phase2) * 0.60f * parentAlpha);
                Lines.circle(cmdWorldX, cmdWorldY, tileStep * 0.6f + phase2 * maxR);
            }

            Draw.color();
        }
    }
}
