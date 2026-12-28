package galaxy.maps.planet;

import arc.*;
import arc.files.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.ctype.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.io.*;
import mindustry.maps.filters.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.environment.*;
import mindustry.world.blocks.storage.*;

import java.io.*;
import java.util.zip.*;

/**
 * Manages hand-edited Serpulo main campaign preset overrides and one-time ore cleanup:
 * <ul>
 *   <li>Tracks the 29 named Serpulo main campaign {@link SectorPreset}s so {@link SerpuloOreIntegration}
 *       skips automatic Galaxy ore injection on them (while keeping auto-injection on procedural numbered
 *       sectors and hidden community sectors).</li>
 *   <li>For hand-edited presets registered in {@link #OVERRIDDEN_PRESET_REVS} (currently
 *       {@code groundZero}, {@code frozenForest}, and {@code crateredBattleground}), performs a one-time-per-revision non-destructive
 *       hot-refresh on existing sector saves: syncs floors, overlays (replacing old random Galaxy ores
 *       with hand-painted veins), static non-building walls/props, and hand-placed {@link Team#derelict}
 *       ruin buildings on unoccupied tiles from the updated {@code .msav} while strictly preserving all
 *       player/enemy buildings, cores, items, and capture progress.</li>
 *   <li>For all other Serpulo main campaign presets not yet hand-edited, clears previously
 *       auto-injected Galaxy ore overlays ({@code ore-iron}, {@code ore-tin}, {@code ore-aluminum})
 *       once on existing saves and updates planet-map {@code sector.info.resources}.</li>
 * </ul>
 */
public final class SerpuloPresetSync{
    private static final String PLANET_RES_SYNC_KEY = "galaxy-serpulo-main-res-sync-20261228-1";

    private static final ObjectSet<SectorPreset> SERPULO_MAIN_PRESETS = new ObjectSet<>();
    private static final ObjectMap<SectorPreset, String> OVERRIDDEN_PRESET_REVS = new ObjectMap<>();
    private static boolean registryReady = false;
    private static boolean installed = false;

    private SerpuloPresetSync(){
    }

    private static void ensureRegistry(){
        if(registryReady) return;
        registryReady = true;

        SectorPreset[] mainPresets = {
            SectorPresets.groundZero,
            SectorPresets.crateredBattleground,
            SectorPresets.biomassFacility,
            SectorPresets.taintedWoods,
            SectorPresets.frozenForest,
            SectorPresets.ruinousShores,
            SectorPresets.facility32m,
            SectorPresets.windsweptIslands,
            SectorPresets.stainedMountains,
            SectorPresets.tarFields,
            SectorPresets.frontier,
            SectorPresets.fungalPass,
            SectorPresets.infestedCanyons,
            SectorPresets.atolls,
            SectorPresets.sunkenPier,
            SectorPresets.mycelialBastion,
            SectorPresets.extractionOutpost,
            SectorPresets.saltFlats,
            SectorPresets.testingGrounds,
            SectorPresets.overgrowth,
            SectorPresets.impact0078,
            SectorPresets.desolateRift,
            SectorPresets.nuclearComplex,
            SectorPresets.planetaryTerminal,
            SectorPresets.coastline,
            SectorPresets.navalFortress,
            SectorPresets.weatheredChannels,
            SectorPresets.perilousHarbor,
            SectorPresets.littoralShipyard
        };
        for(SectorPreset p : mainPresets){
            if(p != null) SERPULO_MAIN_PRESETS.add(p);
        }

        // Hand-edited Serpulo main campaign maps under assets/maps/serpulo/<name>.msav
        if(SectorPresets.groundZero != null){
            OVERRIDDEN_PRESET_REVS.put(SectorPresets.groundZero, "20261227-1");
        }
        if(SectorPresets.frozenForest != null){
            OVERRIDDEN_PRESET_REVS.put(SectorPresets.frozenForest, "20261228-1");
        }
        if(SectorPresets.crateredBattleground != null){
            OVERRIDDEN_PRESET_REVS.put(SectorPresets.crateredBattleground, "20261228-2");
        }
    }

