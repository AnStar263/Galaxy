package galaxy.world.blocks.campaign;

import arc.*;
import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.world.systems.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.logic.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;
import mindustry.world.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * 5x5 Interplanetary Launch Pad:
 * Launches heavy cargo rockets carrying up to 250 items across ANY unlocked planet's captured sectors
 * (e.g. Serpulo <-> Taiyin/Moon <-> Erekir), feeding Galaxy's InterplanetaryLogisticsSystem.
 */
public class InterplanetaryLaunchPad extends Block{
    /** Active client-side visual rockets ascending into orbit (no @EntityDef codegen needed). */
    private static final Seq<LaunchRocket> activeRockets = new Seq<>();
    private static boolean drawHookRegistered = false;

    public float launchTime = 60f * 20f;
    public Sound launchSound = Sounds.padLaunch;
    public Color lightColor = Color.valueOf("88d4ff");
    public Color accentGlow = Color.valueOf("ffd37f");
    public int lightSteps = 4;
    public float lightStep = 2.5f;

    public TextureRegion podRegion;
    public TextureRegion lightRegion;
    public TextureRegion previewRegion;

    public InterplanetaryLaunchPad(String name){
        super(name);
        size = 5;
        hasItems = true;
        hasPower = true;
        solid = true;
        update = true;
        configurable = true;
        flags = EnumSet.of(BlockFlag.launchPad);

        config(String.class, (InterplanetaryLaunchPadBuild build, String targetKey) -> {
            build.setTargetKey(targetKey);
        });
        configClear((InterplanetaryLaunchPadBuild build) -> build.setTargetKey(""));
    }

    @Override
    public void load(){
        super.load();
        podRegion = Core.atlas.find(name + "-pod");
        lightRegion = Core.atlas.find(name + "-light");
        previewRegion = Core.atlas.find(name + "-preview", region);
        registerDrawHook();
    }

