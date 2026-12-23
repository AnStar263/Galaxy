package galaxy.world.systems;

import arc.*;
import arc.files.*;
import arc.scene.ui.*;
import arc.struct.*;
import arc.util.*;
import galaxy.content.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.game.EventType.*;
import mindustry.type.*;
import mindustry.ui.dialogs.*;

import java.text.*;
import java.util.*;
import java.util.regex.*;

/**
 * Progress safety net and backup/restore service for Galaxy Mod.
 *
 * <p>Provides:
 * <ul>
 *   <li>One-time automatic backup on first client launch after the Serpulo-overhaul version
 *       (V2.1.17+) when existing Serpulo progress is detected.</li>
 *   <li>Reusable manual backup, listing, and one-click restore APIs used by the "Galaxy Mod"
 *       settings panel (available to all players, independent of developer mode).</li>
 * </ul>
 *
 * <p>All backups live under {@code <dataDirectory>/galaxy_backups/<prefix>_<yyyyMMdd_HHmmss>/}
 * and include {@code settings.bin}, {@code settings_backup.bin} (if present), and top-level
 * save files ({@code *.msav*}, {@code *.bak}), strictly skipping {@code saves/mods/} and
 * {@code steam_autocloud.vdf}.</p>
 */
public final class SerpuloMigrationBackup{
    public static final String MIGRATION_FLAG = "galaxy-serpulo-overhaul-backup-done";
    public static final String SETTINGS_MAX_BACKUPS_KEY = "galaxy-backup-max-count";
    public static final int DEFAULT_MAX_BACKUPS = 10;
    public static final int[] MAX_BACKUP_OPTIONS = {5, 10, 20, 0};

    public static final String PREFIX_PRE_OVERHAUL = "pre_serpulo_overhaul";
    public static final String PREFIX_MANUAL = "manual";
    public static final String PREFIX_BEFORE_RESTORE = "before_restore";

    private static final String BACKUP_ROOT_NAME = "galaxy_backups";
    private static final String MOD_VERSION = "V2.1.17";
    private static final int MAX_NOTE_LENGTH = 40;
    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("(\\d{8}_\\d{6})(?:_(\\d+))?$");

    private static boolean hooked = false;

    private SerpuloMigrationBackup(){
    }

    public static void init(){
        if(hooked || Vars.headless) return;
        hooked = true;

        Events.on(ClientLoadEvent.class, e -> {
            if(Core.settings == null || Core.settings.getBool(MIGRATION_FLAG, false)){
                return;
            }
            if(!hasExistingSerpuloProgress()){
                // Brand-new profile with zero Serpulo progress: mark done silently without empty backups.
                Core.settings.put(MIGRATION_FLAG, true);
                Core.settings.forceSave();
                return;
            }

            BackupResult result = createBackup(PREFIX_PRE_OVERHAUL);
            // Mark flag after running so even a read-only disk never traps the player in a popup loop.
            Core.settings.put(MIGRATION_FLAG, true);
            Core.settings.forceSave();

            Time.runTask(30f, () -> showNoticeDialog(result));
        });
    }

    /** Returns the root directory storing all Galaxy Mod backups, or null if unavailable. */
    public static Fi getBackupRootDir(){
        Fi baseDir = Vars.dataDirectory != null
            ? Vars.dataDirectory
            : (Core.settings != null ? Core.settings.getDataDirectory() : null);
        return baseDir != null ? baseDir.child(BACKUP_ROOT_NAME) : null;
    }

    private static Fi getSettingsDir(){
        if(Core.settings != null && Core.settings.getDataDirectory() != null){
            return Core.settings.getDataDirectory();
        }
        return Vars.dataDirectory;
    }

    private static Fi getSavesDir(){
        return Vars.saveDirectory;
    }

    /** Returns the configured max retention count for manual & safety backups (0 = unlimited). */
    public static int getMaxBackups(){
        if(Core.settings == null) return DEFAULT_MAX_BACKUPS;
        int val = Core.settings.getInt(SETTINGS_MAX_BACKUPS_KEY, DEFAULT_MAX_BACKUPS);
        return val < 0 ? 0 : val;
    }

