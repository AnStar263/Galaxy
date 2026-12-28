package galaxy.ui;

import arc.*;
import arc.graphics.*;
import arc.input.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.*;
import arc.scene.event.*;
import arc.scene.style.*;
import arc.scene.ui.*;
import arc.scene.ui.ImageButton.*;
import arc.scene.ui.Tooltip.*;
import arc.scene.ui.layout.Stack;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.system.*;
import galaxy.world.meta.*;
import galaxy.world.meta.OptionalBuildMaterials.*;
import mindustry.ai.*;
import mindustry.ai.types.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.ctype.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.game.EventType.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.input.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.ui.fragments.*;
import mindustry.world.*;
import mindustry.world.blocks.ConstructBlock.*;
import mindustry.world.meta.*;

import java.util.*;

import static mindustry.Vars.*;

/**
 * Custom PlacementFragment adding a vertical planet-filter bar on the far left of the
 * build menu (first button: All; remaining buttons: active planets resolved from each
 * planet's native TechTree and shownPlanets).
 */
public class GalaxyPlacementFragment extends PlacementFragment{
    private static final int rowWidth = 4;
    public static final int ROCKET_TAB = Category.all.length;
    public static final int TAB_COUNT = Category.all.length + 1;
    private static boolean installed = false;
    private static final WidgetGroup parkedOldGroup = new WidgetGroup();

    private final Seq<Block> returnArray = new Seq<>(), returnArray2 = new Seq<>();
    private final IntSeq returnTabArray = new IntSeq();
    private final boolean[] tabEmpty = new boolean[TAB_COUNT];
    private final IntMap<Block> selectedTabBlocks = new IntMap<>();
    private final IntFloatMap tabScrollPositions = new IntFloatMap();
    private int currentTab = Category.distribution.ordinal();

    private final ObjectMap<Planet, ObjectSet<Block>> planetBlockMap = new ObjectMap<>();
    private final ObjectSet<Block> techTreeAssignedBlocks = new ObjectSet<>();
    private final Seq<Planet> activePlanets = new Seq<>();
    private boolean planetIndexBuilt = false;
    private @Nullable Planet selectedPlanet = null;
    private float planetScrollY = 0f;
    private float categoryScrollY = 0f;
    private boolean optionalMaterialsExpanded = false;
    private @Nullable Block lastOptionalBlock = null;

    private @Nullable Block menuHoverBlock;
    private @Nullable Displayable hover;
    private @Nullable Building lastFlowBuild, nextFlowBuild;
    private @Nullable Object lastDisplayState;
    private @Nullable Team lastTeam;
    private boolean wasHovered;
    private Table blockTable, toggler, topTable, blockCatTable, commandTable;
    private Stack mainStack;
    private ScrollPane blockPane;
    private Runnable rebuildCommand;
    private boolean blockSelectEnd, wasCommandMode;
    private int blockSelectSeq;
    private long blockSelectSeqMillis;

    private final KeyBind[] blockSelect = {
        Binding.blockSelect01,
        Binding.blockSelect02,
        Binding.blockSelect03,
        Binding.blockSelect04,
        Binding.blockSelect05,
        Binding.blockSelect06,
        Binding.blockSelect07,
        Binding.blockSelect08,
        Binding.blockSelect09,
        Binding.blockSelect10,
        Binding.blockSelectLeft,
        Binding.blockSelectRight,
        Binding.blockSelectUp,
        Binding.blockSelectDown
    };

    public static void install(){
        if(installed || headless) return;
        installed = true;

        Events.on(ClientLoadEvent.class, e -> {
            if(ui == null || ui.hudfrag == null) return;
            PlacementFragment oldFrag = ui.hudfrag.blockfrag;
            if(oldFrag instanceof GalaxyPlacementFragment) return;

            Group targetParent = ui.hudGroup;
            int zIndex = -1;

            if(oldFrag != null){
                try{
                    Table oldToggler = Reflect.get(oldFrag, "toggler");
                    if(oldToggler != null){
                        if(oldToggler.parent != null){
                            targetParent = oldToggler.parent;
                            zIndex = oldToggler.getZIndex();
                            oldToggler.remove();
                        }
                        // Keep oldToggler parented off-scene so legacy listeners never NPE on rebuild()
                        parkedOldGroup.addChild(oldToggler);
                    }
                }catch(Throwable t){
                    Log.err("Failed to detach vanilla PlacementFragment toggler cleanly", t);
                }
            }

            GalaxyPlacementFragment custom = new GalaxyPlacementFragment();
            ui.hudfrag.blockfrag = custom;
            custom.build(targetParent);
            if(zIndex >= 0 && custom.toggler != null){
                custom.toggler.setZIndex(zIndex);
            }
        });
    }

    public GalaxyPlacementFragment(){
        // Note: super() already registers WorldLoadEvent and UnlockEvent calling this.rebuild().
        Events.on(WorldLoadEvent.class, event -> {
            selectedPlanet = null;
            planetIndexBuilt = false;
            planetScrollY = 0f;
            categoryScrollY = 0f;
            optionalMaterialsExpanded = false;
            lastOptionalBlock = null;
        });

        Events.on(ResetEvent.class, event -> {
            selectedTabBlocks.clear();
            tabScrollPositions.clear();
            selectedPlanet = null;
            planetScrollY = 0f;
            categoryScrollY = 0f;
            optionalMaterialsExpanded = false;
            lastOptionalBlock = null;
        });

        Events.run(Trigger.unitCommandChange, () -> {
            if(rebuildCommand != null){
                rebuildCommand.run();
            }
        });

        Events.run(Trigger.update, () -> {
            if(lastFlowBuild != null && lastFlowBuild != nextFlowBuild){
                if(lastFlowBuild.flowItems() != null) lastFlowBuild.flowItems().stopFlow();
                if(lastFlowBuild.liquids != null) lastFlowBuild.liquids.stopFlow();
            }

            lastFlowBuild = nextFlowBuild;

            if(nextFlowBuild != null){
                if(nextFlowBuild.flowItems() != null) nextFlowBuild.flowItems().updateFlow();
                if(nextFlowBuild.liquids != null) nextFlowBuild.liquids.updateFlow();
            }
        });
    }

