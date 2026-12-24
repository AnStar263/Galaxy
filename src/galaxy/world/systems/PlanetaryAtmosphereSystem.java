package galaxy.world.systems;

import arc.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.type.*;

/**
 * Planetary Atmospheric Pressure System.
 * - Earth sea-level standard atmospheric pressure is 1.0 atm (101,325 Pa) and is the default for all
 *   vanilla/unregistered planets with zero gameplay impact.
 * - Taiyin (Moon) uses real lunar exosphere measurements (NASA Moon Fact Sheet / Apollo 17 LACE):
 *   surface pressure ~3e-15 atm (~3e-10 Pa, ultra-high vacuum).
 * - Gameplay effects include spacecraft orbital/reentry physics, atmospheric concentrators, and Lithography Machine efficiency.
 */
public class PlanetaryAtmosphereSystem{
    /** Earth standard sea-level atmospheric pressure (1.0 atm). */
    public static final double EARTH_PRESSURE_ATM = 1.0;
    /** Standard atmosphere in Pascals (1 atm = 101,325 Pa). */
    public static final double PA_PER_ATM = 101325.0;
    /**
     * Real lunar surface atmospheric pressure (exosphere) in atm:
     * ~3 x 10^-15 atm (~3 x 10^-10 Pa, NASA Moon Fact Sheet).
     */
    public static final double MOON_PRESSURE_ATM = 3.0e-15;

    /** Registry mapping planets to surface atmospheric pressure in atm (Earth = 1.0). */
    private static final ObjectMap<Planet, Double> planetPressures = new ObjectMap<>();
    /** Optional explicit overrides for whether a planet's natural atmosphere contains ozone. */
    private static final ObjectMap<Planet, Boolean> planetOzoneOverrides = new ObjectMap<>();
    private static boolean registered = false;

    /** Live surface atmospheric pressure (in atm) for the currently active world. */
    public static double currentPressureAtm = EARTH_PRESSURE_ATM;

    public static void init(){
        if(registered) return;
        registered = true;

        registerDefaults();

        Events.on(WorldLoadEvent.class, e -> update());
        Events.run(Trigger.update, PlanetaryAtmosphereSystem::update);
    }

    /** Registers built-in planetary atmospheric pressure definitions. Unregistered planets default to Earth (1.0 atm). */
    public static void registerDefaults(){
        if(GalaxyPlanets.moon != null){
            setPlanetPressureAtm(GalaxyPlanets.moon, MOON_PRESSURE_ATM);
        }
    }

    /** Registers or overrides a planet's surface atmospheric pressure in atm (Earth = 1.0). */
    public static void setPlanetPressureAtm(Planet planet, double pressureAtm){
        if(planet == null) return;
        planetPressures.put(planet, Math.max(0.0, pressureAtm));
    }

    /** Returns surface atmospheric pressure in atm for a given planet. Vanilla/unknown planets return 1.0 atm. */
    public static double getPressureAtm(Planet planet){
        if(planet == null) return EARTH_PRESSURE_ATM;
        Double val = planetPressures.get(planet);
        return val != null ? val : EARTH_PRESSURE_ATM;
    }

    /** Returns surface atmospheric pressure in Pascals (Pa) for a given planet. */
    public static double getPressurePa(Planet planet){
        return getPressureAtm(planet) * PA_PER_ATM;
    }

    /** Returns live surface atmospheric pressure (atm) for the active world (1.0 outside active gameplay or on vanilla planets). */
    public static double getCurrentPressureAtm(){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()){
            return EARTH_PRESSURE_ATM;
        }
        return getPressureAtm(PlanetaryEnvironment.getActivePlanet());
    }

    /** Explicitly overrides whether a planet's natural atmosphere contains ozone. */
    public static void setPlanetHasOzone(@Nullable Planet planet, boolean hasOzone){
        if(planet == null) return;
        planetOzoneOverrides.put(planet, hasOzone);
    }

    /**
     * Returns true if the given planet's natural atmosphere contains ozone.
     * Defaults to inspecting {@link galaxy.world.blocks.production.PlanetaryAtmosphericConcentrator}'s
     * planetary gas composition (Serpulo: true; Erekir &amp; Taiyin/vacuum: false).
     */
    public static boolean hasOzoneAtmosphere(@Nullable Planet planet){
        if(planet == null) return false;
        Boolean override = planetOzoneOverrides.get(planet);
        if(override != null) return override;
        LiquidStack[] gases = galaxy.world.blocks.production.PlanetaryAtmosphericConcentrator.getOutputsForPlanet(planet);
        if(gases == null) return false;
        for(LiquidStack stack : gases){
            if(stack != null && stack.liquid == Liquids.ozone && stack.amount > 0f){
                return true;
            }
        }
        return false;
    }

    /** True only during active non-editor gameplay on a planet whose atmosphere contains ozone (never in space). */
    public static boolean isCurrentPlanetOzone(){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()) return false;
        if(galaxy.spacecraft.system.SpacecraftSpaceSceneSystem.isInSpaceScene()) return false;
        return hasOzoneAtmosphere(PlanetaryEnvironment.getActivePlanet());
    }

    /** Whether atmospheric pressure currently applies gameplay modifiers (spacecraft, concentrators & lithography efficiency). */
    public static boolean hasActiveEffect(){
        return true;
    }

    public static void update(){
        currentPressureAtm = getCurrentPressureAtm();
    }

    /** Formats atmospheric pressure cleanly for HUD display (ASCII-safe for Mindustry fonts). */
    public static String formatPressureAtm(double atm){
        if(atm <= 0.0){
            return "0 atm";
        }
        if(Math.abs(atm - EARTH_PRESSURE_ATM) < 1e-6){
            return "1 atm";
        }
        if(atm >= 0.01 && atm < 1000.0){
            return Strings.autoFixed((float)atm, 2) + " atm";
        }
        int exp = (int)Math.floor(Math.log10(atm));
        double mantissa = atm / Math.pow(10.0, exp);
        String mStr;
        if(Math.abs(mantissa - Math.round(mantissa)) < 0.05){
            mStr = String.valueOf(Math.round(mantissa));
        }else{
            mStr = Strings.autoFixed((float)mantissa, 1);
        }
        return mStr + "e" + exp + " atm";
    }
}
