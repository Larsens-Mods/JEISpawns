package de.larsensmods.jeispawns.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import de.larsensmods.ddrvpcore.Constants;
import de.larsensmods.ddrvpcore.api.data.IDataObject;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.LenientJsonParser;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;

import java.util.*;

public class MobSpawnData implements IDataObject<MobSpawnData> {

    public static final MobSpawnData EMPTY = new MobSpawnData();

    private final Map<ResourceKey<Biome>, Map<MobCategory, List<MobSpawnEntry>>> entries = new HashMap<>();
    private final Map<EntityType<?>, EntityLootEntry> lootTypes = new HashMap<>();

    public boolean addEntry(ResourceKey<Biome> biome, MobCategory category, MobSpawnEntry entry){
        if(!this.entries.containsKey(biome)) {
            this.entries.put(biome, new HashMap<>());
        }
        if(!this.entries.get(biome).containsKey(category)) {
            this.entries.get(biome).put(category, new ArrayList<>());
        }
        this.entries.get(biome).get(category).add(entry);

        return !lootTypes.containsKey(entry.type);
    }

    public void addLoot(EntityLootEntry lootEntry){
        lootTypes.put(lootEntry.type, lootEntry);
    }

    public Map<ResourceKey<Biome>, Map<MobCategory, List<MobSpawnEntry>>> getEntries() {
        return entries;
    }

    public Map<EntityType<?>, EntityLootEntry> getLootTypes() {
        return lootTypes;
    }

    @Override
    public String objectName() {
        return "mob_data";
    }

    @Override
    public void writeTo(FriendlyByteBuf buffer) {
        List<EntityType<?>> typeList = new ArrayList<>();

        //Write to temporary buffer so that the entity types can be read first later
        FriendlyByteBuf entryBuf = new FriendlyByteBuf(Unpooled.buffer());
        entryBuf.writeInt(entries.size());
        entries.forEach((biome, categoryMap) -> {
            entryBuf.writeResourceKey(biome);
            entryBuf.writeInt(categoryMap.size());
            categoryMap.forEach((category, spawnEntries) -> {
                entryBuf.writeInt(category.ordinal());
                entryBuf.writeInt(spawnEntries.size());
                spawnEntries.forEach(entry -> {
                    if (!typeList.contains(entry.type)) {
                        typeList.add(entry.type);
                    }
                    entryBuf.writeInt(typeList.indexOf(entry.type));
                    entryBuf.writeInt(entry.minCount);
                    entryBuf.writeInt(entry.maxCount);
                    entryBuf.writeInt(entry.weight);
                });
            });
        });

        if(typeList.size() != lootTypes.size()){
            Constants.LOG.warn("Mismatch between type list and loot types: {} types but {} loot types", typeList.size(), lootTypes.size());
        }

        //REAL BUFFER WRITES START HERE
        buffer.writeInt(lootTypes.size());
        lootTypes.forEach((entityType, lootEntry) -> {
            buffer.writeInt(typeList.contains(entityType) ? typeList.indexOf(entityType) : -1);
            buffer.writeJsonWithCodec(EntityType.CODEC, entityType);
            lootEntry.wrappedTable.writeTo(buffer);
        });

        //Write temporary buffer to real buffer
        buffer.writeBytes(entryBuf);
    }

    @Override
    public MobSpawnData readFrom(FriendlyByteBuf buffer) {
        MobSpawnData result = new MobSpawnData();

        Map<Integer, EntityLootEntry> typeLootMap = new HashMap<>();

        //Read Loot and EntityType block first
        int lootTypeSize = buffer.readInt();
        for(int i = 0; i < lootTypeSize; i++){
            int bufferIndex = buffer.readInt();
            EntityType<?> entityType = buffer.readLenientJsonWithCodec(EntityType.CODEC);

            WrappedLootTable lootTable = WrappedLootTable.readFrom(buffer);
            EntityLootEntry lootEntry = new EntityLootEntry(entityType, lootTable);

            typeLootMap.put(bufferIndex, lootEntry);
            result.addLoot(lootEntry);

            Constants.LOG.info("Read {} with {} loot pools", entityType.getDescriptionId(), lootTable.pools().size());
        }

        //Read BiomeMap (written to temp buffer) second
        int entrySize = buffer.readInt();
        for(int i = 0; i < entrySize; i++){
            ResourceKey<Biome> biome = buffer.readResourceKey(Registries.BIOME);
            int categoryCount = buffer.readInt();
            for(int j = 0; j < categoryCount; j++){
                MobCategory category = MobCategory.values()[buffer.readInt()];
                int spawnEntryLength = buffer.readInt();
                for(int k = 0; k < spawnEntryLength; k++){
                    int typeIndex = buffer.readInt();
                    int minCount = buffer.readInt();
                    int maxCount = buffer.readInt();
                    int weight = buffer.readInt();
                    if(!typeLootMap.containsKey(typeIndex)){
                        Constants.LOG.error("Type Loot Map does not contain index {}, skipping", typeIndex);
                        continue;
                    }
                    result.addEntry(biome, category, new MobSpawnEntry(typeLootMap.get(typeIndex).type, minCount, maxCount, weight));
                }
            }
        }
        return result;
    }

    public record MobSpawnEntry(EntityType<?> type, int minCount, int maxCount, int weight) {}

    public record EntityLootEntry(EntityType<?> type, WrappedLootTable wrappedTable) {}

}
