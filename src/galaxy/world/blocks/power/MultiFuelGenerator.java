package galaxy.world.blocks.power;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.power.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Multi-fuel liquid power generator extending {@link ConsumeGenerator}.
 *
 * <p>Automatically detects whichever supported petrochemical fuel is piped in,
 * applies that fuel's exact efficiency multiplier, prevents accidental in-tank
 * mixing between distinct fuels, and adapts combustion glow lighting &amp; sparks
 * to match the active fuel while remaining 100% save-compatible with
 * {@link ConsumeGenerator}.
 */
public class MultiFuelGenerator extends ConsumeGenerator{
    private static final Rand fxRand = new Rand();
    private static final Vec2 fxVec = new Vec2();

    /** Subtle fuel-tinted combustion sparks matching vanilla {@code Fx.generatespark}. */
    public static final Effect fuelSparkEffect = new Effect(85f, e -> {
        Draw.color(e.color);
        Draw.alpha(e.fslope());

        fxRand.setSeed(e.id);
        for(int i = 0; i < 2; i++){
            fxVec.trns(fxRand.random(360f), fxRand.random(e.finpow() * 9f)).add(e.x, e.y);
            Fill.circle(fxVec.x, fxVec.y, fxRand.random(1.3f, 2.3f));
        }
    }).layer(Layer.bullet - 1f);

    /** Oil-specific warm spark paired with a faint dark exhaust wisp. */
    public static final Effect smokyFuelSparkEffect = new Effect(95f, e -> {
        fxRand.setSeed(e.id);
        Draw.color(Color.valueOf("554d48"));
        Draw.alpha(e.fslope() * 0.55f);
        fxVec.trns(fxRand.random(360f), fxRand.random(e.finpow() * 10f)).add(e.x, e.y);
        Fill.circle(fxVec.x, fxVec.y, fxRand.random(1.8f, 3.0f));

        Draw.color(e.color);
        Draw.alpha(e.fslope() * 0.85f);
        fxVec.trns(fxRand.random(360f), fxRand.random(e.finpow() * 8f)).add(e.x, e.y);
        Fill.circle(fxVec.x, fxVec.y, fxRand.random(1.1f, 1.9f));
    }).layer(Layer.bullet - 1f);

    /** Incandescent white-core high-energy sparks for thermite fuel. */
    public static final Effect highEnergySparkEffect = new Effect(80f, e -> {
        fxRand.setSeed(e.id);
        for(int i = 0; i < 3; i++){
            fxVec.trns(fxRand.random(360f), fxRand.random(e.finpow() * 11f)).add(e.x, e.y);
            float r = fxRand.random(1.4f, 2.5f);
            Draw.color(e.color);
            Draw.alpha(e.fslope());
            Fill.circle(fxVec.x, fxVec.y, r);
            Draw.color(Color.white);
            Draw.alpha(e.fslope() * 0.75f);
            Fill.circle(fxVec.x, fxVec.y, r * 0.5f);
        }
    }).layer(Layer.bullet - 1f);

    public static class FuelProfile{
        public final Liquid liquid;
        public final float efficiency;
        public final Color lightColor;
        public final Color sparkColor;
        public final float lightAlpha;
        public final boolean smoky;
        public final boolean highEnergy;

        public FuelProfile(
            Liquid liquid,
            float efficiency,
            Color lightColor,
            Color sparkColor,
            float lightAlpha,
            boolean smoky,
            boolean highEnergy
        ){
            this.liquid = liquid;
            this.efficiency = efficiency;
            this.lightColor = lightColor;
            this.sparkColor = sparkColor;
            this.lightAlpha = lightAlpha;
            this.smoky = smoky;
            this.highEnergy = highEnergy;
        }
    }

    public final Seq<FuelProfile> fuels = new Seq<>();
    public final ObjectMap<Liquid, FuelProfile> fuelMap = new ObjectMap<>();

    /** Base per-tick spark spawn chance (scaled gently by active fuel efficiency). */
    public float fuelSparkChance = 0.014f;

    public MultiFuelGenerator(String name){
        super(name);
        hasLiquids = true;
        buildType = MultiFuelGeneratorBuild::new;
    }

    public void addFuel(
        Liquid liquid,
        float efficiency,
        Color lightColor,
        Color sparkColor,
        float lightAlpha,
        boolean smoky,
        boolean highEnergy
    ){
        FuelProfile profile = new FuelProfile(liquid, efficiency, lightColor, sparkColor, lightAlpha, smoky, highEnergy);
        fuels.add(profile);
        fuelMap.put(liquid, profile);
    }

