package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.graphics.*;
import galaxy.world.blocks.defense.PsionicShieldWall.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.*;

import static mindustry.Vars.*;

/**
 * 灵能盾墙升级器: Links to a PsionicShieldWall and upgrades its shield level, max HP, and counter-missile module.
 */
public class PsionicWallUpgrader extends Block{
    public float linkRange = 160f;
    public ItemStack[] levelCost = ItemStack.with(GalaxyItems.psionicModule, 10, GalaxyItems.advancedWafer, 10);
    public ItemStack[] hpCost = ItemStack.with(GalaxyItems.psionicModule, 15, GalaxyItems.denseSteelPlate, 20);
    public ItemStack[] counterCost = ItemStack.with(GalaxyItems.psionicModule, 20, GalaxyItems.compositeFabric, 10);

    public PsionicWallUpgrader(String name){
        super(name);
        update = true;
        solid = true;
        destructible = true;
        configurable = true;
        clearOnDoubleTap = true;

        config(Point2.class, (PsionicWallUpgraderBuild build, Point2 point) -> {
            build.unlink();
            if(point != null){
                Building target = world.build(point.x, point.y);
                if(target instanceof PsionicShieldWallBuild wall && build.canLink(wall)){
                    build.linkPos = point.pack();
                    wall.linked = true;
                }
            }
        });

        config(Integer.class, (PsionicWallUpgraderBuild build, Integer action) -> {
            if(action == 0){
                build.unlink();
                return;
            }
            PsionicShieldWallBuild wall = build.linkedWall();
            if(wall == null) return;

            CoreBlock.CoreBuild core = build.team.core();
            if(core == null) return;

            if(action == 1 && wall.level < PsionicShieldWall.maxLevel){
                if(state.rules.infiniteResources || core.items.has(levelCost)){
                    if(!state.rules.infiniteResources) core.items.remove(levelCost);
                    wall.level++;
                    wall.applyUpgrades();
                    Sounds.blockPlace1.at(wall);
                }
            }else if(action == 2 && !wall.hpUpgraded){
                if(state.rules.infiniteResources || core.items.has(hpCost)){
                    if(!state.rules.infiniteResources) core.items.remove(hpCost);
                    wall.hpUpgraded = true;
                    wall.applyUpgrades();
                    Sounds.blockPlace1.at(wall);
                }
            }else if(action == 3 && !wall.counterUpgraded){
                if(state.rules.infiniteResources || core.items.has(counterCost)){
                    if(!state.rules.infiniteResources) core.items.remove(counterCost);
                    wall.counterUpgraded = true;
                    Sounds.blockPlace1.at(wall);
                }
            }
        });
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);
        Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, linkRange, GalaxyFx.psionicBlue);
    }

    public class PsionicWallUpgraderBuild extends Building{
        public int linkPos = -1;

        public @Nullable PsionicShieldWallBuild linkedWall(){
            if(linkPos == -1) return null;
            Building b = world.build(linkPos);
            if(b instanceof PsionicShieldWallBuild wall && wall.team == team && within(wall, linkRange + tilesize)){
                return wall;
            }
            return null;
        }

        public boolean canLink(PsionicShieldWallBuild wall){
            return wall != null && wall.team == team && !wall.linked && within(wall, linkRange + tilesize);
        }

        public void unlink(){
            PsionicShieldWallBuild wall = linkedWall();
            if(wall != null) wall.linked = false;
            linkPos = -1;
        }

        @Override
        public void updateTile(){
            if(linkPos != -1 && linkedWall() == null){
                linkPos = -1;
            }
        }

        @Override
        public void onRemoved(){
            super.onRemoved();
            unlink();
        }

        @Override
        public boolean onConfigureBuildTapped(Building other){
            if(this == other){
                deselect();
                return false;
            }
            if(other instanceof PsionicShieldWallBuild wall && canLink(wall)){
                configure(new Point2(wall.tileX(), wall.tileY()));
                return false;
            }
            return true;
        }

        @Override
        public void buildConfiguration(Table table){
            table.button(Icon.upOpen, Styles.cleari, () -> {
                deselect();
                showUpgradeDialog();
            }).size(48f).disabled(b -> linkedWall() == null);

            table.button(Icon.cancel, Styles.cleari, () -> configure(0))
                .size(48f).disabled(b -> linkedWall() == null);
        }

        private void showUpgradeDialog(){
            BaseDialog dialog = new BaseDialog(Core.bundle.get("galaxy.psionic.upgrader"));
            dialog.addCloseButton();
            rebuildDialog(dialog);
            dialog.show();
        }

        private void rebuildDialog(BaseDialog dialog){
            dialog.cont.clear();
            PsionicShieldWallBuild wall = linkedWall();
            if(wall == null){
                dialog.cont.add(Core.bundle.get("galaxy.psionic.no-link")).color(Pal.remove);
                return;
            }
            CoreBlock.CoreBuild core = team.core();

            dialog.cont.table(Tex.button, t -> {
                t.margin(12f);
                t.add(Core.bundle.get("galaxy.psionic.level") + ": Lv." + wall.level + " / " + PsionicShieldWall.maxLevel)
                    .color(GalaxyFx.psionicBlue).row();
                t.image().growX().height(3f).color(GalaxyFx.psionicBlue).pad(8f).row();

                // 1. Upgrade Level
                addUpgradeRow(t, Core.bundle.get("galaxy.psionic.upgrade-level"),
                    wall.level >= PsionicShieldWall.maxLevel, levelCost, core, () -> {
                        configure(1);
                        Time.run(2f, () -> rebuildDialog(dialog));
                    });

                // 2. HP Upgrade
                addUpgradeRow(t, Core.bundle.get("galaxy.psionic.upgrade-hp") + " (+50% HP)",
                    wall.hpUpgraded, hpCost, core, () -> {
                        configure(2);
                        Time.run(2f, () -> rebuildDialog(dialog));
                    });

                // 3. Counter Missile Upgrade
                addUpgradeRow(t, Core.bundle.get("galaxy.psionic.upgrade-counter"),
                    wall.counterUpgraded, counterCost, core, () -> {
                        configure(3);
                        Time.run(2f, () -> rebuildDialog(dialog));
                    });
            }).width(mobile ? 400f : 500f);
        }

        private void addUpgradeRow(Table parent, String label, boolean done, ItemStack[] cost, @Nullable CoreBlock.CoreBuild core, Runnable action){
            parent.table(row -> {
                row.left();
                row.add(label).left().growX();
                if(done){
                    row.add(Core.bundle.get("galaxy.psionic.unlocked")).color(Pal.accent).padLeft(8f);
                }else{
                    row.table(c -> {
                        for(ItemStack s : cost){
                            c.image(s.item.uiIcon).size(20f).padRight(3f);
                            int have = core == null ? 0 : core.items.get(s.item);
                            c.add((state.rules.infiniteResources ? "∞" : have) + "/" + s.amount)
                                .color(state.rules.infiniteResources || have >= s.amount ? Pal.accent : Pal.remove)
                                .padRight(8f);
                        }
                    });
                    boolean canAfford = state.rules.infiniteResources || (core != null && core.items.has(cost));
                    row.button(Icon.ok, Styles.cleari, action).size(40f).disabled(!canAfford);
                }
            }).growX().pad(6f).row();
        }

        @Override
        public void drawConfigure(){
            Draw.color(GalaxyFx.psionicBlue);
            Lines.square(x, y, size * tilesize / 2f + 1f);
            Drawf.dashCircle(x, y, linkRange, GalaxyFx.psionicBlue);

            PsionicShieldWallBuild other = linkedWall();
            if(other != null){
                Draw.color(GalaxyFx.psionicBlue);
                Lines.square(other.x, other.y, other.block.size * tilesize / 2f + 1f);

                float sin = Mathf.absin(Time.time, 6f, 1f);
                Tmp.v1.set(x, y).sub(other.x, other.y).limit((size / 2f + 1f) * tilesize + sin + 0.5f);
                float x2 = x - Tmp.v1.x, y2 = y - Tmp.v1.y;
                float x1 = other.x + Tmp.v1.x, y1 = other.y + Tmp.v1.y;
                int segs = Math.max(1, (int)(other.dst(x, y) / tilesize));

                Lines.stroke(4f, Pal.gray);
                Lines.dashLine(x1, y1, x2, y2, segs);
                Lines.stroke(2f, GalaxyFx.psionicBlue);
                Lines.dashLine(x1, y1, x2, y2, segs);

                float tM = Time.time * 1.5f;
                Drawf.tri(other.x, other.y, 5f, 15f, 180f - tM);
                Drawf.tri(other.x, other.y, 5f, 15f, -tM);
                Drawf.tri(other.x, other.y, 5f, 15f, 90f + tM);
                Drawf.tri(other.x, other.y, 5f, 15f, 270f + tM);
                Lines.square(other.x, other.y, other.block.size * tilesize / 2f, -tM);
            }
            Draw.reset();
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.i(linkPos);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            linkPos = read.i();
        }
    }
}
