/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.ChatColor
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.jetbrains.annotations.NotNull
 */
package su.mcdev.mctriton;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import su.mcdev.mctriton.mcTriton;

public class ReloadCommand
implements CommandExecutor {
    private final mcTriton plugin;

    public ReloadCommand(mcTriton plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand( CommandSender sender,  Command command,  String label,  String[] args) {
        if (sender == null) {
            ReloadCommand.$$$reportNull$$$0(0);
        }
        if (command == null) {
            ReloadCommand.$$$reportNull$$$0(1);
        }
        if (label == null) {
            ReloadCommand.$$$reportNull$$$0(2);
        }
        if (args == null) {
            ReloadCommand.$$$reportNull$$$0(3);
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("mc.triton.reload")) {
                sender.sendMessage(ChatColor.RED + "\u0423 \u0432\u0430\u0441 \u043d\u0435\u0442 \u043f\u0440\u0430\u0432!");
                return true;
            }
            this.plugin.reloadPlugin();
            sender.sendMessage(ChatColor.GREEN + "mcTriton \u043a\u043e\u043d\u0444\u0438\u0433 \u043f\u0435\u0440\u0435\u0437\u0430\u0433\u0440\u0443\u0436\u0435\u043d.");
            return true;
        }
        return false;
    }

    private static /* synthetic */ void $$$reportNull$$$0(int n) {
        Object[] objectArray;
        Object[] objectArray2 = new Object[3];
        switch (n) {
            default: {
                objectArray = objectArray2;
                objectArray2[0] = "sender";
                break;
            }
            case 1: {
                objectArray = objectArray2;
                objectArray2[0] = "command";
                break;
            }
            case 2: {
                objectArray = objectArray2;
                objectArray2[0] = "label";
                break;
            }
            case 3: {
                objectArray = objectArray2;
                objectArray2[0] = "args";
                break;
            }
        }
        objectArray[1] = "su/mcdev/mctriton/ReloadCommand";
        objectArray[2] = "onCommand";
        throw new IllegalArgumentException(String.format("Argument for  parameter '%s' of %s.%s must not be null", objectArray));
    }
}

