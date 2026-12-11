package de.larsensmods.jeispawns;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod(Constants.MOD_ID)
public class JEISpawnsForge {

    public JEISpawnsForge(IEventBus eventBus) {
        JEISpawns.preInit();
        JEISpawns.init();
    }

    @EventBusSubscriber
    public static class ServerStartHandlerGameBus {
        @SubscribeEvent
        public static void onServerStarted(ServerStartedEvent event){
            event.getServer().registryAccess().lookup(Registries.BIOME).ifPresent(registry -> JEISpawns.buildData(registry, event.getServer()));
        }
    }
}