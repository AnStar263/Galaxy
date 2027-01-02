package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.world.consumers.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;

/**
 * 2x2 sealed oxygenated spore cultivation greenhouse ("Aerobic Greenhouse").
 *
 * <p>Consumes Ozone and Water to cultivate Spore Pods without requiring {@link Env#spores},
 * enabling operation on lifeless/airless planets such as Taiyin (Moon) while preserving
 * {@link Attribute#spores} floor affinity on Serpulo. Accepts Bio-Gel as an optional booster
 * (+240% efficiency for 10 seconds per Bio-Gel, matching {@link CultivatorBioGelPatch}).</p>
 *
 * <p>Bakes 64x64 procedural pixel-art interior layers (recessed hydroponic basin, 4 organic
 * spore growth stages shaded in Mindustry's top-right -> bottom-left purple palette, and
 * subtle edge glass condensation) masked strictly to the octagonal chamber of
 * {@code aerobic-greenhouse.png} into {@link MultiPacker.PageType#main} during
 * {@link #createIcons(MultiPacker)}, then composites {@code aerobic-greenhouse-top.png} on top.</p>
 */
public class AerobicGreenhouse extends AttributeCrafter{

    public AerobicGreenhouse(String name){
        super(name);
        buildType = AerobicGreenhouseBuild::new;
        size = 2;
        hasItems = true;
        hasLiquids = true;
        hasPower = true;
        itemCapacity = 20;
        liquidCapacity = 80f;
        envRequired = 0;
        attribute = Attribute.spores;
        baseEfficiency = 1f;
        maxBoost = 2f;
        legacyReadWarmup = false;

        consume(CultivatorBioGelPatch.createBioGelBooster());

        drawer = new DrawAerobicGreenhouse();
    }

    @Override
    public void createIcons(MultiPacker packer){
        super.createIcons(packer);
        if(packer == null) return;
        DrawAerobicGreenhouse.packProceduralLayers(this, packer);
    }

    public static class DrawAerobicGreenhouse extends DrawBlock{
        private static final int TEX_SIZE = 64;
        private static final float CX = 31.5f;
        private static final float CY = 31.5f;

        // Organic spore pod layout inside the 64x64 chamber: {px, py, maxRadius, unlockStage}
        private static final float[][] PODS = {
            {31.5f, 31.5f, 4.8f, 0f},
            {26.5f, 29.0f, 3.8f, 0f},
            {36.0f, 34.0f, 3.9f, 0f},
            {34.5f, 26.0f, 3.5f, 1f},
            {27.5f, 36.5f, 3.6f, 1f},
            {22.5f, 32.5f, 3.2f, 1f},
            {40.5f, 30.0f, 3.2f, 1f},
            {30.5f, 22.5f, 3.1f, 2f},
            {33.0f, 40.5f, 3.1f, 2f},
            {24.0f, 24.5f, 3.0f, 2f},
            {39.0f, 38.5f, 3.0f, 2f},
            {39.5f, 24.5f, 2.8f, 3f},
            {23.5f, 38.5f, 2.8f, 3f},
            {28.5f, 42.5f, 2.5f, 3f}
        };

        private static final Color BIO_TINT = Color.valueOf("98e8b0");

        public TextureRegion base, top;
        private TextureRegion basinRegion, mistRegion;
        private TextureRegion[] sporeStages;

        private static void packLayer(MultiPacker packer, String regionName, Pixmap pix){
            try{
                if(!packer.has(MultiPacker.PageType.main, regionName)){
                    Drawf.checkBleed(pix);
                    packer.add(MultiPacker.PageType.main, regionName, pix);
                }
            }finally{
                pix.dispose();
            }
        }

        public static void packProceduralLayers(Block block, MultiPacker packer){
            packLayer(packer, block.name + "-basin", buildBasinPixmap());
            for(int s = 0; s < 4; s++){
                packLayer(packer, block.name + "-spore-" + s, buildSporeStagePixmap(s));
            }
            packLayer(packer, block.name + "-mist", buildMistPixmap());
        }

        @Override
        public void load(Block block){
            base = Core.atlas.find(block.name);
            top = Core.atlas.find(block.name + "-top");
            basinRegion = Core.atlas.find(block.name + "-basin");
            sporeStages = new TextureRegion[4];
            for(int s = 0; s < 4; s++){
                sporeStages[s] = Core.atlas.find(block.name + "-spore-" + s);
            }
            mistRegion = Core.atlas.find(block.name + "-mist");
        }

        private static boolean inChamber(int x, int y){
            float dx = Math.abs(x - CX);
            float dy = Math.abs(y - CY);
            return Math.max(dx, dy) <= 16.5f && (dx + dy) <= 23.0f;
        }

