package galaxy.world.blocks.power;

import arc.*;
import arc.util.*;
import mindustry.core.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.blocks.power.*;
import mindustry.world.meta.*;

/**
 * Solar generator with integrated buffered battery capacity.
 * Ensures the building registers in both PowerGraph.batteries and PowerGraph.producers
 * so it simultaneously generates solar power and stores/discharges buffered energy.
 */
public class SolarBatteryPanel extends SolarGenerator{
    public SolarBatteryPanel(String name){
        super(name);
        outputsPower = true;
        consumesPower = true;
        canOverdrive = false;
    }

    @Override
    public void setStats(){
        super.setStats();
        if(consPower != null && consPower.buffered){
            stats.remove(Stat.powerCapacity);
            stats.add(Stat.powerCapacity, consPower.capacity, StatUnit.powerUnits);
        }
    }

    @Override
    public void setBars(){
        super.setBars();
        if(consPower != null && consPower.buffered){
            float capacity = consPower.capacity;
            addBar("battery", entity -> new Bar(
                () -> Core.bundle.format("bar.poweramount",
                    Float.isNaN(entity.power.status * capacity)
                        ? "<ERROR>"
                        : UI.formatAmount((int)(entity.power.status * capacity))),
                () -> Pal.powerBar,
                () -> entity.power.status
            ));
        }
    }

    public class SolarBatteryPanelBuild extends SolarGeneratorBuild{
        @Override
        public void updateTile(){
            super.updateTile();
            // PowerGraph.add() puts buffered producers only into `batteries`; register as producer too
            if(power != null && power.graph != null && !power.graph.producers.contains(this)){
                power.graph.producers.add(this);
            }
        }
    }
}
