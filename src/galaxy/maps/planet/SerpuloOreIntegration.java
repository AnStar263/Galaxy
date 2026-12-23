package galaxy.maps.planet;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.noise.*;
import galaxy.content.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.ctype.*;
import mindustry.game.EventType.*;
import mindustry.maps.generators.*;
import mindustry.maps.planet.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.*;

/**
 * Integrates Galaxy Mod's Iron, Tin, and Aluminum ores into Serpulo:
 *   - Iron (hardness 1) pairs with Copper (hardness 1)
 *   - Tin  (hardness 3) pairs with Titanium (hardness 3)
 *   - Aluminum (hardness 4) pairs with Thorium (hardness 4)
 *
 * Injection rules:
 *   1. Strictly places independent veins ONLY on empty, buildable, non-liquid surface tiles
 *      (`block == air`, `build == null`, `overlay == air`), NEVER overwriting vanilla ores,
 *      walls, player/enemy buildings, or core/spawn clear zones.
 *   2. Covers Serpulo procedural numbered sectors (via SerpuloPlanetGenerator subclass that
 *      preserves 100% of vanilla RNG & terrain), built-in Serpulo preset campaign maps (via
 *      FileMapGenerator wrapper), and existing Serpulo saves / custom Serpulo maps (idempotently
 *      on WorldLoadEvent, never injecting an ore type already present).
 *   3. Never runs on Taiyin (Moon), Erekir, Legacy Archive, Space Scene, or Map Editor.
 */
public final class SerpuloOreIntegration{
    private static boolean installed = false;

    private SerpuloOreIntegration(){
    }

    public static void install(){
        if(installed) return;
        installed = true;

        // 1. Wrap Serpulo's procedural planet generator without altering vanilla terrain RNG
        if(Planets.serpulo != null && Planets.serpulo.generator instanceof SerpuloPlanetGenerator oldGen
            && !(oldGen instanceof GalaxySerpuloPlanetGenerator)){
            GalaxySerpuloPlanetGenerator wrapped = new GalaxySerpuloPlanetGenerator();
            wrapped.baseSeed = oldGen.baseSeed;
            wrapped.seed = oldGen.seed;
            Planets.serpulo.generator = wrapped;
        }

        // 2. Wrap all built-in Serpulo SectorPreset FileMapGenerators so fresh campaign launches
        //    generate companion veins BEFORE World.setSectorRules scans sector.info.resources
        if(Vars.content != null){
            for(SectorPreset preset : Vars.content.sectors()){
                if(preset == null || preset.planet != Planets.serpulo || preset.generator == null) continue;
                if(preset.generator instanceof SerpuloPresetOreWrapper) continue;
                FileMapGenerator orig = preset.generator;
                preset.generator = new SerpuloPresetOreWrapper(orig, preset);
            }
        }

        // 3. Idempotent backfill for existing Serpulo campaign saves & custom Serpulo maps
        Events.on(WorldLoadEvent.class, e -> onWorldLoaded());
    }

    private static void onWorldLoaded(){
        if(Vars.state == null || Vars.world == null || Vars.world.tiles == null) return;
        if(!Vars.state.isGame() || Vars.state.isEditor()) return;
        if(SpacecraftSpaceSceneSystem.isInSpaceScene()) return;
        if(PlanetaryEnvironment.getActivePlanet() != Planets.serpulo) return;

        long seed = 1337L;
        Sector sec = Vars.state.rules != null ? Vars.state.rules.sector : null;
        if(sec != null){
            seed = sec.id * 9187L + 31L;
        }else if(Vars.state.map != null && Vars.state.map.name() != null){
            seed = Vars.state.map.name().hashCode() * 31L + 17L;
        }

        boolean injected = injectCompanionOres(Vars.world.tiles, seed);
        if(injected && sec != null && sec.info != null){
            refreshSectorResources(sec, Vars.world.tiles);
        }
    }

