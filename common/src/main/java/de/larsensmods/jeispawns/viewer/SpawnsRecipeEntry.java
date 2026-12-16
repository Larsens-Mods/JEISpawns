package de.larsensmods.jeispawns.viewer;

import de.larsensmods.ddrvpcore.api.loot.LootUtils;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPool;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootPoolEntryContainer;
import de.larsensmods.ddrvpcore.api.loot.WrappedLootTable;
import de.larsensmods.ddrvpcore.api.util.NumberProviderUtils;
import de.larsensmods.ddrvpcore.api.viewer.IRecipeEntry;
import de.larsensmods.ddrvpcore.api.viewer.ui.SlotWidget;
import de.larsensmods.ddrvpcore.mixin.*;
import de.larsensmods.jeispawns.Constants;
import de.larsensmods.jeispawns.mixin.*;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.TagPredicate;
import net.minecraft.advancements.predicates.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.predicates.*;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3i;

import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public class SpawnsRecipeEntry implements IRecipeEntry {

    private final Map<ResourceKey<Biome>, MobCategory> spawnBiomes = new HashMap<>();
    private final Map<ResourceKey<Biome>, Vector3i> spawnData = new HashMap<>();
    private final EntityType<?> entityType;
    private final WrappedLootTable lootTable;

    public SpawnsRecipeEntry(EntityType<?> entityType, WrappedLootTable lootTable){
        this.entityType = entityType;
        this.lootTable = lootTable;
    }

    public void addSpawnBiome(ResourceKey<Biome> biomeResourceKey, MobCategory category, int min, int max, int weight){
        this.spawnBiomes.put(biomeResourceKey, category);
        this.spawnData.put(biomeResourceKey, new Vector3i(min, max, weight));
    }

    public EntityType<?> getEntityType() {
        return entityType;
    }

    public List<SlotWidget> buildOutputWidgets(int x, int y){
        List<SlotWidget> widgets = new ArrayList<>();

        HolderLookup.Provider lookupProvider = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.registryAccess() : null;
        if(lookupProvider == null){
            Constants.LOG.warn("No access to level, cannot build loot item slots");
            return List.of();
        }

        //printTableWrapDebug(entityType, lootTable, lookupProvider);

        for(WrappedLootPool pool : lootTable.pools()){
            Holder<ContextIntProvider> rolls = pool.rolls(lookupProvider);
            Holder<ContextFloatProvider> bonusRolls = pool.bonusRolls(lookupProvider);
            Optional<Holder<LootItemCondition>> poolCondition = pool.condition(lookupProvider);
            Optional<Holder<LootItemFunction>> poolModifier = pool.modifier(lookupProvider);

            float minChancePerEntry = NumberProviderUtils.minFromNumberProvider(rolls.value()) / (float) pool.entries().size();
            float maxChancePerEntry = NumberProviderUtils.maxFromNumberProvider(rolls.value()) / (float) pool.entries().size();
            boolean hasInverted = false;

            for(WrappedLootPoolEntryContainer entry : pool.entries()){
                Optional<Holder<LootItemCondition>> entryCondition = entry.condition(lookupProvider);
                Optional<Holder<LootItemFunction>> entryModifier = entry.modifier(lookupProvider);
                List<Holder<Item>> items = LootUtils.getAllPossibleItems(entry);

                Set<Holder<LootItemCondition>> applicableConditions = new HashSet<>();
                if(poolCondition.isPresent() && poolCondition.get().value() instanceof CompositeLootItemCondition compositeCondition){
                    LootUtils.unwrapCompositeCondition(compositeCondition).forEach(applicableConditions::add);
                }else {
                    poolCondition.ifPresent(applicableConditions::add);
                }
                if(entryCondition.isPresent() && entryCondition.get().value() instanceof CompositeLootItemCondition compositeCondition){
                    LootUtils.unwrapCompositeCondition(compositeCondition).forEach(applicableConditions::add);
                } else {
                    entryCondition.ifPresent(applicableConditions::add);
                }

                Set<Holder<LootItemFunction>> applicableFunctions = new HashSet<>();
                if(poolModifier.isPresent() && poolModifier.get().value() instanceof SequenceFunction sequence){
                    LootUtils.unwrapSequenceFunction(sequence).forEach(applicableFunctions::add);
                }else {
                    poolModifier.ifPresent(applicableFunctions::add);
                }
                if(entryModifier.isPresent() && entryModifier.get().value() instanceof SequenceFunction sequence){
                    LootUtils.unwrapSequenceFunction(sequence).forEach(applicableFunctions::add);
                }else {
                    entryModifier.ifPresent(applicableFunctions::add);
                }

                List<Component> tooltip = new ArrayList<>();

                float baseChance = 1.0f, lootingBase = 1.0f, lootingIncreaseLevel = 0.0f;
                int minDrops = 1, maxDrops = 1;

                Set<Holder<LootItemCondition>> invertedConditions = new HashSet<>();

                for(Holder<LootItemCondition> condition : applicableConditions){
                    if(condition.value() instanceof InvertedLootItemCondition(Holder<LootItemCondition> term)){
                        invertedConditions.add(term);
                    }else if(condition.value() instanceof LootItemRandomChanceWithEnchantedBonusCondition(float unenchantedChance, LevelBasedValue enchantedChance, Holder<Enchantment> enchantment)){
                        baseChance = unenchantedChance;
                        if(enchantment.is(Enchantments.LOOTING)){
                            if(enchantedChance instanceof LevelBasedValue.Linear(float base, float perLevelAboveFirst)){
                                lootingBase = base;
                                lootingIncreaseLevel = perLevelAboveFirst;
                            }else{
                                Constants.LOG.warn("Enchantment Chance is not linear for {}, it is {}", this.entityType.getDescriptionId(), enchantedChance.getClass().getName());
                            }
                        }else{
                            Constants.LOG.warn("Enchantment Bonus is not looting for {}, it is {}", this.entityType.getDescriptionId(), enchantment.value().getClass().getName());
                        }
                    }else if(condition.value() instanceof LootItemKilledByPlayerCondition playerKill){
                        tooltip.add(Component.literal("Killed by Players"));
                    }else if(condition.value() instanceof LootItemEntityPropertyCondition(Optional<EntityPredicate> predicate1, LootContext.EntityTarget entityTarget)){
                        predicate1.ifPresent(entityPredicate -> ((EntityPredicateAccessor) (Object) entityPredicate).jeispawns$parts().forEach((_, subPredicate) -> {
                            if (subPredicate instanceof VehiclePredicate(EntityPredicate vehicle)) {
                                ((EntityPredicateAccessor) (Object) vehicle).jeispawns$parts().forEach((_, pred) -> {
                                    if (pred instanceof EntityTypePredicate(HolderSet<EntityType<?>> types)) {
                                        types.forEach(holder -> {
                                            if(entityTarget == LootContext.EntityTarget.THIS) {
                                                tooltip.add(Component.literal("Riding ").append(holder.value().getDescription()));
                                            }else{
                                                Constants.LOG.warn("Unhandled entityTarget (Vehicle) for {}: {}", this.entityType.getDescriptionId(), entityTarget.toString());
                                            }
                                        });
                                    } else {
                                        Constants.LOG.warn("Unhandled EntityTypePredicate (EntityPropertyCondition inner) for {}: {}", this.entityType.getDescriptionId(), subPredicate.getClass().getName());
                                    }
                                });
                            } else if(subPredicate instanceof EntityTypePredicate(HolderSet<EntityType<?>> types)) {
                                types.forEach(holder -> {
                                    if(entityTarget == LootContext.EntityTarget.ATTACKER){
                                        tooltip.add(Component.literal("Attacked by ").append(holder.value().getDescription()));
                                    }else{
                                        Constants.LOG.warn("Unhandled entityTarget (EntityType) for {}: {}", this.entityType.getDescriptionId(), entityTarget.toString());
                                    }
                                });
                            } else if(subPredicate instanceof CubeMobPredicate(MinMaxBounds.Ints size)) {
                                int minSize = size.bounds().min().orElse(-1);
                                int maxSize = size.bounds().max().orElse(-1);
                                if(minSize != maxSize){
                                    if(minSize != -1){
                                        if(maxSize != -1){
                                            tooltip.add(Component.literal("Size " + minSize + " - " + maxSize));
                                        }else{
                                            tooltip.add(Component.literal("Size " + minSize));
                                        }
                                    }else if(maxSize != -1){
                                        tooltip.add(Component.literal("Size " + maxSize));
                                    }
                                }else{
                                    if(minSize != -1){
                                        tooltip.add(Component.literal("Size " + minSize));
                                    }
                                }
                            } else if(subPredicate instanceof EntityFlagsPredicate(Optional<Boolean> isOnGround, Optional<Boolean> isOnFire, Optional<Boolean> isCrouching, Optional<Boolean> isSprinting, Optional<Boolean> isSwimming, Optional<Boolean> isFlying, Optional<Boolean> isBaby, Optional<Boolean> isInWater, Optional<Boolean> isFallFlying)) {
                                if(isOnFire.isPresent() && isOnFire.get()){
                                    tooltip.add(Component.literal("Burning"));
                                }
                                if(isBaby.isPresent() && isBaby.get()){
                                    tooltip.add(Component.literal("Baby"));
                                }
                            } else {
                                Constants.LOG.warn("Unhandled EntityTypePredicate (EntityPropertyCondition outer) for {}: {}", this.entityType.getDescriptionId(), subPredicate.getClass().getName());
                            }
                        }));
                    }else if(condition.value() instanceof LootItemRandomChanceCondition(Holder<ContextFloatProvider> chance)){
                        float minChance = NumberProviderUtils.minFromNumberProvider(chance.value());
                        float maxChance = NumberProviderUtils.maxFromNumberProvider(chance.value());
                        if(minChance != maxChance){
                            Constants.LOG.warn("Loot chance is not constant, from {} to {}", minChance, maxChance);
                        }
                        baseChance = maxChance;
                        lootingBase = maxChance;
                    }else if(condition.value() instanceof DamageSourceCondition(Optional<DamageSourcePredicate> predicate)){
                        if(predicate.isPresent() && predicate.get().directEntity().isPresent()){
                            EntityPredicate entityPredicate = predicate.get().directEntity().get();
                            ((EntityPredicateAccessor) (Object) entityPredicate).jeispawns$parts().forEach((_, subPredicate) -> {
                                if(subPredicate instanceof EntityTypePredicate(HolderSet<EntityType<?>> types)){
                                    types.forEach(holder -> {
                                        tooltip.add(Component.literal("Directly killed by ").append(holder.value().getDescription()));
                                    });
                                }else{
                                    Constants.LOG.warn("Unhandled EntityTypePredicate (DamageSourceCondition) direct for {}: {}", this.entityType.getDescriptionId(), subPredicate.getClass().getName());
                                }
                            });
                        }else if(predicate.isPresent() && predicate.get().sourceEntity().isPresent()){
                            EntityPredicate entityPredicate = predicate.get().sourceEntity().get();
                            ((EntityPredicateAccessor) (Object) entityPredicate).jeispawns$parts().forEach((_, subPredicate) -> {
                                if(subPredicate instanceof EntityTypePredicate(HolderSet<EntityType<?>> types)){
                                    types.forEach(holder -> {
                                        tooltip.add(Component.literal("Killed by ").append(holder.value().getDescription()));
                                    });
                                }else if(subPredicate instanceof EntityExactDataComponentsPredicate(DataComponentExactPredicate exactPredicate)){
                                    ((DataComponentExactPredicateAccessor) (Object) exactPredicate).jeispawns$expectedComponents().forEach(component -> {
                                        if(component.type() == DataComponents.FROG_VARIANT){
                                            Holder<FrogVariant> variantHolder = (Holder<FrogVariant>) component.value();
                                            variantHolder.unwrap().ifLeft(key -> {
                                                tooltip.add(Component.literal("Frog Variant: " + key.identifier().toString()));
                                            }).ifRight(variant -> {
                                                Minecraft.getInstance().level.registryAccess().lookup(Registries.FROG_VARIANT).ifPresentOrElse(registry -> {
                                                    Optional<ResourceKey<FrogVariant>> keyOpt = registry.getResourceKey(variant);
                                                    keyOpt.ifPresent(key -> {
                                                        tooltip.add(Component.literal("Frog Variant: " + key.identifier().toString()));
                                                    });
                                                }, () -> Constants.LOG.error("Unable to access FrogVariant registry"));
                                            });
                                        }
                                    });
                                }else{
                                    Constants.LOG.warn("Unhandled EntityTypePredicate (DamageSourceCondition) source for {}: {}", this.entityType.getDescriptionId(), subPredicate.getClass().getName());
                                }
                            });
                        }else if(predicate.isPresent() && !predicate.get().tags().isEmpty()){
                            AtomicBoolean lightningOnly = new AtomicBoolean(false);
                            for(TagPredicate<DamageType> tagPredicate : predicate.get().tags()){
                                if(tagPredicate.expected() && tagPredicate.tag().size() >= 1){
                                    tagPredicate.tag().forEach(holder -> {
                                        if(holder.is(DamageTypeTags.IS_LIGHTNING)) {
                                            lightningOnly.set(true);
                                        }
                                    });
                                }
                            }
                            if(lightningOnly.get()){
                                tooltip.add(Component.literal("Killed through lightning"));
                            }
                        }
                    }else{
                        Constants.LOG.warn("Unhandled LootItemCondition type for {}: {}", this.entityType.getDescriptionId(), condition.value().getClass().getName());
                    }
                }

                for(Holder<LootItemCondition> inverted : invertedConditions){
                    if(inverted.value() instanceof DamageSourceCondition(Optional<DamageSourcePredicate> predicate)){
                        if(predicate.isPresent() && predicate.get().sourceEntity().isPresent()){
                            EntityPredicate entityPredicate = predicate.get().sourceEntity().get();
                            ((EntityPredicateAccessor) (Object) entityPredicate).jeispawns$parts().forEach((_, subPredicate) -> {
                                if(subPredicate instanceof EntityTypePredicate(HolderSet<EntityType<?>> types)){
                                    types.forEach(holder -> {
                                        tooltip.add(Component.literal("Not killed by ").append(holder.value().getDescription()));
                                    });
                                }else{
                                    Constants.LOG.warn("Unhandled inverted EntityTypePredicate (DamageSourceCondition) for {}: {}", this.entityType.getDescriptionId(), subPredicate.getClass().getName());
                                }
                            });
                        }
                    }else{
                        Constants.LOG.warn("Unhandled inverted LootItemCondition type for {}: {}", this.entityType.getDescriptionId(), inverted.value().getClass().getName());
                    }
                }

                hasInverted = hasInverted || !invertedConditions.isEmpty();

                float minIncreasePerLootingLevel = 0f, maxIncreasePerLootingLevel = 0f;
                Holder<Potion> potion = null;
                boolean canSmelt = false;

                for(Holder<LootItemFunction> function : applicableFunctions){
                    if(function.value() instanceof SetItemCountFunction countFunction){
                        ContextIntProvider count = ((SetItemCountFunctionAccessor) countFunction).jeispawns$count().value();
                        minDrops = NumberProviderUtils.minFromNumberProvider(count);
                        maxDrops = NumberProviderUtils.maxFromNumberProvider(count);
                    }else if(function.value() instanceof EnchantedCountIncreaseFunction enchantIncreaseFunction){
                        if(((EnchantedCountIncreaseFunctionAccessor) enchantIncreaseFunction).jeispawns$enchantment().is(Enchantments.LOOTING)){
                            ContextFloatProvider count = ((EnchantedCountIncreaseFunctionAccessor) enchantIncreaseFunction).jeispawns$count().value();
                            minIncreasePerLootingLevel = NumberProviderUtils.minFromNumberProvider(count);
                            maxIncreasePerLootingLevel = NumberProviderUtils.maxFromNumberProvider(count);
                        }else{
                            Constants.LOG.warn("Enchantment Count is not looting for {}, it is {}", this.entityType.getDescriptionId(), ((EnchantedCountIncreaseFunctionAccessor) enchantIncreaseFunction).jeispawns$enchantment().value().getClass().getName());
                        }
                    }else if(function.value() instanceof SmeltItemFunction smeltFunction){
                        tooltip.add(Component.literal("Smelts when burning"));
                        canSmelt = true; //TODO: Potentially more fine grained?
                    }else if(function.value() instanceof SetPotionFunction setPotionFunction){
                        potion = ((SetPotionFunctionAccessor) setPotionFunction).jeispawns$potion();
                    }else{
                        Constants.LOG.warn("Unhandled LootItemFunction type for {}: {}", this.entityType.getDescriptionId(), function.value().getClass().getName());
                    }
                }

                DecimalFormat percentFormat = new DecimalFormat("0.#%");

                if(minDrops != 1 || maxDrops != 1){
                    if(minDrops != maxDrops){
                        tooltip.add(Component.literal(minDrops + " - " + maxDrops + " items"));
                    }else{
                        tooltip.add(Component.literal(minDrops + " items"));
                    }
                }
                if(minIncreasePerLootingLevel != maxIncreasePerLootingLevel){
                    tooltip.add(Component.literal("Looting: +" + minIncreasePerLootingLevel + " - +" + maxIncreasePerLootingLevel + " per level"));
                }else if(minIncreasePerLootingLevel != 0f){
                    tooltip.add(Component.literal("Looting: +" + minIncreasePerLootingLevel + " per level"));
                }
                if(baseChance != 1.0f){
                    tooltip.add(Component.literal(percentFormat.format(baseChance)));
                }
                if(lootingBase != baseChance || lootingIncreaseLevel != 0.0f){
                    tooltip.add(Component.literal("Looting: " + percentFormat.format(lootingBase) + " + " + percentFormat.format(lootingIncreaseLevel) + " per level"));
                }

                if((minChancePerEntry != 1 || maxChancePerEntry != 1) && !hasInverted){
                    if(minChancePerEntry != maxChancePerEntry){
                        tooltip.add(Component.literal("Entry Chance: " + percentFormat.format(minChancePerEntry) + " - " + percentFormat.format(maxChancePerEntry)));
                    }else{
                        tooltip.add(Component.literal("Entry Chance: " + percentFormat.format(minChancePerEntry)));
                    }
                }

                List<ItemStack> stacks = new ArrayList<>();
                for(Holder<Item> rawItem : items){
                    Item item = rawItem.value();
                    ItemStack stack = null;
                    if(potion != null) {
                        if (item instanceof PotionItem potionItem) {
                            stack = new ItemStack(potionItem);
                            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
                        } else if (item instanceof ThrowablePotionItem throwablePotionItem) {
                            stack = new ItemStack(throwablePotionItem);
                            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
                        } else if (item instanceof TippedArrowItem tippedArrowItem) {
                            stack = new ItemStack(tippedArrowItem);
                            stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
                        }
                    }
                    if(stack == null){
                        stack = item.getDefaultInstance();
                    }
                    stacks.add(stack);
                }

                SlotWidget widget = new SlotWidget(x + widgets.size() * 18, y)
                        .addStacks(stacks)
                        .addTooltip(tooltip)
                        .setOutput();

                widgets.add(widget);
            }
        }

        return widgets;
    }

    public static void printTableWrapDebug(EntityType<?> entityType, WrappedLootTable wrapped, HolderLookup.Provider lookupProvider){
        if(entityType.getDescriptionId().equalsIgnoreCase(EntityTypes.ZOMBIE.getDescriptionId())){
            Constants.LOG.info("ANALYSING ZOMBIE:");
            List<WrappedLootPool> wrappedPools = wrapped.pools();
            Constants.LOG.info(" - Pools: {}", wrappedPools.size());
            for(int i = 0; i < wrappedPools.size(); i++){
                WrappedLootPool wrappedPool = wrappedPools.get(i);

                Optional<Holder<LootItemCondition>> wrappedConditionOptional = wrappedPool.condition(lookupProvider);

                Optional<Holder<LootItemFunction>> wrappedFunctionOptional = wrappedPool.modifier(lookupProvider);

                List<WrappedLootPoolEntryContainer> wrappedEntries = wrappedPool.entries();

                Constants.LOG.info(" - - HasCondition: {}, HasFunction: {}, EntryCount: {}", wrappedConditionOptional.isPresent(), wrappedFunctionOptional.isPresent(), wrappedEntries.size());
                if(wrappedConditionOptional.isPresent()){
                    LootItemCondition wrappedCondition = wrappedConditionOptional.get().value();
                    printConditionComparison( wrappedCondition, " - - - ");
                }
                if(wrappedFunctionOptional.isPresent()){
                    LootItemFunction wrappedFunction = wrappedFunctionOptional.get().value();
                    printFunctionComparison(wrappedFunction, " - - - ");
                }

                for(int j = 0; j < wrappedEntries.size(); j++){
                    WrappedLootPoolEntryContainer wrappedEntry = wrappedEntries.get(j);
                    Constants.LOG.info(" - - - Entry Type {}", wrappedEntry.getClass().getName());

                    wrappedConditionOptional = wrappedEntry.condition(lookupProvider);

                    wrappedFunctionOptional = wrappedEntry.modifier(lookupProvider);

                    Constants.LOG.info(" - - - - HasCondition: {}, HasFunction: {}", wrappedConditionOptional.isPresent(), wrappedFunctionOptional.isPresent());
                    if(wrappedConditionOptional.isPresent()){
                        LootItemCondition wrappedCondition = wrappedConditionOptional.get().value();
                        printConditionComparison(wrappedCondition, " - - - - - ");
                    }
                    if(wrappedFunctionOptional.isPresent()){
                        LootItemFunction wrappedFunction = wrappedFunctionOptional.get().value();
                        printFunctionComparison(wrappedFunction, " - - - - - ");
                    }
                }
            }
        }
    }

    private static void printConditionComparison(LootItemCondition wrappedCondition, String prefix){
        Constants.LOG.info(prefix + "Condition Types: {}", wrappedCondition.getClass().getName());
        if(wrappedCondition instanceof CompositeLootItemCondition wrappedComposite){
            HolderSet<LootItemCondition> wrappedTerms = ((CompositeLootItemConditionAccessor) wrappedComposite).ddrvpc$terms();
            Constants.LOG.info(prefix + "- Term Count: {}", wrappedTerms.size());
            Constants.LOG.info(prefix + "- - Wrapped Terms:");
            wrappedTerms.forEach(termHolder -> {
                Constants.LOG.info(prefix + "- - - {}", termHolder.value().getClass().getName());
            });
        }
    }

    private static void printFunctionComparison(LootItemFunction wrappedFunction, String prefix){
        Constants.LOG.info(prefix + "Function Types: {}", wrappedFunction.getClass().getName());
        if(wrappedFunction instanceof SequenceFunction wrappedSequence){
            HolderSet<LootItemFunction> wrappedFunctions = ((SequenceFunctionAccessor) wrappedSequence).ddrvpc$functions();
            Constants.LOG.info(prefix + "- Function Count: {}", wrappedFunctions.size());
            Constants.LOG.info(prefix + "- - Wrapped Functions:");
            wrappedFunctions.forEach(funcHolder -> {
                Constants.LOG.info(prefix + "- - - {}", funcHolder.value().getClass().getName());
            });
        }
    }

    @Override
    public @NotNull Identifier category() {
        return SpawnsCategory.SPAWNS_CATEGORY;
    }

    @Override
    public @NotNull List<ItemLike> inputStacks() {
        Optional<Holder<Item>> spawnEgg = SpawnEggItem.byId(entityType);
        return spawnEgg.<List<ItemLike>>map(itemHolder -> List.of(itemHolder.value())).orElseGet(List::of);
    }

    @Override
    public @NotNull List<ItemLike> resultStacks() {
        return LootUtils.getAllPossibleItems(lootTable).stream().map(Holder::value).collect(Collectors.toList());
    }
}
