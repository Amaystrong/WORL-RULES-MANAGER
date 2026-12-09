package com.amaystrong.worldrulesmanager.client;

import com.amaystrong.worldrulesmanager.network.WrmNetwork;
import com.amaystrong.worldrulesmanager.rules.RuleMetadata;
import com.amaystrong.worldrulesmanager.rules.RuleSnapshot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandler {

    public static void requestOpenGui() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        boolean remoteHasMod = mc.getConnection() != null
                && WrmNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
        if (remoteHasMod) {
            WrmNetwork.CHANNEL.sendToServer(new WrmNetwork.C2SRequestRulesPacket(true));
        } else {
            // Fallback for vanilla servers where mod is only on client
            List<RuleSnapshot> defaults = new ArrayList<>();
            for (RuleMetadata.RuleInfo info : RuleMetadata.knownRules().values()) {
                defaults.add(new RuleSnapshot(info.id, info.isInt, info.defaultValue));
            }
            boolean canEdit = mc.player.hasPermissions(2);
            mc.setScreen(new WorldRulesScreen(defaults, canEdit, false));
        }
    }

    public static void handleSync(WrmNetwork.S2CSyncRulesPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof WorldRulesScreen existing) {
            existing.onServerSync(msg.rules(), msg.canEdit(), msg.appliedCount());
        } else if (msg.openScreen()) {
            mc.setScreen(new WorldRulesScreen(msg.rules(), msg.canEdit(), true));
        }
    }

    private ClientPacketHandler() {}
}
