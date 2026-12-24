package galaxy.maps.planet;

import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.noise.*;
import galaxy.content.*;
import mindustry.ai.*;
import mindustry.content.*;
import mindustry.game.*;
import mindustry.maps.generators.*;
import mindustry.type.*;
import mindustry.world.*;

import static mindustry.Vars.*;

/**
 * Procedural planet mesh & sector map generator for Taiyin (Moon).
 * Generates authentic lunar topography: multi-scale impact craters with raised rims
 * and central peaks, dark basalt maria, rugged highland ridges, organic non-square
 * mountain boundaries, polar ice shadows, and psionic rift pools.
 */
public class MoonPlanetGenerator extends PlanetGenerator{
    public float heightScl = 0.9f;
    public float heightYOffset = 42.7f;

    {
        baseSeed = 263;
        defaultLoadout = Loadouts.basicShard;
    }

    @Override
    public float getSizeScl(){
        // Produce ~340x340 procedural sectors (matching Serpulo's ~334x334 scale)
        return 3250f;
    }

    float rawHeight(Vec3 position){
        Vec3 pos = Tmp.v33.set(position);
        float base = Simplex.noise3d(seed, 7, 0.56f, 1f / 2.2f, pos.x, pos.y + heightYOffset, pos.z);
        float ridge = Ridged.noise3d(seed + 1, pos.x * 1.4f, pos.y * 1.4f, pos.z * 1.4f, 3, 2.2f);
        float crater = Mathf.pow(Simplex.noise3d(seed + 7, 3, 0.5f, 3.2f, pos.x, pos.y, pos.z), 2.4f);
        return Mathf.clamp(base * 0.68f + ridge * 0.22f - crater * 0.25f + 0.12f, 0f, 1f);
    }

    @Override
    public float getHeight(Vec3 position){
        float h = rawHeight(position);
        return Math.max(h - 0.35f, 0f) * 0.28f;
    }

    @Override
    public void getColor(Vec3 position, Color out){
        Block block = getFloorBlock(position);
        out.set(block.mapColor).a(1f - block.albedo);
    }

    @Override
    public void addWeather(Sector sector, Rules rules){
        // Vacuum moon: no atmospheric rain or sandstorms
        rules.weather.clear();
    }

    private Block getFloorBlock(Vec3 position){
        float h = rawHeight(position);
        float lat = Math.abs(position.y);
        float detail = Simplex.noise3d(seed + 13, 4, 0.55f, 2.8f, position.x, position.y, position.z);
        float psi = Simplex.noise3d(seed + 29, 3, 0.5f, 4.0f, position.x, position.y, position.z);

        // Polar ice caps in permanently shadowed latitudes
        if(lat > 0.78f && detail > 0.42f){
            return GalaxyBlocks.lunarIce;
        }
        // Rare psionic pools in deep rifts
        if(h < 0.24f && psi > 0.74f){
            return GalaxyBlocks.psionicPool;
        }
        // Dark lunar maria basins
        if(h < 0.38f){
            return detail > 0.56f ? GalaxyBlocks.darkRegolith : GalaxyBlocks.lunarBasalt;
        }
        // Cratered transitional slopes
        if(h < 0.54f){
            return detail > 0.52f ? GalaxyBlocks.moonCrater : GalaxyBlocks.moonStone;
        }
        // Bright lunar highlands & regolith dust
        return detail > 0.55f ? GalaxyBlocks.moonSandFloor : GalaxyBlocks.moonStone;
    }

    @Override
    public void genTile(Vec3 position, TileGen tile){
        tile.floor = getFloorBlock(position);
        tile.block = tile.floor.asFloor().wall;

        // Carve natural lunar valleys/maria while preserving rugged highland mountain ridges
        float ridge = Ridged.noise3d(seed + 3, position.x, position.y, position.z, 2, 16f);
        float highland = rawHeight(position);
        if(ridge > 0.20f && highland < 0.72f){
            tile.block = Blocks.air;
        }
        if(tile.floor.asFloor().isLiquid){
            tile.block = Blocks.air;
        }
    }

    @Override
    protected float noise(float x, float y, double octaves, double falloff, double scl, double mag){
        Vec3 v = sector.rect.project(x, y).scl(5f);
        return Simplex.noise3d(seed, octaves, falloff, 1f / scl, v.x, v.y, v.z) * (float)mag;
    }

