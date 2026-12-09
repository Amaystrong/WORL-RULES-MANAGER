package com.amaystrong.worldrulesmanager;

import com.amaystrong.worldrulesmanager.client.ClientModEvents;
import com.amaystrong.worldrulesmanager.network.WrmNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(WorldRulesManagerMod.MODID)
public class WorldRulesManagerMod {

    public static final String MODID = "worldrulesmanager";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WorldRulesManagerMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientModEvents.register(modBus));
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(WrmNetwork::init);
        LOGGER.info("[WorldRulesManager] Initialized common network & server handlers.");
    }

    private void registerCommands(final RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        registerOpenCommand(dispatcher, "wrm");
        registerOpenCommand(dispatcher, "worldrules");
    }

    private void registerOpenCommand(CommandDispatcher<CommandSourceStack> dispatcher, String literal) {
        dispatcher.register(Commands.literal(literal).executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayer();
            if (player != null) {
                WrmNetwork.sendRulesToPlayer(player, true, 0);
                return 1;
            }
            ctx.getSource().sendSuccess(() -> Component.literal("World Rules Manager is active on this server."), false);
            return 1;
        }));
    }
}
