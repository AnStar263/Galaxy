package galaxy.spacecraft.system;

import arc.*;
import arc.audio.*;
import arc.files.*;
import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.ui.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.ai.types.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.input.*;
import mindustry.io.*;
import mindustry.maps.*;
import mindustry.net.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;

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
    private static final int BEAM_POOL = 16;
    private static final Color VACUUM_BG = Color.valueOf("04060d");
    private static final Color[] CHEM_PLUME_COLORS = {
        Color.valueOf("ec745855"), Color.valueOf("ec7458aa"), Color.valueOf("ff9c5a"), Color.white
    };
    private static final Color[] PSIONIC_PLUME_COLORS = {
        Color.valueOf("4db8ff55"), Color.valueOf("66d4ffaa"), Color.valueOf("b3ecff"), Color.white
    };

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

    // Live Deep-Space Ambush combat state & additive PDC laser beam pool
    private static boolean ambushWaveSpawned = false;
    private static final Seq<Unit> activeRaiders = new Seq<>();
    private static float pdcAutoCooldown = 0f;
    private static float pdcManualCooldown = 0f;
    private static final float[] beamX1 = new float[BEAM_POOL];
    private static final float[] beamY1 = new float[BEAM_POOL];
    private static final float[] beamX2 = new float[BEAM_POOL];
    private static final float[] beamY2 = new float[BEAM_POOL];
    private static final float[] beamLife = new float[BEAM_POOL];
    private static final float[] beamMaxLife = new float[BEAM_POOL];
    private static final Color[] beamCol = new Color[BEAM_POOL];
    private static int beamCursor = 0;

    // Dedicated Core.audio-backed thruster loops (immune to SoundControl.ambientThread overwrites)
    private static final EngineSoundChannel chemLoop = new EngineSoundChannel(() -> Sounds.loopThruster);
    private static final EngineSoundChannel chemRumbleLoop = new EngineSoundChannel(() -> Sounds.loopCombustion);
    private static final EngineSoundChannel psionicLoop = new EngineSoundChannel(() -> Sounds.loopFlux);

    // Cached interior deck floor mask drawn above space vacuum fill (Layer.block - 0.25f)
    private static @Nullable boolean[][] activeDeckMask = null;

    // HUD throttle slider sync state
    private static @Nullable Slider throttleSlider = null;
    private static boolean syncingSlider = false;
    private static final ObjectFloatMap<SpacecraftTileData> lastSyncedFuel = new ObjectFloatMap<>();

    /** Computes engine audio volume multiplier in [0.10, 1.0] from camera zoom scale (farthest zoom-out = quietest). */
    public static float computeZoomVolumeFactor(float curScale, float minScale, float maxScale){
        if(maxScale <= minScale + 0.001f || minScale <= 0.001f || curScale <= 0.001f) return 1f;
        float frac = Mathf.clamp((float)(Math.log(curScale / minScale) / Math.log(maxScale / minScale)), 0f, 1f);
        return Mathf.lerp(0.10f, 1.0f, frac * frac * 0.45f + frac * 0.55f);
    }

    private static float currentZoomVolumeFactor(){
        if(Vars.renderer == null) return 1f;
        return computeZoomVolumeFactor(Vars.renderer.getDisplayScale(), Vars.renderer.minScale(), Vars.renderer.maxScale());
    }

    private static class EngineSoundChannel{
        final Prov<Sound> soundProv;
        int id = -1;
        float curVol = 0f;

        EngineSoundChannel(Prov<Sound> soundProv){
            this.soundProv = soundProv;
        }

        void update(float x, float y, boolean active, float targetVol, float targetPitch){
            Sound sound = soundProv != null ? soundProv.get() : null;
            if(Vars.headless || Core.audio == null || sound == null || sound == Sounds.none) return;
            float baseSfx = Core.audio.sfxVolume;
            float falloff = sound.calcFalloff(x, y);
            if(Core.camera != null && Mathf.within(x, y, Core.camera.position.x, Core.camera.position.y, 600f)){
                falloff = Math.max(0.35f, falloff);
            }
            float zoomVol = currentZoomVolumeFactor();
            float desired = active ? Mathf.clamp(targetVol * falloff * zoomVol * baseSfx, 0f, 1f) : 0f;
            float speed = active ? 0.14f : 0.18f;
            curVol = Mathf.lerpDelta(curVol, desired, speed);

            float pan = sound.calcPan(x, y);
            float pitch = Mathf.clamp(targetPitch, 0.5f, 2.0f);

            if(curVol > 0.003f){
                if(id <= 0 || !Core.audio.isPlaying(id)){
                    id = sound.loop(curVol, pitch, pan);
                    if(id > 0){
                        Core.audio.protect(id, true);
                    }
                }else{
                    Core.audio.set(id, pan, curVol);
                    Core.audio.setPitch(id, pitch);
                }
            }else if(id >= 0){
                stop();
            }
        }

        void stop(){
            if(id >= 0 && Core.audio != null){
                try{
                    Core.audio.protect(id, false);
                    Core.audio.stop(id);
                }catch(Throwable ignored){}
            }
            id = -1;
            curVol = 0f;
        }
    }

    public static void stopEngineAudio(){
        chemLoop.stop();
        chemRumbleLoop.stop();
        psionicLoop.stop();
    }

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
        for(int i = 0; i < BEAM_POOL; i++){
            beamCol[i] = new Color(Color.white);
        }

        Events.on(StateChangeEvent.class, e -> {
            if(e.to == GameState.State.menu && !loadingSpaceWorld){
                stopEngineAudio();
                inSpaceScene = false;
                activeShip = null;
                ambushWaveSpawned = false;
                activeRaiders.clear();
                activeDeckMask = null;
                lastSyncedFuel.clear();
            }
        });
        Events.on(ResetEvent.class, e -> {
            stopEngineAudio();
            activeDeckMask = null;
            lastSyncedFuel.clear();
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
        stopEngineAudio();
        despawnRaiders();
        inSpaceScene = false;
        activeShip = null;
        activeDeckMask = null;
        lastSyncedFuel.clear();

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
        rules.solarMultiplier = 1.5f;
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

    /**
     * Computes which local tiles in [0..w-1, 0..h-1] should receive metallic deck flooring
     * inside the Space Scene: fills all enclosed interior holes (making multiply-connected hulls
     * simply connected) and backs strictly interior non-thruster tiles, while keeping outer edges,
     * open exterior notches, and thrusters on Blocks.empty so zero floor bleeds outside the hull.
     */
    public static @Nullable boolean[][] computeEnclosedDeckMask(@Nullable SpacecraftBlueprint bp){
        if(bp == null || bp.width <= 0 || bp.height <= 0 || bp.tiles.isEmpty()) return null;
        int w = bp.width;
        int h = bp.height;
        boolean[][] occupied = new boolean[w][h];
        boolean[][] thruster = new boolean[w][h];

        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            int size = blk != null ? blk.size : 1;
            int off = blk != null ? blk.sizeOffset : 0;
            boolean isThr = blk instanceof SpacecraftThrusterBlock;
            int x0 = Math.max(0, td.dx + off);
            int y0 = Math.max(0, td.dy + off);
            int x1 = Math.min(w - 1, td.dx + off + size - 1);
            int y1 = Math.min(h - 1, td.dy + off + size - 1);
            for(int tx = x0; tx <= x1; tx++){
                for(int ty = y0; ty <= y1; ty++){
                    occupied[tx][ty] = true;
                    if(isThr) thruster[tx][ty] = true;
                }
            }
        }

        int pw = w + 2;
        int ph = h + 2;
        boolean[][] outside = new boolean[pw][ph];
        IntQueue q = new IntQueue();
        outside[0][0] = true;
        q.addLast(0);
        int[] dx4 = {1, -1, 0, 0};
        int[] dy4 = {0, 0, 1, -1};
        while(!q.isEmpty()){
            int packed = q.removeFirst();
            int cx = packed % pw;
            int cy = packed / pw;
            for(int k = 0; k < 4; k++){
                int nx = cx + dx4[k];
                int ny = cy + dy4[k];
                if(nx < 0 || ny < 0 || nx >= pw || ny >= ph || outside[nx][ny]) continue;
                boolean isRim = nx == 0 || ny == 0 || nx == pw - 1 || ny == ph - 1;
                if(isRim || !occupied[nx - 1][ny - 1]){
                    outside[nx][ny] = true;
                    q.addLast(ny * pw + nx);
                }
            }
        }

        boolean[][] deck = new boolean[w][h];
        for(int tx = 0; tx < w; tx++){
            for(int ty = 0; ty < h; ty++){
                if(!occupied[tx][ty] && !outside[tx + 1][ty + 1]){
                    // Enclosed interior cavity -> fill with deck floor so hull is simply connected
                    deck[tx][ty] = true;
                }else if(occupied[tx][ty] && !thruster[tx][ty]){
                    // Strictly interior non-thruster block -> back chamfered corners with deck floor
                    boolean nOk = (ty + 1 < h) && (occupied[tx][ty + 1] || !outside[tx + 1][ty + 2]);
                    boolean sOk = (ty - 1 >= 0) && (occupied[tx][ty - 1] || !outside[tx + 1][ty]);
                    boolean eOk = (tx + 1 < w) && (occupied[tx + 1][ty] || !outside[tx + 2][ty + 1]);
                    boolean wOk = (tx - 1 >= 0) && (occupied[tx - 1][ty] || !outside[tx][ty + 1]);
                    if(nOk && sOk && eOk && wOk){
                        deck[tx][ty] = true;
                    }
                }
            }
        }
        return deck;
    }

    /** Populates a space grid with transparent Blocks.empty, fills interior holes with metallic deck, and places every spacecraft module entity at (ox, oy). */
    public static void populateSpaceTiles(Tiles tiles, @Nullable SpacecraftBlueprint bp, int ox, int oy){
        for(int x = 0; x < tiles.width; x++){
            for(int y = 0; y < tiles.height; y++){
                tiles.set(x, y, new Tile(x, y, Blocks.empty, Blocks.air, Blocks.air));
            }
        }
        if(bp != null){
            boolean[][] deck = computeEnclosedDeckMask(bp);
            Block deckFloor = Blocks.metalFloor != null ? Blocks.metalFloor : Blocks.darkPanel3;
            if(deck != null && deckFloor != null){
                for(int tx = 0; tx < bp.width; tx++){
                    for(int ty = 0; ty < bp.height; ty++){
                        if(!deck[tx][ty]) continue;
                        int wx = ox + tx;
                        int wy = oy + ty;
                        if(wx >= 0 && wy >= 0 && wx < tiles.width && wy < tiles.height){
                            tiles.set(wx, wy, new Tile(wx, wy, deckFloor, Blocks.air, Blocks.air));
                        }
                    }
                }
            }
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
            ambushWaveSpawned = false;
            activeRaiders.clear();
            activeDeckMask = computeEnclosedDeckMask(bp);
            lastSyncedFuel.clear();
            pdcAutoCooldown = 0f;
            pdcManualCooldown = 0f;
            for(int i = 0; i < SPARK_POOL; i++){
                sparkLife[i] = 0f;
            }
            for(int i = 0; i < BEAM_POOL; i++){
                beamLife[i] = 0f;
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
        if(!isInSpaceScene()){
            stopEngineAudio();
            return;
        }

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

        if(Vars.state.isPaused()){
            stopEngineAudio();
            return;
        }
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

        float throttle = activeShip.effectiveThrottle();
        if(activeShip.design != null && activeShip.status != SpacecraftInstance.Status.STRANDED
            && activeShip.status != SpacecraftInstance.Status.ORBITING){
            float rate = (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK
                ? 48f
                : (activeShip.progress() > 0.80f ? 22f : 42f)) * throttle;
            if(rate > 0.05f){
                sparkAccum += rate * dt;
                while(sparkAccum >= 1f){
                    sparkAccum -= 1f;
                    spawnNozzleMicroSpark(activeShip);
                }
            }
        }

        updateEngineAudio(activeShip);

        for(int i = 0; i < BEAM_POOL; i++){
            if(beamLife[i] > 0f) beamLife[i] -= dt;
        }

        // Live deep-space multi-wave ambush assaulting the Command Core + weak emergency PDC backup
        if(activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK){
            for(int i = activeRaiders.size - 1; i >= 0; i--){
                Unit u = activeRaiders.get(i);
                if(u == null || u.dead || !u.isAdded()){
                    activeRaiders.remove(i);
                }
            }

            if(activeShip.ambushWavesSpawned < activeShip.ambushTotalWaves){
                activeShip.ambushNextWaveSec -= dt;
                if(activeShip.ambushWavesSpawned > 0 && activeRaiders.isEmpty() && activeShip.ambushNextWaveSec > 2.5f){
                    activeShip.ambushNextWaveSec = 2.5f;
                }
                if(activeShip.ambushNextWaveSec <= 0f){
                    activeShip.ambushWavesSpawned++;
                    spawnAmbushWave(activeShip, activeShip.ambushWavesSpawned);
                    activeShip.ambushNextWaveSec = 11.5f;
                }
            }

            if(syncShipHealthFromWorld(activeShip)){
                despawnRaiders();
                SpacecraftFleetSystem.destroyShipInAmbush(activeShip);
                exitSpaceScene();
                return;
            }
            if(activeShip.ambushWavesSpawned >= activeShip.ambushTotalWaves && activeRaiders.isEmpty()){
                ambushWaveSpawned = false;
                SpacecraftFleetSystem.resolveAmbushSurvived(activeShip);
                return;
            }

            int tier = activeShip.design != null ? Math.max(1, activeShip.design.commandTier) : 1;
            pdcAutoCooldown -= dt;
            if(pdcAutoCooldown <= 0f && !activeRaiders.isEmpty()){
                if(fireCommandPdcAuto(activeShip, tier)){
                    pdcAutoCooldown = Math.max(0.85f, 1.35f - (tier - 1) * 0.22f);
                }else{
                    pdcAutoCooldown = 0.25f;
                }
            }

            pdcManualCooldown -= dt;
            if(pdcManualCooldown <= 0f
                && Core.input != null
                && Core.input.keyTap(Binding.select)
                && (Core.scene == null || !Core.scene.hasMouse())){
                if(fireCommandPdcManual(activeShip, tier)){
                    pdcManualCooldown = 0.65f;
                }
            }
        }else if(ambushWaveSpawned || !activeRaiders.isEmpty()){
            despawnRaiders();
        }
    }

    /** Active space raider AI that flies directly toward the spacecraft Command Core and engages mounted defenses. */
    private static class SpaceRaiderAI extends FlyingAI{
        @Override
        public Teamc findMainTarget(float x, float y, float range, boolean air, boolean ground){
            Teamc core = targetFlag(x, y, BlockFlag.core, true);
            if(core != null && Mathf.within(x, y, core.getX(), core.getY(), range)){
                return core;
            }
            Teamc local = target(x, y, range, air, ground);
            if(local != null){
                return local;
            }
            if(core != null){
                return core;
            }
            if(Team.sharded != null && Team.sharded.data() != null){
                return Geometry.findClosest(x, y, Team.sharded.data().buildings);
            }
            return null;
        }
    }

    private static void spawnAmbushWave(SpacecraftInstance ship, int waveNum){
        ambushWaveSpawned = true;
        if(Vars.world == null) return;

        int tier = ship.design != null ? Math.max(1, ship.design.commandTier) : 1;
        float sev = Math.max(0.5f, ship.ambushSeverity);
        int count = Mathf.clamp(Math.round(2.5f + tier * 0.8f + sev * 1.1f + (waveNum - 1) * 0.5f), 3, 5);
        float maxCoord = SPACE_MAP_SIZE * Vars.tilesize - 16f;
        float waveAngleBase = (waveNum - 1) * 95f + Mathf.range(30f);

        for(int i = 0; i < count; i++){
            float ang = waveAngleBase + i * (360f / count) + Mathf.range(20f);
            float dist = Mathf.random(240f, 310f);
            float rx = Mathf.clamp(shipCenterWorldX + Angles.trnsx(ang, dist), 16f, maxCoord);
            float ry = Mathf.clamp(shipCenterWorldY + Angles.trnsy(ang, dist), 16f, maxCoord);

            UnitType ut;
            if(waveNum >= 3 && (sev >= 1.15f || tier >= 3) && i == 0){
                ut = UnitTypes.antumbra;
            }else if((sev >= 1.10f || tier >= 2 || waveNum >= 2) && i % 3 == 2){
                ut = UnitTypes.zenith;
            }else if(i % 2 == 1){
                ut = UnitTypes.horizon;
            }else{
                ut = UnitTypes.flare;
            }
            float hpMul = Mathf.clamp(0.85f * sev, 0.75f, 1.25f);
            Unit raider = ut.spawn(Team.crux, rx, ry, Angles.angle(rx, ry, shipCenterWorldX, shipCenterWorldY), u -> {
                u.health *= hpMul;
                u.maxHealth *= hpMul;
            });
            if(raider != null){
                raider.controller(new SpaceRaiderAI());
                activeRaiders.add(raider);
            }
        }
    }

    private static void despawnRaiders(){
        ambushWaveSpawned = false;
        for(Unit u : activeRaiders){
            if(u != null && !u.dead && u.isAdded()){
                Fx.spawn.at(u.x, u.y);
                u.remove();
            }
        }
        activeRaiders.clear();
    }

    /** Mirrors ship.design.tiles fuel liquids live onto the physical Space Scene tank buildings. */
    public static void syncFuelToWorld(@Nullable SpacecraftInstance ship){
        if(Vars.headless || !isInSpaceScene() || ship == null || ship != activeShip) return;
        if(ship.design == null || Vars.world == null || Vars.world.tiles == null) return;
        int ox = Math.round(shipOriginX);
        int oy = Math.round(shipOriginY);

        for(SpacecraftTileData td : ship.design.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(!SpacecraftAssembler.isLiquidStorageBlock(blk)) continue;
            boolean hasNonPropellant = false;
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid l = Vars.content.liquid(e.key);
                if(l != null && e.value > 0.001f && !OrbitalMechanics.isSupportedPropellant(l)){
                    hasNonPropellant = true;
                    break;
                }
            }
            if(hasNonPropellant) continue;
            Building b = Vars.world.build(ox + td.dx, oy + td.dy);
            if(b == null || b.dead || b.liquids == null) continue;
            if(td.liquids.isEmpty()){
                b.liquids.clear();
                lastSyncedFuel.put(td, 0f);
                continue;
            }
            for(Liquid l : Vars.content.liquids()){
                if(!td.liquids.containsKey(l.name) && b.liquids.get(l) > 0f){
                    b.liquids.set(l, 0f);
                }
            }
            for(ObjectFloatMap.Entry<String> e : td.liquids.entries()){
                Liquid liq = Vars.content.liquid(e.key);
                if(liq == null) continue;
                float target = e.value > 0.001f ? Math.min(blk.liquidCapacity, e.value) : 0f;
                float prevLogical = lastSyncedFuel.get(td, target);
                float burned = Math.max(0f, prevLogical - target);
                lastSyncedFuel.put(td, target);
                b.liquids.set(liq, target);
                if(burned > 0.0001f){
                    b.liquids.handleFlow(liq, burned);
                }
            }
        }
    }

    private static boolean syncShipHealthFromWorld(SpacecraftInstance ship){
        if(ship.design == null || Vars.world == null || Vars.world.tiles == null) return false;
        int ox = Math.round(shipOriginX);
        int oy = Math.round(shipOriginY);
        boolean changed = false;

        for(int i = ship.design.tiles.size - 1; i >= 0; i--){
            SpacecraftTileData td = ship.design.tiles.get(i);
            Tile t = Vars.world.tile(ox + td.dx, oy + td.dy);
            Building b = t != null ? t.build : null;
            if(b == null || b.dead || !b.isValid()){
                ship.design.tiles.remove(i);
                ship.ambushModulesLost++;
                changed = true;
            }else{
                float frac = Mathf.clamp(b.health / Math.max(1f, b.maxHealth), 0.05f, 1f);
                if(Math.abs(td.healthFrac - frac) > 0.005f){
                    td.healthFrac = frac;
                    changed = true;
                }
                if(b instanceof ItemTurret.ItemTurretBuild itb && b.block instanceof ItemTurret it){
                    td.items.clear();
                    for(Turret.AmmoEntry entry : itb.ammo){
                        if(entry instanceof ItemTurret.ItemEntry ie && ie.item != null && ie.amount > 0){
                            var bt = it.ammoTypes.get(ie.item);
                            float mult = bt != null && bt.ammoMultiplier > 0.01f ? bt.ammoMultiplier : 1f;
                            int itemsAmt = Math.max(1, Mathf.ceil(ie.amount / mult));
                            td.items.put(ie.item.name, td.items.get(ie.item.name, 0) + itemsAmt);
                        }
                    }
                }
                if(b.power != null && b.block.consPower != null && b.block.consPower.buffered){
                    td.powerStored = Mathf.clamp(b.power.status, 0f, 1f);
                }
            }
        }

        if(changed){
            galaxy.spacecraft.physics.OrbitalMechanics.computeBlueprintKinematics(ship.design, 0.1f, 0f);
            SpacecraftFleetSystem.markDirty();
        }

        for(SpacecraftTileData td : ship.design.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(blk instanceof SpacecraftCommandBlock){
                return false;
            }
        }
        return true;
    }

    private static @Nullable Building findCommandOriginBuilding(SpacecraftInstance ship){
        if(ship.design == null || Vars.world == null) return null;
        int ox = Math.round(shipOriginX);
        int oy = Math.round(shipOriginY);
        for(SpacecraftTileData td : ship.design.tiles){
            Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
            if(blk instanceof SpacecraftCommandBlock){
                Building b = Vars.world.build(ox + td.dx, oy + td.dy);
                if(b != null && !b.dead && b.isValid()) return b;
            }
        }
        return null;
    }

    private static boolean fireCommandPdcAuto(SpacecraftInstance ship, int tier){
        Building cmd = findCommandOriginBuilding(ship);
        float sx = cmd != null ? cmd.x : shipCenterWorldX;
        float sy = cmd != null ? cmd.y : shipCenterWorldY;

        Unit best = null;
        float bestDst2 = 240f * 240f;
        for(Unit u : activeRaiders){
            if(u == null || u.dead || !u.isAdded()) continue;
            float d2 = Mathf.dst2(sx, sy, u.x, u.y);
            if(d2 < bestDst2){
                bestDst2 = d2;
                best = u;
            }
        }
        if(best == null) return false;

        float dmg = 14f + tier * 6f;
        best.damage(dmg);
        Fx.hitLaser.at(best.x, best.y, Color.valueOf("7de2ff"));
        addBeam(sx, sy, best.x, best.y, 0.14f, Color.valueOf("7de2ff"));
        return true;
    }

    private static boolean fireCommandPdcManual(SpacecraftInstance ship, int tier){
        Vec2 mouse = Core.input.mouseWorld(Core.input.mouseX(), Core.input.mouseY());
        Unit picked = null;
        float bestDst2 = 44f * 44f;
        for(Unit u : activeRaiders){
            if(u == null || u.dead || !u.isAdded()) continue;
            float d2 = Mathf.dst2(mouse.x, mouse.y, u.x, u.y);
            if(d2 < bestDst2){
                bestDst2 = d2;
                picked = u;
            }
        }
        if(picked == null) return false;

        Building cmd = findCommandOriginBuilding(ship);
        float sx = cmd != null ? cmd.x : shipCenterWorldX;
        float sy = cmd != null ? cmd.y : shipCenterWorldY;
        float dmg = 25f + tier * 10f;
        picked.damage(dmg);
        Fx.hitLaser.at(picked.x, picked.y, Color.valueOf("ffd37f"));
        addBeam(sx, sy, picked.x, picked.y, 0.18f, Color.valueOf("ffd37f"));
        return true;
    }

    private static void addBeam(float x1, float y1, float x2, float y2, float dur, Color col){
        int idx = beamCursor;
        beamCursor = (beamCursor + 1) % BEAM_POOL;
        beamX1[idx] = x1;
        beamY1[idx] = y1;
        beamX2[idx] = x2;
        beamY2[idx] = y2;
        beamMaxLife[idx] = Math.max(0.02f, dur);
        beamLife[idx] = dur;
        beamCol[idx].set(col);
    }

    private static void spawnNozzleMicroSpark(SpacecraftInstance ship){
        SpacecraftBlueprint bp = ship.design;
        if(bp == null || bp.tiles.isEmpty() || Vars.content == null) return;
        if(ship.status == SpacecraftInstance.Status.ORBITING) return;

        SpacecraftTileData picked = null;
        Block pickedBlk = null;
        int seen = 0;
        for(SpacecraftTileData td : bp.tiles){
            Block blk = Vars.content.block(td.blockName);
            if(!(blk instanceof SpacecraftThrusterBlock)) continue;
            seen++;
            if(Mathf.random(seen) < 1f){
                picked = td;
                pickedBlk = blk;
            }
        }
        if(picked == null || !(pickedBlk instanceof SpacecraftThrusterBlock tb)) return;

        int idx = sparkCursor;
        sparkCursor = (sparkCursor + 1) % SPARK_POOL;
        int ndx = SpacecraftThrusterBlock.nozzleDirX(picked.rotation);
        int ndy = SpacecraftThrusterBlock.nozzleDirY(picked.rotation);
        int tx = -ndy;
        int ty = ndx;

        float cx = (shipOriginX + picked.dx + pickedBlk.sizeOffset + (pickedBlk.size - 1) * 0.5f) * Vars.tilesize;
        float cy = (shipOriginY + picked.dy + pickedBlk.sizeOffset + (pickedBlk.size - 1) * 0.5f) * Vars.tilesize;
        float nozzleDist = pickedBlk.size * Vars.tilesize * 0.5f + 0.4f;
        float spread = Mathf.range(4.2f);
        float fwd = Mathf.random(95f, 155f);
        float lat = Mathf.range(22f);

        sparkX[idx] = cx + ndx * nozzleDist + tx * spread;
        sparkY[idx] = cy + ndy * nozzleDist + ty * spread;
        sparkVx[idx] = ndx * fwd + tx * lat;
        sparkVy[idx] = ndy * fwd + ty * lat;
        sparkMaxLife[idx] = 0.48f;
        sparkLife[idx] = sparkMaxLife[idx];

        if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
            sparkCol[idx].set(Color.valueOf("7de2ff"));
        }else{
            sparkCol[idx].set(Color.valueOf("ff9c5a"));
        }
    }

    private static void updateEngineAudio(SpacecraftInstance ship){
        if(Vars.headless || ship == null || ship.design == null){
            stopEngineAudio();
            return;
        }
        if(ship.status == SpacecraftInstance.Status.STRANDED){
            stopEngineAudio();
            return;
        }

        boolean hasChem = false, hasPsionic = false;
        float sumX = 0f, sumY = 0f;
        int cnt = 0;
        if(Vars.content != null){
            for(SpacecraftTileData td : ship.design.tiles){
                Block blk = Vars.content.block(td.blockName);
                if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
                float wx = (shipOriginX + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                float wy = (shipOriginY + td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                sumX += wx;
                sumY += wy;
                cnt++;
                if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.CHEMICAL) hasChem = true;
                else if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC) hasPsionic = true;
            }
        }
        float ex = cnt > 0 ? sumX / cnt : shipCenterWorldX;
        float ey = cnt > 0 ? sumY / cnt : shipCenterWorldY;

        if(ship.status == SpacecraftInstance.Status.ORBITING){
            chemLoop.update(ex, ey, false, 0f, 1f);
            chemRumbleLoop.update(ex, ey, false, 0f, 1f);
            psionicLoop.update(ex, ey, false, 0f, 1f);
            return;
        }

        float throttle = ship.effectiveThrottle();
        if(throttle <= 0.005f){
            chemLoop.update(ex, ey, false, 0f, 1f);
            chemRumbleLoop.update(ex, ey, false, 0f, 1f);
            psionicLoop.update(ex, ey, false, 0f, 1f);
            return;
        }

        boolean braking = ship.status != SpacecraftInstance.Status.UNDER_ATTACK && ship.progress() > 0.80f;
        float phaseMul = braking ? 0.65f : 1.0f;

        chemLoop.update(ex, ey, hasChem, Mathf.lerp(0.22f, 0.85f, throttle) * phaseMul, Mathf.lerp(0.62f, 1.18f, throttle));
        chemRumbleLoop.update(ex, ey, hasChem, Mathf.lerp(0.12f, 0.48f, throttle) * phaseMul, Mathf.lerp(0.58f, 1.08f, throttle));
        psionicLoop.update(ex, ey, hasPsionic, Mathf.lerp(0.20f, 0.78f, throttle) * phaseMul, Mathf.lerp(0.76f, 1.34f, throttle));
    }

    /** Draws a vanilla Meltdown-style multi-layered plasma exhaust beam with rounded root & tapered flame tip. */
    private static void drawMeltdownPlume(
        float x, float y, float rotDeg,
        float totalLen, float baseWidth, float backLen, float frontLen,
        int divisions, Color[] colors, float phaseOffset, float lightIntensity
    ){
        float t = Time.time + phaseOffset;
        float strokeFrom = 1.95f;
        float strokeTo = 0.42f;
        float pointyScaling = 0.72f;
        float oscScl = 0.85f;
        float oscMag = baseWidth * 0.16f;
        float bodyLen = Math.max(0f, totalLen - frontLen);

        for(int i = 0; i < colors.length; i++){
            Draw.color(Tmp.c1.set(colors[i]).mul(1f + Mathf.absin(t, 1.0f, 0.10f)));

            float colorFin = i / (float)(colors.length - 1);
            float baseStroke = Mathf.lerp(strokeFrom, strokeTo, colorFin);
            float stroke = (baseWidth + Mathf.absin(t, oscScl, oscMag)) * baseStroke;
            float ellipseLenScl = Mathf.lerp(1f - i / (float)colors.length, 1f, pointyScaling);

            Lines.stroke(stroke);
            if(bodyLen > 0.01f){
                Lines.lineAngle(x, y, rotDeg, bodyLen, false);
            }
            Drawf.flameFront(x, y, divisions, rotDeg + 180f, backLen, stroke * 0.5f);

            Tmp.v1.trnsExact(rotDeg, bodyLen);
            Drawf.flameFront(x + Tmp.v1.x, y + Tmp.v1.y, divisions, rotDeg, frontLen * ellipseLenScl, stroke * 0.5f);
        }

        Tmp.v1.trns(rotDeg, totalLen * 1.1f);
        Drawf.light(x, y, x + Tmp.v1.x, y + Tmp.v1.y, baseWidth * 4.5f, colors[Math.min(2, colors.length - 1)], 0.55f * Mathf.clamp(lightIntensity));
        Draw.color();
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

        // 1.5 Metallic interior deck plating drawn above space vacuum fill (Layer.block - 0.25f)
        //     so enclosed ship cavities & interior corners never show black void underneath.
        if(activeDeckMask == null && activeShip.design != null){
            activeDeckMask = computeEnclosedDeckMask(activeShip.design);
        }
        if(activeDeckMask != null && activeShip.design != null){
            TextureRegion floorReg = (Blocks.metalFloor != null && Blocks.metalFloor.region != null && Blocks.metalFloor.region.found())
                ? Blocks.metalFloor.region
                : (Blocks.darkPanel3 != null ? Blocks.darkPanel3.region : null);
            if(floorReg != null && floorReg.found()){
                Draw.z(Layer.block - 0.25f);
                Draw.color();
                int ox = Math.round(shipOriginX);
                int oy = Math.round(shipOriginY);
                for(int tx = 0; tx < activeDeckMask.length; tx++){
                    for(int ty = 0; ty < activeDeckMask[tx].length; ty++){
                        if(!activeDeckMask[tx][ty]) continue;
                        Draw.rect(floorReg, (ox + tx) * Vars.tilesize, (oy + ty) * Vars.tilesize, Vars.tilesize, Vars.tilesize);
                    }
                }
            }
        }

        // 2. Meltdown-style layered plasma thruster beams (Bloom pass under normal blend)
        if(activeShip.design != null && activeShip.status != SpacecraftInstance.Status.STRANDED){
            float p = activeShip.progress();
            boolean orbiting = activeShip.status == SpacecraftInstance.Status.ORBITING;
            float throttle = orbiting ? 0f : activeShip.effectiveThrottle();
            boolean enginesOn = !orbiting && throttle > 0.01f;
            boolean mainBurn = enginesOn && (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK
                || ((activeShip.status == SpacecraftInstance.Status.IN_TRANSIT || activeShip.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p <= 0.80f));
            boolean brakeBurn = enginesOn
                && (activeShip.status == SpacecraftInstance.Status.IN_TRANSIT || activeShip.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT) && p > 0.80f;

            float lenScale = Mathf.lerp(0.24f, 1.0f, throttle);
            float widScale = Mathf.lerp(0.45f, 1.0f, throttle);

            if(enginesOn){
                Draw.z(Layer.bullet + 1f);
                for(SpacecraftTileData td : activeShip.design.tiles){
                    Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                    if(!(blk instanceof SpacecraftThrusterBlock tb)) continue;
                    if(!mainBurn && !brakeBurn) continue;

                    int ndx = SpacecraftThrusterBlock.nozzleDirX(td.rotation);
                    int ndy = SpacecraftThrusterBlock.nozzleDirY(td.rotation);
                    float plumeDeg = SpacecraftThrusterBlock.nozzleAngleDeg(td.rotation);
                    float cx = (shipOriginX + td.dx + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                    float cy = (shipOriginY + td.dy + blk.sizeOffset + (blk.size - 1) * 0.5f) * Vars.tilesize;
                    float nozzleOffset = blk.size * Vars.tilesize * 0.5f - 0.5f;
                    float wx = cx + ndx * nozzleOffset;
                    float wy = cy + ndy * nozzleOffset;

                    if(tb.thrusterType == SpacecraftThrusterBlock.ThrusterType.PSIONIC){
                        float len = (mainBurn ? (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK ? 62f : 54f) : 24f) * lenScale;
                        float wid = (mainBurn ? 3.8f : 2.5f) * widScale;
                        float back = (mainBurn ? 3.0f : 2.0f) * lenScale;
                        float front = (mainBurn ? 36f : 16f) * lenScale;
                        drawMeltdownPlume(wx, wy, plumeDeg, len, wid, back, front, 13, PSIONIC_PLUME_COLORS, td.dx * 11f + td.dy * 5f, throttle);
                    }else{
                        float len = (mainBurn ? (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK ? 54f : 46f) : 20f) * lenScale;
                        float wid = (mainBurn ? 4.2f : 2.8f) * widScale;
                        float back = (mainBurn ? 3.0f : 2.0f) * lenScale;
                        float front = (mainBurn ? 30f : 14f) * lenScale;
                        drawMeltdownPlume(wx, wy, plumeDeg, len, wid, back, front, 13, CHEM_PLUME_COLORS, td.dx * 7f + td.dy * 5f, throttle);
                    }
                }
            }
        }

        // 3. Pooled stretched exhaust plasma micro-sparks
        Draw.z(Layer.bullet + 2f);
        Draw.blend(Blending.additive);
        for(int i = 0; i < SPARK_POOL; i++){
            if(sparkLife[i] <= 0f) continue;
            float frac = Mathf.clamp(sparkLife[i] / Math.max(0.01f, sparkMaxLife[i]));
            Draw.color(sparkCol[i], frac * 0.90f);
            Lines.stroke(0.8f + frac * 0.9f);
            float sparkAng = Mathf.angle(sparkVx[i], sparkVy[i]);
            Lines.lineAngle(sparkX[i], sparkY[i], sparkAng, 2.5f + frac * 5.5f);
        }
        Draw.blend();

        // 4. Additive PDC laser beams
        Draw.z(Layer.bullet);
        Draw.blend(Blending.additive);
        for(int i = 0; i < BEAM_POOL; i++){
            if(beamLife[i] <= 0f) continue;
            float frac = Mathf.clamp(beamLife[i] / beamMaxLife[i]);
            Draw.color(beamCol[i], frac * 0.90f);
            Lines.stroke(1.8f + frac * 2.4f);
            Lines.line(beamX1[i], beamY1[i], beamX2[i], beamY2[i]);
            Draw.color(Color.white, frac * 0.85f);
            Lines.stroke(0.9f + frac * 0.8f);
            Lines.line(beamX1[i], beamY1[i], beamX2[i], beamY2[i]);
        }
        Draw.blend();

        // 5. Expanding crimson SOS distress pulse or radar ambush ring
        if(activeShip.status == SpacecraftInstance.Status.STRANDED || activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK){
            Draw.z(Layer.effect);
            float rate = activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK ? 0.95f : 0.55f;
            float phase = (sceneTime * rate) % 1f;
            Lines.stroke(2f);
            Draw.color(Pal.remove, (1f - phase) * (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK ? 0.72f : 1f));
            Lines.circle(shipCenterWorldX, shipCenterWorldY, 16f + phase * 110f);
            float phase2 = (phase + 0.5f) % 1f;
            Draw.color(Pal.remove, (1f - phase2) * 0.60f);
            Lines.circle(shipCenterWorldX, shipCenterWorldY, 16f + phase2 * 110f);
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
                if(activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK){
                    String waveTxt = tr("galaxy.space.hud.wave", "Wave") + " "
                        + Math.max(1, activeShip.ambushWavesSpawned) + "/" + activeShip.ambushTotalWaves;
                    return orig + " -> " + dest + " · " + tr("galaxy.space.status.ambush", "UNDER ATTACK")
                        + " · " + waveTxt + " · " + activeRaiders.size + " · "
                        + SpacecraftSpaceViewDialog.formatDuration(activeShip.ambushRemainingSec);
                }
                return orig + " -> " + dest + " · " + Math.round(activeShip.progress() * 100f) + "% · "
                    + SpacecraftSpaceViewDialog.formatDuration(activeShip.remainingSec()) + " · "
                    + Strings.autoFixed(SpacecraftSpaceViewDialog.computeFlightSpeedKms(activeShip), 1) + " km/s";
            },
            () -> {
                if(activeShip == null) return Pal.accent;
                return switch(activeShip.status){
                    case ORBITING -> Pal.heal;
                    case STRANDED, UNDER_ATTACK -> Pal.remove;
                    case RESCUE_IN_TRANSIT -> Color.sky;
                    case IN_TRANSIT -> Pal.accent;
                };
            },
            () -> activeShip == null ? 0f
                : (activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK
                    ? Mathf.clamp(activeShip.ambushRemainingSec / Math.max(1f, activeShip.ambushTotalSec))
                    : activeShip.progress())
        )).height(20f).growX().padTop(6f).row();

        bar.table(bot -> {
            bot.left();
            Label infoLbl = bot.label(() -> {
                if(activeShip == null || activeShip.design == null) return "";
                String ctrl = activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK
                    ? tr("galaxy.space.view.controls-ambush", "Mounted turrets auto-defend the Command Core · Left-click raiders for weak emergency PDC!")
                    : tr("galaxy.space.view.controls-map", "WASD / Drag / Scroll · Hover module to inspect");
                String fuelTxt = Math.round(activeShip.design.totalFuelUnits)
                    + (activeShip.initialFuelUnits > 0.1f ? " (" + Math.round(activeShip.fuelRatio() * 100f) + "%)" : "");
                return "[lightgray]" + tr("galaxy.space.ui.cargo", "Cargo") + ": [white]" + activeShip.design.totalCargoItems()
                    + "  [lightgray]| " + tr("galaxy.space.ui.fuel", "Fuel") + ": [white]" + fuelTxt
                    + "  [lightgray]| " + ctrl;
            }).left().minWidth(0f).growX().get();
            infoLbl.setEllipsis(true);

            bot.button(tr("galaxy.space.btn.travel-land", "Travel & Land"), Icon.planet, () -> {
                if(activeShip == null || activeShip.status != SpacecraftInstance.Status.ORBITING) return;
                Sector destSec = InterplanetaryLogisticsSystem.resolveSector(activeShip.destSectorKey);
                if(destSec != null){
                    stopEngineAudio();
                    inSpaceScene = false;
                    returnSector = null;
                    SpacecraftFleetSystem.colonizeSectorWithShip(activeShip, destSec);
                }
            }).height(34f).width(160f).padLeft(8f).visible(() -> activeShip != null
                && activeShip.status == SpacecraftInstance.Status.ORBITING
                && InterplanetaryLogisticsSystem.resolveSector(activeShip.destSectorKey) != null);
        }).growX().padTop(6f).row();

        // Engine Throttle Control Row (0% - 100%)
        Table thrPanel = new Table();
        thrPanel.left();
        thrPanel.label(() -> {
            if(activeShip == null) return "";
            int pct = Math.round(activeShip.engineThrottle * 100f);
            String col = pct <= 0 ? "[lightgray]" : (pct >= 80 ? "[accent]" : "[green]");
            String extra = pct <= 0 ? " (" + tr("galaxy.space.throttle.hold", "HOLD") + ")" : "";
            return "[lightgray]" + tr("galaxy.space.ui.throttle", "Engine Power") + ": " + col + pct + "%" + extra + "[]";
        }).minWidth(135f).left().padRight(8f);

        throttleSlider = new Slider(0f, 100f, 5f, false);
        throttleSlider.changed(() -> {
            if(syncingSlider || activeShip == null) return;
            SpacecraftFleetSystem.setEngineThrottle(activeShip, throttleSlider.getValue() / 100f);
        });
        throttleSlider.update(() -> {
            if(activeShip == null || throttleSlider == null) return;
            float want = Math.round(activeShip.engineThrottle * 100f);
            if(!throttleSlider.isDragging() && Math.abs(throttleSlider.getValue() - want) > 0.5f){
                syncingSlider = true;
                throttleSlider.setValue(want);
                syncingSlider = false;
            }
        });
        thrPanel.add(throttleSlider).growX().minWidth(160f).padRight(8f);
        thrPanel.defaults().height(28f).width(52f).padLeft(4f);
        thrPanel.button("0%", Styles.cleart, () -> { if(activeShip != null) SpacecraftFleetSystem.setEngineThrottle(activeShip, 0f); });
        thrPanel.button("50%", Styles.cleart, () -> { if(activeShip != null) SpacecraftFleetSystem.setEngineThrottle(activeShip, 0.5f); });
        thrPanel.button("100%", Styles.cleart, () -> { if(activeShip != null) SpacecraftFleetSystem.setEngineThrottle(activeShip, 1f); });

        bar.collapser(thrPanel, false, () -> activeShip != null
            && (activeShip.status == SpacecraftInstance.Status.IN_TRANSIT
                || activeShip.status == SpacecraftInstance.Status.RESCUE_IN_TRANSIT
                || activeShip.status == SpacecraftInstance.Status.UNDER_ATTACK))
            .growX().padTop(5f);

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
            if(s.status == SpacecraftInstance.Status.UNDER_ATTACK) return s;
        }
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
            case UNDER_ATTACK -> "[scarlet]" + tr("galaxy.space.phase.ambush", "Deep-Space Ambush!");
            case ORBITING -> "[green]" + tr("galaxy.space.phase.orbiting", "Orbital Standby");
            case STRANDED -> "[scarlet]" + tr("galaxy.space.phase.stranded", "Deep Space Adrift (SOS)");
            case RESCUE_IN_TRANSIT -> {
                if(ship.effectiveThrottle() <= 0.005f) yield "[lightgray]" + tr("galaxy.space.phase.cutoff", "Engines Cut Off (Coasting)");
                yield "[sky]" + tr("galaxy.space.phase.rescue", "Rescue Intercept Burn");
            }
            case IN_TRANSIT -> {
                if(ship.effectiveThrottle() <= 0.005f) yield "[lightgray]" + tr("galaxy.space.phase.cutoff", "Engines Cut Off (Coasting)");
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
