package com.amaystrong.worldrulesmanager.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.lwjgl.glfw.GLFW;

public final class ClientModEvents {

    public static final KeyMapping OPEN_GUI_KEY = new KeyMapping(
            "key.worldrulesmanager.open_gui",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.worldrulesmanager"
    );

    public static void register(IEventBus modBus) {
        modBus.addListener(ClientModEvents::onRegisterKeys);
        MinecraftForge.EVENT_BUS.addListener(ClientModEvents::onClientTick);
        if (Boolean.getBoolean("wrm.autotest")) {
            ClientAutoTest.register();
        }
    }

    private static void onRegisterKeys(final RegisterKeyMappingsEvent event) {
        event.register(OPEN_GUI_KEY);
    }

    private static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_GUI_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                ClientPacketHandler.requestOpenGui();
            }
        }
    }

    private ClientModEvents() {}
}
