package galaxy.spacecraft.model;

import arc.struct.*;
import arc.util.*;
import arc.util.serialization.*;

/**
 * Snapshot of a single tile/module inside a DIY spacecraft blueprint, including relative layout,
 * structural health fraction (for atmospheric reentry ablation), and cargo/fuel contents.
 */
public class SpacecraftTileData{
    public int dx, dy;
    public String blockName = "";
    public byte rotation;
    public float healthFrac = 1f;
    public final ObjectIntMap<String> items = new ObjectIntMap<>();
    public final ObjectFloatMap<String> liquids = new ObjectFloatMap<>();

    public SpacecraftTileData(){}

    public SpacecraftTileData(int dx, int dy, String blockName, byte rotation, float healthFrac){
        this.dx = dx;
        this.dy = dy;
        this.blockName = blockName != null ? blockName : "";
        this.rotation = rotation;
        this.healthFrac = Math.max(0f, Math.min(1f, healthFrac));
    }

    public int totalItems(){
        int sum = 0;
        for(ObjectIntMap.Entry<String> e : items.entries()){
            sum += Math.max(0, e.value);
        }
        return sum;
    }

    public float totalLiquids(){
        float sum = 0f;
        for(ObjectFloatMap.Entry<String> e : liquids.entries()){
            sum += Math.max(0f, e.value);
        }
        return sum;
    }

    public SpacecraftTileData copy(){
        SpacecraftTileData c = new SpacecraftTileData(dx, dy, blockName, rotation, healthFrac);
        for(ObjectIntMap.Entry<String> e : items.entries()){
            c.items.put(e.key, e.value);
        }
        for(ObjectFloatMap.Entry<String> e : liquids.entries()){
            c.liquids.put(e.key, e.value);
        }
        return c;
    }

    public void writeJson(Json json){
        json.writeObjectStart();
        json.writeValue("dx", dx);
        json.writeValue("dy", dy);
        json.writeValue("b", blockName);
        json.writeValue("r", (int)rotation);
        json.writeValue("hp", healthFrac);
        if(items.size > 0){
            json.writeObjectStart("it");
            for(ObjectIntMap.Entry<String> e : items.entries()){
                if(e.value > 0) json.writeValue(e.key, e.value);
            }
            json.writeObjectEnd();
        }
        if(liquids.size > 0){
            json.writeObjectStart("lq");
            for(ObjectFloatMap.Entry<String> e : liquids.entries()){
                if(e.value > 0.001f) json.writeValue(e.key, e.value);
            }
            json.writeObjectEnd();
        }
        json.writeObjectEnd();
    }

    public static SpacecraftTileData readJson(JsonValue val){
        SpacecraftTileData d = new SpacecraftTileData();
        if(val == null) return d;
        d.dx = val.getInt("dx", 0);
        d.dy = val.getInt("dy", 0);
        d.blockName = val.getString("b", "");
        d.rotation = (byte)val.getInt("r", 0);
        d.healthFrac = Math.max(0.05f, Math.min(1f, val.getFloat("hp", 1f)));
        JsonValue it = val.get("it");
        if(it != null){
            for(JsonValue c = it.child; c != null; c = c.next){
                int amt = c.asInt();
                if(amt > 0) d.items.put(c.name, amt);
            }
        }
        JsonValue lq = val.get("lq");
        if(lq != null){
            for(JsonValue c = lq.child; c != null; c = c.next){
                float amt = c.asFloat();
                if(amt > 0.001f) d.liquids.put(c.name, amt);
            }
        }
        return d;
    }
}
