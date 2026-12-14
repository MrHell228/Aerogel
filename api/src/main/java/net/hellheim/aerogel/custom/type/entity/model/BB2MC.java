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
		final Map<Integer, ResolvedTexture> textures = new HashMap<>();
		for (final BlockBenchModel.Texture texture : bbmodel.textures()) {
			final int textureId = textures.size();
			textures.put(textureId, new ResolvedTexture(
					BB2MC.calculateUVScale(texture.uvWidth()),
					BB2MC.calculateUVScale(texture.uvHeight()),
					TextureSlot.of("slot" + textureId),
					ModelUtil.affix(key, "item/", "/" + textureId)
			));
		}
		
		final Map<ResourceKey, Model> models = new HashMap<>();
		if (flatten) {
			final Map<BlockBenchModel.Element.Cube, Matrix4d> allCubes = new HashMap<>();
			BB2MC.iterate("", bbmodel.root(), initialTransform, (_, cubes) ->
					allCubes.putAll(cubes));
			models.put(ModelUtil.suffix(key, "/flattened"), BB2MC.convertCubes(allCubes, textures::get, display));
		} else {
			BB2MC.iterate("root", bbmodel.root(), initialTransform, (groupId, cubes) ->
					models.put(ModelUtil.suffix(key, "/" + groupId), BB2MC.convertCubes(cubes, textures::get, display)));
		}
		return models;
	}
	
	private static void iterate(
			final String groupId, final List<BlockBenchModel.TreeMember> members, final Matrix4d additionalTransform,
			final BiConsumer<String, Map<BlockBenchModel.Element.Cube, Matrix4d>> cubesConsumer
	) {
		
		final List<BlockBenchModel.Group> groups = new ArrayList<>();
		final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes = new HashMap<>();
		final List<BlockBenchModel.Element> otherElements = new ArrayList<>();
		for (final BlockBenchModel.TreeMember member : members) {
			switch (member) {
				case BlockBenchModel.Group group -> groups.add(group);
				case BlockBenchModel.Element.Cube cube -> cubes.put(cube, additionalTransform);
				case BlockBenchModel.Element otherElement -> otherElements.add(otherElement);
			}
		}
		
		cubesConsumer.accept(groupId, cubes);
		groups.forEach(group -> {
			final BlockBenchModel.Rotation rotation = group.rotation();
			final Matrix4d groupTransform = ModelMath.rot2mat(rotation.origin(), rotation.rotation());
			final Matrix4d cumulativeTransform = additionalTransform.mul(groupTransform);
			BB2MC.iterate(group.uuidAsName(), group.members(), cumulativeTransform, cubesConsumer);
		});
	}
	
	public static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper,
			final ItemTransform display
	) {
		final double positionScale = BB2MC.calculatePositionScale(cubes.keySet());
		final double inversePositionScale = 1.0D / positionScale;
		final Transform zeroTransform = Transform.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
		final Transform displayTransform = Transform.of(
				Vector3d.ZERO,
				Vector3d.ZERO,
				new Vector3d(inversePositionScale, inversePositionScale, inversePositionScale));
		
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
				.display(builder ->
						ItemDisplayTypes.registry().stream().forEach(type ->
								builder.put(type, displayTransform.add(display.transforms().getOrDefault(type, zeroTransform)))))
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
		
		final Matrix4d selfTransform = ModelMath.rot2mat(cube.rotation().origin().mul(positionScale), cube.rotation().rotation());
		final Matrix4d finalTransform = additionalTransform.mul(selfTransform);
		final BlockBenchModel.Rotation finalRotation = ModelMath.mat2rot(finalTransform);
		
		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(positionScale))
				.to(cube.to().add(inflate, inflate, inflate).mul(positionScale))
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
	
	public static double calculateUVScale(double original) {
		final double target = 16.0D;
		
		double scale = 1.0D;
		if (original < target) {
			while (original < target) {
				original *= 2;
				scale *= 2;
			}
		} else if (original > target) {
			while (original > target) {
				original /= 2;
				scale /= 2;
			}
		}
		
		if (original == target) {
			return scale;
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
		scale = BB2MC.adjustPositionScale(scale, point.x());
		scale = BB2MC.adjustPositionScale(scale, point.y());
		scale = BB2MC.adjustPositionScale(scale, point.z());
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
	
	public record ResolvedTexture(double uScale, double vScale, TextureSlot slot, ResourceKey key) {
	}
	
	private BB2MC() {
	}
}
