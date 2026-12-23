package galaxy.spacecraft.blocks;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import arc.util.serialization.*;
import galaxy.spacecraft.entities.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.physics.*;
import galaxy.spacecraft.system.*;
import galaxy.spacecraft.ui.*;
import galaxy.world.systems.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.storage.*;

import java.io.*;

/**
 * 5x5 Rocket Launch Pad & Interplanetary Shuttle Port.
 *
 * <ul>
 *   <li>Ships assembled at a Spacecraft Dockyard mount upright onto this pad in full top-down
 *       vertical view, igniting directly from the pad with zero abrupt sprite swap.</li>
 *   <li>Accepts outbound cargo via conveyors (stored in {@code outboundBuffer}) and liquid
 *       propellants via conduits (stored in {@code liquids}), automatically loading and refueling
 *       any spacecraft parked on the pad.</li>
 *   <li>Uses {@code items} strictly as the inbound unloading buffer so delivered interplanetary
 *       cargo dumps cleanly onto adjacent conveyors/unloaders without ever looping back onboard.</li>
 *   <li>Supports optional autonomous round-trip shuttle routes between two pads on different
 *       planets while preserving 100% manual DIY launch, boarding, and ground unloading workflows.</li>
 * </ul>
 */
public class SpacecraftLaunchPadBlock extends Block{
    public static final int OUTBOUND_TOTAL_CAP = 2000;
    public static final int OUTBOUND_PER_ITEM_CAP = 1000;
    public static final int INBOUND_CORE_OVERFLOW_THRESHOLD = 1600;

    public SpacecraftLaunchPadBlock(String name){
        super(name);
        size = 5;
        solid = true;
        update = true;
        configurable = true;
        destructible = true;
        rebuildable = true;
        hasItems = true;
        acceptsItems = true;
        itemCapacity = 2000;
        hasLiquids = true;
        outputsLiquid = false;
        liquidCapacity = 2400f;
    }

    public class LaunchPadBuild extends Building{
        public @Nullable SpacecraftBlueprint loadedShip = null;
        public String loadedShipName = "";
        public float mountAnim = 1f;
        public transient boolean assemblyAnimating = false;
        private transient boolean launchingNow = false;
        private final Interval steamInterval = new Interval();
        private final Interval syncInterval = new Interval();
        private final Interval transferInterval = new Interval();

        /** Human-readable port label shown in cross-planet shuttle route selectors. */
        public String stationName = "";
        /** Optional autonomous shuttle route attached to the currently parked spacecraft. */
        public @Nullable SpacecraftShuttleRoute shuttleRoute = null;
        /** Outbound cargo buffered from external conveyors (isolated from inbound {@code items}). */
        public final ObjectIntMap<Item> outboundBuffer = new ObjectIntMap<>();
        /** Seconds the currently parked shuttle has dwelled on this pad. */
        public float shuttleDwellSec = 0f;

        /** Real-time conveyor/conduit feed rate sampling (for honest off-planet simulation). */
        private transient final ObjectIntMap<String> sampleItems = new ObjectIntMap<>();
        private transient float sampleFuel = 0f;
        private transient float sampleTimerSec = 0f;
        private transient final ObjectFloatMap<String> measuredItemRate = new ObjectFloatMap<>();
        private transient float measuredFuelRate = 0f;
        private transient boolean initialRegistrySyncDone = false;

        public String getPadKey(){
            if(Vars.state == null || !Vars.state.isCampaign()) return "";
            Sector sec = Vars.state.getSector();
            if(sec == null || sec.planet == null) return "";
            return sec.planet.name + ":" + sec.id + ":" + pos();
        }

        public String displayStationName(){
            if(stationName != null && !stationName.trim().isEmpty()) return stationName.trim();
            if(Vars.state != null && Vars.state.isCampaign() && Vars.state.getSector() != null){
                return Vars.state.getSector().name() + " (" + tileX() + "," + tileY() + ")";
            }
            return "Pad (" + tileX() + "," + tileY() + ")";
        }