    @Override
    protected void generate(){
        class Room{
            int x, y, radius;
            ObjectSet<Room> connected = new ObjectSet<>();

            Room(int x, int y, int radius){
                this.x = x;
                this.y = y;
                this.radius = radius;
                connected.add(this);
            }

            void join(int x1, int y1, int x2, int y2){
                float nscl = rand.random(90f, 140f) * 5f;
                int stroke = rand.random(8, 14);
                brush(pathfind(x1, y1, x2, y2,
                    tile -> (tile.solid() ? 55f : 0f) + noise(tile.x, tile.y, 2, 0.4f, 1f / nscl) * 450f,
                    Astar.manhattan), stroke);
            }

            void connect(Room to){
                if(!connected.add(to) || to == this) return;

                Vec2 midpoint = Tmp.v1.set(to.x, to.y).add(x, y).scl(0.5f);
                midpoint.add(Tmp.v2.setToRandomDirection(rand).scl(Tmp.v1.dst(x, y) * 0.55f));
                midpoint.sub(width / 2f, height / 2f).limit(width / 2f / Mathf.sqrt3).add(width / 2f, height / 2f);

                int mx = Mathf.clamp((int)midpoint.x, 28, width - 29);
                int my = Mathf.clamp((int)midpoint.y, 28, height - 29);
                join(x, y, mx, my);
                join(mx, my, to.x, to.y);
            }
        }

        cells(4);
        distort(10f, 12f);

        // 1. Sculpt realistic non-square organic lunar mountain enclosure around the sector
        int sId = sector != null ? sector.id : 1;
        float halfW = width * 0.5f;
        float halfH = height * 0.5f;
        float rxScale = rand.random(0.92f, 1.03f);
        float ryScale = rand.random(0.92f, 1.03f);
        float rot = rand.random(Mathf.PI2);
        float cosR = Mathf.cos(rot), sinR = Mathf.sin(rot);

        for(int y = 0; y < height; y++){
            for(int x = 0; x < width; x++){
                float dx = (x - halfW) / halfW;
                float dy = (y - halfH) / halfH;
                float rdx = (dx * cosR - dy * sinR) / rxScale;
                float rdy = (dx * sinR + dy * cosR) / ryScale;
                float radial = Mathf.sqrt(rdx * rdx + rdy * rdy);

                // Irregular multi-octave cliff perimeter — completely eliminates square borders
                float warp = Simplex.noise2d(seed + sId * 17, 4, 0.55f, 1f / 64f, x, y) * 0.34f
                    + Simplex.noise2d(seed + sId * 31 + 7, 3, 0.5f, 1f / 24f, x, y) * 0.12f;
                float edgeDist = Math.min(Math.min(x, width - 1 - x), Math.min(y, height - 1 - y));
                float edgePush = edgeDist < 10 ? (10f - edgeDist) / 10f * 0.42f : 0f;
                float rim = radial + warp - 0.18f + edgePush;

                if(rim > 0.96f){
                    Tile t = tiles.getn(x, y);
                    t.setBlock(t.floor().wall);
                }
            }
        }

        // 2. Sculpt 4–7 impact craters (raised rocky rims + depressed basalt/crater basins + central peaks)
        int craterCount = rand.random(4, 7);
        Seq<Room> roomseq = new Seq<>();
        float arenaRad = Math.min(width, height) * 0.38f;

        for(int i = 0; i < craterCount; i++){
            Tmp.v1.trns(rand.random(360f), rand.random(arenaRad * 0.88f));
            int cx = Mathf.clamp((int)(halfW + Tmp.v1.x), 34, width - 35);
            int cy = Mathf.clamp((int)(halfH + Tmp.v1.y), 34, height - 35);
            int cRad = rand.random(24, 46);
            boolean hasPeak = cRad >= 32 && rand.chance(0.6);
            stampImpactCrater(cx, cy, cRad, hasPeak, seed + i * 97 + sId * 13);
            roomseq.add(new Room(cx, cy, Math.max(14, cRad / 2)));
        }

        // 3. Place player core & enemy spawn(s) on opposite rims of the playable basin
        int angle = rand.nextInt(360);
        float spawnDist = Math.min(width, height) * 0.34f;
        int sx = Mathf.clamp((int)(halfW + Angles.trnsx(angle, spawnDist)), 32, width - 33);
        int sy = Mathf.clamp((int)(halfH + Angles.trnsy(angle, spawnDist)), 32, height - 33);
        Room spawn = new Room(sx, sy, rand.random(16, 22));
        roomseq.add(spawn);

        float threat = sector != null ? sector.threat : 0.3f;
        int enemySpawns = rand.random(1, Math.max(1, (int)(threat * 3.5f)));
        Seq<Room> enemies = new Seq<>();
        for(int i = 0; i < enemySpawns; i++){
            float eAngle = angle + 180f + rand.range(55f);
            int ex = Mathf.clamp((int)(halfW + Angles.trnsx(eAngle, spawnDist)), 32, width - 33);
            int ey = Mathf.clamp((int)(halfH + Angles.trnsy(eAngle, spawnDist)), 32, height - 33);
            Room espawn = new Room(ex, ey, rand.random(15, 20));
            roomseq.add(espawn);
            enemies.add(espawn);
        }

        // Clear landing craters for player & enemy spawns
        erase(spawn.x, spawn.y, spawn.radius);
        for(Room e : enemies){
            erase(e.x, e.y, e.radius);
        }

        // Connect craters & spawns with curved canyon passes (breaching crater rims naturally)
        int connections = rand.random(roomseq.size, roomseq.size + 4);
        for(int i = 0; i < connections; i++){
            roomseq.random(rand).connect(roomseq.random(rand));
        }
        for(Room room : roomseq){
            spawn.connect(room);
        }
        for(Room e : enemies){
            e.connect(spawn);
        }

        cells(1);
        distort(8f, 6f);

        // Guarantee solid lunar floor beneath player core & enemy spawns
        ensureDryFloor(spawn.x, spawn.y, 13, GalaxyBlocks.moonStone);
        for(Room e : enemies){
            ensureDryFloor(e.x, e.y, 11, GalaxyBlocks.lunarBasalt);
        }

        // Ensure lunar ice pockets primarily at high polar latitudes, & rare psionic rift pools
        float lat = sector != null && sector.tile != null && sector.tile.v != null ? Math.abs(sector.tile.v.y) : 0.4f;
        int icePatches = lat >= 0.58f ? 4 : (lat >= 0.35f ? 1 : 0);
        for(int i = 0; i < icePatches; i++){
            int ix = Mathf.clamp(spawn.x + rand.range(54), 24, width - 25);
            int iy = Mathf.clamp(spawn.y + rand.range(54), 24, height - 25);
            stampFloorPatch(ix, iy, rand.random(5, 8), GalaxyBlocks.lunarIce, seed + 501 + i * 19);
        }
        if(threat >= 0.45f){
            stampFloorPatch((int)halfW + rand.range(36), (int)halfH + rand.range(36), rand.random(5, 8), GalaxyBlocks.psionicPool, seed + 709);
        }

        // Guarantee usable moon-sand regolith pockets for Molten Regolith Electrolytic Smelters
        for(int i = 0; i < 3; i++){
            int mx = Mathf.clamp(spawn.x + rand.range(42), 24, width - 25);
            int my = Mathf.clamp(spawn.y + rand.range(42), 24, height - 25);
            stampFloorPatch(mx, my, rand.random(6, 9), GalaxyBlocks.moonSandFloor, seed + 613 + i * 29);
        }

        // HARDCORE LUNAR GEOLOGY:
        // Zero Copper, Lead, Tin, Coal, native Titanium, Oil, or Spores on Taiyin!
        // Native resources are strictly Ilmenite (FeTiO3 -> Fe + Ti + H2O), Highland Aluminum,
        // sparse meteoric Iron, KREEP Thorium (high-threat regions), Moon Sand, Polar Ice & Psionic Pools.
        ore(GalaxyBlocks.oreIlmenite, GalaxyBlocks.lunarBasalt, 3.3f, 0.81f);
        ore(GalaxyBlocks.oreIlmenite, GalaxyBlocks.moonCrater, 3.5f, 0.835f);
        ore(GalaxyBlocks.oreAluminum, GalaxyBlocks.moonStone, 3.6f, 0.845f);
        ore(GalaxyBlocks.oreIron, GalaxyBlocks.moonCrater, 4.4f, 0.895f);
        if(threat >= 0.40f){
            ore(Blocks.oreThorium, GalaxyBlocks.lunarBasalt, 3.9f, 0.865f);
        }

        // Guarantee starter lunar ISRU veins near player core (Ilmenite + Aluminum + sparse meteoric Iron)
        placeOrePatch(spawn.x - 12, spawn.y + 9, GalaxyBlocks.oreIlmenite, 4);
        placeOrePatch(spawn.x + 12, spawn.y - 8, GalaxyBlocks.oreAluminum, 3);
        placeOrePatch(spawn.x + 10, spawn.y + 12, GalaxyBlocks.oreIron, 2);

        // Seal unreachable isolated pockets & darken deep mountain interiors (non-square silhouette)
        median(2);
        inverseFloodFill(tiles.getn(spawn.x, spawn.y));
        trimDark();

        // Remove invalid overlays on walls/liquids
        for(Tile tile : tiles){
            if(tile.solid() || !tile.floor().hasSurface()){
                tile.setOverlay(Blocks.air);
            }
        }

        // Place starter core loadout & enemy spawn markers
        Schematics.placeLaunchLoadout(spawn.x, spawn.y);
        for(Room e : enemies){
            tiles.getn(e.x, e.y).setOverlay(Blocks.spawn);
        }

        decoration(0.011f);
        scatterPsionicCrystalTrees(spawn.x, spawn.y, enemies);

        // Post-Serpulo baseline threat so procedural lunar sectors match endgame expedition pacing
        float scaledThreat = Mathf.clamp(0.45f + threat * 0.55f, 0.45f, 1.0f);
        state.rules.placeRangeCheck = false;
        state.rules.waves = true;
        state.rules.waveSpacing = Mathf.lerp(60f * 65f, 60f * 45f, scaledThreat);
        state.rules.winWave = Math.max(20, Math.round(20 + scaledThreat * 20));
        state.rules.spawns = Waves.generate(scaledThreat, new Rand(sId), false);
    }

