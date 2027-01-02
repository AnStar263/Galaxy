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
import galaxy.type.*;
import galaxy.ui.*;
import galaxy.world.meta.*;
import galaxy.world.meta.OptionalBuildMaterials.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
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
 * Multi-process semiconductor Lithography Machine (e.g. 100nm -> 10nm -> 1nm).
 * - Efficiency scales with planetary atmospheric pressure & gravity:
 *   Serpulo (1 atm, 1g) = 0.60x (-40%); Taiyin/Moon (3e-15 atm, 1/6g) = 4.20x (+320%, max).
 * - Supports optional build material Multilayer Insulation Plate:
 *   with insulation installed it operates all day; without it, it shuts down above 30°C.
 * - Tier 0 (100nm) is unlocked by default; higher process nodes (10nm, 1nm) unlock via the
 *   Tech Tree's Recipe Research branch in campaign mode (always unlocked in custom / sandbox).
 * - Supports blueprint & pick config copying for both the active process tier and optional materials,
 *   while safely clamping locked tiers to the first unlocked tier in campaign mode.
 */
public class LithographyMachine extends GenericCrafter implements OptionalBuildMaterialBlock{
    public static final float MAX_ENV_MULT = 4.20f;
    public static final float MIN_ENV_MULT = 0.15f;
    public static final double PRESSURE_COEFF = 2.5;
    public static final double GRAVITY_COEFF = 1.2;
    public static final float MAX_UNINSULATED_TEMP_C = 30.0f;

    /** Bitmask tag: low 16 bits hold optional build-material flags; optionally combines with TIER_CONFIG_TAG. */
    public static final int OPT_CONFIG_MASK_TAG = 0x10000;
    /** Command tag: low 16 bits hold the optional material bitIndex to retrofit in-place. */
    public static final int CMD_INSTALL_OPT_TAG = 0x20000;
    /** Combined config tag: bits [20..27] store the selected process tier index alongside OPT_CONFIG_MASK_TAG. */
    public static final int TIER_CONFIG_TAG     = 0x40000;
    public static final int TIER_SHIFT          = 20;

    public static final Stat envEfficiencyStat = new Stat("galaxy-env-efficiency", StatCat.crafting);
    public static final Stat optionalMaterialsStat = new Stat("galaxy-optional-materials", StatCat.general);

    public Seq<ProcessTier> tiers = new Seq<>();
    public Seq<OptionalMaterial> optionalMaterials = new Seq<>();
    public @Nullable OptionalMaterial thermalInsulationMaterial;
    private transient int lastSelectedTier = 0;

    public static class ProcessTier{
        public final String label;
        public final ItemStack[] inputs;
        public final float waterPerTick;
        public final float powerPerTick;
        public final ItemStack output;
        public final float craftTime;
        public final Color laserColor;
        /** Optional campaign-only tech-tree unlock; null means always unlocked by default. */
        public @Nullable RecipeUnlock unlock;

        public ProcessTier(
            String label,
            ItemStack[] inputs,
            float waterPerTick,
            float powerPerTick,
            ItemStack output,
            float craftTime,
            Color laserColor
        ){
            this.label = label;
            this.inputs = inputs;
            this.waterPerTick = waterPerTick;
            this.powerPerTick = powerPerTick;
            this.output = output;
            this.craftTime = craftTime;
            this.laserColor = laserColor != null ? laserColor : Pal.accent;
        }

        /** True in custom/sandbox modes, or when no unlock is required, or once researched in campaign. */
        public boolean isUnlocked(){
            return unlock == null || unlock.isAvailable();
        }
    }

    public static int packConfig(int tierIndex, int optMask){
        return OPT_CONFIG_MASK_TAG | TIER_CONFIG_TAG
            | ((Math.max(0, tierIndex) & 0xFF) << TIER_SHIFT)
            | (optMask & 0xFFFF);
    }

