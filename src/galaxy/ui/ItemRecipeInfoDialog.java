package galaxy.ui;

import arc.*;
import arc.graphics.*;
import arc.scene.actions.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.ui.ItemRecipeDatabase.*;
import mindustry.*;
import mindustry.core.UI;
import mindustry.ctype.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.dialogs.*;
import mindustry.world.*;
import mindustry.world.meta.*;

/**
 * Enhanced Core Database ContentInfoDialog:
 * - Injects a "Last Updated" stat under General strictly for all Galaxy Mod Core Database entries.
 * - When viewing any Item, appends two clean vanilla-styled sections below Purpose & General:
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
        cont.clear();

        Table table = new Table();
        table.margin(10);

        // Compute stats every time, then inject Galaxy Mod metadata strictly for Galaxy DB entries
        Stats stats = content.computeStats();
        String lastUpdated = GalaxyContentMeta.getLastUpdated(content);
        if(lastUpdated != null){
            stats.add(GalaxyContentMeta.lastUpdatedStat, lastUpdated);
        }
        var statMap = stats.toMap();

        table.table(title1 -> {
            title1.image(content.uiIcon).size(Vars.iconXLarge).scaling(Scaling.fit);
            title1.add("[accent]" + content.localizedName + (Core.settings.getBool("console") ? "\n[gray]" + content.name : "")).padLeft(5);
        });

        table.row();

        if(Vars.state.isGame() && Vars.state.data.isPatched(content)){
            table.table(t -> {
                t.image(Icon.info).color(Pal.lightishGray);
                t.add("@database.patched").color(Pal.lightishGray).padLeft(4f);
            }).pad(4f).left();

            table.row();
        }

        if(content.description != null){
            var any = statMap.size > 0;

            if(any){
                table.add("@category.purpose").color(Pal.accent).fillX().padTop(10);
                table.row();
            }

            table.add("[lightgray]" + UI.formatIcons(content.displayDescription())).wrap().fillX().padLeft(any ? 10 : 0).width(500f).padTop(any ? 0 : 10).left();
            table.row();

            if(!stats.useCategories && any){
                table.add("@category.general").fillX().color(Pal.accent);
                table.row();
            }
        }

        for(StatCat cat : statMap.keys()){
            var map = statMap.get(cat);

            if(map.size == 0) continue;

            if(stats.useCategories){
                table.add(cat.localized()).color(Pal.accent).fillX();
                table.row();
            }

            for(Stat stat : map.keys()){
                table.table(inset -> {
                    inset.left();
                    stats.statInfo(inset.add("[lightgray]" + stat.localized() + ":[] ").left().top(), stat);
                    Seq<StatValue> arr = map.get(stat);
                    for(StatValue value : arr){
                        value.display(inset);
                        inset.add().size(10f);
                    }
                }).fillX().padLeft(10);
                table.row();
            }
        }

        if(content.details != null){
            table.add("[gray]" + (content.unlocked() || !content.hideDetails ? UI.formatIcons(content.details) : Iconc.lock + " " + Core.bundle.get("unlock.incampaign"))).pad(6).padTop(20).width(400f).wrap().fillX();
            table.row();
        }

        if(content.credit != null){
            table.row();
            table.add(Core.bundle.format("content.createdby", content.credit)).color(Color.gray).padTop(40f).row();
        }

        if(Core.settings.getBool("console")){
            table.button("@viewfields", Icon.link, Styles.grayt, () -> {
                Class<?> contentClass = content.getClass();
                if(contentClass.isAnonymousClass()) contentClass = contentClass.getSuperclass();

                Core.app.openURI("https://mindustrygame.github.io/wiki/Modding%20Classes/" + contentClass.getSimpleName());
            }).margin(8f).pad(4f).padTop(16f).size(300f, 50f).row();
        }

        content.displayExtra(table);

        if(content instanceof Item item){
            Seq<RecipeEntry> produced = ItemRecipeDatabase.getProducedBy(item);
            Seq<RecipeEntry> consumed = ItemRecipeDatabase.getConsumedIn(item);

            if(produced.any()){
                addRecipeSection(table, "@category.galaxy-produced-by", produced, item);
            }
            if(consumed.any()){
                addRecipeSection(table, "@category.galaxy-consumed-in", consumed, item);
            }
        }

        ScrollPane pane = new ScrollPane(table);
        table.marginRight(30f);
        cont.add(pane);

        if(isShown()){
            show(Core.scene, Actions.fadeIn(0f));
        }else{
            show();
        }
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
