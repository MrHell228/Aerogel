package net.hellheim.aerogel.custom.type.entity.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.display.ItemDisplayTypes;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.matrix.Matrix2d;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.resourcepack.ItemTransform;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.ModelPart;
import net.hellheim.aerogel.resourcepack.ModelPartFace;
import net.hellheim.aerogel.resourcepack.ModelPartRotation;
import net.hellheim.aerogel.resourcepack.TextureSlot;
import net.hellheim.aerogel.util.GeomUtil;
import net.hellheim.aerogel.util.ModelUtil;

/**
 * BlockBench -> Minecraft model converter
 */
public final class BB2MC {
	
	public static Map<ResourceKey, Model> convert(
			final ResourceKey key, final BlockBenchModel bbmodel,
			final ItemTransform display, boolean flatten
	) {
		final Matrix4d initialTransform = Matrix4d.fromDiagonal(1, 1, 1, 1);
		final Map<Integer, ResolvedTexture> textures = textures(key, bbmodel);
		final Map<ResourceKey, Model> models = new HashMap<>();
		if (flatten) {
			final Map<BlockBenchModel.Element.Cube, Matrix4d> allCubes = new HashMap<>();
			BB2MC.iterate("", bbmodel.root(), initialTransform, true, (_, cubes) ->
					allCubes.putAll(cubes));
			models.put(ModelUtil.suffix(key, "/flattened"), BB2MC.convertCubes(allCubes, textures::get, display));
		} else {
			BB2MC.iterate("root", bbmodel.root(), initialTransform, true, (groupId, cubes) ->
					models.put(ModelUtil.suffix(key, "/" + groupId), BB2MC.convertCubes(cubes, textures::get, display)));
		}
		return models;
	}
	
	public static ResourceKey textureKey(final ResourceKey key, final int index) {
		return ModelUtil.affix(key, "item/", "/" + index);
	}

	private static Map<Integer, ResolvedTexture> textures(final ResourceKey key, final BlockBenchModel model) {
		final Map<Integer, ResolvedTexture> textures = new HashMap<>();
		for (final BlockBenchModel.Texture texture : model.textures()) {
			final int id = textures.size();
			textures.put(id, new ResolvedTexture(calculateUVScale(texture.uvWidth()), calculateUVScale(texture.uvHeight()),
					TextureSlot.of("slot" + id), textureKey(key, id)));
		}
		return textures;
	}

	// Only cube rotations are baked into these models. The display applies the entire group hierarchy.
	public static Map<ResourceKey, Model> animatedParts(final ResourceKey key, final BlockBenchModel model) {
		final Map<Integer, ResolvedTexture> textures = textures(key, model);
		final Map<ResourceKey, Model> parts = new HashMap<>();
		iterate("root", model.root(), Matrix4d.IDENTITY, false, (id, cubes) -> {
			if (!cubes.isEmpty()) {
				parts.put(ModelUtil.suffix(key, "/" + id), convertCubes(cubes, textures::get, ItemTransform.DEFAULT, false));
			}
		});
		return parts;
	}

	private static void iterate(
			final String groupId, final List<BlockBenchModel.TreeNode> members, final Matrix4d additionalTransform, final boolean bakeGroups,
			final BiConsumer<String, Map<BlockBenchModel.Element.Cube, Matrix4d>> cubesConsumer
	) {
		
		final List<BlockBenchModel.Group> groups = new ArrayList<>();
		final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes = new HashMap<>();
		for (final BlockBenchModel.TreeNode member : members) {
			switch (member) {
				case BlockBenchModel.Group group -> groups.add(group);
				case BlockBenchModel.Element.Cube cube -> cubes.put(cube, additionalTransform);
				case BlockBenchModel.Element _ -> { }
			}
		}
		
		cubesConsumer.accept(groupId, cubes);
		groups.forEach(group -> {
			final BlockBenchModel.Rotation rotation = group.rotation();
			final Matrix4d cumulativeTransform = bakeGroups
					? additionalTransform.mul(ModelMath.rot2mat(rotation.origin(), rotation.rotation()))
					: Matrix4d.IDENTITY;
			BB2MC.iterate(group.uniqueIdAsName(), group.children(), cumulativeTransform, bakeGroups, cubesConsumer);
		});
	}
	
