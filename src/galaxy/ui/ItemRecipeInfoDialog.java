package galaxy.ui;

import arc.*;
import arc.graphics.*;
import arc.scene.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.ui.ItemRecipeDatabase.*;
import mindustry.*;
import mindustry.ctype.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;
import mindustry.world.*;

/**
 * Enhanced Core Database ContentInfoDialog:
 * When viewing any Item, appends two clean vanilla-styled sections below Purpose & General:
 *   - Produced By (产生于): shows producer factory/ore/drill icons + full recipe rows
 *   - Consumed In (消耗于): shows consumer factory/generator/unit-factory icons + full recipe rows
 * Clicking any factory, item, liquid, or unit icon navigates directly to its database page.
 */
public class ItemRecipeInfoDialog extends ContentInfoDialog{
    private static boolean installed = false;

    public static void install(){
        if(installed || Vars.headless) return;
        installed = true;

        Events.on(ClientLoadEvent.class, e -> {
            if(Vars.ui != null && !(Vars.ui.content instanceof ItemRecipeInfoDialog)){
                Vars.ui.content = new ItemRecipeInfoDialog();
            }
        });
    }

    @Override
    public void show(UnlockableContent content){
        super.show(content);

        if(!(content instanceof Item item)) return;

        Table body = findContentTable();
        if(body == null) return;

        Seq<RecipeEntry> produced = ItemRecipeDatabase.getProducedBy(item);
        Seq<RecipeEntry> consumed = ItemRecipeDatabase.getConsumedIn(item);

        if(produced.any()){
            addRecipeSection(body, "@category.galaxy-produced-by", produced, item);
        }
        if(consumed.any()){
            addRecipeSection(body, "@category.galaxy-consumed-in", consumed, item);
        }
    }

    private Table findContentTable(){
        for(Cell<?> cell : cont.getCells()){
            Element el = cell.get();
            if(el instanceof ScrollPane pane && pane.getWidget() instanceof Table t){
                return t;
            }
        }
        return null;
    }

    private void addRecipeSection(Table parent, String headerKey, Seq<RecipeEntry> entries, Item focusItem){
        parent.row();
        parent.add(headerKey).color(Pal.accent).fillX().padTop(12f).left();
        parent.row();

        parent.table(list -> {
            list.left().defaults().left().growX().padTop(3f).padBottom(2f);
            for(RecipeEntry entry : entries){
                list.table(Styles.grayPanel, row -> buildRecipeRow(row, entry, focusItem))
                    .left().growX().row();
            }
        }).fillX().padLeft(10f).padTop(4f);
        parent.row();
    }

    private void buildRecipeRow(Table row, RecipeEntry e, Item focusItem){
        row.left().margin(5f, 8f, 5f, 8f);

        // 1. Producer / Consumer block icon (factory / ore / generator / unit factory)
        row.add(makeContentButton(e.block, 34f, false)).size(36f).padRight(6f);

        // Subtle vertical divider between machine icon and recipe flow
        row.image().color(Pal.gray).width(2f).height(28f).padRight(8f);

        // 2. Special compact rendering for Mining sources
        if(e.kind == ItemRecipeDatabase.KIND_MINING && e.miningDrills.any()){
            row.table(flow -> {
                flow.left();
                int shown = Math.min(e.miningDrills.size, 5);
                for(int i = 0; i < shown; i++){
                    flow.add(makeContentButton(e.miningDrills.get(i), 26f, false)).size(28f).padRight(3f);
                }
                if(e.miningDrills.size > shown){
                    flow.add("+" + (e.miningDrills.size - shown)).color(Color.lightGray).fontScale(0.8f).padRight(4f);
                }
                flow.image(Icon.rightSmall).color(Pal.accent).size(16f).padLeft(4f).padRight(6f);
                flow.add(makeItemStackButton(e.itemOutputs[0], 26f, e.itemOutputs[0].item == focusItem)).size(28f);
            }).left().growX();

            row.add(Core.bundle.get("galaxy.recipe.mining"))
                .color(Color.lightGray).fontScale(0.82f).padLeft(6f).right();
            return;
        }

        // 3. Standard recipe flow: [Inputs] -> [Outputs]
        row.table(flow -> {
            flow.left();
            boolean firstIn = true;

            if(e.unitInput != null){
                flow.add(makeContentButton(e.unitInput, 26f, false)).size(28f);
                firstIn = false;
            }
            if(e.itemInputs != null){
                for(ItemStack in : e.itemInputs){
                    if(!firstIn) addPlus(flow);
                    flow.add(makeItemStackButton(in, 26f, in.item == focusItem)).size(28f);
                    firstIn = false;
                }
            }
            if(e.liquidInputs != null){
                for(LiquidStack liq : e.liquidInputs){
                    if(!firstIn) addPlus(flow);
                    flow.add(makeLiquidStackButton(liq, 26f)).size(28f);
                    firstIn = false;
                }
            }

            if(!firstIn){
                flow.image(Icon.rightSmall).color(Pal.accent).size(16f).padLeft(6f).padRight(6f);
            }else if(e.kind == ItemRecipeDatabase.KIND_MINING){
                flow.image(Icon.rightSmall).color(Pal.accent).size(16f).padLeft(2f).padRight(6f);
            }

            boolean firstOut = true;
            if(e.unitOutput != null){
                flow.add(makeContentButton(e.unitOutput, 26f, false)).size(28f);
                firstOut = false;
            }else if(e.unitUpgradeGeneric){
                flow.add(Core.bundle.get("galaxy.recipe.upgrade")).color(Pal.accent).fontScale(0.84f);
                firstOut = false;
            }

            if(e.itemOutputs != null){
                int maxOut = e.chanceOutput ? Math.min(e.itemOutputs.length, 4) : e.itemOutputs.length;
                for(int i = 0; i < maxOut; i++){
                    ItemStack out = e.itemOutputs[i];
                    if(!firstOut) addPlus(flow);
                    flow.add(makeItemStackButton(out, 26f, out.item == focusItem)).size(28f);
                    firstOut = false;
                }
                if(e.chanceOutput && e.itemOutputs.length > maxOut){
                    flow.add("...").color(Color.lightGray).padLeft(3f);
                }
            }

            if(e.liquidOutputs != null){
                for(LiquidStack liq : e.liquidOutputs){
                    if(!firstOut) addPlus(flow);
                    flow.add(makeLiquidStackButton(liq, 26f)).size(28f);
                    firstOut = false;
                }
            }

            if(e.powerOutput > 0.01f){
                if(!firstOut) addPlus(flow);
                flow.image(Icon.power).color(Pal.powerLight).size(18f).padRight(3f);
                flow.add("+" + Strings.autoFixed(e.powerOutput, 0) + "/s")
                    .color(Pal.powerLight).fontScale(0.84f);
            }
        }).left().growX();

        // 4. Right side metadata (locked badge in campaign + craft time or chance label)
        if(e.recipeUnlock != null && !e.recipeUnlock.isAvailable()){
            row.image(Icon.lock).color(Pal.remove).size(16f).padLeft(6f).right();
        }
        if(e.chanceOutput){
            row.add(Core.bundle.get("galaxy.recipe.chance"))
                .color(Color.lightGray).fontScale(0.80f).padLeft(6f).right();
        }else if(e.craftTime > 0f){
            row.add(Strings.autoFixed(e.craftTime / 60f, 1) + "s")
                .color(Color.lightGray).fontScale(0.82f).padLeft(6f).right();
        }
    }

