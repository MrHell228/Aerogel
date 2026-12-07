package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.EntityTypes;
import org.spongepowered.api.item.ItemTypes;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.item.inventory.ItemStackLike;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.api.util.Nameable;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.custom.type.entity.EntityDisplayType;
import net.hellheim.aerogel.util.EntityUtil;

public class BBModel {
	
	private Group root;
	
	public static abstract class Element implements Nameable {
		
		protected final String name;
		protected final boolean defaultVisibility;
		
		protected Element(final Builder<?, ?> builder) {
			this.name = builder.name;
			this.defaultVisibility = builder.defaultVisibility;
		}
		
		@Override
		public String name() {
			return this.name;
		}
		
		public boolean defaultVisibility() {
			return this.defaultVisibility;
		}
		
		protected static abstract class Builder<E extends Element, B extends Builder<E, B>> implements org.spongepowered.api.util.Builder<E, B> {
			
			protected String name;
			protected boolean defaultVisibility;
			
			public Builder() {
				this.reset();
			}
			
			protected B cast() {
				return (B) this;
			}
			
			public B name(final String name) {
				this.name = Objects.requireNonNull(name, "name");
				return this.cast();
			}
			
			public B defaultVisibility(final boolean defaultVisibility) {
				this.defaultVisibility = defaultVisibility;
				return this.cast();
			}
			
			@Override
			public B reset() {
				this.name = "";
				this.defaultVisibility = true;
				return this.cast();
			}
		}
	}
	
	public static abstract class TransformableElement extends Element {
		
		protected final Vector3d anchor;
		protected final Transform transform;
		
		protected TransformableElement(final Builder<?, ?> builder) {
			super(builder);
			this.anchor = builder.anchor;
			this.transform = builder.transform;
		}
		
		public Vector3d anchor() {
			return this.anchor;
		}
		
		public Transform transform() {
			return this.transform;
		}
		
		protected static abstract class Builder<E extends TransformableElement, B extends Builder<E, B>> extends Element.Builder<E, B> {
			
			private static final Transform ZERO_TRANSFORM = Transform.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
			
			protected Vector3d anchor;
			protected Transform transform;
			
			public B anchor(final Vector3d anchor) {
				this.anchor = Objects.requireNonNull(anchor, "anchor");
				return this.cast();
			}
			
			public B transform(final Transform transform) {
				this.transform = Objects.requireNonNull(transform, "transform");
				return this.cast();
			}
			
			@Override
			public B reset() {
				super.reset();
				this.anchor = Vector3d.ZERO;
				this.transform = Builder.ZERO_TRANSFORM;
				return this.cast();
			}
		}
	}
	
	public static final class Display extends TransformableElement {
		
		private final EntityArchetype entity;
		
		private Display(final Builder builder) {
			super(builder);
			this.entity = builder.entity;
		}
		
		public EntityArchetype entity() {
			return this.entity;
		}
		
		public static class Builder extends TransformableElement.Builder<Display, Builder> {
			
			protected EntityArchetype entity;
			
			@Override
			public Builder reset() {
				super.reset();
				this.entity = null;
				return this;
			}
			
			public Builder item(final ResourceKey model) {
				Objects.requireNonNull(model, "model");
				return this.item(ItemStack.builder().itemType(ItemTypes.PAPER)
						.add(Keys.MODEL, model)
						.build());
			}
			
			public Builder item(final ItemStackLike stack) {
				Objects.requireNonNull(stack, "stack");
				return this.item(builder -> builder.add(Keys.ITEM_STACK_SNAPSHOT, stack.asImmutable()));
			}
			
			public Builder item(final Consumer<EntityArchetype.Builder> configurator) {
				final EntityArchetype.Builder builder = EntityArchetype.builder().type(EntityTypes.ITEM_DISPLAY.get());
				Objects.requireNonNull(configurator, "configurator").accept(builder);
				return this.entity(builder.build());
			}
			
			public Builder block(final BlockState state) {
				Objects.requireNonNull(state, "state");
				return this.block(builder -> builder.add(Keys.BLOCK_STATE, state));
			}
			
			public Builder block(final Consumer<EntityArchetype.Builder> configurator) {
				final EntityArchetype.Builder builder = EntityArchetype.builder().type(EntityTypes.BLOCK_DISPLAY.get());
				Objects.requireNonNull(configurator, "configurator").accept(builder);
				return this.entity(builder.build());
			}
			
			public Builder entity(final EntityArchetype entity) {
				Objects.requireNonNull(entity, "entity");
				final EntityType<?> type = entity.type();
				if (!EntityUtil.is(type, EntityTypes.BLOCK_DISPLAY)
						&& !EntityUtil.is(type, EntityTypes.ITEM_DISPLAY)
						&& !EntityUtil.is(type, EntityTypes.TEXT_DISPLAY)) {
					throw new IllegalArgumentException("Entity type must be one of block, item or text display. " +
							"The given type is " +  type.asDefaultedReference(RegistryTypes.ENTITY_TYPE).location().asString());
				}
				this.entity = entity;
				return this;
			}
			
			@Override
			public Display build() {
				Objects.requireNonNull(this.entity, "entity must be set");
				return new Display(this);
			}
		}
	}
	
	public static final class Nested extends Element {
		
		private final EntityDisplayType.Simple entity;
		
		private Nested(final Builder builder) {
			super(builder);
			this.entity = builder.entity;
		}
		
		public EntityDisplayType.Simple entity() {
			return this.entity;
		}
		
		public static class Builder extends Element.Builder<Nested, Builder> {
			
			protected EntityDisplayType.Simple entity;
			
			public Builder entity(final EntityDisplayType.Simple entity) {
				this.entity = Objects.requireNonNull(entity, "entity");
				return this.cast();
			}
			
			@Override
			public Builder reset() {
				super.reset();
				this.entity = null;
				return this.cast();
			}
			
			@Override
			public Nested build() {
				Objects.requireNonNull(this.entity, "entity must be set");
				return new Nested(this);
			}
		}
	}
	
	public static final class Group extends TransformableElement {
		
		private final List<Element> elements;
		
		private Group(final Builder builder) {
			super(builder);
			this.elements = List.copyOf(builder.elements);
		}
		
		public List<Element> elements() {
			return this.elements;
		}
		
		public static class Builder extends TransformableElement.Builder<Group, Builder> {
			
			protected final List<Element> elements;
			
			public Builder() {
				this.elements = new ArrayList<>();
				super();
			}
			
			public Builder add(final Element element) {
				this.elements.add(Objects.requireNonNull(element, "element"));
				return this;
			}
			
			@Override
			public Builder reset() {
				super.reset();
				this.elements.clear();;
				return this.cast();
			}
			
			@Override
			public Group build() {
				return new Group(this);
			}
		}
	}
	
	
}