    /** Returns true if {@code preset} is one of the 29 named Serpulo main campaign presets. */
    public static boolean isSerpuloMainPreset(@Nullable SectorPreset preset){
        if(preset == null) return false;
        ensureRegistry();
        return SERPULO_MAIN_PRESETS.contains(preset);
    }

    /** Returns true if {@code preset} has a hand-edited override registered for hot-refresh. */
    public static boolean hasCustomPresetOverride(@Nullable SectorPreset preset){
        if(preset == null) return false;
        ensureRegistry();
        return OVERRIDDEN_PRESET_REVS.containsKey(preset);
    }

    public static void install(){
        if(installed) return;
        installed = true;
        ensureRegistry();

        Events.on(ClientLoadEvent.class, e -> syncPlanetMapResourcesOnce());
        Events.on(WorldLoadEndEvent.class, e -> handleLoadedWorld(false));
        Events.on(RulesLoadEvent.class, e -> handleLoadedWorld(true));
    }

    /**
     * One-time lightweight update of cached planet-map {@code sector.info.resources} for existing
     * Serpulo main campaign saves before the player even enters those sectors.
     */
    private static void syncPlanetMapResourcesOnce(){
        if(Core.settings == null || Core.settings.getBool(PLANET_RES_SYNC_KEY, false)) return;
        ensureRegistry();

        for(SectorPreset preset : SERPULO_MAIN_PRESETS){
            if(preset == null || preset.sector == null || preset.sector.info == null) continue;
            Sector sec = preset.sector;
            if(sec.info.resources == null) continue;

            if(OVERRIDDEN_PRESET_REVS.containsKey(preset)){
                if(sec.hasSave() && GalaxyItems.iron != null && !sec.info.resources.contains(GalaxyItems.iron)){
                    sec.info.resources.add(GalaxyItems.iron);
                    sec.info.resources.sort(Structs.comps(Structs.comparing(Content::getContentType), Structs.comparingInt(c -> c.id)));
                    try{
                        sec.saveInfo();
                    }catch(Throwable t){
                        Log.err("SerpuloPresetSync failed to save updated resources for " + preset.name, t);
                    }
                }
            }else{
                boolean removed = false;
                if(GalaxyItems.iron != null) removed |= sec.info.resources.remove(GalaxyItems.iron);
                if(GalaxyItems.tin != null) removed |= sec.info.resources.remove(GalaxyItems.tin);
                if(GalaxyItems.aluminum != null) removed |= sec.info.resources.remove(GalaxyItems.aluminum);
                if(removed){
                    try{
                        sec.saveInfo();
                    }catch(Throwable t){
                        Log.err("SerpuloPresetSync failed to clear Galaxy resources for " + preset.name, t);
                    }
                }
            }
        }

        Core.settings.put(PLANET_RES_SYNC_KEY, true);
        Core.settings.forceSave();
    }

