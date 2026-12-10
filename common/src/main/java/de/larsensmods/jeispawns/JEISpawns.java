package de.larsensmods.jeispawns;

import de.larsensmods.ddrvpcore.api.cache.DataCache;
import de.larsensmods.ddrvpcore.api.networking.Channels;
import de.larsensmods.jeispawns.client.ClientDataStore;
import de.larsensmods.jeispawns.data.MobSpawnData;
import de.larsensmods.jeispawns.networking.SpawnsChannel;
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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JEISpawns {

    private static boolean loaded = false;

    public static void init() {
        Constants.LOG.info("The ID for diamonds is {}", BuiltInRegistries.ITEM.getKey(Items.DIAMOND));

        Channels.registerChannel(SpawnsChannel.INSTANCE);

        //TODO: Caching config check
        ClientDataStore.SPAWN_DATA = DataCache.readCache(MobSpawnData.EMPTY);
    }

    public static void buildData(Registry<Biome> biomeRegistry, MinecraftServer server){
        if(!loaded) {
            ReloadableServerRegistries.Holder lootRegistry = server.reloadableRegistries();

            MobSpawnData mobSpawnData = new MobSpawnData();

            Constants.LOG.info("EVALUATING BIOMES SERVER:");
            biomeRegistry.entrySet().forEach(biomeEntry -> {
                ResourceKey<Biome> biomeKey = biomeEntry.getKey();
                Biome biome = biomeEntry.getValue();

                EnvironmentAttributeMap.@Nullable Entry<MobSpawnSettings, ?> entry = biome.getAttributes().get(EnvironmentAttributes.NATURAL_MOB_SPAWNS);
                MobSpawnSettings spawnSettings = entry != null ? entry.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS.defaultValue()) : EnvironmentAttributes.NATURAL_MOB_SPAWNS.defaultValue();

                Constants.LOG.info("Biome {}:", biomeKey.identifier());
                Map<MobCategory, List<EntityType<?>>> types = new HashMap<>();
                mobSpawnData.data.put(biomeKey, types);

                //TODO: Evaluate
                for(MobCategory cat : MobCategory.values()){
                    WeightedList<MobSpawnSettings.SpawnerData> data = spawnSettings.getMobsInCategory(cat);
                    if(data != null) {
                        Constants.LOG.info(" - Category {}:", cat.getName());
                        List<EntityType<?>> entityTypes = new ArrayList<>();
                        types.put(cat, entityTypes);
                        for (Weighted<MobSpawnSettings.SpawnerData> spawn : data.unwrap()) {
                            MobSpawnSettings.SpawnerData spawnData = spawn.value();
                            Constants.LOG.info("   - type {}; count {} to {}; weight {}", spawnData.type().getDescriptionId(), spawnData.count().minInclusive(), spawnData.count().maxInclusive(), spawn.weight());
                            entityTypes.add(spawnData.type());
                        }
                    }
                }
            });

            SpawnsChannel.INSTANCE.setSpawnData(mobSpawnData);

            loaded = true;
        }
    }
}