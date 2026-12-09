package com.amaystrong.worldrulesmanager.rules;

import net.minecraft.network.FriendlyByteBuf;

public record RuleSnapshot(String id, boolean isInt, String value) {

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id, 128);
        buf.writeBoolean(isInt);
        buf.writeUtf(value, 64);
    }

    public static RuleSnapshot read(FriendlyByteBuf buf) {
        String id = buf.readUtf(128);
        boolean isInt = buf.readBoolean();
        String value = buf.readUtf(64);
        return new RuleSnapshot(id, isInt, value);
    }
}
