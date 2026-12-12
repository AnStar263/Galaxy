package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

/**
 * Red Alert 2-inspired Prism Tower (2x2 omnidirectional prism defense tower):
 * - Single-attacker arbitration: within a linked cluster, only the frontmost ready tower
 *   becomes the primary attacker.
 * - Multi-hop cascading energy relay: up to `maxLinks` friendly Prism Towers within `linkRange`
 *   relay glowing energy beams & pulses hop-by-hop into the primary tower during `chargeTime`.
 * - Huge AoE energy detonation: upon full charge, fires a blinding white-cyan main prism beam
 *   that unleashes a massive expanding energy nova at the target point, dealing heavy AoE damage.
 */
public class PrismTower extends PowerTurret{
    public float baseDamage = 220f;
    public float linkRange = 144f;
    public int maxLinks = 8;
    public float linkDamageBonus = 1.0f;
    public float chargeTime = 35f;
    public float baseBlastRadius = 44f;
    public float blastRadiusPerLink = 10f;

    public static class BeamData{
        public final float x1, y1, x2, y2, width;
        public final Color outer;

        public BeamData(float x1, float y1, float x2, float y2, float width, Color outer){
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.width = width;
            this.outer = outer;
        }
    }

    public static class NovaData{
        public final float radius;
        public final Color outer;

        public NovaData(float radius, Color outer){
            this.radius = radius;
            this.outer = outer;
        }
    }

    public static final Effect prismMainBeamFx = new Effect(28f, 460f, e -> {
        if(!(e.data instanceof BeamData d)) return;
        float fout = e.fout();
        Draw.z(Layer.bullet + 1.2f);
        Draw.blend(Blending.additive);

        // Wide cyan outer laser sheath (unchanged)
        Draw.color(d.outer, 0.72f * fout);
        Lines.stroke(d.width * fout);
        Lines.line(d.x1, d.y1, d.x2, d.y2, false);

        // Blinding white inner core beam (unchanged)
        Draw.color(Color.white, fout);
        Lines.stroke(Math.max(1.8f, d.width * 0.45f * fout));
        Lines.line(d.x1, d.y1, d.x2, d.y2, false);

        // Clean circular origin & terminal crystal glow (no polygon spikes)
        Draw.color(d.outer, 0.85f * fout);
        Fill.circle(d.x2, d.y2, d.width * 1.15f * fout);
        Draw.color(Color.white, fout);
        Fill.circle(d.x2, d.y2, d.width * 0.55f * fout);
        Fill.circle(d.x1, d.y1, d.width * 0.75f * fout);

        Draw.blend();
        Draw.reset();
    });

    public static final Effect prismRelayFlashFx = new Effect(18f, 320f, e -> {
        if(!(e.data instanceof BeamData d)) return;
        float fout = e.fout();
        Draw.z(Layer.bullet + 1.0f);
        Draw.blend(Blending.additive);

        Draw.color(d.outer, 0.78f * fout);
        Lines.stroke(d.width * fout);
        Lines.line(d.x1, d.y1, d.x2, d.y2, false);

        Draw.color(Color.white, 0.95f * fout);
        Lines.stroke(Math.max(1.2f, d.width * 0.42f * fout));
        Lines.line(d.x1, d.y1, d.x2, d.y2, false);

        Draw.blend();
        Draw.reset();
    });

