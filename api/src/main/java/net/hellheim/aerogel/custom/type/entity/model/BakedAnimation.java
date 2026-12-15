package net.hellheim.aerogel.custom.type.entity.model;

import it.unimi.dsi.fastutil.ints.Int2ObjectSortedMap;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;

import java.util.Map;
import java.util.Optional;

public record BakedAnimation(Map<ModelTreeNode, Track> tracks) {
	
	public record Track(Int2ObjectSortedMap<Keyframe> keyframe) {
	
	}
	
	public record Keyframe(Optional<Transformation> self, Transformation nearestLeft, Transformation nearestRight) {
		
		public static Keyframe of(final Transformation self) {
			return new Keyframe(Optional.of(self), self, self);
		}
		
		public static Keyframe of(final Transformation left, final Transformation right) {
			return new Keyframe(Optional.empty(), left, right);
		}
	}
	
	public record Transformation(Vector3d translation, Vector3d rotation, Vector3d scale, Matrix4d matrix) {
		
		public static Transformation ZERO = Transformation.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
		
		public static Transformation of(final Vector3d translation, final Vector3d rotation, final Vector3d scale) {
			final Matrix4d matrix = Matrix4d.createTranslation(translation)
					.mul(ModelMath.rot2mat(Vector3d.ZERO, rotation))
					.mul(Matrix4d.createScaling(scale.toVector4(1)));
			return new Transformation(translation, rotation, scale, matrix);
		}
		
		@Override
		public int hashCode() {
			return this.matrix.hashCode();
		}
		
		@Override
		public boolean equals(Object obj) {
			return obj == this || (obj instanceof final Transformation that && this.matrix.equals(that.matrix));
		}
	}
}