    public LithographyMachine(String name){
        super(name);
        configurable = true;
        saveConfig = true;
        clearOnDoubleTap = false;

        config(Integer.class, (LithographyBuild build, Integer cmd) -> {
            if((cmd & CMD_INSTALL_OPT_TAG) != 0){
                build.tryInstallOptionalBit(cmd & 0xFFFF);
            }else if((cmd & OPT_CONFIG_MASK_TAG) != 0){
                // Defer consumption until placeEnded() (after overwrote()) so cancelled deconstruction never double-charges
                build.pendingBuildOptMask = cmd & 0xFFFF;
                if((cmd & TIER_CONFIG_TAG) != 0){
                    build.setActiveTier((cmd >>> TIER_SHIFT) & 0xFF);
                }
            }else if(cmd >= 0){
                build.setActiveTier(cmd);
            }
        });
        configClear((LithographyBuild build) -> {
            int fallback = firstUnlockedTierIndex();
            lastSelectedTier = fallback;
            build.setActiveTier(fallback);
        });
    }

    public void addThermalInsulationMaterial(Item item, int amount, String descKey){
        OptionalMaterial mat = new OptionalMaterial(
            "polyethylene-insulation",
            optionalMaterials.size,
            new ItemStack(item, amount),
            null,
            descKey
        );
        thermalInsulationMaterial = mat;
        optionalMaterials.add(mat);
    }

    @Override
    public Seq<OptionalMaterial> optionalMaterials(){
        return optionalMaterials;
    }

    /**
     * Smooth monotonic efficiency function of surface atmospheric pressure (atm) and gravity (Earth g):
     *   M(P, g) = clamp(4.20 / ((1 + 2.5 * P) * (1 + 1.2 * max(0, g - 1/6))), 0.15, 4.20)
     * - Serpulo (1.0 atm, 1.0g): 4.20 / (3.5 * 2.0) = 0.60 (-40%)
     * - Taiyin/Moon (3e-15 atm, 1/6g): 4.20 / 1.0 = 4.20 (+320%, max)
     */
    public static float computeEnvEfficiencyMultiplier(double pressureAtm, float gravityG){
        double p = Math.max(0.0, pressureAtm);
        double refG = 1.0 / 6.0;
        double gVal = Math.abs(gravityG - PlanetaryGravitySystem.MOON_GRAVITY) < 1e-5f ? refG : Math.max(0.0, gravityG);
        double gExcess = Math.max(0.0, gVal - refG);
        double raw = MAX_ENV_MULT / ((1.0 + PRESSURE_COEFF * p) * (1.0 + GRAVITY_COEFF * gExcess));
        return Mathf.clamp((float)raw, MIN_ENV_MULT, MAX_ENV_MULT);
    }

    public static float currentEnvEfficiencyMultiplier(){
        return computeEnvEfficiencyMultiplier(
            PlanetaryAtmosphereSystem.getCurrentPressureAtm(),
            PlanetaryGravitySystem.getCurrentGravity()
        );
    }

    public static int envEfficiencyDeltaPercent(float mult){
        return Math.round((mult - 1f) * 100f);
    }

    public static String formatSignedPercent(int delta){
        return (delta >= 0 ? "+" : "") + delta + "%";
    }

    public static float getAmbientTempC(){
        if(LunarDayNightSystem.isMoonActive()){
            return LunarDayNightSystem.currentTempC;
        }
        if(Vars.state != null && Vars.state.isGame() && !Vars.state.isEditor()){
            Planet active = PlanetaryEnvironment.getActivePlanet();
            if(active != null && (active.defaultEnv & Env.scorching) != 0){
                return 85f;
            }
        }
        return 20f;
    }

    @Override
    public Object nextConfig(){
        int tier = isTierUnlocked(lastSelectedTier) ? lastSelectedTier : firstUnlockedTierIndex();
        return packConfig(tier, OptionalBuildMaterials.getSelectedMask(this));
    }

    @Override
    public void onPicked(Tile tile){
        if(tile != null && tile.build instanceof LithographyBuild lb){
            lastSelectedTier = lb.activeTier;
            OptionalBuildMaterials.setSelectedMask(this, lb.optionalMask);
        }
    }