    /**
     * Scans `tiles` for vanilla Copper/Titanium/Thorium and idempotently injects independent
     * Iron/Tin/Aluminum clusters onto empty surface tiles whenever the vanilla tier ore exists
     * and its Galaxy companion ore is absent.
     *
     * @return true if at least one tile received a new companion ore overlay.
     */
    public static boolean injectCompanionOres(Tiles tiles, long baseSeed){
        if(tiles == null || tiles.width <= 4 || tiles.height <= 4) return false;
        if(GalaxyBlocks.oreIron == null || GalaxyBlocks.oreTin == null || GalaxyBlocks.oreAluminum == null) return false;

        int w = tiles.width;
        int h = tiles.height;

        IntSeq copperAnchors = new IntSeq();
        IntSeq titaniumAnchors = new IntSeq();
        IntSeq thoriumAnchors = new IntSeq();
        IntSeq corePositions = new IntSeq();
        IntSeq spawnPositions = new IntSeq();

        boolean hasIron = false;
        boolean hasTin = false;
        boolean hasAluminum = false;

        for(int y = 0; y < h; y++){
            for(int x = 0; x < w; x++){
                Tile t = tiles.getn(x, y);
                Block ov = t.overlay();
                Block blk = t.block();

                if(ov == Blocks.oreCopper) copperAnchors.add(Point2.pack(x, y));
                else if(ov == Blocks.oreTitanium) titaniumAnchors.add(Point2.pack(x, y));
                else if(ov == Blocks.oreThorium) thoriumAnchors.add(Point2.pack(x, y));
                else if(ov == GalaxyBlocks.oreIron) hasIron = true;
                else if(ov == GalaxyBlocks.oreTin) hasTin = true;
                else if(ov == GalaxyBlocks.oreAluminum) hasAluminum = true;
                else if(ov == Blocks.spawn) spawnPositions.add(Point2.pack(x, y));

                if(blk instanceof CoreBlock && t.isCenter()){
                    corePositions.add(Point2.pack(x, y));
                }
            }
        }

        boolean wantIron = !hasIron && copperAnchors.size > 0;
        boolean wantTin = !hasTin && titaniumAnchors.size > 0;
        boolean wantAluminum = !hasAluminum && thoriumAnchors.size > 0;
        if(!wantIron && !wantTin && !wantAluminum) return false;

        // Precompute valid blank-surface mask (never overwrites ores, walls, buildings, liquids, spawns, cores)
        boolean[] eligible = new boolean[w * h];
        for(int y = 2; y < h - 2; y++){
            for(int x = 2; x < w - 2; x++){
                Tile t = tiles.getn(x, y);
                if(!isBaseTileEligible(t)) continue;
                if(isNearAny(x, y, spawnPositions, 10)) continue;
                if(isNearAny(x, y, corePositions, 6)) continue;
                eligible[y * w + x] = true;
            }
        }

        boolean anyPlaced = false;
        if(wantIron){
            int targetCap = Mathf.clamp(Math.round(copperAnchors.size * 0.58f), 45, 260);
            int minGuaranteed = Math.min(36, targetCap);
            anyPlaced |= placeCompanionOre(
                tiles, eligible, GalaxyBlocks.oreIron, copperAnchors,
                baseSeed ^ 0x1A2B3C4DL, 0.818f, 23.6f, targetCap, minGuaranteed, 3
            );
        }
        if(wantTin){
            int targetCap = Mathf.clamp(Math.round(titaniumAnchors.size * 0.65f), 34, 190);
            int minGuaranteed = Math.min(26, targetCap);
            anyPlaced |= placeCompanionOre(
                tiles, eligible, GalaxyBlocks.oreTin, titaniumAnchors,
                baseSeed ^ 0x5E6F7A8BL, 0.865f, 24.9f, targetCap, minGuaranteed, 2
            );
        }
        if(wantAluminum){
            int targetCap = Mathf.clamp(Math.round(thoriumAnchors.size * 0.65f), 28, 160);
            int minGuaranteed = Math.min(22, targetCap);
            anyPlaced |= placeCompanionOre(
                tiles, eligible, GalaxyBlocks.oreAluminum, thoriumAnchors,
                baseSeed ^ 0x9C0D1E2FL, 0.880f, 25.4f, targetCap, minGuaranteed, 2
            );
        }

        return anyPlaced;
    }

