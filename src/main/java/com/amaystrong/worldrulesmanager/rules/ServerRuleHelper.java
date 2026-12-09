package com.amaystrong.worldrulesmanager.rules;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import org.slf4j.Logger;

public final class ServerRuleHelper {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static boolean canPlayerEdit(MinecraftServer server, ServerPlayer player) {
        if (server == null || player == null) {
            return false;
        }
        return player.hasPermissions(2) || server.isSingleplayerOwner(player.getGameProfile());
    }

    public static List<RuleSnapshot> collectSnapshots(MinecraftServer server) {
        GameRules rules = server.getGameRules();
        Map<String, RuleSnapshot> found = new LinkedHashMap<>();

        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                GameRules.BooleanValue val = rules.getRule(key);
                String defVal = type.createRule().serialize();
                found.put(key.getId(), new RuleSnapshot(key.getId(), false, Boolean.toString(val.get()), defVal));
            }

            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                GameRules.IntegerValue val = rules.getRule(key);
                String defVal = type.createRule().serialize();
                found.put(key.getId(), new RuleSnapshot(key.getId(), true, Integer.toString(val.get()), defVal));
            }
        });

        List<RuleSnapshot> ordered = new ArrayList<>(found.size());
        for (String vanillaId : RuleMetadata.vanillaRules().keySet()) {
            RuleSnapshot snap = found.remove(vanillaId);
            if (snap != null) {
                ordered.add(snap);
            }
        }
        ordered.addAll(found.values());
        return ordered;
    }

    public static int applyUpdates(MinecraftServer server, ServerPlayer player, Map<String, String> updates) {
        if (!canPlayerEdit(server, player) || updates == null || updates.isEmpty()) {
            return 0;
        }
        GameRules rules = server.getGameRules();
        final int[] changed = {0};

        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                String raw = updates.get(key.getId());
                if (raw == null) return;
                boolean next = Boolean.parseBoolean(raw);
                GameRules.BooleanValue rule = rules.getRule(key);
                if (rule.get() != next) {
                    rule.set(next, server);
                    changed[0]++;
                }
            }

            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                String raw = updates.get(key.getId());
                if (raw == null) return;
                try {
                    int next = Integer.parseInt(raw.trim());
                    GameRules.IntegerValue rule = rules.getRule(key);
                    if (rule.get() != next) {
                        rule.set(next, server);
                        changed[0]++;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        });

        if (changed[0] > 0) {
            LOGGER.info("[WorldRulesManager] Player {} updated {} game rule(s)", player.getGameProfile().getName(), changed[0]);
        }
        return changed[0];
    }

    private ServerRuleHelper() {}
}