    public static final Effect prismNovaFx = new Effect(30f, 360f, e -> {
        if(!(e.data instanceof NovaData d)) return;
        float rad = d.radius;

        Draw.z(Layer.effect + 1f);
        Draw.blend(Blending.additive);

        // 1. Fast expanding crisp circular shockwave ring (vanilla blastExplosion / massiveExplosion style)
        e.scaled(10f, i -> {
            Draw.color(d.outer, 0.9f * i.fout());
            Lines.stroke(Math.max(1.2f, 4.0f * i.fout()));
            Lines.circle(e.x, e.y, 4f + i.fin() * rad);
        });

        // 2. Softer secondary expanding circular shockwave + brief central circular flash
        Draw.color(Color.white, 0.85f * e.fout());
        Lines.stroke(Math.max(0.8f, 2.2f * e.fout()));
        Lines.circle(e.x, e.y, 3f + e.finpow() * rad * 0.92f);

        e.scaled(8f, i -> {
            Draw.color(d.outer, 0.45f * i.fout());
            Fill.circle(e.x, e.y, (0.25f + 0.55f * i.fin()) * rad * 0.65f);
            Draw.color(Color.white, 0.9f * i.fout());
            Fill.circle(e.x, e.y, (0.2f + 0.35f * i.fin()) * rad * 0.32f);
        });

        // 3. Expanding circular blast clouds / puffs
        Draw.color(d.outer, 0.72f * e.fout());
        Angles.randLenVectors(e.id, 12, 3f + rad * 0.88f * e.finpow(), (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * Math.min(10f, rad * 0.14f) + 1.2f);
        });
        Draw.color(Color.white, 0.85f * e.fout());
        Angles.randLenVectors(e.id + 2, 7, 2f + rad * 0.55f * e.finpow(), (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * Math.min(6f, rad * 0.085f) + 0.8f);
        });

