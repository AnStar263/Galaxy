package galaxy.world.blocks.distribution;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.storage.*;
import mindustry.world.meta.*;

/**
 * 1x1 Undirected Mixed-Item Tassel Pipe ("无向混流管道").
 *
 * <ul>
 *   <li><b>Undirected auto-tiling &amp; per-side toggle</b>: zero rotation arrows, adapts seamlessly across
 *       6 connection topologies (isolated, dead-end, straight, corner, T-junction, cross) with click-to-toggle
 *       individual side isolation (matching {@link CopperHeatPipe}).</li>
 *   <li><b>Smart mixed-item demand routing (anti-clog, zero ping-pong)</b>: contiguous pipe tiles share a
 *       cached reverse-BFS shortest-path routing table per item type with 3-tier sink priority:
 *       Tier 1 (consumers: factories, turrets, generators, unit factories, projectors, launch pads)
 *       &gt; Tier 2 (storage &amp; logistics: cores, vaults, conveyors, bridges, routers)
 *       &gt; Tier 3 (disposal: incinerators, item voids). External sources are only accepted when a reachable
 *       sink exists, eliminating mixed-pipe head-of-line clogging.</li>
 *   <li><b>Tassel-stream flow VFX ("流苏式物品搬运特效")</b>: mixed items travel as braided silky
 *       multi-filament tassel streams curving smoothly along quadratic Bezier trajectories inside the glass
 *       channel, preserving strand lane &amp; wave phase across tiles with fading seam-bridging flow ribbons.</li>
 * </ul>
 */
public class UndirectedMixedItemPipe extends Block{
    // Maps 4-bit connection mask (E=1, N=2, W=4, S=8) to shape index [0..5]
    private static final int[] MASK_SHAPE = {
        0, // 0: isolated
        1, // 1: E
        1, // 2: N
        3, // 3: E+N
        1, // 4: W
        2, // 5: E+W
        3, // 6: N+W
        4, // 7: E+N+W (closed S)
        1, // 8: S
        3, // 9: E+S
        2, // 10: N+S
        4, // 11: E+N+S (closed W)
        3, // 12: W+S
        4, // 13: E+W+S (closed N)
        4, // 14: N+W+S (closed E)
        5  // 15: all 4
    };

    // Maps 4-bit connection mask (E=1, N=2, W=4, S=8) to CCW rotation in degrees
    private static final float[] MASK_ROT = {
        0f,   // 0: isolated
        0f,   // 1: E
        90f,  // 2: N
        0f,   // 3: N+E
        180f, // 4: W
        0f,   // 5: W+E
        90f,  // 6: N+W
        180f, // 7: W+N+E (T rotated 180)
        270f, // 8: S
        270f, // 9: S+E
        90f,  // 10: N+S
        90f,  // 11: N+E+S (T rotated 90)
        180f, // 12: W+S
        0f,   // 13: W+S+E (base T)
        270f, // 14: S+W+N (T rotated 270)
        0f    // 15: cross
    };

    private static final int ROUTE_REFRESH_TICKS = 8;
    private static final int WAVE_REFRESH_TICKS = 30;
    private static final int MAX_DRAINING_TRAILS = 24;
    /** Unified world-space silk ribbon length (~2.2 tiles) used across BOTH flowing and trapped states. */
    private static final float TRAIL_MAX_WORLD = 17.5f;
    private static final int TRAIL_MAX_PTS = 28;
    /** Base travel speed (tiles/second) of counter-flowing double-helix trapped ribbons. */
    private static final float BOUNCE_SPEED_TILES = 7.4f;
    /** Spatial double-helix wave amplitude (world units inside +/-2.0 Erekir glass channel) & spatial frequency. */
    private static final float HELIX_AMP = 1.32f;
    private static final float HELIX_K = 0.31875f; // ~2.46 tiles per full figure-8 S-wave cycle
    /** Inner face of the 8px Erekir armor end-wall (1.0 - 8/32 = 0.75). */
    private static final float WALL_BOUNCE_T = 0.76f;

    /** Electrophoresis outer-wall pulse speed (tiles/second) & periodic sweep interval (seconds). */
    private static final float EP_WAVE_SPEED = 11.0f;
    private static final float EP_WAVE_PERIOD = 2.6f;
    private static final float EP_WAVELENGTH = EP_WAVE_SPEED * EP_WAVE_PERIOD; // 28.6 tiles
    /** Active length behind the leading ion front covered by the 3-band electrophoresis packet (tiles). */
    private static final float EP_ACTIVE_SPAN = 2.85f;
    /** Outer pipe armor wall centerline offset (world units from tile center, aligns with blue induction collars). */
    private static final float EP_WALL_OFF = 2.85f;
    /** Outer 45-degree chamfer inset where two closed sides meet (world units). */
    private static final float EP_CHAMFER_INSET = 1.90f;
    /** Quadratic Bezier control coordinate for inner 45-degree collar fillets (world units). */
    private static final float EP_FILLET_CTRL = 2.70f;
    /** Single-threaded render-time scratch arrays for zero-GC electrophoresis quad strip rendering. */
    private static final float[] epX = new float[12];
    private static final float[] epY = new float[12];
    private static final float[] epD = new float[12];

    /** Monotonic topology counter bumped whenever any pipe joins, leaves, or toggles a side. */
    private static long topologyRevision = 1L;
    private static int packetSeqCounter = 1;

    public final TextureRegion[] regions = new TextureRegion[6];
    public final TextureRegion[] topRegions = new TextureRegion[6];
    public TextureRegion iconRegion;

    /** Maximum mixed item packets buffered per tile. */
    public int maxPacketsPerTile = 10;
    /** Maximum handoff throughput per pipe tile (items/second). */
    public float itemsPerSecond = 60f;
    /** Visual & physical packet travel speed (tiles/second). */
    public float travelTilesPerSecond = 12f;

    public UndirectedMixedItemPipe(String name){
        super(name);
        size = 1;
        update = true;
        rotate = false;
        solid = false;
        underBullets = true;
        floating = true;
        hasItems = true;
        hasPower = true;
        consumesPower = true;
        outputsPower = false;
        conductivePower = true;
        connectedPower = true;
        enableDrawStatus = false;
        clipSize = 48f;
        itemCapacity = maxPacketsPerTile;
        unloadable = true;
        group = BlockGroup.transportation;
        priority = TargetPriority.transport;
        canOverdrive = true;
        configurable = true;
        saveConfig = true;
        copyConfig = false;
        noUpdateDisabled = false;
        envEnabled = Env.any;
        envDisabled = Env.none;
        buildType = UndirectedMixedItemPipeBuild::new;

        config(Integer.class, (UndirectedMixedItemPipeBuild build, Integer mask) -> {
            build.setBlockedMask(mask == null ? 0 : (mask & 0xF));
        });
        configClear((UndirectedMixedItemPipeBuild build) -> build.setBlockedMask(0));
    }

