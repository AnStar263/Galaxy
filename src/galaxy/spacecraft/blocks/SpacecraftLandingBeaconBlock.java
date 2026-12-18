package galaxy.spacecraft.blocks;

import arc.graphics.g2d.*;
import galaxy.spacecraft.ui.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

/**
 * 2x2 Spacecraft Landing Beacon providing an automated touchdown target and opening the Fleet dialog on tap.
 */
public class SpacecraftLandingBeaconBlock extends Block{
    public SpacecraftLandingBeaconBlock(String name){
        super(name);
        size = 2;
        solid = true;
        update = true;
        configurable = true;
        destructible = true;
    }

    public class BeaconBuild extends Building{
        @Override
        public boolean configTapped(){
            if(!Vars.headless){
                SpacecraftFleetDialog.show();
            }
            return false;
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            Drawf.dashCircle(x, y, 6f * Vars.tilesize, Pal.heal);
        }
    }
}
