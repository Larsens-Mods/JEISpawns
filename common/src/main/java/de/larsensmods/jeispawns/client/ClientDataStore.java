package de.larsensmods.jeispawns.client;

import de.larsensmods.ddrvpcore.api.cache.DataCache;
import de.larsensmods.jeispawns.Constants;
import de.larsensmods.jeispawns.data.MobSpawnData;

public class ClientDataStore {

    public static MobSpawnData SPAWN_DATA = null;

    public static void storeSpawnData(MobSpawnData data){
        SPAWN_DATA = data;
        DataCache.writeCache(data);

        Constants.LOG.info("LIST BIOME DATA CLIENT:");
        data.getEntries().forEach((biome, catList) -> {
            Constants.LOG.info("Biome {}:", biome.identifier());
            catList.forEach((category, types) -> {
                Constants.LOG.info(" - Category {}:", category.getName());
                types.forEach(type -> {
                    Constants.LOG.info("   - {} with count {} to {} and weight {}", type.type().getDescriptionId(), type.minCount(), type.maxCount(), type.weight());
                });
            });
        });
        Constants.LOG.info("LOOT DATA:");
        data.getLootTypes().forEach(((entityType, lootEntry) -> {
            Constants.LOG.info(" - {} found with a table with {} pools", entityType.getDescriptionId(), lootEntry.wrappedTable().pools().size());
        }));
    }

}
