package galaxy.world.blocks.distribution;

import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.world.blocks.production.*;
import mindustry.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.heat.*;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.production.*;
import mindustry.world.meta.*;

/**
 * Abstract base for undirected 1x1 thermal network components (Copper Heat Pipe
 * & Copper Heat Router). Contiguous undirected blocks form a single lossless
 * thermal network that aggregates heat from all adjacent heat producers and
 * distributes it proportionally by demand exclusively to enabled heat consumers
 * connected to the network (wasting zero heat on unused or dead-end branches).
 */
public abstract class UndirectedHeatBlock extends HeatConductor{

    public UndirectedHeatBlock(String name){
        super(name);
        size = 1;
        rotate = false;
        solid = false;
        underBullets = true;
        floating = true;
        group = BlockGroup.heat;
        priority = TargetPriority.transport;
        canOverdrive = false;
        splitHeat = false;
        visualMaxHeat = 15f;
        configurable = true;
        saveConfig = true;
        copyConfig = false;
        envEnabled = Env.any;
        envDisabled = Env.none;

        config(Integer.class, (UndirectedHeatBuild build, Integer mask) -> {
            build.setBlockedMask(mask == null ? 0 : (mask & 0xF));
        });
        configClear((UndirectedHeatBuild build) -> build.setBlockedMask(0));
    }

    public static boolean isRealHeatConsumer(Building b){
        if(b == null || !b.enabled) return false;
        if(b instanceof HeatConsumer && !(b instanceof HeatConductorBuild)) return true;
        return b.block instanceof Turret t && t.heatRequirement > 0f;
    }

    public static boolean canProducerOutputTo(Building producer, Building receiver){
        if(producer == null || receiver == null || producer.team != receiver.team) return false;
        if(!(producer instanceof HeatBlock)) return false;
        if(!producer.block.rotate) return true;
        int rel = receiver.relativeTo(producer);
        boolean split = producer.block instanceof HeatConductor cond && cond.splitHeat;
        return split ? (rel != producer.rotation) : ((rel + 2) % 4 == producer.rotation);
    }

    private static boolean canExternalConductorAccept(HeatConductorBuild receiver, Building source){
        if(!receiver.enabled || receiver instanceof UndirectedHeatBuild) return false;
        if(!receiver.block.rotate) return true;
        int rel = receiver.relativeTo(source);
        boolean split = receiver.block instanceof HeatConductor cond && cond.splitHeat;
        return split ? rel == Mathf.mod(receiver.rotation + 2, 4) : rel != receiver.rotation;
    }

    private static boolean externalConductorLeadsToConsumer(HeatConductorBuild start, IntSet ignoreNetworkIds){
        IntSet visited = new IntSet();
        visited.add(start.id());

        Seq<HeatConductorBuild> queue = new Seq<>();
        queue.add(start);

        int maxVisited = 256;
        while(!queue.isEmpty() && visited.size < maxVisited){
            HeatConductorBuild curr = queue.pop();
            if(!curr.enabled) continue;

            boolean currSplit = curr.block instanceof HeatConductor cond && cond.splitHeat;
            for(Building nb : curr.proximity){
                if(nb == null || nb.team != start.team || ignoreNetworkIds.contains(nb.id())) continue;

                if(curr.block.rotate){
                    int rel = nb.relativeTo(curr);
                    if(!currSplit){
                        if((rel + 2) % 4 != curr.rotation) continue;
                    }else{
                        if(rel == curr.rotation) continue;
                    }
                }

                if(isRealHeatConsumer(nb)) return true;

                if(nb instanceof HeatConductorBuild nextCond
                    && !(nextCond instanceof UndirectedHeatBuild)
                    && canExternalConductorAccept(nextCond, curr)
                    && visited.add(nextCond.id())){
                    queue.add(nextCond);
                }
            }
        }
        return false;
    }

    private static float consumerDemandWeight(Building b){
        if(b instanceof HeatConsumer hc){
            return Math.max(hc.heatRequirement(), 1f);
        }
        if(b.block instanceof Turret t && t.heatRequirement > 0f){
            return Math.max(t.heatRequirement, 1f);
        }
        return 15f;
    }

