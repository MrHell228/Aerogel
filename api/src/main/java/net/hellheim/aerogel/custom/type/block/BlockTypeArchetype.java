package net.hellheim.aerogel.custom.type.block;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.data.value.ValueContainer;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.registry.Registry;
import org.spongepowered.api.util.annotation.CatalogedBy;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.custom.behavior.BehaviorCallbackHolder;
import net.hellheim.aerogel.custom.type.CustomTypeArchetype;
import net.hellheim.aerogel.function.TriFunction;
import net.hellheim.aerogel.object.TypedKey;
import net.hellheim.aerogel.object.TypedKeyMap;

/**
 * {@link CustomTypeArchetype} of {@link BlockType} used for {@link BlockTypeBuilder}.
 */
@CatalogedBy(BlockArchetypes.class)
public record BlockTypeArchetype(
		Optional<BlockTypeArchetype> parent,
		Class<?> baseClass,
		Set<TypedKey<?>> requiredKeys,
		BiConsumer<BlockType, TypedKeyMap.Mutable> contextExtractor,
		TriFunction<ValueContainer, TypedKeyMap, BehaviorCallbackHolder<BlockType>, BlockType> assembler
		) implements CustomTypeArchetype.TypeBased<BlockType, BlockState, BlockTypeArchetype> {
	
	public BlockTypeArchetype(
		final Optional<BlockTypeArchetype> parent,
		final Class<?> baseClass,
		final Set<TypedKey<?>> requiredKeys,
		final BiConsumer<BlockType, TypedKeyMap.Mutable> contextExtractor,
		final TriFunction<ValueContainer, TypedKeyMap, BehaviorCallbackHolder<BlockType>, BlockType> assembler
	) {
		CustomTypeArchetype.validate(BlockType.class, baseClass, parent);
		this.parent = parent;
		this.baseClass = baseClass;
		this.requiredKeys = Objects.requireNonNull(requiredKeys, "requiredKeys");
		this.contextExtractor = Objects.requireNonNull(contextExtractor, "contextExtractor");
		this.assembler = Objects.requireNonNull(assembler, "assembler");
	}
	
	public static DefaultedRegistryType<BlockTypeArchetype> registry() {
		return Aerogel.Registries.BLOCK_TYPE_ARCHETYPE;
	}
	
	/**
	 * @param block The {@link BlockType}
	 * @return The most appropriate known {@link BlockTypeArchetype}
	 * @see CustomTypeArchetype#forType(Registry, TypeBased, Object)
	 */
	public static BlockTypeArchetype forType(final BlockType block) {
		return CustomTypeArchetype.forType(BlockArchetypes.registry(), BlockArchetypes.DEFAULT.get(), block);
	}
	
	@SuppressWarnings("unchecked")
	public static <I> BlockTypeArchetype of(
		final Optional<BlockTypeArchetype> parent,
		final Class<I> baseClass,
		final Set<TypedKey<?>> requiredKeys,
		final BiConsumer<I, TypedKeyMap.Mutable> contextExtractor,
		final TriFunction<ValueContainer, TypedKeyMap, BehaviorCallbackHolder<BlockType>, I> assembler
	) {
		return new BlockTypeArchetype(
				parent, baseClass, requiredKeys,
				(item, context) -> contextExtractor.accept((I) item, context),
				(data, context, behavior) -> (BlockType) assembler.apply(data, context, behavior)
				);
	}
}