	public static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper,
			final ItemTransform display
	) {
		return convertCubes(cubes, textureMapper, display, true);
	}

	private static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper, final ItemTransform display, final boolean bakeDisplay
	) {
		final double positionScale = BB2MC.calculatePositionScale(cubes.keySet());
		return Model.builder()
				.textures(builder -> {
					final List<Integer> addedTextures = new ArrayList<>();
					cubes.forEach((cube, _) -> cube.faces().forEach((_, face) -> {
						final int texture = face.texture();
						if (!addedTextures.contains(texture)) {
							addedTextures.add(texture);
							final ResolvedTexture resolved = textureMapper.apply(texture);
							if (resolved == null) {
								throw new IllegalArgumentException("Unknown texture " + texture + " on cube " + cube.name());
							}
							builder.put(resolved.slot(), resolved.key());
						}
					}));
				})
				.display(builder -> {
					if (bakeDisplay) {
						final double inversePositionScale = 1.0D / positionScale;
						final Transform zeroTransform = Transform.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
						final Transform displayTransform = Transform.of(
								Vector3d.ZERO,
								Vector3d.ZERO,
								new Vector3d(inversePositionScale, inversePositionScale, inversePositionScale));
						ItemDisplayTypes.registry().stream().forEach(type ->
								builder.put(type, displayTransform.add(display.transforms().getOrDefault(type, zeroTransform))));
					}
				})
				.parts(cubes.entrySet().stream()
						.map(entry -> BB2MC.convertCube(entry.getKey(), entry.getValue(), positionScale, textureMapper))
						.toList())
				.build();
	}
	
	public static ModelPart convertCube(
			final BlockBenchModel.Element.Cube cube, final Matrix4d additionalTransform,
			final double positionScale, final IntFunction<ResolvedTexture> textureMapper
	) {
		final double inflate = cube.inflate();
		
		final BlockBenchModel.Rotation finalRotation = additionalTransform.equals(Matrix4d.IDENTITY)
				? cube.rotation()
				: ModelMath.mat2rot(additionalTransform.mul(ModelMath.rot2mat(cube.rotation().origin(), cube.rotation().rotation())));

		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(positionScale))
				.to(cube.to().add(inflate, inflate, inflate).mul(positionScale))
				.rotation(ModelPartRotation.of(finalRotation.origin().mul(positionScale), finalRotation.rotation(), false));
		
		cube.faces().forEach((dir, face) -> {
			final ResolvedTexture texture = textureMapper.apply(face.texture());
			final Matrix2d uv = face.uv();
			builder.face(dir, ModelPartFace.builder()
					.uv(Matrix2d.from(
							uv.get(0, 0) * texture.uScale(), uv.get(0, 1) * texture.vScale(),
							uv.get(1, 0) * texture.uScale(), uv.get(1, 1) * texture.vScale())
					)
					.rotation(GeomUtil.rotations().get(Math.floorMod(face.rotation() / 90, 4)))
					.texture(texture.slot())
					.build());
		});
		
		return builder.build();
	}
	
	public static double calculateUVScale(final int original) {
		return calculateUVScale((double) original);
	}

	public static double calculateUVScale(double original) {
		if (original <= 0 || !Double.isFinite(original)) {
			throw new IllegalArgumentException("Invalid texture UV size: " + original);
		}
		return 16.0D / original;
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
		scale = BB2MC.adjustPositionScale(scale, point.x());
		scale = BB2MC.adjustPositionScale(scale, point.y());
		scale = BB2MC.adjustPositionScale(scale, point.z());
		return scale;
	}
	
	private static double adjustPositionScale(double scale, double value) {
		if (!Double.isFinite(value)) {
			throw new IllegalArgumentException("Invalid cube coordinate: " + value);
		}
		value *= scale;
		while (value < ModelPart.POINT_MIN || value > ModelPart.POINT_MAX) {
			value /= 2;
			scale /= 2;
		}
		return scale;
	}
	
	public record ResolvedTexture(double uScale, double vScale, TextureSlot slot, ResourceKey key) {
	}
	
	private BB2MC() {
	}
}
