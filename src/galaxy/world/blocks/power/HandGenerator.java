package galaxy.world.blocks.power;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.blocks.power.*;

/**
 * 手摇发电机: Early-game electrostatic hand-crank generator.
 * Clicking the configuration button increases static charge and power output up to ~72/s.
 */
public class HandGenerator extends PowerGenerator{
    public float maxCharge = 1.0f;
    public float clickGain = 0.08f;
    public float decayPerSecond = 0.035f;
    public TextureRegion topRegion;

    public HandGenerator(String name){
        super(name);
        configurable = true;
        update = true;
        solid = true;
        destructible = true;
        // 1.2 power/tick * 60 ticks/s = 72 power/s at 100% charge
        powerProduction = 1.2f;

        config(Integer.class, (HandGeneratorBuild build, Integer val) -> {
            build.charge = Mathf.clamp(build.charge + clickGain, 0f, maxCharge);
            Sounds.click.at(build);
        });
    }

    @Override
    public void load(){
        super.load();
        topRegion = Core.atlas.find(name + "-top");
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("charge", (HandGeneratorBuild b) -> new Bar(
            () -> Core.bundle.get("galaxy.handgen.output"),
            () -> Pal.accent,
            () -> b.charge / maxCharge
        ));
    }

    public class HandGeneratorBuild extends GeneratorBuild{
        public float charge = 0f;

        @Override
        public void updateTile(){
            if(charge > 0f){
                charge = Math.max(0f, charge - (decayPerSecond / 60f) * delta());
            }
            productionEfficiency = charge;
        }

        @Override
        public void draw(){
            Draw.rect(region, x, y);
            if(topRegion.found()){
                Draw.color(Pal.accent);
                Draw.alpha(charge);
                Draw.rect(topRegion, x, y);
                Draw.reset();
            }
        }

        @Override
        public void buildConfiguration(Table table){
            table.background(Styles.black6);
            table.margin(6f);
            table.add(Core.bundle.get("galaxy.handgen.title")).color(Color.white).padBottom(4f).row();
            table.button(Core.bundle.get("galaxy.handgen.button"), Icon.power, () -> configure(1)).size(130f, 44f);
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(charge);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            charge = Mathf.clamp(read.f(), 0f, maxCharge);
        }
    }
}
