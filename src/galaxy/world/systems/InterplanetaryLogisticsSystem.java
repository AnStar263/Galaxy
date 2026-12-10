package galaxy.world.systems;

import arc.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.game.EventType.*;
import mindustry.type.*;

/**
 * Cross-planet Interplanetary Logistics Network for Galaxy Mod.
 *
 * Unlike vanilla LaunchPad/LandingPad (which are strictly locked to a single planet via
 * PlanetDialog select mode and SectorInfo.eachImport(planet)), this ledger tracks:
 * 1. Persistent transit buffers (actual launched payloads waiting to land at a destination sector).
 * 2. Active per-pad interplanetary export routes (sustained items/sec exported from owned bases
 *    on any planet to any owned destination sector on any planet).
 *
 * All state persists cleanly to Core.settings so cross-planet deliveries survive sector switches
 * and game restarts.
 */
public class InterplanetaryLogisticsSystem{
    private static final String SETTINGS_KEY = "galaxy-interplanetary-logistics-v1";
    private static final int MAX_TRANSIT_PER_ITEM = 250_000;

    /** Active export route entry owned by a specific InterplanetaryLaunchPad tile. */
    public static class RouteEntry{
        public String padKey;      // "sourcePlanet:sourceSectorId#tilePos"
        public String sourceKey;   // "sourcePlanet:sourceSectorId"
        public String destKey;     // "destPlanet:destSectorId"
        public String itemName;    // Item.name
        public float ratePerSec;   // items/sec

        public RouteEntry(String padKey, String sourceKey, String destKey, String itemName, float ratePerSec){
            this.padKey = padKey;
            this.sourceKey = sourceKey;
            this.destKey = destKey;
            this.itemName = itemName;
            this.ratePerSec = ratePerSec;
        }
    }

    /** padKey -> RouteEntry */
    private static final ObjectMap<String, RouteEntry> routes = new ObjectMap<>();
    /** destKey -> (itemName -> queued items in transit) */
    private static final ObjectMap<String, ObjectIntMap<String>> transitBuffers = new ObjectMap<>();
    /** Runtime fractional import progress for the currently loaded sector: itemName -> accumulated items */
    private static final ObjectFloatMap<String> liveImportProgress = new ObjectFloatMap<>();

    private static boolean initialized = false;
    private static boolean dirty = false;
    private static float saveCooldown = 0f;
    private static long lastTickUpdateId = -1;

    public static void init(){
        if(initialized) return;
        initialized = true;

        load();

        Events.on(WorldLoadEvent.class, e -> {
            liveImportProgress.clear();
            lastTickUpdateId = -1;
        });

        Events.on(SaveWriteEvent.class, e -> flushIfDirty());
        Events.on(StateChangeEvent.class, e -> flushIfDirty());

        Events.run(Trigger.update, () -> {
            if(dirty){
                saveCooldown -= Time.delta;
                if(saveCooldown <= 0f){
                    save();
                }
            }
        });
    }

    /** Unique sector identifier: "planetName:sectorId". */
    public static String sectorKey(@Nullable Sector sector){
        if(sector == null || sector.planet == null) return "";
        return sector.planet.name + ":" + sector.id;
    }

    /** Unique per-pad identifier inside a sector. */
    public static String padKey(@Nullable Sector sector, int tilePos){
        return sectorKey(sector) + "#" + tilePos;
    }

    /** Resolves a "planetName:sectorId" key back to a Sector, or null if invalid. */
    public static @Nullable Sector resolveSector(@Nullable String key){
        if(key == null || key.isEmpty()) return null;
        int colon = key.lastIndexOf(':');
        if(colon <= 0 || colon >= key.length() - 1) return null;
        String planetName = key.substring(0, colon);
        int id;
        try{
            id = Integer.parseInt(key.substring(colon + 1));
        }catch(NumberFormatException e){
            return null;
        }
        Planet planet = Vars.content.planet(planetName);
        if(planet == null || id < 0 || id >= planet.sectors.size) return null;
        return planet.sectors.get(id);
    }

    /** True if the sector key points to a valid sector that currently has a player base. */
    public static boolean isSectorActiveBase(@Nullable String key){
        Sector s = resolveSector(key);
        return s != null && s.hasBase();
    }

    /** Formats a target sector key as "[Planet] SectorName" for UI display. */
    public static String formatTarget(@Nullable String key){
        Sector s = resolveSector(key);
        if(s == null) return Core.bundle.get("galaxy.ip.no-target");
        String pName = s.planet.localizedName != null ? s.planet.localizedName : s.planet.name;
        return "[" + pName + "] " + s.name();
    }

