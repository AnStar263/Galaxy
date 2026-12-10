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
    public boolean loop = false;
    public boolean syncProgress = false;
    public float startPad = 0f;
    public float endPad = 0f;
    public TextureRegion[] regions;

    public DrawFrameSequence(String suffix, int frames, float interval){
        this(suffix, frames, interval, false);
    }

    public DrawFrameSequence(String suffix, int frames, float interval, boolean loop){
        this.suffix = suffix;
        this.frames = frames;
        this.interval = interval;
        this.loop = loop;
    }

    /**
     * Syncs frame playback directly to building.progress() [0..1],
     * holding frame 0 during [0, startPad] and [1 - endPad, 1] as idle/cooldown gaps between craft cycles.
     */
    public static DrawFrameSequence synced(String suffix, int frames, float startPad, float endPad){
        DrawFrameSequence d = new DrawFrameSequence(suffix, frames, 1f, false);
        d.syncProgress = true;
        d.startPad = startPad;
        d.endPad = endPad;
        return d;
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
        int idx;
        if(syncProgress){
            float p = build.progress();
            if(p <= startPad || p >= 1f - endPad){
                idx = 0;
            }else{
                float span = Math.max(0.001f, 1f - startPad - endPad);
                float frac = (p - startPad) / span;
                idx = Mathf.clamp((int)(frac * frames), 0, frames - 1);
            }
        }else if(loop){
            idx = Mathf.mod((int)(build.totalProgress() / interval), frames);
        }else{
            idx = Mathf.clamp((int)Mathf.absin(build.totalProgress(), interval, frames - 0.001f), 0, frames - 1);
        }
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
