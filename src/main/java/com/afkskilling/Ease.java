package com.afkskilling;

import java.awt.Color;

/** Fading helpers shared by the overlay and its message cards. */
final class Ease
{
	/** Below this an alpha can't be seen, so drawing is skipped. */
	static final double VISIBLE = 0.002;

	private Ease()
	{
	}

	/** Exponential ease toward the target, frame-rate independent. */
	static double approach(double value, double target, double dt, double seconds)
	{
		return target + (value - target) * Math.exp(-dt * 3 / seconds);
	}

	static Color withAlpha(Color c, double alpha)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(Math.max(0, Math.min(alpha, 1)) * 255));
	}
}
