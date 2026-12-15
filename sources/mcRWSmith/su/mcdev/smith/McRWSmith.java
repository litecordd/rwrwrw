package su.mcdev.smith;

import java.util.Objects;
import org.bukkit.plugin.java.JavaPlugin;

/** ReallyWorld blacksmith, maintained by mcdev.su. */
public final class McRWSmith extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        Objects.requireNonNull(getCommand("repairexp"), "repairexp missing from plugin.yml")
                .setExecutor(new RepairCommand(this));
        getLogger().info("ReallyWorld: кузнец запущен. mcdev.su");
    }

    @Override
    public void onDisable() {
        getLogger().info("ReallyWorld: кузнец остановлен.");
    }
}
