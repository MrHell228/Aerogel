package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.display.ItemDisplayTypes;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.vector.Vector3d;

import net.hellheim.aerogel.resourcepack.ItemTransform;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.ModelPart;
import net.hellheim.aerogel.resourcepack.ModelPartFace;
import net.hellheim.aerogel.resourcepack.ModelPartRotation;
import net.hellheim.aerogel.resourcepack.TextureSlot;

/**
 * BlockBench -> Minecraft model converter
 */
public final class BB2MC {
	
	public static void convert(final BlockBenchModel model) {
		model.root();
	}
	
	public static Model convert(final List<BlockBenchModel.Element.Cube> cubes, final double uvScale, final IntFunction<TextureSlot> textureSlotMapper, final IntFunction<ResourceKey> textureKeyMapper, final ItemTransform display) {
		final double positionScale = calculatePositionScale(cubes);
		final double inversePositionScale = 1.0D / positionScale;
		final Transform zeroTransform = Transform.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
		final Transform baseTransform = Transform.of(
				Vector3d.ZERO,
				Vector3d.ZERO,
				new Vector3d(inversePositionScale, inversePositionScale, inversePositionScale));
		
		return Model.builder()
				.textures(builder -> {
					final List<Integer> addedTextures = new ArrayList<>();
					cubes.forEach(cube -> cube.faces().forEach((_, face) -> {
						final int texture = face.texture();
						if (!addedTextures.contains(texture)) {
							addedTextures.add(texture);
							builder.put(textureSlotMapper.apply(texture), textureKeyMapper.apply(texture));
						}
					}));
				})
				.display(builder ->
						ItemDisplayTypes.registry().stream().forEach(type ->
								builder.put(type, baseTransform.add(display.transforms().getOrDefault(type, zeroTransform)))))
				.parts(cubes.stream()
						.map(cube -> BB2MC.convert(cube, positionScale, uvScale, textureSlotMapper))
						.toList())
				.build();
	}
	
	public static ModelPart convert(final BlockBenchModel.Element.Cube cube, final double positionScale, final double uvScale, final IntFunction<TextureSlot> textureMapper) {
		final double inflate = cube.inflate();
		
		final Vector3d fromFinal = cube.from().sub(inflate, inflate, inflate).mul(positionScale);
		final Vector3d toFinal = cube.to().add(inflate, inflate, inflate).mul(positionScale);
		final Vector3d originShift = cube.from().sub(fromFinal);

		final ModelPart.Builder builder = ModelPart.builder()
				.from(fromFinal)
				.to(toFinal)
				.rotation(ModelPartRotation.of(cube.origin().sub(originShift), cube.rotation(), false));
		
		cube.faces().forEach((dir, face) -> {
			builder.face(dir, ModelPartFace.builder()
					.uv(face.uv().mul(uvScale))
					.texture(textureMapper.apply(face.texture()))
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
	
	public static double calculatePositionScale(final List<BlockBenchModel.Element.Cube> cubes) {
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
	
	private BB2MC() {
	}
}
