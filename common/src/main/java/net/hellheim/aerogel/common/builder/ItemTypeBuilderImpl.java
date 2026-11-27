package net.hellheim.aerogel.common.builder;

import org.spongepowered.api.item.ItemType;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.registry.DefaultedRegistryType;

import net.hellheim.aerogel.common.util.ItemTypeUtil;
import net.hellheim.aerogel.custom.type.item.ItemTypeArchetype;
import net.hellheim.aerogel.custom.type.item.ItemTypeBuilder;

public final class ItemTypeBuilderImpl
		extends CustomTypeBuilderImpl.TypeBasedWithData<ItemType, ItemStack, ItemTypeArchetype, ItemTypeBuilder>
		implements ItemTypeBuilder {
	
	public ItemTypeBuilderImpl() {
		this.reset();
	}
	
	@Override
	protected ItemTypeArchetype baseArchetype() {
		return ItemTypeUtil.Archetypes.DEFAULT;
	}
	
	@Override
	protected DefaultedRegistryType<ItemTypeArchetype> archetypeRegistry() {
		return ItemTypeArchetype.registry();
	}
	
	@Override
	protected ItemTypeArchetype extractArchetype(final ItemType value) {
		return ItemTypeArchetype.forType(value);
	}
	
	@Override
	protected void extractData(final ItemType value) {
		// Most data only registered for ItemStack (Should be fixed in Sponge to also support ItemType)
		this.addFrom(ItemStack.of(value));
	}
	
	@Override
	protected ItemType build0() {
		// TODO Pass behaviour
		return this.archetype.assembler().apply(this.data.asImmutableManipulator(), this.context, null);
	}
}
