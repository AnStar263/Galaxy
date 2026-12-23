package galaxy.spacecraft.model;

import arc.struct.*;
import arc.util.*;
import arc.util.serialization.*;

/**
 * Persistent global registry entry for a player-built 5x5 Rocket Launch Pad.
 * Bridges loaded on-map pads with unloaded remote-planet pads so autonomous DIY shuttles
 * can load measured belt supplies, refuel from piped propellants, launch, and unload cleanly
 * even while the player is fighting on another planet.
 */
public class PadStationRecord{
    public String padKey = "";
    public String planetName = "";
    public String sectorKey = "";
    public int tilePos = 0;
    public String stationName = "";

    /** True while a spacecraft (manual or shuttle) currently occupies this pad. */
    public boolean occupied = false;
    /** Optional inbound flight reserving this pad as its automated landing target. */
    public String reservedByShipId = "";

    /** Outbound items buffered on this pad waiting to be loaded into a docked spacecraft. */
    public final ObjectIntMap<String> outboundItems = new ObjectIntMap<>();
    /** Inbound items delivered by visiting shuttles waiting to be dumped onto belts / core. */
    public final ObjectIntMap<String> inboundItems = new ObjectIntMap<>();
    /** Propellant buffered on this pad for refueling docked spacecraft. */
    public String outboundFuelLiquid = "";
    public float outboundFuelAmount = 0f;

    /** Measured real conveyor/conduit feed rates sampled while the sector is loaded (never spawns free resources if 0). */
    public final ObjectFloatMap<String> itemRatePerSec = new ObjectFloatMap<>();
    public float fuelRatePerSec = 0f;
    public transient final ObjectFloatMap<String> bgItemCarry = new ObjectFloatMap<>();

    /** Off-planet docked shuttle state (synced into the real LaunchPadBuild as soon as the player visits this sector). */
    public @Nullable SpacecraftBlueprint dockedShip = null;
    public String dockedShipName = "";
    public @Nullable SpacecraftShuttleRoute dockedRoute = null;
    public float dockedWaitSec = 0f;
    /** True when the remote record modified the docked ship while this sector was unloaded and must overwrite the tile on next visit. */
    public boolean pendingWorldSync = false;

    public boolean hasDockedShuttle(){
        return dockedShip != null && !dockedShip.tiles.isEmpty();
    }

    public int totalOutboundItems(){
        int sum = 0;
        for(ObjectIntMap.Entry<String> e : outboundItems.entries()){
            if(e.value > 0) sum += e.value;
        }
        return sum;
    }

    public int totalInboundItems(){
        int sum = 0;
        for(ObjectIntMap.Entry<String> e : inboundItems.entries()){
            if(e.value > 0) sum += e.value;
        }
        return sum;
    }

    public boolean isAvailableForArrival(String shipId){
        if(occupied || hasDockedShuttle()) return false;
        return reservedByShipId == null || reservedByShipId.isEmpty() || reservedByShipId.equals(shipId);
    }

    public void writeJson(Json json){
        json.writeObjectStart();
        json.writeValue("pk", padKey);
        json.writeValue("pl", planetName);
        json.writeValue("sk", sectorKey);
        json.writeValue("tp", tilePos);
        json.writeValue("sn", stationName);
        json.writeValue("occ", occupied);
        json.writeValue("res", reservedByShipId != null ? reservedByShipId : "");
        json.writeValue("ofl", outboundFuelLiquid != null ? outboundFuelLiquid : "");
        json.writeValue("ofa", outboundFuelAmount);
        json.writeValue("fr", fuelRatePerSec);
        json.writeValue("dw", dockedWaitSec);
        json.writeValue("pws", pendingWorldSync);

        if(outboundItems.size > 0){
            json.writeObjectStart("oi");
            for(ObjectIntMap.Entry<String> e : outboundItems.entries()){
                if(e.value > 0) json.writeValue(e.key, e.value);
            }
            json.writeObjectEnd();
        }
        if(inboundItems.size > 0){
            json.writeObjectStart("ii");
            for(ObjectIntMap.Entry<String> e : inboundItems.entries()){
                if(e.value > 0) json.writeValue(e.key, e.value);
            }
            json.writeObjectEnd();
        }
        if(itemRatePerSec.size > 0){
            json.writeObjectStart("ir");
            for(ObjectFloatMap.Entry<String> e : itemRatePerSec.entries()){
                if(e.value > 0.0001f) json.writeValue(e.key, e.value);
            }
            json.writeObjectEnd();
        }
        if(hasDockedShuttle()){
            json.writeValue("dsn", dockedShipName != null ? dockedShipName : "");
            dockedShip.writeJson(json, "ds");
        }
        if(dockedRoute != null){
            dockedRoute.writeJson(json, "dr");
        }
        json.writeObjectEnd();
    }

    public static PadStationRecord readJson(JsonValue val){
        PadStationRecord r = new PadStationRecord();
        if(val == null) return r;
        r.padKey = val.getString("pk", "");
        r.planetName = val.getString("pl", "");
        r.sectorKey = val.getString("sk", "");
        r.tilePos = val.getInt("tp", 0);
        r.stationName = val.getString("sn", "");
        r.occupied = val.getBoolean("occ", false);
        r.reservedByShipId = val.getString("res", "");
        r.outboundFuelLiquid = val.getString("ofl", "");
        r.outboundFuelAmount = Math.max(0f, val.getFloat("ofa", 0f));
        r.fuelRatePerSec = Math.max(0f, val.getFloat("fr", 0f));
        r.dockedWaitSec = Math.max(0f, val.getFloat("dw", 0f));
        r.pendingWorldSync = val.getBoolean("pws", false);

        JsonValue oi = val.get("oi");
        if(oi != null){
            for(JsonValue c = oi.child; c != null; c = c.next){
                int amt = c.asInt();
                if(amt > 0) r.outboundItems.put(c.name, amt);
            }
        }
        JsonValue ii = val.get("ii");
        if(ii != null){
            for(JsonValue c = ii.child; c != null; c = c.next){
                int amt = c.asInt();
                if(amt > 0) r.inboundItems.put(c.name, amt);
            }
        }
        JsonValue ir = val.get("ir");
        if(ir != null){
            for(JsonValue c = ir.child; c != null; c = c.next){
                float rate = c.asFloat();
                if(rate > 0.0001f) r.itemRatePerSec.put(c.name, rate);
            }
        }
        JsonValue ds = val.get("ds");
        if(ds != null){
            r.dockedShip = SpacecraftBlueprint.readJson(ds);
            r.dockedShipName = val.getString("dsn", "");
        }
        JsonValue dr = val.get("dr");
        if(dr != null){
            r.dockedRoute = SpacecraftShuttleRoute.readJson(dr);
        }
        return r;
    }
}
