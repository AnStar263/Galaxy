package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.storage.*;
import mindustry.world.consumers.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

/**
 * Upgradeable process-node Lithography Machine (e.g. 100nm -> 10nm -> 1nm).
 * Each building starts at Tier 0 (100nm) and can be upgraded in-place using core items.
 * Players can freely switch among any already-unlocked process nodes on that building.
 * `saveConfig` is disabled so blueprints cannot copy unlocked upgrade tiers for free.
 */
public class LithographyMachine extends GenericCrafter{
    public Seq<ProcessTier> tiers = new Seq<>();

    public static class ProcessTier{
        public final String label;
        public final ItemStack[] inputs;
        public final float waterPerTick;
        public final float powerPerTick;
        public final ItemStack output;
        public final float craftTime;
        public final ItemStack[] upgradeCost;
        public final Color laserColor;

        public ProcessTier(
            String label,
            ItemStack[] inputs,
            float waterPerTick,
            float powerPerTick,
            ItemStack output,
            float craftTime,
            ItemStack[] upgradeCost,
            Color laserColor
        ){
            this.label = label;
            this.inputs = inputs;
            this.waterPerTick = waterPerTick;
            this.powerPerTick = powerPerTick;
            this.output = output;
            this.craftTime = craftTime;
            this.upgradeCost = upgradeCost != null ? upgradeCost : ItemStack.empty;
            this.laserColor = laserColor != null ? laserColor : Pal.accent;
        }
    }

    public LithographyMachine(String name){
        super(name);
        configurable = true;
        saveConfig = false;
        clearOnDoubleTap = false;

        config(Integer.class, (LithographyBuild build, Integer cmd) -> {
            if(cmd == -1){
                build.tryUpgrade();
            }else{
                build.setActiveTier(cmd);
            }
        });
    }

    public void addTier(
        String label,
        ItemStack[] inputs,
        float waterPerTick,
        float powerPerTick,
        ItemStack output,
        float craftTime,
        ItemStack[] upgradeCost,
        Color laserColor
    ){
        tiers.add(new ProcessTier(label, inputs, waterPerTick, powerPerTick, output, craftTime, upgradeCost, laserColor));
    }

    @Override
    public void init(){
        if(tiers.isEmpty()){
            throw new IllegalStateException("LithographyMachine '" + name + "' requires at least one process tier.");
        }

        ProcessTier base = tiers.first();
        outputItems = new ItemStack[]{base.output};
        craftTime = base.craftTime;

        // Dynamic item consumer driven by each building's active process tier
        consume(new ConsumeItemDynamic(b -> {
            if(b instanceof LithographyBuild lb){
                return lb.currentTier().inputs;
            }
            return base.inputs;
        }){
            @Override
            public void apply(Block block){
                super.apply(block);
                for(ProcessTier t : tiers){
                    for(ItemStack s : t.inputs){
                        block.itemFilter[s.item.id] = true;
                    }
                }
            }

            @Override
            public void display(Stats stats){
                // Displayed together in LithographyMachine.setStats()
            }
        });

        // Dynamic water consumer scaled per active process tier
        float baseWater = Math.max(0.001f, base.waterPerTick);
        ConsumeLiquid liqCons = new ConsumeLiquid(Liquids.water, baseWater){
            @Override
            public void display(Stats stats){
                // Displayed together in LithographyMachine.setStats()
            }
        };
        liqCons.multiplier = b -> b instanceof LithographyBuild lb
            ? lb.currentTier().waterPerTick / baseWater
            : 1f;
        consume(liqCons);

        // Dynamic power consumer scaled per active process tier
        float basePower = Math.max(0.001f, base.powerPerTick);
        ConsumePower pwrCons = consumePower(basePower);
        pwrCons.multiplier = b -> b instanceof LithographyBuild lb
            ? lb.currentTier().powerPerTick / basePower
            : 1f;

        // Tier-colored additive laser exposure drawer
        drawer = new DrawMulti(
            new DrawRegion("-bottom"),
            new DrawRegion("-rotator", 2.4f, true),
            new DrawDefault(),
            new DrawLithoLaser()
        );

        super.init();
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.remove(Stat.output);
        stats.remove(Stat.productionTime);
        stats.remove(Stat.input);

        stats.add(Stat.output, table -> {
            table.row();
            table.table(list -> {
                list.left().defaults().left().padBottom(5f);
                for(int i = 0; i < tiers.size; i++){
                    ProcessTier t = tiers.get(i);
                    list.table(Styles.grayPanel, row -> {
                        row.left().margin(6f, 8f, 6f, 8f);
                        buildTierBadge(row, t);
                        buildTierRecipeFlow(row, t, 26f);
                        row.add("  " + Strings.autoFixed(t.craftTime / 60f, 1) + "s · "
                                + Strings.autoFixed(t.powerPerTick * 60f, 0) + "/s⚡")
                            .color(Color.lightGray).fontScale(0.85f).padLeft(6f);

                        if(t.upgradeCost.length > 0){
                            row.row();
                            row.table(costRow -> {
                                costRow.left();
                                costRow.add(Core.bundle.get("galaxy.litho.upgrade-cost") + ": ")
                                    .color(Pal.gray).fontScale(0.82f).padRight(4f);
                                for(ItemStack s : t.upgradeCost){
                                    costRow.add(buildStackIcon(s.item.uiIcon, String.valueOf(s.amount), Color.white, 20f))
                                        .size(20f).padRight(4f);
                                }
                            }).colspan(2).left().padTop(4f);
                        }
                    }).left().growX().row();
                }
            }).left().padLeft(4f);
        });
    }

