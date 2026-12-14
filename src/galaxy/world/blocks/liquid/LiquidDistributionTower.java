package galaxy.world.blocks.liquid;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.liquid.*;
import mindustry.world.meta.*;

/**
 * 3x3 Wireless Liquid Distribution Tower (配液塔):
 * - Accepts liquid from adjacent conduits/pumps/tanks and wirelessly supplies linked buildings in range.
 * - Supports PowerNode-style tap-to-toggle connections (auto-links on first placement; tap buildings
 *   to connect/disconnect; double-tap the tower to clear or auto-link all in range).
 * - Smoothly fades liquid transfer beams in and out so ending transfers never vanish abruptly.
 */
public class LiquidDistributionTower extends Block{
    public static final Stat wirelessTransferStat = new Stat("galaxy-wireless-transfer", StatCat.liquids);

    /** Wireless transfer radius in world units (144f = 18 tiles). */
    public float range = 144f;
    /** Total liquid volume distributed wirelessly per tick across all linked receivers (3.0/tick = 180/s). */
    public float transferPerTick = 3f;
    /** Maximum liquid transferred to any single receiver per tick (1.0/tick = 60/s). */
    public float maxPerTargetPerTick = 1f;
    /** Maximum number of simultaneous wireless connections. */
    public int maxLinks = 16;

    /** Short anti-jitter hold (ticks) after the last real drop transferred before smooth fade-out begins. */
    public float beamHoldTicks = 3f;
    /** Per-tick alpha approach rate when ramping up vs fading out smoothly. */
    public float beamFadeInSpeed = 0.12f;
    public float beamFadeOutSpeed = 0.025f;

    public TextureRegion bottomRegion;
    public TextureRegion liquidRegion;

    private final Color tmpColor = new Color();

    public LiquidDistributionTower(String name){
        super(name);
        update = true;
        solid = true;
        hasLiquids = true;
        outputsLiquid = false;
        liquidCapacity = 600f;
        hasPower = true;
        consumesPower = true;
        configurable = true;
        saveConfig = false;
        copyConfig = true;
        clearOnDoubleTap = false;
        group = BlockGroup.liquids;
        envEnabled |= Env.space | Env.underwater;
        clipSize = range * 2.5f;

        config(Integer.class, (LiquidDistributionTowerBuild entity, Integer value) -> entity.toggleLink(value));
        config(Point2[].class, (LiquidDistributionTowerBuild entity, Point2[] points) -> entity.setLinksFromPoints(points));
    }

    @Override
    public void init(){
        clipSize = Math.max(clipSize, range * 2.5f);
        super.init();
    }

    @Override
    public void load(){
        super.load();
        bottomRegion = Core.atlas.find(name + "-bottom");
        liquidRegion = Core.atlas.find(name + "-liquid");
    }

