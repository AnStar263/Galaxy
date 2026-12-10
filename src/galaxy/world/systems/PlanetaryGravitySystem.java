package galaxy.world.systems;

import arc.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.type.*;

/**
 * Planetary Gravity System.
 * - Earth standard gravity is 1.0g (9.80665 m/s^2) and is the default for all vanilla/unregistered planets
 *   with zero gameplay impact.
 * - Taiyin (Moon) has lunar surface gravity = 1/6 g (~0.1667g, ~1.622 m/s^2).
 * - Gameplay effects are currently pending (no active modifications to units, bullets, or blocks yet);
 *   this system provides the canonical registry, live state tracking, HUD formatting, and extension hooks.
 */
public class PlanetaryGravitySystem{
    /** Earth standard surface gravity relative baseline (1.0g). */
    public static final float EARTH_GRAVITY = 1.0f;
    /** Earth standard gravitational acceleration in m/s^2. */
    public static final float EARTH_ACCEL_MS2 = 9.80665f;
    /** Lunar surface gravity relative to Earth: 1/6 g (~0.1667g). */
    public static final float MOON_GRAVITY = 1.0f / 6.0f;

    /** Registry mapping planets to relative gravity (Earth = 1.0f). */
    private static final ObjectMap<Planet, Float> planetGravities = new ObjectMap<>();
    private static boolean registered = false;

    /** Live relative gravity (in Earth g) for the currently active world. */
    public static float currentGravity = EARTH_GRAVITY;

    public static void init(){
        if(registered) return;
        registered = true;

        registerDefaults();

        Events.on(WorldLoadEvent.class, e -> update());
        Events.run(Trigger.update, PlanetaryGravitySystem::update);
    }

    /** Registers built-in planetary gravity definitions. Unregistered planets default to Earth (1.0g). */
    public static void registerDefaults(){
        if(GalaxyPlanets.moon != null){
            setPlanetGravity(GalaxyPlanets.moon, MOON_GRAVITY);
        }
    }

    /** Registers or overrides a planet's relative gravity (Earth = 1.0f). */
    public static void setPlanetGravity(Planet planet, float relativeGravity){
        if(planet == null) return;
        planetGravities.put(planet, Math.max(0f, relativeGravity));
    }

    /** Returns the relative gravity (Earth = 1.0f) for a given planet. Vanilla/unknown planets return 1.0f. */
    public static float getGravity(Planet planet){
        if(planet == null) return EARTH_GRAVITY;
        Float val = planetGravities.get(planet);
        return val != null ? val : EARTH_GRAVITY;
    }

    /** Returns the live relative gravity for the active game world (1.0f outside active gameplay or on vanilla planets). */
    public static float getCurrentGravity(){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()){
            return EARTH_GRAVITY;
        }
        return getGravity(Vars.state.getPlanet());
    }

    /** Returns surface gravitational acceleration in m/s^2 for a planet. */
    public static float getSurfaceAcceleration(Planet planet){
        return getGravity(planet) * EARTH_ACCEL_MS2;
    }

    /**
     * Whether gravity currently applies gameplay modifiers.
     * Reserved as false while gameplay effects are pending ("影响暂定").
     */
    public static boolean hasActiveEffect(){
        return false;
    }

    public static void update(){
        currentGravity = getCurrentGravity();
    }

    /** Formats a relative gravity value cleanly for HUD display (ASCII-safe for Mindustry fonts). */
    public static String formatGravity(float relativeGravity){
        if(Math.abs(relativeGravity - MOON_GRAVITY) < 0.002f){
            return "1/6g";
        }
        if(Math.abs(relativeGravity - EARTH_GRAVITY) < 0.001f){
            return "1g";
        }
        return Strings.autoFixed(relativeGravity, 2) + "g";
    }
}
