package de.larsensmods.jeispawns.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EnchantedCountIncreaseFunction.class)
public interface EnchantedCountIncreaseFunctionAccessor {

    @Accessor("enchantment")
    Holder<Enchantment> jeispawns$enchantment();

    @Accessor("count")
    Holder<ContextFloatProvider> jeispawns$count();

}
