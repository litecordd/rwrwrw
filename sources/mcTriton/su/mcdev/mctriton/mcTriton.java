/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.PluginCommand
 *  org.bukkit.plugin.java.JavaPlugin
 */
package su.mcdev.mctriton;

import java.util.Objects;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import su.mcdev.mctriton.mcTritonExpansion;
import su.mcdev.mctriton.JsonManager;
import su.mcdev.mctriton.PlaceholderManager;
import su.mcdev.mctriton.ReloadCommand;

public final class mcTriton
extends JavaPlugin {
    private JsonManager jsonManager;
    private PlaceholderManager placeholderManager;

    public void onEnable() {
        this.placeholderManager = new PlaceholderManager();
        this.jsonManager = new JsonManager(this, "placeholders.json", this.placeholderManager);
        this.jsonManager.loadConfig();
        if (this.getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new mcTritonExpansion(this, this.placeholderManager).register();
        } else {
            this.getLogger().warning("PlaceholderAPI \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d! \u041f\u043b\u0430\u0433\u0438\u043d \u043d\u0435 \u0441\u043c\u043e\u0436\u0435\u0442 \u0432\u044b\u0432\u043e\u0434\u0438\u0442\u044c \u043f\u043b\u0435\u0439\u0441\u0445\u043e\u043b\u0434\u0435\u0440\u044b.");
        }
        PluginCommand command = Objects.requireNonNull(this.getCommand("mctriton"));
        command.setExecutor((CommandExecutor)new ReloadCommand(this));
    }

    public void onDisable() {
        this.placeholderManager.clear();
    }

    public void reloadPlugin() {
        this.jsonManager.loadConfig();
    }
}

