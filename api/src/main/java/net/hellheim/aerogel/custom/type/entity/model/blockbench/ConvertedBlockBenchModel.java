package net.hellheim.aerogel.custom.type.entity.model.blockbench;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.RegistryCodecs;
import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.custom.type.entity.model.ModelTreeNode;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationDetailing;
import net.hellheim.aerogel.custom.type.entity.model.animation.AnimationInterpolation;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.entity.EntityTypes;
import org.spongepowered.api.item.ItemTypes;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.math.GenericMath;
import org.spongepowered.math.matrix.Matrix2d;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;

import net.hellheim.aerogel.custom.type.entity.model.type.CompositeEntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.DisplayEntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModel;
import net.hellheim.aerogel.custom.type.entity.model.type.EntityModels;
import net.hellheim.aerogel.resourcepack.ItemTransform;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.ModelPart;
import net.hellheim.aerogel.resourcepack.ModelPartFace;
import net.hellheim.aerogel.resourcepack.ModelPartRotation;
import net.hellheim.aerogel.resourcepack.ModelTemplate;
import net.hellheim.aerogel.resourcepack.TextureSlot;
import net.hellheim.aerogel.util.ModelUtil;
import net.kyori.adventure.util.Ticks;

/**
 * BlockBench -> Minecraft model converter
 */
public final class ConvertedBlockBenchModel {
	
	private final BlockBenchModel raw;
	
	private final double scale;
	private final ResourceKey key;
	private final Pair<ResourceKey, Model> flat;
	private final Map<ResourceKey, Model> parts;
	private final List<ResolvedTexture> textures;
	
	private final EntityModel.Configured<?> configuredModel;
	private final Map<ResourceKey, RawAnimation> animations;
	
	public ConvertedBlockBenchModel(
			final ResourceKey key, final BlockBenchModel bbmodel
	) {
		this(key, bbmodel, Optional.empty(), Optional.empty());
	}
	
	public ConvertedBlockBenchModel(
			final ResourceKey key, final BlockBenchModel bbmodel, final Optional<ModelTemplate> parent, final Optional<ItemTransform> display
	) {
		this.raw = bbmodel;
		this.key = key;
		
		final Matrix4d initialTransform = Matrix4d.IDENTITY;
		final Map<Integer, ResolvedTexture> textures = new HashMap<>();
		for (final BlockBenchModel.Texture texture : bbmodel.textures()) {
			final int textureId = textures.size();
			textures.put(textureId, new ResolvedTexture(
					texture,
					ModelUtil.affix(key, "item/", "/" + textureId),
					TextureSlot.of("slot" + textureId),
					ConvertedBlockBenchModel.calculateUVScale(texture.uvWidth()),
					ConvertedBlockBenchModel.calculateUVScale(texture.uvHeight())
			));
		}
		this.textures = List.copyOf(textures.values());
		
		final Map<BlockBenchModel.Element.Cube, Matrix4d> allCubes = new HashMap<>();
		ConvertedBlockBenchModel.iterate("", bbmodel.root(), initialTransform, (_, cubes) ->
				allCubes.putAll(cubes));
		this.scale = ConvertedBlockBenchModel.calculatePositionScale(allCubes.keySet());
		this.flat = Pair.of(ModelUtil.suffix(this.key, "/flat"), ConvertedBlockBenchModel.convertCubes(allCubes, textures::get, parent, display, this.scale));
		
		final double inverseScale = 1.0D / this.scale;
		// Undo item display centering and its half turn before applying bone transforms.
		final Matrix4d baseEntityTransform = Matrix4d.createScaling(inverseScale, inverseScale, inverseScale, 1)
				.mul(Matrix4d.createTranslation(0.5, 0.5, 0.5))
				.mul(ModelMath.rot2mat(new Vector3d(0, 180, 0)));
		
		final Map<ResourceKey, Model> parts = new HashMap<>();
		final var configuredModelBuilder = CompositeEntityModel.builder();
		ConvertedBlockBenchModel.iterate("root", bbmodel.root(), initialTransform, (groupId, cubes) -> {
			final ResourceKey modelKey = ModelUtil.suffix(key, "/" + groupId);
			parts.put(modelKey, ConvertedBlockBenchModel.convertCubes(cubes, textures::get, parent, display, this.scale));
			configuredModelBuilder.add(EntityModels.DISPLAY.get().configure(DisplayEntityModel.builder()
							.transform(baseEntityTransform)
							.name(groupId)
							.entity(loc -> {
								final var entity = loc.createEntity(EntityTypes.ITEM_DISPLAY.get());
								entity.offer(Keys.TRANSIENT, true);
								entity.offer(Keys.ITEM_STACK_SNAPSHOT, ItemStack.builder()
												.itemType(ItemTypes.PAPER)
												.add(Keys.MODEL, modelKey)
												.build()
												.asImmutable());
								if (!loc.world().spawnEntity(entity)) {
									throw new IllegalStateException("Could not spawn model part " + modelKey);
								}
								return entity;
							})
							.build()));
		});
		
		this.parts = Map.copyOf(parts);
		this.configuredModel = EntityModels.COMPOSITE.get().configure(configuredModelBuilder.build());
		
		final Map<ResourceKey, RawAnimation> animations = new HashMap<>();
		bbmodel.animations().forEach(animation ->
				animations.put(ModelUtil.suffix(key, "/" + animation.name()), convertAnimation(bbmodel, animation)));
		this.animations = Map.copyOf(animations);
	}

