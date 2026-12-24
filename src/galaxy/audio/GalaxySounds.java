package galaxy.audio;

import arc.audio.*;
import mindustry.*;
import mindustry.gen.*;

public class GalaxySounds{
    public static Sound
        arcZap = Sounds.none,
        energyShot = Sounds.none,
        loopCrystalHarvester = Sounds.none,
        crystalHarvestChime = Sounds.none;

    public static void load(){
        arcZap = loadSound("arc-zap");
        energyShot = loadSound("energy-shot");
        loopCrystalHarvester = loadSound("loop-crystal-harvester");
        crystalHarvestChime = loadSound("crystal-harvest-chime");
    }

    private static Sound loadSound(String name){
        if(Vars.headless) return new Sound();
        return Vars.tree.loadSound(name);
    }
}
