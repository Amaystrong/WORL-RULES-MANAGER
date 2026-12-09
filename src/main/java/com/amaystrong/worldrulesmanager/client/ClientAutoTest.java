package com.amaystrong.worldrulesmanager.client;

import com.amaystrong.worldrulesmanager.WorldRulesManagerMod;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientAutoTest {

    private static int stage = 0;
    private static int waitTicks = 0;
    private static int renderFrames = 0;

    public static void register() {
        WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Automated in-game test mode enabled.");
        MinecraftForge.EVENT_BUS.addListener(ClientAutoTest::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(ClientAutoTest::onScreenPostRender);
    }

    private static File outDir() {
        String custom = System.getProperty("wrm.autotest.out", "autotest_out");
        File f = new File(custom);
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    private static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        try {
            if (stage == 0 && (mc.screen instanceof TitleScreen || mc.screen instanceof AccessibilityOnboardingScreen)) {
                stage = 1;
                GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 740);
                String levelName = "wrm_autotest_" + (System.currentTimeMillis() % 100000);
                LevelSettings settings = new LevelSettings(
                        "WRM AutoTest",
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        false, // intentionally cheats=false to also verify Singleplayer owner permission!
                        new GameRules(),
                        WorldDataConfiguration.DEFAULT
                );
                WorldOptions opts = new WorldOptions(12345L, false, false);
                mc.createWorldOpenFlows().createFreshLevel(
                        levelName,
                        settings,
                        opts,
                        reg -> reg.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions()
                );
                WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Creating flat test world...");
            } else if (stage == 1 && mc.player != null && mc.level != null && mc.screen == null) {
                waitTicks++;
                if (waitTicks >= 25) {
                    stage = 2;
                    waitTicks = 0;
                    mc.options.guiScale().set(1);
                    mc.resizeDisplay();
                    ClientPacketHandler.requestOpenGui();
                    WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Requested WorldRulesScreen via C2SRequestRulesPacket...");
                }
            } else if (stage == 2 && mc.screen instanceof WorldRulesScreen screen) {
                // Stage several edits to showcase both ON/OFF green frames & int steppers
                screen.setDraftForTest("doDaylightCycle", "false");
                screen.setDraftForTest("keepInventory", "true");
                screen.setDraftForTest("mobGriefing", "false");
                screen.setDraftForTest("doFireTick", "false");
                screen.setDraftForTest("doInsomnia", "false");
                screen.setDraftForTest("playersSleepingPercentage", "50");
                renderFrames = 0;
                stage = 3;
            } else if (stage == 4) {
                // Switch Minecraft GUI Scale from 1 -> 3 to prove window-only scaling invariance
                mc.options.guiScale().set(3);
                mc.resizeDisplay();
                renderFrames = 0;
                stage = 5;
            } else if (stage == 6 && mc.screen instanceof WorldRulesScreen screen) {
                // Apply pending updates over C2SApplyRulesPacket to integrated server
                screen.applyPendingToServer();
                waitTicks = 0;
                stage = 7;
            } else if (stage == 7) {
                waitTicks++;
                if (waitTicks >= 20) {
                    IntegratedServer srv = mc.getSingleplayerServer();
                    GameRules gr = srv.getGameRules();
                    boolean keepInv = gr.getBoolean(GameRules.RULE_KEEPINVENTORY);
                    boolean daylight = gr.getBoolean(GameRules.RULE_DAYLIGHT);
                    boolean griefing = gr.getBoolean(GameRules.RULE_MOBGRIEFING);
                    int sleepPct = gr.getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);

                    boolean pass = keepInv && !daylight && !griefing && sleepPct == 50;
                    String report = "STATUS=" + (pass ? "ALL_PASS" : "FAIL") + "\n"
                            + "keepInventory=" + keepInv + " (expected true)\n"
                            + "doDaylightCycle=" + daylight + " (expected false)\n"
                            + "mobGriefing=" + griefing + " (expected false)\n"
                            + "playersSleepingPercentage=" + sleepPct + " (expected 50)\n";
                    Files.writeString(new File(outDir(), "autotest_report.txt").toPath(), report, StandardCharsets.UTF_8);
                    WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Result:\n{}", report);
                    stage = 8;
                    mc.stop();
                }
            }
        } catch (Exception e) {
            WorldRulesManagerMod.LOGGER.error("[WRM-AutoTest] Error during autotest", e);
            stage = 99;
            mc.stop();
        }
    }

    private static void onScreenPostRender(final ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof WorldRulesScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (stage == 3) {
                renderFrames++;
                if (renderFrames >= 8) {
                    try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                        img.writeToFile(new File(outDir(), "ingame_guiscale_1.png"));
                    }
                    WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Saved ingame_guiscale_1.png");
                    stage = 4;
                }
            } else if (stage == 5) {
                renderFrames++;
                if (renderFrames >= 8) {
                    try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                        img.writeToFile(new File(outDir(), "ingame_guiscale_3.png"));
                    }
                    WorldRulesManagerMod.LOGGER.info("[WRM-AutoTest] Saved ingame_guiscale_3.png");
                    stage = 6;
                }
            }
        } catch (Exception e) {
            WorldRulesManagerMod.LOGGER.error("[WRM-AutoTest] Screenshot capture error", e);
        }
    }

    private ClientAutoTest() {}
}
