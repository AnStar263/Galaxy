package galaxy.spacecraft.model;

import arc.struct.*;
import arc.util.serialization.*;

/**
 * Automated interplanetary shuttle schedule bound to a DIY spacecraft.
 * Links two 5x5 Rocket Launch Pads across different planets (Home Pad A <-> Target Pad B),
 * performing real propellant refueling, filtered cargo loading/unloading, safe delta-v checks,
 * and full transit + ambush simulation on every autonomous leg.
 */
public class SpacecraftShuttleRoute{
    public boolean enabled = false;
    public String homePadKey = "";
    public String targetPadKey = "";
    /** True = next/current leg flies Home -> Target; false = Target -> Home. */
    public boolean headingToTarget = true;

    /** Item internal names loaded when departing Home -> Target (empty = accept any outbound item). */
    public final Seq<String> outboundFilter = new Seq<>();
    /** Item internal names loaded when departing Target -> Home (empty = accept any outbound item). */
    public final Seq<String> returnFilter = new Seq<>();

    /** Minimum cargo hold fill ratio [0..1] required before auto-launch (unless maxWaitSec expires with >=1 item). */
    public float minCargoFraction = 0.5f;
    /** Max dwell seconds before launching partially loaded (0 = wait strictly for minCargoFraction). */
    public float maxWaitSec = 180f;
    /** When true, unloaded cargo overflows (or background deliveries) go cleanly into the sector core. */
    public boolean unloadToCoreFallback = true;

    public int completedTrips = 0;
    public int totalItemsDelivered = 0;

    public String currentOriginPadKey(){
        return headingToTarget ? homePadKey : targetPadKey;
    }

    public String currentDestPadKey(){
        return headingToTarget ? targetPadKey : homePadKey;
    }

    public Seq<String> currentLoadFilter(){
        return headingToTarget ? outboundFilter : returnFilter;
    }

    public Seq<String> filterForPad(String padKey){
        if(padKey != null && padKey.equals(targetPadKey)) return returnFilter;
        return outboundFilter;
    }

    public boolean allowsItemOnCurrentLeg(String itemName){
        return allowsItem(currentLoadFilter(), itemName);
    }

    public static boolean allowsItem(Seq<String> filter, String itemName){
        if(itemName == null || itemName.isEmpty()) return false;
        if(filter == null || filter.isEmpty()) return true;
        return filter.contains(itemName);
    }

    public boolean isValidBinding(){
        return homePadKey != null && !homePadKey.isEmpty()
            && targetPadKey != null && !targetPadKey.isEmpty()
            && !homePadKey.equals(targetPadKey);
    }

    public SpacecraftShuttleRoute copy(){
        SpacecraftShuttleRoute c = new SpacecraftShuttleRoute();
        c.enabled = enabled;
        c.homePadKey = homePadKey;
        c.targetPadKey = targetPadKey;
        c.headingToTarget = headingToTarget;
        c.outboundFilter.addAll(outboundFilter);
        c.returnFilter.addAll(returnFilter);
        c.minCargoFraction = minCargoFraction;
        c.maxWaitSec = maxWaitSec;
        c.unloadToCoreFallback = unloadToCoreFallback;
        c.completedTrips = completedTrips;
        c.totalItemsDelivered = totalItemsDelivered;
        return c;
    }

    public void writeJson(Json json, String fieldName){
        if(fieldName != null) json.writeObjectStart(fieldName);
        else json.writeObjectStart();
        json.writeValue("en", enabled);
        json.writeValue("hp", homePadKey != null ? homePadKey : "");
        json.writeValue("tp", targetPadKey != null ? targetPadKey : "");
        json.writeValue("ht", headingToTarget);
        json.writeValue("mcf", minCargoFraction);
        json.writeValue("mws", maxWaitSec);
        json.writeValue("ucf", unloadToCoreFallback);
        json.writeValue("ct", completedTrips);
        json.writeValue("tid", totalItemsDelivered);

        json.writeArrayStart("of");
        for(String s : outboundFilter) json.writeValue(s);
        json.writeArrayEnd();

        json.writeArrayStart("rf");
        for(String s : returnFilter) json.writeValue(s);
        json.writeArrayEnd();
        json.writeObjectEnd();
    }

    public static SpacecraftShuttleRoute readJson(JsonValue val){
        SpacecraftShuttleRoute r = new SpacecraftShuttleRoute();
        if(val == null) return r;
        r.enabled = val.getBoolean("en", false);
        r.homePadKey = val.getString("hp", "");
        r.targetPadKey = val.getString("tp", "");
        r.headingToTarget = val.getBoolean("ht", true);
        r.minCargoFraction = Math.max(0f, Math.min(1f, val.getFloat("mcf", 0.5f)));
        r.maxWaitSec = Math.max(0f, val.getFloat("mws", 180f));
        r.unloadToCoreFallback = val.getBoolean("ucf", true);
        r.completedTrips = Math.max(0, val.getInt("ct", 0));
        r.totalItemsDelivered = Math.max(0, val.getInt("tid", 0));

        JsonValue of = val.get("of");
        if(of != null){
            for(JsonValue c = of.child; c != null; c = c.next){
                String s = c.asString();
                if(s != null && !s.isEmpty() && !r.outboundFilter.contains(s)) r.outboundFilter.add(s);
            }
        }
        JsonValue rf = val.get("rf");
        if(rf != null){
            for(JsonValue c = rf.child; c != null; c = c.next){
                String s = c.asString();
                if(s != null && !s.isEmpty() && !r.returnFilter.contains(s)) r.returnFilter.add(s);
            }
        }
        return r;
    }
}
