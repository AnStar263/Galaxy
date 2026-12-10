package galaxy.world.systems;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;

/**
 * Dynamic Lunar Day-Night Cycle system exclusively for Taiyin (Moon).
 * - Never affects vanilla planets (Serpulo / Erekir) or non-Moon maps.
 * - Driven by Vars.state.tick so it pauses automatically, persists in saves, and stays synced.
 * - Smoothly transitions ambient lighting (Dawn -> Lunar Day -> Dusk -> Lunar Night)
 *   and scales solar power output (160% peak lunar day -> 0% deep lunar night).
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

    private static final Color TWILIGHT_COLOR = Color.valueOf("2a1d36");
    private static final Color NIGHT_COLOR = Color.valueOf("081022");
    private static final Color DAY_BAR_COLOR = Color.valueOf("ffd37f");
    private static final Color TWILIGHT_BAR_COLOR = Color.valueOf("f29b6e");
    private static final Color NIGHT_BAR_COLOR = Color.valueOf("7fa8e8");
    private static final Color tmpColor = new Color();

    private static boolean registered = false;
    private static boolean hudAttached = false;

    public static float currentPhase = 0.18f;
    public static float currentDaylight = 1f;
    public static float currentSolarEff = PEAK_SOLAR_MULTIPLIER;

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

        Events.run(Trigger.update, LunarDayNightSystem::update);
        Events.on(WorldLoadEvent.class, e -> update());
        Events.on(ClientLoadEvent.class, e -> attachHud());
    }

    /** True only during active gameplay on GalaxyPlanets.moon (never in editor, never on vanilla planets). */
    public static boolean isMoonActive(){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()) return false;
        return Vars.state.getPlanet() == GalaxyPlanets.moon;
    }

    public static void update(){
        if(!isMoonActive()) return;

        double cyclePos = (Vars.state.tick + START_OFFSET_TICKS) % CYCLE_TICKS;
        if(cyclePos < 0) cyclePos += CYCLE_TICKS;
        float p = (float)(cyclePos / CYCLE_TICKS);
        currentPhase = p;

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

        // Smooth ambient light tint: deep cold blue at lunar night, subtle violet-amber tint at dawn/dusk
        tmpColor.set(NIGHT_COLOR).lerp(TWILIGHT_COLOR, twilightMix * 0.65f);
        tmpColor.a = alpha;

        Vars.state.rules.lighting = true;
        Vars.state.rules.ambientLight.set(tmpColor);

        // Couple solarMultiplier cleanly with SolarGenerator's built-in (1 - ambientLight.a) factor
        // so effective solar output equals PEAK_SOLAR_MULTIPLIER * daylight (160% day -> 0% night)
        currentSolarEff = PEAK_SOLAR_MULTIPLIER * daylight;
        if(daylight <= 0.001f){
            Vars.state.rules.solarMultiplier = 0f;
        }else{
            float lightFactor = Math.max(0.05f, 1f - alpha);
            Vars.state.rules.solarMultiplier = currentSolarEff / lightFactor;
        }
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

    private static void attachHud(){
        if(hudAttached || Vars.headless || Vars.ui == null || Vars.ui.hudGroup == null) return;
        hudAttached = true;

        Table wavesTable = Vars.ui.hudGroup.find("waves");
        Table container = new Table(Tex.pane);
        container.margin(6f, 10f, 6f, 10f);
        container.left();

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
            // Fallback anchor if HUD hierarchy ever changes
            Vars.ui.hudGroup.fill(t -> {
                t.top().left().marginTop(120f).marginLeft(4f);
                t.visible(() -> isMoonActive() && Vars.ui.hudfrag.shown);
                t.add(container).width(240f);
            });
        }
    }
}
