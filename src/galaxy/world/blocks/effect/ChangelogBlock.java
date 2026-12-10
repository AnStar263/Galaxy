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
 * 数据库 (更新日志): Opens an in-game dialog displaying the Galaxy Mod changelog & rewrite history.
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
                addEntry(table, c, "v2.0.0 (Mindustry v160.8 Java重写):",
                    "由 Mindustry v5 (1.7.9) 全面重写为原生 Java Mod！\n- 保留全部26种物品、2种液体、22座工厂、18座炮塔、8种单位与机甲\n- 完整重构多帧工厂动画、手摇发电机、闪电反击墙、灵能盾墙与可用版升级器\n- 重构机甲平台为 v8 单位工厂，接入完整科技树",
                    "galaxy-heavy-steel-core");
                addEntry(table, c, "6月27日 · 炮塔:", "添加北极星", "galaxy-polaris");
                addEntry(table, c, "6月28日 · 贴图:", "重绘青铜板、铁矿、铝矿、钢索、钢板、硅晶电池等大批贴图", "galaxy-bronze-plate");
                addEntry(table, c, "6月29日 · 方块:", "添加更新日志数据库", "galaxy-changelog-database");
                addEntry(table, c, "7月15-16日 · 防御:", "添加闪电反击墙，受击发射追踪电弧导弹", "galaxy-lightning-counter-wall");
                addEntry(table, c, "7月20-21日 · 炮塔:", "添加集射炮、U5-C光束炮", "galaxy-u5c-beam");
                addEntry(table, c, "7月16-27日 · 单位:", "添加散播者、清除者、激光浮游炮", "galaxy-eradicator");
            }).width(Vars.mobile ? 440f : 560f);

            dialog.show();
        }

        private void addEntry(Table table, Color color, String title, String desc, String spriteName){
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
