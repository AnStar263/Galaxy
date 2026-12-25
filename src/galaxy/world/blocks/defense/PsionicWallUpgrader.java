package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.graphics.*;
import galaxy.world.blocks.defense.PsionicShieldWall.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * Reworked 2x2 Psionic Shield Amplifier (internal ID preserved as {@code psionic-wall-upgrader}
 * for full save &amp; tech-tree compatibility).
 *
 * <p>Passively radiates a power-driven psionic amplification aura across all allied
 * {@link PsionicShieldWall} units within {@link #boostRange} (non-stacking — each wall uses the
 * highest active amplifier factor), increasing shield capacity, regeneration, charge efficiency,
 * and dissonance shockwave power &amp; radius with live energy tether beams.
 */
public class PsionicWallUpgrader extends Block{
    public static final Stat ampRangeStat = new Stat("galaxy-psionic-amp-range", StatCat.function);
    public static final Stat ampBonusStat = new Stat("galaxy-psionic-amp-bonus", StatCat.function);

    /** Passive amplification radius in world units (128f = 16 tiles). */
    public float boostRange = 128f;
    /** Power consumption per tick (5f = 300/s). */
    public float powerUse = 5f;
    /** Tick interval between nearby wall scans. */
    public float scanInterval = 12f;

    public Color beamColor = Color.valueOf("9be2ff");
    public Color pulseColor = Color.valueOf("c88eff");
    public TextureRegion glowRegion;

    public PsionicWallUpgrader(String name){
        super(name);
        update = true;
        solid = true;
        destructible = true;
        configurable = false;
        hasPower = true;
        consumesPower = true;
        clipSize = boostRange * 2.4f;

        consumePower(powerUse);
    }

    @Override
    public void init(){
        clipSize = Math.max(clipSize, boostRange * 2.4f);
        super.init();
    }