    private void stampImpactCrater(int cx, int cy, int radius, boolean centralPeak, int noiseSeed){
        int outer = radius + 9;
        for(int dy = -outer; dy <= outer; dy++){
            for(int dx = -outer; dx <= outer; dx++){
                int tx = cx + dx, ty = cy + dy;
                if(!Structs.inBounds(tx, ty, width, height)) continue;
                float warp = Simplex.noise2d(noiseSeed, 3, 0.55f, 1f / 14f, tx, ty) * 4.5f - 2.25f;
                float d = Mathf.sqrt(dx * dx + dy * dy) + warp;
                Tile t = tiles.getn(tx, ty);

                if(d < radius * 0.76f){
                    // Sunken crater basin floor
                    t.setFloor((d < radius * 0.45f ? GalaxyBlocks.lunarBasalt : GalaxyBlocks.moonCrater).asFloor());
                    t.setBlock(Blocks.air);
                    if(centralPeak && d < radius * 0.20f){
                        t.setBlock(GalaxyBlocks.moonStoneWall);
                    }
                }else if(d >= radius * 0.84f && d <= radius * 1.08f){
                    // Raised jagged crater rim wall
                    float gapNoise = Simplex.noise2d(noiseSeed + 53, 2, 0.5f, 1f / 26f, tx, ty);
                    if(gapNoise > 0.32f){
                        t.setBlock(d < radius * 0.96f ? GalaxyBlocks.lunarBasaltWall : GalaxyBlocks.moonStoneWall);
                    }else{
                        t.setFloor(GalaxyBlocks.moonStone.asFloor());
                        t.setBlock(Blocks.air);
                    }
                }else if(d > radius * 1.08f && d < radius * 1.24f && !t.solid()){
                    // Outer ejecta blanket
                    t.setFloor((d < radius * 1.16f ? GalaxyBlocks.moonStone : GalaxyBlocks.moonSandFloor).asFloor());
                }
            }
        }
    }

