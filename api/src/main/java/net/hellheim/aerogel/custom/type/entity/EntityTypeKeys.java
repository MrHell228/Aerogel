package net.hellheim.aerogel.custom.type.entity;

import java.util.List;
import java.util.Set;

import net.hellheim.aerogel.Aerogel;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.entity.EntityCategory;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.ai.goal.GoalExecutorType;
import org.spongepowered.api.entity.ai.goal.GoalExecutorTypes;
import org.spongepowered.api.entity.attribute.AttributeHolder;
import org.spongepowered.api.entity.living.Agent;

import io.leangen.geantyref.TypeToken;
import net.hellheim.aerogel.custom.type.entity.goal.GoalTemplate;
import net.hellheim.aerogel.object.TypedKey;

public final class EntityTypeKeys {
	
	/**
	 * The default {@link AttributeHolder}'s attributes.
	 */
	public static final TypedKey<EntityDefaultAttributes> ATTRIBUTES = TypedKey.of(Aerogel.key("attributes"), EntityDefaultAttributes.class);
	
	/**
	 * @see EntityType#category()
	 */
	public static final TypedKey<EntityCategory> CATEGORY = TypedKey.of(Aerogel.key("category"), EntityCategory.class);
	
	/**
	 * The list of flags that built entity should implement. <br>
	 * The supported flags are catalogued in {@link EntityFlags}.
	 */
	public static final TypedKey<Set<ResourceKey>> FLAGS = TypedKey.of(Aerogel.key("flags"), new TypeToken<Set<ResourceKey>>() {});
	
	/**
	 * @see EntityType#isFlammable()
	 */
	public static final TypedKey<Boolean> FLAMMABLE = TypedKey.of(Aerogel.key("flammable"), Boolean.class);
	
	/**
	 * @see Agent#goal(GoalExecutorType) for {@link GoalExecutorTypes#NORMAL}.
	 */
	public static final TypedKey<List<GoalTemplate<?, ?>>> GOALS_NORMAL = TypedKey.of(Aerogel.key("normal_goals"), new TypeToken<List<GoalTemplate<?, ?>>>() {});
	
	/**
	 * @see Agent#goal(GoalExecutorType) for {@link GoalExecutorTypes#TARGET}.
	 */
	public static final TypedKey<List<GoalTemplate<?, ?>>> GOALS_TARGET = TypedKey.of(Aerogel.key("target_goals"), new TypeToken<List<GoalTemplate<?, ?>>>() {});
	
	/**
	 * The entity drops.
	 */
	public static final TypedKey<ResourceKey> LOOT_TABLE = TypedKey.of(Aerogel.key("loot_table"), ResourceKey.class);
	
	/**
	 * If not set, entity will not be serializable.
	 * 
	 * @see EntityType#isTransient()
	 */
	public static final TypedKey<ResourceKey> SERIALIZATION_KEY = TypedKey.of(Aerogel.key("serialization_key"), ResourceKey.class);
	
	/**
	 * @see EntityType#canSpawnAwayFromPlayer()
	 */
	public static final TypedKey<Boolean> SPAWN_AWAY_FROM_PLAYER = TypedKey.of(Aerogel.key("spawn_away_from_player"), Boolean.class);
	
	/**
	 * @see EntityType#isSummonable()
	 */
	public static final TypedKey<Boolean> SUMMONABLE = TypedKey.of(Aerogel.key("summonable"), Boolean.class);
	
	/**
	 * @see EntityType#asComponent()
	 */
	public static final TypedKey<String> TRANSLATION_KEY = TypedKey.of(Aerogel.key("translation_key"), String.class);
	
	private EntityTypeKeys() {
	}
}
