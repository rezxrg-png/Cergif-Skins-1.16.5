
package dev.cergif.skins;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TextureCatalog {
    private static final Map<String, List<TextureEntry>> GROUPS = new LinkedHashMap<String, List<TextureEntry>>();
    private static final List<String> GROUP_NAMES = new ArrayList<String>();
    private static boolean loaded;
    private static String error = "";

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try (InputStreamReader reader = new InputStreamReader(
                MinecraftClient.getInstance().getResourceManager()
                        .getResource(new Identifier("cergifskins", "texture_catalog.json")).getInputStream(),
                StandardCharsets.UTF_8)) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonArray()) throw new IllegalStateException("Ожидался список текстур");
            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonObject obj = element.getAsJsonObject();
                String group = str(obj, "group");
                String path = str(obj, "path");
                if (group.isEmpty() || path.isEmpty()) continue;
                int width = integer(obj, "width");
                int height = integer(obj, "height");
                List<TextureEntry> list = GROUPS.get(group);
                if (list == null) {
                    list = new ArrayList<TextureEntry>();
                    GROUPS.put(group, list);
                    GROUP_NAMES.add(group);
                }
                list.add(new TextureEntry(group, path, width, height));
            }
            if (GROUP_NAMES.isEmpty()) error = "В библиотеке нет текстур";
        } catch (Exception e) {
            error = e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage());
            GROUPS.clear();
            GROUP_NAMES.clear();
        }
    }

    private static String str(JsonObject obj, String key) {
        try { return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : ""; }
        catch (RuntimeException ignored) { return ""; }
    }
    private static int integer(JsonObject obj, String key) {
        try { return obj.has(key) ? obj.get(key).getAsInt() : 0; }
        catch (RuntimeException ignored) { return 0; }
    }

    public static List<String> groups() { load(); return Collections.unmodifiableList(GROUP_NAMES); }
    public static List<TextureEntry> entries(String group) {
        load();
        List<TextureEntry> result = GROUPS.get(group);
        return result == null ? Collections.<TextureEntry>emptyList() : result;
    }
    public static String error() { load(); return error; }

    public static String displayName(String group) {
        if ("entity/equipment/humanoid".equals(group)) return "Броня (верх)";
        if ("entity/equipment/humanoid_leggings".equals(group)) return "Броня (поножи)";
        if ("entity/trident".equals(group)) return "Трезубцы (модели)";
        if ("gui/hud".equals(group)) return "HUD";
        if ("gui/inv".equals(group)) return "Инвентарь";
        if ("gui/fire".equals(group)) return "Огонь";
        if ("gui/glint".equals(group)) return "Зачарование";
        if ("gui/sky".equals(group)) return "Небо (интерфейс)";
        if ("gui/grass".equals(group)) return "Трава";
        if ("gui/particle".equals(group)) return "Частицы";
        if ("gui/font".equals(group)) return "Шрифты";
        if ("item/sword".equals(group)) return "Мечи";
        if ("item/totem".equals(group)) return "Тотемы";
        if ("item/mace".equals(group)) return "Булавы";
        if ("item/pearl".equals(group)) return "Жемчуг";
        if ("item/big_pearl".equals(group)) return "Большой жемчуг";
        if ("item/egapple".equals(group)) return "Зачарованные яблоки";
        if ("item/gapple".equals(group)) return "Золотые яблоки";
        if ("item/carrot".equals(group)) return "Морковь";
        if ("item/trident".equals(group)) return "Трезубцы";
        if ("item/scrap".equals(group)) return "Незеритовый лом";
        if ("item/exp".equals(group)) return "Опыт";
        if ("item/chorus".equals(group)) return "Плод хоруса";
        if ("sky".equals(group)) return "Панорамы неба";
        return group;
    }

    public static class TextureEntry {
        public final String group, path;
        public final int width, height;
        public TextureEntry(String group, String path, int width, int height) {
            this.group = group; this.path = path; this.width = width; this.height = height;
        }
        public Identifier identifier() { return new Identifier("cergifskins", "textures/" + path); }
        public String fileName() {
            int slash = path.lastIndexOf('/');
            return slash >= 0 ? path.substring(slash + 1) : path;
        }
    }
    private TextureCatalog() {}
}
