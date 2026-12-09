package net.hellheim.aerogel.resourcepack;

import java.util.Objects;

import com.mojang.serialization.codecs.EitherMapCodec;
import org.spongepowered.api.util.Axis;
import org.spongepowered.math.vector.Vector3d;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.hellheim.aerogel.codec.list.MathCodecs;
import net.hellheim.aerogel.codec.list.SpongeCodecs;

public final class ModelPartRotation {
	
	private static final MapCodec<Either<Pair<Axis, Double>, Vector3d>> ROTATION_CODEC = new EitherMapCodec<>(
			RecordCodecBuilder.<Pair<Axis, Double>>mapCodec(instance -> instance.group(
					SpongeCodecs.AXIS.fieldOf("axis").forGetter(Pair::getFirst),
					Codec.DOUBLE.fieldOf("angle").forGetter(Pair::getSecond)
			).apply(instance, Pair::of)),
			RecordCodecBuilder.<Vector3d>mapCodec(instance -> instance.group(
					Codec.DOUBLE.optionalFieldOf("x", 0.0D).forGetter(Vector3d::x),
					Codec.DOUBLE.optionalFieldOf("y", 0.0D).forGetter(Vector3d::y),
					Codec.DOUBLE.optionalFieldOf("z", 0.0D).forGetter(Vector3d::z)
			).apply(instance, Vector3d::new))
	);
	
	public static final Codec<ModelPartRotation> CODEC = RecordCodecBuilder.<ModelPartRotation>create(
			instance -> instance.group(
					MathCodecs.VECTOR3D.fieldOf("origin").forGetter(ModelPartRotation::origin),
					ModelPartRotation.ROTATION_CODEC.forGetter(ModelPartRotation::rotation),
					Codec.BOOL.fieldOf("rescale").forGetter(ModelPartRotation::rescale)
					).apply(instance, ModelPartRotation::new));
	
	private final Vector3d origin;
	private final Either<Pair<Axis, Double>, Vector3d> rotation;
	private final boolean rescale;
	
	private ModelPartRotation(
		final Vector3d origin, final Either<Pair<Axis, Double>, Vector3d> rotation, final boolean rescale
	) {
		this.origin = origin;
		this.rotation = rotation;
		this.rescale = rescale;
	}
	
	public static ModelPartRotation of(
		final Vector3d origin, final Axis axis, final double angle, final boolean rescale
	) {
		Objects.requireNonNull(origin, "origin");
		Objects.requireNonNull(axis, "axis");
		return new ModelPartRotation(origin, Either.left(Pair.of(axis, angle)), rescale);
	}
	
	public static ModelPartRotation of(
			final Vector3d origin, final Vector3d rotation, final boolean rescale
	) {
		Objects.requireNonNull(origin, "origin");
		Objects.requireNonNull(rotation, "rotation");
		return new ModelPartRotation(origin, Either.right(rotation), rescale);
	}
	
	public static ModelPartRotation of(
			final Vector3d origin, final Either<Pair<Axis, Double>, Vector3d> rotation, final boolean rescale
	) {
		Objects.requireNonNull(origin, "origin");
		Objects.requireNonNull(rotation, "rotation");
		return new ModelPartRotation(origin, rotation, rescale);
	}
	
	public Vector3d origin() {
		return this.origin;
	}
	
	public Either<Pair<Axis, Double>, Vector3d> rotation() {
		return this.rotation;
	}
	
	public boolean rescale() {
		return this.rescale;
	}
	
	public ModelPartRotation withOrigin(final Vector3d origin) {
		return ModelPartRotation.of(origin, this.rotation, this.rescale);
	}
	
	public ModelPartRotation withRotation(final Axis axis, final double angle) {
		return ModelPartRotation.of(this.origin, axis, angle, this.rescale);
	}
	
	public ModelPartRotation withRotation(final Vector3d rotation) {
		return ModelPartRotation.of(this.origin, rotation, this.rescale);
	}
	
	public ModelPartRotation withRescale(final boolean rescale) {
		return ModelPartRotation.of(this.origin, this.rotation, rescale);
	}
}