	static RawAnimation convertAnimation(final BlockBenchModel bbmodel, final BlockBenchModel.Animation animation) {
		// Snapping controls the editor grid. Both the length and key times are in seconds.
		int duration = Math.max(1, (int) Math.round(animation.length() * Ticks.TICKS_PER_SECOND));
		final Map<ModelTreeNode, RawAnimation.Track> tracks = new HashMap<>();
		for (final var entry : animation.animators().entrySet()) {
			final var group = bbmodel.groups().get(entry.getKey());
			final var animator = entry.getValue();
			if (group == null || animator.keyframes().isEmpty()) {
				continue;
			}
			for (final var frame : animator.keyframes()) {
				duration = Math.max(duration, (int) Math.round(frame.time() * Ticks.TICKS_PER_SECOND));
			}
			tracks.put(group, new RawAnimation.Track(
					extractChannel(animator, BlockBenchModel.Animation.Animator.Keyframe.Channel.POSITION),
					extractChannel(animator, BlockBenchModel.Animation.Animator.Keyframe.Channel.ROTATION),
					extractChannel(animator, BlockBenchModel.Animation.Animator.Keyframe.Channel.SCALE),
					animator.globalRotation(),
					Optional.of(animator.quaternionInterpolation() ? AnimationDetailing.smooth() : AnimationDetailing.regular())
			));
		}
		return new RawAnimation(duration, tracks);
	}
	
	public static DefaultedRegistryType<ConvertedBlockBenchModel> registry() {
		return Aerogel.Registries.BLOCKBENCH_MODEL;
	}
	
	public static Codec<ConvertedBlockBenchModel> registryCodec() {
		return RegistryCodecs.BLOCKBENCH_MODEL;
	}
	
	public BlockBenchModel raw() {
		return this.raw;
	}
	
	public double scale() {
		return this.scale;
	}
	
	public ResourceKey key() {
		return this.key;
	}
	
	public Pair<ResourceKey, Model> flat() {
		return this.flat;
	}
	
	public Map<ResourceKey, Model> parts() {
		return this.parts;
	}
	
	public List<ResolvedTexture> textures() {
		return this.textures;
	}
	
	public EntityModel.Configured<?> configuredModel() {
		return this.configuredModel;
	}
	
	public Map<ResourceKey, RawAnimation> animations() {
		return this.animations;
	}
	
	private static RawAnimation.TrackChannel extractChannel(
			final BlockBenchModel.Animation.Animator animator,
			final BlockBenchModel.Animation.Animator.Keyframe.Channel<BlockBenchModel.Animation.Animator.Keyframe.DataPoint.XYZ> channel
	) {
		final double factor = channel == BlockBenchModel.Animation.Animator.Keyframe.Channel.POSITION ? 1.0 / 16 : 1;
		return new RawAnimation.TrackChannel(animator.keyframes().stream()
				.filter(keyframe -> keyframe.channel() == channel)
				.sorted(Comparator.comparingDouble(BlockBenchModel.Animation.Animator.Keyframe::time))
				.map(keyframe -> new RawAnimation.Keyframe(
						(int) Math.round(keyframe.time() * Ticks.TICKS_PER_SECOND),
						convertInterpolation(keyframe.interpolation()),
						dataPointToVec(keyframe.dataPoints().getFirst()).mul(factor),
						dataPointToVec(keyframe.dataPoints().getLast()).mul(factor)
				))
				.toList());
	}
	
	private static AnimationInterpolation convertInterpolation(
			final BlockBenchModel.Animation.Animator.Keyframe.Interpolation interpolation
	) {
		return switch (interpolation) {
			case STEP -> AnimationInterpolation.step();
			case LINEAR -> AnimationInterpolation.linear();
			case CATMULLROM -> AnimationInterpolation.linear(); // TODO
			case BEZIER -> AnimationInterpolation.linear(); // TODO
		};
	}
	
	private static Vector3d dataPointToVec(final BlockBenchModel.Animation.Animator.Keyframe.DataPoint point) {
		final var xyz = (BlockBenchModel.Animation.Animator.Keyframe.DataPoint.XYZ) point;
		return new Vector3d(xyz.x(), xyz.y(), xyz.z());
	}
	