    private static boolean isBaseTileEligible(Tile t){
        if(t == null) return false;
        if(t.block() != Blocks.air || t.build != null) return false;
        if(t.overlay() != Blocks.air) return false;
        var fl = t.floor();
        if(fl == null || !fl.hasSurface() || fl.isLiquid || fl.liquidDrop != null) return false;
        if(Vars.world != null && Vars.world.tiles != null && Vars.world.getDarkness(t.x, t.y) >= 3) return false;
        return true;
    }

    private static boolean isNearAny(int x, int y, IntSeq packedCoords, int radius){
        int r2 = radius * radius;
        for(int i = 0; i < packedCoords.size; i++){
            int p = packedCoords.get(i);
            int dx = x - Point2.x(p);
            int dy = y - Point2.y(p);
            if(dx * dx + dy * dy <= r2) return true;
        }
        return false;
    }

    private static boolean placeCompanionOre(
        Tiles tiles,
        boolean[] eligible,
        Block oreBlock,
        IntSeq refAnchors,
        long seed,
        float noiseThreshold,
        float noiseScale,
        int targetCap,
        int minGuaranteed,
        int minClusters
    ){
        int w = tiles.width;
        int h = tiles.height;
        Rand rand = new Rand(seed);
        int noiseSeed = (int)(seed ^ (seed >>> 32));
        float ox = rand.random(-400f, 400f);
        float oy = rand.random(-400f, 400f);

        // Pass 1: Simplex noise veins on eligible blank tiles
        IntSeq candidates = new IntSeq();
        for(int y = 2; y < h - 2; y++){
            for(int x = 2; x < w - 2; x++){
                if(!eligible[y * w + x]) continue;
                float n = (float)Simplex.noise2d(noiseSeed, 2, 0.6, 1.0 / noiseScale, x + ox, y + oy);
                if(n > noiseThreshold){
                    candidates.add(Point2.pack(x, y));
                }
            }
        }

        // Remove isolated 1-tile noise specks for clean vanilla-style ore patches
        boolean[] marked = new boolean[w * h];
        for(int i = 0; i < candidates.size; i++){
            int p = candidates.get(i);
            marked[Point2.y(p) * w + Point2.x(p)] = true;
        }

        int placed = 0;
        for(int i = 0; i < candidates.size && placed < targetCap; i++){
            int p = candidates.get(i);
            int x = Point2.x(p);
            int y = Point2.y(p);
            int neighbors = 0;
            if(marked[y * w + (x - 1)]) neighbors++;
            if(marked[y * w + (x + 1)]) neighbors++;
            if(marked[(y - 1) * w + x]) neighbors++;
            if(marked[(y + 1) * w + x]) neighbors++;
            if(neighbors < 2) continue;

            Tile t = tiles.getn(x, y);
            if(t.overlay() == Blocks.air && t.block() == Blocks.air){
                t.setOverlay(oreBlock);
                eligible[y * w + x] = false;
                placed++;
            }
        }

        // Pass 2: Organic cluster guarantee near reference vanilla veins so small preset maps
        // (e.g. Ground Zero / Stained Mountains / Nuclear Complex) always get playable veins
        if(placed < minGuaranteed && refAnchors.size > 0){
            int clustersPlaced = 0;
            int maxAttempts = 60;
            for(int attempt = 0; attempt < maxAttempts && (placed < minGuaranteed || clustersPlaced < minClusters); attempt++){
                int anchor = refAnchors.get(rand.random(refAnchors.size - 1));
                int ax = Point2.x(anchor);
                int ay = Point2.y(anchor);

                float angle = rand.random(Mathf.PI2);
                float dist = rand.random(7f, 22f);
                int cx = Mathf.clamp(Math.round(ax + Mathf.cos(angle) * dist), 3, w - 4);
                int cy = Mathf.clamp(Math.round(ay + Mathf.sin(angle) * dist), 3, h - 4);

                if(!eligible[cy * w + cx]) continue;

                int clusterBudget = Math.min(rand.random(13, 21), Math.max(10, targetCap - placed));
                int grew = growOrganicCluster(tiles, eligible, oreBlock, cx, cy, clusterBudget, rand);
                if(grew >= 6){
                    placed += grew;
                    clustersPlaced++;
                }
            }
        }

        return placed > 0;
    }