    @Override
    public Displayable hover(){
        return hover;
    }

    @Override
    public void rebuild(){
        if(toggler == null || toggler.parent == null) return;
        Group group = toggler.parent;
        int index = toggler.getZIndex();
        toggler.remove();
        build(group);
        toggler.setZIndex(index);
        lastDisplayState = null;
    }

    private void ensurePlanetBlockIndex(){
        if(planetIndexBuilt) return;
        planetIndexBuilt = true;
        planetBlockMap.clear();
        techTreeAssignedBlocks.clear();

        // Pass 1: native planet TechTrees determine primary planet ownership (keeps Serpulo vs Moon cleanly separated)
        for(Planet p : content.planets()){
            if(!isPlayablePlanet(p)) continue;
            if(p.techTree != null){
                ObjectSet<Block> set = planetBlockMap.get(p, ObjectSet::new);
                p.techTree.each(node -> {
                    if(node.content instanceof Block b){
                        set.add(b);
                        techTreeAssignedBlocks.add(b);
                    }
                });
            }
        }

        // Pass 2: fallback for blocks not attached to any TechTree (skipping universal sandbox blocks with empty shownPlanets)
        for(Block b : content.blocks()){
            if(techTreeAssignedBlocks.contains(b)) continue;
            if(b.shownPlanets.isEmpty()) continue;

            boolean addedFromTabs = false;
            if(b.databaseTabs != null && !b.databaseTabs.isEmpty()){
                for(UnlockableContent tab : b.databaseTabs){
                    if(tab instanceof Planet p && isPlayablePlanet(p)){
                        planetBlockMap.get(p, ObjectSet::new).add(b);
                        addedFromTabs = true;
                    }
                }
            }
            if(!addedFromTabs){
                for(Planet p : b.shownPlanets){
                    if(!isPlayablePlanet(p)) continue;
                    planetBlockMap.get(p, ObjectSet::new).add(b);
                }
            }
        }
    }

    /** Returns true for DIY spacecraft / rocket blocks shown in the dedicated Rocket category tab. */
    public static boolean isRocketBlock(Block block){
        return block instanceof SpacecraftModuleBlock
            || block instanceof SpacecraftDockyardBlock
            || block instanceof SpacecraftLaunchPadBlock
            || block instanceof SpacecraftLandingBeaconBlock;
    }

    private static int tabOf(Block block){
        return isRocketBlock(block) ? ROCKET_TAB : block.category.ordinal();
    }

    private void setCurrentTab(int tab){
        currentTab = Mathf.clamp(tab, 0, TAB_COUNT - 1);
        currentCategory = currentTab < Category.all.length ? Category.all[currentTab] : Category.effect;
    }

    private static boolean isPlayablePlanet(Planet p){
        return p != null && p != Planets.sun && p.visible && p.accessible;
    }

    private void refreshActivePlanets(){
        ensurePlanetBlockIndex();
        activePlanets.clear();
        boolean campaign = state != null && state.isCampaign();

        for(Planet p : content.planets()){
            if(!isPlayablePlanet(p)) continue;
            if(campaign && !SpacecraftFleetSystem.hasVisitedPlanet(p)) continue;
            ObjectSet<Block> set = planetBlockMap.get(p);
            if(set == null || set.isEmpty()) continue;

            boolean hasUnlocked = false;
            for(Block b : set){
                if(b.isVisible() && unlocked(b)){
                    hasUnlocked = true;
                    break;
                }
            }
            if(hasUnlocked){
                activePlanets.add(p);
            }
        }

        if(selectedPlanet != null && !activePlanets.contains(selectedPlanet)){
            selectedPlanet = null;
        }
    }

    private boolean matchesPlanet(Block block){
        if(selectedPlanet == null) return true;
        ensurePlanetBlockIndex();
        ObjectSet<Block> set = planetBlockMap.get(selectedPlanet);
        return set != null && set.contains(block);
    }

