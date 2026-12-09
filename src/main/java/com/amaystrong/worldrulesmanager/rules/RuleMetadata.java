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
        public final ResourceLocation dedicatedIcon;
        public final boolean hasDedicatedIcon;

        public RuleInfo(String id, Category category, boolean isInt, String defaultValue,
                        int min, int max, int step, boolean hasDedicatedIcon) {
            this.id = id;
            this.category = category;
            this.isInt = isInt;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.step = step;
            this.hasDedicatedIcon = hasDedicatedIcon;
            this.titleKey = "wrm.rule." + id + ".title";
            this.descKey = "wrm.rule." + id + ".desc";
            String texName = id.toLowerCase(Locale.ROOT);
            this.dedicatedIcon = new ResourceLocation("worldrulesmanager", "textures/gui/rules/" + texName + ".png");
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

    private static final Map<String, RuleInfo> VANILLA_RULES = new LinkedHashMap<>();
    private static final Map<String, RuleInfo> KNOWN_MOD_RULES = new LinkedHashMap<>();

    static {
        // Player (10)
        regBool(VANILLA_RULES, "disableElytraMovementCheck", Category.PLAYER, false);
        regBool(VANILLA_RULES, "doImmediateRespawn", Category.PLAYER, false);
        regBool(VANILLA_RULES, "doLimitedCrafting", Category.PLAYER, false);
        regBool(VANILLA_RULES, "drowningDamage", Category.PLAYER, true);
        regBool(VANILLA_RULES, "fallDamage", Category.PLAYER, true);
        regBool(VANILLA_RULES, "fireDamage", Category.PLAYER, true);
        regBool(VANILLA_RULES, "freezeDamage", Category.PLAYER, true);
        regBool(VANILLA_RULES, "keepInventory", Category.PLAYER, false);
        regBool(VANILLA_RULES, "naturalRegeneration", Category.PLAYER, true);
        regInt(VANILLA_RULES, "playersSleepingPercentage", Category.PLAYER, 100, 0, 100, 10);

        // Mobs (4)
        regBool(VANILLA_RULES, "disableRaids", Category.MOBS, false);
        regBool(VANILLA_RULES, "forgiveDeadPlayers", Category.MOBS, true);
        regBool(VANILLA_RULES, "mobGriefing", Category.MOBS, true);
        regBool(VANILLA_RULES, "universalAnger", Category.MOBS, false);

        // Spawning (6)
        regBool(VANILLA_RULES, "doInsomnia", Category.SPAWNING, true);
        regBool(VANILLA_RULES, "doMobSpawning", Category.SPAWNING, true);
        regBool(VANILLA_RULES, "doPatrolSpawning", Category.SPAWNING, true);
        regBool(VANILLA_RULES, "doTraderSpawning", Category.SPAWNING, true);
        regBool(VANILLA_RULES, "doWardenSpawning", Category.SPAWNING, true);
        regInt(VANILLA_RULES, "spawnRadius", Category.SPAWNING, 10, 0, 128, 5);

        // Drops (6)
        regBool(VANILLA_RULES, "blockExplosionDropDecay", Category.DROPS, true);
        regBool(VANILLA_RULES, "doEntityDrops", Category.DROPS, true);
        regBool(VANILLA_RULES, "doMobLoot", Category.DROPS, true);
        regBool(VANILLA_RULES, "doTileDrops", Category.DROPS, true);
        regBool(VANILLA_RULES, "mobExplosionDropDecay", Category.DROPS, true);
        regBool(VANILLA_RULES, "tntExplosionDropDecay", Category.DROPS, false);

        // World Updates (9)
        regBool(VANILLA_RULES, "doDaylightCycle", Category.UPDATES, true);
        regBool(VANILLA_RULES, "doFireTick", Category.UPDATES, true);
        regBool(VANILLA_RULES, "doVinesSpread", Category.UPDATES, true);
        regBool(VANILLA_RULES, "doWeatherCycle", Category.UPDATES, true);
        regBool(VANILLA_RULES, "lavaSourceConversion", Category.UPDATES, false);
        regInt(VANILLA_RULES, "randomTickSpeed", Category.UPDATES, 3, 0, 1000, 1);
        regInt(VANILLA_RULES, "snowAccumulationHeight", Category.UPDATES, 1, 0, 8, 1);
        regBool(VANILLA_RULES, "waterSourceConversion", Category.UPDATES, true);
        regBool(VANILLA_RULES, "globalSoundEvents", Category.UPDATES, true);

        // Chat (5)
        regBool(VANILLA_RULES, "announceAdvancements", Category.CHAT, true);
        regBool(VANILLA_RULES, "commandBlockOutput", Category.CHAT, true);
        regBool(VANILLA_RULES, "logAdminCommands", Category.CHAT, true);
        regBool(VANILLA_RULES, "sendCommandFeedback", Category.CHAT, true);
        regBool(VANILLA_RULES, "showDeathMessages", Category.CHAT, true);

        // Miscellaneous (5)
        regInt(VANILLA_RULES, "commandModificationBlockLimit", Category.MISC, 32768, 1, 1000000, 4096);
        regInt(VANILLA_RULES, "maxCommandChainLength", Category.MISC, 65536, 0, 1000000, 1024);
        regInt(VANILLA_RULES, "maxEntityCramming", Category.MISC, 24, 0, 256, 4);
        regBool(VANILLA_RULES, "reducedDebugInfo", Category.MISC, false);
        regBool(VANILLA_RULES, "spectatorsGenerateChunks", Category.MISC, true);

        // Known Modded Rules (shown only when actually present on the server!)
        regBool(KNOWN_MOD_RULES, "axiomDoBlockDrops", Category.DROPS, true);
        regBool(KNOWN_MOD_RULES, "axiomDoBlockGravity", Category.UPDATES, true);
        regBool(KNOWN_MOD_RULES, "axiomDoTrampleFarmland", Category.UPDATES, true);
        regBool(KNOWN_MOD_RULES, "axiomPlayerInvulnerability", Category.PLAYER, false);
        regBool(KNOWN_MOD_RULES, "bbsEditing", Category.MISC, true);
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

    private static void regBool(Map<String, RuleInfo> target, String id, Category cat, boolean def) {
        target.put(id, new RuleInfo(id, cat, false, Boolean.toString(def), 0, 1, 1, true));
    }

    private static void regInt(Map<String, RuleInfo> target, String id, Category cat, int def, int min, int max, int step) {
        target.put(id, new RuleInfo(id, cat, true, Integer.toString(def), min, max, step, true));
    }

    public static Map<String, RuleInfo> vanillaRules() {
        return Collections.unmodifiableMap(VANILLA_RULES);
    }

    public static RuleInfo resolve(String id, boolean isInt, String serverDefaultVal) {
        RuleInfo vanilla = VANILLA_RULES.get(id);
        if (vanilla != null) {
            return vanilla;
        }
        RuleInfo knownMod = KNOWN_MOD_RULES.get(id);
        if (knownMod != null) {
            return new RuleInfo(id, knownMod.category, isInt,
                    serverDefaultVal != null ? serverDefaultVal : knownMod.defaultValue,
                    knownMod.min, knownMod.max, knownMod.step, true);
        }
        return new RuleInfo(id, Category.MISC, isInt,
                serverDefaultVal != null ? serverDefaultVal : (isInt ? "0" : "false"),
                0, 1000000, 1, false);
    }

    private RuleMetadata() {}
}
