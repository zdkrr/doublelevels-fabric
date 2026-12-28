package ru.zed1ker.doublelevels;

import java.util.Arrays;
import java.util.Locale;

/** The upgrade tree exposed by the /dl menu. */
public enum UpgradeType {
    TITAN("tank", "Титан", "❤", new int[]{10, 14, 20, 28, 38, 52}, "Здоровье, броня и сопротивление отбрасыванию"),
    BERSERK("strength", "Берсерк", "⚔", new int[]{12, 17, 24, 34, 47, 64}, "Урон, скорость атаки и усиление в опасном бою"),
    ETHER_STEP("agility", "Эфирный шаг", "✦", new int[]{10, 15, 22, 31, 43, 58}, "Скорость, высота шага и короткий рывок"),
    DEEP_MINER("miner", "Глубокий шахтёр", "◆", new int[]{12, 18, 26, 36, 48, 64}, "Копание, яркость, руды и разрушение жил"),
    FORTUNE("fortune", "Фортуна", "☘", new int[]{15, 23, 33, 46, 62, 82}, "Дополнительная добыча и редкие находки"),
    BEASTMASTER("beastmaster", "Зверовод", "🐾", new int[]{14, 21, 30, 42, 56, 74}, "Приручённые животные становятся сильнее"),
    AGRONOMIST("agronomist", "Агроном", "❀", new int[]{11, 17, 25, 35, 48, 64}, "Рост культур, урожай и разведение животных"),
    RUNESMITH("runesmith", "Рунописец", "✧", new int[]{16, 24, 35, 49, 66, 88}, "Зачарованная экипировка и восстановление рун"),
    ALCHEMIST("alchemist", "Алхимик", "⚗", new int[]{13, 20, 29, 41, 56, 75}, "Длительность, сила и защита от зелий"),
    SHADOW("shadow", "Теневик", "☾", new int[]{15, 22, 32, 45, 61, 80}, "Скрытность, тишина и удар из тени"),
    ENGINEER("engineer", "Инженер", "⚙", new int[]{14, 21, 31, 44, 60, 80}, "Печи, воронки и удобные инструменты базы");

    private final String id;
    private final String displayName;
    private final String icon;
    private final int[] costs;
    private final String description;

    UpgradeType(String id, String displayName, String icon, int[] costs, String description) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.costs = costs;
        this.description = description;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String icon() { return icon; }
    public String description() { return description; }
    public int maxLevel() { return costs.length; }
    public int costForNextLevel(int level) {
        return level >= costs.length ? -1 : costs[level];
    }

    public static UpgradeType byId(String raw) {
        String normalized = raw.toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(type -> type.id.equals(normalized)).findFirst().orElse(null);
    }
}
