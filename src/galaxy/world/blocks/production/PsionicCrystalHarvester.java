package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.game.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.production.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * Directional twin-beam resonance harvester strictly tuned to extract Resonant Crystal
 * from natural lunar Psionic Crystal Trees ({@code psionic-crystal-tree}).
 *
 * Extends {@link BeamDrill} while restricting targeting strictly to {@link #targetBlock}
 * so regular walls/ores are never harvested, and overriding {@link #setStats()} so the
 * Core Database displays the target tree and exact harvest throughput cleanly.
 */
public class PsionicCrystalHarvester extends BeamDrill{
    /** Only solid tiles whose block matches this tree block can be harvested. */
    public @Nullable Block targetBlock;

    public PsionicCrystalHarvester(String name){
        super(name);
        buildType = PsionicCrystalHarvesterBuild::new;
        sparkColor = Color.valueOf("dfbfff");
        glowColor = Color.valueOf("bf92f9");
        heatColor = new Color(0.76f, 0.56f, 1.0f, 0.92f);
        boostHeatColor = Color.valueOf("7ed4ff");
    }

    public boolean isValidTarget(@Nullable Tile tile){
        if(tile == null || !tile.solid()) return false;
        if(targetBlock != null && tile.block() != targetBlock) return false;
        Item drop = tile.wallDrop();
        return drop != null
            && drop.hardness <= tier
            && (blockedItems == null || !blockedItems.contains(drop));
    }

    @Override
    public void setStats(){
        super.setStats();

        stats.remove(Stat.drillTier);
        stats.add(Stat.drillTier, StatValues.drillables(drillTime, 0f, size, drillMultipliers, b ->
            b != null
            && (targetBlock == null || b == targetBlock)
            && b.itemDrop != null
            && b.itemDrop.hardness <= tier
            && (blockedItems == null || !blockedItems.contains(b.itemDrop))
        ));
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        Item item = null;
        int count = 0;

        for(int i = 0; i < size; i++){
            nearbySide(x, y, rotation, i, Tmp.p1);

            int j = 0;
            Item found = null;
            for(; j < range; j++){
                int rx = Tmp.p1.x + Geometry.d4x(rotation) * j;
                int ry = Tmp.p1.y + Geometry.d4y(rotation) * j;
                Tile other = world.tile(rx, ry);
                if(other != null && other.solid()){
                    if(isValidTarget(other)){
                        found = other.wallDrop();
                        count++;
                    }
                    break;
                }
            }

            if(found != null){
                item = found;
            }

            int len = Math.min(j, range - 1);
            Drawf.dashLine(
                found == null ? Pal.remove : Pal.placing,
                Tmp.p1.x * tilesize,
                Tmp.p1.y * tilesize,
                (Tmp.p1.x + Geometry.d4x(rotation) * len) * tilesize,
                (Tmp.p1.y + Geometry.d4y(rotation) * len) * tilesize
            );
        }

        if(item != null){
            float width = drawPlaceText(Core.bundle.formatFloat("bar.drillspeed", 60f / getDrillTime(item) * count, 2), x, y, valid);
            float dx = x * tilesize + offset - width / 2f - 4f;
            float dy = y * tilesize + offset + size * tilesize / 2f + 5f;
            float s = iconSmall / 4f;
            Draw.mixcol(Color.darkGray, 1f);
            Draw.rect(item.fullIcon, dx, dy - 1f, s, s);
            Draw.reset();
            Draw.rect(item.fullIcon, dx, dy, s, s);
        }
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation){
        for(int i = 0; i < size; i++){
            nearbySide(tile.x, tile.y, rotation, i, Tmp.p1);
            for(int j = 0; j < range; j++){
                Tile other = world.tile(Tmp.p1.x + Geometry.d4x(rotation) * j, Tmp.p1.y + Geometry.d4y(rotation) * j);
                if(other != null && other.solid()){
                    if(isValidTarget(other)){
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    public class PsionicCrystalHarvesterBuild extends BeamDrillBuild{
        @Override
        protected void updateFacing(){
            lastItem = null;
            int dx = Geometry.d4x(rotation), dy = Geometry.d4y(rotation);
            facingAmount = 0;

            for(int p = 0; p < size; p++){
                Point2 l = lasers[p];
                Tile dest = null;
                for(int i = 0; i < range; i++){
                    int rx = l.x + dx * i, ry = l.y + dy * i;
                    Tile other = world.tile(rx, ry);
                    if(other != null && other.solid()){
                        if(isValidTarget(other)){
                            facingAmount++;
                            lastItem = other.wallDrop();
                            dest = other;
                        }
                        break;
                    }
                }
                facing[p] = dest;
            }
        }
    }
}
