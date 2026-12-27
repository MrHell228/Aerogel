package net.hellheim.aerogel.common.event.listener;

import java.io.File;
import java.io.FileReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import net.hellheim.aerogel.custom.type.entity.model.blockbench.ConvertedBlockBenchModel;
import net.hellheim.aerogel.custom.type.entity.model.blockbench.BlockBenchModel;
import net.hellheim.aerogel.custom.type.entity.model.type.CompositeEntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.DisplayEntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModels;
import net.hellheim.aerogel.custom.type.entity.model.type.SimpleEntityModel;
import net.hellheim.aerogel.resourcepack.item.ItemModel;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.apache.logging.log4j.Logger;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.block.BlockSoundGroup;
import org.spongepowered.api.data.DataRegistration;
import org.spongepowered.api.data.type.ItemActionType;
import org.spongepowered.api.effect.potion.PotionEffectTypes;
import org.spongepowered.api.entity.attribute.AttributeOperations;
import org.spongepowered.api.entity.attribute.type.AttributeTypes;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.Order;
import org.spongepowered.api.event.lifecycle.FreezeRegistryEvent;
import org.spongepowered.api.event.lifecycle.RegisterBuilderEvent;
import org.spongepowered.api.event.lifecycle.RegisterDataEvent;
import org.spongepowered.api.event.lifecycle.RegisterFactoryEvent;
import org.spongepowered.api.event.lifecycle.RegisterRegistryEvent;
import org.spongepowered.api.event.lifecycle.RegisterRegistryValueEvent;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.registry.RegistryType;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.common.data.provider.DataProviderRegistratorBuilder;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.AdventureCodecs;
import net.hellheim.aerogel.codec.list.ExtraCodecs;
import net.hellheim.aerogel.codec.list.StringRepresentableCodecs;
import net.hellheim.aerogel.common.AerogelPlugin;
import net.hellheim.aerogel.common.behavior.BehaviorManagerImpl;
import net.hellheim.aerogel.common.behavior.BlockStateDispatcherImpl;
import net.hellheim.aerogel.common.builder.AttributeBuilderImpl;
import net.hellheim.aerogel.common.builder.BlockHitResultBuilder;
import net.hellheim.aerogel.common.builder.BlockSoundGroupBuilderImpl;
import net.hellheim.aerogel.common.builder.BlockTypeBuilderImpl;
import net.hellheim.aerogel.common.builder.EntityTypeBuilderImpl;
import net.hellheim.aerogel.common.builder.ItemTypeBuilderImpl;
import net.hellheim.aerogel.common.codec.AdventureCodecsFactory;
import net.hellheim.aerogel.common.codec.AerogelCodecs;
import net.hellheim.aerogel.common.codec.ExtraCodecsFactory;
import net.hellheim.aerogel.common.codec.StringRepresentableCodecsFactory;
import net.hellheim.aerogel.common.event.listener.data.EquipmentData;
import net.hellheim.aerogel.common.factory.AttributeModifierTemplateFactory;
import net.hellheim.aerogel.common.factory.EffectUtilFactory;
import net.hellheim.aerogel.common.factory.HitResultFactory;
import net.hellheim.aerogel.common.factory.InteractionResultFactory;
import net.hellheim.aerogel.common.factory.PackFactory;
import net.hellheim.aerogel.common.factory.SignalOrientationFactory;
import net.hellheim.aerogel.common.factory.StatePropertiesFactory;
import net.hellheim.aerogel.common.factory.StatePropertyValueFactory;
import net.hellheim.aerogel.common.factory.SwingTypeFactory;
import net.hellheim.aerogel.common.util.BlockTypeUtil;
import net.hellheim.aerogel.common.util.Converter;
import net.hellheim.aerogel.common.util.CustomConsumeEffect;
import net.hellheim.aerogel.common.util.EntityTypeUtil;
import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.behavior.BehaviorManager;
import net.hellheim.aerogel.custom.behavior.util.HitResult;
import net.hellheim.aerogel.custom.behavior.util.InteractionResult;
import net.hellheim.aerogel.custom.behavior.util.SignalBias;
import net.hellheim.aerogel.custom.behavior.util.SignalOrientation;
import net.hellheim.aerogel.custom.behavior.util.SwingType;
import net.hellheim.aerogel.custom.type.ModeledCustomType;
import net.hellheim.aerogel.custom.type.block.BlockArchetypes;
import net.hellheim.aerogel.custom.type.block.BlockSoundGroupBuilder;
import net.hellheim.aerogel.custom.type.block.BlockStateDispatcher;
import net.hellheim.aerogel.custom.type.block.BlockTypeArchetype;
import net.hellheim.aerogel.custom.type.block.BlockTypeBuilder;
import net.hellheim.aerogel.custom.type.block.BlockTypeKeys;
import net.hellheim.aerogel.custom.type.block.ModeledBlock;
import net.hellheim.aerogel.custom.type.block.StateProperties;
import net.hellheim.aerogel.custom.type.entity.AttributeBuilder;
import net.hellheim.aerogel.custom.type.entity.EntityArchetypes;
import net.hellheim.aerogel.custom.type.entity.EntityTypeArchetype;
import net.hellheim.aerogel.custom.type.entity.EntityTypeBuilder;
import net.hellheim.aerogel.custom.type.entity.ModeledEntity;
import net.hellheim.aerogel.custom.type.item.CustomItemAction;
import net.hellheim.aerogel.custom.type.item.ItemArchetypes;
import net.hellheim.aerogel.custom.type.item.ItemTypeArchetype;
import net.hellheim.aerogel.custom.type.item.ItemTypeBuilder;
import net.hellheim.aerogel.custom.type.item.LoreProcessor;
import net.hellheim.aerogel.custom.type.item.LoreProvider;
import net.hellheim.aerogel.custom.type.item.ModeledItem;
import net.hellheim.aerogel.event.ModifyRegistryValueEvent;
import net.hellheim.aerogel.mixin.world.level.block.state.BlockBehaviourAccessor;
import net.hellheim.aerogel.object.AttributeModifierTemplate;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.block.BlockDefinition;
import net.hellheim.aerogel.resourcepack.block.StateOps;
import net.hellheim.aerogel.resourcepack.block.StatePropertyValue;
import net.hellheim.aerogel.resourcepack.equipment.EquipmentAsset;
import net.hellheim.aerogel.resourcepack.item.ItemDefinition;
import net.hellheim.aerogel.resourcepack.meta.PackFormat;
import net.hellheim.aerogel.util.EffectUtil;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class RegistryEventListener {
	
	private final Logger logger;
	private final File assetsToLoad;
	
	public RegistryEventListener(final Logger logger, final File assetsToLoad) {
		this.logger = logger;
		this.assetsToLoad = assetsToLoad;
	}
	
	@Listener
	public void registerFactories(final RegisterFactoryEvent event) {
		event.register(StatePropertyValue.Factory.class, new StatePropertyValueFactory());
		event.register(StateProperties.Factory.class, new StatePropertiesFactory());
		event.register(CustomItemAction.Factory.class, new CustomConsumeEffect.FactoryImpl());
		event.register(SwingType.Factory.class, new SwingTypeFactory());
		event.register(InteractionResult.Factory.class, new InteractionResultFactory());
		event.register(HitResult.Factory.class, new HitResultFactory());
		event.register(SignalOrientation.Factory.class, new SignalOrientationFactory());
		event.register(SignalBias.Factory.class, new SignalOrientationFactory.BiasFactory());
		event.register(EffectUtil.Factory.class, new EffectUtilFactory());
		event.register(AttributeModifierTemplate.Factory.class, new AttributeModifierTemplateFactory());
		event.register(BehaviorManager.class, new BehaviorManagerImpl());
		event.register(BlockStateDispatcher.class, new BlockStateDispatcherImpl());
		event.register(ExtraCodecs.Factory.class, new ExtraCodecsFactory());
		event.register(AdventureCodecs.Factory.class, new AdventureCodecsFactory());
		event.register(StringRepresentableCodecs.Factory.class, new StringRepresentableCodecsFactory());
		event.register(EntityTypeArchetype.Factory.class, new EntityTypeUtil.ContextFactory());
		event.register(PackFormat.Factory.class, new PackFactory());
	}
	
	@Listener
	public void registerBuilders(final RegisterBuilderEvent event) {
		event.register(HitResult.BlockHitResult.Builder.class, BlockHitResultBuilder::new);
		event.register(BlockSoundGroupBuilder.class, BlockSoundGroupBuilderImpl::new);
		event.register(EntityTypeBuilder.class, EntityTypeBuilderImpl::new);
		event.register(BlockTypeBuilder.class, BlockTypeBuilderImpl::new);
		event.register(ItemTypeBuilder.class, ItemTypeBuilderImpl::new);
		event.register(AttributeBuilder.class, AttributeBuilderImpl::new);
	}
	
	@Listener
	public void registerData(final RegisterDataEvent event) {
		event.register(DataRegistration.of(LoreProcessor.dataKey(), ItemStack.class));
		event.register(DataRegistration.of(LoreProvider.dataKey(), ItemStack.class));
		
		Sponge.dataManager().registerBuilder(LoreProcessor.class, LoreProcessor.dataBuilder());
		Sponge.dataManager().registerBuilder(LoreProvider.class, LoreProvider.dataBuilder());
		
		AerogelCodecs.bootstrap();
		
		new DataProviderRegistratorBuilder() {
			@Override
			protected void registerProviders() {
				EquipmentData.register(this.registrator);
				this.registrator
					.asImmutable(Block.class)
						.create(BlockTypeKeys.LOOT_TABLE)
							.get(v -> v.getLootTable()
								.map(net.minecraft.resources.ResourceKey::identifier)
								.map(Converter::asSponge)
								.orElse(null))
						.create(BlockTypeKeys.MAP_COLOR)
							.get(v -> Converter.asSponge(v.defaultMapColor()))
						.create(BlockTypeKeys.SPEED_FACTOR)
							.get(v -> (double) v.getSpeedFactor())
						.create(BlockTypeKeys.JUMP_FACTOR)
							.get(v -> (double) v.getJumpFactor())
						.create(BlockTypeKeys.FRICTION_FACTOR)
							.get(v -> (double) v.getFriction())
						.create(BlockTypeKeys.HAS_DYNAMIC_SHAPE)
							.get(Block::hasDynamicShape)
					
					.asImmutable(BlockBehaviourAccessor.class)
						.create(BlockTypeKeys.HAS_COLLISION)
							.get(BlockBehaviourAccessor::accessor$hasCollision)
					
					.asImmutable(BlockState.class)
						.create(BlockTypeKeys.REQUIRE_TOOL)
							.get(BlockBehaviour.BlockStateBase::requiresCorrectToolForDrops)
						.create(BlockTypeKeys.SOUND_GROUP)
							.get(v -> (BlockSoundGroup) v.getSoundType())
						.create(BlockTypeKeys.HAS_OCCLUSION)
							.get(BlockBehaviour.BlockStateBase::canOcclude)
						;
			}
		}.register();;
	}
	
	@Listener
	public void registerRegistries(final RegisterRegistryEvent.GameScoped event) {
		
		// ResourcePack-based registries
		
		event.register(EntityModel.registry().location(), true, () -> Map.of(
				EntityModels.COMPOSITE.location(), new CompositeEntityModel.Type(),
				EntityModels.DISPLAY.location(), new DisplayEntityModel.Type(),
				EntityModels.SIMPLE.location(), new SimpleEntityModel.Type()
				));
		event.register(ConvertedBlockBenchModel.registry().location(), true);
		event.register(RawAnimation.registry().location(), true);
		
		event.register(ModeledEntity.registry().location(), true);
		event.register(ModeledBlock.registry().location(), true);
		event.register(ModeledItem.registry().location(), true);
		event.register(Model.registry().location(), true);
		event.register(EquipmentAsset.registry().location(), true);
		event.register(BlockDefinition.registry().location(), true);
		event.register(ItemDefinition.registry().location(), true);
		
		// Other registries
		
		event.register(LoreProcessor.registry().location(), true, () -> Map.of(
				Aerogel.key("plain"), LoreProcessor.Plain.CODEC,
				Aerogel.key("apply_fallback_style"), LoreProcessor.ApplyFallbackStyle.CODEC,
				Aerogel.key("separated"), LoreProcessor.Separated.CODEC
				));
		
		event.register(LoreProvider.registry().location(), true, () -> Map.of(
				Aerogel.key("plain"), LoreProvider.Plain.CODEC
				));
		
		event.register(CustomItemAction.registry().location(), true);
		
		// Archetypes
		
		event.register(BlockTypeArchetype.registry().location(), true, $ -> {
			final Map<ResourceKey, BlockTypeArchetype> map = new HashMap<>();
			map.put(BlockArchetypes.DEFAULT.location(), BlockTypeUtil.Archetypes.DEFAULT);
			map.put(BlockArchetypes.SCAFFOLDING.location(), BlockTypeUtil.Archetypes.SCAFFOLDING);
			return map;
		});
		
		event.register(ItemTypeArchetype.registry().location(), true, $ -> {
			final Map<ResourceKey, ItemTypeArchetype> map = new HashMap<>();
			map.put(ItemArchetypes.BLOCK.location(), ItemTypeUtil.Archetypes.BLOCK);
			map.put(ItemArchetypes.BOW.location(), ItemTypeUtil.Archetypes.BOW);
			map.put(ItemArchetypes.CROWWBOW.location(), ItemTypeUtil.Archetypes.CROSSBOW);
			map.put(ItemArchetypes.DEFAULT.location(), ItemTypeUtil.Archetypes.DEFAULT);
			map.put(ItemArchetypes.FISHING_ROD.location(), ItemTypeUtil.Archetypes.FISHING_ROD);
			map.put(ItemArchetypes.SCAFFOLDING.location(), ItemTypeUtil.Archetypes.SCAFFOLDING);
			return map;
		});
		
		event.register(EntityTypeArchetype.registry().location(), true, $ -> {
			final Map<ResourceKey, EntityTypeArchetype> map = new HashMap<>();
			map.put(EntityArchetypes.ENTITY.location(), EntityTypeUtil.Archetypes.ENTITY);
			map.put(EntityArchetypes.LIVING.location(), EntityTypeUtil.Archetypes.LIVING);
			map.put(EntityArchetypes.AGENT.location(), EntityTypeUtil.Archetypes.AGENT);
			map.put(EntityArchetypes.PATHFINDER_AGENT.location(), EntityTypeUtil.Archetypes.PATHFINDER_AGENT);
			map.put(EntityArchetypes.MONSTER.location(), EntityTypeUtil.Archetypes.MONSTER);
			return map;
		});
	}
	
	@Listener
	public void registerRegistryValues(final RegisterRegistryValueEvent.GameScoped event) {
		
		event.registry(RegistryTypes.ITEM_ACTION_TYPE, ($, step) ->
			step.register(Aerogel.key("custom"), (ItemActionType) (Object) CustomConsumeEffect.TYPE));
		
		final var entityModels = EntityModel.registry();
		final var bbmodels = ConvertedBlockBenchModel.registry();
		final var modeledEntities = ModeledEntity.registry();
		final var modeledBlocks = ModeledBlock.registry();
		final var modeledItems = ModeledItem.registry();
		
		event.registry(bbmodels, (_, step) -> {
			this.loadRegistry(bbmodels, step, BlockBenchModel.CODEC, ConvertedBlockBenchModel::new, FileExtension.BBMODEL);
		}, entityModels);
		
		event.registry(modeledEntities, (_, step) -> {
			// TODO load from configs
		}, bbmodels);
		event.registry(modeledBlocks, (_, step) -> {
			// TODO load from configs
		}, bbmodels);
		event.registry(modeledItems, (_, step) -> {
			// TODO load from configs
		}, bbmodels);
		
		event.registry(Model.registry(), (_, step) -> {
			bbmodels.get().stream().forEach(model -> {
				step.register(model.flat().getFirst(), model.flat().getSecond());
				model.parts().forEach(step::register);
			});
			
			modeledEntities.get().stream().forEach(entity ->
					entity.models().forEach(step::register));
			
			modeledBlocks.get().stream().forEach(block ->
					block.models().forEach(step::register));
			
			modeledItems.get().stream().forEach(item ->
					item.models().forEach(step::register));
		}, bbmodels, modeledEntities, modeledBlocks, modeledItems);
		
		event.registry(RawAnimation.registry(), (_, step) -> {
			bbmodels.get().stream().forEach(model ->
					model.animations().forEach(step::register));
		}, bbmodels);
		
		event.registry(BlockDefinition.registry(), (_, step) ->
			BlockStateEventListener.fireEvents(event.game(), event.cause(), this.logger)
					.entrySet().stream()
					.collect(Collectors.groupingBy(e -> e.getKey().type()))
					.forEach((blockType, entries) -> {
						final ResourceKey blockKey = blockType.key(RegistryTypes.BLOCK_TYPE);
						BlockDefinition model = this.decode(
								ops -> StateOps.of(ops, blockType),
								BlockDefinition.CODEC,
								BlockDefinition.registry(),
								blockKey
								).getOrThrow(RuntimeException::new);
						
						for (final var entry : entries) {
							model = model.expandWith(entry.getKey(), entry.getValue());
						}
						
						step.register(blockKey, model);
					}),
			modeledBlocks, RegistryTypes.BLOCK_TYPE);
		
		event.registry(ItemDefinition.registry(), (_, step) -> {
			modeledItems.get().streamEntries().forEach(e -> step.register(e.key(), e.value().definition()));
			
			bbmodels.get().stream().forEach(model -> {
				step.register(model.key(), ItemModel.simple(model.flat().getFirst()).asDefinition());
				model.parts().keySet().forEach(key ->
						step.register(key, ItemModel.simple(key).asDefinition()));
			});
		}, modeledItems, bbmodels, RegistryTypes.ITEM_TYPE);
	}
	
	// SpongeVanilla freezes built-in registries before the modeled registries.
	// Copy entries after plugins register them while the built-ins are still writable.
	@Listener(order = Order.LAST)
	public void registerModeledTypes(final RegisterRegistryValueEvent.GameScoped event) {
		registerTypes(event, ModeledEntity.registry(), RegistryTypes.ENTITY_TYPE);
		registerTypes(event, ModeledBlock.registry(), RegistryTypes.BLOCK_TYPE);
		registerTypes(event, ModeledItem.registry(), RegistryTypes.ITEM_TYPE);
	}

	private static <T, M extends ModeledCustomType<T>> void registerTypes(
			final RegisterRegistryValueEvent event, final RegistryType<M> models, final RegistryType<T> types
	) {
		event.registry(types, (holder, step) -> holder.registry(models).streamEntries()
				.forEach(entry -> step.register(entry.key(), entry.value().type())));
	}

	@Listener
	public void freezeRegistries(final FreezeRegistryEvent.Post.GameScoped event) {
		EntityEventListener.fireEvents(event.game(), event.cause());
	}
	
	@Listener(order = Order.PRE)
	public void modifyPotionEffects(final ModifyRegistryValueEvent.ModifyPotionEffect event) {
		// Use attributes to emulate how vanilla affects mining speed when those effects are present.
		if (AerogelPlugin.customMiningEnabled()) {
			List.of(PotionEffectTypes.HASTE, PotionEffectTypes.CONDUIT_POWER).forEach(digSpeedEffect -> {
				event.effect(digSpeedEffect).attributes(map -> map.put(
						AttributeTypes.BLOCK_BREAK_SPEED.get(),
						AttributeModifierTemplate.of(
								Aerogel.key("effect.dig_speed"),
								AttributeOperations.MULTIPLY_TOTAL,
								+0.2D)));
			});
			
			event.effect(PotionEffectTypes.MINING_FATIGUE).attributes(map -> map.put(
					AttributeTypes.BLOCK_BREAK_SPEED.get(),
					AttributeModifierTemplate.of(
							Aerogel.key("effect.mining_fatigue"),
							AttributeOperations.MULTIPLY_TOTAL,
							amplifier -> switch (amplifier) {
								case 0 ->  -1 + 0.3D;
								case 1 ->  -1 + 0.09D;
								case 2 ->  -1 + 0.0027D;
								default -> -1 + 8.1E-4D;
							})));
		}
	}
	
	/* TODO Is this needed?
	private <T> DataResult<T> decode(
		final Codec<T> codec, final RegistryType<T> registry, final ResourceKey key
	) {
		return this.decode(UnaryOperator.identity(), codec, registry, key);
	}
	*/
	
	private <T> DataResult<T> decode(
		final UnaryOperator<DynamicOps<JsonElement>> opsModifier,
		final Codec<T> codec, final RegistryType<T> registry, final ResourceKey key
	) {
		File file = this.file(registry, key, ".json");
		if (!file.exists() || !file.isFile()) {
			return DataResult.error(() -> "Could not find asset file " + file.getPath());
		}
		
		try {
			final JsonReader reader = new JsonReader(new FileReader(file));
			final JsonObject json = AerogelPlugin.GSON.fromJson(reader, JsonObject.class);
			return codec.decode(opsModifier.apply(JsonOps.INSTANCE), json).map(Pair::getFirst);
		} catch (final Exception e) {
			return DataResult.error(e::getMessage);
		}
	}
	
	private File file(
		final RegistryType<?> registry, final ResourceKey key, final String suffix
	) {
		final char separator = File.separatorChar;
		return new File(this.assetsToLoad,
				key.namespace() + separator +
				registry.location().value().replace('/', separator) + separator + 
				key.value().replace('/', separator) + suffix
				);
	}
	
	private <T, C> void loadRegistry(
			final RegistryType<T> registry,
			final RegisterRegistryValueEvent.RegistryStep<T> step,
			Codec<C> codec, final BiFunction<ResourceKey, C, T> valueMapper,
			final FileExtension extension
	) {
		codec = ExtraCodecs.catchDecoderException(codec);
		final File[] namespaces = this.assetsToLoad.listFiles();
		if (namespaces == null) {
			return;
		}
		for (final File namespaceDir : namespaces) {
			final File registryDir = new File(namespaceDir, registry.location().value());
			if (!registryDir.exists() || !registryDir.isDirectory()) {
				continue;
			}
			
			final String namespace = namespaceDir.getName();
			this.loadRegistryRecursive(registryDir, namespace, "", step, codec, valueMapper, extension);
		}
	}
	
	private <T, C> void loadRegistryRecursive(
			final File dir, final String namespace, final String prefix,
			final RegisterRegistryValueEvent.RegistryStep<T> step,
			final Codec<C> codec, final BiFunction<ResourceKey, C, T> valueMapper,
			final FileExtension extension
	) {
		final String ext = "." + extension.name().toLowerCase();
		for (final File file : dir.listFiles()) {
			final String fileName = file.getName();
			if (file.isDirectory()) {
				this.loadRegistryRecursive(file, namespace, prefix + file.getName() + "/", step, codec, valueMapper, extension);
				continue;
			} else if (!file.isFile() || !fileName.endsWith(ext)) {
				continue;
			}
			
			final String valueName = fileName.substring(0, fileName.lastIndexOf(ext));
			try {
				final ResourceKey valueKey = ResourceKey.of(namespace, valueName);
				final JsonReader reader = new JsonReader(new FileReader(file));
				final JsonObject json = AerogelPlugin.GSON.fromJson(reader, JsonObject.class);
				final T value = codec.decode(JsonOps.INSTANCE, json)
						.map(Pair::getFirst)
						.map(codecValue -> valueMapper.apply(valueKey, codecValue))
						.getOrThrow();
				step.register(valueKey, value);
			} catch (final Exception e) {
				this.logger.catching(new RuntimeException(
						"Failed to load registry value at path: " + file.getAbsolutePath(), e));
			}
		}
	}
	
	private enum FileExtension {
		JSON,
		BBMODEL
	}
}
