package galaxy.world.blocks.campaign;

import arc.*;
import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.world.systems.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.effect.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * 5x5 Interplanetary Landing Pad:
 * Receives interplanetary cargo pods sent from Interplanetary Launch Pads on ANY planet,
 * using electromagnetic deceleration (power-only, works seamlessly on arid Moon, Serpulo, or Erekir).
 */
public class InterplanetaryLandingPad extends Block{
    private static final ObjectMap<Item, Seq<InterplanetaryLandingPadBuild>> waitingPads = new ObjectMap<>();
    private static long lastDispatchUpdateId = -1;

    static{
        Events.on(ResetEvent.class, e -> {
            waitingPads.clear();
            lastDispatchUpdateId = -1;
        });
    }

    public float arrivalDuration = 150f;
    public float cooldownTime = 120f;
    public Sound landSound = Sounds.padLand;
    public float landSoundVolume = 0.85f;
    public Effect landEffect = Fx.podLandShockwave;
    public Effect coolingEffect = new RadialEffect(Fx.steamCoolSmoke, 4, 90f, 13f, 180f);
    public Color beaconColor = Color.valueOf("88d4ff");

    public TextureRegion podRegion;
    public TextureRegion glowRegion;

    public InterplanetaryLandingPad(String name){
        super(name);
        size = 5;
        hasItems = true;
        hasPower = true;
        solid = true;
        update = true;
        configurable = true;
        acceptsItems = false;
        canOverdrive = false;
        emitLight = true;
        lightRadius = 110f;

        config(Item.class, (InterplanetaryLandingPadBuild build, Item item) -> {
            if(item != null && !item.unlockedNow() && !state.rules.infiniteResources) return;
            build.config = item;
        });

        configClear((InterplanetaryLandingPadBuild build) -> {
            build.config = null;
        });
    }

