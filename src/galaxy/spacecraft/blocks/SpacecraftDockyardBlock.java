package galaxy.spacecraft.blocks;

import arc.graphics.*;
import arc.graphics.g2d.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.ui.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * 3x3 Spacecraft Assembly Dockyard Controller.
 * Flood-scans attached SpacecraftModuleBlocks, renders live bounding box / CoM / CoT / fault overlays
 * when selected, and opens SpacecraftConsoleDialog on tap.
 */
public class SpacecraftDockyardBlock extends Block{
    public SpacecraftDockyardBlock(String name){
        super(name);
        size = 3;
        solid = true;
        update = true;
        configurable = true;
        destructible = true;
    }

    public class DockyardBuild extends Building{
        @Override
        public boolean configTapped(){
            if(!Vars.headless){
                SpacecraftConsoleDialog.show(this);
            }
            return false;
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            SpacecraftBlueprint bp = SpacecraftAssembler.scan(this);
            if(bp.tiles.isEmpty()) return;

            float x0 = (bp.originX - 0.5f) * Vars.tilesize;
            float y0 = (bp.originY - 0.5f) * Vars.tilesize;
            float w = bp.width * Vars.tilesize;
            float h = bp.height * Vars.tilesize;

            Lines.stroke(1.8f);
            Draw.color(bp.isValidDesign() ? Pal.heal : Pal.accent);
            Lines.rect(x0, y0, w, h);

            // Highlight DIY mounted equipment (turrets, walls, power, internal logistics) attached to the ship
            Lines.stroke(1.2f);
            Draw.color(Color.sky, 0.55f);
            for(SpacecraftTileData td : bp.tiles){
                Block blk = Vars.content != null ? Vars.content.block(td.blockName) : null;
                if(blk == null || blk instanceof SpacecraftModuleBlock) continue;
                float ex = (bp.originX + td.dx + blk.sizeOffset - 0.5f) * Vars.tilesize;
                float ey = (bp.originY + td.dy + blk.sizeOffset - 0.5f) * Vars.tilesize;
                Lines.rect(ex, ey, blk.size * Vars.tilesize, blk.size * Vars.tilesize);
            }
            Lines.stroke(1.8f);

            // Center of Mass (yellow X) & Center of Thrust (cyan diamond)
            float comWx = (bp.originX + bp.comX) * Vars.tilesize;
            float comWy = (bp.originY + bp.comY) * Vars.tilesize;
            Draw.color(Pal.accent);
            Lines.line(comWx - 5f, comWy - 5f, comWx + 5f, comWy + 5f);
            Lines.line(comWx - 5f, comWy + 5f, comWx + 5f, comWy - 5f);

            float cotWx = (bp.originX + bp.cotX) * Vars.tilesize;
            Draw.color(Pal.lancerLaser);
            Lines.poly(cotWx, y0 + 4f, 4, 5f, 45f);

            // Highlight problem modules in red
            Draw.color(Pal.remove);
            for(int i = 0; i < bp.errorTilePositions.size; i++){
                Tile et = Vars.world.tile(bp.errorTilePositions.get(i));
                if(et != null && et.build != null){
                    Lines.rect(et.build.x - et.block().size * Vars.tilesize * 0.5f,
                        et.build.y - et.block().size * Vars.tilesize * 0.5f,
                        et.block().size * Vars.tilesize,
                        et.block().size * Vars.tilesize);
                }
            }
            Draw.color();
        }
    }
}
