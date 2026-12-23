package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.heat.*;
import mindustry.world.blocks.liquid.*;
import mindustry.world.blocks.production.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

/**
 * Planet-aware Atmospheric Concentrator for Taiyin & cross-planet progression.
 * Leaves vanilla Erekir Blocks.atmosphericConcentrator completely untouched.
 *
 * Output gas depends on the active planet:
 * - Taiyin (Moon): ultra-high vacuum (~3e-15 atm) -> outputs NOTHING.
 * - Erekir: Nitrogen (16/s, matching native atmosphere).
 * - Serpulo: Nitrogen (16/s, Earth-like atmosphere).
 * - Custom / third-party planets: vacuum (< 0.001 atm) -> nothing;
 *   otherwise Nitrogen scaled by surface atmospheric pressure (clamped 0.1x..2.0x).
 */
public class PlanetaryAtmosphericConcentrator extends HeatCrafter{
    private static final ObjectMap<Planet, LiquidStack> planetGasMap = new ObjectMap<>();
    private static final ObjectSet<Planet> vacuumPlanets = new ObjectSet<>();
    private static boolean defaultsRegistered = false;

    public PlanetaryAtmosphericConcentrator(String name){
        super(name);
        hasItems = false;
        hasLiquids = true;
        hasPower = true;
        outputsLiquid = true;
        rotate = false;
        update = true;
        solid = true;

        // Placeholder craftTime / heat settings matching vanilla Erekir Atmospheric Concentrator
        craftTime = 80f;
        heatRequirement = 24f;
        overheatScale = 1f;
        maxEfficiency = 1f;
        outputLiquid = new LiquidStack(Liquids.nitrogen, 16f / 60f);

        drawer = new DrawMulti(
            new DrawRegion(){
                @Override
                public void load(Block block){
                    region = Core.atlas.find("atmospheric-concentrator-bottom");
                }
            },
            new DrawDynamicGasTile(4.1f),
            new DrawRegion(){
                @Override
                public void load(Block block){
                    region = Core.atlas.find("atmospheric-concentrator");
                }
            },
            new DrawHeatInput("-heat"){
                @Override
                public void load(Block block){
                    heat = Core.atlas.find("atmospheric-concentrator-heat");
                }
            },
            new DrawDynamicGasParticles()
        );
    }

    /** Registers default planetary atmosphere gas yields (safe to call multiple times). */
    public static void registerDefaults(){
        if(defaultsRegistered) return;
        defaultsRegistered = true;

        if(Planets.serpulo != null){
            registerPlanetGas(Planets.serpulo, Liquids.nitrogen, 16f / 60f);
        }
        if(Planets.erekir != null){
            registerPlanetGas(Planets.erekir, Liquids.nitrogen, 16f / 60f);
        }
        if(GalaxyPlanets.moon != null){
            registerVacuumPlanet(GalaxyPlanets.moon);
        }
    }

    /** Registers or overrides the gas collected per tick on a specific planet. */
    public static void registerPlanetGas(@Nullable Planet planet, @Nullable Liquid gas, float amountPerTick){
        if(planet == null) return;
        if(gas == null || amountPerTick <= 0f){
            registerVacuumPlanet(planet);
            return;
        }
        vacuumPlanets.remove(planet);
        planetGasMap.put(planet, new LiquidStack(gas, amountPerTick));
    }

    /** Marks a planet as airless/vacuum so the collector outputs nothing there. */
    public static void registerVacuumPlanet(@Nullable Planet planet){
        if(planet == null) return;
        planetGasMap.remove(planet);
        vacuumPlanets.add(planet);
    }

    /** Resolves the gas output stack for the given planet, or null in vacuum. */
    public static @Nullable LiquidStack getOutputForPlanet(@Nullable Planet planet){
        registerDefaults();
        if(planet == null) return null;
        if(vacuumPlanets.contains(planet)) return null;
        LiquidStack mapped = planetGasMap.get(planet);
        if(mapped != null) return mapped;

        double atmo = PlanetaryAtmosphereSystem.getPressureAtm(planet);
        if(atmo < 0.001) return null;
        float scale = Mathf.clamp((float)Math.min(2.0, atmo), 0.1f, 2.0f);
        return new LiquidStack(Liquids.nitrogen, (16f / 60f) * scale);
    }

    public static @Nullable LiquidStack getCurrentOutput(){
        Planet p = (Vars.state != null && Vars.state.isGame()) ? PlanetaryEnvironment.getActivePlanet() : null;
        return getOutputForPlanet(p);
    }

    @Override
    public void load(){
        super.load();
        region = Core.atlas.find("atmospheric-concentrator");
        fullIcon = Core.atlas.find("atmospheric-concentrator-full", region);
        uiIcon = Core.atlas.find("atmospheric-concentrator-ui", fullIcon);
    }