    @Override
    public void load(){
        super.load();
        podRegion = Core.atlas.find(name + "-pod");
        glowRegion = Core.atlas.find(name + "-glow");
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.cooldownTime, (cooldownTime + arrivalDuration) / 60f, StatUnit.seconds);
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("items", entity -> new Bar(
            () -> Core.bundle.format("bar.items", entity.items.total()),
            () -> Pal.items,
            () -> (float)entity.items.total() / itemCapacity
        ));
        addBar("cooldown", (InterplanetaryLandingPadBuild entity) -> new Bar(
            () -> Core.bundle.get("bar.cooldown"),
            () -> beaconColor,
            () -> entity.arriving != null ? entity.arrivingTimer : entity.cooldown
        ));
    }

    @Override
    public boolean outputsItems(){
        return true;
    }

    public class InterplanetaryLandingPadBuild extends Building{
        public @Nullable Item config;
        public int priority = Mathf.rand.nextInt();
        public float cooldown = 0f;
        public float arrivingTimer = 0f;
        public @Nullable Item arriving;
        public float sandboxTimer = 0f;

        public void startLanding(Item item){
            if(item == null) return;
            cooldown = 1f;
            arriving = item;
            arrivingTimer = 0f;
            if(!headless){
                landSound.at(x, y, 0.94f, landSoundVolume);
            }
        }

        private void dispatchWaitingPads(){
            if(!state.isCampaign() || state.rules.sector == null) return;
            if(lastDispatchUpdateId == state.updateId) return;
            lastDispatchUpdateId = state.updateId;

            Sector dest = state.rules.sector;
            InterplanetaryLogisticsSystem.updateDestinationAccumulators(dest, itemCapacity);

            waitingPads.each((item, pads) -> {
                pads.removeAll(p -> p == null || !p.isValid() || p.config != item || p.arriving != null || p.cooldown > 0f || p.efficiency <= 0f || p.items.total() > 0);
                if(pads.size > 0){
                    pads.sort(p -> p.priority);
                    if(InterplanetaryLogisticsSystem.tryConsumeIncomingPod(dest, item, itemCapacity)){
                        InterplanetaryLandingPadBuild first = pads.first();
                        InterplanetaryLandingPadBuild last = pads.peek();
                        first.startLanding(item);
                        // Rotate priority to round-robin across multiple landing pads for the same item
                        int tmp = first.priority;
                        first.priority = last.priority;
                        last.priority = tmp;
                    }
                    pads.clear();
                }
            });
        }

        @Override
        public void updateTile(){
            dispatchWaitingPads();

            // Output landed items smoothly across all 5x5 edges to adjacent belts/unloaders
            if(items.total() > 0){
                for(int i = 0; i < 4 && items.total() > 0; i++){
                    if(!dump()) break;
                }
            }

            if(arriving != null){
                arrivingTimer += Time.delta / arrivalDuration;
                if(arrivingTimer >= 1f){
                    items.add(arriving, itemCapacity);
                    arriving = null;
                    arrivingTimer = 0f;
                    if(!headless){
                        landEffect.at(x, y);
                        coolingEffect.at(x, y);
                    }
                }
                return;
            }

            if(cooldown > 0f){
                cooldown = Math.max(0f, cooldown - edelta() / cooldownTime);
                return;
            }

            if(config == null || efficiency <= 0f || items.total() > 0){
                return;
            }

            if(state.isCampaign() && state.rules.sector != null){
                if(!net.client()){
                    waitingPads.get(config, Seq::new).add(this);
                }
            }else if(state.rules.infiniteResources){
                // Sandbox preview mode: land a demonstration cargo pod periodically
                sandboxTimer += edelta();
                if(sandboxTimer >= 180f){
                    sandboxTimer = 0f;
                    startLanding(config);
                }
            }
        }

        @Override
        public void draw(){
            super.draw();

            if(glowRegion != null && glowRegion.found() && efficiency > 0f){
                float pulse = 0.35f + 0.25f * Mathf.absin(Time.time, 12f, 1f);
                if(arriving != null) pulse = 0.9f;
                Draw.blend(Blending.additive);
                Draw.color(beaconColor, pulse * efficiency);
                Draw.rect(glowRegion, x, y);
                Draw.blend();
                Draw.reset();
            }

            // Show selected item badge on center deck when idle
            if(config != null && arriving == null && cooldown <= 0f){
                Draw.alpha(0.85f);
                Draw.rect(config.uiIcon, x, y, 16f, 16f);
                Draw.reset();
            }

            if(arriving != null && podRegion != null && podRegion.found()){
                float fin = Mathf.clamp(arrivingTimer);
                float fout = 1f - fin;
                float alpha = Interp.pow5Out.apply(fin);
                float scale = (1f - alpha) * 1.35f + 1f;
                float cx = x;
                float cy = y + Interp.pow4In.apply(fout) * (135f + Mathf.randomSeedRange(id() + 2, 24f));
                float rotation = fout * (85f + Mathf.randomSeedRange(id(), 40f));

                Draw.z(Layer.effect + 0.002f);
                float rad = 0.2f + Interp.pow5Out.apply(Mathf.slope(fin));
                Fill.light(cx, cy, 12, 32f * (rad + scale - 1f),
                    Tmp.c2.set(beaconColor).a(alpha), Tmp.c1.set(beaconColor).a(0f));

                Draw.color(beaconColor);
                Draw.alpha(alpha);
                for(int i = 0; i < 4; i++){
                    Drawf.tri(cx, cy, 7f, 48f * (rad + scale - 1f), i * 90f + rotation);
                }
                Draw.color();

                Draw.z(Layer.weather - 1);
                float rw = podRegion.width * podRegion.scl() * scale;
                float rh = podRegion.height * podRegion.scl() * scale;
                Draw.alpha(alpha);
                Drawf.shadow(cx, cy, size * tilesize * 0.65f, fin);
                Draw.rect(podRegion, cx, cy, rw, rh, rotation);

                Tmp.v1.trns(225f, Interp.pow3In.apply(fout) * 260f);
                Draw.z(Layer.flyingUnit + 1);
                Draw.color(0f, 0f, 0f, 0.22f * alpha);
                Draw.rect(podRegion, cx + Tmp.v1.x, cy + Tmp.v1.y, rw, rh, rotation);
            }else if(cooldown > 0f && podRegion != null && podRegion.found()){
                Drawf.shadow(x, y, size * tilesize * 0.65f, cooldown);
                Draw.alpha(cooldown);
                Draw.mixcol(beaconColor, 1f - cooldown);
                Draw.rect(podRegion, x, y);
            }

            Draw.reset();
        }

        @Override
        public void drawLight(){
            Drawf.light(x, y, lightRadius, beaconColor, Mathf.clamp(Math.max(0.25f * efficiency, Math.max(cooldown, arrivingTimer * 1.4f))));
        }

        @Override
        public void display(Table table){
            super.display(table);
            if(state == null) return;

            table.row();
            table.label(() -> {
                if(config == null){
                    return "[lightgray]" + Core.bundle.get("galaxy.ip.no-item-selected");
                }
                if(!state.isCampaign()){
                    return "[#88d4ff]" + Core.bundle.get("galaxy.ip.receiving-prefix") + " [white]" + config.localizedName;
                }
                Sector dest = state.rules.sector;
                float rate = InterplanetaryLogisticsSystem.getIncomingRate(dest, config);
                int buf = InterplanetaryLogisticsSystem.getTransitAmount(dest, config);
                return "[#88d4ff]" + Core.bundle.get("galaxy.ip.receiving-prefix") + " [white]" + config.localizedName +
                    "\n[lightgray]" + Core.bundle.format("galaxy.ip.incoming-stats", Strings.autoFixed(rate, 1), buf);
            }).pad(4f).wrap().width(240f).left();
        }

        @Override
        public void buildConfiguration(Table table){
            // Show quick-pick buttons for items currently incoming from other planets
            if(state.isCampaign() && state.rules.sector != null){
                ObjectFloatMap<Item> incoming = InterplanetaryLogisticsSystem.getIncomingSummary(state.rules.sector);
                if(incoming.size > 0){
                    table.table(Styles.black6, top -> {
                        top.margin(6f);
                        top.add(Core.bundle.get("galaxy.ip.incoming-header")).color(beaconColor).left().row();
                        top.table(row -> {
                            int col = 0;
                            for(ObjectFloatMap.Entry<Item> e : incoming.entries()){
                                Item it = e.key;
                                float rate = e.value;
                                int buf = InterplanetaryLogisticsSystem.getTransitAmount(state.rules.sector, it);
                                row.button(b -> {
                                    b.image(it.uiIcon).size(24f).padRight(4f);
                                    String info = rate > 0f ? Strings.autoFixed(rate, 1) + "/s" : "+" + buf;
                                    b.add(info).color(Color.white).fontScale(0.82f);
                                }, Styles.flatTogglet, () -> {
                                    configure(it);
                                    deselect();
                                }).checked(b -> config == it).height(34f).pad(2f);
                                if(++col % 3 == 0) row.row();
                            }
                        }).left();
                    }).growX().padBottom(4f).row();
                }
            }

            // Allow selecting any unlocked item across ALL planets (cross-planet native support)
            Seq<Item> selectable = content.items().select(i -> i.unlockedNow() || state.rules.infiniteResources);
            ItemSelection.buildTable(InterplanetaryLandingPad.this, table, selectable, () -> config, this::configure, false);
        }

        @Override
        public Object config(){
            return config;
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.s(config == null ? -1 : config.id);
            write.f(cooldown);
            write.s(arriving == null ? -1 : arriving.id);
            write.f(arrivingTimer);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                short cid = read.s();
                config = cid < 0 ? null : content.item(cid);
                cooldown = read.f();
                short aid = read.s();
                arriving = aid < 0 ? null : content.item(aid);
                arrivingTimer = read.f();
            }
        }
    }
}