        private static boolean isChamberRim(int x, int y, float margin){
            float dx = Math.abs(x - CX);
            float dy = Math.abs(y - CY);
            return Math.max(dx, dy) > 16.5f - margin || (dx + dy) > 23.0f - margin * 1.4f;
        }

        private static int pixelHash(int x, int y, int seed){
            int h = x * 374761393 + y * 668265263 + seed * 1442695041;
            h = (h ^ (h >>> 13)) * 1274126177;
            return h ^ (h >>> 16);
        }

        private static Pixmap buildBasinPixmap(){
            Pixmap pix = new Pixmap(TEX_SIZE, TEX_SIZE);
            int rimDark = 0x1b2438ff;
            int rimLight = 0x3d547aff;
            int ribDark = 0x24314aff;
            int waterDark = 0x2b3e5eff;
            int waterMid = 0x334b70ff;

            for(int y = 0; y < TEX_SIZE; y++){
                for(int x = 0; x < TEX_SIZE; x++){
                    if(!inChamber(x, y)) continue;

                    // 2px recessed inner wall bevel (top-right inner wall in shadow, bottom-left lit)
                    if(isChamberRim(x, y, 2.0f)){
                        float diag = (x - CX) + (CY - y); // > 0 is top-right
                        pix.set(x, y, diag >= 0f ? rimDark : rimLight);
                        continue;
                    }

                    // Subtle submerged hydroponic tray ribs every 6px
                    if(((x - 16) % 6 == 0) || ((y - 16) % 6 == 0)){
                        pix.set(x, y, ribDark);
                        continue;
                    }

                    int h = pixelHash(x, y, 7) & 7;
                    pix.set(x, y, h < 3 ? waterDark : waterMid);
                }
            }
            return pix;
        }

        private static Pixmap buildSporeStagePixmap(int stage){
            Pixmap pix = new Pixmap(TEX_SIZE, TEX_SIZE);
            int colDeep = 0x3a2d5cff;
            int colDark = 0x5e4d8cff;
            int colMid = 0x8a73c6ff;
            int colLight = 0xbf92f9ff;
            int colSpec = 0xd9baffff;

            float[] stageScales = {0.48f, 0.68f, 0.86f, 1.00f};
            float[] matRadii = {7.0f, 10.5f, 13.5f, 15.2f};
            float scale = stageScales[stage];
            float matR = matRadii[stage];

            for(int y = 0; y < TEX_SIZE; y++){
                for(int x = 0; x < TEX_SIZE; x++){
                    if(!inChamber(x, y) || isChamberRim(x, y, 1.0f)) continue;

                    // 1. Evaluate organic bulbous spore pods (highest dome wins)
                    float bestHeight = -1f;
                    float bestShade = 0f;
                    for(int i = 0; i < PODS.length; i++){
                        if(stage < (int)PODS[i][3]) continue;
                        float px = PODS[i][0];
                        float py = PODS[i][1];
                        float r = PODS[i][2] * scale;
                        float dx = (x - px) / r;
                        float dy = (py - y) / r; // +dy is up in world space
                        float d2 = dx * dx + dy * dy;
                        if(d2 <= 1.0f){
                            float h = 1.0f - d2;
                            if(h > bestHeight){
                                bestHeight = h;
                                // Top-right -> bottom-left directional lighting
                                bestShade = (dx + dy) * 0.72f + h * 0.35f;
                            }
                        }
                    }

                    if(bestHeight >= 0f){
                        int col;
                        if(bestHeight < 0.22f && bestShade < 0.05f){
                            col = colDeep;
                        }else if(bestShade < -0.15f){
                            col = colDark;
                        }else if(bestShade < 0.42f){
                            col = colMid;
                        }else if(stage >= 2 && bestShade > 0.78f && bestHeight > 0.55f){
                            col = colSpec;
                        }else{
                            col = colLight;
                        }
                        pix.set(x, y, col);
                        continue;
                    }

                    // 2. Irregular underlying spore moss root mat (pixel-art organic edge)
                    float dist = Mathf.dst(x, y, CX, CY);
                    float jitter = ((pixelHash(x >> 1, y >> 1, 31 + stage) & 15) - 7.5f) * 0.32f;
                    if(dist + jitter <= matR){
                        int n = pixelHash(x, y, 53) & 7;
                        float diag = (x - CX) + (CY - y);
                        if(dist + jitter > matR - 1.4f){
                            pix.set(x, y, colDeep);
                        }else if(diag > 2f && n < 2){
                            pix.set(x, y, colMid);
                        }else{
                            pix.set(x, y, n < 4 ? colDark : colDeep);
                        }
                    }
                }
            }
            return pix;
        }

