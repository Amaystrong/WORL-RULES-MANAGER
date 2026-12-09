package com.amaystrong.worldrulesmanager.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class RuleMetadata {

    public enum Category {
        ALL("all", "wrm.cat.all", 0xFF38BDF8),
        PLAYER("Player", "wrm.cat.player", 0xFFF87171),
        MOBS("Mobs", "wrm.cat.mobs", 0xFF4ADE80),
        SPAWNING("Spawning", "wrm.cat.spawning", 0xFF2DD4BF),
        DROPS("Drops", "wrm.cat.drops", 0xFFFBBF24),
        UPDATES("World Updates", "wrm.cat.updates", 0xFF60A5FA),
        CHAT("Chat", "wrm.cat.chat", 0xFFFDE047),
        MISC("Miscellaneous", "wrm.cat.misc", 0xFFC084FC);

        public final String key;
        public final String langKey;
        public final int color;

        Category(String key, String langKey, int color) {
            this.key = key;
            this.langKey = langKey;
            this.color = color;
        }
    }

    public static final class RuleInfo {
        public final String id;
        public final Category category;
        public final boolean isInt;
        public final String defaultValue;
        public final int min;
        public final int max;
        public final int step;
        public final String titleKey;
        public final String descKey;
        public final ResourceLocation iconTexture;
        public final boolean vanillaIcon;

        public RuleInfo(String id, Category category, boolean isInt, String defaultValue,
                        int min, int max, int step, boolean vanillaIcon) {
            this.id = id;
            this.category = category;
            this.isInt = isInt;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.step = step;
            this.vanillaIcon = vanillaIcon;
            this.titleKey = "wrm.rule." + id + ".title";
            this.descKey = "wrm.rule." + id + ".desc";
            String texName = vanillaIcon ? id.toLowerCase(Locale.ROOT) : "doweathercycle";
            this.iconTexture = new ResourceLocation("worldrulesmanager", "textures/gui/rules/" + texName + ".png");
        }
    }

    public static final class Preset {
        public final String id;
        public final String langKey;
        public final Map<String, String> overrides;

        public Preset(String id, String langKey, Map<String, String> overrides) {
            this.id = id;
            this.langKey = langKey;
            this.overrides = Collections.unmodifiableMap(overrides);
        }
    }

    private static final Map<String, RuleInfo> KNOWN_RULES = new LinkedHashMap<>();

    static {
        // Player (10)
        regBool("disableElytraMovementCheck", Category.PLAYER, false);
        regBool("doImmediateRespawn", Category.PLAYER, false);
        regBool("doLimitedCrafting", Category.PLAYER, false);
        regBool("drowningDamage", Category.PLAYER, true);
        regBool("fallDamage", Category.PLAYER, true);
        regBool("fireDamage", Category.PLAYER, true);
        regBool("freezeDamage", Category.PLAYER, true);
        regBool("keepInventory", Category.PLAYER, false);
        regBool("naturalRegeneration", Category.PLAYER, true);
        regInt("playersSleepingPercentage", Category.PLAYER, 100, 0, 100, 10);

        // Mobs (4)
        regBool("disableRaids", Category.MOBS, false);
        regBool("forgiveDeadPlayers", Category.MOBS, true);
        regBool("mobGriefing", Category.MOBS, true);
        regBool("universalAnger", Category.MOBS, false);

        // Spawning (6)
        regBool("doInsomnia", Category.SPAWNING, true);
        regBool("doMobSpawning", Category.SPAWNING, true);
        regBool("doPatrolSpawning", Category.SPAWNING, true);
        regBool("doTraderSpawning", Category.SPAWNING, true);
        regBool("doWardenSpawning", Category.SPAWNING, true);
        regInt("spawnRadius", Category.SPAWNING, 10, 0, 128, 5);

        // Drops (6)
        regBool("blockExplosionDropDecay", Category.DROPS, true);
        regBool("doEntityDrops", Category.DROPS, true);
        regBool("doMobLoot", Category.DROPS, true);
        regBool("doTileDrops", Category.DROPS, true);
        regBool("mobExplosionDropDecay", Category.DROPS, true);
        regBool("tntExplosionDropDecay", Category.DROPS, false);

        // World Updates (9)
        regBool("doDaylightCycle", Category.UPDATES, true);
        regBool("doFireTick", Category.UPDATES, true);
        regBool("doVinesSpread", Category.UPDATES, true);
        regBool("doWeatherCycle", Category.UPDATES, true);
        regBool("lavaSourceConversion", Category.UPDATES, false);
        regInt("randomTickSpeed", Category.UPDATES, 3, 0, 1000, 1);
        regInt("snowAccumulationHeight", Category.UPDATES, 1, 0, 8, 1);
        regBool("waterSourceConversion", Category.UPDATES, true);
        regBool("globalSoundEvents", Category.UPDATES, true);

        // Chat (5)
        regBool("announceAdvancements", Category.CHAT, true);
        regBool("commandBlockOutput", Category.CHAT, true);
        regBool("logAdminCommands", Category.CHAT, true);
        regBool("sendCommandFeedback", Category.CHAT, true);
        regBool("showDeathMessages", Category.CHAT, true);

        // Miscellaneous (5)
        regInt("commandModificationBlockLimit", Category.MISC, 32768, 1, 1000000, 4096);
        regInt("maxCommandChainLength", Category.MISC, 65536, 0, 1000000, 1024);
        regInt("maxEntityCramming", Category.MISC, 24, 0, 256, 4);
        regBool("reducedDebugInfo", Category.MISC, false);
        regBool("spectatorsGenerateChunks", Category.MISC, true);
    }

    public static final List<Preset> PRESETS = List.of(
            new Preset("builder", "wrm.preset.builder", mapOf(
                    "doDaylightCycle", "false",
                    "doWeatherCycle", "false",
                    "doMobSpawning", "false",
                    "mobGriefing", "false",
                    "doFireTick", "false",
                    "keepInventory", "true",
                    "doInsomnia", "false",
                    "doPatrolSpawning", "false",
                    "doVinesSpread", "false"
            )),
            new Preset("survival", "wrm.preset.survival", mapOf(
                    "keepInventory", "true",
                    "mobGriefing", "false",
                    "doInsomnia", "false",
                    "playersSleepingPercentage", "1",
                    "doFireTick", "false"
            )),
            new Preset("hardcore", "wrm.preset.hardcore", mapOf(
                    "naturalRegeneration", "false",
                    "keepInventory", "false",
                    "doImmediateRespawn", "true",
                    "universalAnger", "true",
                    "forgiveDeadPlayers", "false"
            )),
            new Preset("server", "wrm.preset.server", mapOf(
                    "maxEntityCramming", "12",
                    "randomTickSpeed", "2",
                    "commandBlockOutput", "false",
                    "announceAdvancements", "false",
                    "spectatorsGenerateChunks", "false",
                    "doPatrolSpawning", "false"
            )),
            new Preset("vanilla", "wrm.preset.vanilla", Map.of())
    );

    private static Map<String, String> mapOf(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    private static void regBool(String id, Category cat, boolean def) {
        KNOWN_RULES.put(id, new RuleInfo(id, cat, false, Boolean.toString(def), 0, 1, 1, true));
    }

    private static void regInt(String id, Category cat, int def, int min, int max, int step) {
        KNOWN_RULES.put(id, new RuleInfo(id, cat, true, Integer.toString(def), min, max, step, true));
    }

    public static Map<String, RuleInfo> knownRules() {
        return Collections.unmodifiableMap(KNOWN_RULES);
    }

    public static RuleInfo getOrFallback(String id, boolean isInt, String currentVal) {
        RuleInfo info = KNOWN_RULES.get(id);
        if (info != null) {
            return info;
        }
        return new RuleInfo(id, Category.MISC, isInt, currentVal, 0, 1000000, 1, false);
    }

    private RuleMetadata() {}
}
