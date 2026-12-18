package galaxy.spacecraft.system;

import arc.*;
import mindustry.game.Objectives.*;
import mindustry.type.*;

/**
 * Campaign progression gate (3.B): requires piloting and landing a DIY Spacecraft
 * on the target planet before its sectors can be launched into from the Star Map.
 */
public class SpacecraftLandedObjective implements Objective{
    public Planet planet;

    public SpacecraftLandedObjective(Planet planet){
        this.planet = planet;
    }

    protected SpacecraftLandedObjective(){}

    @Override
    public boolean complete(){
        return SpacecraftFleetSystem.hasLandedOn(planet);
    }

    @Override
    public String display(){
        String pName = planet != null && planet.localizedName != null ? planet.localizedName : (planet != null ? planet.name : "Planet");
        return Core.bundle != null && Core.bundle.has("galaxy.space.objective.land")
            ? Core.bundle.format("galaxy.space.objective.land", pName)
            : ("Land on " + pName + " via a DIY Spacecraft");
    }
}