    @Override
    public boolean outputsItems(){
        return true;
    }

    private static void buildTierBadge(Table row, ProcessTier t){
        row.table(Tex.button, badge -> {
            badge.margin(2f, 6f, 2f, 6f);
            badge.add(t.label).color(t.laserColor).fontScale(0.85f);
        }).padRight(8f);
    }

    private static void buildTierRecipeFlow(Table row, ProcessTier t, float iconSize){
        for(int i = 0; i < t.inputs.length; i++){
            if(i > 0) row.add("+").color(Pal.lightishGray).padLeft(4f).padRight(4f);
            ItemStack in = t.inputs[i];
            row.add(buildStackIcon(in.item.uiIcon, String.valueOf(in.amount), Color.white, iconSize)).size(iconSize);
        }
        row.add("+").color(Pal.lightishGray).padLeft(4f).padRight(4f);
        row.add(buildStackIcon(
            Liquids.water.uiIcon,
            Strings.autoFixed(t.waterPerTick * 60f, 0),
            Color.sky,
            iconSize
        )).size(iconSize);

        row.image(Icon.rightSmall).color(Pal.accent).size(16f).padLeft(6f).padRight(6f);
        row.add(buildStackIcon(t.output.item.uiIcon, String.valueOf(t.output.amount), Color.white, iconSize)).size(iconSize);
    }

    private static Stack buildStackIcon(TextureRegion region, String label, Color labelColor, float iconSize){
        Stack s = new Stack();
        s.add(new Table(o -> {
            o.center();
            o.add(new Image(region)).size(iconSize).scaling(Scaling.fit);
        }));
        if(label != null && !label.isEmpty()){
            s.add(new Table(t -> {
                t.right().bottom();
                t.add(label).style(Styles.outlineLabel).color(labelColor).fontScale(iconSize >= 28f ? 0.78f : 0.68f);
                t.pack();
            }));
        }
        return s;
    }

    /** Custom additive laser overlay tinted by the building's active process tier. */
    public static class DrawLithoLaser extends DrawBlock{
        public TextureRegion glow;

        @Override
        public void load(Block block){
            glow = Core.atlas.find(block.name + "-glow");
        }

