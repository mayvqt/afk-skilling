package com.afkskilling;

import java.util.concurrent.TimeUnit;
import javax.annotation.Nullable;
import javax.inject.Singleton;

/**
 * Per-tick AFK state: dimmed while an activity runs, alerting once the player stands idle after it, takes
 * damage, fills their inventory or is about to be logged out. An alert stays until the user presses a key or clicks; while dimmed, the
 * same input lifts the dim for a moment so they can look around or type.
 */
@Singleton
final class AfkTracker
{
	enum Phase
	{
		NONE,
		AFK,
		ALERT,
	}

	private Phase phase = Phase.NONE;
	private int idleTicks;
	private boolean inputSinceActive;
	private boolean lifted;
	private long liftedUntilNanos;
	private String skill;
	private String alertCaption;

	synchronized Phase phase()
	{
		return phase;
	}

	/** AFK with the screen dark, so not while input has lifted the dim. */
	synchronized boolean dimmed()
	{
		if (lifted && System.nanoTime() - liftedUntilNanos >= 0)
		{
			lifted = false;
		}
		return phase == Phase.AFK && !lifted;
	}

	/** The last activity's skill; kept after it ends so the caption can fade out. */
	@Nullable
	synchronized String skill()
	{
		return skill;
	}

	/** Why the last alert fired, in one word; kept after it ends so the caption can fade out. */
	@Nullable
	synchronized String alertCaption()
	{
		return alertCaption;
	}

	synchronized void tick(@Nullable String activeSkill, boolean playerIdle, int alertDelayTicks)
	{
		if (phase == Phase.ALERT)
		{
			return;
		}
		if (activeSkill != null)
		{
			skill = activeSkill;
			if (phase == Phase.NONE)
			{
				lifted = false;
			}
			phase = Phase.AFK;
			idleTicks = 0;
			inputSinceActive = false;
			return;
		}
		if (phase != Phase.AFK)
		{
			return;
		}
		if (inputSinceActive)
		{
			// The user is back and took over (banking, dropping, walking off), so don't nag them.
			phase = Phase.NONE;
		}
		else if (!playerIdle)
		{
			idleTicks = 0;
		}
		else if (++idleTicks >= alertDelayTicks)
		{
			alert("Idle");
		}
	}

	/** Alerts if the screen is dimmed and the user hasn't already taken over. */
	synchronized void alert(String caption)
	{
		if (phase == Phase.AFK && !inputSinceActive)
		{
			phase = Phase.ALERT;
			alertCaption = caption;
		}
	}

	/** A key press or click: the user is at the keyboard. Each one restarts the lift, so typing keeps it up. */
	synchronized void userInput(int liftSeconds)
	{
		inputSinceActive = true;
		if (phase == Phase.AFK && liftSeconds > 0)
		{
			lifted = true;
			liftedUntilNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(liftSeconds);
		}
		if (phase == Phase.ALERT)
		{
			phase = Phase.NONE;
		}
	}

	synchronized void reset()
	{
		phase = Phase.NONE;
		idleTicks = 0;
		inputSinceActive = false;
	}
}