    @Override
    public void load(){
        super.load();
        glowRegion = Core.atlas.find(name + "-glow");
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(ampRangeStat, boostRange / tilesize, StatUnit.blocks);
        stats.add(ampBonusStat, Core.bundle.get("galaxy.psionic.amp.stat"));
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("psionic-amp-links", (PsionicWallUpgraderBuild b) -> new Bar(
            () -> {
                if(b.efficiency <= 0.01f){
                    return Core.bundle.get("galaxy.psionic.amp.no-power");
                }
                if(b.targets.isEmpty()){
                    return Core.bundle.get("galaxy.psionic.amp.idle");
                }
                return Core.bundle.format("galaxy.psionic.amp.active", b.targets.size);
            },
            () -> b.efficiency <= 0.01f
                ? Pal.remove
                : (b.targets.isEmpty() ? Color.lightGray : GalaxyFx.psionicBlue),
            () -> b.efficiency <= 0.01f ? 0f : (b.targets.isEmpty() ? 0.15f : Mathf.clamp(b.warmup))
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        float cx = x * tilesize + offset;
        float cy = y * tilesize + offset;
        Drawf.dashCircle(cx, cy, boostRange, GalaxyFx.psionicBlue);

        if(Vars.indexer != null && Vars.player != null){
            Vars.indexer.eachBlock(Vars.player.team(), cx, cy, boostRange,
                b -> b instanceof PsionicShieldWallBuild,
                b -> Drawf.selected(b, Tmp.c1.set(GalaxyFx.psionicBlue).a(0.85f))
            );
        }
    }

    public class PsionicWallUpgraderBuild extends Building{
        public final Seq<PsionicShieldWallBuild> targets = new Seq<>(false);
        public float scanTimer = 0f;
        public float warmup = 0f;

        private void refreshTargets(){
            targets.clear();
            if(Vars.indexer == null) return;
            Vars.indexer.eachBlock(this, boostRange, b -> b instanceof PsionicShieldWallBuild, b -> {
                PsionicShieldWallBuild wall = (PsionicShieldWallBuild)b;
                if(wall.isValid() && !wall.dead){
                    targets.add(wall);
                }
            });
        }

        @Override
        public void updateTile(){
            float d = delta();
            scanTimer -= d;
            if(scanTimer <= 0f){
                scanTimer = scanInterval;
                refreshTargets();
            }

            float eff = enabled ? Mathf.clamp(efficiency) : 0f;
            boolean active = eff > 0.01f && !targets.isEmpty();
            warmup = Mathf.approachDelta(warmup, active ? eff : 0f, active ? 0.05f : 0.04f);

            if(eff > 0.01f && !targets.isEmpty()){
                for(int i = targets.size - 1; i >= 0; i--){
                    PsionicShieldWallBuild wall = targets.get(i);
                    if(wall == null || !wall.isValid() || wall.dead || !within(wall, boostRange + tilesize)){
                        targets.remove(i);
                        continue;
                    }
                    wall.applyAmplifierPulse(eff);
                }
            }
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            Drawf.dashCircle(x, y, boostRange, GalaxyFx.psionicBlue);
            for(PsionicShieldWallBuild wall : targets){
                if(wall != null && wall.isValid() && !wall.dead){
                    Drawf.selected(wall, Tmp.c1.set(GalaxyFx.psionicBlue).a(0.9f));
                }
            }
        }

        @Override
        public void draw(){
            super.draw();
            if(warmup <= 0.01f) return;

            float prevZ = Draw.z();
            float pulse = 0.85f + 0.15f * Mathf.sin(Time.time + (id & 0xFF) * 5f, 9f, 1f);

            // 1. Amplifier core glow
            Draw.z(Layer.blockAdditive);
            Draw.blend(Blending.additive);
            if(glowRegion != null && glowRegion.found()){
                Draw.color(beamColor, 0.72f * warmup * pulse);
                Draw.rect(glowRegion, x, y);
            }else{
                Draw.color(beamColor, 0.45f * warmup * pulse);
                Fill.poly(x, y, 6, 3.8f * warmup, Time.time * 0.7f);
                Draw.color(Color.white, 0.55f * warmup * pulse);
                Fill.poly(x, y, 6, 1.9f * warmup, -Time.time * 0.7f);
            }
            Draw.blend();

            // 2. Luminous psionic amplification tether beams to every active PsionicShieldWall in range
            if(!targets.isEmpty()){
                Draw.z(Layer.power - 0.1f);
                Draw.blend(Blending.additive);

                for(int i = 0; i < targets.size; i++){
                    PsionicShieldWallBuild wall = targets.get(i);
                    if(wall == null || !wall.isValid() || wall.dead) continue;

                    float dist = Mathf.dst(x, y, wall.x, wall.y);
                    if(dist < 4f) continue;

                    Draw.color(pulseColor, 0.24f * warmup * pulse);
                    Lines.stroke(2.4f * warmup);
                    Lines.line(x, y, wall.x, wall.y);

                    Draw.color(beamColor, 0.62f * warmup * pulse);
                    Lines.stroke(1.0f * warmup);
                    Lines.line(x, y, wall.x, wall.y);

                    // Traveling energy packet along tether from amplifier -> shield wall
                    float prog = ((Time.time * 0.018f) + i * 0.27f) % 1f;
                    float px = Mathf.lerp(x, wall.x, prog);
                    float py = Mathf.lerp(y, wall.y, prog);
                    float env = Mathf.slope(prog);
                    Draw.color(Color.white, 0.75f * env * warmup);
                    Fill.poly(px, py, 4, 1.6f * warmup * (0.5f + 0.5f * env), Mathf.angle(wall.x - x, wall.y - y));
                }

                Draw.blend();
            }

            Draw.reset();
            Draw.z(prevZ);
        }

        @Override
        public void drawLight(){
            super.drawLight();
            if(warmup > 0.02f){
                Drawf.light(x, y, 30f * warmup, beamColor, 0.50f * warmup);
            }
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision < 1){
                // Legacy v0 PsionicWallUpgraderBuild stored a single int linkPos; discard cleanly.
                read.i();
            }
        }
    }
}
