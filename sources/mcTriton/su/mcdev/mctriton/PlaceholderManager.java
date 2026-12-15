/*
 * Decompiled with CFR 0.152.
 */
package su.mcdev.mctriton;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderManager {
    private final Map<String, String> placeholders = new HashMap<String, String>();
    private final Pattern LANG_PATTERN = Pattern.compile("\\[lang\\](.*?)\\[/lang\\]");

    public void addPlaceholder(String key, String value) {
        this.placeholders.put(key, value);
    }

    public String getPlaceholder(String key) {
        return this.placeholders.get(key);
    }

    public void clear() {
        this.placeholders.clear();
    }

    public void resolveTags() {
        boolean changed = true;
        for (int maxIterations = 10; changed && maxIterations > 0; --maxIterations) {
            changed = false;
            for (Map.Entry<String, String> entry : this.placeholders.entrySet()) {
                String val = entry.getValue();
                Matcher matcher = this.LANG_PATTERN.matcher(val);
                StringBuffer buffer = new StringBuffer();
                while (matcher.find()) {
                    String refKey = matcher.group(1);
                    String refVal = this.placeholders.getOrDefault(refKey, matcher.group(0));
                    matcher.appendReplacement(buffer, Matcher.quoteReplacement(refVal));
                    if (refVal.equals(matcher.group(0))) continue;
                    changed = true;
                }
                matcher.appendTail(buffer);
                this.placeholders.put(entry.getKey(), buffer.toString());
            }
        }
    }
}

