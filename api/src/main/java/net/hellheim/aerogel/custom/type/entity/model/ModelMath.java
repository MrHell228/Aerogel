package net.hellheim.aerogel.custom.type.entity.model;

import net.hellheim.aerogel.custom.type.entity.model.blockbench.BlockBenchModel;
import org.ejml.simple.SimpleMatrix;
import org.spongepowered.math.GenericMath;
import org.spongepowered.math.TrigMath;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

public final class ModelMath {
	
	public static boolean equals(final double a, final double b) {
		return Math.abs(a - b) <= GenericMath.DBL_EPSILON;
	}
	
	public static boolean collinear(final Vector3d a, final Vector3d b) {
		return ModelMath.equals(a.cross(b).lengthSquared(), 0);
	}
	
	public static Matrix4d transform(final Vector3d translation, final Quaterniond rotation, final Vector3d scale, final Vector3d rotationOrigin) {
		final Matrix4d rotationTranslation = Matrix4d.createTranslation(rotationOrigin);
		return Matrix4d.createTranslation(translation)
				.mul(rotationTranslation)
				.mul(ModelMath.quat2mat(rotation))
				.mul(rotationTranslation.negate())
				.mul(Matrix4d.createScaling(scale.toVector4(1)));
	}
	
	public static Matrix4d transform(final Vector3d translation, final Quaterniond rotation, final Vector3d scale) {
		return Matrix4d.createTranslation(translation)
				.mul(ModelMath.quat2mat(rotation))
				.mul(Matrix4d.createScaling(scale.toVector4(1)));
	}
	
	public static Matrix4d transform(final Vector3d translation, final Vector3d rotation, final Vector3d scale) {
		return Matrix4d.createTranslation(translation)
				.mul(ModelMath.rot2mat(rotation))
				.mul(Matrix4d.createScaling(scale.toVector4(1)));
	}
	
	public static Matrix4d rot2mat(final Vector3d origin, final Vector3d rotation) {
		return Matrix4d.createTranslation(origin)
				.mul(ModelMath.rot2mat(rotation))
				.mul(Matrix4d.createTranslation(origin.negate()));
	}
	
	public static Matrix4d rot2mat(final Vector3d rotation) {
		return ModelMath.quat2mat(ModelMath.rot2quat(rotation));
	}
	
	public static Matrix4d quat2mat(final Quaterniond rotation) {
		return Matrix4d.createRotation(rotation);
	}
	
	public static Quaterniond rot2quat(final Vector3d rotation) {
		return Quaterniond.fromAngleDegAxis(rotation.z(), Vector3d.UNIT_Z)
				.mul(Quaterniond.fromAngleDegAxis(rotation.y(), Vector3d.UNIT_Y))
				.mul(Quaterniond.fromAngleDegAxis(rotation.x(), Vector3d.UNIT_X));
	}
	
	public static BlockBenchModel.Rotation mat2rot(final Matrix4d m) {
		final double
				m00 = m.get(0, 0), m01 = m.get(0, 1), m02 = m.get(0, 2), m03 = m.get(0, 3),
				m10 = m.get(1, 0), m11 = m.get(1, 1), m12 = m.get(1, 2), m13 = m.get(1, 3),
				m20 = m.get(2, 0), m21 = m.get(2, 1), m22 = m.get(2, 2), m23 = m.get(2, 3);
		
		final double
				A = Math.atan2(m21, m22),
				B = Math.atan2(-m20, Math.sqrt(1 - m20 * m20)),
				Y = Math.atan2(m10, m00);
		
		final SimpleMatrix lhs = new SimpleMatrix(3, 3, false,
				1 - m00, -m01, -m02,
				-m10, 1 - m11, -m12,
				-m20, -m21, 1 - m22
		).transpose();
		final SimpleMatrix rhs = new SimpleMatrix(3, 1, false, m03, m13, m23);
		final SimpleMatrix result = lhs.pseudoInverse().mult(rhs);
		final Vector3d origin = new Vector3d(
				ModelMath.round(result.get(0, 0)),
				ModelMath.round(result.get(1, 0)),
				ModelMath.round(result.get(2, 0)));
		
		final Vector3d rotation = new Vector3d(
				ModelMath.round(A * TrigMath.RAD_TO_DEG),
				ModelMath.round(B * TrigMath.RAD_TO_DEG),
				ModelMath.round(Y * TrigMath.RAD_TO_DEG));
		
		return new BlockBenchModel.Rotation(origin, rotation);
	}
	
	private static double round(final double value) {
		return Math.round(value * 1E8D) / 1E8D;
	}
	
	private ModelMath() {
	}
}
