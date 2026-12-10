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
        data.data.forEach((biome, catList) -> {
            Constants.LOG.info("Biome {}:", biome.identifier());
            catList.forEach((category, types) -> {
                Constants.LOG.info(" - Category {}:", category.getName());
                types.forEach(type -> {
                    Constants.LOG.info("   - {}", type.getDescriptionId());
                });
            });
        });
    }

}
