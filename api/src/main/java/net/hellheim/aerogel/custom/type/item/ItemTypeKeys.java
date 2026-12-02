package net.hellheim.aerogel.custom.type.item;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.item.ItemType;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.object.TypedKey;

/**
 * Contains {@link TypedKey context keys} used for {@link ItemTypeBuilder} by builtin {@link ItemTypeArchetype}s.
 */
public final class ItemTypeKeys {
	
	/**
	 * @see ItemType#block()
	 */
	public static final TypedKey<BlockType> BLOCK = TypedKey.of(Aerogel.key("block"), BlockType.class);
	
	/**
	 * @see ItemType#container()
	 */
	public static final TypedKey<ItemType> CONTAINER = TypedKey.of(Aerogel.key("container"), ItemType.class);
	
	/**
	 * The {@link ResourceKey} the built {@link ItemType} will be registered with.
	 */
	public static final TypedKey<ResourceKey> ID = TypedKey.of(Aerogel.key("translation_key"), ResourceKey.class);
	
	private ItemTypeKeys() {
	}
}