        public boolean hasLoadedShip(){
            return loadedShip != null && !loadedShip.tiles.isEmpty();
        }

        public boolean hasActiveShuttle(){
            return hasLoadedShip() && shuttleRoute != null && shuttleRoute.enabled && shuttleRoute.isValidBinding();
        }

        public int totalOutboundBuffered(){
            int sum = 0;
            for(ObjectIntMap.Entry<Item> e : outboundBuffer.entries()){
                if(e.value > 0) sum += e.value;
            }
            return sum;
        }

        public float rocketDrawSize(){
            return SpacecraftTransitEffect.verticalRocketDrawSize(loadedShip);
        }

        public void mountShip(SpacecraftBlueprint bp, String shipName){
            mountShip(bp, shipName, null);
        }

        public void mountShip(SpacecraftBlueprint bp, String shipName, @Nullable SpacecraftShuttleRoute route){
            if(bp == null || bp.tiles.isEmpty()) return;
            loadedShip = bp.copy();
            loadedShipName = shipName != null ? shipName : "";
            shuttleRoute = route != null ? route.copy() : null;
            shuttleDwellSec = 0f;
            mountAnim = Vars.headless ? 1f : 0f;
            assemblyAnimating = false;
            launchingNow = false;
            if(SpacecraftFleetSystem.isCampaignActive()){
                SpacecraftFleetSystem.syncLivePadToRegistry(this, true);
            }
        }

        public void beginAssemblyAnimation(){
            assemblyAnimating = true;
            mountAnim = 0f;
        }

        public void clearShip(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            loadedShip = null;
            loadedShipName = "";
            shuttleRoute = null;
            shuttleDwellSec = 0f;
            mountAnim = 0f;
            assemblyAnimating = false;
            if(SpacecraftFleetSystem.isCampaignActive()){
                SpacecraftFleetSystem.syncLivePadToRegistry(this, false);
            }
        }

        public void clearShipForLaunch(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            launchingNow = true;
            clearShip();
            launchingNow = false;
        }

        /** Moves all outbound buffered items into the player's core so nothing is wasted when reconfiguring. */
        public int reclaimOutboundToCore(){
            if(team == null || team.core() == null || outboundBuffer.size == 0) return 0;
            CoreBlock.CoreBuild core = team.core();
            int moved = 0;
            for(ObjectIntMap.Entry<Item> e : outboundBuffer.entries()){
                if(e.key != null && e.value > 0){
                    core.items.add(e.key, e.value);
                    moved += e.value;
                }
            }
            outboundBuffer.clear();
            if(SpacecraftFleetSystem.isCampaignActive()){
                SpacecraftFleetSystem.syncLivePadToRegistry(this, false);
            }
            return moved;
        }

