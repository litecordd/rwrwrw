package su.mcdev.smith;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.ToIntBiFunction;

/** Business rules recovered from the owner's Smith plugin. */
public final class RepairRules {
    private RepairRules() {}

    public static <T> Set<T> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    public static int levelCost(int damagedCount, ToIntBiFunction<String, Integer> config) {
        if (damagedCount == 0) return 0;
        String key = damagedCount == 1 ? "exp" : "exp" + damagedCount;
        return config.applyAsInt(key, 2 * damagedCount + 6);
    }

    public static int remainingLevels(int current, int cost) {
        return Math.max(0, current - cost);
    }

    public static String itemWord(int number) {
        return russianWord(number, "предмет", "предмета", "предметов");
    }

    public static String levelWord(int number) {
        return russianWord(number, "уровень опыта", "уровня опыта", "уровней опыта");
    }

    private static String russianWord(int number, String one, String few, String many) {
        int last = number % 10;
        int lastTwo = number % 100;
        if (last == 1 && lastTwo != 11) return one;
        if (last >= 2 && last <= 4 && (lastTwo < 10 || lastTwo > 20)) return few;
        return many;
    }
}
