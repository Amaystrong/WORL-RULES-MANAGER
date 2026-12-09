package com.amaystrong.worldrulesmanager.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class RuleMetadata {

    public enum Category {
        ALL("all", "Wszystkie", 0xFF38BDF8),
        PLAYER("Player", "Gracz", 0xFFF87171),
        MOBS("Mobs", "Moby", 0xFF4ADE80),
        SPAWNING("Spawning", "Spawning", 0xFF2DD4BF),
        DROPS("Drops", "Dropy", 0xFFFBBF24),
        UPDATES("World Updates", "Świat", 0xFF60A5FA),
        CHAT("Chat", "Czat", 0xFFFDE047),
        MISC("Miscellaneous", "Inne", 0xFFC084FC);

        public final String key;
        public final String label;
        public final int color;

        Category(String key, String label, int color) {
            this.key = key;
            this.label = label;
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
        public final String title;
        public final String description;
        public final ResourceLocation iconTexture;
        public final boolean vanillaIcon;

        public RuleInfo(String id, Category category, boolean isInt, String defaultValue,
                        int min, int max, int step, String title, String description, boolean vanillaIcon) {
            this.id = id;
            this.category = category;
            this.isInt = isInt;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.step = step;
            this.title = title;
            this.description = description;
            this.vanillaIcon = vanillaIcon;
            String texName = vanillaIcon ? id.toLowerCase(Locale.ROOT) : "doweathercycle";
            this.iconTexture = new ResourceLocation("worldrulesmanager", "textures/gui/rules/" + texName + ".png");
        }
    }

    public static final class Preset {
        public final String id;
        public final String label;
        public final Map<String, String> overrides;

        public Preset(String id, String label, Map<String, String> overrides) {
            this.id = id;
            this.label = label;
            this.overrides = Collections.unmodifiableMap(overrides);
        }
    }

    private static final Map<String, RuleInfo> KNOWN_RULES = new LinkedHashMap<>();

    static {
        // Player (10)
        regBool("disableElytraMovementCheck", Category.PLAYER, false, "Limit lotu Elytrą",
                "Wyłącza serwerowe sprawdzanie prędkości lotu na Elytrze (zapobiega cofaniu przy lagach).");
        regBool("doImmediateRespawn", Category.PLAYER, false, "Szybki respawn",
                "Natychmiastowe odrodzenie po śmierci bez ekranu 'Nie żyjesz!'.");
        regBool("doLimitedCrafting", Category.PLAYER, false, "Tylko znane receptury",
                "Gracze mogą wytwarzać wyłącznie przedmioty z odblokowanych receptur.");
        regBool("drowningDamage", Category.PLAYER, true, "Obrażenia tonięcia",
                "Określa, czy brak tlenu pod wodą zadaje obrażenia.");
        regBool("fallDamage", Category.PLAYER, true, "Obrażenia upadku",
                "Określa, czy upadek z wysokości zadaje graczom obrażenia.");
        regBool("fireDamage", Category.PLAYER, true, "Obrażenia od ognia",
                "Określa, czy ogień, lawa i bloki magmy zadają obrażenia.");
        regBool("freezeDamage", Category.PLAYER, true, "Obrażenia od mrozu",
                "Określa, czy sypki śnieg (Powder Snow) zadaje obrażenia od zamarzania.");
        regBool("keepInventory", Category.PLAYER, false, "Zachowaj ekwipunek",
                "Gracz zachowuje przedmioty oraz doświadczenie po śmierci.");
        regBool("naturalRegeneration", Category.PLAYER, true, "Regeneracja życia",
                "Automatyczne odnawianie zdrowia przy pełnym pasku głodu.");
        regInt("playersSleepingPercentage", Category.PLAYER, 100, 0, 100, 10, "Procent śpiących",
                "Procent graczy wymagany w łóżku, aby pominąć noc (0 = od razu, 1 = wystarczy 1 gracz).");

        // Mobs (4)
        regBool("disableRaids", Category.MOBS, false, "Wyłącz najazdy",
                "Całkowicie wyłącza najazdy Illagerów (Raids) na wioski.");
        regBool("forgiveDeadPlayers", Category.MOBS, true, "Wybacz po śmierci",
                "Rozzłoszczone neutralne moby przestają być wrogie po śmierci gracza.");
        regBool("mobGriefing", Category.MOBS, true, "Mob Griefing",
                "Pozwala mobom niszczyć i podnosić bloki (wybuchy Creeperów, Endermany, farmy wieśniaków).");
        regBool("universalAnger", Category.MOBS, false, "Powszechna złość",
                "Sprowokowane neutralne moby atakują każdego pobliskiego gracza.");

        // Spawning (6)
        regBool("doInsomnia", Category.SPAWNING, true, "Phantomy w nocy",
                "Określa, czy Phantomy pojawiają się nad niewyspanymi graczami.");
        regBool("doMobSpawning", Category.SPAWNING, true, "Spawning mobów",
                "Kontroluje naturalne odradzanie się mobów na świecie (nie dotyczy spawnerów).");
        regBool("doPatrolSpawning", Category.SPAWNING, true, "Patrole Pillagerów",
                "Kontroluje pojawianie się patroli Pillagerów.");
        regBool("doTraderSpawning", Category.SPAWNING, true, "Wędrowny handlarz",
                "Kontroluje pojawianie się Wandering Tradera z lamami.");
        regBool("doWardenSpawning", Category.SPAWNING, true, "Spawning Wardena",
                "Określa, czy Sculk Shrieker może przywołać Wardena w Deep Dark.");
        regInt("spawnRadius", Category.SPAWNING, 10, 0, 128, 5, "Promień spawnu",
                "Promień wokół spawnu świata, w jakim odradzają się gracze bez łóżka.");

        // Drops (6)
        regBool("blockExplosionDropDecay", Category.DROPS, true, "Strata dropu: bloki",
                "Część bloków zniszczonych wybuchem łóżka lub Respawn Anchora przepada.");
        regBool("doEntityDrops", Category.DROPS, true, "Dropy z wagoników",
                "Wypadanie przedmiotów z rozbitych wagoników, łódek, ramek i obrazów.");
        regBool("doMobLoot", Category.DROPS, true, "Łupy z mobów",
                "Wypadanie przedmiotów i kul XP z pokonanych mobów.");
        regBool("doTileDrops", Category.DROPS, true, "Dropy z bloków",
                "Wypadanie przedmiotów i XP ze zniszczonych bloków.");
        regBool("mobExplosionDropDecay", Category.DROPS, true, "Strata dropu: moby",
                "Część bloków zniszczonych wybuchem Creepera lub Ghasta przepada.");
        regBool("tntExplosionDropDecay", Category.DROPS, false, "Strata dropu: TNT",
                "Gdy włączone, część bloków zniszczonych przez TNT przepada (domyślnie WYŁ. = 100% dropu).");

        // World Updates (9)
        regBool("doDaylightCycle", Category.UPDATES, true, "Cykl dnia i nocy",
                "Kontroluje upływ czasu oraz ruch słońca i księżyca.");
        regBool("doFireTick", Category.UPDATES, true, "Rozprzestrz. ognia",
                "Pozwala ogniowi rozprzestrzeniać się na palne bloki i samoistnie gasnąć.");
        regBool("doVinesSpread", Category.UPDATES, true, "Rośnięcie pnączy",
                "Pozwala zwykłym pnączom rozrastać się na sąsiednie bloki.");
        regBool("doWeatherCycle", Category.UPDATES, true, "Cykl pogody",
                "Kontroluje automatyczne zmiany pogody (słońce, deszcz, burza).");
        regBool("lavaSourceConversion", Category.UPDATES, false, "Źródła lawy",
                "Płynąca lawa między dwoma źródłami tworzy nowe źródło lawy (jak woda).");
        regInt("randomTickSpeed", Category.UPDATES, 3, 0, 1000, 1, "Random Tick Speed",
                "Szybkość wzrostu roślin, trawy, liści i topnienia lodu (domyślnie 3, 0 = zatrzymane).");
        regInt("snowAccumulationHeight", Category.UPDATES, 1, 0, 8, 1, "Warstwy śniegu",
                "Maksymalna liczba warstw śniegu podczas opadów (0 = brak, 8 = pełny blok).");
        regBool("waterSourceConversion", Category.UPDATES, true, "Źródła wody",
                "Płynąca woda między dwoma źródłami zamienia się w nowe źródło wody.");
        regBool("globalSoundEvents", Category.UPDATES, true, "Globalne dźwięki",
                "Dźwięki przyzwania Withera lub otwarcia portalu Endu są słyszalne na całym świecie.");

        // Chat (5)
        regBool("announceAdvancements", Category.CHAT, true, "Postępy na czacie",
                "Ogłasza na czacie zdobycie osiągnięcia (Advancement) przez gracza.");
        regBool("commandBlockOutput", Category.CHAT, true, "Logi Command Block",
                "Wyświetla komunikaty bloków poleceń na czacie administratorów.");
        regBool("logAdminCommands", Category.CHAT, true, "Logi komend OP",
                "Zapisuje komendy używane przez administratorów w logach serwera.");
        regBool("sendCommandFeedback", Category.CHAT, true, "Odpowiedzi komend",
                "Wyświetla na czacie informację zwrotną po wykonaniu komendy.");
        regBool("showDeathMessages", Category.CHAT, true, "Wiadomości śmierci",
                "Wyświetla komunikaty o śmierci graczy i nazwanych zwierząt.");

        // Miscellaneous (5)
        regInt("commandModificationBlockLimit", Category.MISC, 32768, 1, 1000000, 4096, "Limit bloków /fill",
                "Maksymalna liczba bloków modyfikowanych naraz przez /fill lub /clone.");
        regInt("maxCommandChainLength", Category.MISC, 65536, 0, 1000000, 1024, "Limit łańcucha CB",
                "Maksymalna długość łańcucha bloków poleceń Chain w jednym ticku.");
        regInt("maxEntityCramming", Category.MISC, 24, 0, 256, 4, "Limit ścisku mobów",
                "Maksymalna liczba mobów na 1 bloku przed zadawaniem obrażeń (0 = bez limitu).");
        regBool("reducedDebugInfo", Category.MISC, false, "Mniej danych F3",
                "Ukrywa współrzędne XYZ i szczegóły bloku/chunku pod klawiszem F3.");
        regBool("spectatorsGenerateChunks", Category.MISC, true, "Chunki obserwatora",
                "Pozwala graczom w trybie Spectator generować nowe chunki terenu.");
    }

    public static final List<Preset> PRESETS = List.of(
            new Preset("builder", "Budowanie", mapOf(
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
            new Preset("survival", "Bezpieczny", mapOf(
                    "keepInventory", "true",
                    "mobGriefing", "false",
                    "doInsomnia", "false",
                    "playersSleepingPercentage", "1",
                    "doFireTick", "false"
            )),
            new Preset("hardcore", "Hardcore+", mapOf(
                    "naturalRegeneration", "false",
                    "keepInventory", "false",
                    "doImmediateRespawn", "true",
                    "universalAnger", "true",
                    "forgiveDeadPlayers", "false"
            )),
            new Preset("server", "Serwer", mapOf(
                    "maxEntityCramming", "12",
                    "randomTickSpeed", "2",
                    "commandBlockOutput", "false",
                    "announceAdvancements", "false",
                    "spectatorsGenerateChunks", "false",
                    "doPatrolSpawning", "false"
            )),
            new Preset("vanilla", "Domyślne", Map.of())
    );

    private static Map<String, String> mapOf(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    private static void regBool(String id, Category cat, boolean def, String title, String desc) {
        KNOWN_RULES.put(id, new RuleInfo(id, cat, false, Boolean.toString(def), 0, 1, 1, title, desc, true));
    }

    private static void regInt(String id, Category cat, int def, int min, int max, int step, String title, String desc) {
        KNOWN_RULES.put(id, new RuleInfo(id, cat, true, Integer.toString(def), min, max, step, title, desc, true));
    }

    public static Map<String, RuleInfo> knownRules() {
        return Collections.unmodifiableMap(KNOWN_RULES);
    }

    public static RuleInfo getOrFallback(String id, boolean isInt, String currentVal) {
        RuleInfo info = KNOWN_RULES.get(id);
        if (info != null) {
            return info;
        }
        return new RuleInfo(id, Category.MISC, isInt, currentVal, 0, 1000000, 1, id,
                "Zasada gry dodana przez modyfikację (" + id + ").", false);
    }

    private RuleMetadata() {}
}