        /** Deposits inbound cargo delivered by a landing shuttle into this pad's unloading module. */
        public void receiveDeliveredCargo(ObjectIntMap<String> delivered, boolean coreFallback){
            if(delivered == null || delivered.size == 0 || Vars.content == null) return;
            CoreBlock.CoreBuild core = coreFallback && team != null ? team.core() : null;
            for(ObjectIntMap.Entry<String> e : delivered.entries()){
                Item item = Vars.content.item(e.key);
                int amt = e.value;
                if(item == null || amt <= 0) continue;
                int room = Math.max(0, itemCapacity - items.get(item));
                int toPad = Math.min(room, amt);
                if(toPad > 0) items.add(item, toPad);
                int overflow = amt - toPad;
                if(overflow > 0 && core != null){
                    core.items.add(item, overflow);
                }
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            if(item == null || source == this) return false;
            if(totalOutboundBuffered() >= OUTBOUND_TOTAL_CAP) return false;
            if(outboundBuffer.get(item, 0) >= OUTBOUND_PER_ITEM_CAP) return false;

            // Enforce active shuttle leg whitelist if configured (prevents unwanted items & inbound loops)
            if(shuttleRoute != null && shuttleRoute.enabled){
                String myKey = getPadKey();
                Seq<String> filter = shuttleRoute.filterForPad(myKey);
                if(filter != null && !filter.isEmpty()){
                    return filter.contains(item.name);
                }
            }
            // Also check persisted station route filter if a shuttle is currently in transit back to this pad
            String myKey = getPadKey();
            if(!myKey.isEmpty()){
                Seq<String> expectedFilter = SpacecraftFleetSystem.findExpectedOutboundFilterForPad(myKey);
                if(expectedFilter != null && !expectedFilter.isEmpty()){
                    return expectedFilter.contains(item.name);
                }
            }
            // Default anti-loop guard: do not re-accept an item type currently sitting in inbound unloading output
            return items == null || !items.has(item);
        }

        @Override
        public void handleItem(Building source, Item item){
            if(item == null) return;
            outboundBuffer.put(item, outboundBuffer.get(item, 0) + 1);
            sampleItems.put(item.name, sampleItems.get(item.name, 0) + 1);
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            if(liquid == null || !OrbitalMechanics.isSupportedPropellant(liquid)) return false;
            Liquid cur = liquids.current();
            if(cur != null && cur != liquid && liquids.get(cur) > 1f) return false;
            return liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void handleLiquid(Building source, Liquid liquid, float amount){
            if(liquid == null || amount <= 0f) return;
            super.handleLiquid(source, liquid, amount);
            sampleFuel += amount;
        }

        @Override
        public void updateTile(){
            // 1. Sync with global registry on first tick (picks up background arrivals / departures)
            if(SpacecraftFleetSystem.isCampaignActive()){
                if(!initialRegistrySyncDone){
                    initialRegistrySyncDone = true;
                    SpacecraftFleetSystem.pullRegistryIntoLivePad(this);
                }
            }

            // 2. Continuously unload inbound delivered items onto adjacent conveyors / storage
            if(items != null && items.any()){
                for(int i = 0; i < 4; i++){
                    if(!dump()) break;
                }
                boolean fallbackCore = shuttleRoute == null || shuttleRoute.unloadToCoreFallback;
                if(fallbackCore && items.total() > INBOUND_CORE_OVERFLOW_THRESHOLD && team != null && team.core() != null){
                    CoreBlock.CoreBuild core = team.core();
                    items.each((item, amt) -> {
                        int excess = amt - 300;
                        int coreRoom = Math.max(0, core.storageCapacity - core.items.get(item));
                        int move = Math.min(excess, coreRoom);
                        if(move > 0){
                            items.remove(item, move);
                            core.items.add(item, move);
                        }
                    });
                }
            }

            // 3. Measure real belt & conduit feed rates every 2 seconds for off-planet simulation
            sampleTimerSec += Time.delta / 60f;
            if(sampleTimerSec >= 2f){
                float inv = 1f / sampleTimerSec;
                int bufferedTotal = totalOutboundBuffered();
                boolean totalFull = bufferedTotal >= OUTBOUND_TOTAL_CAP - 10;

                // Update existing rates safely (ObjectFloatMap.Entry is a read-only snapshot, never mutate e.value!)
                Seq<String> rateKeys = new Seq<>();
                for(ObjectFloatMap.Entry<String> e : measuredItemRate.entries()){
                    rateKeys.add(e.key);
                }
                for(String k : rateKeys){
                    float prev = measuredItemRate.get(k, 0f);
                    int sampled = sampleItems.get(k, 0);
                    Item it = Vars.content != null ? Vars.content.item(k) : null;
                    boolean itemFull = totalFull || (it != null && outboundBuffer.get(it, 0) >= OUTBOUND_PER_ITEM_CAP - 10);
                    if(sampled <= 0 && itemFull){
                        // Preserve last measured belt rate while buffer is backed up full
                        continue;
                    }
                    float inst = sampled * inv;
                    float next = prev * 0.65f + inst * 0.35f;
                    if(next < 0.02f){
                        measuredItemRate.remove(k, 0f);
                    }else{
                        measuredItemRate.put(k, next);
                    }
                }
                for(ObjectIntMap.Entry<String> e : sampleItems.entries()){
                    if(e.value > 0 && !measuredItemRate.containsKey(e.key)){
                        measuredItemRate.put(e.key, (e.value * inv) * 0.5f);
                    }
                }

                boolean fuelFull = liquids != null && liquids.currentAmount() >= liquidCapacity - 5f;
                if(sampleFuel > 0.001f || !fuelFull){
                    measuredFuelRate = measuredFuelRate * 0.65f + (sampleFuel * inv) * 0.35f;
                    if(measuredFuelRate < 0.05f) measuredFuelRate = 0f;
                }

                sampleItems.clear();
                sampleFuel = 0f;
                sampleTimerSec = 0f;

                if(SpacecraftFleetSystem.isCampaignActive()){
                    SpacecraftFleetSystem.syncLivePadToRegistry(this, false);
                }
            }

            // 4. Mounted spacecraft animations, automatic loading/refueling & autonomous shuttle dispatch
            if(!hasLoadedShip() || assemblyAnimating) return;

            if(mountAnim < 1f){
                mountAnim = Mathf.approachDelta(mountAnim, 1f, 0.04f);
            }else if(!Vars.headless && steamInterval.get(72f)){
                float ang = Mathf.random(360f);
                float r = rocketDrawSize() * 0.24f;
                Fx.smoke.at(x + Angles.trnsx(ang, r), y + Angles.trnsy(ang, r));
            }

            // Transfer buffered cargo & liquid propellant into the parked DIY spacecraft
            boolean changedShip = false;
            if(transferInterval.get(10f) && outboundBuffer.size > 0){
                int budget = 40;
                String myKey = getPadKey();
                Seq<String> filter = (shuttleRoute != null && shuttleRoute.enabled)
                    ? shuttleRoute.filterForPad(myKey) : null;
                Seq<Item> keys = new Seq<>();
                for(ObjectIntMap.Entry<Item> e : outboundBuffer.entries()){
                    if(e.key != null && e.value > 0) keys.add(e.key);
                }
                for(Item item : keys){
                    if(budget <= 0) break;
                    int avail = outboundBuffer.get(item, 0);
                    if(avail <= 0) continue;
                    if(filter != null && !filter.isEmpty() && !filter.contains(item.name)) continue;
                    int want = Math.min(budget, avail);
                    int loaded = loadedShip.loadCargoItem(item.name, want);
                    if(loaded > 0){
                        int left = avail - loaded;
                        if(left <= 0){
                            outboundBuffer.remove(item, 0);
                        }else{
                            outboundBuffer.put(item, left);
                        }
                        budget -= loaded;
                        changedShip = true;
                    }
                }
            }

            if(liquids != null && liquids.currentAmount() > 0.05f){
                Liquid liq = liquids.current();
                if(OrbitalMechanics.isSupportedPropellant(liq)){
                    float avail = liquids.get(liq);
                    float offer = Math.min(avail, 14f * edelta());
                    float added = loadedShip.refuelPropellant(liq.name, offer, avail);
                    if(added > 0.001f){
                        liquids.remove(liq, added);
                        changedShip = true;
                    }
                }
            }

            if(changedShip){
                Planet p = PlanetaryEnvironment.getActivePlanet();
                OrbitalMechanics.computeBlueprintKinematics(loadedShip, p != null ? p : Planets.serpulo);
            }

            // Autonomous shuttle launch check
            if(hasActiveShuttle() && mountAnim >= 0.99f && SpacecraftFleetSystem.isCampaignActive()){
                shuttleDwellSec += Time.delta / 60f;
                if(syncInterval.get(60f)){
                    SpacecraftFleetSystem.tryAutoLaunchFromLivePad(this);
                }
            }
        }

        public ObjectFloatMap<String> getMeasuredItemRates(){
            return measuredItemRate;
        }

        public float getMeasuredFuelRate(){
            return measuredFuelRate;
        }

        public void applyExternalSyncFromRecord(PadStationRecord rec){
            if(rec == null) return;
            if(rec.stationName != null && !rec.stationName.isEmpty() && (stationName == null || stationName.isEmpty())){
                stationName = rec.stationName;
            }
            if(rec.inboundItems.size > 0){
                boolean coreFb = rec.dockedRoute == null || rec.dockedRoute.unloadToCoreFallback;
                receiveDeliveredCargo(rec.inboundItems, coreFb);
                rec.inboundItems.clear();
            }
            if(rec.pendingWorldSync){
                rec.pendingWorldSync = false;
                // Sync outbound buffer & fuel mutated while this sector was unloaded
                outboundBuffer.clear();
                if(Vars.content != null){
                    for(ObjectIntMap.Entry<String> e : rec.outboundItems.entries()){
                        Item it = Vars.content.item(e.key);
                        if(it != null && e.value > 0) outboundBuffer.put(it, e.value);
                    }
                    if(liquids != null && rec.outboundFuelLiquid != null && !rec.outboundFuelLiquid.isEmpty()){
                        Liquid fl = Vars.content.liquid(rec.outboundFuelLiquid);
                        if(fl != null){
                            liquids.clear();
                            liquids.add(fl, Math.min(liquidCapacity, rec.outboundFuelAmount));
                        }
                    }
                }
                if(rec.hasDockedShuttle()){
                    loadedShip = rec.dockedShip.copy();
                    loadedShipName = rec.dockedShipName != null ? rec.dockedShipName : "";
                    shuttleRoute = rec.dockedRoute != null ? rec.dockedRoute.copy() : null;
                    shuttleDwellSec = rec.dockedWaitSec;
                    mountAnim = 1f;
                    assemblyAnimating = false;
                }else{
                    // Ship departed autonomously while player was away
                    SpacecraftAssemblyEffect.cancelForPad(this);
                    loadedShip = null;
                    loadedShipName = "";
                    shuttleRoute = null;
                    shuttleDwellSec = 0f;
                    mountAnim = 0f;
                    assemblyAnimating = false;
                }
            }
        }

        @Override
        public void draw(){
            super.draw();
            boolean shuttleOn = hasActiveShuttle();

            if(!hasLoadedShip()){
                // Subtle dim standby lights on empty pads registered as shuttle ports
                return;
            }

            TextureRegion rocket = SpacecraftTransitEffect.resolveVerticalRocketRegion(loadedShip);
            float ease = Interp.pow2Out.apply(Mathf.clamp(mountAnim, 0.25f, 1f));
            float drawSz = rocketDrawSize() * ease;
            float zPrev = Draw.z();

            // 4 pulsing corner standby beacon lights (sky blue when autonomous shuttle active)
            float pulse = 0.55f + 0.45f * Mathf.absin(Time.time, 9f, 1f);
            float off = size * Vars.tilesize * 0.415f;
            Draw.z(Layer.blockOver - 0.15f);
            Color lightCol = shuttleOn ? Color.sky : (!assemblyAnimating && mountAnim >= 0.99f ? Pal.heal : Pal.accent);
            Draw.color(lightCol, 0.85f * pulse);
            Fill.circle(x + off, y + off, 1.25f);
            Fill.circle(x - off, y + off, 1.25f);
            Fill.circle(x + off, y - off, 1.25f);
            Fill.circle(x - off, y - off, 1.25f);

            if(!assemblyAnimating && rocket != null && rocket.found()){
                Draw.z(Layer.blockOver - 0.1f);
                Draw.color(0f, 0f, 0f, 0.28f * ease);
                Draw.rect(rocket, x - 1.5f, y - 1.5f, drawSz, drawSz, 0f);

                Draw.z(Layer.blockOver);
                Draw.color(1f, 1f, 1f, Math.min(1f, 0.45f + 0.55f * ease));
                Draw.rect(rocket, x, y, drawSz, drawSz, 0f);
            }

            Draw.color();
            Draw.z(zPrev);
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            if(hasLoadedShip()){
                Drawf.dashCircle(x, y, size * Vars.tilesize * 0.65f, hasActiveShuttle() ? Color.sky : Pal.heal);
            }else if(team != null && team.data() != null){
                SpacecraftDockyardBlock.DockyardBuild nearest = null;
                float bestDst2 = Float.MAX_VALUE;
                for(Building b : team.data().buildings){
                    if(b instanceof SpacecraftDockyardBlock.DockyardBuild db && db.isValid()){
                        float d2 = Mathf.dst2(x, y, db.x, db.y);
                        if(d2 < bestDst2){
                            bestDst2 = d2;
                            nearest = db;
                        }
                    }
                }
                if(nearest != null){
                    Drawf.dashLine(Pal.accent, x, y, nearest.x, nearest.y);
                }
            }
        }

        @Override
        public boolean configTapped(){
            if(!Vars.headless){
                SpacecraftLaunchPadDialog.show(this);
            }
            return false;
        }

        @Override
        public void onRemoved(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            String padKey = getPadKey();
            if(!launchingNow && Vars.state != null && Vars.state.isPlaying()
                && (Vars.world == null || !Vars.world.isGenerating())){
                reclaimOutboundToCore();
                if(hasLoadedShip()){
                    SpacecraftBlueprint bp = loadedShip;
                    clearShip();
                    Point2 spot = SpacecraftFleetSystem.findClearLandingOrigin(bp, tileX(), tileY());
                    if(spot != null){
                        SpacecraftFleetSystem.placeShipModulesOnWorld(bp, spot.x, spot.y, team);
                    }
                }
                if(!padKey.isEmpty()){
                    SpacecraftFleetSystem.unregisterPadStation(padKey);
                }
            }
            super.onRemoved();
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            boolean has = hasLoadedShip();
            write.bool(has);
            if(has){
                write.str(loadedShipName != null ? loadedShipName : "");
                StringWriter sw = new StringWriter();
                Json json = new Json();
                json.setWriter(new JsonWriter(sw));
                loadedShip.writeJson(json);
                write.str(sw.toString());
            }
            // Revision 1: station name, shuttle route & outbound buffer
            write.str(stationName != null ? stationName : "");
            boolean hasRoute = shuttleRoute != null;
            write.bool(hasRoute);
            if(hasRoute){
                StringWriter rsw = new StringWriter();
                Json rj = new Json();
                rj.setWriter(new JsonWriter(rsw));
                shuttleRoute.writeJson(rj, null);
                write.str(rsw.toString());
            }
            write.f(shuttleDwellSec);
            write.i(outboundBuffer.size);
            for(ObjectIntMap.Entry<Item> e : outboundBuffer.entries()){
                write.str(e.key != null ? e.key.name : "");
                write.i(e.value);
            }
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            boolean has = read.bool();
            if(has){
                loadedShipName = read.str();
                String bpJson = read.str();
                try{
                    JsonValue root = new JsonReader().parse(bpJson);
                    loadedShip = SpacecraftBlueprint.readJson(root);
                    mountAnim = 1f;
                }catch(Throwable t){
                    Log.err("Failed to restore mounted spacecraft on Rocket Launch Pad", t);
                    clearShip();
                }
            }else{
                loadedShip = null;
                loadedShipName = "";
                mountAnim = 0f;
            }
            outboundBuffer.clear();
            shuttleRoute = null;
            shuttleDwellSec = 0f;
            stationName = "";
            if(revision >= 1){
                stationName = read.str();
                if(read.bool()){
                    String rJson = read.str();
                    try{
                        shuttleRoute = SpacecraftShuttleRoute.readJson(new JsonReader().parse(rJson));
                    }catch(Throwable t){
                        Log.err("Failed to restore shuttle route on Rocket Launch Pad", t);
                    }
                }
                shuttleDwellSec = Math.max(0f, read.f());
                int obCount = read.i();
                for(int i = 0; i < obCount; i++){
                    String itemName = read.str();
                    int amt = read.i();
                    Item it = Vars.content != null ? Vars.content.item(itemName) : null;
                    if(it != null && amt > 0){
                        outboundBuffer.put(it, amt);
                    }
                }
            }
        }
    }
}
