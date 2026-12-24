package galaxy.type;

import arc.*;
import arc.graphics.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import galaxy.world.blocks.production.*;
import mindustry.*;
import mindustry.ctype.*;
import mindustry.graphics.*;
import mindustry.graphics.MultiPacker;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.meta.*;

/**
 * Hidden tech-tree research entry representing a single unlockable recipe of a MultiRecipeCrafter
 * or process tier of a LithographyMachine (or the root hub node of the Recipe Research tech branch).
 *
 * Uses ContentType.status via StatusEffect so it participates natively in TechTree, ResearchDialog,
 * Core.settings persistence, save headers, and multiplayer Rules.researched synchronization, while
 * remaining completely hidden from Core Database, unit status bars, and logic processors.
 */
public class RecipeUnlock extends StatusEffect{
    public @Nullable MultiRecipeCrafter crafter;
    public int recipeIndex = -1;
    public @Nullable LithographyMachine lithoMachine;
    public int lithoTierIndex = -1;
    public @Nullable UnlockableContent iconSource;
    public @Nullable String customSpriteName;
    public ItemStack[] researchCost = ItemStack.empty;

    public RecipeUnlock(String name, @Nullable UnlockableContent iconSource, ItemStack... researchCost){
        super(name);
        this.iconSource = iconSource;
        this.researchCost = researchCost != null ? researchCost : ItemStack.empty;
        this.show = false;
        this.hideDatabase = true;
        this.inlineDescription = true;
        this.generateIcons = false;
    }

    public void bind(MultiRecipeCrafter crafter, int recipeIndex){
        this.crafter = crafter;
        this.recipeIndex = recipeIndex;
        this.lithoMachine = null;
        this.lithoTierIndex = -1;
    }

    public void bind(LithographyMachine lithoMachine, int tierIndex){
        this.lithoMachine = lithoMachine;
        this.lithoTierIndex = tierIndex;
        this.crafter = null;
        this.recipeIndex = -1;
    }

    /**
     * Campaign-only gating:
     * - In campaign mode (state.isCampaign()), requires this tech-tree node to be researched.
     * - In custom / sandbox / editor / non-campaign modes, always unlocked by default.
     */
    public boolean isAvailable(){
        if(alwaysUnlocked) return true;
        if(Vars.state == null || !Vars.state.isCampaign()) return true;
        if(Vars.state.rules != null && Vars.state.rules.infiniteResources) return true;
        return unlocked();
    }

    @Override
    public boolean isHidden(){
        return true;
    }

    @Override
    public ItemStack[] researchRequirements(){
        return researchCost;
    }

    @Override
    public void createIcons(MultiPacker packer){
        // Reuses existing item/UI icon; no outline icon generation needed
    }

    @Override
    public void loadIcon(){
        if(customSpriteName != null && Core.atlas != null && Core.atlas.has(customSpriteName)){
            fullIcon = Core.atlas.find(customSpriteName);
            uiIcon = fullIcon;
            return;
        }
        if(iconSource != null){
            if(iconSource.uiIcon == null || !iconSource.uiIcon.found()){
                iconSource.loadIcon();
            }
            fullIcon = iconSource.fullIcon != null ? iconSource.fullIcon : iconSource.uiIcon;
            uiIcon = iconSource.uiIcon != null ? iconSource.uiIcon : fullIcon;
            return;
        }
        super.loadIcon();
    }

    @Override
    public void setStats(){
        // Clear StatusEffect defaults; display target facility and exact recipe flow instead
        stats = new Stats();

        if(crafter != null && recipeIndex >= 0 && recipeIndex < crafter.recipes.size){
            MultiRecipeCrafter.Recipe r = crafter.recipes.get(recipeIndex);

            stats.add(Stat.productionTime, r.craftTime / 60f, StatUnit.seconds);
            stats.add(Stat.output, table -> {
                table.row();
                table.table(Styles.grayPanel, box -> {
                    box.left().margin(6f, 10f, 6f, 10f);

                    // Target multi-recipe factory button (clickable to inspect facility)
                    Button facBtn = new Button(Styles.cleari);
                    facBtn.add(new Image(crafter.uiIcon)).size(32f).scaling(Scaling.fit);
                    facBtn.clicked(() -> {
                        if(Vars.ui != null && Vars.ui.content != null){
                            Vars.ui.content.show(crafter);
                        }
                    });
                    box.add(facBtn).size(36f).padRight(6f);
                    box.add(crafter.localizedName).color(Pal.accent).padRight(10f);
                    box.image().color(Pal.gray).width(2f).height(26f).padRight(10f);

                    MultiRecipeCrafter.buildRecipeRowVisual(box, r, 28f);
                }).left().padLeft(4f);
            });
        }else if(lithoMachine != null && lithoTierIndex >= 0 && lithoTierIndex < lithoMachine.tiers.size){
            LithographyMachine.ProcessTier t = lithoMachine.tiers.get(lithoTierIndex);

            stats.add(Stat.productionTime, t.craftTime / 60f, StatUnit.seconds);
            stats.add(Stat.powerUse, t.powerPerTick * 60f, StatUnit.powerSecond);
            stats.add(Stat.output, table -> {
                table.row();
                table.table(Styles.grayPanel, box -> {
                    box.left().margin(6f, 10f, 6f, 10f);

                    // Target Lithography Machine button (clickable to inspect facility)
                    Button facBtn = new Button(Styles.cleari);
                    facBtn.add(new Image(lithoMachine.uiIcon)).size(32f).scaling(Scaling.fit);
                    facBtn.clicked(() -> {
                        if(Vars.ui != null && Vars.ui.content != null){
                            Vars.ui.content.show(lithoMachine);
                        }
                    });
                    box.add(facBtn).size(36f).padRight(6f);
                    box.add(lithoMachine.localizedName).color(Pal.accent).padRight(10f);
                    box.image().color(Pal.gray).width(2f).height(26f).padRight(10f);

                    LithographyMachine.buildTierBadge(box, t);
                    LithographyMachine.buildTierRecipeFlow(box, t, 28f);
                }).left().padLeft(4f);
            });
        }
    }
}
