package com.afkskilling;

import java.util.Locale;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Tile;
import net.runelite.api.WallObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * Finds what the player is working on from the objects on the 3x3 tiles around them, on their plane and below.
 * Objects aren't interaction targets, and a multi-tile object sits on every tile it covers, so the 3x3 is enough.
 */
final class Nearby
{
	private Nearby()
	{
	}

	/** The object's name in lower case, empty if it has none. */
	static String name(Client client, int objectId)
	{
		ObjectComposition composition = client.getObjectDefinition(objectId);
		// Multilocs, such as farming patch trees: the base object is the patch, the grown tree is its impostor.
		if (composition != null && composition.getImpostorIds() != null)
		{
			composition = composition.getImpostor();
		}
		String name = composition == null ? null : composition.getName();
		return name == null ? "" : name.toLowerCase(Locale.ROOT);
	}

	/** The first non-null classification of a nearby wall or game object's id. */
	@Nullable
	static <T> T find(Player player, IntFunction<T> classify)
	{
		WorldView view = player.getWorldView();
		LocalPoint location = player.getLocalLocation();
		if (view == null || location == null)
		{
			return null;
		}
		Tile[][][] planes = view.getScene().getTiles();
		int px = location.getSceneX();
		int py = location.getSceneY();
		// Own plane first, then the ones below: some trees (the Farming Guild redwood) are chopped from a
		// platform above the plane the tree object sits on.
		for (int plane = view.getPlane(); plane >= 0; plane--)
		{
			Tile[][] tiles = planes[plane];
			for (int x = Math.max(px - 1, 0); x <= Math.min(px + 1, tiles.length - 1); x++)
			{
				for (int y = Math.max(py - 1, 0); y <= Math.min(py + 1, tiles[x].length - 1); y++)
				{
					T found = classify(tiles[x][y], classify);
					if (found != null)
					{
						return found;
					}
				}
			}
		}
		return null;
	}

	@Nullable
	private static <T> T classify(Tile tile, IntFunction<T> classify)
	{
		if (tile == null)
		{
			return null;
		}
		WallObject wall = tile.getWallObject();
		if (wall != null)
		{
			T found = classify.apply(wall.getId());
			if (found != null)
			{
				return found;
			}
		}
		for (GameObject object : tile.getGameObjects())
		{
			if (object != null)
			{
				T found = classify.apply(object.getId());
				if (found != null)
				{
					return found;
				}
			}
		}
		return null;
	}
}
