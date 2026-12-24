package galaxy.world.blocks.power;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.blocks.power.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

/**
 * Zero-upkeep lunar diurnal thermal-storage power generator ("Ambient Thermal Storage Generator").
 *
 * <p>Stores heat inside a phase-change thermal core when ambient temperature rises above
 * {@link #chargeThresholdC} (lunar daytime: +25°C .. +135°C) and converts the temperature
 * differential {@code ΔT = T_core - T_ambient} into high-output electricity once ambient
 * temperature drops below {@link #dischargeThresholdC} (lunar dusk/night/dawn: 0°C .. -175°C).
 * On constant-temperature worlds (e.g. Serpulo at 20°C, or scorching worlds with no cold sink),
 * it cleanly stays in zero-output standby without interfering with vanilla planetary mechanics.
 */
public class AmbientThermalGenerator extends PowerGenerator{
    public static final Stat thermalStorageStat = new Stat("galaxy-thermal-storage", StatCat.function);
    public static final Stat tempThresholdsStat = new Stat("galaxy-temp-thresholds", StatCat.function);

    public static final int MODE_STANDBY = 0;
    public static final int MODE_CHARGING = 1;
    public static final int MODE_FULL_STANDBY = 2;
    public static final int MODE_DISCHARGING = 3;
    public static final int MODE_EMPTY = 4;

    /** Ambient temperature (°C) above which the core absorbs and stores heat. */
    public float chargeThresholdC = 25f;
    /** Reference hot ambient temperature (°C) at which daytime thermal charging hits 100% rate. */
    public float chargeFullRefTempC = 105f;
    /** Seconds required to charge from 0% to 100% at {@link #chargeFullRefTempC}. */
    public float fullChargeSeconds = 72f;

    /** Ambient temperature (°C) below which ΔT thermoelectric discharge engages. */
    public float dischargeThresholdC = 0f;
    /** Cold margin (°C below {@link #dischargeThresholdC}) over which output ramps smoothly from 0 -> 1. */
    public float coldRampSpanC = 35f;
    /** Core-to-ambient temperature differential (°C) required for 100% rated output. */
    public float fullOutputDeltaTC = 240f;
    /** Seconds of sustained 100% rated power output stored in a fully charged core. */
    public float fullDischargeSeconds = 260f;
    /** Phase-change thermal core temperature bounds (°C) from depleted to fully charged. */
    public float coreMinTempC = 55f;
    public float coreMaxTempC = 130f;
    /** Stored-heat fraction below which output gently tapers to zero. */
    public float lowHeatTaperThreshold = 0.10f;

    public Color coreEmptyColor = Color.valueOf("7a3c35");
    public Color coreChargeColor = Color.valueOf("ff9c5a");
    public Color coreFullColor = Color.valueOf("feb380");
    public Color coreDischargeColor = Color.valueOf("ffe48f");
    public Color finsChargeColor = Color.valueOf("ffb86c");
    public Color finsDischargeColor = Color.valueOf("7fc8ff");

    public TextureRegion bottomRegion;
    public TextureRegion coreRegion;
    public TextureRegion finsRegion;

    public AmbientThermalGenerator(String name){
        super(name);
        buildType = AmbientThermalGeneratorBuild::new;
        canOverdrive = false;
        hasItems = false;
        hasLiquids = false;
        drawer = new DrawMulti(
            new DrawRegion("-bottom"),
            new DrawDefault()
        );
    }

    /** Resolves current planetary ambient temperature (°C) without affecting non-Moon worlds. */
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

    public static String formatSignedTempC(float tempC){
        int t = Math.round(tempC);
        return (t > 0 ? "+" : "") + t + "°C";
    }