    private boolean updatePick(InputHandler input){
        Tile tile = world.tileWorld(Core.input.mouseWorldX(), Core.input.mouseWorldY());
        if(tile != null && Core.input.keyTap(Binding.pick) && player.isBuilder() && !Core.scene.hasDialog()){
            var build = tile.build;

            if(build != null && build.inFogTo(player.team())){
                build = null;
            }

            Block tryBlock = build == null ? null : build instanceof ConstructBuild c ? c.current : build.block;
            Object tryConfig = build == null || !build.block.copyConfig ? null : build.config();

            for(BuildPlan req : player.unit().plans()){
                if(!req.breaking && req.block.bounds(req.x, req.y, Tmp.r1).contains(Core.input.mouseWorld())){
                    tryBlock = req.block;
                    tryConfig = req.config;
                    break;
                }
            }

            if(tryBlock == null && state.rules.editor){
                tryBlock =
                    tile.block() != Blocks.air ? tile.block() :
                    tile.overlay() != Blocks.air ? tile.overlay() :
                    tile.floor() != Blocks.air ? tile.floor() : null;
            }

            if(tryBlock != null && build == null && tryConfig == null){
                tryConfig = tryBlock.getConfig(tile);
            }

            if(tryBlock != null && ((tryBlock.isVisible() && unlocked(tryBlock)) || state.rules.editor)){
                input.block = tryBlock;
                tryBlock.lastConfig = tryConfig;
                if(tryBlock.isVisible()){
                    setCurrentTab(tabOf(tryBlock));
                    if(selectedPlanet != null && !matchesPlanet(tryBlock)){
                        selectedPlanet = null;
                        Core.app.post(this::rebuild);
                    }
                }
                tryBlock.onPicked(tile);
                return true;
            }
        }
        return false;
    }

    private boolean gridUpdate(InputHandler input){
        tabScrollPositions.put(currentTab, blockPane.getScrollY());

        if(updatePick(input)){
            return true;
        }

        if(ui.chatfrag.shown() || ui.consolefrag.shown() || Core.scene.hasKeyboard()) return false;

        for(int i = 0; i < blockSelect.length; i++){
            if(Core.input.keyTap(blockSelect[i])){
                if(i > 9){
                    Seq<Block> blocks = getUnlockedByTab(currentTab);
                    Block currentBlock = getSelectedBlockForTab(currentTab);
                    for(int j = 0; j < blocks.size; j++){
                        if(blocks.get(j) == currentBlock){
                            switch(i){
                                case 10 -> j = (j - 1 + blocks.size) % blocks.size;
                                case 11 -> j = (j + 1) % blocks.size;
                                case 12 -> {
                                    j = (j > 3 ? j - 4 : blocks.size - blocks.size % 4 + j);
                                    j -= (j < blocks.size ? 0 : 4);
                                }
                                case 13 -> j = (j < blocks.size - 4 ? j + 4 : j % 4);
                            }
                            input.block = blocks.get(j);
                            selectedTabBlocks.put(currentTab, input.block);
                            break;
                        }
                    }
                }else if(blockSelectEnd || Time.timeSinceMillis(blockSelectSeqMillis) > 400){
                    if(!getUnlockedByTab(i).isEmpty()){
                        setCurrentTab(i);
                        if(input.block != null){
                            input.block = getSelectedBlockForTab(currentTab);
                        }
                        blockSelectEnd = false;
                        blockSelectSeq = 0;
                        blockSelectSeqMillis = Time.millis();
                    }
                }else{
                    if(blockSelectSeq == 0){
                        blockSelectSeq = i + 1;
                    }else{
                        i += (blockSelectSeq - (i != 9 ? 0 : 1)) * 10;
                        blockSelectEnd = true;
                    }
                    Seq<Block> blocks = getByTab(currentTab);
                    if(i >= blocks.size || !unlocked(blocks.get(i))) return true;
                    input.block = (i < blocks.size) ? blocks.get(i) : null;
                    selectedTabBlocks.put(currentTab, input.block);
                    blockSelectSeqMillis = Time.millis();
                }
                return true;
            }
        }

        if(Core.input.keyTap(Binding.categoryPrev)){
            int i = 0;
            do{
                setCurrentTab((currentTab - 1 + TAB_COUNT) % TAB_COUNT);
                i++;
            }while(tabEmpty[currentTab] && i < TAB_COUNT);
            input.block = getSelectedBlockForTab(currentTab);
            return true;
        }

        if(Core.input.keyTap(Binding.categoryNext)){
            int i = 0;
            do{
                setCurrentTab((currentTab + 1) % TAB_COUNT);
                i++;
            }while(tabEmpty[currentTab] && i < TAB_COUNT);
            input.block = getSelectedBlockForTab(currentTab);
            return true;
        }

        if(Core.input.keyTap(Binding.blockInfo)){
            if(hovered() instanceof Unit unit && unit.type.unlockedNow()){
                ui.content.show(unit.type());
            }else{
                var build = world.buildWorld(Core.input.mouseWorld().x, Core.input.mouseWorld().y);
                Block hovering = build == null ? null : build instanceof ConstructBuild c ? c.current : build.block;
                Block displayBlock = menuHoverBlock != null ? menuHoverBlock : input.block != null ? input.block : hovering;
                if(displayBlock != null && displayBlock.unlockedNow()){
                    ui.content.show(displayBlock);
                    Events.fire(new BlockInfoEvent());
                }
            }
        }

        return false;
    }

