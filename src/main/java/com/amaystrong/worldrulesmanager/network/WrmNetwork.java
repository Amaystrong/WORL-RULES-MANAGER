package com.amaystrong.worldrulesmanager.network;

import com.amaystrong.worldrulesmanager.WorldRulesManagerMod;
import com.amaystrong.worldrulesmanager.client.ClientPacketHandler;
import com.amaystrong.worldrulesmanager.rules.RuleSnapshot;
import com.amaystrong.worldrulesmanager.rules.ServerRuleHelper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class WrmNetwork {

    public static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(WorldRulesManagerMod.MODID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(v -> true)
            .serverAcceptedVersions(v -> true)
            .simpleChannel();

    private static int packetId = 0;

    public static void init() {
        CHANNEL.registerMessage(
                packetId++,
                C2SRequestRulesPacket.class,
                C2SRequestRulesPacket::encode,
                C2SRequestRulesPacket::decode,
                C2SRequestRulesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
                packetId++,
                S2CSyncRulesPacket.class,
                S2CSyncRulesPacket::encode,
                S2CSyncRulesPacket::decode,
                S2CSyncRulesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                packetId++,
                C2SApplyRulesPacket.class,
                C2SApplyRulesPacket::encode,
                C2SApplyRulesPacket::decode,
                C2SApplyRulesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    public static void sendRulesToPlayer(ServerPlayer player, boolean openScreen, int appliedCount) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        List<RuleSnapshot> snapshots = ServerRuleHelper.collectSnapshots(server);
        boolean canEdit = ServerRuleHelper.canPlayerEdit(server, player);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CSyncRulesPacket(snapshots, canEdit, openScreen, appliedCount));
    }

    // ---- 1. C2SRequestRulesPacket ----
    public record C2SRequestRulesPacket(boolean openScreen) {
        public static void encode(C2SRequestRulesPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.openScreen);
        }

        public static C2SRequestRulesPacket decode(FriendlyByteBuf buf) {
            return new C2SRequestRulesPacket(buf.readBoolean());
        }

        public static void handle(C2SRequestRulesPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null) {
                    sendRulesToPlayer(player, msg.openScreen, 0);
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    // ---- 2. S2CSyncRulesPacket ----
    public record S2CSyncRulesPacket(List<RuleSnapshot> rules, boolean canEdit, boolean openScreen, int appliedCount) {
        public static void encode(S2CSyncRulesPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.rules.size());
            for (RuleSnapshot snap : msg.rules) {
                snap.write(buf);
            }
            buf.writeBoolean(msg.canEdit);
            buf.writeBoolean(msg.openScreen);
            buf.writeVarInt(msg.appliedCount);
        }

        public static S2CSyncRulesPacket decode(FriendlyByteBuf buf) {
            int count = Math.min(512, Math.max(0, buf.readVarInt()));
            List<RuleSnapshot> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(RuleSnapshot.read(buf));
            }
            boolean canEdit = buf.readBoolean();
            boolean openScreen = buf.readBoolean();
            int appliedCount = buf.readVarInt();
            return new S2CSyncRulesPacket(list, canEdit, openScreen, appliedCount);
        }

        public static void handle(S2CSyncRulesPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientPacketHandler.handleSync(msg)));
            ctx.setPacketHandled(true);
        }
    }

    // ---- 3. C2SApplyRulesPacket ----
    public record C2SApplyRulesPacket(Map<String, String> updates) {
        public static void encode(C2SApplyRulesPacket msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.updates.size());
            for (Map.Entry<String, String> e : msg.updates.entrySet()) {
                buf.writeUtf(e.getKey(), 128);
                buf.writeUtf(e.getValue(), 64);
            }
        }

        public static C2SApplyRulesPacket decode(FriendlyByteBuf buf) {
            int size = Math.min(512, Math.max(0, buf.readVarInt()));
            Map<String, String> map = new LinkedHashMap<>(size);
            for (int i = 0; i < size; i++) {
                map.put(buf.readUtf(128), buf.readUtf(64));
            }
            return new C2SApplyRulesPacket(map);
        }

        public static void handle(C2SApplyRulesPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
            NetworkEvent.Context ctx = ctxSupplier.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (player != null && player.getServer() != null) {
                    int changed = ServerRuleHelper.applyUpdates(player.getServer(), player, msg.updates);
                    sendRulesToPlayer(player, false, changed);
                }
            });
            ctx.setPacketHandled(true);
        }
    }

    private WrmNetwork() {}
}