    private static void registerDrawHook(){
        if(drawHookRegistered) return;
        drawHookRegistered = true;

        Events.on(ResetEvent.class, e -> activeRockets.clear());
        Events.run(Trigger.update, () -> {
            if(state == null || state.isPaused()) return;
            for(int i = activeRockets.size - 1; i >= 0; i--){
                LaunchRocket r = activeRockets.get(i);
                r.time += Time.delta;
                if(r.time >= r.lifetime){
                    activeRockets.remove(i);
                }else if(r.smokeTimer.get(3.2f - r.fin() * 1.4f)){
                    Fx.rocketSmoke.at(r.cx() + Mathf.range(4.5f), r.cy() + Mathf.range(4.5f), r.fin());
                }
            }
        });
        Events.run(Trigger.draw, () -> {
            for(int i = 0; i < activeRockets.size; i++){
                activeRockets.get(i).draw();
            }
        });
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{previewRegion != null && previewRegion.found() ? previewRegion : region};
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.launchTime, launchTime / 60f, StatUnit.seconds);
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("items", entity -> new Bar(
            () -> Core.bundle.format("bar.items", entity.items.total()),
            () -> Pal.items,
            () -> (float)entity.items.total() / itemCapacity
        ));
        addBar("progress", (InterplanetaryLaunchPadBuild build) -> new Bar(
            () -> Core.bundle.get("bar.launchcooldown"),
            () -> lightColor,
            () -> Mathf.clamp(build.launchCounter / launchTime)
        ));
    }

    @Override
    public boolean outputsItems(){
        return false;
    }

    private static class LaunchRocket{
        final float x, y, lifetime, seed;
        final TextureRegion pod;
        final Interval smokeTimer = new Interval();
        float time = 0f;

        LaunchRocket(float x, float y, float lifetime, TextureRegion pod){
            this.x = x;
            this.y = y;
            this.lifetime = lifetime;
            this.pod = pod;
            this.seed = Mathf.random(1000f);
        }

        float fin(){
            return Mathf.clamp(time / lifetime);
        }

        float fout(){
            return 1f - fin();
        }

        float cx(){
            return x + Interp.pow2In.apply(fin()) * (16f + Mathf.sin(seed) * 6f);
        }

        float cy(){
            return y + Interp.pow5In.apply(fin()) * (145f + Mathf.cos(seed) * 18f);
        }

        void draw(){
            float fin = fin();
            float alpha = Interp.pow5Out.apply(fout());
            float scale = (1f - alpha) * 1.35f + 1f;
            float cx = cx();
            float cy = cy();
            float rot = fin * (110f + Mathf.sin(seed) * 35f);

            Draw.z(Layer.effect + 0.002f);
            float rad = 0.25f + Mathf.slope(fin);
            Fill.light(cx, cy, 12, 34f * (rad + scale - 1f),
                Tmp.c2.set(Pal.engine).a(alpha), Tmp.c1.set(Pal.engine).a(0f));

            Draw.color(Pal.engine);
            Draw.alpha(alpha);
            for(int i = 0; i < 4; i++){
                Drawf.tri(cx, cy, 8f, 52f * (rad + scale - 1f), i * 90f + rot);
            }
            Draw.color();

            if(pod != null && pod.found()){
                Draw.z(Layer.weather - 1);
                float rw = pod.width * pod.scl() * scale;
                float rh = pod.height * pod.scl() * scale;
                Draw.alpha(alpha);
                Draw.rect(pod, cx, cy, rw, rh, rot);

                Tmp.v1.trns(225f, Interp.pow3In.apply(fin) * 280f);
                Draw.z(Layer.flyingUnit + 1);
                Draw.color(0f, 0f, 0f, 0.24f * alpha);
                Draw.rect(pod, cx + Tmp.v1.x, cy + Tmp.v1.y, rw, rh, rot);
            }
            Draw.reset();
        }
    }

    public class InterplanetaryLaunchPadBuild extends Building{
        public float launchCounter = 0f;
        public String targetKey = "";
        public float idleSinceLaunch = 0f;

        public void setTargetKey(@Nullable String key){
            String next = key == null ? "" : key.trim();
            if(!next.equals(targetKey)){
                targetKey = next;
                if(state != null && state.isCampaign() && state.rules.sector != null){
                    InterplanetaryLogisticsSystem.clearPadRoute(state.rules.sector, pos());
                }
            }
        }

        public boolean hasValidTarget(){
            if(state == null) return false;
            if(!state.isCampaign()){
                return state.rules.infiniteResources;
            }
            if(targetKey == null || targetKey.isEmpty()) return false;
            if(state.rules.sector != null && targetKey.equals(InterplanetaryLogisticsSystem.sectorKey(state.rules.sector))){
                return false;
            }
            return InterplanetaryLogisticsSystem.isSectorActiveBase(targetKey);
        }

        @Override
        public boolean shouldConsume(){
            return launchCounter < launchTime;
        }

        @Override
        public double sense(LAccess sensor){
            if(sensor == LAccess.progress) return Mathf.clamp(launchCounter / launchTime);
            return super.sense(sensor);
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            return items.total() < itemCapacity && (items.total() == 0 || items.has(item));
        }

        @Override
        public void updateTile(){
            boolean validTarget = hasValidTarget();
            if(!validTarget){
                if(state != null && state.isCampaign() && state.rules.sector != null){
                    InterplanetaryLogisticsSystem.clearPadRoute(state.rules.sector, pos());
                }
                return;
            }

            idleSinceLaunch += Time.delta;
            if(idleSinceLaunch > launchTime * 2.2f && state.isCampaign() && state.rules.sector != null){
                InterplanetaryLogisticsSystem.clearPadRoute(state.rules.sector, pos());
            }

            if(efficiency > 0f && items.total() > 0){
                launchCounter += edelta();
            }

            if(items.total() >= itemCapacity && launchCounter >= launchTime){
                Item cargo = items.first();
                int amt = cargo != null ? items.get(cargo) : 0;
                if(cargo != null && amt > 0){
                    launchCounter = 0f;
                    idleSinceLaunch = 0f;

                    // Record launch immediately so switching sectors mid-ascent never loses cargo
                    if(state.isCampaign() && state.rules.sector != null && !net.client()){
                        float rate = amt / (launchTime / 60f);
                        InterplanetaryLogisticsSystem.recordLaunch(state.rules.sector, pos(), targetKey, cargo, amt, rate);
                    }

                    items.clear();

                    if(!headless){
                        launchSound.at(x, y, 0.92f + Mathf.range(0.08f), 1.0f);
                        Fx.launchPod.at(x, y);
                        activeRockets.add(new LaunchRocket(x, y, 165f, podRegion));
                    }
                }
            }
        }

        @Override
        public void onRemoved(){
            super.onRemoved();
            if(state != null && state.isCampaign() && state.rules.sector != null){
                InterplanetaryLogisticsSystem.clearPadRoute(state.rules.sector, pos());
            }
        }

        @Override
        public void draw(){
            super.draw();

            float progress = Math.min((float)items.total() / itemCapacity, Mathf.clamp(launchCounter / launchTime));

            // 4-way animated charging strips
            if(lightRegion != null && lightRegion.found()){
                for(int i = 0; i < 4; i++){
                    for(int j = 0; j < lightSteps; j++){
                        float alpha = Mathf.curve(progress, (float)j / lightSteps, (j + 1f) / lightSteps);
                        float offset = -(j - 1.5f) * lightStep;
                        Draw.color(Pal.metalGrayDark, lightColor, alpha);
                        Draw.rect(lightRegion, x + Geometry.d8edge(i).x * offset, y + Geometry.d8edge(i).y * offset, i * 90f);
                    }
                }
                Draw.reset();
            }

            // Seated interplanetary cargo rocket
            if(podRegion != null && podRegion.found()){
                Drawf.shadow(x, y, size * tilesize * 0.65f);
                Draw.rect(podRegion, x, y);
            }

            // Subtle target readiness beacon ring
            if(hasValidTarget() && efficiency > 0f){
                Draw.z(Layer.effect);
                Draw.color(lightColor, 0.25f + 0.35f * progress);
                Lines.stroke(1.4f);
                Lines.poly(x, y, 8, 22f, Time.time * 0.4f);
                Draw.reset();
            }
        }

        @Override
        public void display(Table table){
            super.display(table);
            if(state == null) return;

            table.row();
            table.label(() -> {
                if(!state.isCampaign()){
                    return "[lightgray]" + Core.bundle.get("galaxy.ip.campaign-only");
                }
                if(!hasValidTarget()){
                    return "[scarlet]" + Core.bundle.get("galaxy.ip.no-target");
                }
                return "[#88d4ff]" + Core.bundle.get("galaxy.ip.target-prefix") + " [accent]" +
                    InterplanetaryLogisticsSystem.formatTarget(targetKey);
            }).pad(4f).wrap().width(240f).left();
        }

        @Override
        public void buildConfiguration(Table table){
            if(net.client()){
                deselect();
                return;
            }
            table.button(Icon.upOpen, Styles.cleari, () -> {
                showTargetSelectorDialog();
                deselect();
            }).size(44f);
            if(targetKey != null && !targetKey.isEmpty()){
                table.button(Icon.cancel, Styles.cleari, () -> {
                    configure("");
                    deselect();
                }).size(44f);
            }
        }

        private void showTargetSelectorDialog(){
            BaseDialog dialog = new BaseDialog(Core.bundle.get("galaxy.ip.select-title"));
            dialog.addCloseButton();

            if(!state.isCampaign()){
                dialog.cont.add(Core.bundle.get("galaxy.ip.campaign-only"))
                    .color(Pal.lightishGray).wrap().width(360f).pad(16f);
                dialog.show();
                return;
            }

            Sector currentSector = state.rules.sector;
            Seq<Planet> planets = InterplanetaryLogisticsSystem.getPlanetsWithBases();

            if(planets.isEmpty()){
                dialog.cont.add(Core.bundle.get("galaxy.ip.no-owned-bases"))
                    .color(Pal.lightishGray).wrap().width(360f).pad(16f);
                dialog.show();
                return;
            }

            // Pick initial planet tab: prefer currently configured destination's planet, else a different planet
            Planet[] selectedPlanet = {null};
            Sector curDest = InterplanetaryLogisticsSystem.resolveSector(targetKey);
            if(curDest != null && planets.contains(curDest.planet)){
                selectedPlanet[0] = curDest.planet;
            }else{
                for(Planet p : planets){
                    if(currentSector == null || p != currentSector.planet){
                        selectedPlanet[0] = p;
                        break;
                    }
                }
                if(selectedPlanet[0] == null){
                    selectedPlanet[0] = planets.first();
                }
            }

            Table sectorList = new Table();

            Runnable rebuildSectors = () -> {
                sectorList.clear();
                Planet p = selectedPlanet[0];
                if(p == null) return;

                Seq<Sector> owned = InterplanetaryLogisticsSystem.getOwnedSectors(p, currentSector);
                if(owned.isEmpty()){
                    sectorList.add(Core.bundle.get("galaxy.ip.no-other-sectors"))
                        .color(Pal.lightishGray).pad(16f);
                    return;
                }

                for(Sector s : owned){
                    String key = InterplanetaryLogisticsSystem.sectorKey(s);
                    boolean isCurrent = key.equals(targetKey);
                    String label = (isCurrent ? "[accent]★ " : "") + s.name() + " [lightgray](#" + s.id + ")";
                    sectorList.button(label, Styles.flatBordert, () -> {
                        configure(key);
                        dialog.hide();
                    }).growX().height(48f).pad(3f).row();
                }
            };

            // Planet tabs row
            dialog.cont.table(tabs -> {
                for(Planet p : planets){
                    String pName = p.localizedName != null ? p.localizedName : p.name;
                    tabs.button(pName, Styles.flatTogglet, () -> {
                        selectedPlanet[0] = p;
                        rebuildSectors.run();
                    }).checked(b -> selectedPlanet[0] == p).height(44f).minWidth(120f).pad(4f);
                }
            }).padBottom(8f).row();

            dialog.cont.image().color(Pal.accent).height(2f).growX().padBottom(8f).row();

            rebuildSectors.run();
            dialog.cont.pane(sectorList).width(mobile ? 380f : 460f).maxHeight(420f).row();

            if(targetKey != null && !targetKey.isEmpty()){
                dialog.cont.button(Core.bundle.get("galaxy.ip.clear-target"), Icon.cancel, () -> {
                    configure("");
                    dialog.hide();
                }).width(220f).height(44f).padTop(10f);
            }

            dialog.show();
        }

        @Override
        public Object config(){
            return targetKey;
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(launchCounter);
            write.str(targetKey == null ? "" : targetKey);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                launchCounter = read.f();
                targetKey = read.str();
            }
        }
    }
}