    @Override
    public void build(Group parent){
        refreshActivePlanets();

        parent.fill(full -> {
            toggler = full;
            full.bottom().right().visible(() -> ui.hudfrag.shown());

            full.table(frame -> {
                Runnable rebuildCategory = () -> {
                    blockTable.clear();
                    blockTable.top().margin(5);

                    int index = 0;

                    ButtonGroup<ImageButton> group = new ButtonGroup<>();
                    group.setMinCheckCount(0);

                    for(Block block : getUnlockedByTab(currentTab)){
                        if(!unlocked(block)) continue;
                        if(index++ % rowWidth == 0){
                            blockTable.row();
                        }

                        ImageButton button = blockTable.button(new TextureRegionDrawable(block.uiIcon), Styles.selecti, () -> {
                            if(unlocked(block)){
                                if((Core.input.keyDown(KeyCode.shiftLeft) || Core.input.keyDown(KeyCode.controlLeft)) && Fonts.getUnicode(block.name) != 0){
                                    Core.app.setClipboardText((char)Fonts.getUnicode(block.name) + "");
                                    ui.showInfoFade("@copied");
                                }else{
                                    control.input.block = control.input.block == block ? null : block;
                                    selectedTabBlocks.put(currentTab, control.input.block);
                                }
                            }
                        }).size(46f).group(group).name("block-" + block.name).get();
                        button.resizeImage(iconMed);

                        button.update(() -> {
                            Building core = player.core();
                            Color color = (state.rules.isInfiniteResources(player.team()) || (core != null && (core.items.has(block.requirements, state.rules.buildCostMultiplier) || state.rules.infiniteResources))) && player.isBuilder() ? Color.white : Color.gray;
                            button.forEach(elem -> elem.setColor(color));
                            button.setChecked(control.input.block == block);

                            if(!block.isPlaceable()){
                                button.forEach(elem -> elem.setColor(Color.darkGray));
                            }
                        });

                        button.hovered(() -> menuHoverBlock = block);
                        button.exited(() -> {
                            if(menuHoverBlock == block){
                                menuHoverBlock = null;
                            }
                        });
                    }
                    if(index < 4){
                        for(int i = 0; i < 4 - index; i++){
                            blockTable.add().size(46f);
                        }
                    }
                    blockTable.act(0f);
                    blockPane.setScrollYForce(tabScrollPositions.get(currentTab, 0));
                    Core.app.post(() -> {
                        blockPane.setScrollYForce(tabScrollPositions.get(currentTab, 0));
                        blockPane.act(0f);
                        blockPane.layout();
                    });
                };

                // Top hover / selected block info bar
                frame.table(Tex.buttonEdge2, top -> {
                    topTable = top;
                    top.add(new Table()).growX().update(topTable -> {
                        Displayable hovered = hover;
                        Block displayBlock = menuHoverBlock != null ? menuHoverBlock : control.input.block;
                        Object displayState = displayBlock != null ? displayBlock : hovered;
                        boolean isHovered = displayBlock == null;

                        if(wasHovered == isHovered && lastDisplayState == displayState && lastTeam == player.team()) return;

                        topTable.clear();
                        topTable.top().left().margin(5);

                        lastDisplayState = displayState;
                        wasHovered = isHovered;
                        lastTeam = player.team();

                        if(displayBlock != null){
                            topTable.table(header -> {
                                String keyCombo = "";
                                if(!mobile && currentTab < Category.all.length){
                                    Seq<Block> blocks = getByTab(currentTab);
                                    for(int i = 0; i < blocks.size; i++){
                                        if(blocks.get(i) == displayBlock && (i + 1) / 10 - 1 < blockSelect.length){
                                            keyCombo = Core.bundle.format("placement.blockselectkeys", blockSelect[currentTab].value.key.toString())
                                                + (i < 10 ? "" : blockSelect[(i + 1) / 10 - 1].value.key.toString() + ",")
                                                + blockSelect[i % 10].value.key.toString() + "]";
                                            break;
                                        }
                                    }
                                }
                                String keyComboFinal = keyCombo;
                                header.left();
                                header.add(new Image(displayBlock.uiIcon)).scaling(Scaling.fit).size(8 * 4);
                                header.labelWrap(() -> !unlocked(displayBlock) ? Core.bundle.get("block.unknown") : displayBlock.localizedName + keyComboFinal)
                                    .left().width(190f).padLeft(5);
                                header.add().growX();
                                if(unlocked(displayBlock)){
                                    header.button("?", Styles.flatBordert, () -> {
                                        ui.content.show(displayBlock);
                                        Events.fire(new BlockInfoEvent());
                                    }).size(8 * 5).padTop(-5).padRight(-5).right().grow().name("blockinfo");
                                }
                            }).growX().left();
                            topTable.row();

                            topTable.table(req -> {
                                req.top().left();

                                for(ItemStack stack : displayBlock.requirements){
                                    req.table(line -> {
                                        line.left();
                                        line.image(stack.item.uiIcon).size(8 * 2);
                                        line.add(stack.item.localizedName).maxWidth(140f).fillX().color(Color.lightGray).padLeft(2).left().get().setEllipsis(true);
                                        line.label(() -> {
                                            Building core = player.core();
                                            int stackamount = Math.round(stack.amount * state.rules.buildCostMultiplier);
                                            if(core == null || state.rules.isInfiniteResources(player.team())) return "*/" + stackamount;

                                            int amount = core.items.get(stack.item);
                                            String color = (amount < stackamount / 2f ? "[scarlet]" : amount < stackamount ? "[accent]" : "[white]");

                                            return color + UI.formatAmount(amount) + "[white]/" + stackamount;
                                        }).padLeft(5).wrap(true);
                                    }).left();
                                    req.row();
                                }
                            }).growX().left().margin(3);

                            if(displayBlock != lastOptionalBlock){
                                lastOptionalBlock = displayBlock;
                                optionalMaterialsExpanded = false;
                            }

                            if(displayBlock instanceof OptionalBuildMaterialBlock optBlock && optBlock.optionalMaterials().any()){
                                topTable.row();
                                topTable.image().color(Pal.gray).height(1f).growX().padTop(4f).padBottom(4f);
                                topTable.row();
                                topTable.button(hdr -> {
                                    hdr.left().margin(5f, 8f, 5f, 8f);
                                    Image arrow = hdr.image(optionalMaterialsExpanded ? Icon.upOpen : Icon.downOpen).size(16f).color(Pal.accent).padRight(6f).get();
                                    arrow.update(() -> arrow.setDrawable(optionalMaterialsExpanded ? Icon.upOpen : Icon.downOpen));
                                    hdr.add(Core.bundle.get("galaxy.opt.panel.title")).color(Pal.accent).fontScale(1.0f).left();
                                    hdr.add().growX();
                                    for(OptionalMaterial mat : optBlock.optionalMaterials()){
                                        hdr.image(mat.cost.item.uiIcon).size(18f).padRight(4f)
                                            .visible(() -> OptionalBuildMaterials.isSelected(displayBlock, mat));
                                    }
                                    hdr.label(() -> {
                                        int sel = OptionalBuildMaterials.countSelected(optBlock);
                                        int total = optBlock.optionalMaterials().size;
                                        return (sel > 0 ? "[accent]" : "[lightgray]") + sel + "/" + total;
                                    }).fontScale(0.95f).padLeft(4f);
                                }, Styles.flatt, () -> {
                                    optionalMaterialsExpanded = !optionalMaterialsExpanded;
                                }).growX().height(36f).left();
                                topTable.row();
                                topTable.collapser(optList -> {
                                    optList.background(Styles.black5);
                                    optList.top().left().margin(6f);
                                    optList.defaults().growX().left().padBottom(4f);
                                    for(OptionalMaterial mat : optBlock.optionalMaterials()){
                                        optList.button(row -> {
                                            row.left().margin(6f, 8f, 6f, 8f);
                                            row.image(mat.cost.item.uiIcon).size(22f).padRight(6f);
                                            Label nameLabel = row.add(mat.displayName()).color(Color.white).fontScale(1.05f).left().get();
                                            nameLabel.update(() -> nameLabel.setColor(OptionalBuildMaterials.isSelected(displayBlock, mat) ? Pal.accent : Color.white));
                                            row.add().growX();
                                            row.label(() -> {
                                                Building core = player.core();
                                                int reqAmt = mat.scaledAmount();
                                                if(core == null || OptionalBuildMaterials.isInfinite(player.team())) return "*/" + reqAmt;
                                                int have = core.items.get(mat.cost.item);
                                                String col = have < reqAmt ? "[scarlet]" : "[white]";
                                                return col + UI.formatAmount(have) + "[white]/" + reqAmt;
                                            }).fontScale(1.0f).padLeft(6f);
                                        }, Styles.flatTogglet, () -> {
                                            OptionalBuildMaterials.toggleSelected(displayBlock, mat);
                                            displayBlock.lastConfig = displayBlock.nextConfig();
                                        }).checked(b -> OptionalBuildMaterials.isSelected(displayBlock, mat)).growX().height(42f).left().row();
                                    }
                                }, true, () -> optionalMaterialsExpanded).growX().left();
                            }

                            topTable.row();
                            topTable.collapser(b -> {
                                b.left();
                                b.marginTop(2f);
                                b.image(Icon.cancel).padRight(2).color(Color.scarlet);
                                b.label(() -> {
                                    var reason = getUnplaceableReason(displayBlock);
                                    return reason == null ? "" : reason;
                                }).width(190f).wrap();
                            }, () -> getUnplaceableReason(displayBlock) != null).left();

                        }else if(hovered != null){
                            hovered.display(topTable);
                        }
                    });
                }).colspan(3).fillX().visible(this::hasInfoBox).touchable(Touchable.enabled).row();

                blockCatTable = new Table();
                commandTable = new Table(Tex.pane2);
                mainStack = new Stack();

                mainStack.update(() -> {
                    if(control.input.commandMode != wasCommandMode){
                        mainStack.clearChildren();
                        mainStack.addChild(control.input.commandMode ? commandTable : blockCatTable);

                        if(control.input.commandMode){
                            commandTable.getCells().peek().width(blockCatTable.getWidth() / Scl.scl(1f));
                        }

                        wasCommandMode = control.input.commandMode;
                    }
                });

                frame.collapser(p -> {
                    p.image().color(Pal.gray).height(4).growX().row();
                    p.add(mainStack).fill();
                }, true, () -> !SpacecraftSpaceSceneSystem.isInSpaceScene()).colspan(3).fill();
                frame.row();

                frame.rect((x, y, w, h) -> {
                    if(Core.scene.marginBottom > 0){
                        Tex.paneLeft.draw(x, 0, w, y);
                    }
                }).colspan(3).fillX().row();

                // commandTable: commanded units
                {
                    commandTable.touchable = Touchable.enabled;
                    commandTable.add(Core.bundle.get("commandmode.name")).fill().center().labelAlign(Align.center).row();
                    commandTable.image().color(Pal.accent).growX().pad(20f).padTop(0f).padBottom(4f).row();
                    commandTable.table(u -> {
                        Bits activeCommands = new Bits(content.unitCommands().size);
                        Bits activeStances = new Bits(content.unitStances().size);
                        Bits availableCommands = new Bits(content.unitCommands().size);
                        Bits availableStances = new Bits(content.unitStances().size);
                        Bits activeTypes = new Bits(content.units().size), prevActiveTypes = new Bits(content.units().size);

                        u.left();
                        Bits usedCommands = new Bits(content.unitCommands().size);
                        var commands = new Seq<UnitCommand>();
                        Bits usedStances = new Bits(content.unitStances().size);
                        var stances = new Seq<UnitStance>();
                        var stancesOut = new Seq<UnitStance>();
                        int[][] countBox = new int[1][0];

                        rebuildCommand = () -> {
                            if(countBox[0].length != content.units().size) countBox[0] = new int[content.units().size];
                            int[] counts = countBox[0];

                            u.clearChildren();
                            var units = control.input.selectedUnits;
                            if(units.size > 0){
                                usedCommands.clear();
                                usedStances.clear();
                                commands.clear();
                                stances.clear();
                                Arrays.fill(counts, 0);

                                for(var unit : units){
                                    counts[unit.type.id]++;
                                    stancesOut.clear();
                                    unit.type.getUnitStances(unit, stancesOut);
                                    for(var stance : stancesOut){
                                        if(!usedStances.get(stance.id)){
                                            stances.add(stance);
                                            usedStances.set(stance.id);
                                        }
                                    }
                                }

                                Table unitlist = u.table().growX().left().get();
                                unitlist.left();

                                int col = 0;
                                for(int i = 0; i < counts.length; i++){
                                    int fi = i;
                                    if(counts[i] > 0){
                                        var type = content.unit(i);
                                        unitlist.add(StatValues.stack(type, counts[i])).pad(4).with(b -> {
                                            b.clearListeners();
                                            b.addListener(Tooltips.getInstance().create(type.localizedName, false));

                                            Label amountLabel = b.find("stack amount");
                                            if(amountLabel != null){
                                                amountLabel.setText(() -> counts[fi] + "");
                                            }

                                            var listener = new ClickListener();
                                            b.clicked(KeyCode.mouseLeft, () -> {
                                                control.input.selectedUnits.removeAll(unit -> unit.type != type);
                                                Events.fire(Trigger.unitCommandChange);
                                            });
                                            b.clicked(KeyCode.mouseRight, () -> {
                                                control.input.selectedUnits.removeAll(unit -> unit.type == type);
                                                Events.fire(Trigger.unitCommandChange);
                                            });

                                            b.addListener(listener);
                                            b.addListener(new HandCursorListener());
                                            b.update(() -> ((Group)b.getChildren().first()).getChildren().first().setColor(listener.isOver() ? Color.lightGray : Color.white));
                                        });

                                        if(++col % 7 == 0){
                                            unitlist.row();
                                        }

                                        for(var command : type.commands){
                                            if(!usedCommands.get(command.id)){
                                                commands.add(command);
                                                usedCommands.set(command.id);
                                            }
                                        }
                                    }
                                }

                                if(commands.size > 1){
                                    u.row();
                                    u.table(coms -> {
                                        coms.left();
                                        int scol = 0;
                                        for(var command : commands){
                                            coms.button(Icon.icons.get(command.icon, Icon.cancel), Styles.clearNoneTogglei, () -> {
                                                InputHandler.setUnitCommandChunked(units.mapInt(un -> un.id, un -> un.type.allowCommand(un, command)), command);
                                            }).checked(i -> activeCommands.get(command.id)).size(50f).tooltip(command.localized(), true);

                                            if(++scol % 6 == 0) coms.row();
                                        }
                                    }).fillX().padTop(4f).left();
                                }

                                if(stances.size > 1){
                                    u.row();
                                    if(commands.size > 1){
                                        u.add(new Image(Tex.whiteui)).height(3f).color(Pal.gray).pad(7f).growX().row();
                                    }

                                    u.table(coms -> {
                                        coms.left();
                                        int scol = 0;
                                        for(var stance : stances){
                                            coms.button(stance.getIcon(), Styles.clearNoneTogglei, () -> {
                                                InputHandler.setUnitStanceChunked(units.mapInt(un -> un.id, un -> un.type.allowStance(un, stance)), stance, !activeStances.get(stance.id));
                                            }).checked(i -> activeStances.get(stance.id)).size(50f).tooltip(stance.localized(), true);

                                            if(++scol % 6 == 0) coms.row();
                                        }
                                    }).fillX().padTop(4f).left();
                                }
                            }else{
                                u.add(Core.bundle.get("commandmode.nounits")).color(Color.lightGray).growX().center().labelAlign(Align.center).pad(6);
                            }
                        };

                        u.update(() -> {
                            if(countBox[0].length != content.units().size) countBox[0] = new int[content.units().size];
                            int[] counts = countBox[0];
                            activeCommands.clear();
                            activeStances.clear();
                            availableCommands.clear();
                            availableStances.clear();
                            activeTypes.clear();

                            Arrays.fill(counts, 0);

                            for(var unit : control.input.selectedUnits){
                                if(unit.controller() instanceof CommandAI cmd){
                                    activeCommands.set(cmd.command.id);
                                    activeStances.set(cmd.stances);
                                }

                                counts[unit.type.id]++;
                                activeTypes.set(unit.type.id);

                                stancesOut.clear();
                                unit.type.getUnitStances(unit, stancesOut);
                                for(var stance : stancesOut){
                                    availableStances.set(stance.id);
                                }

                                for(var command : unit.type.commands){
                                    availableCommands.set(command.id);
                                }
                            }

                            if(!usedCommands.equals(availableCommands) || !usedStances.equals(availableStances) || !prevActiveTypes.equals(activeTypes)){
                                rebuildCommand.run();
                                prevActiveTypes.set(activeTypes);
                            }

                            for(UnitStance stance : stances){
                                if(stance.keybind != null && Core.input.keyTap(stance.keybind)){
                                    InputHandler.setUnitStanceChunked(control.input.selectedUnits.mapInt(un -> un.id, un -> un.type.allowStance(un, stance)), stance, !activeStances.get(stance.id));
                                }
                            }

                            for(UnitCommand command : commands){
                                if(command.keybind != null && Core.input.keyTap(command.keybind)){
                                    InputHandler.setUnitCommandChunked(control.input.selectedUnits.mapInt(un -> un.id, un -> un.type.allowCommand(un, command)), command);
                                }
                            }
                        });
                        rebuildCommand.run();
                    }).grow();
                }

                // blockCatTable: [planetBar] | [blocksSelect] | [categories]
                {
                    // 1. Far-left vertical Planet filter bar (top-aligned, vertically scrollable if overflowing)
                    blockCatTable.table(planetWrap -> {
                        planetWrap.background(Styles.black6);
                        planetWrap.top();

                        final float savedPlanetScrollY = planetScrollY;
                        final boolean[] scrollRestored = {false};

                        ScrollPane planetPane = planetWrap.pane(Styles.smallPane, planets -> {
                            planets.top();
                            planets.defaults().size(46f).padBottom(2f);

                            ButtonGroup<ImageButton> pGroup = new ButtonGroup<>();

                            // First entry: All planets
                            ImageButtonStyle allStyle = new ImageButtonStyle(Styles.clearTogglei);
                            allStyle.imageUpColor = Color.white.cpy();
                            allStyle.imageOverColor = Color.white.cpy();
                            allStyle.imageCheckedColor = Pal.accent;

                            planets.button(Icon.eyeSmall, allStyle, iconMed, () -> {
                                if(selectedPlanet != null){
                                    selectedPlanet = null;
                                    tabScrollPositions.put(currentTab, 0f);
                                    rebuild();
                                }
                            }).group(pGroup).checked(b -> selectedPlanet == null).tooltip("@all").name("planet-all");
                            planets.row();

                            planets.image().color(Pal.gray).height(2f).width(34f).padTop(1f).padBottom(3f).row();

                            // Subsequent entries: specific planets that have unlocked blocks here
                            for(Planet planet : activePlanets){
                                Color baseColor = planet.iconColor != null ? planet.iconColor.cpy() : Color.white.cpy();
                                ImageButtonStyle pStyle = new ImageButtonStyle(Styles.clearTogglei);
                                pStyle.imageUpColor = baseColor;
                                pStyle.imageCheckedColor = baseColor;
                                pStyle.imageOverColor = baseColor.cpy().lerp(Color.white, 0.25f);

                                TextureRegionDrawable icon = Icon.icons.get(planet.icon, Icon.planet);
                                planets.button(icon, pStyle, iconMed, () -> {
                                    if(selectedPlanet != planet){
                                        selectedPlanet = planet;
                                        tabScrollPositions.put(currentTab, 0f);
                                        rebuild();
                                    }
                                }).group(pGroup).checked(b -> selectedPlanet == planet)
                                    .tooltip(planet.localizedName).name("planet-" + planet.name).row();
                            }
                        }).width(50f).maxHeight(246f).top().update(pane -> {
                            if(scrollRestored[0]){
                                planetScrollY = pane.getScrollY();
                            }
                            if(pane.hasScroll()){
                                Element result = Core.scene.getHoverElement();
                                if(result == null || !result.isDescendantOf(pane)){
                                    Core.scene.setScrollFocus(null);
                                }
                            }
                        }).get();
                        planetPane.setScrollingDisabled(true, false);
                        planetPane.setOverscroll(false, false);
                        Core.app.post(() -> {
                            planetPane.setScrollYForce(savedPlanetScrollY);
                            planetPane.act(0f);
                            planetPane.layout();
                            scrollRestored[0] = true;
                        });
                    }).fillY().top().touchable(Touchable.enabled);

                    // 2. Center block grid + bottom placement controls
                    blockCatTable.table(Tex.pane2, blocksSelect -> {
                        blocksSelect.margin(4).marginTop(0);
                        blockPane = blocksSelect.pane(blocks -> blockTable = blocks).height(194f).update(pane -> {
                            if(pane.hasScroll()){
                                Element result = Core.scene.getHoverElement();
                                if(result == null || !result.isDescendantOf(pane)){
                                    Core.scene.setScrollFocus(null);
                                }
                            }
                        }).grow().get();
                        blockPane.setStyle(Styles.smallPane);
                        blocksSelect.row();
                        blocksSelect.table(t -> {
                            t.image().color(Pal.gray).height(4f).colspan(4).growX();
                            t.row();
                            control.input.buildPlacementUI(t);
                        }).name("inputTable").growX();
                    }).growX().fillY().bottom().touchable(Touchable.enabled);

                    // 3. Far-right scrollable 2-column block category grid (expanded with dedicated Rocket tab)
                    blockCatTable.table(catWrap -> {
                        catWrap.background(Styles.black6);
                        catWrap.top();

                        final float savedCatScrollY = categoryScrollY;
                        final boolean[] catScrollRestored = {false};

                        for(int t = 0; t < TAB_COUNT; t++){
                            tabEmpty[t] = getUnlockedByTab(t).isEmpty();
                        }

                        ScrollPane catPane = catWrap.pane(Styles.smallPane, categories -> {
                            categories.top();
                            categories.defaults().size(50f);

                            ButtonGroup<ImageButton> group = new ButtonGroup<>();

                            int f = 0;
                            IntSeq sortedTabs = getTabs();
                            for(int idx = 0; idx < sortedTabs.size; idx++){
                                int tab = sortedTabs.get(idx);
                                if(f++ % 2 == 0) categories.row();

                                if(tabEmpty[tab]){
                                    categories.add().size(50f);
                                    continue;
                                }

                                if(tabEmpty[currentTab]){
                                    setCurrentTab(tab);
                                }

                                Drawable tabIcon = tab == ROCKET_TAB
                                    ? (Core.atlas.has("galaxy-category-rocket")
                                        ? Core.atlas.getDrawable("galaxy-category-rocket")
                                        : Icon.upOpen)
                                    : ui.getIcon(Category.all[tab].name());
                                String tabName = tab == ROCKET_TAB ? "category-rocket" : "category-" + Category.all[tab].name();

                                Cell<ImageButton> btnCell = categories.button(tabIcon, Styles.clearTogglei, () -> {
                                    setCurrentTab(tab);
                                    if(control.input.block != null){
                                        control.input.block = getSelectedBlockForTab(currentTab);
                                    }
                                    rebuildCategory.run();
                                }).group(group).update(i -> i.setChecked(currentTab == tab)).name(tabName);

                                if(tab == ROCKET_TAB){
                                    btnCell.get().resizeImage(iconMed);
                                }
                            }
                            if(f % 2 == 1){
                                categories.add().size(50f);
                            }
                        }).width(104f).maxHeight(250f).top().update(pane -> {
                            if(catScrollRestored[0]){
                                categoryScrollY = pane.getScrollY();
                            }
                            if(pane.hasScroll()){
                                Element result = Core.scene.getHoverElement();
                                if(result == null || !result.isDescendantOf(pane)){
                                    Core.scene.setScrollFocus(null);
                                }
                            }
                        }).get();
                        catPane.setScrollingDisabled(true, false);
                        catPane.setOverscroll(false, false);
                        Core.app.post(() -> {
                            catPane.setScrollYForce(savedCatScrollY);
                            catPane.act(0f);
                            catPane.layout();
                            catScrollRestored[0] = true;
                        });
                    }).fillY().bottom().touchable(Touchable.enabled);
                }

                mainStack.add(blockCatTable);

                rebuildCategory.run();
                frame.update(() -> {
                    if(!control.input.commandMode && gridUpdate(control.input)){
                        rebuildCategory.run();
                    }
                });
            });
        });
    }

