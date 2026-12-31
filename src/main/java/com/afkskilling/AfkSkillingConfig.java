package com.afkskilling;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(AfkSkillingConfig.GROUP)
public interface AfkSkillingConfig extends Config
{
	String GROUP = "afkskilling";

	@ConfigSection(
		name = "Fishing",
		description = "Fishing spots that dim the screen and alert when they stop",
		position = 10
	)
	String fishing = "fishing";

	@ConfigSection(
		name = "Mining",
		description = "Mining spots that dim the screen and alert when they stop",
		position = 11
	)
	String mining = "mining";

	@ConfigSection(
		name = "Woodcutting",
		description = "Trees that dim the screen and alert when they stop",
		position = 12
	)
	String woodcutting = "woodcutting";

	@ConfigSection(
		name = "Processing",
		description = "Working through an inventory; dims the screen and alerts when it's done",
		position = 13
	)
	String processing = "processing";

	@ConfigSection(
		name = "Other activities",
		description = "Other AFK activities that dim the screen and alert when they stop",
		position = 14
	)
	String other = "other";

	@Range(max = 95)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "dimOpacity",
		name = "Dim amount",
		description = "How dark the screen gets while you AFK",
		position = 1
	)
	default int dimOpacity()
	{
		return 80;
	}

	@Range(min = 1, max = 20)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "alertDelay",
		name = "Alert delay",
		description = "How long you stand idle after the activity stops before the alert starts",
		position = 2
	)
	default int alertDelay()
	{
		return 2;
	}

	@ConfigItem(
		keyName = "alertPalette",
		name = "Alert colours",
		description = "Colours of the idle glow",
		position = 3
	)
	default AlertPalette alertPalette()
	{
		return AlertPalette.PASTELS;
	}

	@ConfigItem(
		keyName = "showActivity",
		name = "Show activity",
		description = "Show what you're doing in the middle of the dimmed screen",
		position = 4
	)
	default boolean showActivity()
	{
		return true;
	}

	@ConfigItem(
		keyName = "missedMessages",
		name = "Missed messages",
		description = "Show private messages that arrive while the screen is dimmed or glowing, until you press a key or click",
		position = 5
	)
	default boolean missedMessages()
	{
		return true;
	}

	@Range(max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "liftSeconds",
		name = "Lift dim on input",
		description = "How long the dim stays away after your last key press or click. 0 keeps the screen dimmed",
		position = 6
	)
	default int liftSeconds()
	{
		return 8;
	}

	@ConfigItem(
		keyName = "logoutWarning",
		name = "Logout warning",
		description = "Glow 30 seconds before the game logs you out for being idle",
		position = 7
	)
	default boolean logoutWarning()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fishingAnglers",
		name = "Anglerfish",
		description = "Anglerfish spots, on shore and from a boat",
		section = fishing,
		position = 1
	)
	default boolean fishingAnglers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fishingKarambwans",
		name = "Karambwans",
		description = "Karambwan spots, on shore and from a boat",
		section = fishing,
		position = 2
	)
	default boolean fishingKarambwans()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fishingEels",
		name = "Infernal and sacred eels",
		description = "Eel spots in Mor Ul Rek and Zul-Andra",
		section = fishing,
		position = 3
	)
	default boolean fishingEels()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fishingOther",
		name = "Other fishing",
		description = "Any other spot. Off by default so power-fishing isn't dimmed and alerted every few seconds",
		section = fishing,
		position = 4
	)
	default boolean fishingOther()
	{
		return false;
	}

	@ConfigItem(
		keyName = "miningStars",
		name = "Shooting stars",
		description = "Mining a shooting star; alerts when it drops a tier",
		section = mining,
		position = 1
	)
	default boolean miningStars()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningMotherlode",
		name = "Motherlode Mine",
		description = "Mining pay-dirt veins",
		section = mining,
		position = 2
	)
	default boolean miningMotherlode()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningAmethyst",
		name = "Amethyst",
		description = "Mining amethyst crystals",
		section = mining,
		position = 3
	)
	default boolean miningAmethyst()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningDenseEssence",
		name = "Dense essence",
		description = "Mining the dense runestones in Arceuus, so you know when one depletes",
		section = mining,
		position = 4
	)
	default boolean miningDenseEssence()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningCalcified",
		name = "Calcified rocks",
		description = "Mining calcified rocks in the Cam Torum mine, so you know when one depletes",
		section = mining,
		position = 5
	)
	default boolean miningCalcified()
	{
		return true;
	}

	@ConfigItem(
		keyName = "miningOther",
		name = "Other mining",
		description = "Any other rock. Off by default so power-mining isn't dimmed and alerted every few seconds",
		section = mining,
		position = 6
	)
	default boolean miningOther()
	{
		return false;
	}

	@ConfigItem(
		keyName = "miningDaeyalt",
		name = "Daeyalt essence",
		description = "Mining daeyalt in Darkmeyer; alerts when the active rock moves",
		section = mining,
		position = 7
	)
	default boolean miningDaeyalt()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingMagic",
		name = "Magic trees",
		description = "Cutting magic trees",
		section = woodcutting,
		position = 1
	)
	default boolean woodcuttingMagic()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingYew",
		name = "Yews",
		description = "Cutting yew trees",
		section = woodcutting,
		position = 2
	)
	default boolean woodcuttingYew()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingIronwood",
		name = "Ironwoods",
		description = "Cutting ironwood trees",
		section = woodcutting,
		position = 3
	)
	default boolean woodcuttingIronwood()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingRedwood",
		name = "Redwoods",
		description = "Cutting redwood trees",
		section = woodcutting,
		position = 4
	)
	default boolean woodcuttingRedwood()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingInfectedRoot",
		name = "Infected roots",
		description = "Cutting infected roots for demon tears in the Ruins of Mokhaiotl",
		section = woodcutting,
		position = 5
	)
	default boolean woodcuttingInfectedRoot()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingTeak",
		name = "Teaks",
		description = "Cutting teak trees. Off by default: without Forestry they fall every few seconds",
		section = woodcutting,
		position = 6
	)
	default boolean woodcuttingTeak()
	{
		return false;
	}

	@ConfigItem(
		keyName = "woodcuttingMahogany",
		name = "Mahoganies",
		description = "Cutting mahogany trees. Off by default: without Forestry they fall every few seconds",
		section = woodcutting,
		position = 7
	)
	default boolean woodcuttingMahogany()
	{
		return false;
	}

	@ConfigItem(
		keyName = "woodcuttingCamphor",
		name = "Camphors",
		description = "Cutting camphor trees",
		section = woodcutting,
		position = 8
	)
	default boolean woodcuttingCamphor()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingRosewood",
		name = "Rosewoods",
		description = "Cutting rosewood trees",
		section = woodcutting,
		position = 9
	)
	default boolean woodcuttingRosewood()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingArcticPine",
		name = "Arctic pines",
		description = "Cutting arctic pine trees",
		section = woodcutting,
		position = 10
	)
	default boolean woodcuttingArcticPine()
	{
		return true;
	}

	@ConfigItem(
		keyName = "woodcuttingBlisterwood",
		name = "Blisterwood",
		description = "Cutting the blisterwood tree in Darkmeyer",
		section = woodcutting,
		position = 11
	)
	default boolean woodcuttingBlisterwood()
	{
		return true;
	}

	@ConfigItem(
		keyName = "cooking",
		name = "Cooking",
		description = "Cooking on a range or fire",
		section = processing,
		position = 1
	)
	default boolean cooking()
	{
		return true;
	}

	@ConfigItem(
		keyName = "furnace",
		name = "Furnace",
		description = "Smelting bars, cannonballs and jewellery",
		section = processing,
		position = 2
	)
	default boolean furnace()
	{
		return true;
	}

	@ConfigItem(
		keyName = "anvil",
		name = "Anvil",
		description = "Smithing at an anvil. Off by default: good for dart tips, but platebodies finish in seconds",
		section = processing,
		position = 3
	)
	default boolean anvil()
	{
		return false;
	}

	@ConfigItem(
		keyName = "glassblowing",
		name = "Glassblowing",
		description = "Blowing molten glass. Off by default: an inventory takes under a minute",
		section = processing,
		position = 4
	)
	default boolean glassblowing()
	{
		return false;
	}

	@ConfigItem(
		keyName = "spinning",
		name = "Spinning",
		description = "Using a spinning wheel. Off by default: an inventory takes under a minute",
		section = processing,
		position = 5
	)
	default boolean spinning()
	{
		return false;
	}

	@ConfigItem(
		keyName = "bowCutting",
		name = "Bow cutting",
		description = "Cutting logs with a knife. Off by default: an inventory takes under a minute",
		section = processing,
		position = 6
	)
	default boolean bowCutting()
	{
		return false;
	}

	@ConfigItem(
		keyName = "altarBones",
		name = "Altar bones",
		description = "Offering bones on an altar",
		section = processing,
		position = 7
	)
	default boolean altarBones()
	{
		return true;
	}

	@ConfigItem(
		keyName = "libationBowl",
		name = "Libation bowl",
		description = "Sacrificing blessed bone shards at the Teomat",
		section = processing,
		position = 8
	)
	default boolean libationBowl()
	{
		return true;
	}

	@ConfigItem(
		keyName = "salvaging",
		name = "Salvaging",
		description = "Sailing: salvaging with a hook",
		section = other,
		position = 1
	)
	default boolean salvaging()
	{
		return true;
	}

	@ConfigItem(
		keyName = "gemstoneCrab",
		name = "Gemstone crab",
		description = "Attacking the Gemstone Crab; alerts when it burrows",
		section = other,
		position = 2
	)
	default boolean gemstoneCrab()
	{
		return true;
	}

	@ConfigItem(
		keyName = "plankMake",
		name = "Plank Make",
		description = "Casting Plank Make on an inventory of logs",
		section = other,
		position = 3
	)
	default boolean plankMake()
	{
		return true;
	}

	@ConfigItem(
		keyName = "campfire",
		name = "Campfires",
		description = "Tending a Forestry campfire",
		section = other,
		position = 4
	)
	default boolean campfire()
	{
		return true;
	}
}