    private static int growOrganicCluster(
        Tiles tiles,
        boolean[] eligible,
        Block oreBlock,
        int startX,
        int startY,
        int budget,
        Rand rand
    ){
        int w = tiles.width;
        int h = tiles.height;
        IntSeq frontier = new IntSeq();
        frontier.add(Point2.pack(startX, startY));
        int placed = 0;

        while(frontier.size > 0 && placed < budget){
            int pickIdx = rand.random(frontier.size - 1);
            int p = frontier.get(pickIdx);
            frontier.removeIndex(pickIdx);

            int x = Point2.x(p);
            int y = Point2.y(p);
            if(x < 2 || x >= w - 2 || y < 2 || y >= h - 2) continue;
            if(!eligible[y * w + x]) continue;

            Tile t = tiles.getn(x, y);
            if(t.overlay() != Blocks.air || t.block() != Blocks.air){
                eligible[y * w + x] = false;
                continue;
            }

            t.setOverlay(oreBlock);
            eligible[y * w + x] = false;
            placed++;

            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for(int[] d : dirs){
                int nx = x + d[0];
                int ny = y + d[1];
                if(nx >= 2 && nx < w - 2 && ny >= 2 && ny < h - 2 && eligible[ny * w + nx]){
                    if(rand.chance(0.75)){
                        frontier.add(Point2.pack(nx, ny));
                    }
                }
            }
        }
        return placed;
    }

    private static void refreshSectorResources(Sector sector, Tiles tiles){
        if(sector == null || sector.info == null || tiles == null) return;
        ObjectSet<UnlockableContent> res = new ObjectSet<>();
        if(sector.info.resources != null){
            res.addAll(sector.info.resources);
        }
        for(Tile t : tiles){
            Block ov = t.overlay();
            if(ov == GalaxyBlocks.oreIron) res.add(GalaxyItems.iron);
            else if(ov == GalaxyBlocks.oreTin) res.add(GalaxyItems.tin);
            else if(ov == GalaxyBlocks.oreAluminum) res.add(GalaxyItems.aluminum);
        }
        sector.info.resources = res.toSeq();
        sector.info.resources.sort(Structs.comps(Structs.comparing(Content::getContentType), Structs.comparingInt(c -> c.id)));
        sector.saveInfo();
    }

    /**
     * Subclass of vanilla SerpuloPlanetGenerator that runs 100% unmodified vanilla generation
     * first (preserving exact terrain, seeds, vanilla ores, and bases), then injects Iron/Tin/Aluminum
     * companion veins onto remaining empty tiles.
     */
    public static class GalaxySerpuloPlanetGenerator extends SerpuloPlanetGenerator{
        @Override
        protected void generate(){
            super.generate();
            long seed = sector != null ? sector.id * 9187L + 31L : 1337L;
            injectCompanionOres(tiles, seed);
        }
    }

    /**
     * Wrapper around built-in Serpulo SectorPreset FileMapGenerator that runs the original
     * preset loader, then injects Iron/Tin/Aluminum companion veins onto empty surface tiles
     * before World.setSectorRules scans sector.info.resources.
     */
    public static class SerpuloPresetOreWrapper extends FileMapGenerator{
        private final FileMapGenerator delegate;

        public SerpuloPresetOreWrapper(FileMapGenerator delegate, SectorPreset preset){
            super(delegate.map, preset);
            this.delegate = delegate;
        }

        @Override
        public void generate(Tiles tiles, WorldParams params){
            delegate.generate(tiles, params);
            Tiles activeTiles = Vars.world != null && Vars.world.tiles != null ? Vars.world.tiles : tiles;
            long seed = (preset != null && preset.sector != null)
                ? preset.sector.id * 9187L + 31L
                : (preset != null && preset.name != null ? preset.name.hashCode() * 31L + 17L : 1337L);
            injectCompanionOres(activeTiles, seed);
        }
    }
}