    // Cached heat-role classification for any modded or vanilla Block:
    // 0 = non-thermal, 1 = omnidirectional consumer/conductor, 2 = directional producer
    private static final ObjectMap<Block, Byte> heatBlockRoleCache = new ObjectMap<>();

    private static byte classifyHeatBlock(Block block){
        if(block == null) return 0;
        Byte cached = heatBlockRoleCache.get(block);
        if(cached != null) return cached;

        byte role = 0;
        if(block instanceof UndirectedHeatBlock
            || block instanceof HeatCrafter
            || block instanceof HeatMultiRecipeCrafter
            || block instanceof VariableReactor
            || block instanceof HeatConductor
            || (block instanceof Turret t && t.heatRequirement > 0f)){
            role = 1;
        }else if(block instanceof HeatProducer
            || block instanceof HeaterGenerator
            || block instanceof NuclearReactor){
            role = 2;
        }else if(block.buildType != null){
            // Generic fallback for any custom mod block implementing HeatConsumer or HeatBlock
            try{
                Building proto = block.buildType.get();
                if(proto instanceof HeatConsumer){
                    role = 1;
                }else if(proto instanceof HeatBlock){
                    role = 2;
                }
            }catch(Throwable ignored){
                role = 0;
            }
        }
        heatBlockRoleCache.put(block, role);
        return role;
    }

    public static boolean canVisuallyConnect(Tile tile, int otherx, int othery, int otherrot, Block otherblock){
        if(tile == null || otherblock == null) return false;
        byte role = classifyHeatBlock(otherblock);
        if(role == 1) return true;
        if(role == 2){
            if(!otherblock.rotate) return true;
            Tile edge = Edges.getFacingEdge(otherblock, otherx, othery, tile);
            return edge != null && edge.relativeTo(tile) == otherrot;
        }
        return false;
    }

    public static boolean canVisuallyConnectBuild(Tile tile, Building other){
        if(tile == null || other == null || other.block == null) return false;
        if(other instanceof HeatConsumer) return true;
        if(canVisuallyConnect(tile, other.tileX(), other.tileY(), other.rotation, other.block)) return true;
        if(other instanceof HeatBlock){
            if(!other.block.rotate) return true;
            Tile edge = Edges.getFacingEdge(other.block, other.tileX(), other.tileY(), tile);
            return edge != null && edge.relativeTo(tile) == other.rotation;
        }
        return false;
    }