    private static void handleLoadedWorld(boolean afterWorldLoad){
        if(Vars.state == null || Vars.state.rules == null || Vars.world == null || Vars.world.tiles == null) return;
        if(Vars.state.isEditor()) return;
        if(!Vars.headless && Vars.ui != null && Vars.ui.editor != null && Vars.ui.editor.isShown()) return;
        if(Vars.net != null && Vars.net.client()) return;
        if(SpacecraftSpaceSceneSystem.isInSpaceScene()) return;
        if(PlanetaryEnvironment.getActivePlanet() != Planets.serpulo) return;

        Sector sec = Vars.state.rules.sector;
        if(sec == null || sec.preset == null || !isSerpuloMainPreset(sec.preset)) return;

        SectorPreset preset = sec.preset;
        if(OVERRIDDEN_PRESET_REVS.containsKey(preset)){
            String rev = OVERRIDDEN_PRESET_REVS.get(preset);
            String key = "galaxy-serpulo-preset-sync-" + preset.name;
            if(Core.settings != null && rev.equals(Core.settings.getString(key, ""))){
                return;
            }

            Fi mapFile = resolvePresetFile(preset);
            if(mapFile == null || !mapFile.exists()){
                Log.warn("SerpuloPresetSync could not locate preset map file for @", preset.name);
                return;
            }

            PresetTerrainSnapshot snap = readPresetTerrain(mapFile);
            if(snap == null) return;

            boolean changed = applyTerrainNonDestructive(Vars.world.tiles, snap);
            resyncSectorGalaxyResources(sec, Vars.world.tiles);
            if(changed){
                refreshVisualCaches();
            }
            if(Core.settings != null){
                Core.settings.put(key, rev);
                Core.settings.forceSave();
            }
            Log.info("SerpuloPresetSync applied non-destructive terrain sync for @ (rev=@, changed=@)",
                preset.name, rev, changed);
        }else{
            String key = "galaxy-serpulo-main-ore-clear-v1-" + preset.name;
            if(Core.settings != null && Core.settings.getBool(key, false)){
                return;
            }

            boolean cleared = clearGalaxyOres(Vars.world.tiles);
            resyncSectorGalaxyResources(sec, Vars.world.tiles);
            if(cleared && afterWorldLoad){
                refreshVisualCaches();
            }
            if(Core.settings != null){
                Core.settings.put(key, true);
                Core.settings.forceSave();
            }
            if(cleared){
                Log.info("SerpuloPresetSync cleared auto-generated Galaxy ores on main preset @", preset.name);
            }
        }
    }

    private static @Nullable Fi resolvePresetFile(SectorPreset preset){
        if(preset == null) return null;
        if(Vars.tree != null){
            Fi f = Vars.tree.get("maps/serpulo/" + preset.name + "." + Vars.mapExtension);
            if(f != null && f.exists()) return f;
        }
        if(preset.generator != null && preset.generator.map != null && preset.generator.map.file != null){
            return preset.generator.map.file;
        }
        return null;
    }

