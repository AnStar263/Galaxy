package galaxy.ui;

import arc.*;
import arc.files.*;
import arc.graphics.*;
import arc.math.geom.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.*;
import galaxy.content.*;
import galaxy.spacecraft.system.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.core.*;
import mindustry.ctype.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.io.*;
import mindustry.mod.*;
import mindustry.type.*;
import mindustry.ui.dialogs.*;

import java.io.*;

/**
 * In-game developer mode settings panel and one-click unlock / capture utilities.
 *
 * <p>Galaxy Mod buttons remain strictly scoped to Galaxy Mod planets and content (leaving vanilla
 * Serpulo / Erekir and third-party planets untouched). A dedicated Serpulo developer action
 * explicitly unlocks Serpulo's tech tree and captures all Serpulo sectors without touching Erekir
 * or Taiyin-exclusive progress.</p>
 */
public final class GalaxyDevTools{
    private static boolean initialized = false;

    private GalaxyDevTools(){
    }

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ClientLoadEvent.class, e -> {
            if(!Vars.headless && Vars.ui != null && Vars.ui.settings != null){
                Vars.ui.settings.addCategory(
                    Core.bundle.get("galaxy.settings.title", "Galaxy Mod"),
                    Icon.planet,
                    GalaxyDevTools::buildSettingsCategory
                );
            }
        });

        Events.on(RulesLoadEvent.class, e -> {
            applyCampaignSandboxIfInCampaign();
            if(Vars.state == null || !Vars.state.isCampaign()) return;
            Sector sector = Vars.state.getSector();
            if(sector == null || !isDevCapturablePlanet(sector.planet) || !hasDevCapMarker(sector)) return;
            Vars.state.rules.waves = false;
            Vars.state.rules.attackMode = false;
            Vars.state.rules.disableWorldProcessors = true;
            if(Vars.state.rules.defaultTeam != null && !Vars.state.rules.defaultTeam.cores().isEmpty()){
                finalizeDevCapturedSector(sector);
            }
        });

        Events.on(SectorLaunchEvent.class, e -> {
            applyCampaignSandboxIfInCampaign();
            finalizeDevCapturedSector(e.sector);
        });

        Events.on(WorldLoadEvent.class, e -> {
            applyCampaignSandboxIfInCampaign();
            if(Vars.state != null && Vars.state.isCampaign() && Vars.state.rules != null
                && Vars.state.rules.defaultTeam != null && !Vars.state.rules.defaultTeam.cores().isEmpty()){
                finalizeDevCapturedSector(Vars.state.getSector());
            }
        });
    }

    /**
     * Synchronizes Campaign Sandbox Mode rules (infiniteResources, instantBuild, allowEditRules)
     * for the active campaign sector without affecting custom / sandbox / editor maps or multiplayer clients.
     */
    public static void applyCampaignSandboxIfInCampaign(){
        if(Vars.state == null || !Vars.state.isCampaign() || Vars.state.rules == null) return;
        if(Vars.net != null && Vars.net.client()) return;

        boolean active = GalaxyDev.campaignSandboxEnabled();
        Vars.state.rules.infiniteResources = active;
        Vars.state.rules.instantBuild = active;
        Vars.state.rules.allowEditRules = active;

        if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null && Vars.ui.hudfrag.blockfrag != null){
            Vars.ui.hudfrag.blockfrag.rebuild();
        }
    }

    private static void buildSettingsCategory(SettingsMenuDialog.SettingsTable table){
        // Player-facing backup & restore panel (visible to ALL players, independent of developer mode)
        table.pref(new SettingsMenuDialog.SettingsTable.Setting("galaxy-backup-actions"){
            {
                this.name = null;
            }

            @Override
            public void add(SettingsMenuDialog.SettingsTable t){
                t.table(panel -> {
                    panel.left();
                    panel.add(Core.bundle.get("galaxy.settings.backup.header"))
                        .left()
                        .padBottom(4f)
                        .row();

                    Label statusLabel = new Label("");
                    statusLabel.setColor(Color.lightGray);
                    statusLabel.setWrap(true);
                    Runnable refreshStatus = () -> {
                        Seq<SerpuloMigrationBackup.BackupInfo> backups = SerpuloMigrationBackup.listBackups();
                        if(backups.isEmpty()){
                            statusLabel.setText(Core.bundle.get("galaxy.settings.backup.none"));
                        }else{
                            SerpuloMigrationBackup.BackupInfo latest = backups.first();
                            String typeName = Core.bundle.get(SerpuloMigrationBackup.backupTypeBundleKey(latest.name));
                            String noteLine = (latest.note != null && !latest.note.isEmpty())
                                ? "\n" + Core.bundle.format("galaxy.settings.backup.note-line", latest.note)
                                : "";
                            statusLabel.setText(Core.bundle.format(
                                "galaxy.settings.backup.latest",
                                typeName,
                                latest.timestampLabel,
                                latest.fileCount,
                                SerpuloMigrationBackup.formatBytes(latest.totalBytes),
                                backups.size,
                                latest.dir.absolutePath()
                            ) + noteLine);
                        }
                    };
                    refreshStatus.run();

                    panel.add(statusLabel).width(340f).left().padBottom(8f).row();

                    // Retention limit selector (protects pre_serpulo_overhaul migration snapshots)
                    panel.table(limitRow -> {
                        limitRow.left();
                        limitRow.add(Core.bundle.get("galaxy.settings.backup.max-label")).color(Color.lightGray).padRight(8f);
                        TextButton[] limitBtn = new TextButton[1];
                        limitBtn[0] = limitRow.button(formatMaxBackupsLabel(SerpuloMigrationBackup.getMaxBackups()), () -> {
                            int cur = SerpuloMigrationBackup.getMaxBackups();
                            int[] opts = SerpuloMigrationBackup.MAX_BACKUP_OPTIONS;
                            int next = opts[0];
                            for(int i = 0; i < opts.length; i++){
                                if(opts[i] == cur){
                                    next = opts[(i + 1) % opts.length];
                                    break;
                                }
                            }
                            int pruned = SerpuloMigrationBackup.setMaxBackups(next, true);
                            limitBtn[0].setText(formatMaxBackupsLabel(next));
                            refreshStatus.run();
                            if(pruned > 0){
                                Vars.ui.showInfo(Core.bundle.format("galaxy.settings.backup.pruned-msg", pruned));
                            }
                        }).size(120f, 38f).get();
                    }).left().padBottom(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.backup.create"), Icon.save, () -> {
                        showCreateBackupDialog(refreshStatus);
                    }).width(320f).height(50f).padTop(2f).row();

                    panel.button(Core.bundle.get("galaxy.settings.backup.restore"), Icon.undo, () -> {
                        if(Vars.state != null && Vars.state.isGame()){
                            Vars.ui.showInfo(Core.bundle.get("galaxy.settings.backup.in-game"));
                            return;
                        }
                        Seq<SerpuloMigrationBackup.BackupInfo> backups = SerpuloMigrationBackup.listBackups();
                        if(backups.isEmpty()){
                            Vars.ui.showInfo(Core.bundle.get("galaxy.settings.backup.none"));
                            return;
                        }
                        showRestoreDialog(backups, refreshStatus);
                    }).width(320f).height(50f).padTop(6f).row();

                    if(!Vars.mobile){
                        panel.button(Core.bundle.get("galaxy.migration.open-folder"), Icon.folder, () -> {
                            Fi root = SerpuloMigrationBackup.getBackupRootDir();
                            if(root == null){
                                Vars.ui.showInfo(Core.bundle.get("galaxy.settings.backup.folder-unavailable"));
                                return;
                            }
                            try{
                                root.mkdirs();
                                Core.app.openFolder(root.file().getAbsolutePath());
                            }catch(Throwable ex){
                                Log.err("Failed to open backup directory", ex);
                                Vars.ui.showInfo(Core.bundle.format(
                                    "galaxy.settings.backup.create-fail",
                                    ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()
                                ));
                            }
                        }).width(320f).height(50f).padTop(6f).row();
                    }

                    panel.image().color(Color.gray).height(1f).width(340f).padTop(12f).padBottom(6f).row();
                }).left().padTop(4f).row();
            }
        });

        table.checkPref(GalaxyDev.SETTINGS_DEV_KEY, false, val -> {
            GalaxyDev.reset();
            if(Core.settings != null){
                Core.settings.forceSave();
            }
            if(!val && Vars.control != null && Vars.control.input != null
                && Vars.control.input.block != null && !Vars.control.input.block.isVisible()){
                Vars.control.input.block = null;
            }
            applyCampaignSandboxIfInCampaign();
            if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null && Vars.ui.hudfrag.blockfrag != null){
                Vars.ui.hudfrag.blockfrag.rebuild();
            }
            table.rebuild();
        });

        table.pref(new SettingsMenuDialog.SettingsTable.Setting("galaxy-dev-actions"){
            {
                // Avoid creating/removing a real Core.settings entry on "Reset to Defaults"
                this.name = null;
            }

            @Override
            public void add(SettingsMenuDialog.SettingsTable t){
                t.table(panel -> {
                    panel.left();
                    panel.add(Core.bundle.get("galaxy.settings.dev.hint"))
                        .color(Color.lightGray)
                        .wrap()
                        .width(340f)
                        .left()
                        .padBottom(8f)
                        .row();

                    if(!GalaxyDev.enabled()){
                        return;
                    }

                    panel.check(Core.bundle.get("galaxy.settings.dev.campaign-sandbox"),
                        Core.settings != null && Core.settings.getBool(GalaxyDev.SETTINGS_CAMPAIGN_SANDBOX_KEY, false),
                        val -> {
                            if(Core.settings != null){
                                Core.settings.put(GalaxyDev.SETTINGS_CAMPAIGN_SANDBOX_KEY, val);
                                Core.settings.forceSave();
                            }
                            applyCampaignSandboxIfInCampaign();
                        }).left().padTop(4f).row();

                    panel.add(Core.bundle.get("galaxy.settings.dev.campaign-sandbox.desc"))
                        .color(Color.lightGray)
                        .wrap()
                        .width(340f)
                        .left()
                        .padBottom(8f)
                        .row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.unlock-tech"), Icon.bookOpen, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.unlock-tech.confirm"), () -> {
                            int count = unlockAllGalaxyTech();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.unlock-tech.done", count));
                        });
                    }).width(320f).height(50f).padTop(4f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.capture-sectors"), Icon.map, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.capture-sectors.confirm"), () -> {
                            int count = captureAllGalaxySectors();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.capture-sectors.done", count));
                        });
                    }).width(320f).height(50f).padTop(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.unlock-all"), Icon.ok, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.unlock-all.confirm"), () -> {
                            int techCount = unlockAllGalaxyTech();
                            int sectorCount = captureAllGalaxySectors();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.unlock-all.done", techCount, sectorCount));
                        });
                    }).width(320f).height(50f).padTop(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.unlock-serpulo"), Icon.planet, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.unlock-serpulo.confirm"), () -> {
                            int techCount = unlockAllSerpuloTech();
                            int sectorCount = captureAllSerpuloSectors();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.unlock-serpulo.done", techCount, sectorCount));
                        });
                    }).width(320f).height(50f).padTop(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.reset-taiyin"), Icon.trash, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.reset-taiyin.confirm"), () -> {
                            int count = resetTaiyinProgress();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.reset-taiyin.done", count));
                        });
                    }).width(320f).height(50f).padTop(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.reset-taiyin-tech"), Icon.refresh, () -> {
                        Vars.ui.showConfirm("@confirm", Core.bundle.get("galaxy.settings.dev.reset-taiyin-tech.confirm"), () -> {
                            int count = resetTaiyinTechTree();
                            Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.reset-taiyin-tech.done", count));
                        });
                    }).width(320f).height(50f).padTop(6f).row();

                    panel.button(Core.bundle.get("galaxy.settings.dev.recall-mech", "Recall Mech to Current Planet"), Icon.units, () -> {
                        Planet target = (Vars.state != null && Vars.state.isCampaign() && Vars.state.getPlanet() != null)
                            ? Vars.state.getPlanet() : Planets.serpulo;
                        SpacecraftFleetSystem.setPlayerPlanet(target);
                        Vars.ui.showInfo(Core.bundle.format("galaxy.settings.dev.recall-mech.done",
                            SpacecraftFleetSystem.planetDisplayName(target)));
                    }).width(320f).height(50f).padTop(6f).row();
                }).left().padTop(4f).row();
            }
        });
    }

    private static String formatMaxBackupsLabel(int maxCount){
        return maxCount <= 0
            ? Core.bundle.get("galaxy.settings.backup.max-unlimited")
            : Core.bundle.format("galaxy.settings.backup.max-value", maxCount);
    }

    private static void showCreateBackupDialog(Runnable refreshStatus){
        float maxW = Math.min(Core.graphics.getWidth() * 0.84f, 520f);
        BaseDialog dlg = new BaseDialog(Core.bundle.get("galaxy.settings.backup.create-title"));
        dlg.cont.margin(14f).defaults().pad(6f).left();

        Label prompt = new Label(Core.bundle.get("galaxy.settings.backup.note-prompt"));
        prompt.setColor(Color.lightGray);
        prompt.setWrap(true);
        dlg.cont.add(prompt).width(maxW - 28f).left().row();

        TextField noteField = dlg.cont.field("", text -> {}).width(maxW - 28f).maxTextLength(40).get();
        noteField.setMessageText(Core.bundle.get("galaxy.settings.backup.note-placeholder"));
        dlg.cont.row();

        Runnable doCreate = () -> {
            String note = noteField.getText();
            dlg.hide();
            SerpuloMigrationBackup.BackupResult res =
                SerpuloMigrationBackup.createBackup(SerpuloMigrationBackup.PREFIX_MANUAL, note);
            if(refreshStatus != null) refreshStatus.run();
            if(res.success && res.backupDir != null){
                String prunedNote = res.prunedCount > 0
                    ? "\n" + Core.bundle.format("galaxy.settings.backup.pruned-msg", res.prunedCount)
                    : "";
                Vars.ui.showInfo(Core.bundle.format(
                    "galaxy.settings.backup.create-ok",
                    res.fileCount,
                    SerpuloMigrationBackup.formatBytes(res.totalBytes),
                    res.backupDir.absolutePath()
                ) + prunedNote);
            }else{
                Vars.ui.showInfo(Core.bundle.format(
                    "galaxy.settings.backup.create-fail",
                    res.error != null ? res.error : "unknown"
                ));
            }
        };

        dlg.buttons.button("@cancel", dlg::hide).size(150f, 52f);
        dlg.buttons.button(Core.bundle.get("galaxy.settings.backup.create-confirm"), Icon.save, doCreate).size(190f, 52f);
        dlg.show();
    }

    private static void showRestoreDialog(Seq<SerpuloMigrationBackup.BackupInfo> initialBackups, Runnable refreshStatus){
        float maxW = Math.min(Core.graphics.getWidth() * 0.9f, 680f);
        BaseDialog dialog = new BaseDialog(Core.bundle.get("galaxy.settings.backup.restore-title"));
        dialog.cont.margin(12f).defaults().pad(4f);

        Label hint = new Label(Core.bundle.get("galaxy.settings.backup.restore-hint"));
        hint.setColor(Color.lightGray);
        hint.setWrap(true);
        dialog.cont.add(hint).width(maxW - 24f).left().padBottom(8f).row();

        Table listTable = new Table();
        listTable.top().left();

        SerpuloMigrationBackup.SnapshotStats liveSnap = SerpuloMigrationBackup.captureCurrentSnapshot();
        Runnable[] rebuildList = new Runnable[1];
        rebuildList[0] = () -> {
            listTable.clearChildren();
            Seq<SerpuloMigrationBackup.BackupInfo> backups = SerpuloMigrationBackup.listBackups();
            if(backups.isEmpty()){
                listTable.add(Core.bundle.get("galaxy.settings.backup.none"))
                    .color(Color.lightGray).wrap().width(maxW - 40f).pad(12f).left().row();
                return;
            }

            float metaW = maxW - 230f;
            for(int i = 0; i < backups.size; i++){
                SerpuloMigrationBackup.BackupInfo info = backups.get(i);
                boolean isLatest = i == 0;
                String typeName = Core.bundle.get(SerpuloMigrationBackup.backupTypeBundleKey(info.name));

                listTable.table(Tex.button, row -> {
                    row.left().margin(8f);
                    row.table(meta -> {
                        meta.left();
                        String verTag = (info.version != null && !info.version.isEmpty()) ? " [" + info.version + "]" : "";
                        String title = (isLatest ? "[accent]" : "") + typeName + " · " + info.timestampLabel + verTag + (isLatest ? "[]" : "");
                        Label titleLabel = new Label(title);
                        titleLabel.setWrap(true);
                        meta.add(titleLabel).width(metaW).left().row();

                        if(info.note != null && !info.note.isEmpty()){
                            Label noteLabel = new Label(Core.bundle.format("galaxy.settings.backup.note-line", info.note));
                            noteLabel.setColor(Color.gold);
                            noteLabel.setWrap(true);
                            meta.add(noteLabel).width(metaW).left().padTop(2f).row();
                        }

                        if(info.hasSnapshot){
                            Label snapLabel = new Label(formatSnapshotLine(info, liveSnap));
                            snapLabel.setColor(Color.cyan);
                            snapLabel.setWrap(true);
                            meta.add(snapLabel).width(metaW).left().padTop(2f).row();
                        }

                        Label detail = new Label(Core.bundle.format(
                            "galaxy.settings.backup.entry-detail",
                            info.fileCount,
                            SerpuloMigrationBackup.formatBytes(info.totalBytes),
                            info.name
                        ));
                        detail.setColor(Color.lightGray);
                        detail.setWrap(true);
                        meta.add(detail).width(metaW).left().padTop(2f).row();
                    }).growX().left();

                    row.table(btns -> {
                        btns.right().defaults().padLeft(4f);
                        btns.button(Core.bundle.get("galaxy.settings.backup.restore-btn"), Icon.undo, () -> {
                            if(Vars.state != null && Vars.state.isGame()){
                                Vars.ui.showInfo(Core.bundle.get("galaxy.settings.backup.in-game"));
                                return;
                            }
                            String confirmMsg = Core.bundle.format(
                                "galaxy.settings.backup.restore-confirm",
                                typeName,
                                info.timestampLabel,
                                info.fileCount,
                                SerpuloMigrationBackup.formatBytes(info.totalBytes)
                            );
                            Vars.ui.showConfirm("@confirm", confirmMsg, () -> {
                                SerpuloMigrationBackup.BackupResult res = SerpuloMigrationBackup.restoreBackup(info.dir);
                                if(refreshStatus != null) refreshStatus.run();
                                if(res.success){
                                    dialog.hide();
                                    showRestoreDoneDialog(res);
                                }else{
                                    Vars.ui.showInfo(Core.bundle.format(
                                        "galaxy.settings.backup.restore-fail",
                                        res.error != null ? res.error : "unknown"
                                    ));
                                }
                            });
                        }).size(116f, 44f);

                        btns.button(Icon.trash, () -> {
                            String delMsg = Core.bundle.format(
                                "galaxy.settings.backup.delete-confirm",
                                typeName,
                                info.timestampLabel
                            );
                            Vars.ui.showConfirm("@confirm", delMsg, () -> {
                                if(SerpuloMigrationBackup.deleteBackup(info.dir)){
                                    if(refreshStatus != null) refreshStatus.run();
                                    rebuildList[0].run();
                                }else{
                                    Vars.ui.showInfo(Core.bundle.get("galaxy.settings.backup.delete-fail"));
                                }
                            });
                        }).size(46f, 44f);
                    }).right().padLeft(6f);
                }).width(maxW - 24f).padBottom(6f).left().row();
            }
        };

        rebuildList[0].run();

        float paneH = Math.min(Core.graphics.getHeight() * 0.56f, 440f);
        dialog.cont.pane(listTable).width(maxW).maxHeight(paneH).scrollX(false).row();
        dialog.buttons.button("@back", dialog::hide).size(180f, 54f);
        dialog.show();
    }

    private static String formatSnapshotLine(SerpuloMigrationBackup.BackupInfo info, SerpuloMigrationBackup.SnapshotStats live){
        StringBuilder sb = new StringBuilder();
        if(info.serpuloCaptured >= 0){
            sb.append(Core.bundle.format("galaxy.settings.backup.snap-serpulo", info.serpuloCaptured));
            if(live.hasData){
                int delta = info.serpuloCaptured - live.serpuloCaptured;
                if(delta != 0) sb.append(delta > 0 ? " [lime](+" + delta + ")[]" : " [coral](" + delta + ")[]");
            }
            if(info.serpuloTechUnlocked >= 0 && info.serpuloTechTotal >= 0){
                sb.append(" · ").append(Core.bundle.format("galaxy.settings.backup.snap-tech",
                    info.serpuloTechUnlocked, info.serpuloTechTotal));
            }
        }
        if(info.taiyinCaptured >= 0){
            if(sb.length() > 0) sb.append("  |  ");
            sb.append(Core.bundle.format("galaxy.settings.backup.snap-taiyin", info.taiyinCaptured));
            if(live.hasData){
                int delta = info.taiyinCaptured - live.taiyinCaptured;
                if(delta != 0) sb.append(delta > 0 ? " [lime](+" + delta + ")[]" : " [coral](" + delta + ")[]");
            }
            if(info.taiyinTechUnlocked >= 0 && info.taiyinTechTotal >= 0){
                sb.append(" · ").append(Core.bundle.format("galaxy.settings.backup.snap-tech",
                    info.taiyinTechUnlocked, info.taiyinTechTotal));
            }
        }
        return sb.toString();
    }

    private static void showRestoreDoneDialog(SerpuloMigrationBackup.BackupResult res){
        float maxW = Math.min(Core.graphics.getWidth() * 0.84f, 560f);
        BaseDialog done = new BaseDialog(Core.bundle.get("galaxy.settings.backup.restore-done-title"));
        done.cont.margin(14f).defaults().pad(6f).left();

        String safetyPath = res.safetyBackupDir != null ? res.safetyBackupDir.absolutePath() : "-";
        Label msg = new Label(Core.bundle.format(
            "galaxy.settings.backup.restore-done",
            res.fileCount,
            SerpuloMigrationBackup.formatBytes(res.totalBytes),
            safetyPath
        ));
        msg.setWrap(true);
        done.cont.add(msg).width(maxW).left().row();

        done.buttons.button(Core.bundle.get("galaxy.settings.backup.exit-game"), () -> {
            if(Core.app != null){
                Core.app.exit();
            }
        }).size(220f, 54f);
        done.buttons.button("@ok", done::hide).size(140f, 54f);
        done.show();
    }

    /** Strictly returns true only for planets owned by Galaxy Mod (never Serpulo/Erekir/Sun or Legacy Archive). */
    public static boolean isGalaxyPlanet(Planet p){
        if(p == null || p == Planets.serpulo || p == Planets.erekir || p == Planets.sun || p == GalaxyPlanets.legacyArchive) return false;
        if(p == GalaxyPlanets.moon) return true;
        if(p.minfo != null && p.minfo.mod != null && GalaxyMod.MOD_NAME.equals(p.minfo.mod.name)) return true;
        return p.name != null && p.name.startsWith(GalaxyMod.MOD_NAME + "-");
    }

    /** Returns true for planets eligible for developer sector capture finalization on entry. */
    private static boolean isDevCapturablePlanet(Planet p){
        return isGalaxyPlanet(p) || p == Planets.serpulo;
    }

    /** Strictly returns true only for unlockable content belonging to Galaxy Mod (excluding Legacy Archive). */
    public static boolean isGalaxyContent(UnlockableContent c){
        if(c == null) return false;
        if(c == GalaxyPlanets.legacyArchive
            || c == GalaxySectors.crashLanding
            || c == GalaxySectors.lunarRift
            || c == GalaxySectors.farSideCitadel
            || c == GalaxySectors.tinCraterBasin
            || c == GalaxySectors.mareTarFlats
            || c == GalaxySectors.sporeBiodomeRuins
            || c == GalaxySectors.titaniumGorge) return false;
        if(c instanceof Planet p) return isGalaxyPlanet(p);
        if(c.minfo != null && c.minfo.mod != null && GalaxyMod.MOD_NAME.equals(c.minfo.mod.name)) return true;
        return c.name != null && c.name.startsWith(GalaxyMod.MOD_NAME + "-");
    }

    /**
     * Unlocks all Galaxy Mod content (items, liquids, blocks, spacecraft modules, units, recipes, sectors)
     * and marks Galaxy planets as landed. Vanilla and other mods remain completely untouched.
     */
    public static int unlockAllGalaxyTech(){
        if(Vars.content == null) return 0;

        ObjectSet<UnlockableContent> unlockedSet = new ObjectSet<>();
        for(Seq<Content> bucket : Vars.content.getContentMap()){
            if(bucket == null) continue;
            for(Content c : bucket){
                if(c instanceof UnlockableContent u && isGalaxyContent(u)){
                    if(unlockContentAndNode(u)){
                        unlockedSet.add(u);
                    }
                }
            }
        }

        for(TechTree.TechNode node : TechTree.all){
            if(node != null && isGalaxyContent(node.content)){
                if(unlockContentAndNode(node.content)){
                    unlockedSet.add(node.content);
                }
            }
        }

        for(Planet p : Vars.content.planets()){
            if(isGalaxyPlanet(p)){
                SpacecraftFleetSystem.markPlanetLanded(p);
            }
        }

        if(Core.settings != null){
            Core.settings.forceSave();
        }
        rebuildBlockMenu();
        return unlockedSet.size;
    }

    /**
     * Unlocks all nodes on Serpulo's tech tree (including vanilla Serpulo content and Galaxy Mod
     * nodes mounted on Serpulo's tech tree) as well as all Serpulo sector presets.
     * Leaves Erekir and Taiyin-exclusive tech nodes untouched.
     */
    public static int unlockAllSerpuloTech(){
        Planet serpulo = Planets.serpulo;
        if(serpulo == null) return 0;

        ObjectSet<UnlockableContent> unlockedSet = new ObjectSet<>();
        if(serpulo.techTree != null){
            serpulo.techTree.each(node -> {
                if(node == null || node.content == null) return;
                node.content.unlock();
                finishNodeRequirements(node);
                unlockedSet.add(node.content);
            });
        }

        if(serpulo.sectors != null){
            for(Sector s : serpulo.sectors){
                if(s != null && s.preset != null){
                    s.preset.unlock();
                    finishContentNodesOnTree(s.preset, serpulo.techTree);
                    unlockedSet.add(s.preset);
                }
            }
        }

        if(Core.settings != null){
            Core.settings.forceSave();
        }
        rebuildBlockMenu();
        return unlockedSet.size;
    }

    private static void finishContentNodesOnTree(UnlockableContent u, TechTree.TechNode root){
        if(u == null) return;
        if(u.techNodes != null && u.techNodes.any()){
            for(TechTree.TechNode node : u.techNodes){
                if(node != null && (root == null || node == root || node.rootNode == root)){
                    finishNodeRequirements(node);
                }
            }
        }else if(u.techNode != null && (root == null || u.techNode == root || u.techNode.rootNode == root)){
            finishNodeRequirements(u.techNode);
        }
    }

    private static void rebuildBlockMenu(){
        if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null && Vars.ui.hudfrag.blockfrag != null){
            Vars.ui.hudfrag.blockfrag.rebuild();
        }
    }

    private static boolean unlockContentAndNode(UnlockableContent u){
        if(u == null || !isGalaxyContent(u)) return false;
        u.unlock();
        if(u.techNodes != null && u.techNodes.any()){
            for(TechTree.TechNode node : u.techNodes){
                finishNodeRequirements(node);
            }
        }else if(u.techNode != null){
            finishNodeRequirements(u.techNode);
        }
        return true;
    }

    private static void finishNodeRequirements(TechTree.TechNode node){
        if(node == null) return;
        if(node.requirements != null && node.finishedRequirements != null){
            int len = Math.min(node.requirements.length, node.finishedRequirements.length);
            for(int i = 0; i < len; i++){
                if(node.finishedRequirements[i] != null && node.requirements[i] != null){
                    node.finishedRequirements[i].amount = node.requirements[i].amount;
                }
            }
        }
        node.save();
    }

    /**
     * Marks all sectors on Galaxy Mod planets as captured without touching vanilla planets or any non-Galaxy saves.
     */
    public static int captureAllGalaxySectors(){
        if(Vars.content == null) return 0;
        int count = 0;

        for(Planet p : Vars.content.planets()){
            if(!isGalaxyPlanet(p)) continue;
            count += capturePlanetSectors(p, true);
        }

        if(Core.settings != null){
            Core.settings.forceSave();
        }
        return count;
    }

    /**
     * Marks all sectors on Serpulo as captured without touching Taiyin, Erekir, or third-party planets.
     * Existing Serpulo saves keep their buildings; uncaptured saves clear waves/enemy bases on next entry.
     */
    public static int captureAllSerpuloSectors(){
        Planet serpulo = Planets.serpulo;
        if(serpulo == null || serpulo.sectors == null) return 0;

        int count = capturePlanetSectors(serpulo, false);
        if(Core.settings != null){
            Core.settings.forceSave();
        }
        return count;
    }

    private static int capturePlanetSectors(Planet p, boolean galaxyOnly){
        if(p == null || p.sectors == null) return 0;
        if(galaxyOnly){
            SpacecraftFleetSystem.markPlanetLanded(p);
        }

        int count = 0;
        for(Sector s : p.sectors){
            if(s == null) continue;
            if(s.preset != null){
                if(galaxyOnly){
                    if(isGalaxyContent(s.preset)){
                        unlockContentAndNode(s.preset);
                    }
                }else{
                    s.preset.unlock();
                    finishContentNodesOnTree(s.preset, p.techTree);
                }
            }

            if(s.isBeingPlayed()){
                Vars.state.rules.waves = false;
                Vars.state.rules.attackMode = false;
                Vars.state.rules.disableWorldProcessors = true;
                clearWaveTeamEnemies();
                applyCapturedInfo(s, p, true);
                clearDevCapMarker(s);
                if(!Vars.headless && !Vars.net.client() && Vars.control != null && Vars.control.saves != null){
                    Vars.control.saves.saveSector(s);
                }
            }else if(s.save != null){
                // Keep player's existing sector .msav file intact; clear remaining waves/enemy bases on next entry if not already captured.
                boolean alreadyPeacefulBase = s.isCaptured() && s.hasBase();
                applyCapturedInfo(s, p, true);
                if(!alreadyPeacefulBase){
                    setDevCapMarker(s);
                }
            }else{
                applyCapturedInfo(s, p, false);
                s.info.spawnPosition = 0;
                s.info.bestCoreType = p.defaultCore != null ? p.defaultCore : Blocks.coreShard;
                s.saveInfo();
                setDevCapMarker(s);

                Fi file = resolveSectorFile(s);
                if(file != null){
                    writeCapturedSectorStub(file, s);
                    registerSectorSaveSlot(s, file);
                }
            }
            count++;
        }
        return count;
    }

    private static void clearWaveTeamEnemies(){
        if(Vars.state == null || Vars.state.rules == null || Vars.state.rules.waveTeam == null) return;
        Team waveTeam = Vars.state.rules.waveTeam;
        Teams.TeamData data = waveTeam.data();
        if(data != null){
            data.destroyToDerelict();
        }
        if(Groups.unit != null){
            Seq<Unit> toRemove = new Seq<>();
            Groups.unit.each(u -> u != null && u.team == waveTeam, toRemove::add);
            for(Unit u : toRemove){
                u.remove();
            }
        }
    }

    /** Resets all sector saves and capture progress on Taiyin (Moon) without touching Serpulo or Erekir. */
    public static int resetTaiyinProgress(){
        Planet moon = GalaxyPlanets.moon;
        if(moon == null || moon.sectors == null) return 0;

        int count = 0;
        for(Sector s : moon.sectors){
            if(s == null) continue;
            Fi file = resolveSectorFile(s);
            if(file != null){
                if(file.exists()) file.delete();
                Fi bak = file.sibling(file.name() + ".bak");
                if(bak.exists()) bak.delete();
            }
            if(Vars.control != null && Vars.control.saves != null){
                if(s.save != null){
                    Vars.control.saves.getSaveSlots().remove(s.save);
                }
                if(file != null){
                    Saves.SaveSlot byFile = Vars.control.saves.getSaveSlots().find(slot -> slot != null && file.equals(slot.file));
                    if(byFile != null) Vars.control.saves.getSaveSlots().remove(byFile);
                }
            }
            s.save = null;
            s.info = new SectorInfo();
            s.saveInfo();
            clearDevCapMarker(s);
            count++;
        }

        SpacecraftFleetSystem.clearPlanetVisitAndLanding(moon);
        if(moon.name.equals(SpacecraftFleetSystem.getPlayerLocationPlanetName())){
            SpacecraftFleetSystem.setPlayerPlanet(Planets.serpulo);
        }
        if(Core.settings != null){
            Core.settings.forceSave();
        }
        if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null && Vars.ui.hudfrag.blockfrag != null){
            Vars.ui.hudfrag.blockfrag.rebuild();
        }
        return count;
    }

    /**
     * Resets all research/unlock progress on Taiyin's tech tree without removing any TechNode
     * or altering the tree structure. Vanilla Serpulo/Erekir and other mods remain untouched.
     */
    public static int resetTaiyinTechTree(){
        Planet moon = GalaxyPlanets.moon;
        if(moon == null || moon.techTree == null) return 0;

        ObjectSet<UnlockableContent> resetSet = new ObjectSet<>();
        moon.techTree.each(node -> {
            if(node == null || node.content == null || !isGalaxyContent(node.content)) return;
            node.reset();
            node.content.clearUnlock();
            resetSet.add(node.content);
        });

        if(Core.settings != null){
            Core.settings.forceSave();
        }
        if(!Vars.headless && Vars.ui != null && Vars.ui.hudfrag != null && Vars.ui.hudfrag.blockfrag != null){
            Vars.ui.hudfrag.blockfrag.rebuild();
        }
        return resetSet.size;
    }

    private static void applyCapturedInfo(Sector s, Planet p, boolean saveNow){
        if(s.info == null) s.info = new SectorInfo();
        s.info.wasCaptured = true;
        s.info.hasCore = true;
        s.info.waves = false;
        s.info.attack = false;
        s.info.shown = true;
        if(s.info.bestCoreType == null){
            s.info.bestCoreType = p.defaultCore != null ? p.defaultCore : Blocks.coreShard;
        }
        if(saveNow){
            s.saveInfo();
        }
    }

    private static void finalizeDevCapturedSector(Sector sector){
        if(sector == null || !isDevCapturablePlanet(sector.planet) || !hasDevCapMarker(sector)) return;
        if(Vars.state == null || Vars.state.rules == null) return;

        Vars.state.rules.waves = false;
        Vars.state.rules.attackMode = false;
        Vars.state.rules.disableWorldProcessors = true;
        clearWaveTeamEnemies();

        applyCapturedInfo(sector, sector.planet, true);
        clearDevCapMarker(sector);
        if(Core.settings != null){
            Core.settings.forceSave();
        }

        if(!Vars.headless && !Vars.net.client() && Vars.control != null && Vars.control.saves != null){
            Vars.control.saves.saveSector(sector);
        }
    }

    private static String devCapKey(Sector s){
        return "galaxy-dev-cap-" + s.planet.name + "-" + s.id;
    }

    private static boolean hasDevCapMarker(Sector s){
        return s != null && s.planet != null && Core.settings != null && Core.settings.getBool(devCapKey(s), false);
    }

    private static void setDevCapMarker(Sector s){
        if(s != null && s.planet != null && Core.settings != null){
            Core.settings.put(devCapKey(s), true);
        }
    }

    private static void clearDevCapMarker(Sector s){
        if(s != null && s.planet != null && Core.settings != null){
            Core.settings.remove(devCapKey(s));
        }
    }

    private static Fi resolveSectorFile(Sector s){
        if(Vars.control != null && Vars.control.saves != null){
            return Vars.control.saves.getSectorFile(s);
        }
        if(Vars.saveDirectory != null){
            return Vars.saveDirectory.child("sector-" + s.planet.name + "-" + s.id + "." + Vars.saveExtension);
        }
        return null;
    }

    private static void registerSectorSaveSlot(Sector s, Fi file){
        if(Vars.control == null || Vars.control.saves == null || file == null) return;
        Saves.SaveSlot existing = Vars.control.saves.getSaveSlots().find(slot -> slot != null && file.equals(slot.file));
        if(existing != null){
            Vars.control.saves.getSaveSlots().remove(existing);
        }
        Saves.SaveSlot slot = Vars.control.saves.new SaveSlot(file);
        slot.meta = SaveIO.getMeta(file);
        slot.setName(file.nameWithoutExtension());
        slot.setAutosave(true);
        s.save = slot;
        Vars.control.saves.getSaveSlots().add(slot);
    }

    /**
     * Writes a valid Save13 4x4 0-core sector save stub directly to disk without mutating Vars.world or Vars.state.
     * Upon first player entry, Control.playSector detects empty cores + spawnPosition=0 and generates the full
     * sector map cleanly while preserving captured status.
     */
    public static void writeCapturedSectorStub(Fi file, Sector sector){
        SaveVersion ver = SaveIO.getSaveWriter();
        if(ver == null) throw new IllegalStateException("SaveIO.getSaveWriter() returned null");

        file.parent().mkdirs();
        try(DataOutputStream stream = new DataOutputStream(new FastDeflaterOutputStream(file.write(false, Vars.bufferSize)))){
            stream.write(SaveIO.header);
            stream.writeInt(ver.version);

            Rules stubRules = new Rules();
            stubRules.sector = sector;
            stubRules.planet = sector.planet;
            stubRules.waves = false;
            stubRules.attackMode = false;
            stubRules.defaultTeam = Team.sharded;
            if(sector.planet != null){
                stubRules.cloudColor = sector.planet.landCloudColor;
                stubRules.env = sector.planet.defaultEnv;
            }

            String[] modStrings = Vars.mods != null ? Vars.mods.getModStrings().toArray(String.class) : new String[0];
            String mapName = sector.preset != null ? sector.preset.localizedName
                : (sector.planet != null ? sector.planet.localizedName + " " + sector.id : "Sector " + sector.id);

            StringMap metaMap = StringMap.of(
                "saved", Time.millis(),
                "playtime", 0L,
                "build", Version.build,
                "mapname", mapName,
                "wave", 1,
                "tick", 0f,
                "wavetime", 0f,
                "stats", JsonIO.write(new GameStats()),
                "rules", JsonIO.write(stubRules),
                "sectorPreset", sector.preset != null ? sector.preset.name : "",
                "locales", "{}",
                "mods", JsonIO.write(modStrings),
                "controlGroups", "null",
                "width", 4,
                "height", 4,
                "viewpos", Vec2.ZERO.toString(),
                "controlledType", "null",
                "nocores", true,
                "playerteam", Team.sharded.id,
                "galaxyDevStub", true
            );

            ver.writeRegion("meta", stream, out -> ver.writeStringMap(out, metaMap));
            ver.writeRegion("patches", stream, out -> {
                out.writeInt(DataPatcher.patchFormatVersion);
                out.writeInt(0);
            });
            ver.writeRegion("content", stream, ver::writeContentHeader);
            ver.writeRegion("map", stream, out -> {
                out.writeShort(4);
                out.writeShort(4);
                // 16 tiles: 1 floor+overlay run (count=15 means 1 + 15 = 16 tiles)
                out.writeShort(Blocks.stone.id);
                out.writeShort(Blocks.air.id);
                out.writeByte(15);
                // 16 tiles: 1 air block run (packed=0, count=15 means 1 + 15 = 16 tiles)
                out.writeShort(Blocks.air.id);
                out.writeByte(0);
                out.writeByte(15);
            });
            ver.writeRegion("entities", stream, out -> {
                ver.writeEntityMapping(out);
                out.writeInt(0); // active team plans count
                out.writeInt(0); // world entities count
            });
            ver.writeRegion("markers", stream, out -> new MapMarkers().write(out));
            ver.writeRegion("custom", stream, out -> out.writeInt(0));
        }catch(IOException e){
            throw new RuntimeException("Failed to write captured sector stub for " + sector, e);
        }
    }
}