    private void addPlus(Table row){
        row.add("+").color(Pal.lightishGray).fontScale(0.82f).padLeft(3f).padRight(3f);
    }

    private Button makeContentButton(UnlockableContent target, float iconSize, boolean highlight){
        Button btn = new Button(Styles.cleari);
        btn.add(new Image(target.uiIcon)).size(iconSize).scaling(Scaling.fit);
        if(highlight){
            btn.setColor(Pal.accent);
        }
        btn.clicked(() -> {
            if(Vars.ui != null && Vars.ui.content != null){
                Vars.ui.content.show(target);
            }
        });
        btn.addListener(new Tooltip(t -> {
            t.background(Tex.button).margin(4f, 8f, 4f, 8f);
            t.add(target.localizedName).color(Pal.accent);
        }));
        return btn;
    }

    private Button makeItemStackButton(ItemStack stack, float iconSize, boolean isFocus){
        Button btn = new Button(Styles.cleari);
        Stack s = new Stack();
        s.add(new Table(o -> {
            o.center();
            o.add(new Image(stack.item.uiIcon)).size(iconSize).scaling(Scaling.fit);
        }));
        if(stack.amount > 0){
            s.add(new Table(t -> {
                t.right().bottom();
                t.add(String.valueOf(stack.amount))
                    .style(Styles.outlineLabel)
                    .color(isFocus ? Pal.accent : Color.white)
                    .fontScale(0.72f);
                t.pack();
            }));
        }
        btn.add(s).size(iconSize);
        btn.clicked(() -> {
            if(Vars.ui != null && Vars.ui.content != null){
                Vars.ui.content.show(stack.item);
            }
        });
        btn.addListener(new Tooltip(t -> {
            t.background(Tex.button).margin(4f, 8f, 4f, 8f);
            t.add(stack.item.localizedName + " ×" + stack.amount).color(Color.white);
        }));
        return btn;
    }

    private Button makeLiquidStackButton(LiquidStack stack, float iconSize){
        Button btn = new Button(Styles.cleari);
        Stack s = new Stack();
        s.add(new Table(o -> {
            o.center();
            o.add(new Image(stack.liquid.uiIcon)).size(iconSize).scaling(Scaling.fit);
        }));
        float perSec = stack.amount * 60f;
        if(perSec > 0.01f){
            s.add(new Table(t -> {
                t.right().bottom();
                t.add(Strings.autoFixed(perSec, 1))
                    .style(Styles.outlineLabel)
                    .color(Color.sky)
                    .fontScale(0.66f);
                t.pack();
            }));
        }
        btn.add(s).size(iconSize);
        btn.clicked(() -> {
            if(Vars.ui != null && Vars.ui.content != null){
                Vars.ui.content.show(stack.liquid);
            }
        });
        btn.addListener(new Tooltip(t -> {
            t.background(Tex.button).margin(4f, 8f, 4f, 8f);
            t.add(stack.liquid.localizedName + " " + Strings.autoFixed(perSec, 1) + "/s").color(Color.sky);
        }));
        return btn;
    }
}
