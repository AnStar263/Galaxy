package galaxy.world.blocks.production;

import arc.*;
import arc.graphics.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.graphics.*;
import mindustry.logic.*;
import mindustry.ui.*;
import mindustry.world.blocks.production.*;
import mindustry.world.meta.*;

/**
 * Psionic Extractor restricted to Taiyin (Moon):
 * - Runs at 100% base efficiency on Taiyin (campaign sectors and custom lunar maps).
 * - Runs at 0% efficiency everywhere else (Serpulo, Erekir, spacecraft space scene,
 *   and other planets/maps), producing no psionic fluid and consuming no power.
 */
public class PsionicExtractor extends SolidPump{
    public static final Stat planetConditionStat = new Stat("galaxy-planet-condition", StatCat.general);

    public PsionicExtractor(String name){
        super(name);
    }

    /** True only when the active world is Taiyin (Moon) and not inside the spacecraft space scene. */
    public static boolean isTaiyinPlanet(){
        if(Vars.state == null || Vars.state.rules == null) return false;
        if(SpacecraftSpaceSceneSystem.isInSpaceScene()) return false;
        return PlanetaryEnvironment.isMoonWorld();
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        drawPotentialLinks(x, y);

        if(isTaiyinPlanet()){
            int pct = Math.round(Math.max(
                (attribute != null ? sumAttribute(attribute, x, y) / size / size : 0f)
                    + percentSolid(x, y) * baseEfficiency,
                0f
            ) * 100f);
            drawPlaceText(Core.bundle.format("bar.efficiency", pct), x, y, valid);
        }else{
            drawPlaceText(Core.bundle.get("galaxy.psionic-extractor.place-invalid"), x, y, false);
        }
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(planetConditionStat, Core.bundle.get("galaxy.psionic-extractor.stat-planet"));
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("efficiency");
        addBar("efficiency", (PsionicExtractorBuild entity) -> new Bar(
            () -> isTaiyinPlanet()
                ? Core.bundle.formatFloat("bar.pumpspeed", entity.lastPump * 60f, 1)
                : Core.bundle.get("galaxy.psionic-extractor.bar-invalid"),
            () -> isTaiyinPlanet() ? Pal.ammo : Color.darkGray,
            () -> isTaiyinPlanet() ? entity.warmup * entity.efficiency : 0f
        ));
    }

    public class PsionicExtractorBuild extends SolidPumpBuild{
        @Override
        public float efficiencyScale(){
            return isTaiyinPlanet() ? super.efficiencyScale() : 0f;
        }

        @Override
        public boolean shouldConsume(){
            return isTaiyinPlanet() && super.shouldConsume();
        }

        @Override
        public BlockStatus status(){
            if(!isTaiyinPlanet()) return BlockStatus.noInput;
            return super.status();
        }

        @Override
        public double sense(LAccess sensor){
            if(sensor == LAccess.efficiency && !isTaiyinPlanet()) return 0.0;
            return super.sense(sensor);
        }
    }
}
