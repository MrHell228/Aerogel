package net.hellheim.aerogel.custom.type.entity.model;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.hellheim.aerogel.Aerogel;
import net.hellheim.aerogel.codec.list.RegistryCodecs;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.data.type.StringRepresentable;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.util.Direction;
import org.spongepowered.math.matrix.Matrix2d;
import org.spongepowered.math.vector.Vector3d;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.hellheim.aerogel.codec.LateBoundIdMapper;
import net.hellheim.aerogel.codec.StringRepresentableCodec;
import net.hellheim.aerogel.codec.list.ExtraCodecs;
import net.hellheim.aerogel.codec.list.MathCodecs;
import net.hellheim.aerogel.codec.list.SpongeCodecs;
import net.hellheim.aerogel.custom.type.entity.model.ModelRig.Loop;
import net.hellheim.aerogel.proxy.solid.codec.MapCodecProxy;

public record BlockBenchModel(
		Map<UUID, Element> elements,
		Map<UUID, Group> groups,
		List<Outliner> outliner,
		List<Texture> textures,
		List<Animation> animations,
		List<TreeNode> root
) {
	
	public static final Codec<String> VERSION_CODEC = Codec.STRING.fieldOf("format_version").codec().fieldOf("meta").codec();
	
	public static final Codec<BlockBenchModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Element.MAP_CODEC.optionalFieldOf("elements", Map.of()).forGetter(BlockBenchModel::elements),
			Group.MAP_CODEC.optionalFieldOf("groups", Map.of()).forGetter(BlockBenchModel::groups),
			Outliner.CODEC.listOf().optionalFieldOf("outliner", List.of()).forGetter(BlockBenchModel::outliner),
			Texture.CODEC.listOf().optionalFieldOf("textures", List.of()).forGetter(BlockBenchModel::textures),
			Animation.CODEC.listOf().optionalFieldOf("animations", List.of()).forGetter(BlockBenchModel::animations)
	).apply(instance, BlockBenchModel::new));
	
	public BlockBenchModel(final Map<UUID, Element> elements, final Map<UUID, Group> groups, final List<Outliner> outliner, final List<Texture> textures, final List<Animation> animations) {
		final Map<UUID, Group> resolved = new HashMap<>(groups);
		final List<TreeNode> root = outliner.stream().map(child -> resolve(resolved, elements, child)).toList();
		this(elements, resolved, outliner, textures, animations, root);
	}
	
	public BlockBenchModel(final Map<UUID, Element> elements, final Map<UUID, Group> groups, final List<Outliner> outliner, final List<Texture> textures, final List<Animation> animations, final List<TreeNode> root) {
		this.elements = Map.copyOf(elements);
		this.groups = Map.copyOf(groups);
		this.outliner = List.copyOf(outliner);
		this.textures = List.copyOf(textures);
		this.animations = List.copyOf(animations);
		this.root = List.copyOf(root);
	}
	
	/** Keep the first occurrence addressable by name. Disambiguate later clips by their file IDs. */
	public Map<String, Animation> namedAnimations() {
		final Map<String, Animation> named = new HashMap<>();
		for (final Animation animation : this.animations) {
			named.putIfAbsent(animation.name(), animation);
		}
		for (final Animation animation : this.animations) {
			if (named.get(animation.name()) != animation) {
				String alias = animation.name() + "#" + animation.uuid();
				while (named.putIfAbsent(alias, animation) != null) {
					alias += "#";
				}
			}
		}
		return Map.copyOf(named);
	}

	public static DefaultedRegistryType<BlockBenchModel> registry() {
		return Aerogel.Registries.BLOCKBENCH_MODEL;
	}
	
	public static Codec<BlockBenchModel> registryCodec() {
		return RegistryCodecs.BLOCKBENCH_MODEL;
	}
	
	public static DataResult<BlockBenchModel> parse(final JsonElement json) {
		Objects.requireNonNull(json, "json");
		return BlockBenchModel.VERSION_CODEC.decode(JsonOps.INSTANCE, json)
				.mapError(_ -> "Model does not contain version info")
				.map(Pair::getFirst)
				.flatMap(version -> version.equals("5.0")
						? DataResult.success(version)
						: DataResult.error(() -> "Model version is not supported. Supported format is 5.0, but got " + version))
				.flatMap(_ -> BlockBenchModel.CODEC.decode(JsonOps.INSTANCE, json)
						.map(Pair::getFirst));
	}
	
	private static TreeNode resolve(final Map<UUID, Group> groups, final Map<UUID, Element> elements, final Outliner outliner) {
		final @Nullable Group group = groups.get(outliner.uuid());
		if (group != null) {
			final List<TreeNode> members = outliner.children().stream().map(child -> resolve(groups, elements, child)).toList();
			final Group resolved = new Group(group.uniqueId(), group.name(), group.rotation(), members);
			groups.put(resolved.uniqueId(), resolved);
			return resolved;
		}
		
		final @Nullable Element element = elements.get(outliner.uuid());
		if (element != null) {
			return element;
		}
		
		throw new IllegalArgumentException("Unknown uuid " + outliner.uuid());
	}
	
	public sealed interface TreeNode extends ModelTreeNode permits Element, Group {

		@Override
		default String uniqueIdAsName() {
			return this.uniqueId().toString().replace("-", "");
		}
	}
	
	public record Rotation(Vector3d origin, Vector3d rotation) {
		
		public static MapCodec<Rotation> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				MathCodecs.VECTOR3D.fieldOf("origin").forGetter(Rotation::origin),
				MathCodecs.VECTOR3D.optionalFieldOf("rotation", Vector3d.ZERO).forGetter(Rotation::rotation)
		).apply(instance, Rotation::new));
	}
	
	public static abstract sealed class Element
			implements MapCodecProxy<Element>, TreeNode
			permits Element.Cube, Element.Locator, Element.BoundingBox {
		
		public static final LateBoundIdMapper<String, MapCodec<? extends Element>> ID_MAPPER = new LateBoundIdMapper<>();
		
		public static final Codec<Element> CODEC = Element.ID_MAPPER.codec(Codec.STRING)
				.dispatch(Element::mapCodec, Function.identity());
		
		public static final Codec<Map<UUID, Element>> MAP_CODEC = Element.CODEC.listOf().xmap(
				list -> list.stream()
						.collect(Collectors.toUnmodifiableMap(Element::uniqueId, Function.identity())),
				map -> List.copyOf(map.values())
		);
		
		private final UUID uuid;
		private final String name;
		
		public Element(final UUID uuid, final String name) {
			this.uuid = uuid;
			this.name = name;
		}
		
		@Override
		public UUID uniqueId() {
			return this.uuid;
		}
		
		@Override
		public String name() {
			return this.name;
		}
		
		@Override
		public int hashCode() {
			return this.uuid.hashCode();
		}
		
		@Override
		public boolean equals(final Object obj) {
			return this == obj || (obj instanceof final Element el && el.uuid.equals(this.uuid));
		}
		
		public static final class Cube extends Element {
			
			public static final MapCodec<Cube> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
					ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Element::uniqueId),
					Codec.STRING.fieldOf("name").forGetter(Element::name),
					MathCodecs.VECTOR3D.fieldOf("from").forGetter(Cube::from),
					MathCodecs.VECTOR3D.fieldOf("to").forGetter(Cube::to),
					Rotation.MAP_CODEC.forGetter(Cube::rotation),
					Codec.DOUBLE.optionalFieldOf("inflate", 0.0D).forGetter(Cube::inflate),
					Face.MAP_CODEC.fieldOf("faces").forGetter(Cube::faces)
			).apply(instance, Cube::new));
			
			private final Vector3d from;
			private final Vector3d to;
			private final Rotation rotation;
			private final double inflate;
			private final Map<Direction, Face> faces;
			
			public Cube(final UUID uuid, final String name, final Vector3d from, final Vector3d to, final Rotation rotation, final double inflate, final Map<Direction, Face> faces) {
				super(uuid, name);
				this.from = from;
				this.to = to;
				this.rotation = rotation;
				this.inflate = inflate;
				this.faces = faces;
			}
			
			public Vector3d from() {
				return this.from;
			}
			
			public Vector3d to() {
				return this.to;
			}
			
			public Rotation rotation() {
				return this.rotation;
			}
			
			public double inflate() {
				return this.inflate;
			}
			
			public Map<Direction, Face> faces() {
				return this.faces;
			}
			
			@Override
			public MapCodec<? extends Element> mapCodec() {
				return MAP_CODEC;
			}
			
			public record Face(Matrix2d uv, int texture, int rotation) {

				public Face(final Matrix2d uv, final int texture) {
					this(uv, texture, 0);
				}
				
				public static final Codec<Face> CODEC = RecordCodecBuilder.create(instance -> instance.group(
						MathCodecs.MATRIX2D.fieldOf("uv").forGetter(Face::uv),
						// texture can be NULL so its skipped there
						Codec.INT.optionalFieldOf("texture", -1).forGetter(Face::texture),
						Codec.INT.optionalFieldOf("rotation", 0).forGetter(Face::rotation)
				).apply(instance, Face::new));
				
				public static final Codec<Map<Direction, Face>> MAP_CODEC = Codec.unboundedMap(SpongeCodecs.CARDINAL_DIRECTION, Face.CODEC).xmap(
						map -> map.entrySet().stream()
								.filter(e -> e.getValue().texture() != -1)
								.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)),
						Function.identity()
				);
			}
		}
		
		public static final class Locator extends Element {
			
			public static final MapCodec<Locator> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
					ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Element::uniqueId),
					Codec.STRING.fieldOf("name").forGetter(Element::name),
					MathCodecs.VECTOR3D.fieldOf("position").forGetter(Locator::position),
					MathCodecs.VECTOR3D.fieldOf("rotation").forGetter(Locator::rotation)
			).apply(instance, Locator::new));
			
			private final Vector3d position;
			private final Vector3d rotation;
			
			public Locator(final UUID uuid, final String name, final Vector3d position, final Vector3d rotation) {
				super(uuid, name);
				this.position = position;
				this.rotation = rotation;
			}
			
			public Vector3d position() {
				return this.position;
			}
			
			public Vector3d rotation() {
				return this.rotation;
			}
			
			@Override
			public MapCodec<? extends Element> mapCodec() {
				return MAP_CODEC;
			}
		}
		
		public static final class BoundingBox extends Element {
			
			public static final MapCodec<BoundingBox> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
					ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Element::uniqueId),
					Codec.STRING.fieldOf("name").forGetter(Element::name),
					MathCodecs.VECTOR3D.fieldOf("from").forGetter(BoundingBox::from),
					MathCodecs.VECTOR3D.fieldOf("to").forGetter(BoundingBox::to),
					Codec.STRING.sizeLimitedListOf(2).optionalFieldOf("function", List.of()).forGetter(BoundingBox::function)
			).apply(instance, BoundingBox::new));
			
			private final Vector3d from;
			private final Vector3d to;
			private final List<String> function;
			
			public BoundingBox(final UUID uuid, final String name, final Vector3d from, final Vector3d to, final List<String> function) {
				super(uuid, name);
				this.from = from;
				this.to = to;
				this.function = List.copyOf(function);
			}
			
			public Vector3d from() {
				return this.from;
			}
			
			public Vector3d to() {
				return this.to;
			}
			
			public List<String> function() {
				return this.function;
			}
			
			@Override
			public MapCodec<? extends Element> mapCodec() {
				return MAP_CODEC;
			}
			
			public record Function(String name) {}
		}
	}
	
	public record Group(UUID uniqueId, String name, Rotation rotation, List<TreeNode> children)
			implements TreeNode, ModelTreeNode.Group {
		
		public static final Codec<BlockBenchModel.Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Group::uniqueId),
				Codec.STRING.fieldOf("name").forGetter(Group::name),
				Rotation.MAP_CODEC.forGetter(BlockBenchModel.Group::rotation)
		).apply(instance, (uuid, name, rotation) ->
				new BlockBenchModel.Group(uuid, name, rotation, List.of())));
		
		public static final Codec<Map<UUID, BlockBenchModel.Group>> MAP_CODEC = BlockBenchModel.Group.CODEC.listOf().xmap(
				list -> list.stream()
						.collect(Collectors.toUnmodifiableMap(Group::uniqueId, Function.identity())),
				map -> List.copyOf(map.values())
		);
		
		public Group {
			children = List.copyOf(children);
		}
	}
	
	public record Outliner(UUID uuid, List<Outliner> children) {
		
		public static final Codec<Outliner> CODEC = Codec.recursive("outliner", self -> Codec.withAlternative(
				RecordCodecBuilder.create(instance -> instance.group(
						ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Outliner::uuid),
						self.listOf().optionalFieldOf("children", List.of()).forGetter(Outliner::children)
				).apply(instance, Outliner::new)),
				ExtraCodecs.UNIQUE_ID.xmap(uuid -> new Outliner(uuid, List.of()), Outliner::uuid)
		));
	}
	
	public record Texture(UUID uuid, String name, String id, int width, int height, int uvWidth, int uvHeight, String source) {
		
		public static final Codec<Texture> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Texture::uuid),
				Codec.STRING.fieldOf("name").forGetter(Texture::name),
				Codec.STRING.fieldOf("id").forGetter(Texture::id),
				Codec.INT.fieldOf("width").forGetter(Texture::width),
				Codec.INT.fieldOf("height").forGetter(Texture::height),
				Codec.INT.fieldOf("uv_width").forGetter(Texture::uvWidth),
				Codec.INT.fieldOf("uv_height").forGetter(Texture::uvHeight),
				Codec.STRING.optionalFieldOf("source", "").forGetter(Texture::source)
		).apply(instance, Texture::new));
	}
	
	public record Animation(UUID uuid, String name, double length, Map<UUID, Animator> animators, Optional<Animator> effects, Loop loop) {

		private static final Codec<Loop> LOOP = Codec.stringResolver(value -> value.name().toLowerCase(Locale.ROOT),
				name -> switch (name) {
					case "once" -> Loop.ONCE;
					case "hold" -> Loop.HOLD;
					case "loop" -> Loop.LOOP;
					default -> null;
				});

		public static final Codec<Animation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ExtraCodecs.UNIQUE_ID.fieldOf("uuid").forGetter(Animation::uuid),
				Codec.STRING.fieldOf("name").forGetter(Animation::name),
				Codec.doubleRange(0, Double.MAX_VALUE).optionalFieldOf("length", 0.0D).forGetter(Animation::length),
				Animator.MAP_CODEC.optionalFieldOf("animators", Pair.of(Map.of(), Optional.empty())).forGetter(anim -> Pair.of(anim.animators(), anim.effects())),
				LOOP.optionalFieldOf("loop", Loop.ONCE).forGetter(Animation::loop)
		).apply(instance, (uuid, name, length, pair, loop) -> new Animation(uuid, name, length, pair.getFirst(), pair.getSecond(), loop)));
		
		public record Animator(boolean globalRotation, boolean quaternionInterpolation, List<Keyframe<?>> keyframes) {
			
			public static final Codec<Animator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
					Codec.BOOL.optionalFieldOf("rotation_global", false).forGetter(Animator::globalRotation),
					Codec.BOOL.optionalFieldOf("quaternion_interpolation", false).forGetter(Animator::quaternionInterpolation),
					Keyframe.CODEC.listOf().optionalFieldOf("keyframes", List.of()).forGetter(Animator::keyframes)
			).apply(instance, Animator::new));
			
			public static final Codec<Pair<Map<UUID, Animator>, Optional<Animator>>> MAP_CODEC = ExtraCodecs.catchDecoderException(Codec.unboundedMap(Codec.STRING, Animator.CODEC).xmap(
					map -> {
						final Map<UUID, Animator> newMap = new HashMap<>();
						map.forEach((key, value) -> {
							if (!"effects".equals(key)) {
								newMap.put(UUID.fromString(key), value);
							}
						});
						return Pair.of(Map.copyOf(newMap), Optional.ofNullable(map.get("effects")));
					},
					map -> {
						final Map<String, Animator> newMap = new HashMap<>();
						map.getFirst().forEach((uuid, animator) -> newMap.put(uuid.toString(), animator));
						map.getSecond().ifPresent(effects -> newMap.put("effects", effects));
						return newMap;
					}
			));
			
			public record Keyframe<T extends Keyframe.DataPoint>(double time, Interpolation interpolation, Channel<T> channel, List<T> dataPoints, Handles handles) {

				public Keyframe(final double time, final Interpolation interpolation, final Channel<T> channel, final List<T> dataPoints) {
					this(time, interpolation, channel, dataPoints, Handles.DEFAULT);
				}

				public record Handles(Vector3d leftTime, Vector3d leftValue, Vector3d rightTime, Vector3d rightValue) {

					public static final Handles DEFAULT = new Handles(Vector3d.ONE.mul(-0.1), Vector3d.ZERO, Vector3d.ONE.mul(0.1), Vector3d.ZERO);
				}

				private static final MapCodec<Handles> HANDLES_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
						MathCodecs.VECTOR3D.optionalFieldOf("bezier_left_time", Handles.DEFAULT.leftTime()).forGetter(Handles::leftTime),
						MathCodecs.VECTOR3D.optionalFieldOf("bezier_left_value", Handles.DEFAULT.leftValue()).forGetter(Handles::leftValue),
						MathCodecs.VECTOR3D.optionalFieldOf("bezier_right_time", Handles.DEFAULT.rightTime()).forGetter(Handles::rightTime),
						MathCodecs.VECTOR3D.optionalFieldOf("bezier_right_value", Handles.DEFAULT.rightValue()).forGetter(Handles::rightValue)
				).apply(instance, Handles::new));
				
				private static final MapCodec<Pair<Channel<?>, List<?>>> DATA_POINTS_CODEC = new MapCodec<Pair<Channel<?>, List<?>>>() {
					
					static <E> DataResult<Pair<Channel<?>, List<?>>> decodeRaw(final DynamicOps<E> ops, final E pointsInput, final Channel<?> channel) {
						return channel.listCodec().decode(ops, pointsInput)
								.map(Pair::getFirst)
								.map(points -> Pair.of(channel, points));
					}
					
					static <E, T extends Keyframe.DataPoint> DataResult<E> encodeRaw(final DynamicOps<E> ops, final Channel<T> channel, final List<?> points) {
						return channel.listCodec().encode((List<T>) points, ops, ops.emptyList());
					}
					
					@Override
					public <E> Stream<E> keys(DynamicOps<E> ops) {
						return Stream.of(ops.createString("channel"), ops.createString("data_points"));
					}
					
					@Override
					public <E> DataResult<Pair<Channel<?>, List<?>>> decode(final DynamicOps<E> ops, final MapLike<E> input) {
						return Optional.ofNullable(input.get("channel"))
								.map(ops::getStringValue)
								.orElseGet(() -> DataResult.error(() -> "No element channel in the map " + input))
								.flatMap(channelName ->
										Optional.ofNullable(Channel.ID_MAPPER.get(channelName))
										.map(DataResult::success)
										.orElseGet(() -> DataResult.error(() -> "Unknown channel " + channelName)))
								.flatMap(channel -> Optional.ofNullable(input.get("data_points"))
										.map(pointsInput -> decodeRaw(ops, pointsInput, channel))
										.orElseGet(() -> DataResult.error(() -> "No element channel in the map " + input)));
					}
					
					@Override
					public <E> RecordBuilder<E> encode(final Pair<Channel<?>, List<?>> input, final DynamicOps<E> ops, final RecordBuilder<E> prefix) {
						return prefix
								.add("channel", ops.createString(input.getFirst().name()))
								.add("data_points", encodeRaw(ops, input.getFirst(), input.getSecond()));
					}
				};
				
				public static final Codec<Keyframe<?>> CODEC = RecordCodecBuilder.create(instance -> instance.group(
						Codec.doubleRange(0, Double.MAX_VALUE).fieldOf("time").forGetter(Keyframe::time),
						Interpolation.CODEC.optionalFieldOf("interpolation", Interpolation.LINEAR).forGetter(Keyframe::interpolation),
						DATA_POINTS_CODEC.forGetter(frame -> Pair.of(frame.channel(), frame.dataPoints())),
						HANDLES_CODEC.forGetter(Keyframe::handles)
				).apply(instance, (time, interpolation, pair, handles) -> Keyframe.fromRaw(time, interpolation, pair.getFirst(), pair.getSecond(), handles)));
				
				private static <T extends DataPoint> Keyframe<T> fromRaw(double time, Interpolation interpolation, Channel<T> channel, List<?> dataPoints, Handles handles) {
					return new Keyframe<>(time, interpolation, channel, (List<T>) dataPoints, interpolation == Interpolation.BEZIER ? handles : Handles.DEFAULT);
				}
				
				public record Channel<T extends DataPoint>(String name, Codec<List<T>> listCodec) {
					
					private static final BiMap<String, Channel<?>> ID_MAPPER = HashBiMap.create();
					
					public static final Channel<DataPoint.XYZ> ROTATION = new Channel<>("rotation", DataPoint.XYZ.CODEC.listOf(1, 2));
					public static final Channel<DataPoint.XYZ> POSITION = new Channel<>("position", DataPoint.XYZ.CODEC.listOf(1, 2));
					public static final Channel<DataPoint.XYZ> SCALE = new Channel<>("scale", DataPoint.XYZ.CODEC.listOf(1, 2));
					public static final Channel<DataPoint.Particle> PARTICLE = new Channel<>("particle", DataPoint.Particle.CODEC.listOf(1, Integer.MAX_VALUE));
					public static final Channel<DataPoint.Sound> SOUND = new Channel<>("sound", DataPoint.Sound.CODEC.listOf(1, Integer.MAX_VALUE));
					public static final Channel<DataPoint.Timeline> TIMELINE = new Channel<>("timeline", DataPoint.Timeline.CODEC.listOf(1, 1));
					
					public Channel(final String name, final Codec<List<T>> listCodec) {
						this.name = name;
						this.listCodec = listCodec;
						ID_MAPPER.put(name, this);
					}
				}
				
				public interface DataPoint {
					
					record XYZ(double x, double y, double z) implements DataPoint {
						
						private static final Codec<Double> DOUBLE_STRING = Codec.withAlternative(
								ExtraCodecs.catchDecoderException(Codec.STRING.xmap(Double::valueOf, Object::toString)), Codec.DOUBLE)
								.validate(value -> Double.isFinite(value) ? DataResult.success(value) : DataResult.error(() -> "Non-finite keyframe value"));
						
						public static final Codec<XYZ> CODEC = RecordCodecBuilder.create(instance -> instance.group(
								DOUBLE_STRING.fieldOf("x").forGetter(XYZ::x),
								DOUBLE_STRING.fieldOf("y").forGetter(XYZ::y),
								DOUBLE_STRING.fieldOf("z").forGetter(XYZ::z)
						).apply(instance, XYZ::new));
					}
					
					record Particle(String effect, String locator, String script, String file, boolean bindToActor) implements DataPoint {
						
						public static final Codec<Particle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
								Codec.STRING.optionalFieldOf("effect", "").forGetter(Particle::effect),
								Codec.STRING.optionalFieldOf("locator", "").forGetter(Particle::locator),
								Codec.STRING.optionalFieldOf("script", "").forGetter(Particle::script),
								Codec.STRING.optionalFieldOf("file", "").forGetter(Particle::file),
								Codec.BOOL.optionalFieldOf("bind_to_actor", false).forGetter(Particle::bindToActor)
						).apply(instance, Particle::new));
					}
					
					record Sound(String effect, String locator, String file, boolean bindToActor) implements DataPoint {
						
						public static final Codec<Sound> CODEC = RecordCodecBuilder.create(instance -> instance.group(
								Codec.STRING.optionalFieldOf("effect", "").forGetter(Sound::effect),
								Codec.STRING.optionalFieldOf("locator", "").forGetter(Sound::locator),
								Codec.STRING.optionalFieldOf("file", "").forGetter(Sound::file),
								Codec.BOOL.optionalFieldOf("bind_to_actor", false).forGetter(Sound::bindToActor)
						).apply(instance, Sound::new));
					}
					
					record Timeline(String script) implements DataPoint {
						
						public static final Codec<Timeline> CODEC = RecordCodecBuilder.create(instance -> instance.group(
								Codec.STRING.optionalFieldOf("script", "").forGetter(Timeline::script)
						).apply(instance, Timeline::new));
					}
				}
				
				public enum Interpolation implements StringRepresentable {
					CATMULLROM,
					LINEAR,
					BEZIER,
					STEP;
					
					public static final Codec<Interpolation> CODEC = Codec.lazyInitialized(() -> StringRepresentableCodec.fromValues(Interpolation::values));
					
					@Override
					public String serializationString() {
						return this.name().toLowerCase(Locale.ROOT);
					}
				}
			}
		}
	}
}