    @Nullable String getUnplaceableReason(Block block){
        if(block == null) return null;
        if(!player.isBuilder()) return "@unit.nobuild";
        if(state.isEditor()) return null;
        if(!block.supportsEnv(state.rules.env)) return "@unsupported.environment";
        if(block.isBanned()) return "@banned";
        if(block.isOverPlacementLimit(player.team())) return Core.bundle.format("block.limit", state.rules.blockLimits.get(block));
        return null;
    }

    private IntSeq getTabs(){
        returnTabArray.clear();
        for(int t = 0; t < TAB_COUNT; t++){
            if(!tabEmpty[t]) returnTabArray.add(t);
        }
        for(int t = 0; t < TAB_COUNT; t++){
            if(tabEmpty[t]) returnTabArray.add(t);
        }
        return returnTabArray;
    }

    private static boolean blockMatchesTab(Block block, int tab){
        if(tab == ROCKET_TAB) return isRocketBlock(block);
        return block.category == Category.all[tab] && !isRocketBlock(block);
    }

    private Seq<Block> getByTab(int tab){
        return returnArray.selectFrom(content.blocks(), block -> blockMatchesTab(block, tab) && block.isVisible() && block.environmentBuildable() && matchesPlanet(block));
    }

    private Seq<Block> getUnlockedByTab(int tab){
        return returnArray2.selectFrom(content.blocks(), block -> blockMatchesTab(block, tab) && block.isVisible() && unlocked(block) && matchesPlanet(block))
            .sort((b1, b2) -> Boolean.compare(!b1.isPlaceable(), !b2.isPlaceable()));
    }

