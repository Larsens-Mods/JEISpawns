package de.larsensmods.jeispawns.mixin;

import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.TypedDataComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(DataComponentExactPredicate.class)
public interface DataComponentExactPredicateAccessor {

    @Accessor("expectedComponents")
    List<TypedDataComponent<?>> jeispawns$expectedComponents();

}
