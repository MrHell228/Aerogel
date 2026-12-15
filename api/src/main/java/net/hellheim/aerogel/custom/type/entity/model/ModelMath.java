package net.hellheim.aerogel.custom.type.entity.model;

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
		return ModelMath.equals(a.dot(b), 0);
	}
	
	public static Matrix4d rot2mat(final Vector3d origin, final Vector3d rotation) {
		return Matrix4d.createTranslation(origin)
				.mul(Matrix4d.createRotation(ModelMath.rot2quat(rotation)))
				.mul(Matrix4d.createTranslation(origin.negate()));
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
		
		return new BlockBenchModel.Rotation(origin, angles(m));
	}

	static Vector3d angles(final Matrix4d m) {
		final double m00 = m.get(0, 0), m10 = m.get(1, 0), m20 = m.get(2, 0);
		final double m11 = m.get(1, 1), m12 = m.get(1, 2), m21 = m.get(2, 1), m22 = m.get(2, 2);
		final double d = Math.hypot(m00, m10);

		final double A = d > 1E-7 ? Math.atan2(m21, m22) : Math.atan2(-m12, m11);
		final double B = Math.atan2(-m20, d);
		final double Y = d > 1E-7 ? Math.atan2(m10, m00) : 0;

		return new Vector3d(round(A * TrigMath.RAD_TO_DEG), round(B * TrigMath.RAD_TO_DEG), round(Y * TrigMath.RAD_TO_DEG));
	}

	private static double round(final double value) {
		return Math.round(value * 1E8D) / 1E8D;
	}
	
	private ModelMath() {
	}
}
