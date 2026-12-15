/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  me.clip.placeholderapi.expansion.PlaceholderExpansion
 *  org.bukkit.OfflinePlayer
 *  org.jetbrains.annotations.NotNull
 */
package su.mcdev.mctriton;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import su.mcdev.mctriton.mcTriton;
import su.mcdev.mctriton.ColorParser;
import su.mcdev.mctriton.PlaceholderManager;

public class mcTritonExpansion
extends PlaceholderExpansion {
    private final mcTriton plugin;
    private final PlaceholderManager placeholderManager;

    public mcTritonExpansion(mcTriton plugin, PlaceholderManager placeholderManager) {
        this.plugin = plugin;
        this.placeholderManager = placeholderManager;
    }

    
    public String getIdentifier() {
        return "triton";
    }

    
    public String getAuthor() {
        return "mcdev.su";
    }

    
    public String getVersion() {
        String string = this.plugin.getDescription().getVersion();
        if (string == null) {
            mcTritonExpansion.$$$reportNull$$$0(0);
        }
        return string;
    }

    public boolean persist() {
        return true;
    }

    public String onRequest(OfflinePlayer player,  String params) {
        String text;
        if (params == null) {
            mcTritonExpansion.$$$reportNull$$$0(1);
        }
        if ((text = this.placeholderManager.getPlaceholder(params)) != null) {
            return ColorParser.parse(text);
        }
        return null;
    }

    private static /* synthetic */ void $$$reportNull$$$0(int n) {
        RuntimeException runtimeException;
        Object[] objectArray;
        Object[] objectArray2;
        int n2;
        String string;
        switch (n) {
            default: {
                string = " method %s.%s must not return null";
                break;
            }
            case 1: {
                string = "Argument for  parameter '%s' of %s.%s must not be null";
                break;
            }
        }
        switch (n) {
            default: {
                n2 = 2;
                break;
            }
            case 1: {
                n2 = 3;
                break;
            }
        }
        Object[] objectArray3 = new Object[n2];
        switch (n) {
            default: {
                objectArray2 = objectArray3;
                objectArray3[0] = "su/mcdev/mctriton/mcTritonExpansion";
                break;
            }
            case 1: {
                objectArray2 = objectArray3;
                objectArray3[0] = "params";
                break;
            }
        }
        switch (n) {
            default: {
                objectArray = objectArray2;
                objectArray2[1] = "getVersion";
                break;
            }
            case 1: {
                objectArray = objectArray2;
                objectArray2[1] = "su/mcdev/mctriton/mcTritonExpansion";
                break;
            }
        }
        switch (n) {
            default: {
                break;
            }
            case 1: {
                objectArray = objectArray;
                objectArray[2] = "onRequest";
                break;
            }
        }
        String string2 = String.format(string, objectArray);
        switch (n) {
            default: {
                runtimeException = new IllegalStateException(string2);
                break;
            }
            case 1: {
                runtimeException = new IllegalArgumentException(string2);
                break;
            }
        }
        throw runtimeException;
    }
}

