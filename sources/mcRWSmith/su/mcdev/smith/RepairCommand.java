package su.mcdev.smith;

import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/** Repairs each inventory slot once while preserving pricing and XP-level behavior. */
@SuppressWarnings("deprecation")
public final class RepairCommand implements CommandExecutor {
    private final McRWSmith plugin;

    public RepairCommand(McRWSmith plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Эта команда только для игроков!");
            return true;
        }

        PlayerInventory inventory = player.getInventory();
        Set<ItemStack> damaged = RepairRules.identitySet();
        collectDamaged(damaged, inventory.getStorageContents());
        collectDamaged(damaged, inventory.getArmorContents());
        collectDamaged(damaged, new ItemStack[] {inventory.getItemInOffHand()});
        int count = damaged.size();
        if (count == 0) {
            sendUsage(player);
            return true;
        }

        int cost = RepairRules.levelCost(count, (key, fallback) -> plugin.getConfig().getInt(key, fallback));
        if (player.getLevel() < cost) {
            sendResult(player, "repairerror", count, cost);
            return true;
        }

        for (ItemStack item : damaged) item.setDurability((short) 0);
        float progress = player.getExp();
        player.setLevel(RepairRules.remainingLevels(player.getLevel(), cost));
        player.setExp(progress);
        sendResult(player, "repair", count, cost);
        return true;
    }

    private static void collectDamaged(Set<ItemStack> result, ItemStack[] contents) {
        for (ItemStack item : contents) {
            if (item != null && item.getType() != Material.AIR
                    && item.getType().getMaxDurability() > 0 && item.getDurability() > 0) {
                result.add(item);
            }
        }
    }

    private void sendUsage(Player player) {
        for (String line : plugin.getConfig().getStringList("message.usage")) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', line));
        }
    }

    private void sendResult(Player player, String key, int count, int cost) {
        for (String line : plugin.getConfig().getStringList("message." + key)) {
            String message = line.replace("%skoka%", Integer.toString(count))
                    .replace("%predmetov%", RepairRules.itemWord(count))
                    .replace("%lvl%", Integer.toString(cost))
                    .replace("%nazalvl%", RepairRules.levelWord(cost));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', message));
        }
    }
}
