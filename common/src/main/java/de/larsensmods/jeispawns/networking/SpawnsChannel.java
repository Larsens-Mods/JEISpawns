package de.larsensmods.jeispawns.networking;

import de.larsensmods.ddrvpcore.Constants;
import de.larsensmods.ddrvpcore.api.networking.Channel;
import de.larsensmods.jeispawns.client.ClientDataStore;
import de.larsensmods.jeispawns.data.MobSpawnData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;

public class SpawnsChannel extends Channel {

    public static final Identifier IDENTIFIER = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "spawns_sync");

    public static final SpawnsChannel INSTANCE = new SpawnsChannel(IDENTIFIER);

    private MobSpawnData mobSpawnData = null;

    private SpawnsChannel(Identifier identifier) {
        super(identifier);
    }

    public void setSpawnData(MobSpawnData data){
        mobSpawnData = data;
    }

    @Override
    public void receivedData(FriendlyByteBuf data) {
        try{
            MobSpawnData receivedData = MobSpawnData.EMPTY.readFrom(data);
            ClientDataStore.storeSpawnData(receivedData);
            Constants.LOG.info("Received and stored data on spawns_sync");
        }catch (Exception e){
            Constants.LOG.error("Could not parse data received on spawns_sync", e);
        }
    }

    @Override
    public void supplyDataTo(FriendlyByteBuf byteBuf) {
        if(mobSpawnData != null){
            mobSpawnData.writeTo(byteBuf);
            Constants.LOG.info("Written mob spawn data");
        }
    }
}
