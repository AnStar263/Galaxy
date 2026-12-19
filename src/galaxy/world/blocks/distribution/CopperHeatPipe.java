package galaxy.world.blocks.distribution;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.units.*;
import mindustry.graphics.*;

/**
 * 1x1 undirected Copper Heat Pipe. Automatically adapts its sprite across
 * 6 connection topologies (isolated, dead-end, straight, corner, T-junction,
 * cross) with zero rotation arrows and zero thermal transmission loss.
 */
public class CopperHeatPipe extends UndirectedHeatBlock{
    // Maps 4-bit connection mask (E=1, N=2, W=4, S=8) to shape index [0..5]
    private static final int[] MASK_SHAPE = {
        0, // 0: none
        1, // 1: E
        1, // 2: N
        3, // 3: E+N
        1, // 4: W
        2, // 5: E+W
        3, // 6: N+W
        4, // 7: E+N+W (closed S)
        1, // 8: S
        3, // 9: E+S
        2, // 10: N+S
        4, // 11: E+N+S (closed W)
        3, // 12: W+S
        4, // 13: E+W+S (closed N)
        4, // 14: N+W+S (closed E)
        5  // 15: all 4
    };

    // Maps 4-bit connection mask (E=1, N=2, W=4, S=8) to CCW rotation in degrees
    private static final float[] MASK_ROT = {
        0f,   // 0: isolated
        0f,   // 1: E
        90f,  // 2: N
        0f,   // 3: N+E
        180f, // 4: W
        0f,   // 5: W+E
        90f,  // 6: N+W
        180f, // 7: W+N+E (T rotated 180)
        270f, // 8: S
        270f, // 9: S+E
        90f,  // 10: N+S
        90f,  // 11: N+E+S (T rotated 90)
        180f, // 12: W+S
        0f,   // 13: W+S+E (base T)
        270f, // 14: S+W+N (T rotated 270)
        0f    // 15: cross
    };

    public final TextureRegion[] regions = new TextureRegion[6];
    public final TextureRegion[] heatRegions = new TextureRegion[6];
    public TextureRegion iconRegion;

    public Color heatColorCool = Color.valueOf("ff5c1a");
    public Color heatColorHot = Color.valueOf("ffc854");

    public CopperHeatPipe(String name){
        super(name);
        buildType = CopperHeatPipeBuild::new;
    }

    @Override
    public void load(){
        super.load();
        iconRegion = Core.atlas.find(name);
        for(int i = 0; i < 6; i++){
            regions[i] = Core.atlas.find(name + "-" + i);
            heatRegions[i] = Core.atlas.find(name + "-heat-" + i);
        }
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{iconRegion != null && iconRegion.found() ? iconRegion : regions[2]};
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        int mask = computePlanConnectMask(plan, list) & 0xF;
        int shape = MASK_SHAPE[mask];
        float rot = MASK_ROT[mask];
        float pa = Draw.getColorAlpha();

        Draw.color(Color.white, pa);
        Draw.rect(regions[shape], plan.drawx(), plan.drawy(), rot);
        Draw.color();
    }

    public class CopperHeatPipeBuild extends UndirectedHeatBuild{
        @Override
        public void draw(){
            int mask = connectMask & 0xF;
            int shape = MASK_SHAPE[mask];
            float rot = MASK_ROT[mask];

            float prevZ = Draw.z();
            Draw.z(Layer.block - 0.1f);
            Draw.rect(regions[shape], x, y, rot);

            if(smoothHeat > 0.01f && heatRegions[shape].found()){
                float frac = Mathf.clamp(smoothHeat);
                float pulse = 1f + Mathf.absin(Time.time, 7f, 0.12f);
                Tmp.c1.set(heatColorCool).lerp(heatColorHot, Mathf.clamp(smoothHeat * 0.75f));
                // Must draw additive heat glow on Layer.blockAdditive (31f), NOT Layer.block - 0.1f (29.9f):
                // SpriteBatch -> BuildingCacheLayer.normal (SpriteCache at 30f) does not reset OpenGL blend state,
                // so an additive draw at 29.9f leaks GL_SRC_ALPHA, GL_ONE onto all cached blocks (e.g. PowerNode).
                Draw.z(Layer.blockAdditive);
                Draw.blend(Blending.additive);
                Draw.color(Tmp.c1, Mathf.clamp(frac * 0.88f * pulse));
                Draw.rect(heatRegions[shape], x, y, rot);
                Draw.blend();
                Draw.color();
            }
            Draw.reset();
            Draw.z(prevZ);
        }

        @Override
        public void drawLight(){
            if(smoothHeat <= 0.05f) return;
            float frac = Mathf.clamp(smoothHeat);
            Drawf.light(x, y, 18f * frac, heatColorCool, 0.45f * frac);
        }
    }
}
