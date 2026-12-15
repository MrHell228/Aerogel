package net.hellheim.aerogel.custom.type.entity.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntFunction;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.display.ItemDisplayTypes;
import org.spongepowered.api.util.Transform;
import org.spongepowered.math.imaginary.Quaterniond;
import org.spongepowered.math.matrix.Matrix2d;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector4d;

import net.hellheim.aerogel.custom.type.entity.model.BlockBenchModel.Element.Cube;
import net.hellheim.aerogel.resourcepack.ItemTransform;
import net.hellheim.aerogel.resourcepack.Model;
import net.hellheim.aerogel.resourcepack.ModelPart;
import net.hellheim.aerogel.resourcepack.ModelPartFace;
import net.hellheim.aerogel.resourcepack.ModelPartRotation;
import net.hellheim.aerogel.resourcepack.TextureSlot;
import net.hellheim.aerogel.util.GeomUtil;
import net.hellheim.aerogel.util.ModelUtil;

/**
 * BlockBench -> Minecraft model converter
 */
public final class BB2MC {
	
	public static Map<ResourceKey, Model> convert(
			final ResourceKey key, final BlockBenchModel bbmodel,
			final ItemTransform display, boolean flatten
	) {
		final Geometry geometry = new Geometry(bbmodel);
		final Map<Integer, ResolvedTexture> textures = textures(key, bbmodel);
		if (flatten) {
			return Map.of(flattenedKey(key), geometry.flatten(textures::get, display));
		}
		final Map<ResourceKey, Model> models = new HashMap<>();
		for (final Group group : geometry.groups) {
			models.put(group.key(key), bake(group.baked(), textures::get, display));
		}
		return models;
	}

	public static ResourceKey flattenedKey(final ResourceKey key) {
		return ModelUtil.suffix(key, "/flattened");
	}

	public static ResourceKey textureKey(final ResourceKey key, final int index) {
		return ModelUtil.affix(key, "item/", "/" + index);
	}

	private static Map<Integer, ResolvedTexture> textures(final ResourceKey key, final BlockBenchModel model) {
		final Map<Integer, ResolvedTexture> textures = new HashMap<>();
		for (final BlockBenchModel.Texture texture : model.textures()) {
			final int id = textures.size();
			textures.put(id, new ResolvedTexture(calculateUVScale(texture.uvWidth()), calculateUVScale(texture.uvHeight()),
					TextureSlot.of("slot" + id), textureKey(key, id)));
		}
		return textures;
	}

	/** Resource pack geometry and display attachments are generated together from the same groups. */
	public record Compiled(Model flattened, Map<ResourceKey, Model> parts, Optional<AnimatedEntityModel> entity) {
	}

	public static Compiled compile(final ResourceKey key, final BlockBenchModel model) {
		final Geometry geometry = new Geometry(model);
		final Map<Integer, ResolvedTexture> textures = textures(key, model);
		final Map<ResourceKey, Model> models = new HashMap<>();
		final List<AnimatedEntityModel.Part> parts = new ArrayList<>();
		for (final Group group : geometry.groups) {
			if (group.cubes().isEmpty()) {
				continue;
			}
			final ResourceKey item = group.key(key);
			final double scale = calculatePositionScale(group.cubes());
			models.put(item, convertCubes(group.cubes(), textures::get, ItemTransform.DEFAULT, false, scale));
			parts.add(AnimatedEntityModel.Part.item(group.joint(), displayTransform(scale), item));
		}

		final Model flattened = geometry.flatten(textures::get, ItemTransform.DEFAULT);
		if (parts.isEmpty()) {
			return new Compiled(flattened, Map.of(), Optional.empty());
		}
		final ModelRig rig = new ModelRig(geometry.joints);
		final Map<String, ModelRig.Clip> clips = new HashMap<>();
		model.namedAnimations().forEach((name, animation) ->
				clips.put(name, BlockBenchAnimation.compile(rig, geometry.bones, animation)));
		return new Compiled(flattened, Map.copyOf(models), Optional.of(new AnimatedEntityModel(rig, parts, clips)));
	}

	// Undo item centering, the renderer's half turn and the exporter's coordinate scaling.
	static Matrix4d displayTransform(final double scale) {
		final double inverse = 1 / scale;
		return Matrix4d.createScaling(inverse, inverse, inverse, 1)
				.mul(Matrix4d.createTranslation(0.5, 0.5, 0.5))
				.mul(Matrix4d.createRotation(Quaterniond.fromAngleDegAxis(180, Vector3d.UNIT_Y)));
	}

	private record Group(String id, int joint, Matrix4d rest, List<Cube> cubes) {

		ResourceKey key(final ResourceKey model) {
			return ModelUtil.suffix(model, "/" + this.id);
		}

		List<Cube> baked() {
			return this.cubes.stream().map(cube -> transform(cube, this.rest)).toList();
		}
	}

	private static final class Geometry {

		private final Map<UUID, BlockBenchModel.Group> bones = new HashMap<>();
		private final List<ModelRig.Joint> joints = new ArrayList<>();
		private final List<Group> groups = new ArrayList<>();

		Geometry(final BlockBenchModel model) {
			this.collect("root", 0, Matrix4d.IDENTITY, model.root());
		}

