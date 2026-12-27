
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
import java.util.Map;

public final class SkinCatalog {
    private static final Map<String, List<Entry>> CATEGORIES = new LinkedHashMap<String, List<Entry>>();
    private static final List<String> CATEGORY_NAMES = new ArrayList<String>();
    private static boolean loaded;
    private static String loadError = "";

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try (InputStreamReader reader = new InputStreamReader(
                MinecraftClient.getInstance().getResourceManager()
                        .getResource(new Identifier("cskins", "catalog.json")).getInputStream(),
                StandardCharsets.UTF_8)) {
            JsonElement parsed = new JsonParser().parse(reader);
            if (!parsed.isJsonObject()) throw new IllegalStateException("Корень каталога должен быть объектом");
            JsonObject root = parsed.getAsJsonObject();
            for (Map.Entry<String, JsonElement> category : root.entrySet()) {
                if (!category.getValue().isJsonArray()) continue;
                List<Entry> entries = new ArrayList<Entry>();
                JsonArray array = category.getValue().getAsJsonArray();
                for (JsonElement element : array) {
                    if (!element.isJsonObject()) continue;
                    JsonObject obj = element.getAsJsonObject();
                    String id = string(obj, "id");
                    String name = string(obj, "name");
                    String model = string(obj, "model");
                    if (name.isEmpty()) name = id.isEmpty() ? "Без названия" : id;
                    entries.add(new Entry(id, name, model, string(obj, "tag")));
                }
                CATEGORIES.put(category.getKey(), Collections.unmodifiableList(entries));
                CATEGORY_NAMES.add(category.getKey());
            }
            if (CATEGORY_NAMES.isEmpty()) loadError = "Каталог не содержит категорий";
        } catch (Exception e) {
            loadError = e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage());
            CATEGORIES.clear();
            CATEGORY_NAMES.clear();
        }
    }

    private static String string(JsonObject object, String key) {
        if (!object.has(key) || object.get(key).isJsonNull()) return "";
        try { return object.get(key).getAsString(); }
        catch (RuntimeException ignored) { return ""; }
    }

    public static List<String> categories() { load(); return Collections.unmodifiableList(CATEGORY_NAMES); }
    public static List<Entry> entries(String category) {
        load();
        List<Entry> result = CATEGORIES.get(category);
        return result == null ? Collections.<Entry>emptyList() : result;
    }
    public static String error() { load(); return loadError; }

    public static class Entry {
        public final String id, name, model, tag;
        public Entry(String id, String name, String model, String tag) {
            this.id = id; this.name = name; this.model = model; this.tag = tag;
        }
    }
    private SkinCatalog() {}
}
