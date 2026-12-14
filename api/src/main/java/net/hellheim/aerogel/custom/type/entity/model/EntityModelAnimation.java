package net.hellheim.aerogel.custom.type.entity.model;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import org.spongepowered.math.GenericMath;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.hellheim.aerogel.codec.LateBoundIdMapper;
import net.hellheim.aerogel.codec.list.MathCodecs;
import net.hellheim.aerogel.proxy.solid.codec.MapCodecProxy;

public class EntityModelAnimation {
	
	public record Keyframe(int time, Vector3d pre, Vector3d post) {
	
	}
	
	public interface Interpolation extends MapCodecProxy<Interpolation> {
		
		LateBoundIdMapper<String, MapCodec<? extends Interpolation>> ID_MAPPER = new LateBoundIdMapper<>();
		
		Codec<Interpolation> CODEC = Interpolation.ID_MAPPER.codec(Codec.STRING)
				.dispatch(Interpolation::mapCodec, Function.identity());
		
		Vector3d evaluate(Vector3d a, Vector3d b, double t);
		
		Quaterniond evaluate(Quaterniond a, Quaterniond b, double t);
		
		Quaterniond evaluateSmooth(Quaterniond a, Quaterniond b, double t);
		
		record Linear() implements Interpolation {
			
			public static final Linear INSTANCE = new Linear();
			
			public static final MapCodec<Linear> MAP_CODEC = MapCodec.unit(Linear.INSTANCE);
			
			@Override
			public Vector3d evaluate(final Vector3d a, final Vector3d b, final double t) {
				return GenericMath.lerp(a, b, t);
			}
			
			@Override
			public Quaterniond evaluate(final Quaterniond a, final Quaterniond b, final double t) {
				return GenericMath.lerp(a, b, t);
			}
			
			@Override
			public Quaterniond evaluateSmooth(final Quaterniond a, final Quaterniond b, final double t) {
				return GenericMath.slerp(a, b, t);
			}
			
			@Override
			public MapCodec<? extends Interpolation> mapCodec() {
				return MAP_CODEC;
			}
		}
		
		final class BezierCubic implements Interpolation {
			
			public static final MapCodec<BezierCubic> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
					MathCodecs.VECTOR3D.fieldOf("v1").forGetter(BezierCubic::v1),
					MathCodecs.VECTOR3D.fieldOf("v2").forGetter(BezierCubic::v2)
			).apply(instance, BezierCubic::new));
			
			private final Vector3d v1;
			private final Vector3d v2;
			private final Quaterniond q1;
			private final Quaterniond q2;
			
			public BezierCubic(final Vector3d v1, final Vector3d v2) {
				this.v1 = Objects.requireNonNull(v1, "v1");
				this.v2 = Objects.requireNonNull(v2, "v2");
				this.q1 = ModelMath.rot2quat(v1);
				this.q2 = ModelMath.rot2quat(v2);
			}
			
			public Vector3d v1() {
				return this.v1;
			}
			
			public Vector3d v2() {
				return this.v2;
			}
			
			private double evaluateV(final Vector3d a, final Vector3d b, final double t, final ToDoubleFunction<Vector3d> component) {
				final double s = 1 - t;
				return s*s*s*component.applyAsDouble(a) + 3*s*s*t*component.applyAsDouble(this.v1) + 3*s*t*t*component.applyAsDouble(this.v2) + t*t*t*component.applyAsDouble(b);
			}
			
			private double evaluateQ(final Quaterniond a, final Quaterniond b, final double t, final ToDoubleFunction<Quaterniond> component) {
				final double s = 1 - t;
				return s*s*s*component.applyAsDouble(a) + 3*s*s*t*component.applyAsDouble(this.q1) + 3*s*t*t*component.applyAsDouble(this.q2) + t*t*t*component.applyAsDouble(b);
			}
			
			@Override
			public Vector3d evaluate(final Vector3d a, final Vector3d b, final double t) {
				return new Vector3d(
						this.evaluateV(a, b, t, Vector3d::x),
						this.evaluateV(a, b, t, Vector3d::y),
						this.evaluateV(a, b, t, Vector3d::z)
				);
			}
			
			@Override
			public Quaterniond evaluate(final Quaterniond a, final Quaterniond b, final double t) {
				return new Quaterniond(
						this.evaluateQ(a, b, t, Quaterniond::x),
						this.evaluateQ(a, b, t, Quaterniond::y),
						this.evaluateQ(a, b, t, Quaterniond::z),
						this.evaluateQ(a, b, t, Quaterniond::w)
				).normalize();
			}
			
			@Override
			public Quaterniond evaluateSmooth(final Quaterniond a, final Quaterniond b, final double t) {
				final Quaterniond
						s1 = GenericMath.slerp(a, this.q1, t),
						s2 = GenericMath.slerp(this.q1, this.q2, t),
						s3 = GenericMath.slerp(this.q2, b, t);
				return GenericMath.slerp(
						GenericMath.slerp(s1, s2, t),
						GenericMath.slerp(s2, s3, t),
						t
				);
			}
			
			@Override
			public MapCodec<? extends Interpolation> mapCodec() {
				return MAP_CODEC;
			}
		}
	}
}