    @Override
    public TextureRegion[] icons(){
        TextureRegion main = Core.atlas.find("atmospheric-concentrator-full", Core.atlas.find("atmospheric-concentrator"));
        return new TextureRegion[]{main};
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("liquid");
        removeBar("liquid-nitrogen");
        addBar("galaxy-planet-gas", (PlanetaryAtmosphericConcentratorBuild entity) -> {
            LiquidStack out = getCurrentOutput();
            if(out == null){
                return new Bar(
                    () -> Core.bundle != null && Core.bundle.has("bar.galaxy.vacuum-no-gas")
                        ? Core.bundle.get("bar.galaxy.vacuum-no-gas")
                        : "Vacuum (No Gas)",
                    () -> Color.darkGray,
                    () -> 0f
                );
            }
            return new Bar(
                () -> out.liquid.localizedName,
                () -> out.liquid.color,
                () -> entity.liquids == null ? 0f : entity.liquids.get(out.liquid) / Math.max(1f, liquidCapacity)
            );
        });
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.remove(Stat.output);
        Planet cur = (Vars.state != null && Vars.state.isGame()) ? PlanetaryEnvironment.getActivePlanet() : null;
        LiquidStack curOut = cur != null ? getOutputForPlanet(cur) : null;
        if(cur != null && curOut == null){
            stats.add(Stat.output, Core.bundle != null && Core.bundle.has("galaxy.planet-gas.vacuum")
                ? Core.bundle.get("galaxy.planet-gas.vacuum")
                : "Vacuum: No atmospheric gas");
        }else if(curOut != null){
            stats.add(Stat.output, StatValues.liquid(curOut.liquid, curOut.amount * 60f, true));
        }else{
            stats.add(Stat.output, Core.bundle != null && Core.bundle.has("stat.galaxy.planet-gas.dynamic")
                ? Core.bundle.get("stat.galaxy.planet-gas.dynamic")
                : "Depends on planet atmosphere (Vacuum: none; Serpulo/Erekir: Nitrogen 16/s)");
        }
    }

    /** Liquid tile drawn only when the active planet actually yields atmospheric gas. */
    public static class DrawDynamicGasTile extends DrawBlock{
        public final float padding;

        public DrawDynamicGasTile(float padding){
            this.padding = padding;
        }

        @Override
        public void draw(Building build){
            LiquidStack out = getCurrentOutput();
            if(out == null || build.liquids == null) return;
            float amt = build.liquids.get(out.liquid);
            if(amt <= 0.001f) return;
            LiquidBlock.drawTiledFrames(
                build.block.size, build.x, build.y,
                padding, padding, padding, padding,
                out.liquid, amt / Math.max(1f, build.block.liquidCapacity)
            );
        }
    }

    /** Swirling atmospheric vapor particles tinted to the planet's gas (silent in vacuum). */
    public static class DrawDynamicGasParticles extends DrawParticles{
        public DrawDynamicGasParticles(){
            color = Color.valueOf("d4f0ff");
            alpha = 0.6f;
            particles = 10;
            particleLife = 140f;
            particleRad = 12f;
            particleSize = 4f;
            fadeMargin = 0.4f;
            rotateScl = 3f;
        }

        @Override
        public void draw(Building build){
            LiquidStack out = getCurrentOutput();
            if(out == null) return;
            color = out.liquid.color;
            super.draw(build);
        }
    }

    public class PlanetaryAtmosphericConcentratorBuild extends HeatCrafterBuild{
        @Override
        public boolean shouldConsume(){
            LiquidStack out = getOutputForPlanet(Vars.state != null ? PlanetaryEnvironment.getActivePlanet() : null);
            if(out == null || !enabled) return false;
            return liquids.get(out.liquid) < liquidCapacity - 0.001f;
        }

        @Override
        public void updateTile(){
            heat = calculateHeat(sideHeat);
            LiquidStack out = getOutputForPlanet(Vars.state != null ? PlanetaryEnvironment.getActivePlanet() : null);

            if(out == null){
                // Vacuum / airless world: zero gas production
                progress = 0f;
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
                return;
            }

            if(efficiency > 0f){
                progress += getProgressIncrease(craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);
                totalProgress += warmup * delta();

                float maxAdd = liquidCapacity - liquids.get(out.liquid);
                if(maxAdd > 0f){
                    liquids.add(out.liquid, Math.min(maxAdd, out.amount * edelta()));
                }

                if(progress >= 1f){
                    progress %= 1f;
                }
            }else{
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            dumpLiquid(out.liquid, 2f);
        }

        @Override
        public boolean shouldAmbientSound(){
            return getOutputForPlanet(Vars.state != null ? PlanetaryEnvironment.getActivePlanet() : null) != null && efficiency > 0f;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            return false;
        }

        @Override
        public void draw(){
            drawer.draw(this);
        }

        @Override
        public void drawLight(){
            super.drawLight();
            drawer.drawLight(this);
        }
    }
}
