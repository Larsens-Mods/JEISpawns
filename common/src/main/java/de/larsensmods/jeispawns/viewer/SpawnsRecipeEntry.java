package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.viewer.IRecipeEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpawnsRecipeEntry implements IRecipeEntry {
    @Override
    public @NotNull Identifier category() {
        return SpawnsCategory.SPAWNS_CATEGORY;
    }

    @Override
    public @NotNull List<ItemLike> inputStacks() {
        return List.of(Items.EGG);
    }

    @Override
    public @NotNull List<ItemLike> resultStacks() {
        return List.of(Items.FEATHER);
    }
}
