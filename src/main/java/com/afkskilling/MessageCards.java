package com.afkskilling;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The newest missed messages as a stack of soft one-line pills that slide in and fade out together. */
final class MessageCards
{
	private static final int MAX_CARDS = 15;
	private static final int PADDING = 14;
	private static final int GAP = 5;
	private static final int HEIGHT = 26;
	private static final int BASELINE = 17;
	private static final int MORE_HEIGHT = 16;
	private static final double FADE_SECONDS = 0.6;
	private static final double SLIDE_SECONDS = 0.7;
	private static final double SLIDE_PIXELS = 14;
	private static final double OLDER_FADE = 0.95;
	private static final float HUE_STEP = 0.618034f;
	private static final Color CARD = new Color(28, 26, 36);
	private static final Font SENDER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
	private static final Font SMALL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);

	private static final class Card
	{
		private final String sender;
		private final String text;
		private final Color colour;
		private final long receivedNanos;
		private final int senderWidth;
		private final int width;

		private Card(MissedMessages.Message message, Color colour, FontMetrics senderMetrics, FontMetrics textMetrics)
		{
			sender = message.getSender() + ": ";
			text = message.getText();
			this.colour = colour;
			receivedNanos = message.getReceivedNanos();
			senderWidth = senderMetrics.stringWidth(sender);
			width = senderWidth + textMetrics.stringWidth(text) + 2 * PADDING;
		}
	}

	private final Map<String, Color> senderColours = new HashMap<>();
	private List<MissedMessages.Message> source = List.of();
	private List<Card> cards = List.of();
	private double alpha;

	boolean isVisible()
	{
		return alpha >= Ease.VISIBLE;
	}

	void render(Graphics2D g, List<MissedMessages.Message> messages,
		int canvasWidth, int canvasHeight, int top, long now, double dt)
	{
		alpha = Ease.approach(alpha, messages.isEmpty() ? 0 : 1, dt, FADE_SECONDS);
		// Once cleared, the old cards stay until they have faded out.
		if (messages != source && !messages.isEmpty())
		{
			layOut(g, messages);
		}
		if (!isVisible())
		{
			return;
		}

		int fit = Math.max(0, (canvasHeight - top - MORE_HEIGHT) / (HEIGHT + GAP));
		int shown = Math.min(cards.size(), fit);
		int hidden = source.size() - shown;
		double y = top;
		if (hidden > 0)
		{
			String more = "+" + hidden + " more";
			g.setFont(SMALL_FONT);
			g.setColor(Ease.withAlpha(AfkOverlay.TEXT, alpha * 0.5));
			g.drawString(more, (canvasWidth - g.getFontMetrics().stringWidth(more)) / 2, (float) y + 10);
			y += MORE_HEIGHT;
		}
		// Newest last, so a conversation reads downwards like the chatbox.
		for (int i = shown - 1; i >= 0; i--)
		{
			Card card = cards.get(i);
			double age = (now - card.receivedNanos) / 1e9;
			double appear = Ease.approach(0, 1, Math.max(age, 0), SLIDE_SECONDS);
			double strength = alpha * Math.pow(OLDER_FADE, i);
			drawCard(g, card, (canvasWidth - card.width) / 2, y + (1 - appear) * SLIDE_PIXELS, strength * appear);
			y += HEIGHT + GAP;
		}
	}

	private void layOut(Graphics2D g, List<MissedMessages.Message> messages)
	{
		source = messages;
		cards = new ArrayList<>();
		FontMetrics senderMetrics = g.getFontMetrics(SENDER_FONT);
		FontMetrics textMetrics = g.getFontMetrics(TEXT_FONT);
		for (MissedMessages.Message message : messages.subList(0, Math.min(MAX_CARDS, messages.size())))
		{
			cards.add(new Card(message, senderColour(message.getSender()), senderMetrics, textMetrics));
		}
	}

	/** A pastel per person. Golden-ratio hue steps never repeat and keep neighbours far apart, unlike hashing the name. */
	private Color senderColour(String sender)
	{
		Color colour = senderColours.get(sender);
		if (colour == null)
		{
			colour = Color.getHSBColor(0.72f + senderColours.size() * HUE_STEP, 0.38f, 1f);
			senderColours.put(sender, colour);
		}
		return colour;
	}

	private static void drawCard(Graphics2D g, Card card, int x, double y, double alpha)
	{
		g.setColor(Ease.withAlpha(CARD, alpha * 0.8));
		RoundRectangle2D pill = new RoundRectangle2D.Double(x, y, card.width, HEIGHT, HEIGHT, HEIGHT);
		g.fill(pill);
		// The sender's colour washes in from their name and fades out along the message.
		g.setPaint(new GradientPaint(x, 0, Ease.withAlpha(card.colour, alpha * 0.18),
			x + card.width, 0, Ease.withAlpha(card.colour, alpha * 0.03)));
		g.fill(pill);
		g.setColor(Ease.withAlpha(card.colour, alpha * 0.3));
		g.draw(pill);

		float baseline = (float) y + BASELINE;
		g.setFont(SENDER_FONT);
		g.setColor(Ease.withAlpha(card.colour, alpha));
		g.drawString(card.sender, x + PADDING, baseline);
		g.setFont(TEXT_FONT);
		g.setColor(Ease.withAlpha(AfkOverlay.TEXT, alpha * 0.92));
		g.drawString(card.text, x + PADDING + card.senderWidth, baseline);
	}
}