		private void collect(final String id, final int parent, final Matrix4d rest, final List<BlockBenchModel.TreeNode> members) {
			final List<Cube> cubes = new ArrayList<>();
			this.groups.add(new Group(id, parent, rest, cubes));
			for (final var member : members) {
				if (member instanceof final Cube cube) {
					cubes.add(cube);
				} else if (member instanceof final BlockBenchModel.Group group) {
					this.bones.put(group.uniqueId(), group);
					final var transform = group.rotation();
					final Quaterniond rotation = ModelMath.rot2quat(transform.rotation());
					final Vector3d origin = transform.origin();
					this.joints.add(new ModelRig.Joint(group.uniqueIdAsName(), parent, origin.div(16), rotation));
					this.collect(group.uniqueIdAsName(), this.joints.size(),
							rest.mul(ModelRig.localMatrix(origin, Vector3d.ZERO, rotation, Vector3d.ONE)), group.children());
				}
			}
		}

		Model flatten(final IntFunction<ResolvedTexture> textures, final ItemTransform display) {
			final List<Cube> cubes = new ArrayList<>();
			this.groups.forEach(group -> cubes.addAll(group.baked()));
			return bake(cubes, textures, display);
		}
	}

	public static Model convertCubes(
			final Map<BlockBenchModel.Element.Cube, Matrix4d> cubes,
			final IntFunction<ResolvedTexture> textureMapper,
			final ItemTransform display
	) {
		final List<Cube> baked = new ArrayList<>();
		cubes.forEach((cube, matrix) -> baked.add(transform(cube, matrix)));
		return bake(baked, textureMapper, display);
	}

	// Opposite rotations around different pivots may leave a pure translation.
	// Move the bounds along with the pivot before fitting the model into item coordinates.
	private static Cube transform(final Cube cube, final Matrix4d parent) {
		if (parent.equals(Matrix4d.IDENTITY)) {
			return cube;
		}
		final Vector3d origin = cube.rotation().origin();
		final Vector3d pivot = parent.transform(new Vector4d(origin, 1)).toVector3();
		final Vector3d shift = pivot.sub(origin);
		final Matrix4d combined = parent.mul(Matrix4d.createRotation(ModelMath.rot2quat(cube.rotation().rotation())));
		return new Cube(cube.uniqueId(), cube.name(), cube.from().add(shift), cube.to().add(shift),
				new BlockBenchModel.Rotation(pivot, ModelMath.angles(combined)), cube.inflate(), cube.faces());
	}

	private static Model bake(final List<Cube> cubes, final IntFunction<ResolvedTexture> textures, final ItemTransform display) {
		return convertCubes(cubes, textures, display, true, calculatePositionScale(cubes));
	}

	private static Model convertCubes(
			final List<Cube> cubes,
			final IntFunction<ResolvedTexture> textureMapper, final ItemTransform display, final boolean bakeDisplay,
			final double positionScale
	) {
		return Model.builder()
				.textures(builder -> {
					final var addedTextures = new HashSet<Integer>();
					cubes.forEach(cube -> cube.faces().forEach((_, face) -> {
						final int texture = face.texture();
						if (addedTextures.add(texture)) {
							final ResolvedTexture resolved = textureMapper.apply(texture);
							if (resolved == null) {
								throw new IllegalArgumentException("Unknown texture " + texture + " on cube " + cube.name());
							}
							builder.put(resolved.slot(), resolved.key());
						}
					}));
				})
				.display(builder -> {
					if (bakeDisplay) {
						final double inversePositionScale = 1.0D / positionScale;
						final Transform zeroTransform = Transform.of(Vector3d.ZERO, Vector3d.ZERO, Vector3d.ONE);
						final Transform displayTransform = Transform.of(
								Vector3d.ZERO,
								Vector3d.ZERO,
								new Vector3d(inversePositionScale, inversePositionScale, inversePositionScale));
						ItemDisplayTypes.registry().stream().forEach(type ->
								builder.put(type, displayTransform.add(display.transforms().getOrDefault(type, zeroTransform))));
					}
				})
				.parts(cubes.stream()
						.map(cube -> convertCube(cube, positionScale, textureMapper))
						.toList())
				.build();
	}
	
	public static ModelPart convertCube(
			final BlockBenchModel.Element.Cube cube, final Matrix4d additionalTransform,
			final double positionScale, final IntFunction<ResolvedTexture> textureMapper
	) {
		return convertCube(transform(cube, additionalTransform), positionScale, textureMapper);
	}

	private static ModelPart convertCube(final Cube cube, final double positionScale, final IntFunction<ResolvedTexture> textureMapper) {
		final double inflate = cube.inflate();
		final BlockBenchModel.Rotation finalRotation = cube.rotation();

		final ModelPart.Builder builder = ModelPart.builder()
				.from(cube.from().sub(inflate, inflate, inflate).mul(positionScale))
				.to(cube.to().add(inflate, inflate, inflate).mul(positionScale))
				.rotation(ModelPartRotation.of(finalRotation.origin().mul(positionScale), finalRotation.rotation(), false));
		
		cube.faces().forEach((dir, face) -> {
			final ResolvedTexture texture = textureMapper.apply(face.texture());
			final Matrix2d uv = face.uv();
			builder.face(dir, ModelPartFace.builder()
					.uv(Matrix2d.from(
							uv.get(0, 0) * texture.uScale(), uv.get(0, 1) * texture.vScale(),
							uv.get(1, 0) * texture.uScale(), uv.get(1, 1) * texture.vScale())
					)
					.rotation(GeomUtil.rotations().get(Math.floorMod(face.rotation() / 90, 4)))
					.texture(texture.slot())
					.build());
		});
		
		return builder.build();
	}
	
	public static double calculateUVScale(final int original) {
		return calculateUVScale((double) original);
	}

	public static double calculateUVScale(double original) {
		if (original <= 0 || !Double.isFinite(original)) {
			throw new IllegalArgumentException("Invalid texture UV size: " + original);
		}
		return 16.0D / original;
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
		if (!Double.isFinite(value)) {
			throw new IllegalArgumentException("Invalid cube coordinate: " + value);
		}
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