    /**
     * Reads only floor, overlay, and static non-building wall blocks from a preset {@code .msav} file
     * completely off-world (mirroring {@link MapIO#generatePreview}), never mutating {@code Vars.world},
     * {@code Vars.state}, or firing patch-loaded events.
     */
    private static @Nullable PresetTerrainSnapshot readPresetTerrain(Fi file){
        boolean prevGenerating = Vars.world != null && Vars.world.isGenerating();
        try(InputStream is = new InflaterInputStream(file.read(8192));
            CounterInputStream counter = new CounterInputStream(is);
            DataInputStream stream = new DataInputStream(counter)){

            SaveIO.readHeader(stream);
            int version = stream.readInt();
            SaveVersion ver = SaveIO.getSaveWriter(version);
            if(ver == null){
                Log.warn("SerpuloPresetSync unsupported save version @ in @", version, file.name());
                return null;
            }

            final StringMap[] metaHolder = new StringMap[1];
            ver.readRegion("meta", stream, counter, in -> metaHolder[0] = ver.readStringMap(in));
            int enemySpawnLimit = parseEnemySpawnLimit(metaHolder[0]);
            if(ver.version >= 12) ver.skipChunk(stream);
            ver.readRegion("content", stream, counter, SerpuloPresetSync::readContentHeaderQuiet);
            if(ver.version == 11) ver.skipChunk(stream);

            final PresetTerrainSnapshot[] holder = new PresetTerrainSnapshot[1];
            final CachedTile tile = new CachedTile(){
                @Override
                public void setBlock(Block type){
                    // Never call super.setBlock as that mutates the live world
                    this.block = type;
                    this.build = type != null && type.hasBuilding()
                        ? type.newBuilding().init(this, Team.derelict, false, 0)
                        : null;
                    PresetTerrainSnapshot snap = holder[0];
                    if(snap != null && x >= 0 && y >= 0 && x < snap.width && y < snap.height){
                        int idx = x + y * snap.width;
                        if(type != null && !type.synthetic() && !type.hasBuilding()){
                            snap.staticWalls[idx] = type;
                        }else{
                            snap.staticWalls[idx] = null;
                        }
                    }
                }
            };

            WorldContext ctx = new WorldContext(){
                @Override
                public void resize(int width, int height){
                    holder[0] = new PresetTerrainSnapshot(width, height);
                }

                @Override
                public boolean isGenerating(){
                    return false;
                }

                @Override
                public void begin(){
                    if(Vars.world != null) Vars.world.setGenerating(true);
                }

                @Override
                public void end(){
                    if(Vars.world != null) Vars.world.setGenerating(prevGenerating);
                }

                @Override
                public Tile tile(int index){
                    PresetTerrainSnapshot snap = holder[0];
                    if(snap != null && snap.width > 0){
                        tile.x = (short)(index % snap.width);
                        tile.y = (short)(index / snap.width);
                    }
                    return tile;
                }

                @Override
                public Tile create(int x, int y, int floorID, int overlayID, int wallID){
                    PresetTerrainSnapshot snap = holder[0];
                    if(snap != null && x >= 0 && y >= 0 && x < snap.width && y < snap.height){
                        int idx = x + y * snap.width;
                        snap.floors[idx] = Vars.content.block(floorID);
                        snap.overlays[idx] = Vars.content.block(overlayID);
                    }
                    return tile;
                }

                @Override
                public void onReadBuilding(){
                    PresetTerrainSnapshot snap = holder[0];
                    if(snap == null || tile.build == null || tile.block() == null) return;
                    if(tile.build.team == Team.derelict
                        && tile.block().hasBuilding()
                        && !(tile.block() instanceof CoreBlock)
                        && !tile.block().privileged){
                        Object cfg = null;
                        try{
                            cfg = tile.build.config();
                        }catch(Throwable ignored){
                        }
                        snap.derelictBuildings.add(new DerelictBuildingSpec(
                            tile.x, tile.y, tile.block(), tile.build.rotation, tile.build.health, cfg
                        ));
                    }
                }
            };

            SaveReadState readState = new SaveReadState(ctx);
            readState.preview = true;
            ver.readRegion("sync_map", stream, counter, in -> ver.readMap(in, readState));
            if(holder[0] != null){
                holder[0].enemySpawnLimit = enemySpawnLimit;
            }
            return holder[0];
        }catch(Throwable t){
            Log.err("SerpuloPresetSync failed to read preset terrain from " + file.name(), t);
            return null;
        }finally{
            if(Vars.world != null) Vars.world.setGenerating(prevGenerating);
            if(Vars.content != null) Vars.content.setTemporaryMapper(null);
        }
    }

    private static int parseEnemySpawnLimit(@Nullable StringMap tags){
        if(tags == null || Vars.maps == null) return -1;
        String genfilters = tags.get("genfilters", "");
        if(genfilters == null || genfilters.isEmpty()) return -1;
        int limit = -1;
        try{
            Seq<GenerateFilter> filters = Vars.maps.readFilters(genfilters);
            if(filters != null){
                for(GenerateFilter filter : filters){
                    if(filter instanceof EnemySpawnFilter esf && esf.amount > 0){
                        limit = limit < 0 ? esf.amount : Math.min(limit, esf.amount);
                    }
                }
            }
        }catch(Throwable t){
            Log.err("SerpuloPresetSync failed to parse genfilters", t);
        }
        return limit;
    }

    private static void readContentHeaderQuiet(DataInput stream) throws IOException{
        int mapped = stream.readUnsignedByte();
        MappableContent[][] map = new MappableContent[ContentType.all.length][0];
        for(int i = 0; i < mapped; i++){
            ContentType type = ContentType.all[stream.readByte()];
            short total = stream.readShort();
            map[type.ordinal()] = new MappableContent[total];
            for(int j = 0; j < total; j++){
                String name = stream.readUTF();
                map[type.ordinal()][j] = Vars.content.getByName(
                    type,
                    type == ContentType.block ? SaveFileReader.fallback.get(name, name) : name
                );
            }
        }
        Vars.content.setTemporaryMapper(map);
    }