        @Override
        public void draw(Building build){
            if(glow == null || !glow.found()) return;
            float w = build.warmup();
            if(w <= 0.01f) return;

            Color c = Pal.accent;
            if(build instanceof LithographyBuild lb){
                c = lb.currentTier().laserColor;
            }
            float alpha = w * (0.65f + 0.28f * Mathf.absin(Time.time, 5f, 1f));
            Draw.blend(Blending.additive);
            Draw.color(c, alpha);
            Draw.rect(glow, build.x, build.y);
            Draw.blend();
            Draw.color();
        }
    }

    public class LithographyBuild extends GenericCrafterBuild{
        public int unlockedTier = 0;
        public int activeTier = 0;

        public ProcessTier currentTier(){
            unlockedTier = Mathf.clamp(unlockedTier, 0, tiers.size - 1);
            activeTier = Mathf.clamp(activeTier, 0, unlockedTier);
            return tiers.get(activeTier);
        }

        public void setActiveTier(int tier){
            int clamped = Mathf.clamp(tier, 0, unlockedTier);
            if(clamped != activeTier){
                activeTier = clamped;
                progress = 0f;
            }
        }

        public void tryUpgrade(){
            int nextIdx = unlockedTier + 1;
            if(nextIdx >= tiers.size) return;

            ProcessTier next = tiers.get(nextIdx);
            CoreBlock.CoreBuild core = team.core();
            boolean infinite = Vars.state.rules.infiniteResources;
            if(!infinite && (core == null || !core.items.has(next.upgradeCost))){
                return;
            }

            if(!infinite){
                core.items.remove(next.upgradeCost);
            }
            unlockedTier = nextIdx;
            activeTier = nextIdx;
            progress = 0f;
            Sounds.blockPlace1.at(this);
            Fx.placeBlock.at(x, y, size);
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            ProcessTier t = currentTier();
            for(ItemStack in : t.inputs){
                if(in.item == item){
                    return items.get(item) < getMaximumAccepted(item);
                }
            }
            return false;
        }

        @Override
        public boolean shouldConsume(){
            ProcessTier t = currentTier();
            if(items.get(t.output.item) + t.output.amount > itemCapacity){
                return false;
            }
            return enabled;
        }

