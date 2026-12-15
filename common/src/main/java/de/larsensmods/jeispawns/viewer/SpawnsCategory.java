package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.viewer.ICategory;
import de.larsensmods.ddrvpcore.api.viewer.ui.EntityWidget;
import de.larsensmods.ddrvpcore.api.viewer.ui.IRecipeWidget;
import de.larsensmods.ddrvpcore.api.viewer.ui.LabelWidget;
import de.larsensmods.ddrvpcore.api.viewer.ui.SlotWidget;
import de.larsensmods.jeispawns.Constants;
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
        return Component.literal("ViewerSpawns");
    }

    @Override
    public @NotNull ItemLike categoryIconItem() {
        return Items.TRIAL_SPAWNER;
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