        private static Pixmap buildMistPixmap(){
            Pixmap pix = new Pixmap(TEX_SIZE, TEX_SIZE);
            int mistCol = 0xdfe6f2ff;

            for(int y = 0; y < TEX_SIZE; y++){
                for(int x = 0; x < TEX_SIZE; x++){
                    if(!inChamber(x, y)) continue;
                    // Sparse ordered 2x2 pixel-dither condensation strictly along the outer glass rim
                    if(isChamberRim(x, y, 4.5f) && !isChamberRim(x, y, 0.8f)){
                        boolean dither = isChamberRim(x, y, 2.2f)
                            ? ((x + y) & 1) == 0
                            : ((x & 1) == 0 && (y & 1) == 0);
                        if(dither){
                            pix.set(x, y, mistCol);
                        }
                    }
                }
            }
            return pix;
        }

        @Override
        public TextureRegion[] icons(Block block){
            return new TextureRegion[]{base};
        }

        @Override
        public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
            Draw.rect(base, plan.drawx(), plan.drawy());
        }

        @Override
        public void draw(Building build){
            float bx = build.x;
            float by = build.y;

            Draw.rect(base, bx, by);

            float w = Mathf.clamp(build.warmup(), 0f, 1f);
            float p = Mathf.clamp(build.progress(), 0f, 1f);
            float waterFill = build.liquids != null
                ? Mathf.clamp(build.liquids.get(Liquids.water) / build.block.liquidCapacity, 0f, 1f) : 0f;
            float bioFactor = build instanceof AerobicGreenhouseBuild ab
                ? Mathf.clamp(ab.bioGelTimer / 45f, 0f, 1f) : 0f;

            // 1. Recessed pixel-art hydroponic water basin
            float waterVis = Math.max(waterFill * 0.85f, w * 0.78f);
            if(basinRegion != null && basinRegion.found() && waterVis > 0.01f){
                Draw.color(1f, 1f, 1f, waterVis);
                Draw.rect(basinRegion, bx, by);
            }

            // 2. 4-stage pixel-art spore colony growing smoothly with craft progress
            if(sporeStages != null && w > 0.01f){
                float stagePos = Mathf.clamp(p * 3f, 0f, 3f);
                int idx0 = Math.min((int)stagePos, 3);
                int idx1 = Math.min(idx0 + 1, 3);
                float frac = stagePos - idx0;

                Tmp.c1.set(Color.white).lerp(BIO_TINT, bioFactor * 0.38f);
                TextureRegion r0 = sporeStages[idx0];
                if(r0 != null && r0.found()){
                    Draw.color(Tmp.c1, w * (1f - frac * 0.5f));
                    Draw.rect(r0, bx, by);
                }

                if(idx1 != idx0 && frac > 0.01f){
                    TextureRegion r1 = sporeStages[idx1];
                    if(r1 != null && r1.found()){
                        Draw.color(Tmp.c1, w * frac);
                        Draw.rect(r1, bx, by);
                    }
                }
            }

            // 3. Subtle pixel-dithered edge glass condensation (non-glowing, clear center)
            if(mistRegion != null && mistRegion.found() && w > 0.01f){
                float mistBreath = 0.5f + 0.5f * Mathf.sin(Time.time * 0.035f + build.id);
                Draw.color(1f, 1f, 1f, w * (0.10f + 0.10f * mistBreath));
                Draw.rect(mistRegion, bx, by);
            }

            Draw.reset();

            // Top overlay: 4 steel clamps, 4 diagonal purple-tipped nozzles, and crisp white glass glare
            if(top != null && top.found()){
                Draw.rect(top, bx, by);
            }
        }
    }

    public class AerobicGreenhouseBuild extends AttributeCrafterBuild{
        public float bioGelTimer = 0f;

        @Override
        public void updateTile(){
            if(efficiency > 0f){
                if(bioGelTimer <= 0f && items != null && items.has(GalaxyItems.bioGel, 1)){
                    items.remove(GalaxyItems.bioGel, 1);
                    bioGelTimer = CultivatorBioGelPatch.BOOST_DURATION;
                }
                if(bioGelTimer > 0f){
                    bioGelTimer = Math.max(0f, bioGelTimer - delta());
                }
            }
            super.updateTile();
        }

        @Override
        public float efficiencyMultiplier(){
            return super.efficiencyMultiplier() + (bioGelTimer > 0f ? CultivatorBioGelPatch.BOOST_BONUS : 0f);
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(bioGelTimer);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            bioGelTimer = read.f();
        }
    }
}
