package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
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
 * Output gases depend on the active planet:
 * - Taiyin (Moon): ultra-high vacuum (~3e-15 atm) -> outputs NOTHING.
 * - Serpulo: Earth-like atmosphere -> outputs BOTH Nitrogen (16/s) and Ozone (4/s) simultaneously
 *   through rotatable opposite sides (relative directions 1 &amp; 3, matching Electrolyzer);
 *   continues operating as long as either gas buffer has space.
 * - Erekir: Nitrogen (16/s, matching native atmosphere, outputs on all 4 sides).
 * - Custom / third-party planets: vacuum (&lt; 0.001 atm) -> nothing;
 *   otherwise Nitrogen scaled by surface atmospheric pressure (clamped 0.1x..2.0x).
 */
public class PlanetaryAtmosphericConcentrator extends HeatCrafter{
    private static final int MAX_DYNAMIC_BARS = 4;
    private static final Color PORT_RIM_COLOR = Color.valueOf("3a3c47");
    private static final Color PORT_INNER_DARK = Color.valueOf("23252d");

    private static final ObjectMap<Planet, LiquidStack[]> planetGasMap = new ObjectMap<>();
    private static final ObjectSet<Planet> vacuumPlanets = new ObjectSet<>();
    private static boolean defaultsRegistered = false;

