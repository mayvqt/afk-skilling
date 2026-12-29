package com.afkskilling;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.Objects;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Full-canvas dim while AFK and a breathing edge glow when idle, both faded in and out. */
final class AfkOverlay extends Overlay
{
	static final Color TEXT = new Color(240, 235, 225);

	private static final double DIM_FADE_SECONDS = 1.2;
	private static final double LIFT_FADE_SECONDS = 0.4;
	private static final double SWAP_SECONDS = 0.3;
	private static final double ALERT_FADE_SECONDS = 0.3;
	private static final double PULSE_SECONDS = 2.2;
	private static final double BREATHE_SECONDS = 6;
	private static final float[] GLOW_STOPS = {0f, 0.55f, 1f};
	private static final int LINE_WIDTH = 44;
	private static final int CARDS_BELOW_CENTRE = 44;
	private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 44)
		.deriveFont(Map.of(TextAttribute.TRACKING, 0.06f));

	private final Client client;
	private final AfkSkillingConfig config;
	private final AfkTracker tracker;
	private final MissedMessages missedMessages;
	private final MessageCards cards = new MessageCards();

	private double dim;
	private double alert;
	private double text;
	private String caption;
	private double captionFade;
	private long lastNanos;

	@Inject
	AfkOverlay(Client client, AfkSkillingConfig config, AfkTracker tracker, MissedMessages missedMessages)
	{
		this.client = client;
		this.config = config;
		this.tracker = tracker;
		this.missedMessages = missedMessages;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(PRIORITY_HIGHEST);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		boolean dimmed = tracker.dimmed();
		boolean alerting = tracker.phase() == AfkTracker.Phase.ALERT;
		if (!dimmed && !alerting && dim < Ease.VISIBLE && alert < Ease.VISIBLE && text < Ease.VISIBLE && !cards.isVisible())
		{
			// Faded out, which is most frames: skip the config reads, and restart the clock so the next
			// fade doesn't start with a stale time step.
			lastNanos = 0;
			return null;
		}
		long now = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : Math.min((now - lastNanos) / 1e9, 0.25);
		lastNanos = now;

		updateCaption(dimmed, alerting, dt);
		dim = Ease.approach(dim, dimmed ? config.dimOpacity() / 100.0 : 0, dt, dimmed ? DIM_FADE_SECONDS : LIFT_FADE_SECONDS);
		alert = Ease.approach(alert, alerting ? 1 : 0, dt, ALERT_FADE_SECONDS);
		text = Ease.approach(text, (dimmed || alerting) && config.showActivity() ? 1 : 0, dt, dimmed ? DIM_FADE_SECONDS : LIFT_FADE_SECONDS);

		int w = client.getCanvasWidth();
		int h = client.getCanvasHeight();
		if (dim >= Ease.VISIBLE)
		{
			g.setColor(new Color(0f, 0f, 0f, (float) dim));
			g.fillRect(0, 0, w, h);
		}
		double seconds = now / 1e9;
		Object shapeAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		Object textAa = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		if (text >= Ease.VISIBLE && caption != null)
		{
			drawCaption(g, w, h, seconds);
		}
		cards.render(g, missedMessages.list(), config.alertPalette(), w, h, h / 2 + CARDS_BELOW_CENTRE, now, dt);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, shapeAa);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, textAa);
		if (alert >= Ease.VISIBLE)
		{
			double pulse = 0.5 - 0.5 * Math.cos(2 * Math.PI * seconds / PULSE_SECONDS);
			double strength = alert * (0.35 + 0.65 * pulse);
			Color c = config.alertPalette().at(seconds);
			float radius = (float) Math.hypot(w, h) / 2;
			g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, Math.max(radius, 1), GLOW_STOPS, new Color[]{
				Ease.withAlpha(c, strength * 0.12),
				Ease.withAlpha(c, strength * 0.30),
				Ease.withAlpha(c, strength * 0.85),
			}));
			g.fillRect(0, 0, w, h);
		}
		return null;
	}

	/** Moves to a new caption by fading the old one out first; the last one stays put while everything fades. */
	private void updateCaption(boolean dimmed, boolean alerting, double dt)
	{
		String wanted = alerting ? tracker.alertCaption() : dimmed ? tracker.skill() : caption;
		if (text < Ease.VISIBLE)
		{
			caption = wanted;
		}
		boolean swapping = !Objects.equals(wanted, caption);
		captionFade = Ease.approach(captionFade, swapping ? 0 : 1, dt, SWAP_SECONDS);
		if (swapping && captionFade < 0.05)
		{
			caption = wanted;
		}
	}

	/** One word over a short accent line, breathing slowly: the skill while AFK, the reason while alerting. */
	private void drawCaption(Graphics2D g, int w, int h, double seconds)
	{
		double breathe = 0.8 + 0.2 * Math.sin(2 * Math.PI * seconds / BREATHE_SECONDS);
		double alpha = text * captionFade * breathe * 0.9;
		drawCentred(g, TITLE_FONT, caption, w / 2, h / 2, alpha);
		g.setColor(Ease.withAlpha(config.alertPalette().at(seconds), alpha * 0.8));
		g.fill(new RoundRectangle2D.Double((w - LINE_WIDTH) / 2.0, h / 2.0 + 20, LINE_WIDTH, 2, 2, 2));
	}

	private static void drawCentred(Graphics2D g, Font font, String s, int cx, int y, double alpha)
	{
		g.setFont(font);
		int x = cx - g.getFontMetrics().stringWidth(s) / 2;
		g.setColor(Ease.withAlpha(Color.BLACK, alpha * 0.5));
		g.drawString(s, x + 2, y + 2);
		g.setColor(Ease.withAlpha(TEXT, alpha));
		g.drawString(s, x, y);
	}
}