    /** Persists the max retention count (0 = unlimited) and immediately prunes if requested. */
    public static int setMaxBackups(int maxCount, boolean pruneNow){
        int clamped = Math.max(0, maxCount);
        if(Core.settings != null){
            Core.settings.put(SETTINGS_MAX_BACKUPS_KEY, clamped);
            Core.settings.forceSave();
        }
        return pruneNow ? pruneOldBackups(clamped) : 0;
    }

    /**
     * Creates a timestamped backup folder under {@code galaxy_backups/}.
     * Copies {@code settings.bin}, {@code settings_backup.bin}, and top-level save files only.
     */
    public static BackupResult createBackup(String prefix){
        return createBackup(prefix, null);
    }

    /**
     * Creates a timestamped backup folder with an optional short user note and campaign snapshot summary.
     * Automatically prunes older {@code manual_*} / {@code before_restore_*} backups if a retention limit
     * is configured (never auto-deletes {@code pre_serpulo_overhaul_*} migration backups).
     */
    public static BackupResult createBackup(String prefix, String note){
        BackupResult res = new BackupResult();
        String safePrefix = sanitizePrefix(prefix);
        String cleanNote = sanitizeNote(note);
        try{
            Fi rootDir = getBackupRootDir();
            if(rootDir == null){
                res.error = "dataDirectory unavailable";
                return res;
            }

            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(new Date());
            Fi backupDir = resolveUniqueBackupDir(rootDir, safePrefix + "_" + stamp);
            backupDir.mkdirs();
            res.backupDir = backupDir;

            // 1. Back up settings.bin & settings_backup.bin (holds tech tree unlocks & sector metadata)
            Fi settingsDir = getSettingsDir();
            if(settingsDir != null && settingsDir.exists()){
                copyIfExists(settingsDir.child("settings.bin"), backupDir.child("settings.bin"), res);
                copyIfExists(settingsDir.child("settings_backup.bin"), backupDir.child("settings_backup.bin"), res);
            }

            // 2. Back up top-level save files only (*.msav*, *.bak), NEVER copying saves/mods/
            Fi savesDir = getSavesDir();
            if(savesDir != null && savesDir.exists()){
                Fi savesOut = backupDir.child("saves");
                Fi[] files = savesDir.list();
                if(files != null){
                    for(Fi f : files){
                        if(f == null || f.isDirectory()) continue;
                        if(!isBackupableSaveFile(f.name())) continue;
                        if(!savesOut.exists()) savesOut.mkdirs();
                        copyIfExists(f, savesOut.child(f.name()), res);
                    }
                }
            }

            if(res.fileCount == 0){
                // Clean up empty directory so no junk folders accumulate
                try{
                    backupDir.deleteDirectory();
                }catch(Throwable ignored){
                }
                res.backupDir = null;
                res.success = false;
                res.error = "No settings/save files found to back up";
                return res;
            }

            // 3. Write human-readable manifest with note & campaign progress snapshot (excluded from fileCount/totalBytes)
            SnapshotStats snap = captureCurrentSnapshot();
            StringBuilder info = new StringBuilder();
            info.append("Galaxy Mod backup\n");
            info.append("Type: ").append(safePrefix).append('\n');
            info.append("Version: ").append(MOD_VERSION).append('\n');
            info.append("Timestamp: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date())).append('\n');
            if(!cleanNote.isEmpty()){
                info.append("Note: ").append(cleanNote).append('\n');
            }
            if(snap.hasData){
                info.append("SerpuloCaptured: ").append(snap.serpuloCaptured).append('\n');
                info.append("TaiyinCaptured: ").append(snap.taiyinCaptured).append('\n');
                info.append("SerpuloTech: ").append(snap.serpuloTechUnlocked).append('/').append(snap.serpuloTechTotal).append('\n');
                info.append("TaiyinTech: ").append(snap.taiyinTechUnlocked).append('/').append(snap.taiyinTechTotal).append('\n');
            }
            info.append("Files copied: ").append(res.fileCount).append('\n');
            info.append("Total size: ").append(formatBytes(res.totalBytes)).append("\n\n");
            info.append("How to restore:\n");
            info.append("1. Return to the main menu and use Settings -> Galaxy Mod -> Restore Backup, OR close Mindustry completely.\n");
            info.append("2. Copy settings.bin / settings_backup.bin back into the game data directory.\n");
            info.append("3. Copy files inside saves/ back into the game saves/ directory (do NOT delete saves/mods/).\n");
            backupDir.child("backup-info.txt").writeString(info.toString(), false, "UTF-8");

            res.success = true;
            res.note = cleanNote;
            res.prunedCount = pruneOldBackups(getMaxBackups());
            Log.info("GalaxyMod created backup [@] (@ files, @, pruned=@) at @",
                safePrefix, res.fileCount, formatBytes(res.totalBytes), res.prunedCount, backupDir.absolutePath());
        }catch(Throwable t){
            res.success = false;
            res.error = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            Log.err("GalaxyMod failed to create backup [" + safePrefix + "]", t);
        }
        return res;
    }

    /**
     * Deletes a single backup directory strictly inside {@code galaxy_backups/}.
     */
    public static boolean deleteBackup(Fi backupDir){
        if(backupDir == null || !backupDir.exists() || !backupDir.isDirectory()) return false;
        Fi rootDir = getBackupRootDir();
        if(rootDir == null) return false;
        try{
            // Strict containment check so this method can never delete outside galaxy_backups/
            String rootCanonical = rootDir.file().getCanonicalPath();
            String targetCanonical = backupDir.file().getCanonicalPath();
            if(!targetCanonical.startsWith(rootCanonical + java.io.File.separator)){
                Log.err("Refused to delete path outside galaxy_backups: @", targetCanonical);
                return false;
            }
            backupDir.deleteDirectory();
            Log.info("GalaxyMod deleted backup [@]", backupDir.name());
            return true;
        }catch(Throwable t){
            Log.err("GalaxyMod failed to delete backup", t);
            return false;
        }
    }

    /**
     * Keeps only the newest {@code maxCount} backups among {@code manual_*} and {@code before_restore_*}.
     * Automatic migration backups ({@code pre_serpulo_overhaul_*}) are always preserved.
     * Passing {@code maxCount <= 0} disables pruning and returns {@code 0}.
     */
    public static int pruneOldBackups(int maxCount){
        if(maxCount <= 0) return 0;
        Seq<BackupInfo> all = listBackups();
        int kept = 0;
        int deleted = 0;
        for(BackupInfo info : all){
            if(info == null || info.dir == null) continue;
            // Always protect one-time pre-overhaul migration snapshots from automatic pruning
            if(info.name != null && info.name.startsWith(PREFIX_PRE_OVERHAUL)) continue;
            if(!isPrunableBackupName(info.name)) continue;

            if(kept < maxCount){
                kept++;
            }else if(deleteBackup(info.dir)){
                deleted++;
            }
        }
        return deleted;
    }

    private static boolean isPrunableBackupName(String name){
        if(name == null) return false;
        return name.startsWith(PREFIX_MANUAL) || name.startsWith(PREFIX_BEFORE_RESTORE);
    }

    /** Captures live Serpulo/Taiyin sector capture and tech-tree unlock counts for snapshot display & diff. */
    public static SnapshotStats captureCurrentSnapshot(){
        SnapshotStats stats = new SnapshotStats();
        try{
            if(Planets.serpulo != null){
                stats.serpuloCaptured = countCapturedSectors(Planets.serpulo);
                int[] tech = countTechTreeProgress(Planets.serpulo.techTree);
                stats.serpuloTechUnlocked = tech[0];
                stats.serpuloTechTotal = tech[1];
                stats.hasData = true;
            }
            if(GalaxyPlanets.moon != null){
                stats.taiyinCaptured = countCapturedSectors(GalaxyPlanets.moon);
                int[] tech = countTechTreeProgress(GalaxyPlanets.moon.techTree);
                stats.taiyinTechUnlocked = tech[0];
                stats.taiyinTechTotal = tech[1];
                stats.hasData = true;
            }
        }catch(Throwable ignored){
        }
        return stats;
    }

    private static int countCapturedSectors(Planet planet){
        if(planet == null || planet.sectors == null) return 0;
        int count = 0;
        for(Sector s : planet.sectors){
            if(s == null) continue;
            if(s.hasBase() || s.isCaptured() || (s.info != null && s.info.wasCaptured)){
                count++;
            }
        }
        return count;
    }

    private static int[] countTechTreeProgress(TechTree.TechNode root){
        if(root == null) return new int[]{0, 0};
        final int[] counts = new int[2];
        ObjectSet<mindustry.ctype.UnlockableContent> seen = new ObjectSet<>();
        root.each(node -> {
            if(node == null || node.content == null || !seen.add(node.content)) return;
            counts[1]++;
            if(node.content.unlocked()){
                counts[0]++;
            }
        });
        return counts;
    }

    /**
     * Lists all valid backup folders inside {@code galaxy_backups/}, sorted newest-first.
     */
    public static Seq<BackupInfo> listBackups(){
        Seq<BackupInfo> result = new Seq<>();
        Fi rootDir = getBackupRootDir();
        if(rootDir == null || !rootDir.exists() || !rootDir.isDirectory()){
            return result;
        }

        Fi[] children = rootDir.list();
        if(children == null) return result;

        for(Fi dir : children){
            if(dir == null || !dir.isDirectory()) continue;
            BackupInfo info = inspectBackupDir(dir);
            if(info != null && info.fileCount > 0){
                result.add(info);
            }
        }

        result.sort((a, b) -> {
            if(a.sortKey != null && b.sortKey != null){
                int cmp = b.sortKey.compareTo(a.sortKey);
                if(cmp != 0) return cmp;
            }
            int mCmp = Long.compare(b.lastModified, a.lastModified);
            if(mCmp != 0) return mCmp;
            return b.name.compareTo(a.name);
        });
        return result;
    }

    /**
     * Restores settings and top-level save files from {@code backupDir}.
     * Automatically creates a {@code before_restore} safety backup first when current files exist,
     * never deletes {@code saves/mods/} or {@code steam_autocloud.vdf}, and reloads {@code Core.settings}
     * in memory so shutdown saves cannot clobber the restored {@code settings.bin}.
     */
    public static BackupResult restoreBackup(Fi backupDir){
        BackupResult res = new BackupResult();
        res.backupDir = backupDir;
        try{
            if(backupDir == null || !backupDir.exists() || !backupDir.isDirectory()){
                res.error = "Backup directory does not exist";
                return res;
            }

            BackupInfo info = inspectBackupDir(backupDir);
            if(info == null || info.fileCount == 0){
                res.error = "Backup directory contains no settings or save files";
                return res;
            }

            // 1. Always take a safety snapshot before overwriting existing data
            if(hasAnyCurrentBackupableFiles()){
                BackupResult safety = createBackup(PREFIX_BEFORE_RESTORE);
                res.safetyBackupDir = safety.backupDir;
                if(!safety.success){
                    res.error = "Safety backup failed: " + (safety.error != null ? safety.error : "unknown");
                    return res;
                }
            }

            // 2. Restore settings.bin & settings_backup.bin
            boolean restoredSettings = false;
            Fi settingsDir = getSettingsDir();
            if(settingsDir != null){
                Fi srcSettings = backupDir.child("settings.bin");
                Fi srcSettingsBak = backupDir.child("settings_backup.bin");
                if((srcSettings.exists() && !srcSettings.isDirectory())
                    || (srcSettingsBak.exists() && !srcSettingsBak.isDirectory())){
                    settingsDir.mkdirs();
                }
                if(copyIfExists(srcSettings, settingsDir.child("settings.bin"), res)){
                    restoredSettings = true;
                }
                if(copyIfExists(srcSettingsBak, settingsDir.child("settings_backup.bin"), res)){
                    restoredSettings = true;
                }
            }

            // 3. Restore top-level save files only (never touching saves/mods/ or steam_autocloud.vdf)
            Fi savesIn = backupDir.child("saves");
            Fi savesDir = getSavesDir();
            if(savesIn.exists() && savesIn.isDirectory() && savesDir != null){
                Fi[] files = savesIn.list();
                if(files != null){
                    for(Fi f : files){
                        if(f == null || f.isDirectory()) continue;
                        if(!isBackupableSaveFile(f.name())) continue;
                        if(!savesDir.exists()) savesDir.mkdirs();
                        copyIfExists(f, savesDir.child(f.name()), res);
                    }
                }
            }

            if(res.fileCount == 0){
                res.success = false;
                res.error = "No files were restored";
                return res;
            }

            // 4. Clear stale in-memory keys and reload restored settings so shutdown saves cannot
            // resurrect post-backup keys or overwrite restored settings.bin.
            // Keep MIGRATION_FLAG true so restoring a pre-overhaul backup doesn't trigger a redundant popup loop.
            if(restoredSettings && Core.settings != null){
                try{
                    Core.settings.clear();
                    Core.settings.load();
                    Core.settings.put(MIGRATION_FLAG, true);
                    Core.settings.forceSave();
                }catch(Throwable t){
                    Log.err("GalaxyMod failed to reload Core.settings after restore", t);
                }
            }

            res.success = true;
            Log.info("GalaxyMod restored backup [@] (@ files, @); safety backup at @",
                backupDir.name(), res.fileCount, formatBytes(res.totalBytes),
                res.safetyBackupDir != null ? res.safetyBackupDir.absolutePath() : "none");
        }catch(Throwable t){
            res.success = false;
            res.error = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            Log.err("GalaxyMod failed to restore backup", t);
        }
        return res;
    }

    /** Returns the localization key describing a backup folder's origin type. */
    public static String backupTypeBundleKey(String folderName){
        if(folderName != null){
            if(folderName.startsWith(PREFIX_PRE_OVERHAUL)) return "galaxy.settings.backup.type.auto";
            if(folderName.startsWith(PREFIX_BEFORE_RESTORE)) return "galaxy.settings.backup.type.safety";
            if(folderName.startsWith(PREFIX_MANUAL)) return "galaxy.settings.backup.type.manual";
        }
        return "galaxy.settings.backup.type.other";
    }

    private static boolean hasExistingSerpuloProgress(){
        if(Planets.serpulo != null && Planets.serpulo.sectors != null){
            for(Sector sec : Planets.serpulo.sectors){
                if(sec == null) continue;
                if(sec.hasBase() || sec.isCaptured() || (sec.info != null && sec.info.wasCaptured)){
                    return true;
                }
            }
        }
        if(Vars.content != null){
            for(SectorPreset preset : Vars.content.sectors()){
                if(preset == null || preset.planet != Planets.serpulo || preset.sector == null) continue;
                if(preset.sector.hasBase() || preset.sector.isCaptured()
                    || (preset.sector.info != null && preset.sector.info.wasCaptured)){
                    return true;
                }
            }
        }
        Fi savesDir = getSavesDir();
        if(savesDir != null && savesDir.exists()){
            Fi[] files = savesDir.list();
            if(files != null){
                for(Fi f : files){
                    if(f == null || f.isDirectory()) continue;
                    String name = f.name().toLowerCase(Locale.ROOT);
                    if(name.startsWith("sector-serpulo-") && name.contains(".msav")){
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasAnyCurrentBackupableFiles(){
        Fi settingsDir = getSettingsDir();
        if(settingsDir != null && settingsDir.exists()){
            Fi s = settingsDir.child("settings.bin");
            if(s.exists() && !s.isDirectory()) return true;
            Fi sb = settingsDir.child("settings_backup.bin");
            if(sb.exists() && !sb.isDirectory()) return true;
        }
        Fi savesDir = getSavesDir();
        if(savesDir != null && savesDir.exists()){
            Fi[] files = savesDir.list();
            if(files != null){
                for(Fi f : files){
                    if(f == null || f.isDirectory()) continue;
                    if(isBackupableSaveFile(f.name())) return true;
                }
            }
        }
        return false;
    }

    private static BackupInfo inspectBackupDir(Fi dir){
        BackupInfo info = new BackupInfo();
        info.dir = dir;
        info.name = dir.name();
        info.lastModified = dir.lastModified();

        Fi s = dir.child("settings.bin");
        if(s.exists() && !s.isDirectory()){
            info.fileCount++;
            info.totalBytes += s.length();
        }
        Fi sb = dir.child("settings_backup.bin");
        if(sb.exists() && !sb.isDirectory()){
            info.fileCount++;
            info.totalBytes += sb.length();
        }

        Fi savesDir = dir.child("saves");
        if(savesDir.exists() && savesDir.isDirectory()){
            Fi[] files = savesDir.list();
            if(files != null){
                for(Fi f : files){
                    if(f == null || f.isDirectory()) continue;
                    if(!isBackupableSaveFile(f.name())) continue;
                    info.fileCount++;
                    info.totalBytes += f.length();
                }
            }
        }

        Matcher m = TIMESTAMP_PATTERN.matcher(info.name);
        if(m.find()){
            String raw = m.group(1);
            String seq = m.group(2);
            int seqNum = 1;
            if(seq != null){
                try{
                    seqNum = Integer.parseInt(seq);
                }catch(NumberFormatException ignored){
                }
            }
            info.sortKey = raw + "_" + String.format(Locale.ROOT, "%04d", seqNum);
            info.timestampLabel = raw.substring(0, 4) + "-" + raw.substring(4, 6) + "-" + raw.substring(6, 8)
                + " " + raw.substring(9, 11) + ":" + raw.substring(11, 13) + ":" + raw.substring(13, 15)
                + (seqNum > 1 ? " (#" + seqNum + ")" : "");
        }else{
            info.timestampLabel = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
                .format(new Date(info.lastModified > 0L ? info.lastModified : 0L));
        }

        // Parse optional metadata (version, user note, campaign snapshot) from backup-info.txt
        parseBackupManifest(dir.child("backup-info.txt"), info);
        return info;
    }

    private static void parseBackupManifest(Fi manifest, BackupInfo info){
        if(manifest == null || !manifest.exists() || manifest.isDirectory()) return;
        try{
            String text = manifest.readString("UTF-8");
            if(text == null || text.isEmpty()) return;
            String[] lines = text.split("\\r?\\n");
            for(String raw : lines){
                int colon = raw.indexOf(':');
                if(colon <= 0) continue;
                String key = raw.substring(0, colon).trim();
                String val = raw.substring(colon + 1).trim();
                if(val.isEmpty()) continue;

                switch(key){
                    case "Version":
                        info.version = val;
                        break;
                    case "Note":
                        info.note = val;
                        break;
                    case "SerpuloCaptured":
                        info.serpuloCaptured = parseIntSafe(val, -1);
                        info.hasSnapshot = info.hasSnapshot || info.serpuloCaptured >= 0;
                        break;
                    case "TaiyinCaptured":
                        info.taiyinCaptured = parseIntSafe(val, -1);
                        info.hasSnapshot = info.hasSnapshot || info.taiyinCaptured >= 0;
                        break;
                    case "SerpuloTech":
                        int[] st = parseRatio(val);
                        if(st != null){
                            info.serpuloTechUnlocked = st[0];
                            info.serpuloTechTotal = st[1];
                            info.hasSnapshot = true;
                        }
                        break;
                    case "TaiyinTech":
                        int[] tt = parseRatio(val);
                        if(tt != null){
                            info.taiyinTechUnlocked = tt[0];
                            info.taiyinTechTotal = tt[1];
                            info.hasSnapshot = true;
                        }
                        break;
                    default:
                        break;
                }
            }
        }catch(Throwable ignored){
        }
    }

    private static int parseIntSafe(String s, int fallback){
        try{
            return Integer.parseInt(s.trim());
        }catch(NumberFormatException e){
            return fallback;
        }
    }

    private static int[] parseRatio(String s){
        int slash = s.indexOf('/');
        if(slash <= 0 || slash >= s.length() - 1) return null;
        int a = parseIntSafe(s.substring(0, slash), -1);
        int b = parseIntSafe(s.substring(slash + 1), -1);
        return (a >= 0 && b >= 0) ? new int[]{a, b} : null;
    }

    public static String sanitizeNote(String note){
        if(note == null) return "";
        String clean = note.replace('\r', ' ').replace('\n', ' ').trim();
        if(clean.length() > MAX_NOTE_LENGTH){
            clean = clean.substring(0, MAX_NOTE_LENGTH);
        }
        return clean;
    }

    private static Fi resolveUniqueBackupDir(Fi rootDir, String baseName){
        Fi candidate = rootDir.child(baseName);
        if(!candidate.exists()) return candidate;
        for(int i = 2; i < 1000; i++){
            Fi next = rootDir.child(baseName + "_" + i);
            if(!next.exists()) return next;
        }
        return rootDir.child(baseName + "_" + System.currentTimeMillis());
    }

    private static String sanitizePrefix(String prefix){
        if(prefix == null || prefix.isEmpty()) return PREFIX_MANUAL;
        String clean = prefix.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        return clean.isEmpty() ? PREFIX_MANUAL : clean;
    }

    private static boolean isBackupableSaveFile(String name){
        if(name == null) return false;
        String low = name.toLowerCase(Locale.ROOT);
        if(low.equals("steam_autocloud.vdf")) return false;
        return low.endsWith(".msav") || low.endsWith(".msav.backup") || low.endsWith(".msav-backup")
            || low.endsWith(".msav.bak") || low.endsWith(".bak");
    }

    private static boolean copyIfExists(Fi src, Fi dst, BackupResult res){
        if(src == null || !src.exists() || src.isDirectory()) return false;
        src.copyTo(dst);
        res.fileCount++;
        res.totalBytes += src.length();
        return true;
    }

    public static String formatBytes(long bytes){
        if(bytes < 1024L) return bytes + " B";
        if(bytes < 1024L * 1024L) return Strings.autoFixed(bytes / 1024f, 1) + " KB";
        return Strings.autoFixed(bytes / (1024f * 1024f), 2) + " MB";
    }

    private static void showNoticeDialog(BackupResult res){
        if(Vars.headless || Core.scene == null || Core.bundle == null) return;

        BaseDialog dialog = new BaseDialog(Core.bundle.get("galaxy.migration.title"));
        dialog.cont.margin(14f).defaults().pad(6f).left();

        Label notice = new Label(Core.bundle.get("galaxy.migration.notice"));
        notice.setWrap(true);
        dialog.cont.add(notice).width(Math.min(Core.graphics.getWidth() * 0.82f, 560f)).left().row();

        String backupText;
        if(res.success && res.backupDir != null){
            backupText = Core.bundle.format(
                "galaxy.migration.backup-ok",
                res.fileCount,
                formatBytes(res.totalBytes),
                res.backupDir.absolutePath()
            );
        }else{
            backupText = Core.bundle.format(
                "galaxy.migration.backup-fail",
                res.error != null ? res.error : "unknown"
            );
        }

        Label backupLabel = new Label(backupText);
        backupLabel.setWrap(true);
        dialog.cont.add(backupLabel).width(Math.min(Core.graphics.getWidth() * 0.82f, 560f)).padTop(8f).left().row();

        if(!Vars.mobile && res.success && res.backupDir != null){
            dialog.buttons.button(Core.bundle.get("galaxy.migration.open-folder"), () -> {
                try{
                    Core.app.openFolder(res.backupDir.file().getAbsolutePath());
                }catch(Throwable t){
                    Log.err("Failed to open backup folder", t);
                }
            }).size(210f, 54f);
        }
        dialog.buttons.button("@ok", dialog::hide).size(160f, 54f);
        dialog.show();
    }

    public static final class SnapshotStats{
        public boolean hasData = false;
        public int serpuloCaptured = 0;
        public int taiyinCaptured = 0;
        public int serpuloTechUnlocked = 0;
        public int serpuloTechTotal = 0;
        public int taiyinTechUnlocked = 0;
        public int taiyinTechTotal = 0;
    }

    public static final class BackupInfo{
        public Fi dir;
        public String name;
        public String timestampLabel;
        public String version;
        public String note;
        public long lastModified;
        public int fileCount;
        public long totalBytes;
        public boolean hasSnapshot = false;
        public int serpuloCaptured = -1;
        public int taiyinCaptured = -1;
        public int serpuloTechUnlocked = -1;
        public int serpuloTechTotal = -1;
        public int taiyinTechUnlocked = -1;
        public int taiyinTechTotal = -1;
        String sortKey;
    }

    public static final class BackupResult{
        public boolean success = false;
        public Fi backupDir;
        public Fi safetyBackupDir;
        public int fileCount = 0;
        public long totalBytes = 0L;
        public int prunedCount = 0;
        public String note = "";
        public String error;
    }
}
