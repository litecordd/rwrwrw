/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.GsonBuilder
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  org.bukkit.plugin.java.JavaPlugin
 */
package su.mcdev.mctriton;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.bukkit.plugin.java.JavaPlugin;
import su.mcdev.mctriton.PlaceholderManager;

public class JsonManager {
    private final JavaPlugin plugin;
    private final String fileName;
    private final PlaceholderManager placeholderManager;
    private File configFile;

    public JsonManager(JavaPlugin plugin, String fileName, PlaceholderManager placeholderManager) {
        this.plugin = plugin;
        this.fileName = fileName;
        this.placeholderManager = placeholderManager;
        this.saveDefaultConfig();
    }

    public void loadConfig() {
        this.placeholderManager.clear();
        try {
            Gson gson = new GsonBuilder().setLenient().create();
            try (InputStreamReader reader = new InputStreamReader((InputStream)new FileInputStream(this.configFile), StandardCharsets.UTF_8);){
                JsonObject root = (JsonObject)gson.fromJson((Reader)reader, JsonObject.class);
                if (root.has("items")) {
                    JsonArray items = root.getAsJsonArray("items");
                    for (JsonElement element : items) {
                        JsonObject item = element.getAsJsonObject();
                        if (!item.has("key") || !item.has("languages")) continue;
                        String key = item.get("key").getAsString();
                        JsonObject langs = item.getAsJsonObject("languages");
                        if (!langs.has("ru_RU")) continue;
                        this.placeholderManager.addPlaceholder(key, langs.get("ru_RU").getAsString());
                    }
                }
            }
            this.placeholderManager.resolveTags();
        }
        catch (Exception e) {
            this.plugin.getLogger().severe("\u041e\u0448\u0438\u0431\u043a\u0430 \u043f\u0440\u0438 \u0447\u0442\u0435\u043d\u0438\u0438 " + this.fileName + ": " + e.getMessage());
        }
    }

    private void saveDefaultConfig() {
        if (this.configFile == null) {
            this.configFile = new File(this.plugin.getDataFolder(), this.fileName);
        }
        if (!this.configFile.exists()) {
            this.plugin.getDataFolder().mkdirs();
            if (this.plugin.getResource(this.fileName) != null) {
                this.plugin.saveResource(this.fileName, false);
            } else {
                try {
                    this.configFile.createNewFile();
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
        }
    }
}

