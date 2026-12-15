package galaxy.world.blocks.effect;

import arc.*;
import arc.graphics.*;
import arc.scene.ui.layout.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.ui.dialogs.*;
import mindustry.world.*;

/**
 * Changelog Database block: Opens an in-game dialog displaying the localized Galaxy Mod changelog.
 */
public class ChangelogBlock extends Block{
    public ChangelogBlock(String name){
        super(name);
        update = true;
        solid = true;
        destructible = true;
        configurable = true;
    }

    public class ChangelogBuild extends Building{
        @Override
        public void buildConfiguration(Table table){
            deselect();
            showChangelog();
        }

        private void showChangelog(){
            BaseDialog dialog = new BaseDialog(Core.bundle.get("galaxy.changelog.title"));
            dialog.addCloseButton();

            Color c = GalaxyFx.goldLight;
            dialog.cont.pane(table -> {
                table.margin(12f).top();
                addEntry(table, c, "v2114", "galaxy-biochemical-plant");
                addEntry(table, c, "v2113", "galaxy-liquid-distribution-tower");
                addEntry(table, c, "v2112", "galaxy-adaptive-armor-wall");
                addEntry(table, c, "v2111", "item-source");
                addEntry(table, c, "v2110", "galaxy-lithography-machine");
                addEntry(table, c, "v219", "galaxy-changelog-database");
                addEntry(table, c, "v218", "galaxy-steel-smelter");
                addEntry(table, c, "v217", "galaxy-moon-crater1");
                addEntry(table, c, "v216", "galaxy-ilmenite");
                addEntry(table, c, "v215", "water-extractor");
                addEntry(table, c, "v214", "galaxy-steel-drill");
                addEntry(table, c, "v213", "galaxy-ilmenite-reducer");
                addEntry(table, c, "v212", "galaxy-ultimate-solar-panel");
                addEntry(table, c, "v211", "galaxy-changelog-database");
                addEntry(table, c, "v210", "galaxy-psionic-pool1");
                addEntry(table, c, "v20x", "galaxy-ultimate-injector");
                addEntry(table, c, "v200", "galaxy-heavy-steel-core");
                addEntry(table, c, "legacy1", "galaxy-polaris");
                addEntry(table, c, "legacy2", "galaxy-bronze-plate");
                addEntry(table, c, "legacy3", "galaxy-changelog-database");
                addEntry(table, c, "legacy4", "galaxy-lightning-counter-wall");
                addEntry(table, c, "legacy5", "galaxy-u5c-beam");
                addEntry(table, c, "legacy6", "galaxy-eradicator");
            }).width(Vars.mobile ? 440f : 560f);

            dialog.show();
        }

        private void addEntry(Table table, Color color, String key, String spriteName){
            String title = Core.bundle.get("galaxy.changelog." + key + ".title");
            String desc = Core.bundle.get("galaxy.changelog." + key + ".desc");
            table.table(row -> {
                row.left();
                row.add(title + "\n" + desc).color(color).wrap().growX().left();
                if(Core.atlas.has(spriteName)){
                    row.image(Core.atlas.find(spriteName)).size(72f).padLeft(10f);
                }
            }).growX().padBottom(8f).row();
            table.image().growX().height(2f).color(color).padBottom(10f).row();
        }
    }
}
