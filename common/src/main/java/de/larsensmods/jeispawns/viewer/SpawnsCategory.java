package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.viewer.ICategory;
import de.larsensmods.ddrvpcore.api.viewer.ui.IRecipeWidget;
import de.larsensmods.ddrvpcore.api.viewer.ui.LabelWidget;
import de.larsensmods.ddrvpcore.api.viewer.ui.SlotWidget;
import de.larsensmods.jeispawns.Constants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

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
        return 64;
    }

    @Override
    public int getHeight() {
        return 64;
    }

    @Override
    public List<IRecipeWidget> setupEntry(SpawnsRecipeEntry entry) {
        List<IRecipeWidget> widgets = new ArrayList<>();

        widgets.add(new SlotWidget(2, 2).addStacks(Items.EGG.getDefaultInstance()).setInput());
        widgets.add(new SlotWidget(34, 2).addStacks(Items.FEATHER.getDefaultInstance()).setOutput());

        widgets.add(new LabelWidget(2, 34, Component.literal("Text")));

        return widgets;
    }
}
