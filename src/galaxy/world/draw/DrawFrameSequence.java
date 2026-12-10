package galaxy.world.draw;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.world.draw.*;

/**
 * Draws a ping-pong (sine-wave) frame sequence driven by building totalProgress,
 * reproducing the v5 JS animations for 钢铁压缩机, 锡压缩机, and 终极注入器.
 */
public class DrawFrameSequence extends DrawBlock{
    public String suffix = "";
    public int frames;
    public float interval = 5.2f;
    public TextureRegion[] regions;

    public DrawFrameSequence(String suffix, int frames, float interval){
        this.suffix = suffix;
        this.frames = frames;
        this.interval = interval;
    }

    @Override
    public void load(Block block){
        regions = new TextureRegion[frames];
        for(int i = 0; i < frames; i++){
            regions[i] = Core.atlas.find(block.name + suffix + i);
        }
    }

    @Override
    public void draw(Building build){
        int idx = Mathf.clamp((int)Mathf.absin(build.totalProgress(), interval, frames - 0.001f), 0, frames - 1);
        Draw.rect(regions[idx], build.x, build.y);
    }

    @Override
    public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
        if(regions != null && regions.length > 0){
            Draw.rect(regions[0], plan.drawx(), plan.drawy());
        }
    }

    @Override
    public TextureRegion[] icons(Block block){
        return new TextureRegion[]{regions[0]};
    }
}