    private static boolean applyTerrainNonDestructive(Tiles tiles, PresetTerrainSnapshot snap){
        if(tiles == null || snap == null || tiles.width != snap.width || tiles.height != snap.height){
            return false;
        }

        int w = tiles.width;
        int h = tiles.height;
        boolean changed = false;
        boolean spawnsTrimmed = false;
        boolean prevGen = Vars.world != null && Vars.world.isGenerating();
        if(Vars.world != null) Vars.world.setGenerating(true);
        try{
            for(int y = 0; y < h; y++){
                for(int x = 0; x < w; x++){
                    int idx = x + y * w;
                    Tile t = tiles.getn(x, y);
                    boolean hasLiveBuilding = t.build != null || t.synthetic();

                    Block targetFloor = snap.floors[idx];
                    if(targetFloor instanceof Floor fl && t.floor() != fl){
                        if(!hasLiveBuilding || (fl.hasSurface() && !fl.isDeep() && !fl.solid)){
                            t.setFloor(fl);
                            changed = true;
                        }
                    }

                    Block targetOverlay = snap.overlays[idx];
                    if(targetOverlay != null && targetOverlay != Blocks.spawn && t.overlay() != Blocks.spawn && t.overlay() != targetOverlay){
                        t.setOverlay(targetOverlay);
                        changed = true;
                    }

                    Block targetWall = snap.staticWalls[idx];
                    if(!hasLiveBuilding && targetWall != null && !targetWall.synthetic() && !targetWall.hasBuilding()
                        && t.block() != targetWall){
                        if(targetWall == Blocks.air){
                            t.setAir();
                        }else{
                            t.setBlock(targetWall);
                        }
                        changed = true;
                    }
                }
            }

            if(snap.enemySpawnLimit > 0){
                Seq<Tile> spawnTiles = new Seq<>();
                for(Tile t : tiles){
                    if(t.overlay() == Blocks.spawn){
                        spawnTiles.add(t);
                    }
                }
                if(spawnTiles.size > snap.enemySpawnLimit){
                    spawnTiles.shuffle();
                    for(int i = snap.enemySpawnLimit; i < spawnTiles.size; i++){
                        spawnTiles.get(i).setOverlay(Blocks.air);
                    }
                    spawnsTrimmed = true;
                    changed = true;
                }
            }
        }finally{
            if(Vars.world != null) Vars.world.setGenerating(prevGen);
        }
        if(spawnsTrimmed && Vars.spawner != null){
            Vars.spawner.reset();
        }
        if(!snap.derelictBuildings.isEmpty()){
            Seq<DerelictBuildingSpec> placedSpecs = new Seq<>();
            Seq<Building> placedBuilds = new Seq<>();
            for(DerelictBuildingSpec spec : snap.derelictBuildings){
                if(spec.block == null || !spec.block.hasBuilding()) continue;
                Tile center = tiles.get(spec.x, spec.y);
                if(center == null) continue;
                if(!isFootprintFreeForDerelict(tiles, spec.x, spec.y, spec.block)) continue;

                center.setBlock(spec.block, Team.derelict, spec.rotation);
                if(center.build != null){
                    if(spec.health > 0f && spec.health < center.build.maxHealth()){
                        center.build.health = Math.min(center.build.maxHealth(), spec.health);
                    }
                    placedSpecs.add(spec);
                    placedBuilds.add(center.build);
                    changed = true;
                }
            }
            for(int i = 0; i < placedBuilds.size; i++){
                Building b = placedBuilds.get(i);
                DerelictBuildingSpec spec = placedSpecs.get(i);
                if(spec.config != null){
                    try{
                        b.configureAny(spec.config);
                    }catch(Throwable ignored){
                    }
                }
                b.updateProximity();
            }
        }
        return changed;
    }

