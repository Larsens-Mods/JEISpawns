package de.larsensmods.jeispawns.data;

import de.larsensmods.ddrvpcore.api.data.IDataObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MobSpawnData implements IDataObject<MobSpawnData> {

    public static final MobSpawnData EMPTY = new MobSpawnData();

    public Map<ResourceKey<Biome>, Map<MobCategory, List<EntityType<?>>>> data = new HashMap<>();

    @Override
    public String objectName() {
        return "mob_data";
    }

    @Override
    public void writeTo(FriendlyByteBuf buffer) {
        buffer.writeInt(data.size());
        data.forEach((key, value) -> {
            buffer.writeResourceKey(key);
            buffer.writeInt(value.size());
            value.forEach((category, typeList) -> {
                buffer.writeInt(category.ordinal());
                buffer.writeInt(typeList.size());
                typeList.forEach(entityType -> {
                    buffer.writeJsonWithCodec(EntityType.CODEC, entityType);
                });
            });
        });
    }

    @Override
    public MobSpawnData readFrom(FriendlyByteBuf buffer) {
        MobSpawnData result = new MobSpawnData();
        int size = buffer.readInt();
        for(int i = 0; i < size; i++){
            ResourceKey<Biome> biomeKey = buffer.readResourceKey(Registries.BIOME);
            Map<MobCategory, List<EntityType<?>>> mobCatData = new HashMap<>();
            int categories = buffer.readInt();
            for(int j = 0; j < categories; j++){
                MobCategory category = MobCategory.values()[buffer.readInt()];
                List<EntityType<?>> types = new ArrayList<>();
                int listSize = buffer.readInt();
                for(int k = 0; k < listSize; k++){
                    EntityType<?> type = buffer.readLenientJsonWithCodec(EntityType.CODEC);
                    types.add(type);
                }
                mobCatData.put(category, types);
            }
            result.data.put(biomeKey, mobCatData);
        }
        return result;
    }

}