    /** Returns all planets that currently have at least one player-captured base sector. */
    public static Seq<Planet> getPlanetsWithBases(){
        Seq<Planet> out = new Seq<>();
        for(Planet p : Vars.content.planets()){
            if(!p.accessible || p.sectors == null) continue;
            for(Sector s : p.sectors){
                if(s.hasBase()){
                    out.add(p);
                    break;
                }
            }
        }
        return out;
    }

    /** Returns all captured sectors on a planet (excluding the optional current source sector). */
    public static Seq<Sector> getOwnedSectors(Planet planet, @Nullable Sector exclude){
        Seq<Sector> out = new Seq<>();
        if(planet == null || planet.sectors == null) return out;
        for(Sector s : planet.sectors){
            if(s.hasBase() && s != exclude){
                out.add(s);
            }
        }
        // Sort named campaign presets first, then by sector ID
        out.sort((a, b) -> {
            boolean ap = a.preset != null;
            boolean bp = b.preset != null;
            if(ap != bp) return ap ? -1 : 1;
            return Integer.compare(a.id, b.id);
        });
        return out;
    }

    /**
     * Records a completed interplanetary rocket launch from a pad:
     * adds the launched payload to the destination transit buffer and updates the pad's sustained route.
     */
    public static void recordLaunch(Sector source, int tilePos, String destKey, Item item, int amount, float ratePerSec){
        if(source == null || destKey == null || destKey.isEmpty() || item == null || amount <= 0) return;
        String srcKey = sectorKey(source);
        if(srcKey.equals(destKey)) return;

        // 1. Add real launched payload into destination transit buffer
        ObjectIntMap<String> buf = transitBuffers.get(destKey, ObjectIntMap::new);
        int next = Math.min(MAX_TRANSIT_PER_ITEM, buf.get(item.name, 0) + amount);
        buf.put(item.name, next);

        // 2. Register/refresh sustained interplanetary route for this launch pad
        String pk = padKey(source, tilePos);
        routes.put(pk, new RouteEntry(pk, srcKey, destKey, item.name, Math.max(0f, ratePerSec)));
        markDirty();
    }

    /** Clears the sustained export route when a launch pad is removed, retargeted, or stalls. */
    public static void clearPadRoute(@Nullable Sector source, int tilePos){
        if(source == null) return;
        String pk = padKey(source, tilePos);
        if(routes.remove(pk) != null){
            markDirty();
        }
    }

    /** Returns queued transit items waiting to land at a destination sector. */
    public static int getTransitAmount(@Nullable Sector dest, @Nullable Item item){
        if(dest == null || item == null) return 0;
        ObjectIntMap<String> buf = transitBuffers.get(sectorKey(dest));
        return buf == null ? 0 : buf.get(item.name, 0);
    }

    /** Returns sustained cross-planet import rate (items/sec) targeting this sector for a specific item. */
    public static float getIncomingRate(@Nullable Sector dest, @Nullable Item item){
        if(dest == null || item == null) return 0f;
        String dk = sectorKey(dest);
        float total = 0f;
        for(RouteEntry r : routes.values()){
            if(dk.equals(r.destKey) && item.name.equals(r.itemName) && !dk.equals(r.sourceKey)){
                if(isSectorActiveBase(r.sourceKey)){
                    total += r.ratePerSec;
                }
            }
        }
        return total;
    }

    /** Summary of all items currently incoming (either via active routes or queued transit buffer) to a sector. */
    public static ObjectFloatMap<Item> getIncomingSummary(@Nullable Sector dest){
        ObjectFloatMap<Item> map = new ObjectFloatMap<>();
        if(dest == null) return map;
        String dk = sectorKey(dest);

        for(RouteEntry r : routes.values()){
            if(dk.equals(r.destKey) && !dk.equals(r.sourceKey) && isSectorActiveBase(r.sourceKey)){
                Item item = Vars.content.item(r.itemName);
                if(item != null && r.ratePerSec > 0f){
                    map.increment(item, 0f, r.ratePerSec);
                }
            }
        }
        ObjectIntMap<String> buf = transitBuffers.get(dk);
        if(buf != null){
            for(ObjectIntMap.Entry<String> e : buf.entries()){
                if(e.value > 0){
                    Item item = Vars.content.item(e.key);
                    if(item != null && !map.containsKey(item)){
                        map.put(item, 0f);
                    }
                }
            }
        }
        return map;
    }

    /** Advances sustained import accumulators once per simulation tick for the active campaign sector. */
    public static void updateDestinationAccumulators(Sector dest, int maxCapPerItem){
        if(dest == null || Vars.state == null || lastTickUpdateId == Vars.state.updateId) return;
        lastTickUpdateId = Vars.state.updateId;

        String dk = sectorKey(dest);
        float dtSec = Time.delta / 60f;
        if(dtSec <= 0f) return;

        // Accumulate from all active remote bases pointing at this destination sector
        for(RouteEntry r : routes.values()){
            if(dk.equals(r.destKey) && !dk.equals(r.sourceKey) && r.ratePerSec > 0f && isSectorActiveBase(r.sourceKey)){
                float cur = liveImportProgress.get(r.itemName, 0f);
                // Cap buffered virtual progress to 2 pods so landing pads burst smoothly without infinite backlog
                float cap = maxCapPerItem * 2f;
                if(cur < cap){
                    liveImportProgress.put(r.itemName, Math.min(cap, cur + r.ratePerSec * dtSec));
                }
            }
        }
    }

