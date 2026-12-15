package galaxy.world.consumers;

import arc.scene.ui.layout.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.*;
import mindustry.world.blocks.units.*;
import mindustry.world.consumers.*;
import mindustry.world.meta.*;

/**
 * Conditional liquid consumer for a UnitFactory that only applies when the
 * selected production plan matches {@code targetUnit}, leaving all other plans
 * (including vanilla units) completely unaffected.
 */
public class UnitPlanConsumeLiquid extends ConsumeLiquid{
    public final UnitType targetUnit;

    public UnitPlanConsumeLiquid(UnitType targetUnit, Liquid liquid, float amount){
        super(liquid, amount);
        this.targetUnit = targetUnit;
    }

    private boolean matches(Building build){
        return build instanceof UnitFactory.UnitFactoryBuild uf && uf.unit() == targetUnit;
    }

    @Override
    public float efficiency(Building build){
        return matches(build) ? super.efficiency(build) : 1f;
    }

    @Override
    public void update(Building build){
        if(matches(build)){
            super.update(build);
        }
    }

    @Override
    public void build(Building build, Table table){
        boolean[] wasActive = {false};
        table.table(cont -> {
            Runnable rebuild = () -> {
                cont.clear();
                if(matches(build)){
                    cont.add(new ReqImage(liquid.uiIcon, () -> build.liquids != null && build.liquids.get(liquid) > 0f))
                        .size(Vars.iconMed).top().left();
                }
            };
            wasActive[0] = matches(build);
            rebuild.run();
            cont.update(() -> {
                boolean active = matches(build);
                if(active != wasActive[0]){
                    wasActive[0] = active;
                    rebuild.run();
                }
            });
        }).left();
    }

    @Override
    public void display(Stats stats){
        stats.add(Stat.input, table -> {
            table.row();
            table.table(t -> {
                t.left();
                t.image(targetUnit.uiIcon).size(24f).padRight(4f);
                t.add(targetUnit.localizedName + ": ").color(Pal.accent).padRight(6f);
                StatValues.liquid(liquid, amount * 60f, true).display(t);
            }).left().padTop(2f);
        });
    }
}
