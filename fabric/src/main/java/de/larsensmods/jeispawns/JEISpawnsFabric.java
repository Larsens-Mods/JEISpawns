package de.larsensmods.jeispawns;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.core.registries.Registries;

public class JEISpawnsFabric implements ModInitializer, PreLaunchEntrypoint {

    @Override
    public void onInitialize() {
        JEISpawns.init();

        ServerLevelEvents.LOAD.register((server, level) ->
                level.registryAccess().lookup(Registries.BIOME).ifPresent(registry -> JEISpawns.buildData(registry, server)));
    }

    @Override
    public void onPreLaunch() {
        JEISpawns.preInit();
    }
}