        // 4. Radial spark line streaks
        Draw.color(Color.white, 0.9f * e.fout());
        Lines.stroke(Math.max(0.8f, 1.8f * e.fout()));
        Angles.randLenVectors(e.id + 1, 10, 2f + rad * 0.95f * e.finpow(), (x, y) -> {
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2f + e.fout() * 6f);
        });

        Drawf.light(e.x, e.y, rad * 1.8f, d.outer, 0.85f * e.fout());

        Draw.blend();
        Draw.reset();
    });

    public PrismTower(String name){
        super(name);
        size = 2;
        shootY = 0f;
        recoil = 0f;
        rotateSpeed = 360f;
        shootCone = 360f;
        hasPower = true;
        targetAir = true;
        targetGround = true;
        drawer = new DrawPrismTower();
    }

    @Override
    public void init(){
        super.init();
        clipSize = Math.max(clipSize, Math.max(range, linkRange) * 2.5f);
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.remove(Stat.ammo);
        stats.add(Stat.damage, baseDamage, StatUnit.none);
        stats.add(Stat.linkRange, linkRange / Vars.tilesize, StatUnit.blocks);
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        float wx = x * Vars.tilesize + offset;
        float wy = y * Vars.tilesize + offset;
        Drawf.dashCircle(wx, wy, linkRange, GalaxyFx.cyan);

        if(Vars.indexer != null && Vars.player != null){
            Vars.indexer.eachBlock(Vars.player.team(), wx, wy, linkRange,
                b -> b instanceof PrismTowerBuild,
                other -> Drawf.dashLine(GalaxyFx.cyan, wx, wy, other.x, other.y)
            );
        }
        Draw.reset();
    }

    public static class DrawPrismTower extends DrawBlock{
        public TextureRegion region;
        public TextureRegion heatRegion;

        @Override
        public void load(Block block){
            region = Core.atlas.find(block.name);
            heatRegion = Core.atlas.find(block.name + "-heat");
        }

        @Override
        public void draw(Building build){
            Draw.rect(region, build.x, build.y);

            if(!(build instanceof PrismTowerBuild pb)) return;
            PrismTower block = (PrismTower)pb.block;

            float reloadFrac = block.reload > 0f ? Mathf.clamp(pb.reloadCounter / block.reload, 0f, 1f) : 0f;
            if(reloadFrac > 0.05f && pb.enabled){
                float pulse = 0.85f + 0.15f * Mathf.absin(Time.time, 4f, 1f);
                Draw.blend(Blending.additive);
                Draw.color(GalaxyFx.cyan, 0.45f * reloadFrac * pulse);
                Fill.circle(pb.x, pb.y, 4.0f * reloadFrac);
                Draw.color(Color.white, 0.65f * reloadFrac);
                Fill.circle(pb.x, pb.y, 1.8f * reloadFrac);
                Draw.blend();
                Draw.color();
            }

            if(heatRegion.found() && pb.heat > 0.01f){
                Draw.blend(Blending.additive);
                Draw.color(GalaxyFx.cyan, pb.heat);
                Draw.rect(heatRegion, pb.x, pb.y);
                Draw.blend();
                Draw.color();
            }

            // 1. Live Red Alert 2 cascading energy relay beam + flowing energy pulses
            if(pb.relayTarget != null && pb.masterTower != null && pb.masterTower.isPrismCharging
                && pb.relayTarget.isValid()){
                Draw.z(Layer.bullet + 0.6f);
                Draw.blend(Blending.additive);

                float x1 = pb.x, y1 = pb.y;
                float x2 = pb.relayTarget.x, y2 = pb.relayTarget.y;
                float flicker = 0.85f + 0.15f * Mathf.absin(Time.time + pb.id * 3f, 2f, 1f);

                // Outer cyan energy transfer beam
                Draw.color(GalaxyFx.cyan, 0.72f * flicker);
                Lines.stroke(3.6f * flicker);
                Lines.line(x1, y1, x2, y2, false);

                // Blinding white core beam
                Draw.color(Color.white, 0.95f * flicker);
                Lines.stroke(1.4f);
                Lines.line(x1, y1, x2, y2, false);

                // 3 fast-flowing bright energy pulses traveling from supporter to relayTarget
                for(int i = 0; i < 3; i++){
                    float t = (Time.time * 0.085f + i / 3f) % 1f;
                    float px = Mathf.lerp(x1, x2, t);
                    float py = Mathf.lerp(y1, y2, t);
                    Draw.color(GalaxyFx.cyan, 0.8f);
                    Fill.circle(px, py, 3.6f);
                    Draw.color(Color.white, 1f);
                    Fill.circle(px, py, 1.9f);
                }

                // Supporter spire discharge ring
                Draw.color(GalaxyFx.cyan, 0.8f);
                Lines.stroke(1.6f);
                Lines.circle(x1, y1, 5.5f + 2f * Mathf.absin(Time.time, 3f, 1f));

                Draw.blend();
                Draw.reset();
            }

            // 2. Primary attacker spire charging orb & rotating prism diamond ring
            if(pb.isPrismCharging){
                float p = block.chargeTime > 0f ? Mathf.clamp(pb.chargeTimer / block.chargeTime, 0f, 1f) : 1f;
                int links = pb.networkSupporters.size;
                float orbR = (3.5f + links * 0.75f) * (0.35f + 0.65f * p);

                Draw.z(Layer.bullet + 0.9f);
                Draw.blend(Blending.additive);

                Draw.color(GalaxyFx.cyan, 0.65f + 0.35f * p);
                Fill.circle(pb.x, pb.y, orbR * 1.45f);
                Lines.stroke(1.8f);
                Lines.circle(pb.x, pb.y, orbR * 1.75f + 1.5f);

                Draw.color(Color.white, 0.95f);
                Fill.circle(pb.x, pb.y, orbR * 0.75f);

                Draw.blend();
                Draw.reset();
            }
        }

        @Override
        public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
            if(region != null && region.found()){
                Draw.rect(region, plan.drawx(), plan.drawy());
            }
        }

        @Override
        public TextureRegion[] icons(Block block){
            return new TextureRegion[]{region};
        }
    }

    public class PrismTowerBuild extends PowerTurretBuild{
        public boolean isPrismCharging = false;
        public float chargeTimer = 0f;
        public float fireLockTimer = 0f;
        public float aimX, aimY;
        public @Nullable Healthc lockedTarget;
        public final Seq<PrismTowerBuild> networkSupporters = new Seq<>();
        public @Nullable PrismTowerBuild relayTarget = null;
        public @Nullable PrismTowerBuild masterTower = null;

        private final Seq<PrismTowerBuild> tempScan = new Seq<>();
        private final Seq<PrismTowerBuild> networkTemp = new Seq<>();
        private final ObjectSet<PrismTowerBuild> visitedTemp = new ObjectSet<>();
        private final Queue<PrismTowerBuild> bfsQueue = new Queue<>();

        public boolean hasPowerReady(){
            if(cheating()) return true;
            if(power != null) return power.status > 0.5f;
            return canConsume();
        }

        public boolean isReadyToRelay(){
            return enabled && !isPrismCharging && relayTarget == null && masterTower == null
                && reloadCounter >= reload * 0.80f && hasPowerReady();
        }

        @Override
        public boolean shouldConsume(){
            return super.shouldConsume() || isPrismCharging || relayTarget != null;
        }

        @Override
        public boolean charging(){
            return isPrismCharging || relayTarget != null;
        }

        private void collectNetwork(PrismTowerBuild origin, Seq<PrismTowerBuild> out){
            out.clear();
            visitedTemp.clear();
            bfsQueue.clear();

            visitedTemp.add(origin);
            bfsQueue.addLast(origin);
            out.add(origin);

            while(bfsQueue.size > 0){
                PrismTowerBuild cur = bfsQueue.removeFirst();
                if(Vars.indexer == null) continue;
                Vars.indexer.eachBlock(team, cur.x, cur.y, linkRange,
                    b -> b instanceof PrismTowerBuild pb && pb.enabled,
                    b -> {
                        PrismTowerBuild next = (PrismTowerBuild)b;
                        if(visitedTemp.add(next)){
                            out.add(next);
                            bfsQueue.addLast(next);
                        }
                    }
                );
            }
        }

        @Override
        public void updateTile(){
            super.updateTile();

            if(fireLockTimer > 0f){
                fireLockTimer = Math.max(0f, fireLockTimer - Time.delta);
            }

            // Safety cleanup for relay supporter if master tower was destroyed or aborted
            if(relayTarget != null){
                if(masterTower == null || !masterTower.isValid() || !masterTower.isPrismCharging || !relayTarget.isValid()){
                    relayTarget = null;
                    masterTower = null;
                }
            }

            // Primary attacker charge countdown
            if(isPrismCharging){
                if(lockedTarget != null && !lockedTarget.dead()){
                    aimX = lockedTarget.x();
                    aimY = lockedTarget.y();
                }
                chargeTimer += Time.delta * (hasPowerReady() ? Math.max(efficiency, power != null ? power.status : 1f) : 0f);
                heat = Math.max(heat, Mathf.clamp(chargeTimer / chargeTime, 0f, 1f) * 0.85f);

                if(chargeTimer >= chargeTime){
                    firePrismBlast();
                }
            }
        }

        @Override
        protected void updateShooting(){
            if(isPrismCharging || relayTarget != null || fireLockTimer > 0f) return;
            if(reloadCounter < reload || shootWarmup < minWarmup || !hasPowerReady()) return;

            // Single-attacker arbitration across the entire connected Prism Tower component:
            // 1) Never start an attack if ANY tower anywhere in the connected network is already charging or firing.
            // 2) Defer to any closer ready friendly Prism Tower in the connected network so strictly one tower attacks.
            collectNetwork(this, networkTemp);
            float myDist2 = target != null ? dst2(target) : dst2(targetPos);

            for(int i = 0; i < networkTemp.size; i++){
                PrismTowerBuild other = networkTemp.get(i);
                if(other.isPrismCharging || other.fireLockTimer > 0f){
                    return;
                }
                if(other != this && other.target != null && other.reloadCounter >= reload
                    && other.shootWarmup >= minWarmup && other.hasPowerReady() && other.relayTarget == null){
                    float otherDist2 = other.dst2(other.target);
                    if(otherDist2 < myDist2 - 4f || (Math.abs(otherDist2 - myDist2) <= 4f && other.id < this.id)){
                        return;
                    }
                }
            }

            beginPrismCharge();
        }

        private void beginPrismCharge(){
            isPrismCharging = true;
            chargeTimer = 0f;
            masterTower = this;
            lockedTarget = target instanceof Healthc h ? h : null;
            aimX = target != null ? target.getX() : targetPos.x;
            aimY = target != null ? target.getY() : targetPos.y;

            // Multi-hop BFS to recruit up to `maxLinks` friendly Prism Towers into cascading relay tree
            // Uses hasPowerReady() so back-line towers without enemies in range still relay!
            networkSupporters.clear();
            bfsQueue.clear();
            bfsQueue.addLast(this);

            while(bfsQueue.size > 0 && networkSupporters.size < maxLinks){
                PrismTowerBuild parent = bfsQueue.removeFirst();
                tempScan.clear();
                if(Vars.indexer != null){
                    Vars.indexer.eachBlock(team, parent.x, parent.y, linkRange,
                        b -> b instanceof PrismTowerBuild pb
                            && pb != this
                            && pb.isReadyToRelay(),
                        other -> tempScan.add((PrismTowerBuild)other)
                    );
                }
                tempScan.sort((a, b) -> Float.compare(parent.dst2(a), parent.dst2(b)));

                for(int i = 0; i < tempScan.size && networkSupporters.size < maxLinks; i++){
                    PrismTowerBuild sup = tempScan.get(i);
                    sup.relayTarget = parent;
                    sup.masterTower = this;
                    sup.heat = 0.6f;
                    networkSupporters.add(sup);
                    bfsQueue.addLast(sup);
                }
            }

            Sounds.chargeLancer.at(x, y, 1.0f);
        }

        private void firePrismBlast(){
            int links = 0;
            for(int i = 0; i < networkSupporters.size; i++){
                if(networkSupporters.get(i).isValid()){
                    links++;
                }
            }

            float totalDamage = baseDamage * (1f + links * linkDamageBonus);
            float blastRadius = baseBlastRadius + links * blastRadiusPerLink;
            float beamWidth = 5.0f + links * 1.8f;

            // Fire relay surge flashes + main beam + circular AoE detonation at target point
            Sounds.shootLancer.at(x, y, 1.05f - Math.min(0.35f, links * 0.04f));
            Sounds.explosion.at(aimX, aimY, 0.95f);

            for(int i = 0; i < networkSupporters.size; i++){
                PrismTowerBuild sup = networkSupporters.get(i);
                if(sup.isValid() && sup.relayTarget != null && sup.relayTarget.isValid()){
                    prismRelayFlashFx.at(sup.x, sup.y, 0f,
                        new BeamData(sup.x, sup.y, sup.relayTarget.x, sup.relayTarget.y, 3.6f, GalaxyFx.cyan));
                }
            }

            prismMainBeamFx.at(x, y, 0f, new BeamData(x, y, aimX, aimY, beamWidth, GalaxyFx.cyan));
            prismNovaFx.at(aimX, aimY, 0f, new NovaData(blastRadius, GalaxyFx.cyan));
            Effect.shake(3.5f + links * 1.2f, 18f, aimX, aimY);

            // Massive AoE energy damage hitting both air and ground enemies in blastRadius
            Damage.damage(team, aimX, aimY, blastRadius, totalDamage);

            // Reset primary & all relay supporters synchronously
            isPrismCharging = false;
            chargeTimer = 0f;
            fireLockTimer = 28f;
            reloadCounter = 0f;
            heat = 1f;
            masterTower = null;
            lockedTarget = null;

            for(int i = 0; i < networkSupporters.size; i++){
                PrismTowerBuild sup = networkSupporters.get(i);
                if(sup.isValid()){
                    sup.reloadCounter = 0f;
                    sup.heat = 1f;
                    sup.relayTarget = null;
                    sup.masterTower = null;
                }
            }
            networkSupporters.clear();
        }

        @Override
        public void onRemoved(){
            super.onRemoved();
            if(isPrismCharging){
                isPrismCharging = false;
                for(int i = 0; i < networkSupporters.size; i++){
                    PrismTowerBuild sup = networkSupporters.get(i);
                    sup.relayTarget = null;
                    sup.masterTower = null;
                }
                networkSupporters.clear();
            }
            relayTarget = null;
            masterTower = null;
        }
    }
}