        @Override
        public void updateTile(){
            ProcessTier t = currentTier();

            if(efficiency > 0f){
                progress += getProgressIncrease(t.craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                if(wasVisible && Mathf.chanceDelta(updateEffectChance)){
                    updateEffect.at(x + Mathf.range(size * updateEffectSpread), y + Mathf.range(size * updateEffectSpread));
                }
            }else{
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            totalProgress += warmup * Time.delta;

            if(progress >= 1f){
                craft();
            }

            dumpOutputs();
        }

        @Override
        public void craft(){
            ProcessTier t = currentTier();
            consume();

            for(int j = 0; j < t.output.amount; j++){
                offload(t.output.item);
            }

            if(wasVisible){
                craftEffect.at(x, y);
            }
            progress %= 1f;
        }

        @Override
        public void dumpOutputs(){
            if(!timer(timerDump, dumpTime / timeScale)) return;

            ProcessTier cur = currentTier();
            int count = Math.max(1, cur.output.amount);
            for(int i = 0; i < count; i++){
                if(!dump(cur.output.item)) break;
            }

            // Clear outputs/inputs left over from switching process tiers
            if(items.total() > 0){
                for(int i = 0; i < tiers.size; i++){
                    ProcessTier other = tiers.get(i);
                    if(other != cur && items.has(other.output.item)){
                        dump(other.output.item);
                    }
                    for(ItemStack in : other.inputs){
                        if(items.has(in.item) && !usesInput(cur, in.item)){
                            dump(in.item);
                        }
                    }
                }
            }
        }

        private boolean usesInput(ProcessTier t, Item item){
            for(ItemStack in : t.inputs){
                if(in.item == item) return true;
            }
            return false;
        }

        @Override
        public void buildConfiguration(Table table){
            ProcessTier cur = currentTier();
            CoreBlock.CoreBuild core = team.core();
            boolean infinite = Vars.state.rules.infiniteResources;

            table.table(Styles.black6, panel -> {
                panel.margin(8f);
                panel.defaults().growX().pad(2f);

                // Header
                panel.table(hdr -> {
                    hdr.left();
                    hdr.add(Core.bundle.get("galaxy.litho.process") + ": ")
                        .color(Pal.lightishGray).fontScale(0.9f);
                    hdr.add(cur.label).color(cur.laserColor).fontScale(0.95f);
                }).left().padBottom(4f).row();

                for(int i = 0; i < tiers.size; i++){
                    final int idx = i;
                    ProcessTier t = tiers.get(i);

                    if(i <= unlockedTier){
                        panel.button(btn -> {
                            btn.left().margin(4f, 8f, 4f, 8f);
                            buildTierBadge(btn, t);
                            buildTierRecipeFlow(btn, t, 28f);
                        }, Styles.flatTogglet, () -> {
                            configure(idx);
                            deselect();
                        }).checked(b -> activeTier == idx).height(44f).row();
                    }else if(i == unlockedTier + 1){
                        boolean canAfford = infinite || (core != null && core.items.has(t.upgradeCost));
                        panel.table(Styles.grayPanel, upRow -> {
                            upRow.left().margin(5f, 8f, 5f, 8f);
                            buildTierBadge(upRow, t);
                            upRow.add(buildStackIcon(t.output.item.uiIcon, String.valueOf(t.output.amount), Color.white, 24f))
                                .size(24f).padRight(8f);

                            upRow.table(costs -> {
                                costs.left();
                                for(ItemStack s : t.upgradeCost){
                                    int have = core == null ? 0 : core.items.get(s.item);
                                    Color col = (infinite || have >= s.amount) ? Pal.accent : Pal.remove;
                                    costs.image(s.item.uiIcon).size(18f).padRight(2f);
                                    costs.add((infinite ? "∞" : have) + "/" + s.amount)
                                        .color(col).fontScale(0.76f).padRight(6f);
                                }
                            }).left().growX();

                            upRow.button(Core.bundle.get("galaxy.litho.upgrade"), Icon.upOpen, Styles.flatt, () -> {
                                configure(-1);
                                Time.run(2f, () -> {
                                    if(isValid() && Vars.control != null && Vars.control.input != null && Vars.control.input.config != null){
                                        Vars.control.input.config.showConfig(this);
                                    }
                                });
                            }).disabled(!canAfford).height(34f).padLeft(6f);
                        }).row();
                    }else{
                        panel.table(Styles.grayPanel, lkRow -> {
                            lkRow.left().margin(5f, 8f, 5f, 8f);
                            buildTierBadge(lkRow, t);
                            lkRow.image(Icon.lock).color(Pal.gray).size(18f).padRight(6f);
                            lkRow.add(Core.bundle.get("galaxy.litho.locked"))
                                .color(Pal.gray).fontScale(0.82f);
                        }).row();
                    }
                }
            });
        }

        @Override
        public void display(Table table){
            super.display(table);
            ProcessTier t = currentTier();
            table.row();
            table.table(info -> {
                info.left().margin(4f);
                info.add(Core.bundle.get("galaxy.litho.process") + ": ").color(Pal.lightishGray).padRight(4f);
                info.add(t.label).color(t.laserColor).padRight(8f);
                buildTierRecipeFlow(info, t, 22f);
            }).left();
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.b(unlockedTier);
            write.b(activeTier);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                unlockedTier = Mathf.clamp(read.b(), 0, Math.max(0, tiers.size - 1));
                activeTier = Mathf.clamp(read.b(), 0, unlockedTier);
            }else{
                unlockedTier = 0;
                activeTier = 0;
            }
        }
    }
}