    /**
     * Checks whether a landing pad can claim a full pod of `amount` items for `dest`:
     * prioritizes actual launched payloads in transitBuffers, then falls back to sustained route progress.
     */
    public static boolean tryConsumeIncomingPod(@Nullable Sector dest, @Nullable Item item, int amount){
        if(dest == null || item == null || amount <= 0) return false;
        String dk = sectorKey(dest);

        // 1. Prefer real launched payloads in transit buffer
        ObjectIntMap<String> buf = transitBuffers.get(dk);
        if(buf != null){
            int avail = buf.get(item.name, 0);
            if(avail >= amount){
                int left = avail - amount;
                if(left <= 0){
                    buf.remove(item.name, 0);
                    if(buf.size == 0) transitBuffers.remove(dk);
                }else{
                    buf.put(item.name, left);
                }
                markDirty();
                return true;
            }
        }

        // 2. Otherwise consume from sustained cross-planet route accumulator
        float acc = liveImportProgress.get(item.name, 0f);
        if(acc >= amount){
            liveImportProgress.put(item.name, acc - amount);
            return true;
        }

        // 3. Partial transit + partial accumulator combination
        int bufAmt = buf != null ? buf.get(item.name, 0) : 0;
        if(bufAmt > 0 && bufAmt + acc >= amount){
            float needFromAcc = amount - bufAmt;
            buf.remove(item.name, 0);
            if(buf.size == 0) transitBuffers.remove(dk);
            liveImportProgress.put(item.name, Math.max(0f, acc - needFromAcc));
            markDirty();
            return true;
        }

        return false;
    }

    /** Returns fractional fill [0, 1] toward the next incoming pod for HUD progress bars. */
    public static float getNextPodProgress(@Nullable Sector dest, @Nullable Item item, int podSize){
        if(dest == null || item == null || podSize <= 0) return 0f;
        int buf = getTransitAmount(dest, item);
        float acc = liveImportProgress.get(item.name, 0f);
        return Math.min(1f, (buf + acc) / (float)podSize);
    }

    private static void markDirty(){
        dirty = true;
        saveCooldown = 30f; // debounce ~0.5s
    }

    public static void flushIfDirty(){
        if(dirty){
            save();
        }
    }

    public static void save(){
        dirty = false;
        if(Core.settings == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append("V1\n");
        for(RouteEntry r : routes.values()){
            if(r.ratePerSec <= 0f) continue;
            sb.append("R|")
              .append(r.padKey).append('|')
              .append(r.sourceKey).append('|')
              .append(r.destKey).append('|')
              .append(r.itemName).append('|')
              .append(r.ratePerSec).append('\n');
        }
        for(ObjectMap.Entry<String, ObjectIntMap<String>> entry : transitBuffers.entries()){
            for(ObjectIntMap.Entry<String> ie : entry.value.entries()){
                if(ie.value <= 0) continue;
                sb.append("T|")
                  .append(entry.key).append('|')
                  .append(ie.key).append('|')
                  .append(ie.value).append('\n');
            }
        }
        Core.settings.put(SETTINGS_KEY, sb.toString());
    }

    public static void load(){
        routes.clear();
        transitBuffers.clear();
        liveImportProgress.clear();
        if(Core.settings == null) return;
        String raw = Core.settings.getString(SETTINGS_KEY, "");
        if(raw == null || raw.isEmpty()) return;

        String[] lines = raw.split("\n");
        for(String line : lines){
            if(line.isEmpty() || line.equals("V1")) continue;
            String[] parts = line.split("\\|");
            try{
                if(parts[0].equals("R") && parts.length >= 6){
                    float rate = Float.parseFloat(parts[5]);
                    if(rate > 0f){
                        routes.put(parts[1], new RouteEntry(parts[1], parts[2], parts[3], parts[4], rate));
                    }
                }else if(parts[0].equals("T") && parts.length >= 4){
                    int amt = Integer.parseInt(parts[3]);
                    if(amt > 0){
                        ObjectIntMap<String> buf = transitBuffers.get(parts[1], ObjectIntMap::new);
                        buf.put(parts[2], Math.min(MAX_TRANSIT_PER_ITEM, amt));
                    }
                }
            }catch(Throwable ignored){
                // Ignore malformed lines gracefully
            }
        }
    }
}