    private void ensureDryFloor(int cx, int cy, int r, Block floor){
        for(int dy = -r; dy <= r; dy++){
            for(int dx = -r; dx <= r; dx++){
                if(dx * dx + dy * dy <= r * r){
                    Tile t = tiles.get(cx + dx, cy + dy);
                    if(t != null){
                        t.setBlock(Blocks.air);
                        if(t.floor().isLiquid) t.setFloor(floor.asFloor());
                    }
                }
            }
        }
    }

    private void stampFloorPatch(int cx, int cy, int r, Block floor, int noiseSeed){
        for(int dy = -r - 2; dy <= r + 2; dy++){
            for(int dx = -r - 2; dx <= r + 2; dx++){
                Tile t = tiles.get(cx + dx, cy + dy);
                if(t == null || t.solid()) continue;
                float n = Simplex.noise2d(noiseSeed, 2, 0.5f, 1f / 8f, cx + dx, cy + dy) * 3f - 1.5f;
                if(Mathf.sqrt(dx * dx + dy * dy) + n <= r){
                    t.setFloor(floor.asFloor());
                }
            }
        }
    }

    private void placeOrePatch(int cx, int cy, Block oreBlock, int radius){
        for(int dy = -radius; dy <= radius; dy++){
            for(int dx = -radius; dx <= radius; dx++){
                if(dx * dx + dy * dy <= radius * radius + rand.random(2)){
                    Tile t = tiles.get(cx + dx, cy + dy);
                    if(t != null && !t.solid() && !t.floor().isLiquid){
                        t.setOverlay(oreBlock);
                    }
                }
            }
        }
    }

