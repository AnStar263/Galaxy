package galaxy.spacecraft.system;

import arc.*;
import arc.files.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.ui.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.io.*;
import mindustry.maps.*;
import mindustry.net.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;

/**
 * Interactive Deep-Space Map Scene:
 * Renders a seamless full-screen 2D deep-space vacuum starfield behind transparent
 * Blocks.empty tiles, holding the player's 1:1 physical DIY spacecraft buildings
 * (with NO player core and NO player unit) plus sleek thruster flame plumes,
 * retrograde braking jets, streaming micro-sparks, and an unobtrusive bottom HUD bar.
 */
public class SpacecraftSpaceSceneSystem{
    public static final int SPACE_MAP_SIZE = 160;
    public static final String CUSTOM_BG_KEY = "galaxy-space-bg";
    private static final int STAR_COUNT = 260;
    private static final int SPARK_POOL = 60;
    private static final Color VACUUM_BG = Color.valueOf("04060d");

    private static boolean initialized = false;
    private static boolean inSpaceScene = false;
    private static boolean loadingSpaceWorld = false;
    private static @Nullable SpacecraftInstance activeShip = null;

    // Return context captured cleanly before entering the space scene
    private static @Nullable Sector returnSector = null;
    private static @Nullable Saves.SaveSlot returnSaveSlot = null;
    private static @Nullable Fi returnSnapshotFile = null;

    private static float shipOriginX = 36f, shipOriginY = 36f;
    private static float shipCenterWorldX = 40f * Vars.tilesize;
    private static float shipCenterWorldY = 40f * Vars.tilesize;
    private static float sceneTime = 0f;

    // Parallax 2D starfield across full camera viewport
    private static final float[] starOffX = new float[STAR_COUNT];
    private static final float[] starOffY = new float[STAR_COUNT];
    private static final float[] starLayer = new float[STAR_COUNT];
    private static final float[] starAlpha = new float[STAR_COUNT];
    private static final float[] starSize = new float[STAR_COUNT];
    private static final Color[] starColor = new Color[STAR_COUNT];

    // Pooled nozzle micro-sparks (replaces Fx.launchPod giant explosion spam)
    private static final float[] sparkX = new float[SPARK_POOL];
    private static final float[] sparkY = new float[SPARK_POOL];
    private static final float[] sparkVx = new float[SPARK_POOL];
    private static final float[] sparkVy = new float[SPARK_POOL];
    private static final float[] sparkLife = new float[SPARK_POOL];
    private static final float[] sparkMaxLife = new float[SPARK_POOL];
    private static final Color[] sparkCol = new Color[SPARK_POOL];
    private static int sparkCursor = 0;
    private static float sparkAccum = 0f;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Rand rng = new Rand(20261219L);
        Color paleBlue = Color.valueOf("b8d8ff");
        Color warmStar = Color.valueOf("ffe6c4");
        for(int i = 0; i < STAR_COUNT; i++){
            starOffX[i] = rng.random(1f);
            starOffY[i] = rng.random(1f);
            starLayer[i] = rng.chance(0.28) ? 2f : (rng.chance(0.45) ? 1f : 0f);
            starAlpha[i] = rng.random(0.32f, 0.88f);
            starSize[i] = rng.random(0.75f, 1.85f);
            starColor[i] = rng.chance(0.16) ? paleBlue : (rng.chance(0.12) ? warmStar : Color.white);
        }
        for(int i = 0; i < SPARK_POOL; i++){
            sparkCol[i] = new Color(Color.white);
        }

        Events.on(StateChangeEvent.class, e -> {
            if(e.to == GameState.State.menu && !loadingSpaceWorld){
                inSpaceScene = false;
                activeShip = null;
            }
        });

        Events.on(ClientLoadEvent.class, e -> installHud());