    @Override
    public void placeEnded(Tile tile, @Nullable Unit builder, int rotation, @Nullable Object config){
        super.placeEnded(tile, builder, rotation, config);
        if(tile != null && tile.build instanceof LithographyBuild lb){
            int requestedMask = lb.pendingBuildOptMask;
            if(config instanceof Integer ci && (ci & OPT_CONFIG_MASK_TAG) != 0 && (ci & CMD_INSTALL_OPT_TAG) == 0){
                requestedMask |= (ci & 0xFFFF);
            }
            lb.pendingBuildOptMask = 0;
            lb.applyRequestedOptionalMaterials(requestedMask, builder);
        }
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        float mult = currentEnvEfficiencyMultiplier();
        String signed = formatSignedPercent(envEfficiencyDeltaPercent(mult));
        boolean insulated = thermalInsulationMaterial != null && OptionalBuildMaterials.isSelected(this, thermalInsulationMaterial);
        float tempC = getAmbientTempC();

        String text;
        Color color;
        if(insulated){
            text = Core.bundle.format("galaxy.litho.place.insulated", signed);
            color = mult >= 1f ? Pal.heal : Pal.accent;
        }else if(tempC > MAX_UNINSULATED_TEMP_C){
            text = Core.bundle.format("galaxy.litho.place.overheated", signed);
            color = Pal.remove;
        }else{
            text = Core.bundle.format("galaxy.litho.place.uninsulated", signed);
            color = mult >= 1f ? Pal.heal : Pal.accent;
        }
        drawPlaceText(text, x, y, color, valid);
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("env-efficiency", (LithographyBuild b) -> new Bar(
            () -> b.isOverheated()
                ? Core.bundle.format("galaxy.litho.bar.overheated", Math.round(getAmbientTempC()))
                : Core.bundle.format(
                    "galaxy.litho.bar.env-eff",
                    Math.round(b.envEfficiencyMultiplier() * 100f),
                    formatSignedPercent(envEfficiencyDeltaPercent(b.envEfficiencyMultiplier()))
                ),
            () -> b.isOverheated() ? Pal.remove : (b.envEfficiencyMultiplier() >= 1f ? Pal.heal : Pal.accent),
            () -> b.isOverheated() ? 1f : Mathf.clamp(b.envEfficiencyMultiplier() / MAX_ENV_MULT, 0f, 1f)
        ));
    }

    public void addTier(
        String label,
        ItemStack[] inputs,
        float waterPerTick,
        float powerPerTick,
        ItemStack output,
        float craftTime,
        Color laserColor
    ){
        tiers.add(new ProcessTier(label, inputs, waterPerTick, powerPerTick, output, craftTime, laserColor));
    }

    public void bindTierUnlock(int index, RecipeUnlock unlock){
        if(index >= 0 && index < tiers.size && unlock != null){
            tiers.get(index).unlock = unlock;
            unlock.bind(this, index);
        }
    }

    public boolean isTierUnlocked(int index){
        return index >= 0 && index < tiers.size && tiers.get(index).isUnlocked();
    }

