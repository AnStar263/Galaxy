package galaxy.world.systems;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.ui.*;
import mindustry.world.blocks.production.*;

/**
 * Dynamic Lunar Day-Night Cycle & Ambient Temperature system exclusively for Taiyin (Moon).
 * - Never affects vanilla planets (Serpulo / Erekir) or non-Moon maps.
 * - Day-night cycle (8 min) smoothly drives ambient lighting & solar efficiency (160% day -> 0% night).
 * - Ambient temperature (~ -175°C to +135°C) follows diurnal solar heating with smooth random
 *   per-day & sub-day variation (never fixed to the same value at the same time on different days).
 * - Currently affects Water Extractor efficiency on Moon: higher temperature -> higher efficiency.
 */
public class LunarDayNightSystem{
    /** Full lunar day-night cycle duration: 8 minutes (480s = 28,800 ticks at 60 TPS). */
    public static final float CYCLE_SECONDS = 480f;
    public static final double CYCLE_TICKS = CYCLE_SECONDS * 60.0;

    /** Start new maps at early bright lunar morning (~18% of cycle) so landing is never dark. */
    public static final double START_OFFSET_TICKS = CYCLE_TICKS * 0.18;

    /** Phase boundaries within [0, 1). */
    public static final float DAWN_END = 0.12f;   // 0.00 - 0.12: Dawn (~58s)
    public static final float DAY_END = 0.56f;    // 0.12 - 0.56: Lunar Day (~3m31s)
    public static final float DUSK_END = 0.68f;   // 0.56 - 0.68: Dusk (~58s)
                                                  // 0.68 - 1.00: Lunar Night (~2m34s)

    /** Maximum darkness alpha during lunar night (leaves terrain dimly readable by earthshine). */
    public static final float MAX_NIGHT_ALPHA = 0.84f;
    /** Peak vacuum sunlight solar multiplier during lunar day. */
    public static final float PEAK_SOLAR_MULTIPLIER = 1.60f;

    /** Temperature curve parameters (°C). */
    public static final float BASE_MEAN_TEMP = -25f;
    public static final float BASE_DIURNAL_AMP = 130f; // -155°C base trough .. +105°C base peak
    public static final float TEMP_PEAK_PHASE = 0.38f; // thermal lag slightly past midday
    public static final float MIN_WATER_MULT = 0.15f;
    public static final float MAX_WATER_MULT = 1.85f;

    private static final Color TWILIGHT_COLOR = Color.valueOf("2a1d36");
    private static final Color NIGHT_COLOR = Color.valueOf("081022");
    private static final Color DAY_BAR_COLOR = Color.valueOf("ffd37f");
    private static final Color TWILIGHT_BAR_COLOR = Color.valueOf("f29b6e");
    private static final Color NIGHT_BAR_COLOR = Color.valueOf("7fa8e8");
    private static final Color tmpColor = new Color();

    private static boolean registered = false;
    private static boolean hudAttached = false;
    private static boolean pumpPatched = false;

    /** Randomized per-session seed so temperatures vary unpredictably across days & playthroughs. */
    public static long tempSeed = new Rand().nextLong();

    public static float currentPhase = 0.18f;
    public static float currentDaylight = 1f;
    public static float currentSolarEff = PEAK_SOLAR_MULTIPLIER;
    public static float currentTempC = 20f;
    public static float currentWaterMult = 1.11f;

    public enum Phase{
        dawn("galaxy.cycle.dawn", TWILIGHT_BAR_COLOR),
        day("galaxy.cycle.day", DAY_BAR_COLOR),
        dusk("galaxy.cycle.dusk", TWILIGHT_BAR_COLOR),
        night("galaxy.cycle.night", NIGHT_BAR_COLOR);

        public final String bundleKey;
        public final Color barColor;

        Phase(String bundleKey, Color barColor){
            this.bundleKey = bundleKey;
            this.barColor = barColor;
        }
    }

    public static void init(){
        if(registered) return;
        registered = true;

        patchWaterExtractor();
        Events.run(Trigger.update, LunarDayNightSystem::update);
        Events.on(WorldLoadEvent.class, e -> {
            // Re-roll temperature variation seed on each loaded lunar world
            tempSeed = new Rand(System.nanoTime() ^ (Vars.state != null && Vars.state.map != null ? Vars.state.map.name().hashCode() : 0L)).nextLong();
            update();
        });
        Events.on(ClientLoadEvent.class, e -> attachHud());
    }

    /**
     * Hooks vanilla Water Extractor so its efficiency scales with Lunar ambient temperature
     * ONLY while playing on Taiyin (Moon). Vanilla planets remain 100% untouched (scale = 1.0f).
     */
    public static void patchWaterExtractor(){
        if(pumpPatched || !(Blocks.waterExtractor instanceof SolidPump we)) return;
        pumpPatched = true;
        we.buildType = () -> we.new SolidPumpBuild(){
            @Override
            public float efficiencyScale(){
                return super.efficiencyScale() * waterExtractorMultiplier();
            }
        };
    }