	private static void iterate(
			final String groupId, final List<BlockBenchModel.TreeNode> members, final Matrix4d additionalTransform,
			final BiConsumer<String, Map<BlockBenchModel.Element.Cube, Matrix4d>> cubesConsumer
	) {
		final List<BlockBenchModel.Group> groups = new ArrayList<>();
		final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes = new HashMap<>();
		final List<BlockBenchModel.Element> otherElements = new ArrayList<>();
		for (final BlockBenchModel.TreeNode member : members) {
			switch (member) {
				case BlockBenchModel.Group group -> groups.add(group);
				case BlockBenchModel.Element.Cube cube -> cubes.put(cube, additionalTransform);
				case BlockBenchModel.Element otherElement -> otherElements.add(otherElement);
			}
		}
		
		if (!cubes.isEmpty()) {
			cubesConsumer.accept(groupId, cubes);
		}
		
		groups.forEach(group -> {
			final BlockBenchModel.Rotation rotation = group.rotation();
			final Matrix4d groupTransform = ModelMath.rot2mat(rotation.origin(), rotation.rotation());
			final Matrix4d cumulativeTransform = additionalTransform.mul(groupTransform);
			ConvertedBlockBenchModel.iterate(group.nameForAnimation(), group.children(), cumulativeTransform, cubesConsumer);
		});
	}
	
	public static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper,
			final Optional<ModelTemplate> parent,
			final Optional<ItemTransform> display,
			final double scale
	) {
		final Model.Builder modelBuilder = Model.builder()
				.textures(builder -> {
					final List<Integer> addedTextures = new ArrayList<>();
					cubes.forEach((cube, _) -> cube.faces().forEach((_, face) -> {
						final int texture = face.texture();
						if (!addedTextures.contains(texture)) {
							addedTextures.add(texture);
							final ResolvedTexture resolved = textureMapper.apply(texture);
							builder.put(resolved.slot(), resolved.key());
						}
					}));
				})
				.parts(cubes.entrySet().stream()
						.map(entry -> ConvertedBlockBenchModel.convertCube(entry.getKey(), entry.getValue(), scale, textureMapper))
						.toList());
		parent.ifPresent(modelBuilder::parent);
		display.ifPresent(modelBuilder::display);
		return modelBuilder.build();
	}
	
	public static ModelPart convertCube(
			final BlockBenchModel.Element.Cube cube, final Matrix4d additionalTransform,
			final double scale, final IntFunction<ResolvedTexture> textureMapper
	) {
		final double inflate = cube.inflate();
		
		final Matrix4d selfTransform = ModelMath.rot2mat(cube.rotation().origin(), cube.rotation().rotation());
		final Matrix4d finalTransform = additionalTransform.mul(selfTransform);
		final BlockBenchModel.Rotation finalRotation = ModelMath.mat2rot(finalTransform);
		
		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(scale))
				.to(cube.to().add(inflate, inflate, inflate).mul(scale))
				.rotation(ModelPartRotation.of(finalRotation.origin().mul(scale), finalRotation.rotation(), false));
		
		cube.faces().forEach((dir, face) -> {
			final ResolvedTexture texture = textureMapper.apply(face.texture());
			final Matrix2d uv = face.uv();
			builder.face(dir, ModelPartFace.builder()
					.uv(Matrix2d.from(
							uv.get(0, 0) * texture.uScale(), uv.get(0, 1) * texture.vScale(),
							uv.get(1, 0) * texture.uScale(), uv.get(1, 1) * texture.vScale())
					)
					.texture(texture.slot())
					.build());
		});
		
		return builder.build();
	}
	
	public static double calculateUVScale(int original) {
		if (GenericMath.isPowerOfTwo(original)) {
			return 16.0D / original;
		} else {
			throw new IllegalArgumentException("UV size of texture must be a power of 2");
		}
	}
	
	public static double calculatePositionScale(final Iterable<BlockBenchModel.Element.Cube> cubes) {
		double scale = 1.0D;
		for (final BlockBenchModel.Element.Cube cube : cubes) {
			final double inflate = cube.inflate();
			scale = adjustPositionScale(scale, cube.from().sub(inflate, inflate, inflate));
			scale = adjustPositionScale(scale, cube.to().add(inflate, inflate, inflate));
		}
		return scale;
	}
	
	private static double adjustPositionScale(double scale, final Vector3d point) {
		scale = ConvertedBlockBenchModel.adjustPositionScale(scale, point.x());
		scale = ConvertedBlockBenchModel.adjustPositionScale(scale, point.y());
		scale = ConvertedBlockBenchModel.adjustPositionScale(scale, point.z());
		return scale;
	}
	
	private static double adjustPositionScale(double scale, double value) {
		value *= scale;
		while (value < ModelPart.POINT_MIN || value > ModelPart.POINT_MAX) {
			value /= 2;
			scale /= 2;
		}
		return scale;
	}
	
	public record ResolvedTexture(BlockBenchModel.Texture texture, ResourceKey key, TextureSlot slot, double uScale, double vScale) {
	}
}
