package galaxy.world.blocks.effect;

import arc.*;
import arc.graphics.*;
import arc.scene.ui.*;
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

            float availW = Core.graphics.getWidth() / Scl.scl() - 48f;
            float paneW = Math.max(280f, Math.min(availW, Vars.mobile ? 520f : 660f));
            float iconSize = Vars.mobile ? 52f : 68f;
            float dividerW = Math.max(220f, paneW - 36f);
            float textW = Math.max(160f, dividerW - iconSize - 14f);

            Color c = GalaxyFx.goldLight;
            ScrollPane pane = dialog.cont.pane(table -> {
                table.margin(10f, 12f, 10f, 18f).top().left();
                addEntry(table, c, "v221", "galaxy-aerobic-greenhouse", textW, iconSize, dividerW);
                addEntry(table, c, "v220", "galaxy-psionic-module", textW, iconSize, dividerW);
                addEntry(table, c, "v2116", "galaxy-spacecraft-command-t3", textW, iconSize, dividerW);
                addEntry(table, c, "v2115", "galaxy-magneto-howl", textW, iconSize, dividerW);
                addEntry(table, c, "v2114", "galaxy-biochemical-plant", textW, iconSize, dividerW);
                addEntry(table, c, "v2113", "galaxy-liquid-distribution-tower", textW, iconSize, dividerW);
                addEntry(table, c, "v2112", "galaxy-adaptive-armor-wall", textW, iconSize, dividerW);
                addEntry(table, c, "v2111", "item-source", textW, iconSize, dividerW);
                addEntry(table, c, "v2110", "galaxy-lithography-machine", textW, iconSize, dividerW);
                addEntry(table, c, "v219", "galaxy-changelog-database", textW, iconSize, dividerW);
                addEntry(table, c, "v218", "galaxy-steel-smelter", textW, iconSize, dividerW);
                addEntry(table, c, "v217", "galaxy-moon-crater1", textW, iconSize, dividerW);
                addEntry(table, c, "v216", "galaxy-ilmenite", textW, iconSize, dividerW);
                addEntry(table, c, "v215", "water-extractor", textW, iconSize, dividerW);
                addEntry(table, c, "v214", "galaxy-steel-drill", textW, iconSize, dividerW);
                addEntry(table, c, "v213", "galaxy-ilmenite-reducer", textW, iconSize, dividerW);
                addEntry(table, c, "v212", "galaxy-ultimate-solar-panel", textW, iconSize, dividerW);
                addEntry(table, c, "v211", "galaxy-changelog-database", textW, iconSize, dividerW);
                addEntry(table, c, "v210", "galaxy-psionic-pool1", textW, iconSize, dividerW);
                addEntry(table, c, "v20x", "galaxy-ultimate-injector", textW, iconSize, dividerW);
                addEntry(table, c, "v200", "galaxy-heavy-steel-core", textW, iconSize, dividerW);
                addEntry(table, c, "legacy1", "galaxy-polaris", textW, iconSize, dividerW);
                addEntry(table, c, "legacy2", "galaxy-bronze-plate", textW, iconSize, dividerW);
                addEntry(table, c, "legacy3", "galaxy-changelog-database", textW, iconSize, dividerW);
                addEntry(table, c, "legacy4", "galaxy-lightning-counter-wall", textW, iconSize, dividerW);
                addEntry(table, c, "legacy5", "galaxy-u5c-beam", textW, iconSize, dividerW);
                addEntry(table, c, "legacy6", "galaxy-eradicator", textW, iconSize, dividerW);
            }).width(paneW).growY().get();
            pane.setScrollingDisabled(true, false);

            dialog.show();
        }

        private void addEntry(Table table, Color color, String key, String spriteName, float textW, float iconSize, float dividerW){
            String title = Core.bundle.get("galaxy.changelog." + key + ".title");
            String desc = Core.bundle.get("galaxy.changelog." + key + ".desc");
            boolean hasIcon = Core.atlas.has(spriteName);
            float colW = hasIcon ? textW : dividerW;

            table.table(row -> {
                row.left().top();
                row.add(title + "\n" + desc).color(color).width(colW).wrap().left().top();
                if(hasIcon){
                    row.image(Core.atlas.find(spriteName)).size(iconSize).padLeft(10f).top();
                }
            }).width(dividerW).left().padBottom(8f).row();
            table.image().width(dividerW).height(2f).color(color).left().padBottom(10f).row();
        }
    }
}