    @Override
    public void init(){
        itemCapacity = maxPacketsPerTile;
        super.init();
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.itemsMoved, itemsPerSecond, StatUnit.itemsSecond);
    }

    @Override
    public void load(){
        super.load();
        iconRegion = Core.atlas.find(name);
        for(int i = 0; i < 6; i++){
            regions[i] = Core.atlas.find(name + "-" + i);
            topRegions[i] = Core.atlas.find(name + "-top-" + i);
        }
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{iconRegion != null && iconRegion.found() ? iconRegion : regions[2]};
    }

    @Override
    public boolean outputsItems(){
        return true;
    }

    public static void bumpTopology(){
        topologyRevision++;
    }

    /**
     * Eagerly loads all nested runtime helper classes at mod init so replacing the mod JAR on disk
     * while the client is running never causes a lazy {@code ClassNotFoundException}.
     */
    public static void preloadClasses(){
        Class<?>[] preload = {
            UndirectedMixedItemPipe.class,
            UndirectedMixedItemPipeBuild.class,
            PipePacket.class,
            FlowRibbon.class,
            PipeNetwork.class,
            PipeNetwork.ItemRoute.class
        };
        if(preload.length == 0) Log.debug("No pipe classes preloaded");
    }

    public static boolean canVisuallyConnectBlock(Block otherBlock){
        if(otherBlock == null) return false;
        return otherBlock instanceof UndirectedMixedItemPipe
            || otherBlock.hasItems
            || otherBlock instanceof Incinerator
            || otherBlock instanceof ItemIncinerator
            || otherBlock instanceof mindustry.world.blocks.sandbox.ItemVoid
            || otherBlock instanceof mindustry.world.blocks.sandbox.ItemSource
            || otherBlock instanceof Sorter
            || otherBlock instanceof Junction
            || otherBlock instanceof StackRouter
            || otherBlock instanceof OverflowGate;
    }

    /**
     * Classifies an adjacent external building as a sink priority tier from a pipe's perspective:
     * <ul>
     *   <li>0 = never a valid output sink (e.g., conveyor/duct pointing directly INTO this pipe, or drill/item-source)</li>
     *   <li>1 = true consumer (factories, turrets, generators, unit factories, reconstructors, projectors, launch pads)</li>
     *   <li>2 = storage or logistics forwarding (cores, vaults, conveyors pointing away, bridges, routers, sorters, junctions)</li>
     *   <li>3 = disposal (incinerators, item voids)</li>
     * </ul>
     */
    public static byte classifyExternalSinkTier(int dirFromPipe, Building nb){
        if(nb == null || nb.block == null || nb instanceof UndirectedMixedItemPipeBuild) return 0;
        Block b = nb.block;

        // Pure producers that never take items as inputs
        if(b instanceof Drill || b instanceof mindustry.world.blocks.sandbox.ItemSource) return 0;

        // Disposal blocks receive overflow last (note: Incinerator/ItemVoid have hasItems == false)
        if(b instanceof Incinerator || b instanceof ItemIncinerator || b instanceof mindustry.world.blocks.sandbox.ItemVoid){
            return 3;
        }

        // Directional belt/duct facing directly INTO this pipe -> input only, never output back into it
        if((b instanceof Conveyor || b instanceof Duct || b instanceof StackConveyor) && b.rotate){
            int opp = (dirFromPipe + 2) & 3;
            if(nb.rotation == opp) return 0;
            return 2;
        }

        // Storage & general transport blocks receive items after active consumers
        // (note: Sorter, Junction, StackRouter also have hasItems == false)
        if(b instanceof CoreBlock
            || b instanceof StorageBlock
            || b instanceof Router
            || b instanceof StackRouter
            || b instanceof Junction
            || b instanceof OverflowGate
            || b instanceof Sorter
            || b instanceof ItemBridge
            || b instanceof MassDriver
            || b instanceof DuctRouter
            || b instanceof DuctBridge
            || b instanceof OverflowDuct
            || b instanceof DirectionalUnloader
            || b instanceof Unloader){
            return 2;
        }

        if(!b.hasItems) return 0;

        // All remaining item-accepting blocks (Crafters, Turrets, Generators, UnitFactories,
        // Reconstructors, Projectors, LaunchPads, modded factories/turrets) are Priority-1 consumers.
        return 1;
    }

    public static int computePlanConnectMask(BuildPlan plan, Eachable<BuildPlan> list){
        if(plan == null || plan.tile() == null) return 0;
        Tile tile = plan.tile();

        BuildPlan[] planned = new BuildPlan[4];
        arc.func.Boolf<BuildPlan> scanner = other -> {
            if(other == null || other.breaking || other == plan) return false;
            for(int d = 0; d < 4; d++){
                int nx = plan.x + Geometry.d4x(d);
                int ny = plan.y + Geometry.d4y(d);
                int halfLow = (other.block.size - 1) / 2;
                int halfHigh = other.block.size / 2;
                if(nx >= other.x - halfLow && nx <= other.x + halfHigh
                    && ny >= other.y - halfLow && ny <= other.y + halfHigh){
                    planned[d] = other;
                }
            }
            return false;
        };

        Block.findPlan(list, plan.x, plan.y, plan.block.size + 2, scanner);
        list.each(scanner::get);

        int selfBlocked = plan.config instanceof Integer m ? (m & 0xF) : 0;
        int mask = 0;
        for(int d = 0; d < 4; d++){
            if((selfBlocked & (1 << d)) != 0) continue;
            if(planned[d] != null){
                BuildPlan p = planned[d];
                int opp = (d + 2) & 3;
                int otherBlocked = (p.block instanceof UndirectedMixedItemPipe && p.config instanceof Integer om) ? (om & 0xF) : 0;
                if((otherBlocked & (1 << opp)) != 0) continue;
                if(canVisuallyConnectBlock(p.block)){
                    mask |= (1 << d);
                }
            }else{
                Building worldNb = tile.nearbyBuild(d);
                if(worldNb != null && Vars.player != null && worldNb.team == Vars.player.team()
                    && canVisuallyConnectBlock(worldNb.block)){
                    int opp = (d + 2) & 3;
                    if(worldNb instanceof UndirectedMixedItemPipeBuild ub && ub.isSideBlocked(opp)) continue;
                    mask |= (1 << d);
                }
            }
        }
        return mask;
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        int mask = computePlanConnectMask(plan, list) & 0xF;
        int shape = MASK_SHAPE[mask];
        float rot = MASK_ROT[mask];
        float pa = Draw.getColorAlpha();

        Draw.color(Color.white, pa);
        Draw.rect(regions[shape], plan.drawx(), plan.drawy(), rot);
        if(topRegions[shape].found()){
            Draw.rect(topRegions[shape], plan.drawx(), plan.drawy(), rot);
        }
        Draw.color();
    }

    // =========================================================================
    // In-transit item packet & fading tassel flow ribbon
    // =========================================================================

    public static final class PipePacket{
        public Item item;
        public byte fromDir = -1;
        public byte toDir = -1;
        public float progress = 0f;
        /** Cumulative tile hops since entry, ensuring C1-continuous wave phase across seams. */
        public int hops = 0;
        /** Prevents double-stepping a packet within the same tick when handed to an un-updated neighbor. */
        public long lastUpdatedTick = -1L;
        /** Lateral silk strand offset in [-1, 1] inside the glass bore. */
        public float lane = 0f;
        /** Continuous wave phase preserved across pipe hops for smooth tassel flow. */
        public float phase = 0f;
        /** ID of external building that injected this item (prevents immediate self-return). */
        public int sourceId = -1;
        public boolean waiting = false;
        /** True while queued at exit (t=1.0) against a full downstream pipe (0 net flow). */
        public boolean blockedAtExit = false;
        /** True once delivered to an external sink so upstream linked ribbons finish gliding in. */
        public boolean exitedToSink = false;
        /** True if host pipe was destroyed or item manually extracted. */
        public boolean removed = false;
        /** Incremented on every bounce/reversal so older directional ribbons detach cleanly. */
        public int bounceEpoch = 0;
        /** Smoothly interpolated [0..1] blend between streamline flow (0) and wide double-helix (1). */
        public float helixBlend = 0f;
        /** Brief [0..1] soft shimmer pulse when crossing opposing ribbons or U-turning at caps. */
        public float bounceGlow = 0f;
        /** Deterministic per-packet speed multiplier for smooth organic phasing. */
        public float bounceSpeedMul = 1f;
        /** Semicircular U-turn state at end-caps / ports for smooth figure-8 loop reversals. */
        public boolean inUTurn = false;
        public float uTurnT = 0f;
        public float uTurnBaseT = 0.54f;
        public float uTurnBaseX = 0f, uTurnBaseY = 0f;
        public float uTurnFwdX = 0f, uTurnFwdY = 1f;
        public float uTurnNormX = -1f, uTurnNormY = 0f;
        public float uTurnLatIn = 0f;
        public float uTurnBow = 0f;
        public float uTurnReach = 1.65f;
        /** Unified world-space continuous ribbon trail preserved across ALL states & tile seams! */
        public float[] trailX;
        public float[] trailY;
        public int trailCount = 0;
    }

    /** Lightweight draining tail left ONLY when a packet exits into an external sink (reuses packet's trail arrays). */
    private static final class FlowRibbon{
        Item item;
        float[] trailX;
        float[] trailY;
        int trailCount;
        float maxWorldLen;
        float glow;
    }

    // =========================================================================
    // Shared Connected-Component Routing Network
    // =========================================================================

    public static final class PipeNetwork{
        public final long topoRev;
        public final mindustry.game.Team team;
        public final Seq<UndirectedMixedItemPipeBuild> nodes = new Seq<>();
        public int[][] pipeAdj;
        public Building[][] extAdj;
        public byte[][] extTier;

        private final IntMap<ItemRoute> routes = new IntMap<>();
        private final LongMap<ItemRoute> excludedRoutes = new LongMap<>();
        private final IntQueue bfsQueue = new IntQueue();
        private final IntQueue waveQueue = new IntQueue();
        private int[] extPortNodes;
        private byte[] extPortDirs;
        private byte[] extPortTiers;
        private int extPortCount;

        /** BFS hop distance from nearest external power feed point (tiles), driving outer-wall electrophoresis VFX. */
        public int[] waveDist;
        /** Continuous traveling electrophoresis wave head (tiles), phase-locked across all tiles in this network. */
        public float waveHead;
        private long lastWaveClockTick = -1L;
        private long waveRefreshTick = -999L;
        private int waveSeedHash = 0;

        private static final class ItemRoute{
            long computedTick = -999L;
            byte[] nextHop;
            boolean hasAnySink;
            final IntSet seededSinks = new IntSet(4);
        }

        public PipeNetwork(long topoRev, mindustry.game.Team team){
            this.topoRev = topoRev;
            this.team = team;
            this.waveHead = wrapWaveMod((Time.time / 60f) * EP_WAVE_SPEED, EP_WAVELENGTH);
        }

        public void tickPowerWave(float efficiency){
            if(Vars.headless || efficiency <= 0.001f) return;
            long now = Vars.state != null ? Vars.state.updateId : -1L;
            if(now >= 0L && lastWaveClockTick == now) return;
            lastWaveClockTick = now;
            waveHead += (EP_WAVE_SPEED / 60f) * Time.delta * Mathf.clamp(efficiency);
            if(waveHead >= EP_WAVELENGTH){
                waveHead = wrapWaveMod(waveHead, EP_WAVELENGTH);
            }
        }

        /**
         * Lazily computes a cached BFS hop-distance field from all direct external power feed points
         * so outer-wall electrophoresis waves launch smoothly from connected power nodes/sources and
         * propagate continuously across every connected branch.
         */
        public void ensurePowerWave(){
            if(Vars.headless) return;
            int n = nodes.size;
            if(n == 0) return;

            long now = Vars.state != null ? Vars.state.updateId : 0L;
            if(waveDist != null && waveDist.length == n && now - waveRefreshTick < WAVE_REFRESH_TICKS && waveRefreshTick >= 0L){
                return;
            }
            waveRefreshTick = now;

            waveQueue.clear();
            int hash = 0x9e3779b9;
            int fallbackIdx = 0;
            int fallbackPos = Integer.MAX_VALUE;

            for(int i = 0; i < n; i++){
                UndirectedMixedItemPipeBuild p = nodes.get(i);
                if(p == null || !p.isValid()) continue;
                if(p.tile != null){
                    int posKey = (p.tile.y << 16) | (p.tile.x & 0xFFFF);
                    if(posKey < fallbackPos){
                        fallbackPos = posKey;
                        fallbackIdx = i;
                    }
                }
                if(p.isDirectPowerFeed(this)){
                    waveQueue.addLast(i);
                    hash = hash * 31 + (i + 1);
                }
            }

            if(waveQueue.isEmpty()){
                waveQueue.addLast(fallbackIdx);
                hash = hash * 31 + (fallbackIdx + 1) + 0x517cc1b7;
            }

            if(waveDist != null && waveDist.length == n && hash == waveSeedHash){
                return;
            }
            waveSeedHash = hash;

            if(waveDist == null || waveDist.length != n){
                waveDist = new int[n];
            }
            java.util.Arrays.fill(waveDist, -1);

            int seedCount = waveQueue.size;
            for(int k = 0; k < seedCount; k++){
                int u = waveQueue.removeFirst();
                if(waveDist[u] == -1){
                    waveDist[u] = 0;
                    waveQueue.addLast(u);
                }
            }

            while(!waveQueue.isEmpty()){
                int u = waveQueue.removeFirst();
                int nextDist = waveDist[u] + 1;
                int[] adj = pipeAdj[u];
                for(int d = 0; d < 4; d++){
                    int v = adj[d];
                    if(v >= 0 && waveDist[v] == -1){
                        waveDist[v] = nextDist;
                        waveQueue.addLast(v);
                    }
                }
            }
        }

        public void buildGraph(){
            int n = nodes.size;
            pipeAdj = new int[n][4];
            extAdj = new Building[n][4];
            extTier = new byte[n][4];

            IntSeq portNodeBuf = new IntSeq();
            ByteSeq portDirBuf = new ByteSeq();
            ByteSeq portTierBuf = new ByteSeq();

            for(int i = 0; i < n; i++){
                UndirectedMixedItemPipeBuild p = nodes.get(i);
                for(int d = 0; d < 4; d++){
                    pipeAdj[i][d] = -1;
                    if(p.isSideBlocked(d) || p.tile == null) continue;
                    Building nb = p.tile.nearbyBuild(d);
                    if(nb == null || !nb.isValid() || nb.team != team) continue;
                    if(nb instanceof UndirectedMixedItemPipeBuild otherPipe){
                        if(otherPipe.net == this && !otherPipe.isSideBlocked((d + 2) & 3)){
                            pipeAdj[i][d] = otherPipe.netIndex;
                        }
                    }else{
                        byte tier = classifyExternalSinkTier(d, nb);
                        if(tier > 0){
                            extAdj[i][d] = nb;
                            extTier[i][d] = tier;
                            portNodeBuf.add(i);
                            portDirBuf.add((byte)d);
                            portTierBuf.add(tier);
                        }
                    }
                }
            }

            extPortCount = portNodeBuf.size;
            extPortNodes = portNodeBuf.toArray();
            extPortDirs = portDirBuf.toArray();
            extPortTiers = portTierBuf.toArray();
        }

        public void invalidateItem(Item item){
            if(item == null) return;
            ItemRoute r = routes.get(item.id);
            if(r != null){
                r.computedTick = -999L;
            }
            if(excludedRoutes.size > 0){
                int idMask = item.id & 0xFFFF;
                for(LongMap.Entry<ItemRoute> e : excludedRoutes.entries()){
                    if((e.key & 0xFFFFL) == idMask && e.value != null){
                        e.value.computedTick = -999L;
                    }
                }
            }
        }

        private ItemRoute getOrComputeRoute(Item item, int excludeSourceId){
            ItemRoute base = computeOrFetchRoute(item, -1, routes.get(item.id), true);
            if(excludeSourceId < 0 || !base.hasAnySink || !base.seededSinks.contains(excludeSourceId)){
                return base;
            }
            long key = (((long)excludeSourceId) << 16) | (item.id & 0xFFFFL);
            return computeOrFetchRoute(item, excludeSourceId, excludedRoutes.get(key), false);
        }

        private ItemRoute computeOrFetchRoute(Item item, int excludeSourceId, ItemRoute existing, boolean storeBase){
            long now = Vars.state != null ? Vars.state.updateId : 0L;
            ItemRoute route = existing;
            if(route == null){
                route = new ItemRoute();
                route.nextHop = new byte[nodes.size];
                if(storeBase){
                    routes.put(item.id, route);
                }else{
                    long key = (((long)excludeSourceId) << 16) | (item.id & 0xFFFFL);
                    excludedRoutes.put(key, route);
                }
            }else if(route.nextHop.length != nodes.size){
                route.nextHop = new byte[nodes.size];
                route.computedTick = -999L;
            }

            if(now - route.computedTick < ROUTE_REFRESH_TICKS && route.computedTick >= 0L){
                return route;
            }

            route.computedTick = now;
            byte[] hops = route.nextHop;
            java.util.Arrays.fill(hops, (byte)-1);
            route.hasAnySink = false;
            route.seededSinks.clear();

            if(extPortCount == 0) return route;

            // Pass 1: find best (lowest) priority tier that currently accepts this item (excluding source building)
            byte bestTier = 99;

            for(int i = 0; i < extPortCount; i++){
                int u = extPortNodes[i];
                int d = extPortDirs[i];
                Building sink = extAdj[u][d];
                if(sink == null || !sink.isValid() || !sink.enabled || sink.team != team) continue;
                if(excludeSourceId >= 0 && sink.id() == excludeSourceId) continue;
                UndirectedMixedItemPipeBuild pipe = nodes.get(u);
                if(!pipe.hasDrivePower() || !sink.acceptItem(pipe, item)) continue;

                route.hasAnySink = true;
                byte tier = extPortTiers[i];
                if(tier < bestTier){
                    bestTier = tier;
                }
            }

            if(!route.hasAnySink) return route;

            // Pass 2: multi-source reverse BFS seeded from all accepting ports of bestTier
            // with gentle periodic start-offset rotation for even load balancing across equidistant sinks.
            bfsQueue.clear();
            int rot = extPortCount > 1 ? (int)((now / ROUTE_REFRESH_TICKS) % extPortCount) : 0;
            for(int k = 0; k < extPortCount; k++){
                int i = (k + rot) % extPortCount;
                if(extPortTiers[i] != bestTier) continue;
                int u = extPortNodes[i];
                int d = extPortDirs[i];
                Building sink = extAdj[u][d];
                if(sink == null || !sink.isValid() || !sink.enabled || sink.team != team) continue;
                if(excludeSourceId >= 0 && sink.id() == excludeSourceId) continue;
                UndirectedMixedItemPipeBuild pipe = nodes.get(u);
                if(!pipe.hasDrivePower() || !sink.acceptItem(pipe, item)) continue;

                route.seededSinks.add(sink.id());
                if(hops[u] == -1){
                    hops[u] = (byte)(4 + d);
                    bfsQueue.addLast(u);
                }
            }

            while(!bfsQueue.isEmpty()){
                int u = bfsQueue.removeFirst();
                int[] adj = pipeAdj[u];
                for(int d = 0; d < 4; d++){
                    int v = adj[d];
                    if(v >= 0 && hops[v] == -1 && nodes.get(v).hasDrivePower()){
                        hops[v] = (byte)((d + 2) & 3);
                        bfsQueue.addLast(v);
                    }
                }
            }

            return route;
        }

        /**
         * Returns true if at least one sink on this network (other than {@code excludeSourceId})
         * can currently accept {@code item}. Prevents backed-up items from clogging mixed pipes.
         */
        public boolean hasSinkFor(Item item, int excludeSourceId){
            if(item == null) return false;
            return getOrComputeRoute(item, excludeSourceId).hasAnySink;
        }

        /**
         * Returns next hop from pipe {@code nodeIdx}:
         * <ul>
         *   <li>{@code 0..3}: forward to adjacent pipe in direction {@code hop}</li>
         *   <li>{@code 4..7}: deliver to external sink in direction {@code hop - 4}</li>
         *   <li>{@code -1}: no valid route currently available</li>
         * </ul>
         */
        public byte getNextHop(int nodeIdx, Item item, int excludeSourceId){
            if(item == null || nodeIdx < 0 || nodeIdx >= nodes.size) return -1;
            ItemRoute route = getOrComputeRoute(item, excludeSourceId);
            if(!route.hasAnySink) return -1;
            return route.nextHop[nodeIdx];
        }
    }

    // =========================================================================
    // Building Implementation
    // =========================================================================

    public class UndirectedMixedItemPipeBuild extends Building{
        public int connectMask = 0;
        /** Bitmask of manually disconnected sides (E=1, N=2, W=4, S=8). */
        public int blockedMask = 0;

        public final Seq<PipePacket> packets = new Seq<>(8);
        private final Seq<FlowRibbon> ribbons = new Seq<>(MAX_DRAINING_TRAILS);
        private float transferBudget = 1f;
        private boolean needsPacketRebuild = false;
        /** Smoothly interpolated [0..1] energized state for outer-wall electrophoresis & stalled-item dimming. */
        public float powerSmooth = 0f;

        PipeNetwork net;
        int netIndex = -1;

        /** Returns true when this pipe is enabled and has electric drive power. */
        public boolean hasDrivePower(){
            return enabled && (!block.hasPower || efficiency > 0.001f);
        }

        /**
         * Conducts power seamlessly to adjacent UndirectedMixedItemPipe tiles as well as power nodes,
         * generators, batteries, and other conductive blocks, without acting as an unintended power
         * bridge between regular adjacent non-conductive factories or turrets.
         */
        @Override
        public boolean conductsTo(Building other){
            if(!super.conductsTo(other) || other == null || other.block == null) return false;
            return other instanceof UndirectedMixedItemPipeBuild
                || other.block.outputsPower
                || !other.block.consumesPower
                || other.block.conductivePower;
        }

        boolean isDirectPowerFeed(PipeNetwork currentNet){
            if(power != null && !power.links.isEmpty()) return true;
            if(tile != null){
                for(int d = 0; d < 4; d++){
                    Building nb = tile.nearbyBuild(d);
                    if(nb == null || !nb.isValid() || nb.team != team || nb.power == null) continue;
                    if(nb instanceof UndirectedMixedItemPipeBuild otherPipe){
                        if(otherPipe.net != currentNet && otherPipe.hasDrivePower()){
                            return true;
                        }
                    }else if(conductsTo(nb) && nb.conductsTo(this)){
                        return true;
                    }
                }
            }
            return false;
        }

        public boolean isSideBlocked(int dir){
            return (blockedMask & (1 << (dir & 3))) != 0;
        }

        public boolean isConnectedTo(Building other){
            if(other == null || tile == null) return false;
            for(int d = 0; d < 4; d++){
                if(tile.nearbyBuild(d) == other){
                    if(isSideBlocked(d)) continue;
                    if(other instanceof UndirectedMixedItemPipeBuild ub && ub.isSideBlocked((d + 2) & 3)){
                        continue;
                    }
                    return true;
                }
            }
            return false;
        }

        private int findDirectionOf(Building neighbor){
            if(neighbor == null || tile == null) return -1;
            for(int d = 0; d < 4; d++){
                if(tile.nearbyBuild(d) == neighbor && !isSideBlocked(d)){
                    if(neighbor instanceof UndirectedMixedItemPipeBuild ub && ub.isSideBlocked((d + 2) & 3)){
                        continue;
                    }
                    return d;
                }
            }
            return -1;
        }

        public int getPotentialConnectMask(){
            if(tile == null) return 0;
            int mask = 0;
            for(int d = 0; d < 4; d++){
                Building other = tile.nearbyBuild(d);
                if(other != null && other.team == team && canVisuallyConnectBlock(other.block)){
                    mask |= (1 << d);
                }
            }
            return mask;
        }

        public void refreshConnectMask(){
            if(tile == null){
                connectMask = 0;
                return;
            }
            int mask = 0;
            for(int d = 0; d < 4; d++){
                if(isSideBlocked(d)) continue;
                Building other = tile.nearbyBuild(d);
                if(other != null && other.team == team && canVisuallyConnectBlock(other.block)){
                    if(other instanceof UndirectedMixedItemPipeBuild ub && ub.isSideBlocked((d + 2) & 3)){
                        continue;
                    }
                    mask |= (1 << d);
                }
            }
            connectMask = mask;
        }

        public void setBlockedMask(int newMask){
            int masked = newMask & 0xF;
            if(blockedMask == masked) return;
            blockedMask = masked;
            bumpTopology();
            refreshConnectMask();
            for(int d = 0; d < 4; d++){
                Building nb = tile != null ? tile.nearbyBuild(d) : null;
                if(nb instanceof UndirectedMixedItemPipeBuild ub && ub.team == team){
                    ub.refreshConnectMask();
                }
            }
        }

        private void toggleSide(int dir){
            int bit = 1 << (dir & 3);
            int opp = (dir + 2) & 3;
            Building nb = tile != null ? tile.nearbyBuild(dir) : null;
            boolean nbBlocks = nb instanceof UndirectedMixedItemPipeBuild ub && ub.team == team && ub.isSideBlocked(opp);
            boolean currentlyConnected = !isSideBlocked(dir) && !nbBlocks;

            if(currentlyConnected){
                configure(blockedMask | bit);
            }else{
                if(isSideBlocked(dir)){
                    configure(blockedMask & ~bit);
                }
                if(nbBlocks){
                    UndirectedMixedItemPipeBuild ub = (UndirectedMixedItemPipeBuild)nb;
                    ub.configure(ub.blockedMask & ~(1 << opp));
                }
            }
        }

        public PipeNetwork ensureNetwork(){
            if(net != null && net.topoRev == topologyRevision){
                return net;
            }
            PipeNetwork built = new PipeNetwork(topologyRevision, team);
            Seq<UndirectedMixedItemPipeBuild> queue = new Seq<>();
            this.net = built;
            this.netIndex = 0;
            built.nodes.add(this);
            queue.add(this);

            int head = 0;
            while(head < queue.size){
                UndirectedMixedItemPipeBuild curr = queue.get(head++);
                if(curr.tile == null) continue;
                for(int d = 0; d < 4; d++){
                    if(curr.isSideBlocked(d)) continue;
                    Building nb = curr.tile.nearbyBuild(d);
                    if(nb instanceof UndirectedMixedItemPipeBuild next
                        && next.isValid()
                        && next.team == team
                        && next.net != built
                        && !next.isSideBlocked((d + 2) & 3)){
                        next.net = built;
                        next.netIndex = built.nodes.size;
                        built.nodes.add(next);
                        queue.add(next);
                    }
                }
            }

            built.buildGraph();
            return built;
        }

        // ---- Item I/O & Internal Packet Handoff ----

        boolean canAcceptInternal(){
            return hasDrivePower() && packets.size < maxPacketsPerTile && items.total() < maxPacketsPerTile;
        }

        void acceptInternalPacket(PipePacket pkt){
            if(pkt.toDir < 0){
                byte hop = ensureNetwork().getNextHop(netIndex, pkt.item, pkt.sourceId);
                if(hop >= 0){
                    pkt.toDir = (byte)(hop & 3);
                }
            }
            packets.add(pkt);
            items.add(pkt.item, 1);
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            if(!hasDrivePower() || item == null) return false;
            if(packets.size >= maxPacketsPerTile || items.total() >= maxPacketsPerTile) return false;

            if(source instanceof UndirectedMixedItemPipeBuild){
                return isConnectedTo(source);
            }

            // External source: must touch an unblocked side AND have at least one reachable sink
            // for this item so a backed-up material never jams other items in the mixed pipe!
            if(source != null && findDirectionOf(source) < 0) return false;
            PipeNetwork network = ensureNetwork();
            int srcId = resolveExcludeSourceId(source);
            return network.hasSinkFor(item, srcId);
        }

        private int resolveExcludeSourceId(Building source){
            if(source == null || source instanceof UndirectedMixedItemPipeBuild) return -1;
            // If an Unloader pulls from an adjacent Core/Vault that also touches this pipe network,
            // exclude that storage building so items never loop Unloader -> Pipe -> same Core/Vault.
            if(source instanceof Unloader.UnloaderBuild || source instanceof DirectionalUnloader.DirectionalUnloaderBuild){
                if(source.proximity != null){
                    for(Building nb : source.proximity){
                        if(nb != null && nb != this && nb.team == team
                            && (nb instanceof CoreBlock.CoreBuild || nb instanceof StorageBlock.StorageBuild)){
                            return nb.id();
                        }
                    }
                }
            }
            return source.id();
        }

        @Override
        public void handleItem(Building source, Item item){
            if(item == null) return;
            PipePacket pkt = new PipePacket();
            pkt.item = item;
            pkt.fromDir = (byte)findDirectionOf(source);
            pkt.toDir = -1;
            pkt.progress = 0f;
            // Deterministically stagger silk strand lanes by item type + rolling sequence
            // so mixed items naturally weave side-by-side into braided tassel ribbons
            int seq = packetSeqCounter++;
            float itemBias = (((item.id * 5) % 7) - 3f) / 4.2f; // [-0.71..+0.71]
            float seqJitter = (((seq * 3) % 5) - 2f) * 0.14f;   // [-0.28..+0.28]
            pkt.lane = Mathf.clamp(itemBias + seqJitter, -0.92f, 0.92f);
            pkt.phase = ((item.id * 1.37f) + (seq * 0.83f)) % Mathf.PI2;
            pkt.bounceSpeedMul = 0.86f + 0.28f * ((seq * 7) % 11) / 10f;
            pkt.sourceId = resolveExcludeSourceId(source);
            pkt.waiting = false;
            pkt.blockedAtExit = false;
            pkt.helixBlend = 0f;
            pkt.lastUpdatedTick = Vars.state != null ? Vars.state.updateId : -1L;
            byte initHop = ensureNetwork().getNextHop(netIndex, item, pkt.sourceId);
            if(initHop >= 0){
                pkt.toDir = (byte)(initHop & 3);
            }
            initEntryTrail(pkt);

            packets.add(pkt);
            items.add(item, 1);
        }

        @Override
        public int acceptStack(Item item, int amount, Teamc source){
            // Match vanilla Conveyor/Duct: no manual click-drop stack dumping into 1x1 pipes
            return 0;
        }

        @Override
        public int removeStack(Item item, int amount){
            if(amount <= 0) return 0;
            int removed = super.removeStack(item, amount);
            if(removed > 0){
                int toDrop = removed;
                for(int i = packets.size - 1; i >= 0 && toDrop > 0; i--){
                    PipePacket p = packets.get(i);
                    if(p.item == item){
                        p.removed = true;
                        packets.remove(i);
                        toDrop--;
                    }
                }
            }
            return removed;
        }

        private void rebuildPacketsFromItems(){
            for(int i = 0; i < packets.size; i++){
                packets.get(i).removed = true;
            }
            packets.clear();
            if(items == null || items.total() == 0) return;
            items.each((item, amount) -> {
                int count = Math.min(amount, maxPacketsPerTile - packets.size);
                for(int i = 0; i < count; i++){
                    PipePacket pkt = new PipePacket();
                    pkt.item = item;
                    byte initDir = pickBounceForwardDir((byte)-1);
                    pkt.toDir = initDir;
                    pkt.fromDir = (byte)((initDir + 2) & 3);
                    pkt.progress = 0.30f + 0.40f * ((i + 0.5f) / Math.max(1, count));
                    int seq = packetSeqCounter++;
                    pkt.lane = Mathf.clamp((((item.id * 5) % 7) - 3f) / 4.2f, -0.85f, 0.85f);
                    pkt.phase = ((item.id * 1.37f) + (seq * 0.83f)) % Mathf.PI2;
                    pkt.bounceSpeedMul = 0.86f + 0.28f * ((seq * 7) % 11) / 10f;
                    pkt.sourceId = -1;
                    pkt.waiting = true;
                    pkt.helixBlend = 1f;
                    packets.add(pkt);
                }
            });
        }

        /** Hands a packet's live world-space silk trail into a smooth draining tail when entering an external sink. */
        private void emitDrainingTrail(PipePacket pkt){
            if(Vars.headless || pkt == null || pkt.item == null || pkt.trailX == null || pkt.trailCount < 2) return;
            if(ribbons.size >= MAX_DRAINING_TRAILS){
                ribbons.remove(0);
            }
            FlowRibbon r = new FlowRibbon();
            r.item = pkt.item;
            r.trailX = pkt.trailX;
            r.trailY = pkt.trailY;
            r.trailCount = pkt.trailCount;
            r.maxWorldLen = TRAIL_MAX_WORLD;
            r.glow = pkt.bounceGlow;
            pkt.trailX = null;
            pkt.trailY = null;
            pkt.trailCount = 0;
            ribbons.add(r);
        }

        private void trimTrailToLength(float[] tx, float[] ty, int count, float maxLen, FlowRibbon outRibbon, PipePacket outPkt){
            float acc = 0f;
            int newCount = count;
            for(int k = 1; k < count; k++){
                float d = Mathf.dst(tx[k - 1], ty[k - 1], tx[k], ty[k]);
                if(acc + d >= maxLen && d > 0.001f){
                    float frac = Math.max(0f, (maxLen - acc) / d);
                    tx[k] = Mathf.lerp(tx[k - 1], tx[k], frac);
                    ty[k] = Mathf.lerp(ty[k - 1], ty[k], frac);
                    newCount = k + 1;
                    break;
                }
                acc += d;
            }
            if(outRibbon != null) outRibbon.trailCount = newCount;
            if(outPkt != null) outPkt.trailCount = newCount;
        }

        private UndirectedMixedItemPipeBuild getConnectedPipe(int dir){
            if(tile == null || dir < 0 || dir > 3 || isSideBlocked(dir)) return null;
            Building nb = tile.nearbyBuild(dir);
            if(nb instanceof UndirectedMixedItemPipeBuild nextPipe
                && nextPipe.isValid() && nextPipe.team == team
                && !nextPipe.isSideBlocked((dir + 2) & 3)){
                return nextPipe;
            }
            return null;
        }

        /** Picks a continuation direction when a bouncing trapped dart enters a pipe tile from {@code fromDir}. */
        private byte pickBounceForwardDir(byte fromDir){
            if(fromDir >= 0 && fromDir <= 3){
                byte straight = (byte)((fromDir + 2) & 3);
                if(getConnectedPipe(straight) != null) return straight;
            }
            // Otherwise pick any connected pipe branch other than fromDir (deterministic rotation)
            int start = (packetSeqCounter++) & 3;
            for(int k = 0; k < 4; k++){
                byte d = (byte)((start + k) & 3);
                if(d == fromDir) continue;
                if(getConnectedPipe(d) != null) return d;
            }
            // Otherwise pick any visually connected port (e.g. external ItemSource/full Vault) other than fromDir
            for(int k = 0; k < 4; k++){
                byte d = (byte)((start + k) & 3);
                if(d == fromDir) continue;
                if((connectMask & (1 << d)) != 0) return d;
            }
            // Dead-end: travel straight into the closed Erekir end-cap so it visibly slams and rebounds!
            if(fromDir >= 0 && fromDir <= 3){
                return (byte)((fromDir + 2) & 3);
            }
            // Isolated single pipe tile: bounce horizontally (E <-> W)
            return 0;
        }

        private float getWallBounceT(int dir){
            // Visually open side (touching external building) bounces near port edge (0.90);
            // closed 8px Erekir armor end-cap bounces cleanly off its inner face (0.76).
            return (dir >= 0 && dir <= 3 && (connectMask & (1 << dir)) != 0) ? 0.90f : WALL_BOUNCE_T;
        }

        /** Picks return direction when rebounding off a closed end-wall at {@code hitWallDir}. */
        private byte pickBounceReturnDir(byte hitWallDir, byte prevFromDir){
            if(prevFromDir >= 0 && prevFromDir <= 3 && prevFromDir != hitWallDir && getConnectedPipe(prevFromDir) != null){
                return prevFromDir;
            }
            int start = (packetSeqCounter++) & 3;
            for(int k = 0; k < 4; k++){
                byte d = (byte)((start + k) & 3);
                if(d == hitWallDir) continue;
                if(getConnectedPipe(d) != null) return d;
            }
            return (byte)((hitWallDir + 2) & 3);
        }

        private float getUTurnBaseT(int dir){
            // Open port facing external building starts U-turn deeper (0.68) so loop hugs the building edge;
            // closed 8px Erekir armor end-cap starts at 0.54 so loop hugs the inner armor wall!
            return (dir >= 0 && dir <= 3 && (connectMask & (1 << dir)) != 0) ? 0.68f : 0.54f;
        }

        private void beginUTurn(PipePacket pkt, float baseT, float reach){
            pkt.progress = baseT;
            // Compute centerline + unit forward/normal at baseT
            float half = Vars.tilesize * 0.5f;
            float p0x = (pkt.fromDir >= 0 && pkt.fromDir <= 3) ? x + Geometry.d4x(pkt.fromDir) * half : x;
            float p0y = (pkt.fromDir >= 0 && pkt.fromDir <= 3) ? y + Geometry.d4y(pkt.fromDir) * half : y;
            float p2x = (pkt.toDir >= 0 && pkt.toDir <= 3) ? x + Geometry.d4x(pkt.toDir) * half : x;
            float p2y = (pkt.toDir >= 0 && pkt.toDir <= 3) ? y + Geometry.d4y(pkt.toDir) * half : y;
            float t = Mathf.clamp(baseT, 0f, 1f);
            float u = 1f - t;
            float bx = u * u * p0x + 2f * u * t * x + t * t * p2x;
            float by = u * u * p0y + 2f * u * t * y + t * t * p2y;
            float tx = 2f * u * (x - p0x) + 2f * t * (p2x - x);
            float ty = 2f * u * (y - p0y) + 2f * t * (p2y - y);
            float len = Mathf.len(tx, ty);
            float fx = len > 0.001f ? tx / len : 0f;
            float fy = len > 0.001f ? ty / len : 1f;
            float nx = -fy;
            float ny = fx;

            float latIn = evalUnifiedLateral(bx, by, pkt);
            // If wave is near a zero-crossing at this end-cap, bow smoothly outward so the U-loop stays rounded!
            float absLat = Math.abs(latIn);
            float bow = absLat < 0.75f
                ? ((latIn >= 0f ? 1f : -1f) * 0.72f * (1f - absLat / 0.75f))
                : 0f;

            pkt.inUTurn = true;
            pkt.uTurnT = 0f;
            pkt.uTurnBaseT = baseT;
            pkt.uTurnBaseX = bx;
            pkt.uTurnBaseY = by;
            pkt.uTurnFwdX = fx;
            pkt.uTurnFwdY = fy;
            pkt.uTurnNormX = nx;
            pkt.uTurnNormY = ny;
            pkt.uTurnLatIn = latIn;
            pkt.uTurnBow = bow;
            pkt.uTurnReach = reach;
            recordTrailPoint(pkt);
        }

        private float evalUnifiedLateral(float bx, float by, PipePacket pkt){
            // Smoothly blends between streamline flowing silk (helixBlend=0) and wide wall-to-wall
            // counter-flowing DNA double-helix (helixBlend=1) with zero sudden jump on state switch!
            float flowLat = pkt.lane * 0.92f + Mathf.sin(Time.time * 0.14f + pkt.phase - (bx + by) * 0.24f) * 0.28f;
            float helixLat = Mathf.sin((bx + by) * HELIX_K) * HELIX_AMP + pkt.lane * 0.20f;
            return Mathf.clamp(Mathf.lerp(flowLat, helixLat, pkt.helixBlend), -1.48f, 1.48f);
        }

        /** Evaluates exact world-space head coordinates across flowing, pulsing, U-turning, and double-helix states. */
        private void evalUnifiedHeadWorld(PipePacket pkt, float tSample, Vec2 outPos){
            if(pkt.inUTurn){
                float theta = Mathf.PI * Mathf.clamp(pkt.uTurnT, 0f, 1f);
                float sinT = Mathf.sin(theta);
                float cosT = Mathf.cos(theta);
                float fwd = pkt.uTurnReach * sinT;
                float lat = Mathf.clamp(pkt.uTurnLatIn * cosT + pkt.uTurnBow * sinT, -1.50f, 1.50f);
                outPos.set(
                    pkt.uTurnBaseX + pkt.uTurnFwdX * fwd + pkt.uTurnNormX * lat,
                    pkt.uTurnBaseY + pkt.uTurnFwdY * fwd + pkt.uTurnNormY * lat
                );
                return;
            }

            float half = Vars.tilesize * 0.5f;
            float p0x, p0y, p2x, p2y;
            if(pkt.fromDir >= 0 && pkt.fromDir <= 3){
                p0x = x + Geometry.d4x(pkt.fromDir) * half;
                p0y = y + Geometry.d4y(pkt.fromDir) * half;
            }else if(pkt.toDir >= 0 && pkt.toDir <= 3){
                p0x = x - Geometry.d4x(pkt.toDir) * (half * 0.4f);
                p0y = y - Geometry.d4y(pkt.toDir) * (half * 0.4f);
            }else{
                p0x = x; p0y = y;
            }
            if(pkt.toDir >= 0 && pkt.toDir <= 3){
                p2x = x + Geometry.d4x(pkt.toDir) * half;
                p2y = y + Geometry.d4y(pkt.toDir) * half;
            }else if(pkt.fromDir >= 0 && pkt.fromDir <= 3){
                p2x = x - Geometry.d4x(pkt.fromDir) * (half * 0.25f);
                p2y = y - Geometry.d4y(pkt.fromDir) * (half * 0.25f);
            }else{
                p2x = x; p2y = y;
            }

            float t = Mathf.clamp(tSample, 0f, 1f);
            float u = 1f - t;
            float bx = u * u * p0x + 2f * u * t * x + t * t * p2x;
            float by = u * u * p0y + 2f * u * t * y + t * t * p2y;
            float tx = 2f * u * (x - p0x) + 2f * t * (p2x - x);
            float ty = 2f * u * (y - p0y) + 2f * t * (p2y - y);
            float len = Mathf.len(tx, ty);
            float nx = len > 0.001f ? -ty / len : 0f;
            float ny = len > 0.001f ? tx / len : 1f;

            float lateral = evalUnifiedLateral(bx, by, pkt);
            outPos.set(bx + nx * lateral, by + ny * lateral);
        }

        /** Initializes a brand-new packet's trail right at the entry port edge so it grows smoothly out of the source. */
        private void initEntryTrail(PipePacket pkt){
            if(Vars.headless) return;
            if(pkt.trailX == null){
                pkt.trailX = new float[TRAIL_MAX_PTS];
                pkt.trailY = new float[TRAIL_MAX_PTS];
            }
            evalUnifiedHeadWorld(pkt, 0f, Tmp.v1);
            pkt.trailX[0] = Tmp.v1.x;
            pkt.trailY[0] = Tmp.v1.y;
            pkt.trailCount = 1;
        }

        private void seedTrailIfEmpty(PipePacket pkt){
            if(Vars.headless || (pkt.trailX != null && pkt.trailCount > 0)) return;
            if(pkt.trailX == null){
                pkt.trailX = new float[TRAIL_MAX_PTS];
                pkt.trailY = new float[TRAIL_MAX_PTS];
            }
            float minT = getConnectedPipe(pkt.fromDir) != null ? 0f : (1.0f - WALL_BOUNCE_T);
            int seedPts = 6;
            pkt.trailCount = seedPts;
            for(int k = 0; k < seedPts; k++){
                float tSample = Math.max(minT, pkt.progress - k * 0.08f);
                evalUnifiedHeadWorld(pkt, tSample, Tmp.v1);
                pkt.trailX[k] = Tmp.v1.x;
                pkt.trailY[k] = Tmp.v1.y;
            }
        }

        private void recordTrailPoint(PipePacket pkt){
            if(Vars.headless) return;
            if(pkt.trailX == null || pkt.trailCount == 0){
                seedTrailIfEmpty(pkt);
                return;
            }
            evalUnifiedHeadWorld(pkt, pkt.progress, Tmp.v1);
            float tx = Tmp.v1.x, ty = Tmp.v1.y;

            // Smooth anti-snap guard: even on sudden mid-pipe direction reversals (e.g. Silicon Smelter pulsing),
            // cap single-frame head shift to <= 1.75 world units so the silk ribbon curves smoothly with zero snap!
            float hx = tx, hy = ty;
            float jumpDst = Mathf.dst(pkt.trailX[0], pkt.trailY[0], tx, ty);
            if(jumpDst > 1.75f){
                float frac = 1.65f / jumpDst;
                hx = Mathf.lerp(pkt.trailX[0], tx, frac);
                hy = Mathf.lerp(pkt.trailY[0], ty, frac);
            }else if(jumpDst < 0.02f){
                // Stationary (backed-up 0-flow): leave existing seamless cross-tile trail completely untouched!
                return;
            }

            if(pkt.trailCount == 1){
                pkt.trailX[1] = pkt.trailX[0];
                pkt.trailY[1] = pkt.trailY[0];
                pkt.trailX[0] = hx;
                pkt.trailY[0] = hy;
                pkt.trailCount = 2;
                return;
            }

            float segDst = Mathf.dst(hx, hy, pkt.trailX[1], pkt.trailY[1]);
            if(segDst >= 0.68f){
                int newCount = Math.min(pkt.trailCount + 1, TRAIL_MAX_PTS);
                for(int k = newCount - 1; k >= 1; k--){
                    pkt.trailX[k] = pkt.trailX[k - 1];
                    pkt.trailY[k] = pkt.trailY[k - 1];
                }
                pkt.trailX[0] = hx;
                pkt.trailY[0] = hy;
                pkt.trailCount = newCount;
            }else{
                pkt.trailX[0] = hx;
                pkt.trailY[0] = hy;
            }

            trimTrailToLength(pkt.trailX, pkt.trailY, pkt.trailCount, TRAIL_MAX_WORLD, null, pkt);
        }

        /** Adds a subtle luminous shimmer where opposing double-helix strands weave across each other. */
        private void resolveHelixCrossingShimmer(){
            int n = packets.size;
            if(n < 2) return;
            for(int i = 0; i < n; i++){
                PipePacket a = packets.get(i);
                if(!a.waiting || a.inUTurn) continue;
                for(int j = i + 1; j < n; j++){
                    PipePacket b = packets.get(j);
                    if(!b.waiting || b.inUTurn) continue;
                    // Opposing direction crossing near same longitudinal position -> gentle figure-8 X-node glow!
                    if(a.toDir == b.fromDir && Math.abs((a.progress + b.progress) - 1.0f) < 0.16f){
                        a.bounceGlow = Math.max(a.bounceGlow, 0.55f);
                        b.bounceGlow = Math.max(b.bounceGlow, 0.55f);
                    }
                }
            }
        }

        // ---- Lifecycle & Simulation ----

        @Override
        public void created(){
            super.created();
            bumpTopology();
        }

        @Override
        public void onProximityUpdate(){
            super.onProximityUpdate();
            bumpTopology();
            refreshConnectMask();
        }

        @Override
        public void onRemoved(){
            for(int i = 0; i < packets.size; i++){
                packets.get(i).removed = true;
            }
            super.onRemoved();
            bumpTopology();
        }

        @Override
        public void updateTile(){
            if(needsPacketRebuild){
                needsPacketRebuild = false;
                rebuildPacketsFromItems();
            }

            boolean powered = hasDrivePower();
            float targetPower = powered ? Mathf.clamp(efficiency) : 0f;
            if(!Vars.headless){
                powerSmooth = Mathf.approachDelta(powerSmooth, targetPower, 1f / 14f);
                if(powered){
                    ensureNetwork().tickPowerWave(efficiency);
                }
            }

            // Smoothly pull already-exited sink tails into their destination buildings even on power loss
            float ed = powered ? edelta() : 0f;
            if(!Vars.headless && ribbons.size > 0){
                float drainDt = ed > 0f ? ed : Time.delta;
                float drainDist = (travelTilesPerSecond / 60f) * drainDt * Vars.tilesize;
                for(int i = ribbons.size - 1; i >= 0; i--){
                    FlowRibbon r = ribbons.get(i);
                    r.maxWorldLen -= drainDist;
                    if(r.maxWorldLen <= 0.35f || r.trailCount < 2){
                        ribbons.remove(i);
                    }else{
                        trimTrailToLength(r.trailX, r.trailY, r.trailCount, r.maxWorldLen, r, null);
                    }
                }
            }

            if(!powered || ed <= 0f || packets.isEmpty()) return;

            float dt = ed;
            float step = (travelTilesPerSecond / 60f) * dt;
            transferBudget = Math.min(transferBudget + (itemsPerSecond / 60f) * ed, 4.0f);
            PipeNetwork network = ensureNetwork();

            // Count active flowing packets per exit direction for smooth bumper-to-bumper queueing
            int c0 = 0, c1 = 0, c2 = 0, c3 = 0;
            for(int i = 0; i < packets.size; i++){
                PipePacket p = packets.get(i);
                if(!p.waiting && p.toDir >= 0 && p.toDir <= 3){
                    if(p.toDir == 0) c0++;
                    else if(p.toDir == 1) c1++;
                    else if(p.toDir == 2) c2++;
                    else c3++;
                }
            }
            int[] dirCount = {c0, c1, c2, c3};
            boolean[] dirBlocked = new boolean[4];
            float[] dirTailPos = {1.0f, 1.0f, 1.0f, 1.0f};
            boolean hasWaiting = false;

            long nowTick = Vars.state != null ? Vars.state.updateId : -1L;
            for(int i = 0; i < packets.size; i++){
                PipePacket pkt = packets.get(i);
                if(pkt.item == null){
                    packets.remove(i--);
                    continue;
                }
                if(nowTick >= 0L && pkt.lastUpdatedTick == nowTick){
                    if(!pkt.waiting && pkt.blockedAtExit && pkt.toDir >= 0 && pkt.toDir <= 3){
                        dirBlocked[pkt.toDir] = true;
                        dirTailPos[pkt.toDir] = Math.min(dirTailPos[pkt.toDir], pkt.progress);
                    }
                    if(pkt.waiting) hasWaiting = true;
                    continue;
                }
                pkt.lastUpdatedTick = nowTick;

                // Always query cached O(1) route so severed/filled pipes seamlessly bloom into double-helix
                // and reconnected/pulsing sinks smoothly streamline back into flow!
                byte hop = network.getNextHop(netIndex, pkt.item, pkt.sourceId);

                // If currently mid-U-turn, finish the U-turn arc smoothly (2.4x faster if a sink just opened!)
                // so no semicircular loop ever snaps mid-air!
                if(pkt.inUTurn){
                    float uRate = hop >= 0 ? (dt / 5f) : (dt / 12f);
                    pkt.uTurnT += uRate * pkt.bounceSpeedMul;
                    if(pkt.uTurnT >= 1.0f){
                        pkt.uTurnT = 1.0f;
                        recordTrailPoint(pkt);
                        pkt.inUTurn = false;
                        pkt.uTurnT = 0f;
                        byte hitWall = pkt.toDir;
                        byte retDir = pickBounceReturnDir(hitWall, pkt.fromDir);
                        pkt.fromDir = hitWall;
                        pkt.toDir = retDir;
                        pkt.progress = Mathf.clamp(1.0f - pkt.uTurnBaseT, 0.14f, 0.70f);
                        pkt.bounceEpoch++;
                        pkt.bounceGlow = 0.72f;
                    }
                    recordTrailPoint(pkt);
                    if(pkt.waiting) hasWaiting = true;
                    continue;
                }

                if(hop < 0){
                    // ---- TRAPPED / STATIONARY MODE: Smoothly bloom into double-helix + U-turn looping! ----
                    hasWaiting = true;
                    if(!pkt.waiting){
                        pkt.waiting = true;
                        pkt.blockedAtExit = false;
                        pkt.bounceEpoch++;
                        if(pkt.toDir < 0 || pkt.toDir > 3){
                            pkt.toDir = pickBounceForwardDir(pkt.fromDir);
                        }
                        if(pkt.fromDir < 0 || pkt.fromDir > 3){
                            pkt.fromDir = (byte)((pkt.toDir + 2) & 3);
                        }
                        // Never wipe an existing flowing trail: let it bloom continuously into the double-helix!
                        seedTrailIfEmpty(pkt);
                    }

                    pkt.helixBlend = Math.min(1f, pkt.helixBlend + dt / 18f);
                    pkt.bounceGlow = Math.max(0f, pkt.bounceGlow - dt / 14f);

                    float bStep = (BOUNCE_SPEED_TILES * pkt.bounceSpeedMul / 60f) * dt;
                    pkt.progress += bStep;

                    UndirectedMixedItemPipeBuild nextPipe = getConnectedPipe(pkt.toDir);
                    if(nextPipe == null){
                        // Smooth semicircular U-turn inside the Erekir end-cap or against external port edge!
                        float baseT = getUTurnBaseT(pkt.toDir);
                        if(pkt.progress >= baseT){
                            beginUTurn(pkt, baseT, 1.65f);
                        }else{
                            recordTrailPoint(pkt);
                        }
                    }else if(pkt.progress >= 1.0f){
                        byte oppDir = (byte)((pkt.toDir + 2) & 3);
                        if(nextPipe.canAcceptInternal()){
                            // Glide seamlessly into the adjacent pipe tile (unified world trail crosses intact!)
                            packets.remove(i--);
                            items.remove(pkt.item, 1);
                            float overshoot = Mathf.clamp(pkt.progress - 1.0f, 0f, 0.45f);
                            pkt.hops++;
                            pkt.fromDir = oppDir;
                            pkt.toDir = nextPipe.pickBounceForwardDir(oppDir);
                            pkt.progress = overshoot;
                            pkt.waiting = true;
                            pkt.blockedAtExit = false;
                            pkt.lastUpdatedTick = nowTick;
                            nextPipe.acceptInternalPacket(pkt);
                            nextPipe.recordTrailPoint(pkt);
                        }else{
                            // Neighbor tile is 10/10 full: atomically swap with any opposing ribbon near the seam
                            int swapIdx = -1;
                            float bestProg = 0.55f;
                            for(int j = 0; j < nextPipe.packets.size; j++){
                                PipePacket other = nextPipe.packets.get(j);
                                if(other.waiting && !other.inUTurn && other.toDir == oppDir && other.progress >= bestProg){
                                    bestProg = other.progress;
                                    swapIdx = j;
                                }
                            }
                            if(swapIdx >= 0){
                                PipePacket other = nextPipe.packets.remove(swapIdx);
                                nextPipe.items.remove(other.item, 1);
                                byte oldTo = pkt.toDir;
                                packets.remove(i--);
                                items.remove(pkt.item, 1);

                                float overshoot = Mathf.clamp(pkt.progress - 1.0f, 0f, 0.45f);
                                pkt.hops++;
                                pkt.fromDir = oppDir;
                                pkt.toDir = nextPipe.pickBounceForwardDir(oppDir);
                                pkt.progress = overshoot;
                                pkt.lastUpdatedTick = nowTick;
                                nextPipe.acceptInternalPacket(pkt);
                                nextPipe.recordTrailPoint(pkt);

                                other.hops++;
                                other.fromDir = oldTo;
                                other.toDir = pickBounceForwardDir(oldTo);
                                other.progress = Mathf.clamp(Math.max(0.05f, other.progress - 0.85f), 0.05f, 0.45f);
                                other.lastUpdatedTick = nowTick;
                                acceptInternalPacket(other);
                                recordTrailPoint(other);
                            }else{
                                // Packed against non-opposing packets -> graceful semicircular U-turn back into counter-helix!
                                beginUTurn(pkt, 0.72f, 1.35f);
                            }
                        }
                    }else{
                        recordTrailPoint(pkt);
                    }
                    continue;
                }

                // ---- ACTIVE FLOW MODE (reachable sink exists!) ----
                byte hopDir = (byte)(hop & 3);
                if(pkt.waiting){
                    // Seamless waiting -> flowing handoff: KEEP trailX/trailY intact and preserve physical (x,y)!
                    pkt.waiting = false;
                    pkt.bounceEpoch++;
                    pkt.bounceGlow = 0f;
                    byte oldTo = pkt.toDir;
                    if(hopDir == pkt.fromDir && oldTo >= 0 && oldTo <= 3){
                        // Sink opened behind current heading: mirror-swap endpoints so physical position stays identical!
                        pkt.fromDir = oldTo;
                        pkt.toDir = hopDir;
                        pkt.progress = Mathf.clamp(1.0f - pkt.progress, 0.05f, 0.95f);
                    }else if(hopDir != oldTo && oldTo >= 0 && oldTo <= 3 && pkt.progress > 0.55f){
                        // Perpendicular turn while past tile center: bend smoothly from old arm into new arm
                        pkt.fromDir = oldTo;
                        pkt.toDir = hopDir;
                        pkt.progress = Mathf.clamp(1.0f - pkt.progress, 0.05f, 0.95f);
                    }else{
                        pkt.toDir = hopDir;
                    }
                }else{
                    pkt.toDir = hopDir;
                }

                // Smoothly streamline from double-helix (1) back to flowing silk (0) with zero visual pop!
                pkt.helixBlend = Math.max(0f, pkt.helixBlend - dt / 16f);
                pkt.bounceGlow = Math.max(0f, pkt.bounceGlow - dt / 14f);
                int dir = pkt.toDir;

                // If an earlier packet ahead in the same exit direction is already backed up,
                // queue cleanly bumper-to-bumper instead of collapsing all packets onto t=1.0!
                if(dirBlocked[dir]){
                    float spacing = Math.min(0.18f, 0.90f / Math.max(1, dirCount[dir]));
                    float maxSlot = Math.max(0.06f, dirTailPos[dir] - spacing);
                    if(pkt.progress + step >= maxSlot){
                        pkt.progress = Math.max(pkt.progress, maxSlot);
                        pkt.blockedAtExit = pkt.progress >= 0.99f;
                        dirTailPos[dir] = pkt.progress;
                        recordTrailPoint(pkt);
                        continue;
                    }
                }

                pkt.blockedAtExit = false;
                pkt.progress += step;
                if(pkt.progress < 1.0f){
                    recordTrailPoint(pkt);
                    continue;
                }

                if(transferBudget < 1.0f){
                    pkt.progress = 1.0f;
                    pkt.blockedAtExit = true;
                    dirBlocked[dir] = true;
                    dirTailPos[dir] = 1.0f;
                    recordTrailPoint(pkt);
                    continue;
                }

                if(hop >= 4){
                    int sinkDir = hop - 4;
                    Building sink = tile != null ? tile.nearbyBuild(sinkDir) : null;
                    if(sink != null && sink.isValid() && sink.enabled && sink.team == team
                        && !isSideBlocked(sinkDir) && sink.id() != pkt.sourceId
                        && sink.acceptItem(this, pkt.item)){
                        pkt.progress = 1.0f;
                        recordTrailPoint(pkt);
                        packets.remove(i--);
                        items.remove(pkt.item, 1);
                        pkt.exitedToSink = true;
                        emitDrainingTrail(pkt);
                        sink.handleItem(this, pkt.item);
                        transferBudget -= 1.0f;
                    }else{
                        // Sink just filled up or became unavailable: invalidate route & smoothly U-turn
                        network.invalidateItem(pkt.item);
                        pkt.waiting = true;
                        pkt.blockedAtExit = false;
                        pkt.bounceEpoch++;
                        seedTrailIfEmpty(pkt);
                        beginUTurn(pkt, getUTurnBaseT(pkt.toDir), 1.65f);
                        hasWaiting = true;
                    }
                }else{
                    Building nb = tile != null ? tile.nearbyBuild(hop) : null;
                    if(nb instanceof UndirectedMixedItemPipeBuild nextPipe
                        && nextPipe.isValid() && nextPipe.team == team
                        && !isSideBlocked(hop) && !nextPipe.isSideBlocked((hop + 2) & 3)
                        && nextPipe.canAcceptInternal()){
                        packets.remove(i--);
                        items.remove(pkt.item, 1);
                        float overshoot = Mathf.clamp(pkt.progress - 1.0f, 0f, 0.95f);
                        pkt.hops++;
                        pkt.fromDir = (byte)((hop + 2) & 3);
                        pkt.toDir = -1;
                        pkt.progress = overshoot;
                        pkt.waiting = false;
                        pkt.blockedAtExit = false;
                        pkt.lastUpdatedTick = nowTick;
                        nextPipe.acceptInternalPacket(pkt);
                        nextPipe.recordTrailPoint(pkt);
                        transferBudget -= 1.0f;
                    }else{
                        // Downstream pipe is temporarily saturated (0 actual flow):
                        // sit flush at t=1.0 while unified world-space trail stays 100% locked across seams!
                        pkt.progress = 1.0f;
                        pkt.blockedAtExit = true;
                        dirBlocked[dir] = true;
                        dirTailPos[dir] = 1.0f;
                        recordTrailPoint(pkt);
                    }
                }
            }

            if(hasWaiting){
                resolveHelixCrossingShimmer();
            }
        }

        // ---- Click-to-Toggle Side UI (matching CopperHeatPipe) ----

        @Override
        public boolean shouldShowConfigure(Player player){
            return getPotentialConnectMask() != 0;
        }

        @Override
        public void buildConfiguration(Table table){
            int potential = getPotentialConnectMask();
            if(potential == 0){
                deselect();
                return;
            }

            boolean hasN = (potential & (1 << 1)) != 0;
            boolean hasW = (potential & (1 << 2)) != 0;
            boolean hasE = (potential & (1 << 0)) != 0;
            boolean hasS = (potential & (1 << 3)) != 0;

            table.table(Styles.black6, grid -> {
                grid.defaults().size(40f).pad(2f);

                if(hasN){
                    if(hasW) grid.add().size(40f);
                    addDirButton(grid, 1, Icon.up);
                    if(hasE) grid.add().size(40f);
                    grid.row();
                }

                if(hasW || hasE){
                    if(hasW) addDirButton(grid, 2, Icon.left);
                    if(hasW && hasE && (hasN || hasS)) grid.add().size(40f);
                    if(hasE) addDirButton(grid, 0, Icon.right);
                    grid.row();
                }

                if(hasS){
                    if(hasW) grid.add().size(40f);
                    addDirButton(grid, 3, Icon.down);
                    if(hasE) grid.add().size(40f);
                }
            });
        }

        private void addDirButton(Table grid, int dir, arc.scene.style.TextureRegionDrawable icon){
            ImageButton btn = grid.button(icon, Styles.clearTogglei, () -> toggleSide(dir)).size(40f).get();
            btn.setStyle(new ImageButton.ImageButtonStyle(Styles.clearTogglei));
            btn.update(() -> {
                Building nb = tile != null ? tile.nearbyBuild(dir) : null;
                boolean nbBlocks = nb instanceof UndirectedMixedItemPipeBuild ub && ub.team == team && ub.isSideBlocked((dir + 2) & 3);
                boolean connected = !isSideBlocked(dir) && !nbBlocks;
                btn.setChecked(connected);
                btn.getStyle().imageCheckedColor = Color.valueOf("a4b8fa");
                btn.getStyle().imageUpColor = Color.valueOf("9a9da8");
            });
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            if(blockedMask == 0) return;
            Lines.stroke(1.2f, Pal.remove);
            for(int d = 0; d < 4; d++){
                if(!isSideBlocked(d)) continue;
                float ex = x + Geometry.d4x(d) * 3.6f;
                float ey = y + Geometry.d4y(d) * 3.6f;
                float px = -Geometry.d4y(d) * 2.2f;
                float py = Geometry.d4x(d) * 2.2f;
                Lines.line(ex - px, ey - py, ex + px, ey + py);
            }
            Draw.reset();
        }

        // ---- Rendering: Pipe Hull + Silky Tassel Streams + Glass Cover ----

        @Override
        public void draw(){
            int mask = connectMask & 0xF;
            int shape = MASK_SHAPE[mask];
            float rot = MASK_ROT[mask];

            float prevZ = Draw.z();

            // 1. Base steel pipe housing & recessed dark interior bore
            Draw.z(Layer.block - 0.10f);
            Draw.rect(regions[shape], x, y, rot);

            // 2. Silky multi-colored braided tassel item streams INSIDE the glass bore
            if(ribbons.size > 0 || packets.size > 0){
                Draw.z(Layer.block - 0.06f);
                drawTasselStreams();
            }

            // 3. Translucent metaglass cover & blue induction collars OVER the tassels
            if(topRegions[shape].found()){
                Draw.z(Layer.block - 0.02f);
                Draw.rect(topRegions[shape], x, y, rot);
            }

            // 4. Periodic outer-wall electrophoresis pulse (strictly on Layer.blockAdditive to avoid SpriteCache blend leak)
            if(powerSmooth > 0.01f){
                drawOuterElectrophoresis(mask);
            }

            Draw.reset();
            Draw.z(prevZ);
        }

        private void drawTasselStreams(){
            // 2a. Smoothly draining tails pulling into external sinks
            for(int i = 0; i < ribbons.size; i++){
                FlowRibbon r = ribbons.get(i);
                if(r.item == null || r.trailX == null || r.trailCount < 2) continue;
                drawWorldSilkRibbon(r.item.color, r.trailX, r.trailY, r.trailCount, r.maxWorldLen, r.glow, true, 1f);
            }

            // 2b. Unified world-space silk ribbons for ALL packets (dim slightly when stalled without power)
            float powerAlpha = 0.55f + 0.45f * Mathf.clamp(powerSmooth);
            for(int i = 0; i < packets.size; i++){
                PipePacket pkt = packets.get(i);
                if(pkt.item == null) continue;
                if(pkt.trailX == null || pkt.trailCount < 2){
                    if(pkt.progress > 0.08f) seedTrailIfEmpty(pkt);
                    if(pkt.trailX == null || pkt.trailCount < 2) continue;
                }
                drawWorldSilkRibbon(
                    pkt.item.color, pkt.trailX, pkt.trailY, pkt.trailCount,
                    TRAIL_MAX_WORLD, pkt.bounceGlow, pkt.blockedAtExit, powerAlpha
                );
            }
            Draw.color();
        }

        /**
         * Unified world-space Gouraud-shaded silk ribbon renderer used across ALL pipe states
         * (60/s streaming, backed-up 0-flow, pulsing factories, double-helix loops, and U-turns).
         * Drawing each packet's continuous world-space trail guarantees zero tile-seam cuts and
         * zero state-switching discontinuities.
         */
        private void drawWorldSilkRibbon(
            Color baseColor,
            float[] txArr,
            float[] tyArr,
            int n,
            float fadeSpanWorld,
            float glow,
            boolean suppressTip,
            float alphaMul
        ){
            if(n < 2 || fadeSpanWorld <= 0.1f) return;

            float shLx0 = 0f, shLy0 = 0f, shRx0 = 0f, shRy0 = 0f, shC0 = 0f;
            float coLx0 = 0f, coLy0 = 0f, coRx0 = 0f, coRy0 = 0f, coC0 = 0f;
            float prevNx = 0f, prevNy = 1f;
            float cumDist = 0f;

            for(int k = 0; k < n; k++){
                float px = txArr[k];
                float py = tyArr[k];
                if(k > 0){
                    cumDist += Mathf.dst(txArr[k - 1], tyArr[k - 1], px, py);
                }

                // Smooth central-difference tangent pointing forward toward head (index 0)
                float tx, ty;
                if(k == 0){
                    tx = txArr[0] - txArr[1];
                    ty = tyArr[0] - tyArr[1];
                }else if(k == n - 1){
                    tx = txArr[k - 1] - txArr[k];
                    ty = tyArr[k - 1] - tyArr[k];
                }else{
                    tx = txArr[k - 1] - txArr[k + 1];
                    ty = tyArr[k - 1] - tyArr[k + 1];
                    if(tx * tx + ty * ty < 0.002f){
                        tx = txArr[k - 1] - px;
                        ty = tyArr[k - 1] - py;
                    }
                }
                float len = Mathf.len(tx, ty);
                float nx, ny;
                if(len > 0.001f){
                    nx = -ty / len;
                    ny = tx / len;
                }else{
                    nx = prevNx;
                    ny = prevNy;
                }
                // Keep ribbon orientation consistent across tight bends & U-turns (zero bowtie twist!)
                if(k > 0 && (nx * prevNx + ny * prevNy) < 0f){
                    nx = -nx;
                    ny = -ny;
                }
                prevNx = nx;
                prevNy = ny;

                float u = Mathf.clamp(1f - cumDist / fadeSpanWorld);
                float tip = suppressTip ? 1f : (cumDist < 1.10f ? Mathf.lerp(0.48f, 1f, cumDist / 1.10f) : 1f);
                float impact = glow > 0.01f && cumDist < 2.6f ? glow * (1f - cumDist / 2.6f) : 0f;
                float body = u * tip;
                float wScale = 1f + 0.22f * impact;

                // Sleek translucent ribbon widths so intertwined figure-8 loops show crisp dark windows inside!
                float shHalfW = (0.09f + 0.27f * body) * wScale;
                float shLx1 = px + nx * shHalfW, shLy1 = py + ny * shHalfW;
                float shRx1 = px - nx * shHalfW, shRy1 = py - ny * shHalfW;
                float shC1 = Tmp.c1.set(baseColor).lerp(Color.white, 0.18f * impact)
                    .a(Math.min(1f, (0.48f + 0.18f * impact) * body * alphaMul)).toFloatBits();

                float coHalfW = (0.05f + 0.14f * body) * wScale;
                float coLx1 = px + nx * coHalfW, coLy1 = py + ny * coHalfW;
                float coRx1 = px - nx * coHalfW, coRy1 = py - ny * coHalfW;
                float coC1 = Tmp.c1.set(baseColor).lerp(Color.white, Math.min(0.85f, 0.36f * u + 0.34f * impact))
                    .a(Math.min(1f, (0.86f + 0.14f * impact) * body * alphaMul)).toFloatBits();

                if(k > 0){
                    Fill.quad(shLx0, shLy0, shC0, shRx0, shRy0, shC0, shRx1, shRy1, shC1, shLx1, shLy1, shC1);
                    Fill.quad(coLx0, coLy0, coC0, coRx0, coRy0, coC0, coRx1, coRy1, coC1, coLx1, coLy1, coC1);
                }
                shLx0 = shLx1; shLy0 = shLy1; shRx0 = shRx1; shRy0 = shRy1; shC0 = shC1;
                coLx0 = coLx1; coLy0 = coLy1; coRx0 = coRx1; coRy0 = coRy1; coC0 = coC1;
            }
        }

        // ---- Outer-Wall Electrophoresis Pulse VFX ----

        private void drawOuterElectrophoresis(int mask){
            PipeNetwork network = ensureNetwork();
            network.ensurePowerWave();
            if(network.waveDist == null || netIndex < 0 || netIndex >= network.waveDist.length) return;

            float d0 = network.waveDist[netIndex];
            if(d0 < 0f) return;

            int[] adj = network.pipeAdj[netIndex];
            boolean op0 = (mask & 1) != 0;
            boolean op1 = (mask & 2) != 0;
            boolean op2 = (mask & 4) != 0;
            boolean op3 = (mask & 8) != 0;

            float e0 = op0 && adj[0] >= 0 ? 0.5f * (d0 + network.waveDist[adj[0]]) : d0 + 0.5f;
            float e1 = op1 && adj[1] >= 0 ? 0.5f * (d0 + network.waveDist[adj[1]]) : d0 + 0.5f;
            float e2 = op2 && adj[2] >= 0 ? 0.5f * (d0 + network.waveDist[adj[2]]) : d0 + 0.5f;
            float e3 = op3 && adj[3] >= 0 ? 0.5f * (d0 + network.waveDist[adj[3]]) : d0 + 0.5f;

            // Fast O(1) culling: ~85% of tiles outside the active electrophoresis pulse exit immediately
            float minD = Math.min(d0, Math.min(Math.min(e0, e1), Math.min(e2, e3))) - 0.35f;
            float maxD = Math.max(d0, Math.max(Math.max(e0, e1), Math.max(e2, e3))) + 0.50f;
            float span = maxD - minD;
            float waveHead = network.waveHead;
            float lagStart = wrapWaveMod(waveHead - maxD, EP_WAVELENGTH);
            if(lagStart > EP_ACTIVE_SPAN && lagStart + span < EP_WAVELENGTH){
                return;
            }

            // Must draw additive glow on Layer.blockAdditive (31f) so SpriteBatch -> BuildingCacheLayer.normal
            // (30f) never leaks GL_SRC_ALPHA, GL_ONE onto cached world blocks.
            Draw.z(Layer.blockAdditive);
            Draw.blend(Blending.additive);

            float powerScale = Mathf.clamp(powerSmooth);
            float shimmerTime = Time.time * 0.42f;
            int openCnt = (op0 ? 1 : 0) + (op1 ? 1 : 0) + (op2 ? 1 : 0) + (op3 ? 1 : 0);

            if(openCnt == 0){
                // Isolated tile: continuous 10-vertex closed octagonal outer collar ring (seamless start/end at +E mid)
                float w = EP_WALL_OFF;
                float c = EP_CHAMFER_INSET;
                epX[0] = x + w; epY[0] = y;     epD[0] = d0 + w * 0.06f;
                epX[1] = x + w; epY[1] = y + c; epD[1] = d0 + (w + c) * 0.06f;
                epX[2] = x + c; epY[2] = y + w; epD[2] = d0 + (c + w) * 0.06f;
                epX[3] = x - c; epY[3] = y + w; epD[3] = d0 + (-c + w) * 0.06f;
                epX[4] = x - w; epY[4] = y + c; epD[4] = d0 + (-w + c) * 0.06f;
                epX[5] = x - w; epY[5] = y - c; epD[5] = d0 + (-w - c) * 0.06f;
                epX[6] = x - c; epY[6] = y - w; epD[6] = d0 + (-c - w) * 0.06f;
                epX[7] = x + c; epY[7] = y - w; epD[7] = d0 + (c - w) * 0.06f;
                epX[8] = x + w; epY[8] = y - c; epD[8] = d0 + (w - c) * 0.06f;
                epX[9] = x + w; epY[9] = y;     epD[9] = d0 + w * 0.06f;
                drawElectrophoresisStrip(10, waveHead, powerScale, shimmerTime);
            }else if(openCnt == 1){
                // Dead-end: one continuous 9-vertex U-shaped strip wrapping smoothly around the beveled cap
                int openDir = op0 ? 0 : (op1 ? 1 : (op2 ? 2 : 3));
                float fx = Geometry.d4x(openDir), fy = Geometry.d4y(openDir);
                float lx = -fy, ly = fx;
                float w = EP_WALL_OFF, c = EP_CHAMFER_INSET;
                float eOpen = pickEdgeD(openDir, e0, e1, e2, e3);
                float capD = eOpen < d0 ? d0 + 0.45f : d0;
                float wMid = Mathf.lerp(eOpen, capD, 0.38f);
                float wCh1 = Mathf.lerp(eOpen, capD, 0.72f);
                float wCh2 = Mathf.lerp(eOpen, capD, 0.90f);

                epX[0] = x + fx *  4.0f + lx *  w; epY[0] = y + fy *  4.0f + ly *  w; epD[0] = eOpen;
                epX[1] = x + fx *  1.2f + lx *  w; epY[1] = y + fy *  1.2f + ly *  w; epD[1] = wMid;
                epX[2] = x + fx * -c    + lx *  w; epY[2] = y + fy * -c    + ly *  w; epD[2] = wCh1;
                epX[3] = x + fx * -w    + lx *  c; epY[3] = y + fy * -w    + ly *  c; epD[3] = wCh2;
                epX[4] = x + fx * -w;              epY[4] = y + fy * -w;              epD[4] = capD;
                epX[5] = x + fx * -w    - lx *  c; epY[5] = y + fy * -w    - ly *  c; epD[5] = wCh2;
                epX[6] = x + fx * -c    - lx *  w; epY[6] = y + fy * -c    - ly *  w; epD[6] = wCh1;
                epX[7] = x + fx *  1.2f - lx *  w; epY[7] = y + fy *  1.2f - ly *  w; epD[7] = wMid;
                epX[8] = x + fx *  4.0f - lx *  w; epY[8] = y + fy *  4.0f - ly *  w; epD[8] = eOpen;
                drawElectrophoresisStrip(9, waveHead, powerScale, shimmerTime);
            }else if(openCnt == 2 && ((op0 && op2) || (op1 && op3))){
                // Straight pipe: two parallel 7-vertex outer wall rails
                int axisDir = op0 ? 0 : 1;
                float fx = Geometry.d4x(axisDir), fy = Geometry.d4y(axisDir);
                float lx = -fy, ly = fx;
                float ePos = pickEdgeD(axisDir, e0, e1, e2, e3);
                float eNeg = pickEdgeD((axisDir + 2) & 3, e0, e1, e2, e3);

                drawStraightWallRail(fx, fy, lx, ly, eNeg, d0, ePos, waveHead, powerScale, shimmerTime);
                drawStraightWallRail(fx, fy, -lx, -ly, eNeg, d0, ePos, waveHead, powerScale, shimmerTime);
            }else if(openCnt == 2){
                // L-Corner: find the unique corner c where both dA=c and dB=(c+1)&3 are open
                int dA = 0;
                for(int c = 0; c < 4; c++){
                    if((mask & (1 << c)) != 0 && (mask & (1 << ((c + 1) & 3))) != 0){
                        dA = c;
                        break;
                    }
                }
                int dB = (dA + 1) & 3;
                float ax = Geometry.d4x(dA), ay = Geometry.d4y(dA);
                float bx = Geometry.d4x(dB), by = Geometry.d4y(dB);
                float wA = pickEdgeD(dA, e0, e1, e2, e3);
                float wB = pickEdgeD(dB, e0, e1, e2, e3);

                // Inner 45-deg Bezier collar fillet
                drawInnerFillet(ax, ay, bx, by, wA, wB, waveHead, powerScale, shimmerTime);

                // Outer continuous 9-vertex L-bend wrapping around the 45-deg outer chamfer
                float w = EP_WALL_OFF, c = EP_CHAMFER_INSET;
                float m = 0.5f * (w + c);
                epX[0] = x + ax *  4.0f - bx *  w; epY[0] = y + ay *  4.0f - by *  w; epD[0] = wA;
                epX[1] = x + ax *  1.8f - bx *  w; epY[1] = y + ay *  1.8f - by *  w; epD[1] = Mathf.lerp(wA, d0, 0.32f);
                epX[2] = x + ax * -0.1f - bx *  w; epY[2] = y + ay * -0.1f - by *  w; epD[2] = Mathf.lerp(wA, d0, 0.62f);
                epX[3] = x + ax * -c    - bx *  w; epY[3] = y + ay * -c    - by *  w; epD[3] = Mathf.lerp(wA, d0, 0.86f);
                epX[4] = x - ax *  m    - bx *  m; epY[4] = y - ay *  m    - by *  m; epD[4] = d0;
                epX[5] = x - ax *  w    - bx *  c; epY[5] = y - ay *  w    - by *  c; epD[5] = Mathf.lerp(wB, d0, 0.86f);
                epX[6] = x - ax *  w    - bx * 0.1f; epY[6] = y - ay * w   - by * 0.1f; epD[6] = Mathf.lerp(wB, d0, 0.62f);
                epX[7] = x - ax *  w    + bx * 1.8f; epY[7] = y - ay * w   + by * 1.8f; epD[7] = Mathf.lerp(wB, d0, 0.32f);
                epX[8] = x - ax *  w    + bx * 4.0f; epY[8] = y - ay * w   + by * 4.0f; epD[8] = wB;
                drawElectrophoresisStrip(9, waveHead, powerScale, shimmerTime);
            }else if(openCnt == 3){
                // T-Junction: one full straight closed wall + two opposite inner 45-deg Bezier fillets
                int closedDir = !op0 ? 0 : (!op1 ? 1 : (!op2 ? 2 : 3));
                float nx = Geometry.d4x(closedDir), ny = Geometry.d4y(closedDir);
                float tx = -ny, ty = nx;
                int dPos = (closedDir + 1) & 3;
                int dNeg = (closedDir + 3) & 3;
                drawStraightWallRail(
                    tx, ty, nx, ny,
                    pickEdgeD(dNeg, e0, e1, e2, e3), d0, pickEdgeD(dPos, e0, e1, e2, e3),
                    waveHead, powerScale, shimmerTime
                );

                int c1 = (closedDir + 1) & 3;
                int c2 = (closedDir + 2) & 3;
                int c1B = (c1 + 1) & 3;
                int c2B = (c2 + 1) & 3;
                drawInnerFillet(
                    Geometry.d4x(c1), Geometry.d4y(c1), Geometry.d4x(c1B), Geometry.d4y(c1B),
                    pickEdgeD(c1, e0, e1, e2, e3), pickEdgeD(c1B, e0, e1, e2, e3),
                    waveHead, powerScale, shimmerTime
                );
                drawInnerFillet(
                    Geometry.d4x(c2), Geometry.d4y(c2), Geometry.d4x(c2B), Geometry.d4y(c2B),
                    pickEdgeD(c2, e0, e1, e2, e3), pickEdgeD(c2B, e0, e1, e2, e3),
                    waveHead, powerScale, shimmerTime
                );
            }else{
                // Cross: four symmetric inner 45-deg Bezier collar fillets
                for(int c = 0; c < 4; c++){
                    int dB = (c + 1) & 3;
                    drawInnerFillet(
                        Geometry.d4x(c), Geometry.d4y(c), Geometry.d4x(dB), Geometry.d4y(dB),
                        pickEdgeD(c, e0, e1, e2, e3), pickEdgeD(dB, e0, e1, e2, e3),
                        waveHead, powerScale, shimmerTime
                    );
                }
            }

            Draw.blend();
            Draw.color();
        }

        private void drawStraightWallRail(
            float fx, float fy, float nx, float ny,
            float eNeg, float d0, float ePos,
            float waveHead, float powerScale, float shimmerTime
        ){
            float wx = x + nx * EP_WALL_OFF;
            float wy = y + ny * EP_WALL_OFF;
            for(int k = 0; k <= 6; k++){
                float s = -4f + (8f * k / 6f);
                epX[k] = wx + fx * s;
                epY[k] = wy + fy * s;
                epD[k] = s <= 0f
                    ? Mathf.lerp(eNeg, d0, 1f + s * 0.25f)
                    : Mathf.lerp(d0, ePos, s * 0.25f);
            }
            drawElectrophoresisStrip(7, waveHead, powerScale, shimmerTime);
        }

        private void drawInnerFillet(
            float ax, float ay, float bx, float by,
            float wA, float wB,
            float waveHead, float powerScale, float shimmerTime
        ){
            float p0x = x + ax * 4f + bx * EP_WALL_OFF;
            float p0y = y + ay * 4f + by * EP_WALL_OFF;
            float p1x = x + ax * EP_FILLET_CTRL + bx * EP_FILLET_CTRL;
            float p1y = y + ay * EP_FILLET_CTRL + by * EP_FILLET_CTRL;
            float p2x = x + ax * EP_WALL_OFF + bx * 4f;
            float p2y = y + ay * EP_WALL_OFF + by * 4f;
            for(int k = 0; k <= 4; k++){
                float f = k * 0.25f;
                float u = 1f - f;
                epX[k] = u * u * p0x + 2f * u * f * p1x + f * f * p2x;
                epY[k] = u * u * p0y + 2f * u * f * p1y + f * f * p2y;
                epD[k] = Mathf.lerp(wA, wB, f);
            }
            drawElectrophoresisStrip(5, waveHead, powerScale, shimmerTime);
        }

        /**
         * Renders a 3-layer additive Gouraud-shaded electrophoresis strip (outer electric-cyan halo,
         * vivid cyan body, and crisp white-cyan leading ion filament) along {@code epX/epY/epD[0..count-1]}.
         * The 3-band Gaussian profile produces distinct migrating electrophoresis bands with a quiet
         * rest gap between periodic sweeps.
         */
        private void drawElectrophoresisStrip(int count, float waveHead, float powerScale, float shimmerTime){
            if(count < 2) return;

            float hLx0 = 0f, hLy0 = 0f, hRx0 = 0f, hRy0 = 0f, hC0 = 0f;
            float mLx0 = 0f, mLy0 = 0f, mRx0 = 0f, mRy0 = 0f, mC0 = 0f;
            float cLx0 = 0f, cLy0 = 0f, cRx0 = 0f, cRy0 = 0f, cC0 = 0f;
            float prevNx = 0f, prevNy = 1f;
            boolean prevActive = false;

            for(int k = 0; k < count; k++){
                float px = epX[k];
                float py = epY[k];
                float wd = epD[k];

                float tx, ty;
                if(k == 0){
                    tx = epX[1] - epX[0];
                    ty = epY[1] - epY[0];
                }else if(k == count - 1){
                    tx = epX[count - 1] - epX[count - 2];
                    ty = epY[count - 1] - epY[count - 2];
                }else{
                    tx = epX[k + 1] - epX[k - 1];
                    ty = epY[k + 1] - epY[k - 1];
                }
                float len = Mathf.len(tx, ty);
                float nx, ny;
                if(len > 0.001f){
                    nx = -ty / len;
                    ny = tx / len;
                }else{
                    nx = prevNx;
                    ny = prevNy;
                }
                if(k > 0 && (nx * prevNx + ny * prevNy) < 0f){
                    nx = -nx;
                    ny = -ny;
                }
                prevNx = nx;
                prevNy = ny;

                float lag = wrapWaveMod(waveHead - wd, EP_WAVELENGTH);
                boolean active = lag < EP_ACTIVE_SPAN;
                float hC1, mC1, cC1;
                if(active){
                    // 3 distinct migrating electrophoresis bands:
                    // Band 1: crisp white-cyan fast leading front (lag = 0.35)
                    // Band 2: vivid electric-cyan main migration band (lag = 1.05)
                    // Band 3: trailing electric-indigo echo band (lag = 1.82)
                    float u1 = (lag - 0.35f) / 0.16f;
                    float u2 = (lag - 1.05f) / 0.24f;
                    float u3 = (lag - 1.82f) / 0.28f;
                    float b1 = u1 * u1 < 9f ? (float)Math.exp(-(u1 * u1)) : 0f;
                    float b2 = u2 * u2 < 9f ? (float)Math.exp(-(u2 * u2)) * 0.80f : 0f;
                    float b3 = u3 * u3 < 9f ? (float)Math.exp(-(u3 * u3)) * 0.46f : 0f;
                    float tot = b1 + b2 + b3;
                    if(tot > 0.004f){
                        float inv = 1f / tot;
                        float w1 = b1 * inv;
                        float w2 = b2 * inv;
                        float w3 = b3 * inv;

                        float shimmer = 0.91f + 0.09f * Mathf.sin(shimmerTime + wd * 5.4f);
                        float haloA = Mathf.clamp(Math.min(1f, b1 * 0.95f + b2 * 0.85f + b3 * 0.68f) * 0.40f * powerScale);
                        float midA  = Mathf.clamp(Math.min(1f, b1 * 1.00f + b2 * 0.82f + b3 * 0.50f) * 0.52f * powerScale);
                        float coreA = Mathf.clamp(Math.min(1f, b1 * 1.00f + b2 * 0.72f + b3 * 0.30f) * 0.76f * powerScale * shimmer);

                        float hr = Mathf.clamp(0.20f * w1 + 0.12f * w2 + 0.28f * w3);
                        float hg = Mathf.clamp(0.86f * w1 + 0.72f * w2 + 0.42f * w3);
                        hC1 = Color.toFloatBits(hr, hg, 1.0f, haloA);

                        float mr = Mathf.clamp(0.48f * w1 + 0.28f * w2 + 0.42f * w3);
                        float mg = Mathf.clamp(0.94f * w1 + 0.88f * w2 + 0.58f * w3);
                        mC1 = Color.toFloatBits(mr, mg, 1.0f, midA);

                        float cr = Mathf.clamp(0.94f * w1 + 0.56f * w2 + 0.58f * w3);
                        float cg = Mathf.clamp(1.00f * w1 + 0.95f * w2 + 0.72f * w3);
                        cC1 = Color.toFloatBits(cr, cg, 1.0f, coreA);
                    }else{
                        active = false;
                        hC1 = Color.toFloatBits(0.16f, 0.78f, 1.0f, 0f);
                        mC1 = Color.toFloatBits(0.38f, 0.90f, 1.0f, 0f);
                        cC1 = Color.toFloatBits(0.85f, 0.98f, 1.0f, 0f);
                    }
                }else{
                    hC1 = Color.toFloatBits(0.16f, 0.78f, 1.0f, 0f);
                    mC1 = Color.toFloatBits(0.38f, 0.90f, 1.0f, 0f);
                    cC1 = Color.toFloatBits(0.85f, 0.98f, 1.0f, 0f);
                }

                float hW = 0.70f;
                float mW = 0.38f;
                float cW = 0.16f;
                float hLx1 = px + nx * hW, hLy1 = py + ny * hW;
                float hRx1 = px - nx * hW, hRy1 = py - ny * hW;
                float mLx1 = px + nx * mW, mLy1 = py + ny * mW;
                float mRx1 = px - nx * mW, mRy1 = py - ny * mW;
                float cLx1 = px + nx * cW, cLy1 = py + ny * cW;
                float cRx1 = px - nx * cW, cRy1 = py - ny * cW;

                if(k > 0 && (prevActive || active)){
                    Fill.quad(hLx0, hLy0, hC0, hRx0, hRy0, hC0, hRx1, hRy1, hC1, hLx1, hLy1, hC1);
                    Fill.quad(mLx0, mLy0, mC0, mRx0, mRy0, mC0, mRx1, mRy1, mC1, mLx1, mLy1, mC1);
                    Fill.quad(cLx0, cLy0, cC0, cRx0, cRy0, cC0, cRx1, cRy1, cC1, cLx1, cLy1, cC1);
                }

                hLx0 = hLx1; hLy0 = hLy1; hRx0 = hRx1; hRy0 = hRy1; hC0 = hC1;
                mLx0 = mLx1; mLy0 = mLy1; mRx0 = mRx1; mRy0 = mRy1; mC0 = mC1;
                cLx0 = cLx1; cLy0 = cLy1; cRx0 = cRx1; cRy0 = cRy1; cC0 = cC1;
                prevActive = active;
            }
        }

        // ---- Serialization ----

        @Override
        public Object config(){
            return blockedMask;
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.b(blockedMask & 0xF);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                blockedMask = read.ub() & 0xF;
            }
            powerSmooth = Mathf.clamp(efficiency);
            needsPacketRebuild = true;
        }
    }

    private static float wrapWaveMod(float value, float period){
        float m = value % period;
        return m < 0f ? m + period : m;
    }

    private static float pickEdgeD(int dir, float e0, float e1, float e2, float e3){
        return dir == 0 ? e0 : (dir == 1 ? e1 : (dir == 2 ? e2 : e3));
    }
}
