package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.viewer.ICategoryRegistration;
import de.larsensmods.ddrvpcore.api.viewer.IRecipeEntryRegistration;
import de.larsensmods.ddrvpcore.api.viewer.IViewerPlugin;
import de.larsensmods.jeispawns.Constants;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public class JEISpawnsViewerPlugin implements IViewerPlugin {
    @Override
    public @NotNull Identifier pluginIdentifier() {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "spawns");
    }

    @Override
    public void registerCategories(@NotNull ICategoryRegistration registration) {
        registration.registerCategory(new SpawnsCategory());
    }

    @Override
    public void registerRecipeEntries(@NotNull IRecipeEntryRegistration registration) {
        registration.addRecipeEntry(new SpawnsRecipeEntry());
    }
}