    /**
     * Scatters sparse natural Psionic Crystal Tree clusters along the shores of
     * Psionic Pools in procedural lunar sectors, keeping spawns and narrow corridors clear.
     */
    private void scatterPsionicCrystalTrees(int spawnX, int spawnY, Seq<?> enemySpawns){
        Seq<Tile> candidates = new Seq<>();
        for(int y = 8; y < height - 8; y++){
            for(int x = 8; x < width - 8; x++){
                Tile t = tiles.getn(x, y);
                if(t.solid() || t.floor().isLiquid || t.overlay() != Blocks.air) continue;
                if(Mathf.within(x, y, spawnX, spawnY, 18f)) continue;

                boolean nearPool = false;
                for(int dy = -4; dy <= 4 && !nearPool; dy++){
                    for(int dx = -4; dx <= 4; dx++){
                        if(dx * dx + dy * dy > 16) continue;
                        Tile nt = tiles.get(x + dx, y + dy);
                        if(nt != null && nt.floor() == GalaxyBlocks.psionicPool){
                            nearPool = true;
                            break;
                        }
                    }
                }
                if(!nearPool) continue;

                // Ensure open ground around the tree so narrow paths never choke
                int openNeighbors = 0;
                for(int dy = -1; dy <= 1; dy++){
                    for(int dx = -1; dx <= 1; dx++){
                        if(dx == 0 && dy == 0) continue;
                        Tile nt = tiles.get(x + dx, y + dy);
                        if(nt != null && !nt.solid() && !nt.floor().isLiquid){
                            openNeighbors++;
                        }
                    }
                }
                if(openNeighbors >= 6){
                    candidates.add(t);
                }
            }
        }

        // Deterministic Fisher-Yates shuffle using sector Rand
        for(int i = candidates.size - 1; i > 0; i--){
            candidates.swap(i, rand.nextInt(i + 1));
        }
        int placed = 0;
        int maxTrees = 20;
        for(Tile t : candidates){
            if(placed >= maxTrees) break;
            if(t.solid() || t.overlay() != Blocks.air) continue;

            // Skip enemy spawn neighborhoods
            boolean nearEnemy = false;
            for(int i = 0; i < enemySpawns.size; i++){
                // Check via Blocks.spawn overlay in radius 14
                for(int dy = -14; dy <= 14 && !nearEnemy; dy += 2){
                    for(int dx = -14; dx <= 14; dx += 2){
                        Tile et = tiles.get(t.x + dx, t.y + dy);
                        if(et != null && et.overlay() == Blocks.spawn){
                            nearEnemy = true;
                            break;
                        }
                    }
                }
            }
            if(nearEnemy) continue;

            // Form natural 1-2 tree clusters with breathing room between clusters
            boolean tooClose = false;
            for(int dy = -2; dy <= 2 && !tooClose; dy++){
                for(int dx = -2; dx <= 2; dx++){
                    Tile nt = tiles.get(t.x + dx, t.y + dy);
                    if(nt != null && nt.block() == GalaxyBlocks.psionicCrystalTree){
                        tooClose = true;
                        break;
                    }
                }
            }
            if(tooClose) continue;

            t.setBlock(GalaxyBlocks.psionicCrystalTree);
            placed++;

            // 55% chance to grow a paired adjacent crystal tree so twin-beam harvesters can lock onto both beams
            if(placed < maxTrees && rand.chance(0.55f)){
                int dir = rand.nextInt(4);
                Tile pair = tiles.get(t.x + Geometry.d4x(dir), t.y + Geometry.d4y(dir));
                if(pair != null && !pair.solid() && !pair.floor().isLiquid && pair.overlay() == Blocks.air
                    && !Mathf.within(pair.x, pair.y, spawnX, spawnY, 18f)){
                    pair.setBlock(GalaxyBlocks.psionicCrystalTree);
                    placed++;
                }
            }
        }
    }
}
