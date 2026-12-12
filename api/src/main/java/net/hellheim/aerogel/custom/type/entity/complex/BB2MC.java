package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import org.ejml.simple.SimpleMatrix;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.display.ItemDisplayTypes;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.TrigMath;
import org.spongepowered.math.imaginary.Quaterniond;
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
			final Matrix4d groupTransform = BB2MC.rotationToMatrix(rotation.origin(), rotation.rotation());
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
		
		final Matrix4d selfTransform = rotationToMatrix(cube.rotation().origin().mul(positionScale), cube.rotation().rotation());
		final Matrix4d finalTransform = additionalTransform.mul(selfTransform);
		final BlockBenchModel.Rotation finalRotation = BB2MC.rotationFromMatrix(finalTransform);
		
		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(positionScale))
				.to(cube.to().add(inflate, inflate, inflate).mul(positionScale))
				.rotation(ModelPartRotation.of(finalRotation.origin(), finalRotation.rotation(), true));
		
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

//	TODO check if UV mirroring is done properly when FROM components are greater than TO components
//	public static ModelPart convert(final BlockBenchModel.Element.Cube cube, final double scale) {
//		final double inflate = cube.inflate();
//		final Vector3d fromOriginal = cube.from();
//		final Vector3d fromAdjusted = fromOriginal.sub(inflate, inflate, inflate);
//
//		final Vector3d toOriginal = cube.to();
//		final Vector3d toAdjusted = fromOriginal.add(inflate, inflate, inflate);
//
//		final Vector3d fromFinal = fromAdjusted.min(toAdjusted);
//		final Vector3d toFinal = fromAdjusted.max(toAdjusted);
//		final boolean invertX = fromFinal.x() != fromAdjusted.x();
//		final boolean invertY = fromFinal.y() != fromAdjusted.y();
//		final boolean invertZ = fromFinal.z() != fromAdjusted.z();
//
//		final ModelPart.Builder builder = ModelPart.builder()
//				.from(cube.from().sub(inflate, inflate, inflate))
//				.to(fromFinal.mul(scale))
//				.rotation(ModelPartRotation.of(cube.origin(), cube.rotation(), false));
//
//		//Axis.X
//		cube.faces().forEach((dir, face) -> {
//
//		});
//
//		return builder.build();
//	}
	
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
			throw new IllegalArgumentException("UV of texture must be a power of 2");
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
	
	public static Matrix4d rotationToMatrix(final Vector3d origin, final Vector3d rotation) {
		return Matrix4d.createTranslation(origin)
				.mul(Matrix4d.createRotation(Quaterniond.fromAngleDegAxis(rotation.z(), Vector3d.UNIT_Z)
										.mul(Quaterniond.fromAngleDegAxis(rotation.y(), Vector3d.UNIT_Y))
										.mul(Quaterniond.fromAngleDegAxis(rotation.x(), Vector3d.UNIT_X))))
				.mul(Matrix4d.createTranslation(origin.negate()));
	}
	
	public static BlockBenchModel.Rotation rotationFromMatrix(final Matrix4d m) {
		final double
				m00 = m.get(0, 0), m01 = m.get(0, 1), m02 = m.get(0, 2), m03 = m.get(0, 3),
				m10 = m.get(1, 0), m11 = m.get(1, 1), m12 = m.get(1, 2), m13 = m.get(1, 3),
				m20 = m.get(2, 0), m21 = m.get(2, 1), m22 = m.get(2, 2), m23 = m.get(2, 3),
				m30 = m.get(3, 0), m31 = m.get(3, 1), m32 = m.get(3, 2), m33 = m.get(3, 3);
		
		final double D = 1 - m20 * m20, d = Math.sqrt(D);// -Math.sqrt(D) can also be used
		
		final double
				sinA = m21 / d,	cosA = m22 / d,
				sinB = -m20,	cosB = d,
				sinY = m10 / d,	cosY = m00 / d;
		
		double	A = Math.asin(Math.clamp(sinA, -1, 1)),
				B = Math.asin(Math.clamp(sinB, -1, 1)),
				Y = Math.asin(Math.clamp(sinY, -1, 1));
		if (cosA < 0) {
			A = Math.PI - A;
		}
		if (cosB < 0) {
			B = Math.PI - B;
		}
		if (cosY < 0) {
			Y = Math.PI - Y;
		}
		
		final double
				a00 = (1 - m00) * D,	a01 = (m00 * m21 * m20 + m10 * m22),		a02 = (m00 * m22 * m20 - m10 * m21),
				a10 = (-m10) * D,		a11 = (D + m10 * m21 * m20 - m00 * m22),	a12 = (m10 * m22 * m20 + m00 * m21),
				a20 = (-m20),			a21 = (-m21),								a22 = (1 - m22);
		final double
				b0 = m03 * D,
				b1 = m13 * D,
				b2 = m23;
		final SimpleMatrix lhs = new SimpleMatrix(3, 3, false,
				a00, a10, a20,
				a01, a11, a21,
				a02, a12, a22
		);
		final SimpleMatrix rhs = new SimpleMatrix(3, 1, false, b0, b1, b2);
		final SimpleMatrix result = lhs.pseudoInverse().mult(rhs);
		final Vector3d origin = new Vector3d(
				round(result.get(0, 0)),
				round(result.get(1, 0)),
				round(result.get(2, 0)));
		
		final Vector3d rotation = new Vector3d(round(A * TrigMath.RAD_TO_DEG), round(B * TrigMath.RAD_TO_DEG), round(Y * TrigMath.RAD_TO_DEG));
		
		return new BlockBenchModel.Rotation(origin, rotation);
	}
	
	public record ResolvedTexture(double uScale, double vScale, TextureSlot slot, ResourceKey key) {
	}
	
	private static double round(final double value) {
		return Math.round(value * 1E8D) / 1E8D;
	}
	
	private BB2MC() {
	}
}