    /** True only during active gameplay on GalaxyPlanets.moon (never in editor, never on vanilla planets). */
    public static boolean isMoonActive(){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()) return false;
        return Vars.state.getPlanet() == GalaxyPlanets.moon;
    }

    /** Live Water Extractor efficiency multiplier: 1.0f on vanilla planets, temperature-scaled on Moon. */
    public static float waterExtractorMultiplier(){
        return isMoonActive() ? currentWaterMult : 1f;
    }

    /** Smooth monotonic mapping: higher lunar temperature -> higher Water Extractor efficiency. */
    public static float computeWaterMultiplier(float tempC){
        float raw = 1f + (tempC >= 0f ? tempC * 0.0056f : tempC * 0.0047f);
        return Mathf.clamp(raw, MIN_WATER_MULT, MAX_WATER_MULT);
    }

    /** Deterministic smooth noise sample for a given integer slot in [-amp, +amp]. */
    private static float hashOffset(long seed, long slot, float amp){
        long h = seed ^ (slot * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h = h ^ (h >>> 31);
        float u = ((h >>> 40) & 0xFFFFFFL) / (float)0x1000000L; // [0, 1)
        return (u * 2f - 1f) * amp;
    }

    /** Smoothly interpolated random drift across integer slots (zero sudden jumps). */
    private static float smoothRandomDrift(long seed, double coord, float amp){
        long i0 = (long)Math.floor(coord);
        float frac = (float)(coord - i0);
        float t = Interp.smooth.apply(frac);
        float v0 = hashOffset(seed, i0, amp);
        float v1 = hashOffset(seed, i0 + 1L, amp);
        return Mathf.lerp(v0, v1, t);
    }

    /** Computes lunar ambient temperature (°C) at a given continuous day coordinate. */
    public static float computeTemperatureC(double totalDays, float phase, long seed){
        float diurnal = BASE_MEAN_TEMP + BASE_DIURNAL_AMP * Mathf.cos((phase - TEMP_PEAK_PHASE) * Mathf.PI2);
        // Per-day random offset (±26°C) + smoother sub-day fluctuation (±12°C)
        // Ensures the same time of day on different days never repeats the exact same temperature
        float dailyOffset = smoothRandomDrift(seed, totalDays, 26f);
        float subDayOffset = smoothRandomDrift(seed ^ 0x517CC1B727220A95L, totalDays * 3.0, 12f);
        return Mathf.clamp(diurnal + dailyOffset + subDayOffset, -195f, 145f);
    }

    public static void update(){
        if(!isMoonActive()) return;

        double totalTicks = Vars.state.tick + START_OFFSET_TICKS;
        if(totalTicks < 0) totalTicks = 0;
        double totalDays = totalTicks / CYCLE_TICKS;
        double cyclePos = totalTicks % CYCLE_TICKS;
        float p = (float)(cyclePos / CYCLE_TICKS);
        currentPhase = p;

        // 1. Day-Night lighting & solar multiplier
        float daylight;
        float twilightMix;
        if(p < DAWN_END){
            float t = p / DAWN_END;
            daylight = Interp.smooth.apply(t);
            twilightMix = Mathf.sin(t * Mathf.PI);
        }else if(p < DAY_END){
            daylight = 1f;
            twilightMix = 0f;
        }else if(p < DUSK_END){
            float t = (p - DAY_END) / (DUSK_END - DAY_END);
            daylight = 1f - Interp.smooth.apply(t);
            twilightMix = Mathf.sin(t * Mathf.PI);
        }else{
            daylight = 0f;
            twilightMix = 0f;
        }

        currentDaylight = daylight;
        float alpha = (1f - daylight) * MAX_NIGHT_ALPHA;

        tmpColor.set(NIGHT_COLOR).lerp(TWILIGHT_COLOR, twilightMix * 0.65f);
        tmpColor.a = alpha;

        Vars.state.rules.lighting = true;
        Vars.state.rules.ambientLight.set(tmpColor);

        currentSolarEff = PEAK_SOLAR_MULTIPLIER * daylight;
        if(daylight <= 0.001f){
            Vars.state.rules.solarMultiplier = 0f;
        }else{
            float lightFactor = Math.max(0.05f, 1f - alpha);
            Vars.state.rules.solarMultiplier = currentSolarEff / lightFactor;
        }

        // 2. Ambient lunar temperature & Water Extractor efficiency scaling
        currentTempC = computeTemperatureC(totalDays, p, tempSeed);
        currentWaterMult = computeWaterMultiplier(currentTempC);
    }

    public static Phase getPhase(){
        if(currentPhase < DAWN_END) return Phase.dawn;
        if(currentPhase < DAY_END) return Phase.day;
        if(currentPhase < DUSK_END) return Phase.dusk;
        return Phase.night;
    }

    /** Remaining seconds until the next phase boundary. */
    public static float secondsToNextPhase(){
        float next;
        if(currentPhase < DAWN_END) next = DAWN_END;
        else if(currentPhase < DAY_END) next = DAY_END;
        else if(currentPhase < DUSK_END) next = DUSK_END;
        else next = 1f;
        return Math.max(0f, (next - currentPhase) * CYCLE_SECONDS);
    }

    /** Progress [0, 1] inside the current phase for the HUD bar. */
    public static float phaseProgress(){
        if(currentPhase < DAWN_END) return currentPhase / DAWN_END;
        if(currentPhase < DAY_END) return (currentPhase - DAWN_END) / (DAY_END - DAWN_END);
        if(currentPhase < DUSK_END) return (currentPhase - DAY_END) / (DUSK_END - DAY_END);
        return (currentPhase - DUSK_END) / (1f - DUSK_END);
    }

    private static String tempColorHex(float tempC){
        if(tempC >= 60f) return "#ff9f68";
        if(tempC >= 10f) return "#ffd37f";
        if(tempC >= -40f) return "#d8e8f8";
        return "#7fc8ff";
    }

    private static void attachHud(){
        if(hudAttached || Vars.headless || Vars.ui == null || Vars.ui.hudGroup == null) return;
        hudAttached = true;

        Table wavesTable = Vars.ui.hudGroup.find("waves");
        Table container = new Table(Tex.pane);
        container.margin(6f, 10f, 6f, 10f);
        container.left();

        // Row 1: Lunar Day-Night Phase + Countdown | Live Solar Efficiency
        container.table(top -> {
            top.left();
            top.label(() -> {
                Phase ph = getPhase();
                String phaseName = Core.bundle.get(ph.bundleKey);
                int secs = Mathf.ceil(secondsToNextPhase());
                int m = secs / 60;
                int s = secs % 60;
                return "[#" + ph.barColor + "]" + phaseName + "[] [lightgray]" + m + ":" + (s < 10 ? "0" : "") + s;
            }).left().growX();

            top.label(() -> {
                int pct = Math.round(currentSolarEff * 100f);
                String col = pct > 0 ? "[#ffd37f]" : "[lightgray]";
                return col + Core.bundle.get("galaxy.cycle.solar") + " " + pct + "%";
            }).right().padLeft(10f);
        }).growX().row();

        // Row 2: Ambient Lunar Temperature | Live Water Extractor Efficiency Factor
        container.table(mid -> {
            mid.left();
            mid.label(() -> {
                int tInt = Math.round(currentTempC);
                String sign = tInt > 0 ? "+" : "";
                return "[" + tempColorHex(currentTempC) + "]" + Core.bundle.get("galaxy.temp.label") + " " + sign + tInt + "°C";
            }).left().growX();

            mid.label(() -> {
                int wpct = Math.round(currentWaterMult * 100f);
                String col = wpct >= 100 ? "[#88d4ff]" : "[#a8b4c8]";
                return col + Core.bundle.get("galaxy.temp.water") + " " + wpct + "%";
            }).right().padLeft(10f);
        }).growX().padTop(2f).row();

        // Row 3: Planetary Gravity | Surface Atmospheric Pressure (effects pending)
        container.table(phys -> {
            phys.left();
            phys.label(() -> "[#c7d5e8]" + Core.bundle.get("galaxy.gravity.label") + " " +
                PlanetaryGravitySystem.formatGravity(PlanetaryGravitySystem.currentGravity)
            ).left().growX();

            phys.label(() -> "[#b0b8cc]" + Core.bundle.get("galaxy.pressure.label") + " " +
                PlanetaryAtmosphereSystem.formatPressureAtm(PlanetaryAtmosphereSystem.currentPressureAtm)
            ).right().padLeft(10f);
        }).growX().padTop(2f).row();

        // Row 4: Compact Cycle Progress Bar
        container.add(new Bar(
            () -> "",
            () -> getPhase().barColor,
            LunarDayNightSystem::phaseProgress
        )).height(6f).growX().padTop(4f);

        if(wavesTable != null){
            wavesTable.row();
            wavesTable.collapser(container, true, () -> isMoonActive() && Vars.ui.hudfrag.shown)
                .fillX().left().padTop(4f);
        }else{
            Vars.ui.hudGroup.fill(t -> {
                t.top().left().marginTop(120f).marginLeft(4f);
                t.visible(() -> isMoonActive() && Vars.ui.hudfrag.shown);
                t.add(container).width(240f);
            });
        }
    }
}
