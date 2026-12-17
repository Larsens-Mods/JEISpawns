package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.viewer.ICategory;
import de.larsensmods.ddrvpcore.api.viewer.ui.*;
import de.larsensmods.jeispawns.Constants;
import de.larsensmods.jeispawns.gui.BiomeListScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SpawnsCategory implements ICategory<SpawnsRecipeEntry> {

    public static final Identifier SPAWNS_CATEGORY = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "spawns_category");

    @Override
    public @NotNull Identifier categoryIdentifier() {
        return SPAWNS_CATEGORY;
    }

    @Override
    public @NotNull Class<SpawnsRecipeEntry> contentClass() {
        return SpawnsRecipeEntry.class;
    }

    @Override
    public @NotNull Component categoryTitle() {
        return Component.translatable("jeispawns.title");
    }

    @Override
    public @NotNull ItemLike categoryIconItem() {
        return Items.SPAWNER;
    }

    @Override
    public int getWidth() {
        return 156;
    }

    @Override
    public int getHeight() {
        return 100;
    }

    @Override
    public List<IRecipeWidget> setupEntry(SpawnsRecipeEntry entry) {
        List<IRecipeWidget> widgets = new ArrayList<>();

        widgets.add(new LabelWidget(4, 4, entry.getEntityType().getDescription()));

        Optional<Holder<Item>> spawnEgg = SpawnEggItem.byId(entry.getEntityType());
        spawnEgg.ifPresent(itemHolder -> widgets.add(new SlotWidget(4, 16).addStacks(itemHolder.value().getDefaultInstance()).setInput()));

        widgets.add(new EntityWidget(24, 12, entry.getEntityType()).setSize(64, 64).setScale(calcScale(entry.getEntityType().getDimensions().height())));

        List<SlotWidget> outputSlots = entry.buildOutputWidgets(6, 76);

        widgets.addAll(outputSlots);
        for(int i = outputSlots.size(); i < 8; i++){
            widgets.add(new SlotWidget(6 + 18 * i, 76).setOutput());
        }

        widgets.add(new LabelWidget(90, 24, Component.translatable("jeispawns.recipelist.spawns_in")));
        widgets.add(new ButtonWidget(90, 36, 56, 16, Component.translatable("jeispawns.recipelist.n_biomes", entry.getBiomeCount())).setOnClick(button -> {
            Screen currentScreen = Minecraft.getInstance().gui.screen();
            Minecraft.getInstance().setScreenAndShow(
                    new BiomeListScreen(entry, currentScreen)
            );
        }));

        return widgets;
    }

    private int calcScale(float height){
        if(height <= 0.75f){
            return 40;
        }else if(height <= 1.25f){
            return 35;
        }else if(height <= 1.75f){
            return 30;
        }else if(height <= 2.25f){
            return 25;
        }else if(height <= 2.75f){
            return 20;
        }else if(height <= 3.25f){
            return 15;
        }else if(height <= 3.75f){
            return 10;
        }else{
            return 5;
        }
    }
}
