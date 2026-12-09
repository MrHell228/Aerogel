package net.hellheim.aerogel.custom.type.entity.complex;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.IntToDoubleFunction;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.display.ItemDisplayTypes;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.TrigMath;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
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
	
	public static Model convert(final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
								final IntToDoubleFunction uvScaleMapper, final IntFunction<TextureSlot> textureSlotMapper,
								final IntFunction<ResourceKey> textureKeyMapper, final ItemTransform display) {
		final double positionScale = calculatePositionScale(cubes);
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
							builder.put(textureSlotMapper.apply(texture), textureKeyMapper.apply(texture));
						}
					}));
				})
				.display(builder ->
						ItemDisplayTypes.registry().stream().forEach(type ->
								builder.put(type, displayTransform.add(display.transforms().getOrDefault(type, zeroTransform)))))
				.parts(cubes.entrySet().stream()
						.map(entry -> BB2MC.convert(entry.getKey(), positionScale, entry.getValue(), uvScaleMapper, textureSlotMapper))
						.toList())
				.build();
	}
	
	public static ModelPart convert(final BlockBenchModel.Element.Cube cube, final double positionScale, final Matrix4d additionalRotation, final IntToDoubleFunction uvScaleMapper, final IntFunction<TextureSlot> textureMapper) {
		final double inflate = cube.inflate();
		
		final Matrix4d selfTransform = rotationToMatrix(cube.rotation().origin().mul(positionScale), cube.rotation().rotation());
		final Matrix4d finalTransform = additionalRotation.mul(selfTransform);
		final BlockBenchModel.Rotation finalRotation = BB2MC.rotationFromMatrix(finalTransform);
		
		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(positionScale))
				.to(cube.to().add(inflate, inflate, inflate).mul(positionScale))
				.rotation(ModelPartRotation.of(finalRotation.origin(), finalRotation.rotation(), false));
		
		cube.faces().forEach((dir, face) -> {
			builder.face(dir, ModelPartFace.builder()
					.uv(face.uv().mul(uvScaleMapper.applyAsDouble(face.texture())))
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
	
	public static Matrix4d rotationToMatrix(final Vector3d origin, final Vector3d rotation) {
		return Matrix4d.createTranslation(origin)
				.mul(Matrix4d.createRotation(Quaterniond.fromAxesAnglesDeg(rotation.x(), rotation.y(), rotation.z())))
				.mul(Matrix4d.createTranslation(origin.negate()));
	}
	
	public static BlockBenchModel.Rotation rotationFromMatrix(final Matrix4d m) {
		final double
				m00 = m.get(0, 0), m01 = m.get(0, 1), m02 = m.get(0, 2), m03 = m.get(0, 3),
				m10 = m.get(1, 0), m11 = m.get(1, 1), m12 = m.get(1, 2), m13 = m.get(1, 3),
				m20 = m.get(2, 0), m21 = m.get(2, 1), m22 = m.get(2, 2), m23 = m.get(2, 3),
				m30 = m.get(3, 0), m31 = m.get(3, 1), m32 = m.get(3, 2), m33 = m.get(3, 3);
		
		final double D = 1 - m20*m20, d = Math.sqrt(D);// -Math.sqrt(D) can also be used
		
		final double
				sinA = m21/d, cosA = m22/d,
				sinB = m20,   cosB = d,
				sinY = m10/d, cosY = m00/d;
		
		double
				A = Math.asin(Math.clamp(sinA, -1, 1)),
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
		
		final Vector3d rotation = new Vector3d(A, B, Y);
		final Vector3d origin = BB2MC.solveEquations(
				new double[][] {
						{(1 - m00) * D, (m00*m21*m20 + m10*m22),     (m00*m22 - m10*m21)},
						{(-m10)    * D, (D + m10*m21*m20 - m00*m22), (m10*m22*m20 + m00*m21)},
						{(-m20)    * D, (-m21) * D,                  (1 - m22) * D}
				},
				new double[] {
						m03*D,
						m13*D,
						m23*D
				});
		
		return new BlockBenchModel.Rotation(origin, rotation);
	}
	
	//public static Vector3d solve
	
	// Метод гаусса, взят напрямую от ИИ гугла, вроде выглядит верно
	private static Vector3d solveEquations(double[][] A, double[] b) {
		int n = b.length;
		
		// Прямой ход метода Гаусса
		for (int p = 0; p < n; p++) {
			// Поиск главного элемента в столбце p
			int max = p;
			for (int i = p + 1; i < n; i++) {
				if (Math.abs(A[i][p]) > Math.abs(A[max][p])) {
					max = i;
				}
			}
			
			// Перестановка строк в матрице A и векторе b
			double[] tempRow = A[p];
			A[p] = A[max];
			A[max] = tempRow;
			
			double tempVal = b[p];
			b[p] = b[max];
			b[max] = tempVal;
			
			// Можно не делать, решение должно быть всегда
			// Проверка на вырожденность матрицы
			//if (Math.abs(A[p][p]) <= 1e-10) {
			//	throw new ArithmeticException("Матрица вырождена или система не имеет единственного решения.");
			//}
			
			// Исключение переменных ниже текущей строки
			for (int i = p + 1; i < n; i++) {
				double alpha = A[i][p] / A[p][p];
				b[i] -= alpha * b[p];
				for (int j = p; j < n; j++) {
					A[i][j] -= alpha * A[p][j];
				}
			}
		}
		
		// Обратный ход (нахождение корней)
		double[] x = new double[n];
		for (int i = n - 1; i >= 0; i--) {
			double sum = 0.0;
			for (int j = i + 1; j < n; j++) {
				sum += A[i][j] * x[j];
			}
			x[i] = (b[i] - sum) / A[i][i];
		}
		
		return new Vector3d(x[0], x[1], x[2]);
	}
	
	private BB2MC() {
	}
}
