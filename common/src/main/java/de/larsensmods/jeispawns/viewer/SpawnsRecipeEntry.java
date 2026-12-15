package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.loot.LootUtils;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPool;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPoolEntryContainer;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import de.larsensmods.ddrvpcore.api.viewer.IRecipeEntry;
import de.larsensmods.ddrvpcore.api.viewer.ui.SlotWidget;
import de.larsensmods.jeispawns.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3i;

import java.util.*;
import java.util.stream.Collectors;

public class SpawnsRecipeEntry implements IRecipeEntry {

    private final Map<ResourceKey<Biome>, MobCategory> spawnBiomes = new HashMap<>();
    private final Map<ResourceKey<Biome>, Vector3i> spawnData = new HashMap<>();
    private final EntityType<?> entityType;
    private final WrappedLootTable lootTable;

    public SpawnsRecipeEntry(EntityType<?> entityType, WrappedLootTable lootTable){
        this.entityType = entityType;
        this.lootTable = lootTable;
    }

    public void addSpawnBiome(ResourceKey<Biome> biomeResourceKey, MobCategory category, int min, int max, int weight){
        this.spawnBiomes.put(biomeResourceKey, category);
        this.spawnData.put(biomeResourceKey, new Vector3i(min, max, weight));
    }

    public EntityType<?> getEntityType() {
        return entityType;
    }

    public List<SlotWidget> buildOutputWidgets(int x, int y){
        List<SlotWidget> widgets = new ArrayList<>();

        HolderLookup.Provider lookupProvider = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.registryAccess() : null;
        if(lookupProvider == null){
            Constants.LOG.warn("No access to level, cannot build loot item slots");
            return List.of();
        }

        for(WrappedLootPool pool : lootTable.pools()){
            Holder<ContextIntProvider> rolls = pool.rolls(lookupProvider);
            Holder<ContextFloatProvider> bonusRolls = pool.bonusRolls(lookupProvider);
            Optional<Holder<LootItemCondition>> poolCondition = pool.condition(lookupProvider);
            Optional<Holder<LootItemFunction>> poolModifier = pool.modifier(lookupProvider);
            for(WrappedLootPoolEntryContainer entry : pool.entries()){
                Optional<Holder<LootItemCondition>> entryCondition = pool.condition(lookupProvider);
                Optional<Holder<LootItemFunction>> entryModifier = pool.modifier(lookupProvider);
                List<Holder<Item>> items = LootUtils.getAllPossibleItems(entry);

                SlotWidget widget = new SlotWidget(x + widgets.size() * 18, y)
                        .addStacks(items.stream().map(Holder::value).map(Item::getDefaultInstance).toList())
                        .addTooltip(Component.literal("PoolCondition: " + (poolCondition.map(holder -> holder.value().getClass().getName()).orElse("none"))))
                        .addTooltip(Component.literal("PoolModifier: " + (poolModifier.map(holder -> holder.value().getClass().getName()).orElse("none"))))
                        .addTooltip(Component.literal("EntryCondition: " + (entryCondition.map(holder -> holder.value().getClass().getName()).orElse("none"))))
                        .addTooltip(Component.literal("EntryModifier: " + (entryModifier.map(holder -> holder.value().getClass().getName()).orElse("none"))))
                        .setOutput();

                widgets.add(widget);
            }
        }

        return widgets;
    }

    @Override
    public @NotNull Identifier category() {
        return SpawnsCategory.SPAWNS_CATEGORY;
    }

    @Override
    public @NotNull List<ItemLike> inputStacks() {
        Optional<Holder<Item>> spawnEgg = SpawnEggItem.byId(entityType);
        return spawnEgg.<List<ItemLike>>map(itemHolder -> List.of(itemHolder.value())).orElseGet(List::of);
    }

    @Override
    public @NotNull List<ItemLike> resultStacks() {
        return LootUtils.getAllPossibleItems(lootTable).stream().map(Holder::value).collect(Collectors.toList());
    }
}