    private static boolean isFootprintFreeForDerelict(Tiles tiles, int cx, int cy, Block block){
        int size = Math.max(1, block.size);
        int offset = -(size - 1) / 2;
        for(int dx = 0; dx < size; dx++){
            for(int dy = 0; dy < size; dy++){
                Tile ft = tiles.get(cx + dx + offset, cy + dy + offset);
                if(ft == null || ft.build != null || ft.synthetic() || ft.block() != Blocks.air){
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean clearGalaxyOres(Tiles tiles){
        if(tiles == null) return false;
        boolean cleared = false;
        boolean prevGen = Vars.world != null && Vars.world.isGenerating();
        if(Vars.world != null) Vars.world.setGenerating(true);
        try{
            for(Tile t : tiles){
                Block ov = t.overlay();
                if(ov == GalaxyBlocks.oreIron || ov == GalaxyBlocks.oreTin || ov == GalaxyBlocks.oreAluminum){
                    t.setOverlay(Blocks.air);
                    cleared = true;
                }
            }
        }finally{
            if(Vars.world != null) Vars.world.setGenerating(prevGen);
        }
        return cleared;
    }

    private static void resyncSectorGalaxyResources(Sector sector, Tiles tiles){
        if(sector == null || sector.info == null || tiles == null) return;
        boolean hasIron = false;
        boolean hasTin = false;
        boolean hasAluminum = false;
        for(Tile t : tiles){
            Block ov = t.overlay();
            if(ov == GalaxyBlocks.oreIron) hasIron = true;
            else if(ov == GalaxyBlocks.oreTin) hasTin = true;
            else if(ov == GalaxyBlocks.oreAluminum) hasAluminum = true;
        }

        if(sector.info.resources == null){
            sector.info.resources = new Seq<>();
        }
        boolean dirty = false;
        dirty |= syncResourceEntry(sector.info.resources, GalaxyItems.iron, hasIron);
        dirty |= syncResourceEntry(sector.info.resources, GalaxyItems.tin, hasTin);
        dirty |= syncResourceEntry(sector.info.resources, GalaxyItems.aluminum, hasAluminum);
        if(dirty){
            sector.info.resources.sort(Structs.comps(Structs.comparing(Content::getContentType), Structs.comparingInt(c -> c.id)));
            try{
                sector.saveInfo();
            }catch(Throwable t){
                Log.err("SerpuloPresetSync failed to save resynced sector info", t);
            }
        }
    }

    private static boolean syncResourceEntry(Seq<UnlockableContent> list, @Nullable Item item, boolean present){
        if(list == null || item == null) return false;
        if(present){
            if(!list.contains(item)){
                list.add(item);
                return true;
            }
        }else{
            return list.remove(item);
        }
        return false;
    }

    private static void refreshVisualCaches(){
        if(Vars.headless || Vars.renderer == null) return;
        try{
            if(Vars.renderer.blocks != null){
                Vars.renderer.blocks.reload();
            }
            if(Vars.renderer.minimap != null){
                Vars.renderer.minimap.updateAll();
            }
        }catch(Throwable ignored){
        }
    }

    private static final class PresetTerrainSnapshot{
        final int width;
        final int height;
        final Block[] floors;
        final Block[] overlays;
        final Block[] staticWalls;
        final Seq<DerelictBuildingSpec> derelictBuildings = new Seq<>();
        int enemySpawnLimit = -1;

        PresetTerrainSnapshot(int width, int height){
            this.width = width;
            this.height = height;
            int len = Math.max(0, width * height);
            this.floors = new Block[len];
            this.overlays = new Block[len];
            this.staticWalls = new Block[len];
        }
    }

    private static final class DerelictBuildingSpec{
        final int x;
        final int y;
        final Block block;
        final int rotation;
        final float health;
        final @Nullable Object config;

        DerelictBuildingSpec(int x, int y, Block block, int rotation, float health, @Nullable Object config){
            this.x = x;
            this.y = y;
            this.block = block;
            this.rotation = rotation;
            this.health = health;
            this.config = config;
        }
    }
}
