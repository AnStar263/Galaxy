package galaxy;

import arc.util.*;
import galaxy.audio.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.mod.*;

public class GalaxyMod extends Mod{
    public static final String MOD_NAME = "galaxy";

    public GalaxyMod(){
        Log.info("Loaded GalaxyMod (星系) V2.1.0 for Mindustry v160.8.");
    }

    @Override
    public void loadContent(){
        GalaxySounds.load();
        GalaxyFx.load();
        GalaxyStatusEffects.load();
        GalaxyItems.load();
        GalaxyLiquids.load();
        GalaxyBullets.load();
        GalaxyUnits.load();
        GalaxyBlocks.load();
        GalaxyTurrets.load();
        GalaxyPlanets.load();
        GalaxySectors.load();
        GalaxyTechTree.load();
    }
}