    public PlanetaryAtmosphericConcentrator(String name){
        super(name);
        hasItems = false;
        hasLiquids = true;
        hasPower = true;
        outputsLiquid = true;
        rotate = true;
        rotateDraw = false;
        quickRotate = true;
        invertFlip = true;
        dumpExtraLiquid = true;
        update = true;
        solid = true;

        // Placeholder craftTime / heat settings matching vanilla Erekir Atmospheric Concentrator
        craftTime = 80f;
        heatRequirement = 24f;
        overheatScale = 1f;
        maxEfficiency = 1f;
        outputLiquids = LiquidStack.with(
            Liquids.nitrogen, 16f / 60f,
            Liquids.ozone, 4f / 60f
        );
        liquidOutputDirections = new int[]{1, 3};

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
            new DrawDynamicGasOutlets(),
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
            registerPlanetGases(
                Planets.serpulo,
                new LiquidStack(Liquids.nitrogen, 16f / 60f),
                new LiquidStack(Liquids.ozone, 4f / 60f)
            );
        }
        if(Planets.erekir != null){
            registerPlanetGas(Planets.erekir, Liquids.nitrogen, 16f / 60f);
        }
        if(GalaxyPlanets.moon != null){
            registerVacuumPlanet(GalaxyPlanets.moon);
        }
    }

    /** Registers or overrides a single gas collected per tick on a specific planet. */
    public static void registerPlanetGas(@Nullable Planet planet, @Nullable Liquid gas, float amountPerTick){
        if(planet == null) return;
        if(gas == null || amountPerTick <= 0f){
            registerVacuumPlanet(planet);
            return;
        }
        vacuumPlanets.remove(planet);
        planetGasMap.put(planet, new LiquidStack[]{new LiquidStack(gas, amountPerTick)});
    }

    /** Registers or overrides one or more gases collected per tick on a specific planet. */
    public static void registerPlanetGases(@Nullable Planet planet, @Nullable LiquidStack... gases){
        if(planet == null) return;
        if(gases == null || gases.length == 0){
            registerVacuumPlanet(planet);
            return;
        }
        Seq<LiquidStack> valid = new Seq<>(gases.length);
        for(LiquidStack s : gases){
            if(s != null && s.liquid != null && s.amount > 0f){
                valid.add(s);
            }
        }
        if(valid.isEmpty()){
            registerVacuumPlanet(planet);
            return;
        }
        vacuumPlanets.remove(planet);
        planetGasMap.put(planet, valid.toArray(LiquidStack.class));
    }

    /** Marks a planet as airless/vacuum so the collector outputs nothing there. */
    public static void registerVacuumPlanet(@Nullable Planet planet){
        if(planet == null) return;
        planetGasMap.remove(planet);
        vacuumPlanets.add(planet);
    }

    /** Resolves all gas output stacks for the given planet, or null in vacuum. */
    public static @Nullable LiquidStack[] getOutputsForPlanet(@Nullable Planet planet){
        registerDefaults();
        if(planet == null) return null;
        if(vacuumPlanets.contains(planet)) return null;
        LiquidStack[] mapped = planetGasMap.get(planet);
        if(mapped != null) return mapped;

        double atmo = PlanetaryAtmosphereSystem.getPressureAtm(planet);
        if(atmo < 0.001) return null;
        float scale = Mathf.clamp((float)Math.min(2.0, atmo), 0.1f, 2.0f);
        return new LiquidStack[]{new LiquidStack(Liquids.nitrogen, (16f / 60f) * scale)};
    }

    /** Resolves the primary gas output stack for the given planet, or null in vacuum. */
    public static @Nullable LiquidStack getOutputForPlanet(@Nullable Planet planet){
        LiquidStack[] outs = getOutputsForPlanet(planet);
        return (outs != null && outs.length > 0) ? outs[0] : null;
    }

    public static @Nullable LiquidStack[] getCurrentOutputs(){
        Planet p = (Vars.state != null && Vars.state.isGame()) ? PlanetaryEnvironment.getActivePlanet() : null;
        return getOutputsForPlanet(p);
    }

    public static @Nullable LiquidStack getCurrentOutput(){
        LiquidStack[] outs = getCurrentOutputs();
        return (outs != null && outs.length > 0) ? outs[0] : null;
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
    public boolean rotatedOutput(int fromX, int fromY, Tile destination){
        if(!(destination.build instanceof Conduit.ConduitBuild)) return false;
        LiquidStack[] outs = getCurrentOutputs();
        if(outs == null || outs.length <= 1) return false;

        Building crafter = Vars.world.build(fromX, fromY);
        if(crafter == null) return false;
        int relative = Mathf.mod(crafter.relativeTo(destination) - crafter.rotation, 4);
        for(int i = 0; i < outs.length; i++){
            int dir = i < liquidOutputDirections.length ? liquidOutputDirections[i] : -1;
            if(dir == -1 || dir == relative) return false;
        }
        return true;
    }

    @Override
    public void drawOverlay(float x, float y, int rotation){
        LiquidStack[] outs = getCurrentOutputs();
        if(outs == null || outs.length <= 1) return;
        float dist = size * Vars.tilesize / 2f + 4f;
        for(int i = 0; i < outs.length; i++){
            int dir = i < liquidOutputDirections.length ? liquidOutputDirections[i] : -1;
            if(dir != -1){
                int side = (dir + rotation) & 3;
                Draw.rect(
                    outs[i].liquid.fullIcon,
                    x + Geometry.d4x(side) * dist,
                    y + Geometry.d4y(side) * dist,
                    8f, 8f
                );
            }
        }
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("liquid");
        if(outputLiquids != null){
            for(LiquidStack s : outputLiquids){
                removeBar("liquid-" + s.liquid.name);
            }
        }
        removeBar("liquid-nitrogen");
        removeBar("liquid-ozone");

        for(int slot = 0; slot < MAX_DYNAMIC_BARS; slot++){
            final int idx = slot;
            addBar("galaxy-planet-gas-" + idx, (PlanetaryAtmosphericConcentratorBuild entity) -> {
                LiquidStack[] outs = getCurrentOutputs();
                if(outs == null || outs.length == 0){
                    if(idx != 0) return null;
                    return new Bar(
                        () -> Core.bundle != null && Core.bundle.has("bar.galaxy.vacuum-no-gas")
                            ? Core.bundle.get("bar.galaxy.vacuum-no-gas")
                            : "Vacuum (No Gas)",
                        () -> Color.darkGray,
                        () -> 0f
                    );
                }
                if(idx >= outs.length) return null;
                Liquid liq = outs[idx].liquid;
                return new Bar(
                    () -> liq.localizedName,
                    liq::barColor,
                    () -> entity.liquids == null ? 0f : entity.liquids.get(liq) / Math.max(1f, liquidCapacity)
                );
            });
        }
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.remove(Stat.output);
        stats.add(Stat.output, table -> {
            Planet cur = (Vars.state != null && Vars.state.isGame()) ? PlanetaryEnvironment.getActivePlanet() : null;
            LiquidStack[] curOuts = cur != null ? getOutputsForPlanet(cur) : null;
            if(cur != null && (curOuts == null || curOuts.length == 0)){
                table.add(Core.bundle != null && Core.bundle.has("galaxy.planet-gas.vacuum")
                    ? Core.bundle.get("galaxy.planet-gas.vacuum")
                    : "Vacuum: No atmospheric gas");
            }else if(curOuts != null && curOuts.length > 0){
                StatValues.liquids(1f, curOuts).display(table);
            }else{
                table.add(Core.bundle != null && Core.bundle.has("stat.galaxy.planet-gas.dynamic")
                    ? Core.bundle.get("stat.galaxy.planet-gas.dynamic")
                    : "Depends on planet atmosphere (Vacuum: none; Serpulo: Nitrogen 16/s + Ozone 4/s; Erekir: Nitrogen 16/s)");
            }
        });
    }

    /** Liquid chamber tile(s) drawn only when the active planet actually yields atmospheric gas. */
    public static class DrawDynamicGasTile extends DrawBlock{
        public final float padding;

        public DrawDynamicGasTile(float padding){
            this.padding = padding;
        }

        @Override
        public void draw(Building build){
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length == 0 || build.liquids == null) return;
            float cap = Math.max(1f, build.block.liquidCapacity);
            if(outs.length == 1){
                float amt = build.liquids.get(outs[0].liquid);
                if(amt <= 0.001f) return;
                LiquidBlock.drawTiledFrames(
                    build.block.size, build.x, build.y,
                    padding, padding, padding, padding,
                    outs[0].liquid, amt / cap
                );
                return;
            }

            // Dual-gas chamber split cleanly along the centerline toward each opposite outlet port
            float half = build.block.size * Vars.tilesize * 0.5f;
            PlanetaryAtmosphericConcentrator pac = build.block instanceof PlanetaryAtmosphericConcentrator p ? p : null;
            for(int i = 0; i < Math.min(2, outs.length); i++){
                float amt = build.liquids.get(outs[i].liquid);
                if(amt <= 0.001f) continue;
                int rel = (pac != null && i < pac.liquidOutputDirections.length) ? pac.liquidOutputDirections[i] : (i == 0 ? 1 : 3);
                int side = (rel + build.rotation) & 3;
                float pL = side == 0 ? half : padding;
                float pR = side == 2 ? half : padding;
                float pT = side == 3 ? half : padding;
                float pB = side == 1 ? half : padding;
                LiquidBlock.drawTiledFrames(
                    build.block.size, build.x, build.y,
                    pL, pR, pT, pB,
                    outs[i].liquid, amt / cap
                );
            }
        }
    }

    /** Colored directional gas outlet ports shown on multi-gas planets (both built and in placement plans). */
    public static class DrawDynamicGasOutlets extends DrawBlock{
        @Override
        public void draw(Building build){
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length <= 1) return;
            PlanetaryAtmosphericConcentrator pac = build.block instanceof PlanetaryAtmosphericConcentrator p ? p : null;
            if(pac == null) return;

            float half = build.block.size * Vars.tilesize * 0.5f;
            float cap = Math.max(1f, build.block.liquidCapacity);
            for(int i = 0; i < outs.length; i++){
                int rel = i < pac.liquidOutputDirections.length ? pac.liquidOutputDirections[i] : -1;
                if(rel < 0) continue;
                int side = (rel + build.rotation) & 3;
                float fill = build.liquids != null ? Mathf.clamp(build.liquids.get(outs[i].liquid) / cap) : 0f;
                drawOutletPort(build.x, build.y, half, side, outs[i].liquid.color, build.warmup(), fill, 1f);
            }
            Draw.reset();
        }

        @Override
        public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length <= 1) return;
            PlanetaryAtmosphericConcentrator pac = block instanceof PlanetaryAtmosphericConcentrator p ? p : null;
            if(pac == null) return;

            float half = block.size * Vars.tilesize * 0.5f;
            float pa = Draw.getColorAlpha();
            for(int i = 0; i < outs.length; i++){
                int rel = i < pac.liquidOutputDirections.length ? pac.liquidOutputDirections[i] : -1;
                if(rel < 0) continue;
                int side = (rel + plan.rotation) & 3;
                drawOutletPort(plan.drawx(), plan.drawy(), half, side, outs[i].liquid.color, 0f, 0.5f, pa);
            }
            Draw.color(Color.white, pa);
        }

        private static void drawOutletPort(float cx, float cy, float half, int side, Color gasColor, float warmup, float fill, float alphaMul){
            float ox = Geometry.d4x(side) * (half - 1.35f);
            float oy = Geometry.d4y(side) * (half - 1.35f);
            boolean horiz = (side & 1) == 1;

            float rimW = horiz ? 7.2f : 2.7f;
            float rimH = horiz ? 2.7f : 7.2f;
            Draw.color(PORT_RIM_COLOR, alphaMul);
            Fill.rect(cx + ox, cy + oy, rimW, rimH);

            float slotW = horiz ? 5.6f : 1.7f;
            float slotH = horiz ? 1.7f : 5.6f;
            Draw.color(PORT_INNER_DARK, alphaMul);
            Fill.rect(cx + ox, cy + oy, slotW, slotH);

            float glow = Mathf.clamp(0.72f + 0.28f * Math.max(warmup, fill));
            float gasW = horiz ? 5.0f : 1.3f;
            float gasH = horiz ? 1.3f : 5.0f;
            Draw.color(gasColor, glow * alphaMul);
            Fill.rect(cx + ox, cy + oy, gasW, gasH);

            if(warmup > 0.05f){
                float hiW = horiz ? 2.8f : 0.65f;
                float hiH = horiz ? 0.65f : 2.8f;
                Draw.color(Color.white, 0.42f * warmup * alphaMul);
                Fill.rect(cx + ox, cy + oy, hiW, hiH);
            }
        }
    }

    /** Swirling atmospheric vapor particles tinted to the planet's collected gas(es) (silent in vacuum). */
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
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length == 0) return;
            if(outs.length == 1){
                color = outs[0].liquid.color;
                super.draw(build);
                return;
            }
            if(build.warmup() <= 0f) return;

            float a = alpha * build.warmup();
            float base = Time.time / particleLife;
            Draw.blend(blending);
            rand.setSeed(build.id);
            for(int i = 0; i < particles; i++){
                Liquid liq = (i % 3 == 0) ? outs[1].liquid : outs[0].liquid;
                float fin = (rand.random(2f) + base) % 1f;
                if(reverse) fin = 1f - fin;
                float fout = 1f - fin;
                float angle = rand.random(360f) + (Time.time / rotateScl) % 360f;
                float len = particleRad * particleInterp.apply(fout);

                Draw.color(liq.color, a * (1f - Mathf.curve(fin, 1f - fadeMargin)));
                Fill.circle(
                    build.x + x + Angles.trnsx(angle, len),
                    build.y + y + Angles.trnsy(angle, len),
                    particleSize * particleSizeInterp.apply(fin) * build.warmup()
                );
            }
            Draw.blend();
            Draw.reset();
        }
    }

    public class PlanetaryAtmosphericConcentratorBuild extends HeatCrafterBuild{
        @Override
        public boolean shouldConsume(){
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length == 0 || !enabled) return false;
            if(heatRequirement > 0f && heat <= 0f) return false;
            for(LiquidStack out : outs){
                if(liquids.get(out.liquid) < liquidCapacity - 0.001f){
                    return true;
                }
            }
            return false;
        }

        @Override
        public float getProgressIncrease(float baseTime){
            LiquidStack[] outs = getCurrentOutputs();
            if(outs == null || outs.length == 0) return 0f;
            float ed = edelta();
            if(ed <= 0f) return 0f;
            if(ignoreLiquidFullness){
                return ed / baseTime;
            }
            float max = 0f;
            for(LiquidStack s : outs){
                float value = (liquidCapacity - liquids.get(s.liquid)) / Math.max(0.0001f, scaleOutput(s.amount) * ed);
                max = Math.max(max, value);
            }
            return (ed / baseTime) * Math.min(max, 1f);
        }

        @Override
        public void updateTile(){
            heat = calculateHeat(sideHeat);
            LiquidStack[] outs = getCurrentOutputs();

            if(outs == null || outs.length == 0){
                // Vacuum / airless world: zero gas production
                progress = 0f;
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
                return;
            }

            if(efficiency > 0f){
                progress += getProgressIncrease(craftTime);
                warmup = Mathf.approachDelta(warmup, warmupTarget(), warmupSpeed);
                totalProgress += warmup * delta();

                float ed = edelta();
                for(LiquidStack out : outs){
                    float maxAdd = liquidCapacity - liquids.get(out.liquid);
                    if(maxAdd > 0f){
                        liquids.add(out.liquid, Math.min(maxAdd, out.amount * ed));
                    }
                }

                if(progress >= 1f){
                    progress %= 1f;
                }
            }else{
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
            }

            if(outs.length == 1){
                dumpLiquid(outs[0].liquid, 2f, -1);
            }else{
                for(int i = 0; i < outs.length; i++){
                    int dir = i < liquidOutputDirections.length ? liquidOutputDirections[i] : -1;
                    dumpLiquid(outs[i].liquid, 2f, dir);
                }
            }
        }

        @Override
        public boolean shouldAmbientSound(){
            LiquidStack[] outs = getCurrentOutputs();
            return outs != null && outs.length > 0 && efficiency > 0f;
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