    public int firstUnlockedTierIndex(){
        for(int i = 0; i < tiers.size; i++){
            if(tiers.get(i).isUnlocked()) return i;
        }
        return 0;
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

        // Option B cleanroom region color-shift exposure drawer (no rotating props, no scan crosshairs)
        drawer = new DrawLithoExposure();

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
                    boolean unlocked = t.isUnlocked();
                    list.table(Styles.grayPanel, row -> {
                        row.left().margin(6f, 8f, 6f, 8f);
                        if(!unlocked){
                            row.image(Icon.lock).color(Pal.remove).size(18f).padRight(6f);
                        }
                        row.table(flow -> {
                            flow.left();
                            buildTierBadge(flow, t);
                            buildTierRecipeFlow(flow, t, 26f);
                        }).color(unlocked ? Color.white : Color.gray);
                        row.add("  " + Strings.autoFixed(t.craftTime / 60f, 1) + "s · "
                                + Strings.autoFixed(t.powerPerTick * 60f, 0) + "/s⚡")
                            .color(unlocked ? Color.lightGray : Pal.gray).fontScale(0.85f).padLeft(6f);
                        if(!unlocked){
                            row.add(" [" + Core.bundle.get("galaxy.recipe.locked") + "]")
                                .color(Pal.remove).fontScale(0.82f).padLeft(6f);
                        }
                    }).left().growX().row();
                }
            }).left().padLeft(4f);
        });

        stats.add(envEfficiencyStat, Core.bundle.get("galaxy.litho.env-formula"));

        if(optionalMaterials.any()){
            stats.add(optionalMaterialsStat, table -> {
                table.row();
                table.table(list -> {
                    list.left().defaults().left().padBottom(4f);
                    for(OptionalMaterial mat : optionalMaterials){
                        list.table(Styles.grayPanel, row -> {
                            row.left().margin(5f, 8f, 5f, 8f);
                            row.add(buildStackIcon(mat.cost.item.uiIcon, String.valueOf(mat.scaledAmount()), Color.white, 24f))
                                .size(24f).padRight(8f);
                            row.table(txt -> {
                                txt.left();
                                txt.add(mat.displayName()).color(Pal.accent).left().row();
                                txt.add("[lightgray]" + mat.description()).fontScale(0.84f).wrap().width(320f).left();
                            }).left();
                        }).left().growX().row();
                    }
                }).left().padLeft(4f);
            });
        }
    }

    @Override
    public boolean outputsItems(){
        return true;
    }

    public static void buildTierBadge(Table row, ProcessTier t){
        row.table(Tex.button, badge -> {
            badge.margin(2f, 6f, 2f, 6f);
            badge.add(t.label).color(t.laserColor).fontScale(0.85f);
        }).padRight(8f);
    }

    public static void buildTierRecipeFlow(Table row, ProcessTier t, float iconSize){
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

    /** Multi-stop color gradients per process tier: [deep, mid, hot, flash]. */
    private static final Color[][] TIER_RAMPS = {
        // Tier 0 (100nm): deep teal-green -> vivid emerald -> electric yellow-green -> pale flash
        {Color.valueOf("1b5c49"), Color.valueOf("4de07c"), Color.valueOf("d4ff8f"), Color.valueOf("f4fff6")},
        // Tier 1 (10nm): deep cobalt blue -> laser cyan-blue -> blinding ice cyan -> pale flash
        {Color.valueOf("1e3f94"), Color.valueOf("3ec4ff"), Color.valueOf("a8f8ff"), Color.valueOf("f2fdff")},
        // Tier 2 (1nm): deep UV indigo -> EUV violet -> hot magenta-violet -> pale flash
        {Color.valueOf("3e1d82"), Color.valueOf("a85cff"), Color.valueOf("ff8cf5"), Color.valueOf("fff2ff")},
    };

    /** Sample a tier's 4-stop color ramp at normalized charge `t` (0..1) into `out`. */
    public static Color sampleTierGradient(int tierIdx, Color fallback, float t, Color out){
        float c = Mathf.clamp(t, 0f, 1f);
        if(tierIdx >= 0 && tierIdx < TIER_RAMPS.length){
            Color[] ramp = TIER_RAMPS[tierIdx];
            if(c < 0.45f){
                return out.set(ramp[0]).lerp(ramp[1], c / 0.45f);
            }else if(c < 0.85f){
                return out.set(ramp[1]).lerp(ramp[2], (c - 0.45f) / 0.40f);
            }else{
                return out.set(ramp[2]).lerp(ramp[3], (c - 0.85f) / 0.15f);
            }
        }
        if(c < 0.5f){
            return out.set(fallback).mul(0.45f).lerp(fallback, c * 2f);
        }
        return out.set(fallback).lerp(Color.white, (c - 0.5f) * 1.4f);
    }

    /** Gentle cleanroom photonic glints emitted sparsely from the glowing central exposure stage (zero smoke). */
    public static final Effect lithoScanFx = new Effect(18f, 64f, e -> {
        float fout = e.fout();
        Draw.z(Layer.effect + 0.6f);
        Draw.blend(Blending.additive);

        Draw.color(e.color, 0.72f * fout);
        Fill.circle(e.x, e.y, 1.0f + 0.55f * fout);
        Draw.color(Color.white, 0.85f * fout);
        Fill.circle(e.x, e.y, 0.55f * fout);

        Lines.stroke(0.75f * fout);
        Draw.color(e.color, 0.80f * fout);
        Angles.randLenVectors(e.id, 2, 1.0f + 2.4f * e.finpow(), (x, y) -> {
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 1.2f + 1.6f * fout);
        });

        Draw.blend();
        Draw.reset();
    });

    /** Snappy craft-completion discharge burst: instant pow4Out double octagonal shockwave & 12 sparks. */
    public static final Effect lithoCraftFx = new Effect(22f, 110f, e -> {
        float fin = e.fin();
        float fout = e.fout();
        float burst = Interp.pow4Out.apply(fin);
        int tierIdx = Mathf.round(e.rotation);
        Color hot = sampleTierGradient(tierIdx, e.color, 0.85f, Tmp.c1);
        Color flash = sampleTierGradient(tierIdx, e.color, 1.0f, Tmp.c2);

        Draw.z(Layer.effect + 0.9f);
        Draw.blend(Blending.additive);

        // Frames 1-5: blinding center lens & octagonal exposure flash
        e.scaled(5f, i -> {
            Draw.color(hot, 0.65f * i.fout());
            Fill.poly(e.x, e.y, 8, 2.8f + i.fin() * 5.2f, 22.5f);
            Draw.color(flash, 0.95f * i.fout());
            Fill.circle(e.x, e.y, 2.6f * i.fout());
        });

        // Double fast-snapping octagonal shockwave rings
        Draw.color(hot, 0.92f * fout);
        Lines.stroke(Math.max(0.8f, 2.6f * fout));
        Lines.poly(e.x, e.y, 8, 2.5f + burst * 11.5f, 22.5f);

        Draw.color(flash, 0.95f * fout);
        Lines.stroke(Math.max(0.55f, 1.25f * fout));
        Lines.poly(e.x, e.y, 8, 2.0f + burst * 9.8f, 22.5f);

        // 12 high-velocity radial photonic streak sparks
        Lines.stroke(Math.max(0.6f, 1.4f * fout));
        Angles.randLenVectors(e.id, 12, 2.5f + 12.5f * burst, (x, y) -> {
            float ang = Mathf.angle(x, y);
            Draw.color(hot, 0.90f * fout);
            Lines.lineAngle(e.x + x, e.y + y, ang, 2.0f + 5.5f * fout);
            Draw.color(flash, 0.85f * fout);
            Fill.circle(e.x + x * 0.85f, e.y + y * 0.85f, Math.max(0.45f, 0.95f * fout));
        });

        Drawf.light(e.x, e.y, 46f, hot, 0.90f * fout);

        Draw.blend();
        Draw.reset();
    });

    /**
     * Option B cleanroom 4-zone accelerating charge & impact drawer:
     * Renders dark trench floor + main shell at rest; while working, charges 4 narrow optical
     * channels from slow to fast (`p^2.25`) through each process tier's distinct multi-stop
     * gradient, accelerating flicker near completion, then triggers a crisp discharge flash
     * across all 4 zones + center lens on craft impact.
     */
    public static class DrawLithoExposure extends DrawBlock{
        public TextureRegion bottom;
        public TextureRegion shell;
        public TextureRegion glow1;
        public TextureRegion glow2;
        public TextureRegion glow3;
        public TextureRegion glow4;

        @Override
        public void load(Block block){
            bottom = Core.atlas.find(block.name + "-bottom");
            shell = Core.atlas.find(block.name);
            glow1 = Core.atlas.find(block.name + "-glow1");
            glow2 = Core.atlas.find(block.name + "-glow2");
            glow3 = Core.atlas.find(block.name + "-glow3");
            glow4 = Core.atlas.find(block.name + "-glow4");
        }

        @Override
        public TextureRegion[] icons(Block block){
            Seq<TextureRegion> out = new Seq<>(2);
            if(bottom != null && bottom.found()) out.add(bottom);
            if(shell != null && shell.found()) out.add(shell);
            return out.toArray(TextureRegion.class);
        }

        @Override
        public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
            float px = plan.drawx(), py = plan.drawy();
            if(bottom != null && bottom.found()) Draw.rect(bottom, px, py);
            if(shell != null && shell.found()) Draw.rect(shell, px, py);
        }

        private static float zoneCharge(float acc, float start, float span){
            float t = Mathf.clamp((acc - start) / span, 0f, 1f);
            return Interp.pow2In.apply(t);
        }

        private static void drawZoneCharge(
            TextureRegion region, float bx, float by,
            int tierIdx, Color fallback, float charge, float accelPulse, float w
        ){
            if(region == null || !region.found() || charge <= 0.005f) return;

            Color col = sampleTierGradient(tierIdx, fallback, charge, Tmp.c1);
            float lumAlpha = Mathf.clamp(charge * accelPulse, 0f, 1.15f);

            Draw.color(col, w * 0.56f * Math.min(1f, lumAlpha));
            Draw.rect(region, bx, by);

            Draw.blend(Blending.additive);
            Draw.color(col, w * 0.38f * charge * lumAlpha);
            Draw.rect(region, bx, by);
            Draw.blend();
        }

        @Override
        public void draw(Building build){
            float bx = build.x, by = build.y;
            if(bottom != null && bottom.found()) Draw.rect(bottom, bx, by);
            if(shell != null && shell.found()) Draw.rect(shell, bx, by);

            float w = Mathf.clamp(build.warmup(), 0f, 1f);
            int tierIdx = 0;
            Color fallback = Pal.accent;
            float craftImpact = 0f;
            if(build instanceof LithographyBuild lb){
                fallback = lb.currentTier().laserColor;
                tierIdx = lb.activeTier;
                craftImpact = lb.craftImpact;
            }

            if(w > 0.01f){
                float p = Mathf.clamp(build.progress(), 0f, 1f);
                // Slow-to-fast accelerating convergence into completion
                float acc = Mathf.pow(p, 2.25f);
                float overdrive = Mathf.clamp((p - 0.65f) / 0.35f, 0f, 1f);
                float accelPulse = 1f + overdrive * 0.22f * Mathf.sin(Time.time * (0.25f + overdrive * 1.1f));

                float z1 = zoneCharge(acc, 0.00f, 0.28f);
                float z2 = zoneCharge(acc, 0.14f, 0.30f);
                float z3 = zoneCharge(acc, 0.36f, 0.30f);
                float z4 = zoneCharge(acc, 0.60f, 0.34f);

                drawZoneCharge(glow1, bx, by, tierIdx, fallback, z1, accelPulse, w);
                drawZoneCharge(glow2, bx, by, tierIdx, fallback, z2, accelPulse, w);
                drawZoneCharge(glow3, bx, by, tierIdx, fallback, z3, accelPulse, w);
                drawZoneCharge(glow4, bx, by, tierIdx, fallback, z4, accelPulse, w);

                Color midCol = sampleTierGradient(tierIdx, fallback, 0.55f + 0.40f * acc, Tmp.c1);
                Drawf.light(bx, by, 22f, midCol, w * (0.22f + 0.35f * acc));
            }

            // Crisp craft-completion discharge impact frame across all 4 zones + center lens
            if(craftImpact > 0.01f){
                float imp = Interp.pow3Out.apply(craftImpact);
                Color flashCol = sampleTierGradient(tierIdx, fallback, 0.85f + 0.15f * imp, Tmp.c1);

                Draw.blend(Blending.additive);
                Draw.color(flashCol, 0.95f * imp);
                if(glow1 != null && glow1.found()) Draw.rect(glow1, bx, by);
                if(glow2 != null && glow2.found()) Draw.rect(glow2, bx, by);
                if(glow3 != null && glow3.found()) Draw.rect(glow3, bx, by);
                if(glow4 != null && glow4.found()) Draw.rect(glow4, bx, by);

                Draw.color(flashCol, 0.80f * imp);
                Fill.circle(bx, by, 2.8f * imp);
                Draw.color(Color.white, 0.95f * imp);
                Fill.circle(bx, by, 1.5f * imp);
                Draw.blend();

                Drawf.light(bx, by, 34f, flashCol, 0.85f * imp);
            }

            Draw.blend();
            Draw.color();
        }
    }

    public class LithographyBuild extends GenericCrafterBuild implements OptionalBuildMaterialBuild{
        public int activeTier = 0;
        public int optionalMask = 0;
        public transient int pendingBuildOptMask = 0;
        public float craftImpact = 0f;

        @Override
        public void placed(){
            super.placed();
            if(!isTierUnlocked(activeTier)){
                activeTier = firstUnlockedTierIndex();
            }
        }

        @Override
        public int getInstalledOptionalMask(){
            return optionalMask;
        }

        @Override
        public void setInstalledOptionalMask(int mask){
            optionalMask = mask;
        }

        @Override
        public OptionalBuildMaterialBlock optionalMaterialBlock(){
            return LithographyMachine.this;
        }

        public boolean hasThermalInsulation(){
            return thermalInsulationMaterial != null && (optionalMask & thermalInsulationMaterial.bit()) != 0;
        }

        public boolean isOverheated(){
            return !hasThermalInsulation() && getAmbientTempC() > MAX_UNINSULATED_TEMP_C;
        }

        public float envEfficiencyMultiplier(){
            return currentEnvEfficiencyMultiplier();
        }

        public void applyRequestedOptionalMaterials(int requestedMask, @Nullable Unit builder){
            if(requestedMask == 0 || optionalMaterials.isEmpty()) return;
            for(OptionalMaterial mat : optionalMaterials){
                if((requestedMask & mat.bit()) != 0 && (optionalMask & mat.bit()) == 0){
                    if(OptionalBuildMaterials.tryConsumeFromCore(team, mat)){
                        optionalMask |= mat.bit();
                    }else if(!Vars.headless && Vars.player != null && builder == Vars.player.unit() && Vars.ui != null){
                        GalaxyInfoFade.show(Core.bundle.format("galaxy.opt.insufficient", mat.displayName()));
                    }
                }
            }
        }

        public void tryInstallOptionalBit(int bitIndex){
            for(OptionalMaterial mat : optionalMaterials){
                if(mat.bitIndex == bitIndex){
                    if((optionalMask & mat.bit()) != 0) return;
                    if(OptionalBuildMaterials.tryConsumeFromCore(team, mat)){
                        optionalMask |= mat.bit();
                        Sounds.blockPlace1.at(this);
                        Fx.placeBlock.at(x, y, size);
                    }
                    return;
                }
            }
        }

        @Override
        public Object config(){
            return packConfig(activeTier, optionalMask);
        }

        @Override
        public void overwrote(Seq<Building> previous){
            super.overwrote(previous);
            if(previous == null) return;
            for(Building prev : previous){
                if(prev instanceof LithographyBuild old && old.team == team && old.tileX() == tileX() && old.tileY() == tileY()){
                    optionalMask |= old.optionalMask;
                }
            }
        }

        public ProcessTier currentTier(){
            if(activeTier < 0 || activeTier >= tiers.size || !tiers.get(activeTier).isUnlocked()){
                activeTier = firstUnlockedTierIndex();
            }
            return tiers.get(activeTier);
        }

        public void setActiveTier(int tier){
            int clamped = Mathf.clamp(tier, 0, tiers.size - 1);
            if(!tiers.get(clamped).isUnlocked()){
                if(!isTierUnlocked(activeTier)){
                    activeTier = firstUnlockedTierIndex();
                    progress = 0f;
                }
                return;
            }
            if(clamped != activeTier){
                activeTier = clamped;
                progress = 0f;
            }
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
            if(isOverheated()){
                return false;
            }
            ProcessTier t = currentTier();
            if(items.get(t.output.item) + t.output.amount > itemCapacity){
                return false;
            }
            return enabled;
        }

        @Override
        public float getProgressIncrease(float baseTime){
            return super.getProgressIncrease(baseTime) * envEfficiencyMultiplier();
        }

        @Override
        public BlockStatus status(){
            if(isOverheated()){
                return BlockStatus.noInput;
            }
            return super.status();
        }

        @Override
        public void updateTile(){
            ProcessTier t = currentTier();

            if(efficiency > 0f){
                progress += getProgressIncrease(t.craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);

                if(wasVisible && Mathf.chanceDelta(0.08f)){
                    lithoScanFx.at(x + Mathf.range(3.2f), y + Mathf.range(3.2f), 0f, t.laserColor);
                }
            }else{
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            totalProgress += warmup * Time.delta;
            if(craftImpact > 0f){
                craftImpact = Mathf.approachDelta(craftImpact, 0f, 1f / 14f);
            }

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

            craftImpact = 1f;
            if(wasVisible){
                lithoCraftFx.at(x, y, activeTier, t.laserColor);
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
                    boolean unlocked = t.isUnlocked();

                    if(unlocked){
                        panel.button(btn -> {
                            btn.left().margin(4f, 8f, 4f, 8f);
                            buildTierBadge(btn, t);
                            buildTierRecipeFlow(btn, t, 28f);
                        }, Styles.flatTogglet, () -> {
                            lastSelectedTier = idx;
                            configure(idx);
                            deselect();
                        }).checked(b -> activeTier == idx).height(44f).row();
                    }else{
                        panel.button(btn -> {
                            btn.left().margin(4f, 8f, 4f, 8f);
                            btn.image(Icon.lock).color(Pal.remove).size(18f).padRight(6f);
                            btn.table(flow -> {
                                flow.left();
                                buildTierBadge(flow, t);
                                buildTierRecipeFlow(flow, t, 26f);
                            }).color(new Color(0.55f, 0.55f, 0.55f, 0.72f));
                            btn.add(Core.bundle.get("galaxy.recipe.locked"))
                                .color(Pal.gray).fontScale(0.78f).padLeft(10f);
                        }, Styles.flatt, () -> {
                            if(Vars.ui != null && t.unlock != null){
                                GalaxyInfoFade.show(Core.bundle.format("galaxy.recipe.locked-tip", t.unlock.localizedName));
                            }
                        }).height(44f).row();
                    }
                }
                if(optionalMaterials.any()){
                    panel.image().color(Pal.gray).height(1f).growX().padTop(6f).padBottom(6f).row();
                    panel.add(Core.bundle.get("galaxy.opt.panel.title"))
                        .color(Pal.accent).fontScale(0.95f).left().padBottom(4f).row();

                    for(OptionalMaterial mat : optionalMaterials){
                        boolean installed = (optionalMask & mat.bit()) != 0;
                        int reqAmt = mat.scaledAmount();
                        boolean canAfford = OptionalBuildMaterials.canAfford(team, mat);
                        panel.table(Styles.grayPanel, optRow -> {
                            optRow.left().margin(7f, 10f, 7f, 10f);
                            optRow.image(mat.cost.item.uiIcon).size(26f).padRight(8f);
                            optRow.table(txt -> {
                                txt.left();
                                txt.add(mat.displayName()).color(installed ? Pal.heal : Color.white).fontScale(0.92f).left().row();
                                txt.add("[lightgray]" + mat.description()).fontScale(0.84f).left().padTop(2f);
                            }).left().growX();

                            if(installed){
                                optRow.image(Icon.ok).color(Pal.heal).size(20f).padLeft(8f).padRight(4f);
                                optRow.add(Core.bundle.get("galaxy.opt.installed")).color(Pal.heal).fontScale(0.88f);
                            }else{
                                int have = core == null ? 0 : core.items.get(mat.cost.item);
                                Color col = canAfford ? Pal.accent : Pal.remove;
                                optRow.add((infinite ? "∞" : have) + "/" + reqAmt).color(col).fontScale(0.86f).padLeft(8f).padRight(8f);
                                optRow.button(Core.bundle.get("galaxy.opt.install"), Icon.add, Styles.flatt, () -> {
                                    configure(CMD_INSTALL_OPT_TAG | mat.bitIndex);
                                    Time.run(2f, () -> {
                                        if(isValid() && Vars.control != null && Vars.control.input != null && Vars.control.input.config != null){
                                            Vars.control.input.config.showConfig(this);
                                        }
                                    });
                                }).disabled(!canAfford).height(36f);
                            }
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
            table.row();
            table.table(envInfo -> {
                envInfo.left().margin(2f, 4f, 4f, 4f);
                float mult = envEfficiencyMultiplier();
                String effText = Core.bundle.format(
                    "galaxy.litho.bar.env-eff",
                    Math.round(mult * 100f),
                    formatSignedPercent(envEfficiencyDeltaPercent(mult))
                );
                envInfo.add(effText).color(mult >= 1f ? Pal.heal : Pal.accent).fontScale(0.84f).padRight(10f);
                int tempInt = Math.round(getAmbientTempC());
                if(hasThermalInsulation()){
                    envInfo.add(Core.bundle.get("galaxy.litho.status.insulated")).color(Pal.heal).fontScale(0.84f);
                }else if(isOverheated()){
                    envInfo.add(Core.bundle.format("galaxy.litho.status.overheated", tempInt)).color(Pal.remove).fontScale(0.84f);
                }else{
                    envInfo.add(Core.bundle.format("galaxy.litho.status.uninsulated", tempInt)).color(Color.lightGray).fontScale(0.84f);
                }
            }).left();
        }

        @Override
        public byte version(){
            return 3;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.b(activeTier);
            write.i(optionalMask);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 3){
                activeTier = Mathf.clamp(read.b(), 0, Math.max(0, tiers.size - 1));
                optionalMask = read.i();
            }else if(revision >= 1){
                int legacyUnlocked = Mathf.clamp(read.b(), 0, Math.max(0, tiers.size - 1));
                activeTier = Mathf.clamp(read.b(), 0, legacyUnlocked);
                optionalMask = revision >= 2 ? read.i() : 0;
            }else{
                activeTier = 0;
                optionalMask = 0;
            }
        }
    }
}