    /** Registers the unified multi-fuel liquid consumer at {@code amountPerTick} liquid/tick. */
    public void consumeMultiFuel(float amountPerTick){
        consume(new MultiFuelConsume(amountPerTick));
    }

    public @Nullable FuelProfile getFuelProfile(@Nullable Liquid liquid){
        return liquid == null ? null : fuelMap.get(liquid);
    }

    public class MultiFuelConsume extends ConsumeLiquidFilter{
        public MultiFuelConsume(float amountPerTick){
            super(liquid -> fuelMap.containsKey(liquid), amountPerTick);
        }

        @Override
        public float liquidEfficiencyMultiplier(Liquid liquid){
            FuelProfile profile = fuelMap.get(liquid);
            return profile != null ? profile.efficiency : 0f;
        }

        @Override
        public void build(Building build, Table table){
            MultiReqImage image = new MultiReqImage();
            for(int i = 0; i < fuels.size; i++){
                Liquid liq = fuels.get(i).liquid;
                if(liq != null && !liq.isHidden()){
                    image.add(new ReqImage(liq.uiIcon, () -> getConsumed(build) == liq));
                }
            }
            table.add(image).size(8 * 4);
        }

        @Override
        public void display(Stats stats){
            stats.add(booster ? Stat.booster : Stat.input, table -> {
                if(table.getCells().size > 0) table.getCells().peek().growX();
                table.row();
                table.table(c -> {
                    for(int i = 0; i < fuels.size; i++){
                        FuelProfile p = fuels.get(i);
                        if(p.liquid == null || p.liquid.isHidden()) continue;
                        float outPerSec = powerProduction * p.efficiency * 60f;
                        String effText = Core.bundle.format("stat.efficiency", Strings.autoFixed(p.efficiency * 100f, 1));
                        String powerSuffix = " [lightgray]("
                            + (StatUnit.powerSecond.icon != null ? StatUnit.powerSecond.icon : "")
                            + "[white]" + Strings.autoFixed(outPerSec, 0)
                            + "[lightgray]" + StatUnit.powerSecond.localized() + ")";
                        c.table(Styles.grayPanel, b -> {
                            b.add(StatValues.displayLiquid(p.liquid, amount * 60f, true)).pad(10f).left().grow();
                            b.add("[stat]" + effText + powerSuffix).right().pad(10f).padRight(15f);
                        }).growX().pad(5f).row();
                    }
                }).growX().colspan(table.getColumns()).row();
            });
        }
    }

    public class MultiFuelGeneratorBuild extends ConsumeGeneratorBuild{
        public @Nullable FuelProfile activeFuel;

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            return super.acceptLiquid(source, liquid)
                && (liquids.currentAmount() < 0.01f || liquids.current() == liquid);
        }

        @Override
        public void updateEfficiencyMultiplier(){
            super.updateEfficiencyMultiplier();
            if(filterLiquid != null){
                Liquid liq = filterLiquid.getConsumed(this);
                if(liq != null){
                    activeFuel = fuelMap.get(liq);
                    // Clear microscopic residue (<0.01) of any previously burned fuel after switching
                    for(int i = 0; i < fuels.size; i++){
                        Liquid other = fuels.get(i).liquid;
                        if(other != liq){
                            float rem = liquids.get(other);
                            if(rem > 0f && rem < 0.01f){
                                liquids.remove(other, rem);
                            }
                        }
                    }
                }
            }
        }

        @Override
        public void updateTile(){
            super.updateTile();
            if(efficiency > 0f && activeFuel != null){
                float chance = fuelSparkChance * (0.75f + 0.45f * activeFuel.efficiency);
                if(Mathf.chanceDelta(chance)){
                    Effect fx = activeFuel.highEnergy
                        ? highEnergySparkEffect
                        : (activeFuel.smoky ? smokyFuelSparkEffect : fuelSparkEffect);
                    fx.at(
                        x + Mathf.range(generateEffectRange),
                        y + Mathf.range(generateEffectRange),
                        0f,
                        activeFuel.sparkColor
                    );
                }
            }
        }

        @Override
        public void drawLight(){
            drawer.drawLight(this);
            FuelProfile p = activeFuel;
            Color col = p != null ? p.lightColor : Color.orange;
            float alpha = p != null ? p.lightAlpha : 0.5f;
            float mult = p != null ? p.efficiency : 1f;
            float rad = (54f + 10f * mult + Mathf.absin(10f, 5f)) * size;
            Drawf.light(x, y, rad, col, alpha * warmup);
        }
    }
}
