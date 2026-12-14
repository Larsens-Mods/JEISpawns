package de.larsensmods.jeispawns;

import de.larsensmods.ddrvpcore.api.cache.DataCache;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import de.larsensmods.ddrvpcore.api.networking.Channels;
import de.larsensmods.ddrvpcore.api.viewer.ViewerPluginRegistry;
import de.larsensmods.jeispawns.client.ClientDataStore;
import de.larsensmods.jeispawns.data.MobSpawnData;
import de.larsensmods.jeispawns.networking.SpawnsChannel;
import de.larsensmods.jeispawns.viewer.JEISpawnsViewerPlugin;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

public class JEISpawns {

    private static boolean loaded = false;

    public static void preInit() {
        Constants.LOG.info("PreInit");

        Channels.registerChannel(SpawnsChannel.INSTANCE);
        ViewerPluginRegistry.register(new JEISpawnsViewerPlugin());
    }

    public static void init() {
        Constants.LOG.info("The ID for diamonds is {}", BuiltInRegistries.ITEM.getKey(Items.DIAMOND));

        //TODO: Caching config check
        ClientDataStore.SPAWN_DATA = DataCache.readCache(MobSpawnData.EMPTY);
    }

    public static void buildData(Registry<Biome> biomeRegistry, MinecraftServer server){
        if(!loaded) {
            ReloadableServerRegistries.Holder lootRegistry = server.reloadableRegistries();
            HolderLookup.Provider lookupProvider = server.registryAccess();

            MobSpawnData mobSpawnData = new MobSpawnData();

            Constants.LOG.info("EVALUATING BIOMES SERVER:");
            biomeRegistry.entrySet().forEach(biomeEntry -> {
                ResourceKey<Biome> biomeKey = biomeEntry.getKey();
                Biome biome = biomeEntry.getValue();

                EnvironmentAttributeMap.@Nullable Entry<MobSpawnSettings, ?> entry = biome.getAttributes().get(EnvironmentAttributes.NATURAL_MOB_SPAWNS);
                MobSpawnSettings spawnSettings = entry != null ? entry.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS.defaultValue()) : EnvironmentAttributes.NATURAL_MOB_SPAWNS.defaultValue();

                Constants.LOG.info("Biome {}:", biomeKey.identifier());

                for(MobCategory cat : MobCategory.values()){
                    WeightedList<MobSpawnSettings.SpawnerData> data = spawnSettings.getMobsInCategory(cat);
                    if(data != null) {
                        Constants.LOG.info(" - Category {}:", cat.getName());
                        for (Weighted<MobSpawnSettings.SpawnerData> spawn : data.unwrap()) {
                            MobSpawnSettings.SpawnerData spawnData = spawn.value();
                            Constants.LOG.info("   - type {}; count {} to {}; weight {}", spawnData.type().getDescriptionId(), spawnData.count().minInclusive(), spawnData.count().maxInclusive(), spawn.weight());

                            if(mobSpawnData.addEntry(biomeKey, cat, buildEntry(spawnData.type(), spawnData.count().minInclusive(), spawnData.count().maxInclusive(), spawn.weight()))){
                                mobSpawnData.addLoot(buildLoot(spawnData.type(), lootRegistry, lookupProvider));
                            }
                        }
                    }
                }
            });

            SpawnsChannel.INSTANCE.setSpawnData(mobSpawnData);

            loaded = true;
        }
    }

    private static MobSpawnData.MobSpawnEntry buildEntry(EntityType<?> entityType, int minCount, int maxCount, int weight){
        return new MobSpawnData.MobSpawnEntry(entityType, minCount, maxCount, weight);
    }

    private static MobSpawnData.EntityLootEntry buildLoot(EntityType<?> entityType, ReloadableServerRegistries.Holder lootRegistry, HolderLookup.Provider lookupProvider){
        WrappedLootTable lootTable = WrappedLootTable.EMPTY;

        if(entityType.getDefaultLootTable().isPresent()){
            LootTable dropTable = lootRegistry.getLootTable(entityType.getDefaultLootTable().get());
            lootTable = WrappedLootTable.wrap(dropTable, lookupProvider);
            Constants.LOG.info("LOOT WRAPPING: {} pools for {}", lootTable.pools().size(), entityType.getDescriptionId());
        }

        return new MobSpawnData.EntityLootEntry(entityType, lootTable);
    }
}