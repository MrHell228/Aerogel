package net.hellheim.aerogel.custom.type.entity.model.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.hellheim.aerogel.codec.LateBoundIdMapper;
import net.hellheim.aerogel.proxy.solid.codec.MapCodecProxy;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.vector.Vector3d;

import java.util.function.Function;

public interface AnimationDetailing extends MapCodecProxy<AnimationDetailing> {
	
	LateBoundIdMapper<String, MapCodec<? extends AnimationDetailing>> ID_MAPPER = new LateBoundIdMapper<>();
	
	Codec<AnimationDetailing> CODEC = AnimationDetailing.ID_MAPPER.codec(Codec.STRING)
			.dispatch(AnimationDetailing::mapCodec, Function.identity());
	
	static Step step() {
		return Step.INSTANCE;
	}
	
	static Linear linear() {
		return Linear.INSTANCE;
	}
	
	static Regular regular() {
		return Regular.INSTANCE;
	}
	
	static Smooth smooth() {
		return Smooth.INSTANCE;
	}
	
	AnimationInterpolationKind kind(AnimationInterpolation interpolation, Vector3d a, Vector3d b);
	
	Vector3d evaluate(AnimationInterpolation interpolation, Vector3d a, Vector3d b, double t);
	
	Quaterniond evaluate(AnimationInterpolation interpolation, Quaterniond a, Quaterniond b, double t);
	
	record Step() implements AnimationDetailing {
		
		public static final Step INSTANCE = new Step();
		
		public static final MapCodec<Step> MAP_CODEC = MapCodec.unit(Step.INSTANCE);
		
		@Override
		public AnimationInterpolationKind kind(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b) {
			return AnimationInterpolationKind.STEP;
		}
		
		@Override
		public Vector3d evaluate(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b, final double t) {
			return AnimationInterpolation.step().evaluate(a, b, t);
		}
		
		@Override
		public Quaterniond evaluate(final AnimationInterpolation interpolation, final Quaterniond a, final Quaterniond b, final double t) {
			return AnimationInterpolation.step().evaluate(a, b, t);
		}
		
		@Override
		public MapCodec<? extends AnimationDetailing> mapCodec() {
			return MAP_CODEC;
		}
	}
	
	record Linear() implements AnimationDetailing {
		
		public static final Linear INSTANCE = new Linear();
		
		public static final MapCodec<Linear> MAP_CODEC = MapCodec.unit(Linear.INSTANCE);
		
		@Override
		public AnimationInterpolationKind kind(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b) {
			return AnimationInterpolationKind.LINEAR;
		}
		
		@Override
		public Vector3d evaluate(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b, final double t) {
			return AnimationInterpolation.linear().evaluate(a, b, t);
		}
		
		@Override
		public Quaterniond evaluate(final AnimationInterpolation interpolation, final Quaterniond a, final Quaterniond b, final double t) {
			return AnimationInterpolation.linear().evaluate(a, b, t);
		}
		
		@Override
		public MapCodec<? extends AnimationDetailing> mapCodec() {
			return MAP_CODEC;
		}
	}
	
	record Regular() implements AnimationDetailing {
		
		public static final Regular INSTANCE = new Regular();
		
		public static final MapCodec<Regular> MAP_CODEC = MapCodec.unit(Regular.INSTANCE);
		
		@Override
		public AnimationInterpolationKind kind(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b) {
			return interpolation.kind(a, b);
		}
		
		@Override
		public Vector3d evaluate(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b, final double t) {
			return interpolation.evaluate(a, b, t);
		}
		
		@Override
		public Quaterniond evaluate(final AnimationInterpolation interpolation, final Quaterniond a, final Quaterniond b, final double t) {
			return interpolation.evaluate(a, b, t);
		}
		
		@Override
		public MapCodec<? extends AnimationDetailing> mapCodec() {
			return MAP_CODEC;
		}
	}
	
	record Smooth() implements AnimationDetailing {
		
		public static final Smooth INSTANCE = new Smooth();
		
		public static final MapCodec<Smooth> MAP_CODEC = MapCodec.unit(Smooth.INSTANCE);
		
		@Override
		public AnimationInterpolationKind kind(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b) {
			return interpolation.kind(a, b);
		}
		
		@Override
		public Vector3d evaluate(final AnimationInterpolation interpolation, final Vector3d a, final Vector3d b, final double t) {
			return interpolation.evaluate(a, b, t);
		}
		
		@Override
		public Quaterniond evaluate(final AnimationInterpolation interpolation, final Quaterniond a, final Quaterniond b, final double t) {
			return interpolation.evaluateSmooth(a, b, t);
		}
		
		@Override
		public MapCodec<? extends AnimationDetailing> mapCodec() {
			return MAP_CODEC;
		}
	}
}