        Events.run(Trigger.update, SpacecraftSpaceSceneSystem::updateScene);
        Events.run(Trigger.draw, SpacecraftSpaceSceneSystem::drawScene);
    }

    public static boolean isInSpaceScene(){
        return inSpaceScene && Vars.state != null && Vars.state.isGame();
    }

    public static @Nullable SpacecraftInstance getActiveShip(){
        return activeShip;
    }

    /** Enters (or switches ship inside) the real interactive deep-space map scene. */
    public static void enterSpaceScene(@Nullable SpacecraftInstance requested){
        if(Vars.headless || Vars.ui == null || !SpacecraftFleetSystem.isCampaignActive()) return;
        Seq<SpacecraftInstance> fleet = SpacecraftFleetSystem.getFleet();
        if(fleet.isEmpty()){
            SpacecraftFleetDialog.show();
            return;
        }

        SpacecraftInstance target = resolveTargetShip(fleet, requested);
        if(target == null) return;

        // Capture safe return context only when transitioning from a real planet/custom map
        if(!inSpaceScene && Vars.state != null && Vars.state.isGame()){
            if(Vars.state.isCampaign() && Vars.state.getSector() != null){
                returnSector = Vars.state.getSector();
                returnSaveSlot = null;
                if(Vars.control != null && Vars.control.saves != null){
                    if(Vars.control.saves.getCurrent() != null && !Vars.state.gameOver){
                        try{
                            Vars.control.saves.getCurrent().save();
                        }catch(Throwable t){
                            Log.err("Failed to save campaign sector before entering Space Scene", t);
                        }
                    }
                    Vars.control.saves.resetSave();
                }
            }else{
                returnSector = null;
                if(Vars.control != null && Vars.control.saves != null){
                    returnSaveSlot = Vars.control.saves.getCurrent();
                    if(Vars.saveDirectory != null){
                        returnSnapshotFile = Vars.saveDirectory.child("galaxy-space-return." + Vars.saveExtension);
                        try{
                            SaveIO.save(returnSnapshotFile);
                        }catch(Throwable t){
                            Log.err("Failed to snapshot custom map before entering Space Scene", t);
                        }
                    }
                    Vars.control.saves.resetSave();
                }
            }
        }

        loadSpaceWorld(target);
    }

    /** Exits the deep-space map and restores the player's previous sector or custom map cleanly. */
    public static void exitSpaceScene(){
        if(!inSpaceScene || Vars.headless) return;
        inSpaceScene = false;
        activeShip = null;

        if(returnSector != null && Vars.control != null){
            Sector sec = returnSector;
            returnSector = null;
            Vars.control.playSector(sec);
            return;
        }

        if(returnSnapshotFile != null && returnSnapshotFile.exists() && Vars.ui != null){
            final Fi snap = returnSnapshotFile;
            final Saves.SaveSlot prevSlot = returnSaveSlot;
            returnSnapshotFile = null;
            returnSaveSlot = null;
            Vars.ui.loadAnd(() -> {
                WorldReloader reloader = new WorldReloader();
                try{
                    reloader.begin();
                    SaveIO.load(snap);
                    if(Vars.control != null && Vars.control.saves != null){
                        if(prevSlot != null){
                            Vars.control.saves.getSaveSlots();
                        }else{
                            Vars.control.saves.resetSave();
                        }
                    }
                    reloader.end();
                    Vars.state.set(GameState.State.playing);
                }catch(Throwable t){
                    Log.err("Failed to restore return snapshot from Space Scene", t);
                    reloader.end();
                    if(Vars.ui != null) Vars.ui.showErrorMessage("@save.corrupted");
                }finally{
                    try{
                        snap.delete();
                    }catch(Throwable ignored){}
                }
            });
            return;
        }

        if(Vars.ui != null && Vars.ui.paused != null){
            Vars.ui.paused.runExitSave();
        }
    }

    /** Builds unlit vacuum rules with real 3D PlanetRenderer skybox + planet background callback. */
    public static Rules createSpaceSceneRules(){
        Rules rules = new Rules();
        rules.canGameOver = false;
        rules.waves = false;
        rules.attackMode = false;
        rules.lighting = false;
        rules.fog = false;
        rules.borderDarkness = false;
        rules.placeRangeCheck = false;
        rules.hideSpawns = true;
        rules.sector = null;
        rules.planet = GalaxyPlanets.moon != null ? GalaxyPlanets.moon : Planets.serpulo;
        rules.defaultTeam = Team.sharded;
        rules.weather.clear();
        rules.planetBackground = null;
        rules.customBackgroundCallback = null;
        return rules;
    }

    /** Populates a space grid with transparent Blocks.empty and places every spacecraft module entity at (ox, oy). */
    public static void populateSpaceTiles(Tiles tiles, @Nullable SpacecraftBlueprint bp, int ox, int oy){
        for(int x = 0; x < tiles.width; x++){
            for(int y = 0; y < tiles.height; y++){
                tiles.set(x, y, new Tile(x, y, Blocks.empty, Blocks.air, Blocks.air));
            }
        }
        if(bp != null){
            SpacecraftFleetSystem.placeShipModulesOnWorld(bp, ox, oy, Team.sharded);
        }
    }

    public static void runSpaceWorldLoad(SpacecraftInstance ship, Runnable loader){
        loadingSpaceWorld = true;
        try{
            loader.run();
            activeShip = ship;
            inSpaceScene = true;
        }finally{
            loadingSpaceWorld = false;
        }
    }

    private static void loadSpaceWorld(SpacecraftInstance ship){
        SpacecraftBlueprint bp = ship.design;
        int w = bp != null ? Math.max(1, bp.width) : 3;
        int h = bp != null ? Math.max(1, bp.height) : 3;
        int ox = Math.max(4, (SPACE_MAP_SIZE - w) / 2);
        int oy = Math.max(4, (SPACE_MAP_SIZE - h) / 2);

        float nextCenterX = (ox + (w - 1) * 0.5f) * Vars.tilesize;
        float nextCenterY = (oy + (h - 1) * 0.5f) * Vars.tilesize;

        Vars.ui.loadAnd(() -> runSpaceWorldLoad(ship, () -> {
            for(int i = 0; i < SPARK_POOL; i++){
                sparkLife[i] = 0f;
            }
            shipOriginX = ox;
            shipOriginY = oy;
            shipCenterWorldX = nextCenterX;
            shipCenterWorldY = nextCenterY;

            WorldReloader reloader = new WorldReloader();
            reloader.begin();
            Vars.logic.reset();

            activeShip = ship;
            Vars.state.rules = createSpaceSceneRules();

            Vars.world.loadGenerator(SPACE_MAP_SIZE, SPACE_MAP_SIZE, tiles -> populateSpaceTiles(tiles, bp, ox, oy));

            Vars.state.map = new Map(StringMap.of("name", tr("galaxy.space.view.title", "Deep Space") + " - " + ship.name));
            Events.fire(new RulesLoadEvent(Vars.state.rules));
            Vars.logic.play();

            // Pure observer mode: no player core, no player unit
            if(Vars.player != null){
                Vars.player.clearUnit();
            }
            if(Vars.renderer != null){
                Vars.renderer.setScale(Scl.scl(4f));
            }
            if(Core.camera != null){
                Core.camera.position.set(shipCenterWorldX, shipCenterWorldY);
            }

            inSpaceScene = true;
            reloader.end();
            Vars.state.set(GameState.State.playing);

            Core.app.post(() -> {
                if(Vars.renderer != null && Vars.renderer.minimap != null){
                    Vars.renderer.minimap.updateAll();
                }
                if(Core.camera != null){
                    Core.camera.position.set(shipCenterWorldX, shipCenterWorldY);
                }
            });
        }));
    }

    private static void updateScene(){
        if(!isInSpaceScene()) return;

        // Keep no player unit present
        if(Vars.player != null && !Vars.player.dead()){
            Vars.player.clearUnit();
        }

        // Keep active ship valid
        Seq<SpacecraftInstance> fleet = SpacecraftFleetSystem.getFleet();
        if(activeShip == null || !fleet.contains(activeShip, true)){
            if(fleet.isEmpty()){
                exitSpaceScene();
                return;
            }
            activeShip = fleet.first();
        }

        if(Vars.state.isPaused()) return;
        float dt = Time.delta / 60f;
        sceneTime += dt;

        // Scroll parallax star-streaks downward (-Y)
        float speedNorm = SpacecraftSpaceViewDialog.computeFlightSpeedKms(activeShip) / 20f;
        for(int i = 0; i < STAR_COUNT; i++){
            float mult = starLayer[i] == 2f ? 0.42f : (starLayer[i] == 1f ? 0.16f : 0.05f);
            starOffY[i] -= speedNorm * mult * dt;
            if(starOffY[i] < 0f) starOffY[i] += 1f;
        }

        // Advance lightweight pooled micro-sparks (no giant explosion spam!)
        for(int i = 0; i < SPARK_POOL; i++){
            if(sparkLife[i] <= 0f) continue;
            sparkLife[i] -= dt;
            sparkX[i] += sparkVx[i] * dt;
            sparkY[i] += sparkVy[i] * dt;
        }

        if(activeShip.design != null && activeShip.status != SpacecraftInstance.Status.STRANDED){
            float rate = activeShip.status == SpacecraftInstance.Status.ORBITING
                ? 5f
                : (activeShip.progress() > 0.80f ? 22f : 42f);
            sparkAccum += rate * dt;
            while(sparkAccum >= 1f){
                sparkAccum -= 1f;
                spawnNozzleMicroSpark(activeShip);
            }
        }
    }

    private static void spawnNozzleMicroSpark(SpacecraftInstance ship){
        SpacecraftBlueprint bp = ship.design;
        if(bp == null || bp.tiles.isEmpty() || Vars.content == null) return;

        SpacecraftTileData picked = null;
        Block pickedBlk = null;
        int seen = 0;
        boolean orbiting = ship.status == SpacecraftInstance.Status.ORBITING;
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
            if(orbiting && tb.thrusterType != SpacecraftThrusterBlock.ThrusterType.RCS) continue;
            seen++;
            if(Mathf.random(seen) < 1f){
                picked = td;
                pickedBlk = blk;
            }
        }
        if(picked == null || !(pickedBlk instanceof SpacecraftThrusterBlock tb)) return;

        int idx = sparkCursor;
        sparkCursor = (sparkCursor + 1) % SPARK_POOL;
        float wx = (shipOriginX + picked.dx + pickedBlk.sizeOffset + (pickedBlk.size - 1) * 0.5f) * Vars.tilesize;
        float wy = (shipOriginY + picked.dy + pickedBlk.sizeOffset - 0.55f) * Vars.tilesize;

        boolean rcs = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS;
        sparkX[idx] = wx + Mathf.range(rcs ? 1.8f : 4.2f);
        sparkY[idx] = wy;
        sparkVx[idx] = Mathf.range(rcs ? 14f : 22f);
        sparkVy[idx] = rcs ? -Mathf.random(45f, 80f) : -Mathf.random(95f, 155f);
        sparkMaxLife[idx] = rcs ? 0.30f : 0.48f;
        sparkLife[idx] = sparkMaxLife[idx];

        if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
            sparkCol[idx].set(Color.valueOf("9be7ff"));
        }else if(rcs){
            sparkCol[idx].set(Color.white);
        }else{
            sparkCol[idx].set(Pal.lightPyraFlame);
        }
    }

    private static void drawScene(){
        if(!isInSpaceScene() || activeShip == null || Core.camera == null) return;

        float zPrev = Draw.z();

        float camX = Core.camera.position.x;
        float camY = Core.camera.position.y;
        float vw = Core.camera.width;
        float vh = Core.camera.height;

        // 0. Pure 2D deep-space vacuum fill ABOVE BlockRenderer.drawShadows (Layer.block - 1)
        //    so zooming out past map boundaries never exposes black out-of-bounds areas.
        Draw.z(Layer.block - 0.5f);
        Draw.color(VACUUM_BG);
        Fill.rect(camX, camY, vw * 1.10f, vh * 1.10f);

        // 1. 3-layer 2D parallax starfield across full camera viewport
        Draw.z(Layer.block - 0.4f);
        float speedKms = SpacecraftSpaceViewDialog.computeFlightSpeedKms(activeShip);

        for(int i = 0; i < STAR_COUNT; i++){
            float sx = camX - vw * 0.5f + starOffX[i] * vw;
            float sy = camY - vh * 0.5f + starOffY[i] * vh;
            if(starLayer[i] == 2f && speedKms > 6f){
                float len = Math.min(28f, speedKms * 0.45f);
                Draw.color(starColor[i], starAlpha[i] * 0.72f);
                Lines.stroke(1.1f);
                Lines.line(sx, sy, sx, sy - len);
            }else{
                float alphaMult = starLayer[i] == 0f ? 0.45f : 0.75f;
                Draw.color(starColor[i], starAlpha[i] * alphaMult);
                Fill.circle(sx, sy, starSize[i]);
            }
        }

        // 2. Pooled exhaust micro-sparks behind thruster plumes
        Draw.z(Layer.flyingUnit + 1.5f);
        Draw.blend(Blending.additive);
        for(int i = 0; i < SPARK_POOL; i++){
            if(sparkLife[i] <= 0f) continue;
            float frac = Mathf.clamp(sparkLife[i] / Math.max(0.01f, sparkMaxLife[i]));
            Draw.color(sparkCol[i], frac * 0.85f);
            Fill.circle(sparkX[i], sparkY[i], 0.8f + frac * 1.4f);
        }

        // 3. Sleek multi-layer thruster exhaust flame cones + Mach diamonds strictly below nozzle edges
        if(activeShip.design != null && activeShip.status != SpacecraftInstance.Status.STRANDED){
            float p = activeShip.progress();
            boolean mainBurn = (activeShip.status == SpacecraftInstance.Status.IN_TRANSIT || activeShip.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p <= 0.80f;
            boolean brakeBurn = (activeShip.status == SpacecraftInstance.Status.IN_TRANSIT || activeShip.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p > 0.80f;

            Draw.z(Layer.flyingUnit + 2f);
            int maxDy = Integer.MIN_VALUE;
            for(SpacecraftTileData td : activeShip.design.tiles){
                if(td.dy > maxDy) maxDy = td.dy;
            }
            float shipMidX = shipOriginX + (activeShip.design.width - 1) * 0.5f;

            for(SpacecraftTileData td : activeShip.design.tiles){
                Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                if(blk == null) continue;

                // Retrograde braking jets (+Y) fire forward from top-edge modules and RCS nozzles during final approach
                if(brakeBurn && (td.dy == maxDy || (blk instanceof SpacecraftThrusterBlock tb && tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS))){
                    float rx = (shipOriginX + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                    float ry = (shipOriginY + td.dy + blk.sizeOffset + blk.size - 0.5f) * Vars.tilesize + 1.5f;
                    float rLen = 15f + Mathf.sin(sceneTime * 24f + td.dx * 1.7f) * 3.5f;
                    float splay = Math.signum((shipOriginX + td.dx) - shipMidX) * 5.5f;
                    Fill.light(rx, ry + 2f, 8, 6.5f, Tmp.c1.set(Color.valueOf("7de2ff")).a(0.42f), Color.clear);
                    Draw.color(Color.valueOf("66d4ff"), 0.72f);
                    Fill.tri(rx - 2.6f, ry, rx + 2.6f, ry, rx + splay, ry + rLen);
                    Draw.color(Color.white, 0.90f);
                    Fill.tri(rx - 1.2f, ry, rx + 1.2f, ry, rx + splay * 0.65f, ry + rLen * 0.62f);
                }

                if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
                boolean rcs = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.RCS;
                if(activeShip.status == SpacecraftInstance.Status.ORBITING && !rcs) continue;
                if(!mainBurn && !brakeBurn && !rcs) continue;

                float wx = (shipOriginX + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                float wy = (shipOriginY + td.dy + blk.sizeOffset - 0.5f) * Vars.tilesize - 1.5f;

                float len;
                if(rcs){
                    len = 7f + 4f * Mathf.sin(sceneTime * 11f + td.dx);
                }else{
                    float baseLen = mainBurn ? 38f : 18f;
                    len = baseLen + Mathf.sin(sceneTime * 28f + td.dx) * 6f;
                }
                float hw = rcs ? 2.4f : 5.6f;

                Color outer = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC
                    ? Color.valueOf("5ec8ff")
                    : (rcs ? Color.lightGray : Color.valueOf("ff7b36"));
                Color mid = tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC
                    ? Color.valueOf("a6ecff")
                    : (rcs ? Color.white : Pal.lightPyraFlame);

                // Soft nozzle glow right at exit
                Fill.light(wx, wy - 3f, 8, hw * 2.2f, Tmp.c1.set(outer).a(0.45f), Color.clear);

                // Outer envelope
                Draw.color(outer, 0.70f);
                Fill.tri(wx - hw, wy, wx + hw, wy, wx, wy - len);

                // Mid body cone
                Draw.color(mid, 0.85f);
                Fill.tri(wx - hw * 0.65f, wy, wx + hw * 0.65f, wy, wx, wy - len * 0.76f);

                // Crisp white inner shock core
                Draw.color(Color.white, 0.92f);
                Fill.tri(wx - hw * 0.34f, wy, wx + hw * 0.34f, wy, wx, wy - len * 0.48f);

                // Subtle Mach shock diamonds along main engine plume
                if(!rcs && len > 20f){
                    for(int m = 1; m <= 3; m++){
                        float dy = len * (0.20f * m);
                        float dw = hw * (0.36f - m * 0.06f);
                        float dh = dw * 1.4f;
                        Draw.color(Color.white, 0.75f - m * 0.15f);
                        Fill.quad(wx, wy - dy + dh, wx + dw, wy - dy, wx, wy - dy - dh, wx - dw, wy - dy);
                    }
                }
            }
        }
        Draw.blend();

        // 4. Expanding crimson SOS distress pulse when stranded
        if(activeShip.status == SpacecraftInstance.Status.STRANDED){
            Draw.z(Layer.effect);
            float phase = (sceneTime * 0.55f) % 1f;
            Lines.stroke(2f);
            Draw.color(Pal.remove, 1f - phase);
            Lines.circle(shipCenterWorldX, shipCenterWorldY, 12f + phase * 90f);
            float phase2 = (phase + 0.5f) % 1f;
            Draw.color(Pal.remove, (1f - phase2) * 0.75f);
            Lines.circle(shipCenterWorldX, shipCenterWorldY, 12f + phase2 * 90f);
        }

        Draw.color();
        Draw.z(zPrev);
    }

    private static void installHud(){
        if(Vars.headless || Vars.ui == null || Vars.ui.hudGroup == null) return;

        Table bar = new Table(Tex.pane);
        bar.margin(8f, 12f, 8f, 12f);
        bar.left();

        bar.table(top -> {
            top.left();
            Label titleLbl = top.label(() -> activeShip == null ? "" : "[accent]" + activeShip.name + "[]  [lightgray](" + activeShip.id + ")  " + phaseLabel(activeShip))
                .left().minWidth(0f).growX().get();
            titleLbl.setEllipsis(true);

            top.table(nav -> {
                nav.right().defaults().height(34f).padLeft(5f);
                nav.button("<", Styles.cleart, () -> cycleShip(-1)).width(32f)
                    .visible(() -> SpacecraftFleetSystem.getFleet().size > 1);
                nav.button(">", Styles.cleart, () -> cycleShip(1)).width(32f)
                    .visible(() -> SpacecraftFleetSystem.getFleet().size > 1);
                nav.button(tr("galaxy.space.view.center", "Center"), Icon.zoom, () -> {
                    if(Core.camera != null) Core.camera.position.set(shipCenterWorldX, shipCenterWorldY);
                }).width(108f);
                nav.button(tr("galaxy.space.view.return", "Return"), Icon.leftOpen, SpacecraftSpaceSceneSystem::exitSpaceScene)
                    .width(126f);
            }).right().padLeft(8f);
        }).growX().row();

        bar.add(new Bar(
            () -> {
                if(activeShip == null) return "";
                String orig = planetDisplayName(resolveOriginPlanetName(activeShip));
                String dest = planetDisplayName(activeShip.destPlanetName);
                if(activeShip.status == SpacecraftInstance.Status.ORBITING){
                    return orig + " -> " + dest + " · " + tr("galaxy.space.status.orbiting", "ORBITING")
                        + " · " + Strings.autoFixed(SpacecraftSpaceViewDialog.computeFlightSpeedKms(activeShip), 1) + " km/s";
                }
                if(activeShip.status == SpacecraftInstance.Status.STRANDED){
                    return orig + " -> " + dest + " · " + tr("galaxy.space.status.stranded", "STRANDED SOS")
                        + " · " + Math.round(activeShip.progress() * 100f) + "%";
                }
                return orig + " -> " + dest + " · " + Math.round(activeShip.progress() * 100f) + "% · "
                    + SpacecraftSpaceViewDialog.formatDuration(activeShip.remainingSec()) + " · "
                    + Strings.autoFixed(SpacecraftSpaceViewDialog.computeFlightSpeedKms(activeShip), 1) + " km/s";
            },
            () -> {
                if(activeShip == null) return Pal.accent;
                return switch(activeShip.status){
                    case ORBITING -> Pal.heal;
                    case STRANDED -> Pal.remove;
                    case RESCUE_IN_TRANSIT -> Color.sky;
                    case IN_TRANSIT -> Pal.accent;
                };
            },
            () -> activeShip != null ? activeShip.progress() : 0f
        )).height(20f).growX().padTop(6f).row();

        bar.table(bot -> {
            bot.left();
            Label infoLbl = bot.label(() -> {
                if(activeShip == null || activeShip.design == null) return "";
                return "[lightgray]" + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + activeShip.design.totalCargoItems()
                    + "  [lightgray]| " + tr("galaxy.space.ui.fuel", "Fuel") + ": [white]" + Math.round(activeShip.design.totalFuelUnits)
                    + "  [lightgray]| " + tr("galaxy.space.view.controls-map", "WASD / Drag / Scroll · Hover module to inspect");
            }).left().minWidth(0f).growX().get();
            infoLbl.setEllipsis(true);

            bot.button(tr("galaxy.space.btn.travel-land", "Travel & Land"), Icon.planet, () -> {
                if(activeShip == null || activeShip.status != SpacecraftInstance.Status.ORBITING) return;
                Sector destSec = InterplanetaryLogisticsSystem.resolveSector(activeShip.destSectorKey);
                if(destSec != null){
                    inSpaceScene = false;
                    returnSector = null;
                    SpacecraftFleetSystem.colonizeSectorWithShip(activeShip, destSec);
                }
            }).height(34f).width(160f).padLeft(8f).visible(() -> activeShip != null
                && activeShip.status == SpacecraftInstance.Status.ORBITING
                && InterplanetaryLogisticsSystem.resolveSector(activeShip.destSectorKey) != null);
        }).growX().padTop(6f);

        // Dock cleanly at bottom-center so top-center toast notifications never overlap it
        Vars.ui.hudGroup.fill(container -> {
            container.bottom().visible(SpacecraftSpaceSceneSystem::isInSpaceScene);
            float w = Math.min(680f, Core.graphics.getWidth() / Scl.scl() - 32f);
            container.add(bar).width(w).padBottom(12f);
        });
    }

    private static void cycleShip(int delta){
        Seq<SpacecraftInstance> fleet = SpacecraftFleetSystem.getFleet();
        if(fleet.size <= 1 || activeShip == null) return;
        int idx = fleet.indexOf(activeShip, true);
        int nextIdx = (idx + delta + fleet.size) % fleet.size;
        loadSpaceWorld(fleet.get(nextIdx));
    }

    public static @Nullable SpacecraftInstance resolveTargetShip(Seq<SpacecraftInstance> fleet, @Nullable SpacecraftInstance requested){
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

    private static String phaseLabel(SpacecraftInstance ship){
        return switch(ship.status){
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

    private static Color planetColor(String planetName, Color fallback){
        Planet p = (planetName != null && Vars.content != null) ? Vars.content.planet(planetName) : null;
        return p != null && p.iconColor != null ? p.iconColor : fallback;
    }

    private static String tr(String key, String fallback){
        return Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback;
    }
}