    @Override
    public void load(){
        super.load();
        bottomRegion = Core.atlas.find(name + "-bottom");
        coreRegion = Core.atlas.find(name + "-core");
        finsRegion = Core.atlas.find(name + "-fins");
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(thermalStorageStat, fullDischargeSeconds, StatUnit.seconds);
        stats.add(tempThresholdsStat, Core.bundle.format(
            "galaxy.atg.stat.thresholds",
            formatSignedTempC(chargeThresholdC),
            formatSignedTempC(dischargeThresholdC)
        ));
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("thermal-storage", (AmbientThermalGeneratorBuild b) -> new Bar(
            b::formatThermalBarText,
            b::thermalBarColor,
            () -> b.storedHeat
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        float amb = getAmbientTempC();
        String tempStr = formatSignedTempC(amb);
        String text;
        Color color;
        if(amb > chargeThresholdC){
            text = Core.bundle.format("galaxy.atg.place.charging", tempStr);
            color = coreChargeColor;
        }else if(amb < dischargeThresholdC){
            text = Core.bundle.format("galaxy.atg.place.discharging", tempStr);
            color = finsDischargeColor;
        }else{
            text = Core.bundle.format("galaxy.atg.place.standby", tempStr);
            color = Color.lightGray;
        }
        drawPlaceText(text, x, y, valid ? color : Pal.remove, true);
    }

    public class AmbientThermalGeneratorBuild extends GeneratorBuild{
        /** Normalized thermal energy stored in the phase-change core [0, 1]. */
        public float storedHeat = 0f;
        /** Smooth visual glow accumulators so mode transitions never pop. */
        public float chargeGlow = 0f;
        public float dischargeGlow = 0f;
        /** Telemetry for live HUD bar display. */
        public int activeMode = MODE_STANDBY;
        public float lastChargeRatePct = 0f;
        public float lastDeltaTC = 0f;

        public float coreTemperatureC(){
            return Mathf.lerp(coreMinTempC, coreMaxTempC, Mathf.sqrt(Mathf.clamp(storedHeat, 0f, 1f)));
        }

        public String formatThermalBarText(){
            int pct = Math.round(storedHeat * 100f);
            return switch(activeMode){
                case MODE_CHARGING -> Core.bundle.format("galaxy.atg.bar.charging", pct, Strings.fixed(lastChargeRatePct, 1));
                case MODE_FULL_STANDBY -> Core.bundle.format("galaxy.atg.bar.full", pct);
                case MODE_DISCHARGING -> Core.bundle.format("galaxy.atg.bar.discharging", pct, Math.round(lastDeltaTC));
                case MODE_EMPTY -> Core.bundle.format("galaxy.atg.bar.empty", pct);
                default -> Core.bundle.format("galaxy.atg.bar.standby", pct, formatSignedTempC(getAmbientTempC()));
            };
        }

        public Color thermalBarColor(){
            return switch(activeMode){
                case MODE_CHARGING -> coreChargeColor;
                case MODE_FULL_STANDBY -> coreFullColor;
                case MODE_DISCHARGING -> finsDischargeColor;
                case MODE_EMPTY -> Pal.remove;
                default -> Color.lightGray;
            };
        }

        @Override
        public void updateTile(){
            float dtSec = delta() / 60f;
            float amb = getAmbientTempC();
            lastChargeRatePct = 0f;
            lastDeltaTC = 0f;

            if(!enabled){
                productionEfficiency = 0f;
                activeMode = MODE_STANDBY;
                chargeGlow = Mathf.approachDelta(chargeGlow, 0f, 0.04f);
                dischargeGlow = Mathf.approachDelta(dischargeGlow, 0f, 0.04f);
                return;
            }

            if(amb > chargeThresholdC){
                // Lunar daytime / high-ambient thermal charging phase
                productionEfficiency = 0f;
                float denom = Math.max(1f, chargeFullRefTempC - chargeThresholdC);
                float drive = Mathf.clamp((amb - chargeThresholdC) / denom, 0f, 1f);
                float ratePerSec = drive / Math.max(1f, fullChargeSeconds);

                if(storedHeat < 0.9995f && ratePerSec > 0f){
                    storedHeat = Math.min(1f, storedHeat + ratePerSec * dtSec);
                    activeMode = MODE_CHARGING;
                    lastChargeRatePct = ratePerSec * 100f;
                    chargeGlow = Mathf.approachDelta(chargeGlow, 0.35f + 0.65f * drive, 0.03f);
                }else{
                    storedHeat = 1f;
                    activeMode = MODE_FULL_STANDBY;
                    chargeGlow = Mathf.approachDelta(chargeGlow, 0.25f, 0.02f);
                }
                dischargeGlow = Mathf.approachDelta(dischargeGlow, 0f, 0.04f);
            }else if(amb < dischargeThresholdC){
                // Lunar dusk/night/dawn ΔT thermoelectric discharge phase
                chargeGlow = Mathf.approachDelta(chargeGlow, 0f, 0.04f);
                if(storedHeat > 0.0002f){
                    float coreT = coreTemperatureC();
                    float deltaT = Math.max(0f, coreT - amb);
                    float coldRamp = Mathf.clamp((dischargeThresholdC - amb) / Math.max(1f, coldRampSpanC), 0f, 1f);
                    float dtFactor = Mathf.clamp(deltaT / Math.max(1f, fullOutputDeltaTC), 0f, 1f);
                    float taper = lowHeatTaperThreshold > 0.001f
                        ? Mathf.clamp(storedHeat / lowHeatTaperThreshold, 0f, 1f)
                        : 1f;
                    float eff = Mathf.clamp(coldRamp * dtFactor * taper, 0f, 1f);

                    productionEfficiency = eff;
                    lastDeltaTC = deltaT;
                    activeMode = MODE_DISCHARGING;

                    float drainPerSec = eff / Math.max(1f, fullDischargeSeconds);
                    storedHeat = Math.max(0f, storedHeat - drainPerSec * dtSec);
                    generateTime += delta() * eff;
                    dischargeGlow = Mathf.approachDelta(dischargeGlow, eff, 0.035f);
                }else{
                    storedHeat = 0f;
                    productionEfficiency = 0f;
                    activeMode = MODE_EMPTY;
                    dischargeGlow = Mathf.approachDelta(dischargeGlow, 0f, 0.04f);
                }
            }else{
                // Temperate / neutral deadband (e.g. Serpulo constant 20°C): quiet zero-output standby
                productionEfficiency = 0f;
                activeMode = MODE_STANDBY;
                chargeGlow = Mathf.approachDelta(chargeGlow, 0f, 0.03f);
                dischargeGlow = Mathf.approachDelta(dischargeGlow, 0f, 0.03f);
            }
        }

        @Override
        public void draw(){
            if(bottomRegion != null && bottomRegion.found()){
                Draw.rect(bottomRegion, x, y);
            }

            // 1. Glowing phase-change thermal core fill beneath the main armored aperture
            boolean hasCore = coreRegion != null && coreRegion.found() && (storedHeat > 0.005f || chargeGlow > 0.01f);
            float corePulse = 0.90f + 0.10f * Mathf.sin(Time.time + (id & 0xFF) * 7f, 14f, 1f);
            Color coreCol = Tmp.c1.set(coreEmptyColor).lerp(coreFullColor, Mathf.clamp(storedHeat, 0f, 1f));
            if(hasCore){
                float intensity = Math.max(Mathf.pow(storedHeat, 0.65f), chargeGlow * 0.45f);
                if(chargeGlow > 0.01f){
                    coreCol.lerp(coreChargeColor, Mathf.clamp(chargeGlow * 0.7f, 0f, 0.7f));
                }
                if(dischargeGlow > 0.01f){
                    coreCol.lerp(coreDischargeColor, Mathf.clamp(dischargeGlow * 0.9f, 0f, 0.9f));
                }

                Draw.color(coreCol, Mathf.clamp(intensity * 0.90f * corePulse, 0f, 1f));
                Draw.rect(coreRegion, x, y);
                Draw.color();
            }

            // 2. Main sculpted steel & copper-bus generator housing
            Draw.rect(block.region, x, y);

            // 3 & 4. Additive core bloom & radiator fins shimmer isolated on Layer.blockAdditive
            // (prevents OpenGL blend state leaking onto cached vanilla blocks / power wires)
            float prevZ = Draw.z();
            boolean hasFinsGlow = finsRegion != null && finsRegion.found()
                && (dischargeGlow > 0.01f || chargeGlow > 0.01f);
            if(hasCore || hasFinsGlow){
                Draw.z(Layer.blockAdditive);
                Draw.blend(Blending.additive);

                if(hasCore){
                    float addAlpha = (0.16f * storedHeat + 0.22f * chargeGlow + 0.34f * dischargeGlow) * corePulse;
                    Draw.color(coreCol, Mathf.clamp(addAlpha, 0f, 0.72f));
                    Draw.rect(coreRegion, x, y);
                }

                if(hasFinsGlow){
                    float pulse = 0.88f + 0.12f * Mathf.sin(Time.time + (id & 0xFF) * 11f, 11f, 1f);
                    if(dischargeGlow > 0.01f){
                        Draw.color(finsDischargeColor, Mathf.clamp(dischargeGlow * 0.85f * pulse, 0f, 0.88f));
                        Draw.rect(finsRegion, x, y);
                    }else if(chargeGlow > 0.01f){
                        Draw.color(finsChargeColor, Mathf.clamp(chargeGlow * 0.65f * pulse, 0f, 0.70f));
                        Draw.rect(finsRegion, x, y);
                    }
                }

                Draw.blend();
                Draw.color();
                Draw.z(prevZ);
            }

            Draw.reset();
        }

        @Override
        public void drawLight(){
            super.drawLight();
            float lightStr = Math.max(storedHeat * 0.45f, Math.max(chargeGlow * 0.55f, dischargeGlow * 0.95f));
            if(lightStr > 0.02f){
                Color c = Tmp.c1.set(coreFullColor).lerp(coreDischargeColor, dischargeGlow);
                Drawf.light(x, y, 42f * (0.55f + 0.45f * lightStr), c, 0.55f * lightStr);
            }
            if(dischargeGlow > 0.05f){
                Drawf.light(x, y, 30f, finsDischargeColor, 0.24f * dischargeGlow);
            }
        }

        @Override
        public byte version(){
            // PowerGenerator.GeneratorBuild uses revision 1; store storedHeat at revision 2.
            return 2;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(storedHeat);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 2){
                storedHeat = Mathf.clamp(read.f(), 0f, 1f);
            }else{
                storedHeat = 0f;
            }
        }
    }
}