    private Block getSelectedBlockForTab(int tab){
        Block existing = selectedTabBlocks.get(tab);
        if(existing != null) return existing;
        Block found = getByTab(tab).find(this::unlocked);
        selectedTabBlocks.put(tab, found);
        return found;
    }

    private boolean unlocked(Block block){
        return block.unlockedNowHost() && block.placeablePlayer && block.environmentBuildable() &&
            block.supportsEnv(state.rules.env);
    }

    private boolean hasInfoBox(){
        hover = hovered();
        return control.input.block != null || menuHoverBlock != null || hover != null;
    }

    @Override
    public @Nullable Displayable hovered(){
        Vec2 v = topTable.stageToLocalCoordinates(Core.input.mouse());

        if(Core.scene.hasMouse(Core.input.mouseX(), Core.input.mouseY()) || topTable.hit(v.x, v.y, false) != null) return null;

        Unit unit = Units.closestOverlap(player.team(), Core.input.mouseWorldX(), Core.input.mouseWorldY(), 5f, u -> !u.isLocal() && u.displayable());
        if(unit != null) return unit;

        Tile hoverTile = world.tileWorld(Core.input.mouseWorld().x, Core.input.mouseWorld().y);
        if(hoverTile != null && hoverTile.inMapArea()){
            if(hoverTile.build != null && hoverTile.build.displayable() && !hoverTile.build.inFogTo(player.team()) && hoverTile.build.inMapArea()){
                return nextFlowBuild = hoverTile.build;
            }

            if(hoverTile.displayable()){
                return hoverTile;
            }
        }

        return null;
    }
}