    @Override
    public TextureRegion[] icons(){
        if(bottomRegion != null && bottomRegion.found()){
            return new TextureRegion[]{bottomRegion, region};
        }
        return new TextureRegion[]{region};
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        Drawf.dashCircle(x * Vars.tilesize + offset, y * Vars.tilesize + offset, range, Pal.placing);
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.range, range / Vars.tilesize, StatUnit.blocks);
        stats.add(wirelessTransferStat, Core.bundle.format(
            "galaxy.ldt.transfer-stat",
            Strings.autoFixed(transferPerTick * 60f, 0),
            Strings.autoFixed(maxPerTargetPerTick * 60f, 0),
            maxLinks
        ));
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("wireless-targets", (LiquidDistributionTowerBuild b) -> new Bar(
            () -> Core.bundle.format("galaxy.ldt.targets", b.links.size, maxLinks),
            () -> {
                Liquid liq = b.displayLiquid();
                return liq != null ? liq.color : Pal.accent;
            },
            () -> maxLinks > 0 ? Mathf.clamp((float)b.links.size / maxLinks) : 0f
        ));
    }

    public class LiquidDistributionTowerBuild extends Building{
        /** Packed tile positions of explicitly connected receivers. */
        public final IntSeq links = new IntSeq(false, 16);
        /** Parallel per-link beam alpha [0..1] for smooth fade-in and fade-out. */
        public final FloatSeq linkAlphas = new FloatSeq(false, 16);
        /** Parallel per-link target alpha [0..1] scaled by live transfer intensity. */
        public final FloatSeq linkTargets = new FloatSeq(false, 16);
        /** Parallel per-link hold countdown (ticks) after last transferred liquid. */
        public final FloatSeq linkHolds = new FloatSeq(false, 16);

        /** Buildings actively supplied this tick. */
        public final Seq<Building> activeTargets = new Seq<>(false, 16);
        private final Seq<Building> resolvedLinks = new Seq<>(false, 16);
        private float[] perTargetSent = new float[32];
        public @Nullable Liquid lastLiquid = null;

        private void ensureVisualSync(){
            while(linkAlphas.size < links.size) linkAlphas.add(0f);
            while(linkTargets.size < links.size) linkTargets.add(0f);
            while(linkHolds.size < links.size) linkHolds.add(0f);
            if(linkAlphas.size > links.size) linkAlphas.truncate(links.size);
            if(linkTargets.size > links.size) linkTargets.truncate(links.size);
            if(linkHolds.size > links.size) linkHolds.truncate(links.size);
        }

        private void removeLinkAt(int idx){
            links.removeIndex(idx);
            if(idx < linkAlphas.size) linkAlphas.removeIndex(idx);
            if(idx < linkTargets.size) linkTargets.removeIndex(idx);
            if(idx < linkHolds.size) linkHolds.removeIndex(idx);
        }

        public @Nullable Liquid displayLiquid(){
            if(liquids != null && liquids.currentAmount() > 0.01f && liquids.current() != null){
                return liquids.current();
            }
            return lastLiquid;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            if(source instanceof LiquidDistributionTowerBuild) return false;
            if(liquids == null || liquid == null) return false;
            return (liquids.currentAmount() <= 0.01f || liquids.current() == liquid)
                && liquids.get(liquid) < liquidCapacity;
        }

        /** Structural eligibility for linking: same-team liquid consumers inside range (never conduits/tanks/towers). */
        public boolean isLinkable(Building other){
            if(other == null || other == this || other.block == null || !other.isAdded() || other.dead() || other.team != team) return false;
            if(other instanceof LiquidDistributionTowerBuild) return false;
            if(other.block instanceof LiquidBlock || other.block instanceof LiquidBridge) return false;
            if(other.block.group == BlockGroup.liquids) return false;
            if(!other.block.hasLiquids || other.liquids == null) return false;
            return within(other, range + other.block.size * Vars.tilesize * 0.5f);
        }

        /** Live transfer eligibility for a specific liquid. */
        public boolean isValidReceiver(Building other, Liquid liquid){
            if(liquid == null || !isLinkable(other)) return false;
            if(!other.acceptLiquid(this, liquid)) return false;
            return other.liquids.get(liquid) < other.block.liquidCapacity - 0.001f;
        }

        /** Adds link if absent, or removes if already present (PowerNode-style toggle). */
        public void toggleLink(int pos){
            ensureVisualSync();
            int existing = links.indexOf(pos);
            if(existing >= 0){
                removeLinkAt(existing);
                return;
            }
            if(links.size >= maxLinks) return;
            Building other = Vars.world != null ? Vars.world.build(pos) : null;
            if(other != null && isLinkable(other)){
                links.add(pos);
                linkAlphas.add(0f);
                linkTargets.add(0f);
                linkHolds.add(0f);
            }
        }

        /** Replaces all links directly with explicit Building targets (useful for tests/helpers). */
        public void addDirectLink(Building other){
            ensureVisualSync();
            if(other == null || !isLinkable(other) || links.size >= maxLinks) return;
            int pos = other.pos();
            if(!links.contains(pos)){
                links.add(pos);
                linkAlphas.add(0f);
                linkTargets.add(0f);
                linkHolds.add(0f);
            }
        }

        public void setLinksFromPoints(Point2[] points){
            links.clear();
            linkAlphas.clear();
            linkTargets.clear();
            linkHolds.clear();
            if(points == null || Vars.world == null || tile == null) return;
            for(Point2 p : points){
                if(p == null) continue;
                Building other = Vars.world.build(tile.x + p.x, tile.y + p.y);
                if(other != null && isLinkable(other) && !links.contains(other.pos()) && links.size < maxLinks){
                    links.add(other.pos());
                    linkAlphas.add(0f);
                    linkTargets.add(0f);
                    linkHolds.add(0f);
                }
            }
        }

        public Point2[] collectAutoLinkPoints(){
            Seq<Point2> pts = new Seq<>(Point2.class);
            if(Vars.indexer != null && tile != null){
                Vars.indexer.eachBlock(this, range, this::isLinkable, other -> {
                    if(pts.size < maxLinks){
                        pts.add(new Point2(other.tileX() - tile.x, other.tileY() - tile.y));
                    }
                });
            }
            return pts.toArray();
        }

        @Override
        public void playerPlaced(Object config){
            super.playerPlaced(config);
            if(config == null && links.isEmpty() && Vars.indexer != null){
                Point2[] auto = collectAutoLinkPoints();
                if(auto.length > 0){
                    configure(auto);
                }
            }
        }

        @Override
        public boolean onConfigureBuildTapped(Building other){
            if(other == this){
                if(links.isEmpty()){
                    configure(collectAutoLinkPoints());
                }else{
                    configure(new Point2[0]);
                }
                return false;
            }
            if(isLinkable(other)){
                configure(other.pos());
                return false;
            }
            return true;
        }

        @Override
        public Object config(){
            if(tile == null) return new Point2[0];
            Point2[] out = new Point2[links.size];
            for(int i = 0; i < links.size; i++){
                int p = links.get(i);
                out[i] = new Point2(Point2.x(p) - tile.x, Point2.y(p) - tile.y);
            }
            return out;
        }

        /** Distributes available liquid fairly across the given eligible receivers, returning total transferred. */
        public float distributeTo(Seq<Building> receivers, Liquid liquid, float dt){
            activeTargets.clear();
            if(liquid == null || liquids == null || dt <= 0f) return 0f;

            float available = liquids.get(liquid);
            float totalBudget = Math.min(available, transferPerTick * dt);
            if(totalBudget <= 0.0001f) return 0f;

            Seq<Building> valid = new Seq<>(false, receivers.size);
            for(int i = 0; i < receivers.size; i++){
                Building b = receivers.get(i);
                if(isValidReceiver(b, liquid)){
                    valid.add(b);
                }
            }
            if(valid.isEmpty()) return 0f;

            float capPerTarget = maxPerTargetPerTick * dt;
            if(perTargetSent.length < valid.size){
                perTargetSent = new float[valid.size];
            }
            for(int i = 0; i < valid.size; i++) perTargetSent[i] = 0f;

            float remainingBudget = totalBudget;
            float totalSent = 0f;

            for(int pass = 0; pass < 2 && remainingBudget > 0.0001f; pass++){
                int needers = 0;
                for(int i = 0; i < valid.size; i++){
                    Building b = valid.get(i);
                    float room = b.block.liquidCapacity - b.liquids.get(liquid);
                    float remCap = capPerTarget - perTargetSent[i];
                    if(room > 0.001f && remCap > 0.001f && b.acceptLiquid(this, liquid)){
                        needers++;
                    }
                }
                if(needers == 0) break;

                float share = remainingBudget / needers;
                for(int i = 0; i < valid.size; i++){
                    Building b = valid.get(i);
                    float remCap = capPerTarget - perTargetSent[i];
                    if(remCap <= 0.0001f || !b.acceptLiquid(this, liquid)) continue;
                    float room = b.block.liquidCapacity - b.liquids.get(liquid);
                    float give = Math.min(Math.min(share, remCap), Math.min(room, remainingBudget));
                    if(give > 0.0001f){
                        b.handleLiquid(this, liquid, give);
                        liquids.remove(liquid, give);
                        perTargetSent[i] += give;
                        remainingBudget -= give;
                        totalSent += give;
                        if(!activeTargets.contains(b, true)){
                            activeTargets.add(b);
                        }
                    }
                }
            }

            // Refresh hold timers & flow-proportional beam targets only for receivers that actually received fluid
            for(int i = 0; i < valid.size; i++){
                float sentAmount = perTargetSent[i];
                if(sentAmount <= 0.0005f) continue;
                int idx = links.indexOf(valid.get(i).pos());
                if(idx >= 0 && idx < linkHolds.size){
                    float ratio = Mathf.clamp(sentAmount / Math.max(0.0001f, capPerTarget));
                    float targetAlpha = Mathf.clamp(0.22f + 0.78f * Mathf.sqrt(ratio), 0.22f, 1f);
                    linkHolds.set(idx, beamHoldTicks);
                    linkTargets.set(idx, targetAlpha);
                }
            }

            return totalSent;
        }

        /** Updates per-link hold timers & smooth alpha transitions (fade-in on active, gradual fade-out when stopped). */
        public void updateBeamAlphas(float dt){
            ensureVisualSync();
            for(int i = 0; i < links.size; i++){
                float hold = linkHolds.get(i);
                float alpha = linkAlphas.get(i);
                float target = linkTargets.get(i);
                if(hold > 0f && target > 0.001f){
                    linkHolds.set(i, Math.max(0f, hold - dt));
                    float spd = target < alpha ? beamFadeOutSpeed : beamFadeInSpeed;
                    linkAlphas.set(i, Mathf.approach(alpha, target, spd * dt));
                }else{
                    linkTargets.set(i, 0f);
                    linkAlphas.set(i, Mathf.approach(alpha, 0f, beamFadeOutSpeed * dt));
                }
            }
        }

        @Override
        public void updateTile(){
            super.updateTile();
            ensureVisualSync();
            activeTargets.clear();
            resolvedLinks.clear();

            if(Vars.world != null){
                for(int i = links.size - 1; i >= 0; i--){
                    Building other = Vars.world.build(links.get(i));
                    if(!isLinkable(other)){
                        removeLinkAt(i);
                    }else{
                        resolvedLinks.add(other);
                    }
                }
            }

            if(liquids != null && liquids.currentAmount() > 0.001f && liquids.current() != null){
                lastLiquid = liquids.current();
                if(efficiency > 0.001f && resolvedLinks.any()){
                    distributeTo(resolvedLinks, liquids.current(), edelta());
                }
            }

            updateBeamAlphas(delta());
        }

        @Override
        public void draw(){
            if(bottomRegion != null && bottomRegion.found()){
                Draw.rect(bottomRegion, x, y);
            }
            if(liquidRegion != null && liquidRegion.found() && liquids != null && liquids.currentAmount() > 0.001f){
                Drawf.liquid(liquidRegion, x, y, Mathf.clamp(liquids.currentAmount() / liquidCapacity), liquids.current().color);
            }
            Draw.rect(region, x, y);

            Liquid drawLiq = displayLiquid();
            if(drawLiq != null && Vars.world != null && links.size > 0){
                ensureVisualSync();
                float prevZ = Draw.z();
                Draw.z(Layer.power - 0.1f);
                tmpColor.set(drawLiq.color).lerp(Color.white, 0.45f);

                for(int i = 0; i < links.size; i++){
                    float rawAlpha = linkAlphas.get(i);
                    if(rawAlpha <= 0.005f) continue;

                    Building t = Vars.world.build(links.get(i));
                    if(t == null || !t.isAdded() || t.dead()) continue;

                    float vis = Interp.smooth.apply(rawAlpha);

                    Draw.color(drawLiq.color, 0.25f * vis);
                    Lines.stroke(2.8f * (0.4f + 0.6f * vis));
                    Lines.line(x, y, t.x, t.y);

                    Draw.color(tmpColor, 0.68f * vis);
                    Lines.stroke(1.1f * (0.35f + 0.65f * vis));
                    Lines.line(x, y, t.x, t.y);

                    for(int p = 0; p < 2; p++){
                        float frac = ((Time.time * 0.022f + i * 0.17f + p * 0.5f) % 1f);
                        float px = Mathf.lerp(x, t.x, frac);
                        float py = Mathf.lerp(y, t.y, frac);
                        Draw.color(tmpColor, 0.85f * vis);
                        Fill.circle(px, py, 2.3f * vis);
                    }

                    Draw.color(drawLiq.color, 0.45f * vis);
                    Lines.stroke(1.2f * vis);
                    Lines.poly(t.x, t.y, 8, Math.max(4f, t.block.size * Vars.tilesize * 0.36f), Time.time * 0.8f);
                }

                Draw.reset();
                Draw.z(prevZ);
            }
        }

        @Override
        public void drawConfigure(){
            Drawf.circles(x, y, block.size * Vars.tilesize / 2f + 1f + Mathf.absin(Time.time, 4f, 1f));
            Color col = displayLiquid() != null ? displayLiquid().color : Pal.accent;
            Drawf.dashCircle(x, y, range, col);

            if(Vars.indexer != null){
                Vars.indexer.eachBlock(this, range, this::isLinkable, other -> {
                    boolean linked = links.contains(other.pos());
                    if(linked){
                        Draw.color(Pal.place, 0.45f);
                        Lines.stroke(1.5f);
                        Lines.line(x, y, other.x, other.y);
                        Draw.reset();
                        Drawf.square(other.x, other.y, other.block.size * Vars.tilesize / 2f + 1f, Pal.place);
                    }else if(links.size < maxLinks){
                        Drawf.square(other.x, other.y, other.block.size * Vars.tilesize / 2f + 1f, Pal.gray);
                    }
                });
            }
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            Color col = displayLiquid() != null ? displayLiquid().color : Pal.accent;
            Drawf.dashCircle(x, y, range, col);
            if(Vars.world != null){
                for(int i = 0; i < links.size; i++){
                    Building t = Vars.world.build(links.get(i));
                    if(t != null && t.isAdded() && !t.dead()){
                        Drawf.selected(t, col);
                    }
                }
            }
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.s(links.size);
            for(int i = 0; i < links.size; i++){
                write.i(links.get(i));
            }
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            links.clear();
            linkAlphas.clear();
            linkTargets.clear();
            linkHolds.clear();
            if(revision >= 1){
                int count = read.s();
                for(int i = 0; i < count; i++){
                    int pos = read.i();
                    if(i < maxLinks){
                        links.add(pos);
                        linkAlphas.add(0f);
                        linkTargets.add(0f);
                        linkHolds.add(0f);
                    }
                }
            }
        }
    }
}
