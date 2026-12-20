package galaxy.graphics;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.util.*;
import galaxy.*;
import mindustry.*;
import mindustry.ctype.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;

/**
 * Packs Galaxy item/liquid UI icons into the UI atlas page (merged into the font page 0 texture
 * by {@link Fonts#mergeFontAtlas(TextureAtlas)}) and registers them as Unicode PUA font emojis
 * so vanilla landing banners ({@code CoreBlock}) and chat/text macros display Galaxy resources.
 */
public final class GalaxyContentEmojis{
    /** Guaranteed-free Unicode Private Use Area range (vanilla Iconc starts at 0xE800). */
    private static final int PUA_START = 0xE100;
    private static final int PUA_END = 0xE7FF;

    private GalaxyContentEmojis(){}

    /**
     * Copies a content's sprite onto {@link MultiPacker.PageType#ui} under Mindustry's native
     * {@code <type>-<name>-ui} naming convention during {@code UnlockableContent#createIcons}.
     */
    public static void packUiIcon(UnlockableContent content, MultiPacker packer){
        if(content == null || packer == null) return;
        String uiName = content.getContentType().name() + "-" + content.name + "-ui";
        if(packer.has(MultiPacker.PageType.ui, uiName)) return;

        PixmapRegion base = null;
        if(content.fullIcon instanceof TextureAtlas.AtlasRegion at && at.name != null){
            base = packer.getPacked(at.name);
        }
        if(base == null){
            base = packer.getPacked(content.name);
        }
        if(base == null){
            base = packer.getPacked(content.getContentType().name() + "-" + content.name);
        }
        if(base != null){
            packer.add(MultiPacker.PageType.ui, uiName, base);
        }
    }

    /**
     * Registers all Galaxy items and liquids whose {@code uiIcon} resides on the shared
     * {@link Fonts#def}/{@link Fonts#outline} page 0 texture. Headless-safe.
     */
    public static void register(){
        if(Vars.headless || Vars.content == null || Core.atlas == null || Fonts.def == null || Fonts.outline == null) return;
        if(Fonts.def.getRegion() == null || Fonts.outline.getRegion() == null) return;
        Texture fontTex = Fonts.def.getRegion().texture;
        if(fontTex == null || Fonts.outline.getRegion().texture != fontTex){
            Log.warn("[Galaxy] Skipping content emoji registration: def/outline font page textures differ.");
            return;
        }

        int[] nextCode = {PUA_START};
        int itemsReg = 0;
        int liquidsReg = 0;
        int[] skipped = {0};

        for(UnlockableContent item : Vars.content.items()){
            if(isGalaxyContent(item) && registerContent(item, fontTex, nextCode, skipped)){
                itemsReg++;
            }
        }
        for(UnlockableContent liquid : Vars.content.liquids()){
            if(isGalaxyContent(liquid) && registerContent(liquid, fontTex, nextCode, skipped)){
                liquidsReg++;
            }
        }

        Log.info("[Galaxy] Registered @ content emojis (@ items, @ liquids, @ skipped).", itemsReg + liquidsReg, itemsReg, liquidsReg, skipped[0]);
    }

    private static boolean isGalaxyContent(UnlockableContent c){
        return c != null && c.minfo.mod != null && GalaxyMod.MOD_NAME.equals(c.minfo.mod.name);
    }

    private static boolean registerContent(UnlockableContent c, Texture fontTex, int[] nextCode, int[] skipped){
        if(Fonts.hasUnicodeStr(c.name)) return false;

        TextureRegion region = c.uiIcon;
        if(region == null || !region.found() || region.texture != fontTex){
            TextureRegion explicit = Core.atlas.find(c.getContentType().name() + "-" + c.name + "-ui");
            if(explicit != null && explicit.found() && explicit.texture == fontTex){
                region = explicit;
            }
        }
        if(region == null || !region.found() || region.texture != fontTex){
            skipped[0]++;
            return false;
        }

        int ch = allocateFreeCodepoint(nextCode);
        if(ch < 0){
            Log.warn("[Galaxy] Exhausted free PUA emoji slots while registering @.", c.name);
            skipped[0]++;
            return false;
        }

        String regionName = region instanceof TextureAtlas.AtlasRegion ar && ar.name != null ? ar.name : c.name;
        Fonts.registerIcon(c.name, regionName, ch, region);
        return true;
    }

    private static int allocateFreeCodepoint(int[] nextCode){
        while(nextCode[0] <= PUA_END){
            int ch = nextCode[0]++;
            if(Fonts.unicodeToName(ch) == null
                && !Iconc.codeToName.containsKey(ch)
                && !hasGlyphSlot(Fonts.def.getData(), ch)
                && !hasGlyphSlot(Fonts.outline.getData(), ch)){
                return ch;
            }
        }
        return -1;
    }

    private static boolean hasGlyphSlot(Font.FontData data, int ch){
        if(data == null || data.glyphs == null) return false;
        int pageIdx = ch >>> 9;
        if(pageIdx < 0 || pageIdx >= data.glyphs.length) return false;
        Font.Glyph[] page = data.glyphs[pageIdx];
        return page != null && page[ch & 511] != null;
    }
}
