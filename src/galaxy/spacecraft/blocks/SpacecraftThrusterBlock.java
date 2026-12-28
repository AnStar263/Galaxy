package galaxy.spacecraft.blocks;

import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * 4-way rotatable spacecraft propulsion thruster module.
 * Placement arrow &amp; {@code rotation} (0:+X, 1:+Y, 2:-X, 3:-Y) indicate the nozzle exhaust direction.
 */
public class SpacecraftThrusterBlock extends SpacecraftModuleBlock{
    public enum ThrusterType{
        CHEMICAL,
        PSIONIC
    }

    public ThrusterType thrusterType = ThrusterType.CHEMICAL;
    /** Base thrust in kilonewtons (kN) before fuel/atmosphere modifiers. */
    public float baseThrustKn = 280f;
    /** Required empty tiles directly in front of the nozzle along its facing to pass assembly clearance. */
    public int nozzleClearance = 3;

    public SpacecraftThrusterBlock(String name){
        super(name);
        moduleCategory = ModuleCategory.THRUSTER;
        rotate = true;
        quickRotate = true;
        drawArrow = true;
        dryMass = 10f;
        heatResist = 65f;
    }

    public static int nozzleDirX(int rotation){
        return Geometry.d4x(Mathf.mod(rotation, 4));
    }

    public static int nozzleDirY(int rotation){
        return Geometry.d4y(Mathf.mod(rotation, 4));
    }

    public static float nozzleAngleDeg(int rotation){
        return Mathf.mod(rotation, 4) * 90f;
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        if(nozzleClearance <= 0) return;

        int rot = Mathf.mod(rotation, 4);
        int dx = Geometry.d4x(rot);
        int dy = Geometry.d4y(rot);
        int lastStep = nozzleClearance - 1;

        for(int i = 0; i < size; i++){
            nearbySide(x, y, rot, i, Tmp.p1);
            boolean blocked = false;
            if(Vars.world != null){
                for(int step = 0; step < nozzleClearance; step++){
                    Tile other = Vars.world.tile(Tmp.p1.x + dx * step, Tmp.p1.y + dy * step);
                    if(other != null && other.build != null){
                        blocked = true;
                        break;
                    }
                }
            }
            float x0 = (Tmp.p1.x - dx * 0.5f) * Vars.tilesize;
            float y0 = (Tmp.p1.y - dy * 0.5f) * Vars.tilesize;
            float x1 = (Tmp.p1.x + dx * (lastStep + 0.5f)) * Vars.tilesize;
            float y1 = (Tmp.p1.y + dy * (lastStep + 0.5f)) * Vars.tilesize;
            Drawf.dashLine(blocked ? Pal.remove : Pal.placing, x0, y0, x1, y1);
        }
    }

    private boolean shouldMigrateLegacyWorldThruster(Building b){
        if(Vars.world == null || b == null || b.tile == null) return true;
        int tx = b.tileX();
        int ty = b.tileY();

        boolean hasTop = false;
        for(int i = 0; i < size; i++){
            nearbySide(tx, ty, 1, i, Tmp.p1);
            Tile other = Vars.world.tile(Tmp.p1.x, Tmp.p1.y);
            if(other != null && other.build != null && other.build != b){
                hasTop = true;
                break;
            }
        }

        boolean hasBottom = false;
        for(int i = 0; i < size; i++){
            nearbySide(tx, ty, 3, i, Tmp.p1);
            Tile other = Vars.world.tile(Tmp.p1.x, Tmp.p1.y);
            if(other != null && other.build != null && other.build != b){
                hasBottom = true;
                break;
            }
        }

        boolean hasNonThrusterLeft = false;
        for(int i = 0; i < size; i++){
            nearbySide(tx, ty, 2, i, Tmp.p1);
            Tile other = Vars.world.tile(Tmp.p1.x, Tmp.p1.y);
            if(other != null && other.build != null && other.build != b
                && !(other.build.block instanceof SpacecraftThrusterBlock)){
                hasNonThrusterLeft = true;
                break;
            }
        }

        boolean rightClear = true;
        int clearSteps = Math.max(1, nozzleClearance);
        for(int i = 0; i < size && rightClear; i++){
            nearbySide(tx, ty, 0, i, Tmp.p1);
            for(int step = 0; step < clearSteps; step++){
                Tile other = Vars.world.tile(Tmp.p1.x + step, Tmp.p1.y);
                if(other != null && other.build != null && other.build != b){
                    rightClear = false;
                    break;
                }
            }
        }

        return !(rightClear && (hasBottom || (hasNonThrusterLeft && !hasTop)));
    }

    public class ThrusterBuild extends Building{
        private transient boolean legacyRevisionZero = false;

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            legacyRevisionZero = (revision == 0);
        }

        @Override
        public void afterReadAll(){
            super.afterReadAll();
            if(legacyRevisionZero){
                legacyRevisionZero = false;
                if(rotation == 0 && shouldMigrateLegacyWorldThruster(this)){
                    rotation = 3;
                }
            }
        }
    }
}
