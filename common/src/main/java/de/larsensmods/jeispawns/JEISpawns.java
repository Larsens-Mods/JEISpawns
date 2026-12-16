package de.larsensmods.jeispawns;

import de.larsensmods.ddrvpcore.api.cache.DataCache;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPool;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPoolEntryContainer;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import de.larsensmods.ddrvpcore.api.networking.Channels;
import de.larsensmods.ddrvpcore.api.viewer.ViewerPluginRegistry;
import de.larsensmods.ddrvpcore.mixin.*;
import de.larsensmods.jeispawns.client.ClientDataStore;
import de.larsensmods.jeispawns.data.MobSpawnData;
import de.larsensmods.jeispawns.networking.SpawnsChannel;
import de.larsensmods.jeispawns.viewer.JEISpawnsViewerPlugin;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.minecraft.world.level.storage.loot.predicates.CompositeLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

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

            //printTableWrapDebug(entityType, dropTable, lootTable, lookupProvider);
        }

        return new MobSpawnData.EntityLootEntry(entityType, lootTable);
    }

    public static void printTableWrapDebug(EntityType<?> entityType, LootTable original, WrappedLootTable wrapped, HolderLookup.Provider lookupProvider){
        if(entityType.getDescriptionId().equalsIgnoreCase(EntityTypes.ZOMBIE.getDescriptionId())){
            Constants.LOG.info("ANALYSING ZOMBIE:");
            List<LootPool> originalPools = ((LootTableAccessor) original).ddrvpc$pools();
            List<WrappedLootPool> wrappedPools = wrapped.pools();
            Constants.LOG.info(" - Pools: {}/{}", originalPools.size(), wrappedPools.size());
            for(int i = 0; i < Math.min(originalPools.size(), wrappedPools.size()); i++){
                LootPool originalPool = originalPools.get(i);
                WrappedLootPool wrappedPool = wrappedPools.get(i);

                Optional<Holder<LootItemCondition>> originalConditionOptional = ((LootPoolAccessor) originalPool).ddrvpc$condition();
                Optional<Holder<LootItemCondition>> wrappedConditionOptional = wrappedPool.condition(lookupProvider);

                Optional<Holder<LootItemFunction>> originalFunctionOptional = ((LootPoolAccessor) originalPool).ddrvpc$modifier();
                Optional<Holder<LootItemFunction>> wrappedFunctionOptional = wrappedPool.modifier(lookupProvider);

                List<LootPoolEntryContainer> originalEntries = ((LootPoolAccessor) originalPool).ddrvpc$entries();
                List<WrappedLootPoolEntryContainer> wrappedEntries = wrappedPool.entries();

                Constants.LOG.info(" - - HasCondition: {}/{}, HasFunction: {}/{}, EntryCount: {}/{}", originalConditionOptional.isPresent(), wrappedConditionOptional.isPresent(), originalFunctionOptional.isPresent(), wrappedFunctionOptional.isPresent(), originalEntries.size(), wrappedEntries.size());
                if(originalConditionOptional.isPresent() && wrappedConditionOptional.isPresent()){
                    LootItemCondition originalCondition = originalConditionOptional.get().value();
                    LootItemCondition wrappedCondition = wrappedConditionOptional.get().value();
                    printConditionComparison(originalCondition, wrappedCondition, " - - - ");
                }
                if(originalFunctionOptional.isPresent() && wrappedFunctionOptional.isPresent()){
                    LootItemFunction originalFunction = originalFunctionOptional.get().value();
                    LootItemFunction wrappedFunction = wrappedFunctionOptional.get().value();
                    printFunctionComparison(originalFunction, wrappedFunction, " - - - ");
                }

                for(int j = 0; j < Math.min(originalEntries.size(), wrappedEntries.size()); j++){
                    LootPoolEntryContainer originalEntry = originalEntries.get(j);
                    WrappedLootPoolEntryContainer wrappedEntry = wrappedEntries.get(j);
                    Constants.LOG.info(" - - - Entry Type {}/{}", originalEntry.getClass().getName(), wrappedEntry.getClass().getName());

                    originalConditionOptional = ((LootPoolEntryContainerAccessor) originalEntry).ddrvpc$condition();
                    wrappedConditionOptional = wrappedEntry.condition(lookupProvider);

                    originalFunctionOptional = ((LootPoolEntryContainerAccessor) originalEntry).ddrvpc$modifier();
                    wrappedFunctionOptional = wrappedEntry.modifier(lookupProvider);

                    Constants.LOG.info(" - - - - HasCondition: {}/{}, HasFunction: {}/{}", originalConditionOptional.isPresent(), wrappedConditionOptional.isPresent(), originalFunctionOptional.isPresent(), wrappedFunctionOptional.isPresent());
                    if(originalConditionOptional.isPresent() && wrappedConditionOptional.isPresent()){
                        LootItemCondition originalCondition = originalConditionOptional.get().value();
                        LootItemCondition wrappedCondition = wrappedConditionOptional.get().value();
                        printConditionComparison(originalCondition, wrappedCondition, " - - - - - ");
                    }
                    if(originalFunctionOptional.isPresent() && wrappedFunctionOptional.isPresent()){
                        LootItemFunction originalFunction = originalFunctionOptional.get().value();
                        LootItemFunction wrappedFunction = wrappedFunctionOptional.get().value();
                        printFunctionComparison(originalFunction, wrappedFunction, " - - - - - ");
                    }
                }
            }
        }
    }

    private static void printConditionComparison(LootItemCondition originalCondition, LootItemCondition wrappedCondition, String prefix){
        Constants.LOG.info(prefix + "Condition Types: {}/{}", originalCondition.getClass().getName(), wrappedCondition.getClass().getName());
        if(originalCondition instanceof CompositeLootItemCondition originalComposite && wrappedCondition instanceof CompositeLootItemCondition wrappedComposite){
            HolderSet<LootItemCondition> originalTerms = ((CompositeLootItemConditionAccessor) originalComposite).ddrvpc$terms();
            HolderSet<LootItemCondition> wrappedTerms = ((CompositeLootItemConditionAccessor) wrappedComposite).ddrvpc$terms();
            Constants.LOG.info(prefix + "- Term Count: {}/{}", originalTerms.size(), wrappedTerms.size());
            Constants.LOG.info(prefix + "- - Original Terms:");
            originalTerms.forEach(termHolder -> {
                Constants.LOG.info(prefix + "- - - {}", termHolder.value().getClass().getName());
            });
            Constants.LOG.info(prefix + "- - Wrapped Terms:");
            wrappedTerms.forEach(termHolder -> {
                Constants.LOG.info(prefix + "- - - {}", termHolder.value().getClass().getName());
            });
        }
    }

    private static void printFunctionComparison(LootItemFunction originalFunction, LootItemFunction wrappedFunction, String prefix){
        Constants.LOG.info(prefix + "Function Types: {}/{}", originalFunction.getClass().getName(), wrappedFunction.getClass().getName());
        if(originalFunction instanceof SequenceFunction originalSequence && wrappedFunction instanceof SequenceFunction wrappedSequence){
            HolderSet<LootItemFunction> originalFunctions = ((SequenceFunctionAccessor) originalSequence).ddrvpc$functions();
            HolderSet<LootItemFunction> wrappedFunctions = ((SequenceFunctionAccessor) wrappedSequence).ddrvpc$functions();
            Constants.LOG.info(prefix + "- Function Count: {}/{}", originalFunctions.size(), wrappedFunctions.size());
            Constants.LOG.info(prefix + "- - Original Functions:");
            originalFunctions.forEach(funcHolder -> {
                Constants.LOG.info(prefix + "- - - {}", funcHolder.value().getClass().getName());
            });
            Constants.LOG.info(prefix + "- - Wrapped Functions:");
            wrappedFunctions.forEach(funcHolder -> {
                Constants.LOG.info(prefix + "- - - {}", funcHolder.value().getClass().getName());
            });
        }
    }
}