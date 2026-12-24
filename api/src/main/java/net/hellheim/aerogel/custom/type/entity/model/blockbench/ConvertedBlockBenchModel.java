package net.hellheim.aerogel.custom.type.entity.model.blockbench;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import net.hellheim.aerogel.custom.type.entity.model.ModelMath;
import net.hellheim.aerogel.custom.type.entity.model.animation.RawAnimation;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.math.GenericMath;
import org.spongepowered.math.matrix.Matrix2d;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.datafixers.util.Pair;

import net.hellheim.aerogel.resourcepack.ItemTransform;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.ModelPart;
import net.hellheim.aerogel.resourcepack.ModelPartFace;
import net.hellheim.aerogel.resourcepack.ModelPartRotation;
import net.hellheim.aerogel.resourcepack.TextureSlot;
import net.hellheim.aerogel.util.ModelUtil;

/**
 * BlockBench -> Minecraft model converter
 */
public final class ConvertedBlockBenchModel {
	
	private final double scale;
	private final ResourceKey key;
	private final Pair<ResourceKey, Model> flattened;
	private final Map<ResourceKey, Model> parts;
	private final List<ResolvedTexture> textures;
	private final List<RawAnimation> animations;
	
	public ConvertedBlockBenchModel(
			final ResourceKey key, final BlockBenchModel bbmodel, final ItemTransform display
	) {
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
		this.flattened = Pair.of(ModelUtil.suffix(this.key, "/flattened"), ConvertedBlockBenchModel.convertCubes(allCubes, textures::get, display, this.scale));
		
		final Map<ResourceKey, Model> parts = new HashMap<>();
		ConvertedBlockBenchModel.iterate("root", bbmodel.root(), initialTransform, (groupId, cubes) ->
				parts.put(ModelUtil.suffix(key, "/" + groupId), ConvertedBlockBenchModel.convertCubes(cubes, textures::get, display, this.scale)));
		
		this.parts = Map.copyOf(parts);
		
		final List<RawAnimation> animations = new ArrayList<>();
		bbmodel.animations().forEach(animation -> {
			// TODO
			animation.
		});
		this.animations = List.copyOf(animations);
	}
	
	public double scale() {
		return this.scale;
	}
	
	public ResourceKey key() {
		return this.key;
	}
	
	public Pair<ResourceKey, Model> flattened() {
		return this.flattened;
	}
	
	public Map<ResourceKey, Model> parts() {
		return this.parts;
	}
	
	public List<ResolvedTexture> textures() {
		return this.textures;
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
			ConvertedBlockBenchModel.iterate(group.uniqueIdAsName(), group.children(), cumulativeTransform, cubesConsumer);
		});
	}
	
	public static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper,
			final ItemTransform display,
			final double scale
	) {
		return Model.builder()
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
				.display(display)
				.parts(cubes.entrySet().stream()
						.map(entry -> ConvertedBlockBenchModel.convertCube(entry.getKey(), entry.getValue(), scale, textureMapper))
						.toList())
				.build();
	}
	
	public static ModelPart convertCube(
			final BlockBenchModel.Element.Cube cube, final Matrix4d additionalTransform,
			final double scale, final IntFunction<ResolvedTexture> textureMapper
	) {
		final double inflate = cube.inflate();
		
		final Matrix4d selfTransform = ModelMath.rot2mat(cube.rotation().origin().mul(scale), cube.rotation().rotation());
		final Matrix4d finalTransform = additionalTransform.mul(selfTransform);
		final BlockBenchModel.Rotation finalRotation = ModelMath.mat2rot(finalTransform);
		
		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(scale))
				.to(cube.to().add(inflate, inflate, inflate).mul(scale))
				.rotation(ModelPartRotation.of(finalRotation.origin(), finalRotation.rotation(), false));
		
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
