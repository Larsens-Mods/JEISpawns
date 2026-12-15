package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import de.larsensmods.ddrvpcore.api.viewer.ICategoryRegistration;
import de.larsensmods.ddrvpcore.api.viewer.IRecipeEntryRegistration;
import de.larsensmods.ddrvpcore.api.viewer.IViewerPlugin;
import de.larsensmods.jeispawns.Constants;
import de.larsensmods.jeispawns.client.ClientDataStore;
import de.larsensmods.jeispawns.data.MobSpawnData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class JEISpawnsViewerPlugin implements IViewerPlugin {
    @Override
    public @NotNull Identifier pluginIdentifier() {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "spawns");
    }

    @Override
    public void registerCategories(@NotNull ICategoryRegistration registration) {
        registration.registerCategory(new SpawnsCategory());
    }

    @Override
    public void registerRecipeEntries(@NotNull IRecipeEntryRegistration registration) {
        MobSpawnData spawnData = ClientDataStore.SPAWN_DATA;
        if(spawnData != null) {
            Map<EntityType<?>, SpawnsRecipeEntry> entries = new HashMap<>();
            spawnData.getLootTypes().forEach(((entityType, lootEntry) -> {
                entries.put(entityType, new SpawnsRecipeEntry(entityType, lootEntry.wrappedTable()));
            }));
            spawnData.getEntries().forEach((biome, catList) -> {
                catList.forEach(((category, mobSpawnEntries) -> {
                    mobSpawnEntries.forEach(entry -> {
                        if(!entries.containsKey(entry.type())){
                            entries.put(entry.type(), new SpawnsRecipeEntry(entry.type(), WrappedLootTable.EMPTY));
                            Constants.LOG.warn("Found no loot table for {}, using empty", entry.type());
                        }
                        entries.get(entry.type()).addSpawnBiome(biome, category, entry.minCount(), entry.maxCount(), entry.weight());
                    });
                }));
            });
            entries.forEach((_, entry) -> registration.addRecipeEntry(entry));
        }else{
            Constants.LOG.warn("Could not register spawn recipes, SPAWN_DATA is null");
        }
    }
}
