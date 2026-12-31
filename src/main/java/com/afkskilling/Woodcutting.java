package com.afkskilling;

import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.runelite.api.Client;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.gameval.AnimationID;

/**
 * Woodcutting, toggled per tree; any tree not listed is too quick to be AFK. Trees are matched by name, since
 * each has dozens of object ids (farming growth stages, Forestry, Woodcutting Guild). Felling axes have their
 * own animations.
 */
final class Woodcutting implements AfkActivity
{
	private static final Set<Integer> WOODCUTTING_ANIMATIONS = Set.of(
		AnimationID.HUMAN_WOODCUTTING_BRONZE_AXE,
		AnimationID.HUMAN_WOODCUTTING_IRON_AXE,
		AnimationID.HUMAN_WOODCUTTING_STEEL_AXE,
		AnimationID.HUMAN_WOODCUTTING_BLACK_AXE,
		AnimationID.HUMAN_WOODCUTTING_MITHRIL_AXE,
		AnimationID.HUMAN_WOODCUTTING_ADAMANT_AXE,
		AnimationID.HUMAN_WOODCUTTING_RUNE_AXE,
		AnimationID.HUMAN_WOODCUTTING_GILDED_AXE,
		AnimationID.HUMAN_WOODCUTTING_DRAGON_AXE,
		AnimationID.HUMAN_WOODCUTTING_INFERNAL_AXE,
		AnimationID.HUMAN_WOODCUTTING_3A_AXE,
		AnimationID.HUMAN_WOODCUTTING_CRYSTAL_AXE,
		AnimationID.HUMAN_WOODCUTTING_BLESSED_AXE,
		AnimationID.HUMAN_WOODCUTTING_BLESSED_AXE_MISS,
		AnimationID.HUMAN_WOODCUTTING_LEAGUE_AXE,
		AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_AXE,
		AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_AXE_NO_INFERNAL,
		AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_RELOADED_AXE,
		AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_RELOADED_AXE_NO_INFERNAL,
		AnimationID.HUMAN_WOODCUTTING_DEMONIC_PACT,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_BRONZE,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_IRON,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_STEEL,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_BLACK,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_MITHRIL,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_ADAMANT,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_RUNE,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_DRAGON,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_CRYSTAL,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_CRYSTAL_INACTIVE,
		AnimationID.FORESTRY_2H_AXE_CHOPPING_3A);

	@Override
	public String detect(Client client, Player player, AfkSkillingConfig config)
	{
		if (!WOODCUTTING_ANIMATIONS.contains(player.getAnimation()))
		{
			return null;
		}
		Tree tree = Nearby.find(player, id -> tree(client, id));
		return tree != null && tree.enabled.test(config) ? "Woodcutting" : null;
	}

	private enum Tree
	{
		MAGIC("magic tree", AfkSkillingConfig::woodcuttingMagic),
		YEW("yew", AfkSkillingConfig::woodcuttingYew),
		IRONWOOD("ironwood", AfkSkillingConfig::woodcuttingIronwood),
		REDWOOD("redwood", AfkSkillingConfig::woodcuttingRedwood),
		INFECTED_ROOT("infected root", AfkSkillingConfig::woodcuttingInfectedRoot),
		TEAK("teak", AfkSkillingConfig::woodcuttingTeak),
		MAHOGANY("mahogany", AfkSkillingConfig::woodcuttingMahogany);

		private final String name;
		private final Predicate<AfkSkillingConfig> enabled;

		Tree(String name, Predicate<AfkSkillingConfig> enabled)
		{
			this.name = name;
			this.enabled = enabled;
		}
	}

	private static Tree tree(Client client, int objectId)
	{
		ObjectComposition composition = client.getObjectDefinition(objectId);
		// Farming patch trees are multilocs: the base object is the patch, the grown tree is its impostor.
		if (composition != null && composition.getImpostorIds() != null)
		{
			composition = composition.getImpostor();
		}
		String name = composition == null ? null : composition.getName();
		if (name == null)
		{
			return null;
		}
		name = name.toLowerCase(Locale.ROOT);
		for (Tree tree : Tree.values())
		{
			if (name.startsWith(tree.name))
			{
				return tree;
			}
		}
		return null;
	}
}