    public static int computeTileConnectMask(Tile tile){
        if(tile == null) return 0;
        int mask = 0;
        for(int d = 0; d < 4; d++){
            Building other = tile.nearbyBuild(d);
            if(other != null && other.team == tile.team() && canVisuallyConnectBuild(tile, other)){
                mask |= (1 << d);
            }
        }
        return mask;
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
            return false; // Keep scanning so all 4 adjacent neighbors are discovered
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
                int otherBlocked = (p.block instanceof UndirectedHeatBlock && p.config instanceof Integer om) ? (om & 0xF) : 0;
                if((otherBlocked & (1 << opp)) != 0) continue;
                if(canVisuallyConnect(tile, p.x, p.y, p.rotation, p.block)){
                    mask |= (1 << d);
                }
            }else{
                Building worldNb = tile.nearbyBuild(d);
                if(worldNb != null && worldNb.team == Vars.player.team()
                    && canVisuallyConnect(tile, worldNb.tileX(), worldNb.tileY(), worldNb.rotation, worldNb.block)){
                    int opp = (d + 2) & 3;
                    if(worldNb instanceof UndirectedHeatBuild ub && ub.isSideBlocked(opp)) continue;
                    mask |= (1 << d);
                }
            }
        }
        return mask;
    }

    public abstract class UndirectedHeatBuild extends HeatConductorBuild{
        public float outputHeat = 0f;
        public float smoothHeat = 0f;
        public int connectMask = 0;
        /** Bitmask of manually disconnected sides (E=1, N=2, W=4, S=8). */
        public int blockedMask = 0;

        public boolean isSideBlocked(int dir){
            return (blockedMask & (1 << (dir & 3))) != 0;
        }

        public boolean isConnectedTo(Building other){
            if(other == null) return false;
            int dir = relativeTo(other);
            if(dir < 0 || dir > 3) return false;
            if(isSideBlocked(dir)) return false;
            if(other instanceof UndirectedHeatBuild ub && ub.isSideBlocked((dir + 2) & 3)){
                return false;
            }
            return true;
        }

        public int getPotentialConnectMask(){
            return computeTileConnectMask(tile);
        }

        public void refreshConnectMask(){
            if(tile == null){
                connectMask = 0;
                return;
            }
            int mask = 0;
            for(int d = 0; d < 4; d++){
                Building other = tile.nearbyBuild(d);
                if(other != null && other.team == team
                    && canVisuallyConnectBuild(tile, other)
                    && isConnectedTo(other)){
                    mask |= (1 << d);
                }
            }
            connectMask = mask;
        }

        public void setBlockedMask(int newMask){
            int masked = newMask & 0xF;
            if(blockedMask == masked) return;
            blockedMask = masked;
            refreshConnectMask();
            for(int d = 0; d < 4; d++){
                Building nb = nearby(d);
                if(nb instanceof UndirectedHeatBuild ub && ub.team == team){
                    ub.refreshConnectMask();
                }
            }
        }

        private void toggleSide(int dir){
            int bit = 1 << (dir & 3);
            int opp = (dir + 2) & 3;
            Building nb = nearby(dir);
            boolean nbBlocks = nb instanceof UndirectedHeatBuild ub && ub.team == team && ub.isSideBlocked(opp);
            boolean currentlyConnected = !isSideBlocked(dir) && !nbBlocks;

            if(currentlyConnected){
                configure(blockedMask | bit);
            }else{
                if(isSideBlocked(dir)){
                    configure(blockedMask & ~bit);
                }
                if(nbBlocks){
                    UndirectedHeatBuild ub = (UndirectedHeatBuild)nb;
                    ub.configure(ub.blockedMask & ~(1 << opp));
                }
            }
        }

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
            btn.update(() -> {
                Building nb = nearby(dir);
                boolean nbBlocks = nb instanceof UndirectedHeatBuild ub && ub.team == team && ub.isSideBlocked((dir + 2) & 3);
                boolean connected = !isSideBlocked(dir) && !nbBlocks;
                btn.setChecked(connected);
                btn.getStyle().imageCheckedColor = Color.valueOf("ffc854");
                btn.getStyle().imageUpColor = Color.valueOf("9a9da8");
            });
            // Clone style so buttons do not mutate shared Styles.clearTogglei
            btn.setStyle(new ImageButton.ImageButtonStyle(Styles.clearTogglei));
        }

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
        }

        @Override
        public void onProximityUpdate(){
            super.onProximityUpdate();
            refreshConnectMask();
        }

        @Override
        public float heat(){
            return enabled ? outputHeat : 0f;
        }

        @Override
        public float heatFrac(){
            return enabled ? Mathf.clamp(heat / Math.max(visualMaxHeat, 1f), 0f, 1.5f) : 0f;
        }

        @Override
        public void updateHeat(){
            long uid = Vars.state.updateId;
            if(lastHeatUpdate == uid) return;

            if(!enabled){
                lastHeatUpdate = uid;
                heat = 0f;
                outputHeat = 0f;
                cameFrom.clear();
                return;
            }

            solveNetwork(this, uid);
        }

        @Override
        public void updateTile(){
            super.updateTile();
            float target = Mathf.clamp(heat / Math.max(visualMaxHeat, 1f), 0f, 1.5f);
            smoothHeat = Mathf.lerpDelta(smoothHeat, target, 0.14f);
        }
    }

    private static void solveNetwork(UndirectedHeatBuild seed, long updateId){
        // 1. Gather all enabled UndirectedHeatBuild nodes in this connected component
        Seq<UndirectedHeatBuild> nodes = new Seq<>();
        IntSet networkIds = new IntSet();
        Seq<UndirectedHeatBuild> queue = new Seq<>();

        networkIds.add(seed.id());
        queue.add(seed);

        while(!queue.isEmpty()){
            UndirectedHeatBuild curr = queue.pop();
            curr.lastHeatUpdate = updateId;
            nodes.add(curr);

            for(Building nb : curr.proximity){
                if(nb instanceof UndirectedHeatBuild ub
                    && ub.team == seed.team
                    && ub.enabled
                    && curr.isConnectedTo(ub)
                    && networkIds.add(ub.id())){
                    queue.add(ub);
                }
            }
        }

        // 2. Collect external heat producers feeding the network & active external heat consumers
        float totalInputHeat = 0f;
        IntSet producerIds = new IntSet();
        OrderedMap<Building, Seq<UndirectedHeatBuild>> consumerPorts = new OrderedMap<>();
        ObjectMap<UndirectedHeatBuild, Float> portRawSum = new ObjectMap<>();
        ObjectIntMap<UndirectedHeatBuild> portTouchCount = new ObjectIntMap<>();

        for(UndirectedHeatBuild node : nodes){
            node.cameFrom.clear();
            node.outputHeat = 0f;

            for(Building nb : node.proximity){
                if(nb == null || nb.team != seed.team || networkIds.contains(nb.id()) || !node.isConnectedTo(nb)) continue;

                boolean feedsNetwork = false;
                if(nb instanceof HeatBlock heater && canProducerOutputTo(nb, node)){
                    // Prevent cycles through external vanilla HeatConductors
                    boolean cycles = nb instanceof HeatConductorBuild extHc && containsAny(extHc.cameFrom, networkIds);
                    if(!cycles){
                        if(heater instanceof HeatConductorBuild cond){
                            cond.updateHeat();
                        }
                        float diff = Math.min(Math.abs(nb.x - node.x), Math.abs(nb.y - node.y)) / 8f;
                        int contactPoints = Math.min((int)(node.block.size / 2f + nb.block.size / 2f - diff), Math.min(nb.block.size, node.block.size));
                        float add = heater.heat() / nb.block.size * contactPoints;
                        boolean nbSplit = nb.block instanceof HeatConductor cond && cond.splitHeat;
                        if(nbSplit){
                            add /= 3f;
                        }
                        totalInputHeat += add;
                        producerIds.add(nb.id());
                        if(nb instanceof HeatConductorBuild extHc){
                            producerIds.addAll(extHc.cameFrom);
                        }
                    }
                    feedsNetwork = true;
                }

                if(!feedsNetwork && nb.enabled){
                    boolean isConsumer = isRealHeatConsumer(nb);
                    if(!isConsumer && nb instanceof HeatConductorBuild extCond
                        && canExternalConductorAccept(extCond, node)
                        && externalConductorLeadsToConsumer(extCond, networkIds)){
                        isConsumer = true;
                    }
                    if(isConsumer){
                        Seq<UndirectedHeatBuild> ports = consumerPorts.get(nb, Seq::new);
                        if(!ports.contains(node, true)){
                            ports.add(node);
                        }
                    }
                }
            }
        }

        // 3. Assign total network heat to every node & distribute zero-loss per-consumer shares
        for(UndirectedHeatBuild node : nodes){
            node.heat = totalInputHeat;
            node.cameFrom.addAll(producerIds);
        }

        if(totalInputHeat <= 0.0001f || consumerPorts.size == 0) return;

        float totalWeight = 0f;
        for(Building consumer : consumerPorts.keys()){
            totalWeight += consumerDemandWeight(consumer);
        }
        if(totalWeight <= 0f) return;

        for(ObjectMap.Entry<Building, Seq<UndirectedHeatBuild>> entry : consumerPorts.entries()){
            Building consumer = entry.key;
            Seq<UndirectedHeatBuild> ports = entry.value;
            if(ports.isEmpty()) continue;

            float share = totalInputHeat * (consumerDemandWeight(consumer) / totalWeight);
            float perPort = share / ports.size;
            for(UndirectedHeatBuild port : ports){
                portRawSum.put(port, portRawSum.get(port, 0f) + perPort);
                portTouchCount.increment(port, 0, 1);
            }
        }

        for(ObjectMap.Entry<UndirectedHeatBuild, Float> entry : portRawSum.entries()){
            UndirectedHeatBuild port = entry.key;
            int touches = Math.max(1, portTouchCount.get(port, 1));
            port.outputHeat = entry.value / touches;
        }
    }

    private static boolean containsAny(IntSet a, IntSet b){
        if(a == null || a.size == 0 || b == null || b.size == 0) return false;
        IntSet.IntSetIterator it = b.iterator();
        while(it.hasNext){
            if(a.contains(it.next())) return true;
        }
        return false;
    }
}
