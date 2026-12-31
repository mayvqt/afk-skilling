package com.afkskilling;

import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.gameval.AnimationID;

/**
 * An activity whose animation plays in bursts with short gaps (a spell cast per item, adding a log to a
 * fire), so it stays active for a few ticks after the animation was last seen.
 */
final class Repeating implements AfkActivity
{
	private static final int GAP_TICKS = 4;
	/** Cannonballs take up to 10 ticks each. */
	private static final int FURNACE_GAP_TICKS = 8;

	private static final Set<Integer> CAMPFIRE_ANIMATIONS = Set.of(
		AnimationID.FORESTRY_CAMPFIRE,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_GENERIC,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_GENERIC_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ACHEY_TREE_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ACHEY_TREE_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ARCTIC_PINE_LOG,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ARCTIC_PINE_LOG_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_BLISTERWOOD_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_BLISTERWOOD_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAGIC_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAGIC_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAHOGANY_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAHOGANY_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAPLE_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_MAPLE_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_OAK_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_OAK_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_REDWOOD_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_REDWOOD_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_TEAK_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_TEAK_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_WILLOW_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_WILLOW_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_YEW_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_YEW_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_JATOBA_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_JATOBA_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_CAMPHOR_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_CAMPHOR_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_IRONWOOD_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_IRONWOOD_LOGS_NOLOOP,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ROSEWOOD_LOGS,
		AnimationID.FORESTRY_CAMPFIRE_BURNING_ROSEWOOD_LOGS_NOLOOP);

	private final String skill;
	private final int gapTicks;
	private final Predicate<AfkSkillingConfig> enabled;
	private final BiPredicate<Client, Player> seen;
	private int ticksSinceSeen;

	private Repeating(String skill, int gapTicks, Predicate<AfkSkillingConfig> enabled, BiPredicate<Client, Player> seen)
	{
		this.skill = skill;
		this.gapTicks = gapTicks;
		this.enabled = enabled;
		this.seen = seen;
		ticksSinceSeen = gapTicks + 1;
	}

	private static Repeating of(String skill, Predicate<AfkSkillingConfig> enabled, Integer... animations)
	{
		Set<Integer> set = Set.of(animations);
		return new Repeating(skill, GAP_TICKS, enabled, (client, player) -> set.contains(player.getAnimation()));
	}

	static Repeating plankMake()
	{
		return of("Magic", AfkSkillingConfig::plankMake, AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL);
	}

	/** The Forestry campfire never goes out; it stops when the player runs out of logs. */
	static Repeating campfire()
	{
		return new Repeating("Firemaking", GAP_TICKS, AfkSkillingConfig::campfire,
			(client, player) -> CAMPFIRE_ANIMATIONS.contains(player.getAnimation()));
	}

	static Repeating cooking()
	{
		return of("Cooking", AfkSkillingConfig::cooking, AnimationID.HUMAN_COOKING, AnimationID.HUMAN_FIRECOOKING);
	}

	/** Cannonballs also play the pick-up-from-floor animation, which only counts beside a furnace. */
	static Repeating furnace()
	{
		return new Repeating("Smithing", FURNACE_GAP_TICKS, AfkSkillingConfig::furnace, (client, player) ->
			player.getAnimation() == AnimationID.HUMAN_FURNACE
				|| player.getAnimation() == AnimationID.HUMAN_PICKUPFLOOR && isBeside(client, player, "furnace"));
	}

	static Repeating anvil()
	{
		return of("Smithing", AfkSkillingConfig::anvil, AnimationID.HUMAN_SMITHING, AnimationID.HUMAN_SMITHING_IMCANDO_HAMMER);
	}

	static Repeating glassblowing()
	{
		return of("Crafting", AfkSkillingConfig::glassblowing, AnimationID.HUMAN_GLASSBLOWING);
	}

	static Repeating spinning()
	{
		return of("Crafting", AfkSkillingConfig::spinning, AnimationID.HUMAN_SPINNINGWHEEL_60, AnimationID.HUMAN_SPINNINGWHEEL_90);
	}

	static Repeating bowCutting()
	{
		return of("Fletching", AfkSkillingConfig::bowCutting, AnimationID.HUMAN_FLETCHING);
	}

	static Repeating altarBones()
	{
		return of("Prayer", AfkSkillingConfig::altarBones, AnimationID.HUMAN_BONE_SACRIFICE);
	}

	/** Any animation beside the bowl counts, as the sacrifice has no animation of its own in gameval. */
	static Repeating libationBowl()
	{
		return new Repeating("Prayer", GAP_TICKS, AfkSkillingConfig::libationBowl, (client, player) ->
			player.getAnimation() != AfkSkillingPlugin.NO_ANIMATION && isBeside(client, player, "libation bowl"));
	}

	private static boolean isBeside(Client client, Player player, String objectName)
	{
		return Nearby.find(player, id -> Nearby.name(client, id).contains(objectName) ? id : null) != null;
	}

	@Override
	public String detect(Client client, Player player, AfkSkillingConfig config)
	{
		if (!enabled.test(config))
		{
			return null;
		}
		ticksSinceSeen = seen.test(client, player) ? 0 : ticksSinceSeen + 1;
		return ticksSinceSeen <= gapTicks ? skill : null;
	}
}
