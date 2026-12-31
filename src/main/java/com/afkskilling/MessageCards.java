package com.afkskilling;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;

/**
 * The newest missed messages as a stack of soft cards that slide in and fade out together. Messages in a row
 * from one sender share the title on the newest.
 */
final class MessageCards
{
	private static final int MAX_CARDS = 12;
	private static final int WIDTH = 320;
	private static final int PADDING = 15;
	private static final int GAP = 4;
	private static final int ARC = 10;
	private static final int SENDER_BASELINE = 17;
	private static final int TEXT_BASELINE = 34;
	private static final int UNTITLED_BASELINE = 18;
	private static final int LINE_HEIGHT = 16;
	private static final int BOTTOM = 9;
	private static final int MORE_HEIGHT = 16;
	private static final double FADE_SECONDS = 0.6;
	private static final double SLIDE_SECONDS = 0.7;
	private static final double SLIDE_PIXELS = 14;
	private static final double OLDER_FADE = 0.94;
	private static final Color CARD = new Color(28, 26, 36);
	private static final Font SENDER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);
	private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
	private static final Font SMALL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);

	private static final class Card
	{
		private final MissedMessages.Message message;
		private final boolean titled;
		private final List<TextLayout> lines;
		private final int textBaseline;
		private final int height;

		private Card(MissedMessages.Message message, boolean titled, FontRenderContext context)
		{
			this.message = message;
			this.titled = titled;
			textBaseline = titled ? TEXT_BASELINE : UNTITLED_BASELINE;
			lines = wrap(message.getText(), context);
			height = textBaseline + LINE_HEIGHT * Math.max(0, lines.size() - 1) + BOTTOM;
		}
	}

	private List<MissedMessages.Message> source = List.of();
	private List<Card> cards = List.of();
	private double alpha;

	boolean isVisible()
	{
		return alpha >= Ease.VISIBLE;
	}

	void render(Graphics2D g, List<MissedMessages.Message> messages, AlertPalette palette,
		int canvasWidth, int canvasHeight, int top, long now, double dt)
	{
		alpha = Ease.approach(alpha, messages.isEmpty() ? 0 : 1, dt, FADE_SECONDS);
		// Once cleared, the old cards stay until they have faded out.
		if (messages != source && !messages.isEmpty())
		{
			layOut(messages, g.getFontRenderContext());
		}
		if (!isVisible())
		{
			return;
		}

		int x = (canvasWidth - WIDTH) / 2;
		double y = top;
		double strength = alpha;
		int shown = 0;
		for (Card card : cards)
		{
			if (y + card.height + MORE_HEIGHT > canvasHeight)
			{
				break;
			}
			shown++;
			double age = (now - card.message.getReceivedNanos()) / 1e9;
			double appear = Ease.approach(0, 1, Math.max(age, 0), SLIDE_SECONDS);
			drawCard(g, card, palette, x, y - (1 - appear) * SLIDE_PIXELS, age, strength * appear);
			// A new card pushes the older ones down as it slides in.
			y += (card.height + GAP) * appear;
			strength *= OLDER_FADE;
		}
		int hidden = source.size() - shown;
		if (hidden > 0)
		{
			String more = "+" + hidden + " more";
			g.setFont(SMALL_FONT);
			g.setColor(Ease.withAlpha(AfkOverlay.TEXT, alpha * 0.5));
			g.drawString(more, (canvasWidth - g.getFontMetrics().stringWidth(more)) / 2, (float) y + 12);
		}
	}

	private void layOut(List<MissedMessages.Message> messages, FontRenderContext context)
	{
		source = messages;
		cards = new ArrayList<>();
		String above = null;
		for (MissedMessages.Message message : messages.subList(0, Math.min(MAX_CARDS, messages.size())))
		{
			cards.add(new Card(message, !message.getSender().equals(above), context));
			above = message.getSender();
		}
	}

	private static void drawCard(Graphics2D g, Card card, AlertPalette palette, int x, double y, double age, double alpha)
	{
		String sender = card.message.getSender();
		// Any fixed point in the palette will do, as long as a sender always gets the same one.
		Color accent = palette.at(Math.floorMod(sender.hashCode(), 20));

		RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, WIDTH, card.height, ARC, ARC);
		g.setColor(Ease.withAlpha(CARD, alpha * 0.8));
		g.fill(shape);
		g.setColor(Ease.withAlpha(accent, alpha * 0.25));
		g.draw(shape);
		g.setColor(Ease.withAlpha(accent, alpha * 0.9));
		g.fill(new RoundRectangle2D.Double(x + 7, y + 8, 2, card.height - 16, 2, 2));

		if (card.titled)
		{
			g.setFont(SENDER_FONT);
			g.drawString(sender, x + PADDING, (float) y + SENDER_BASELINE);

			String when = when(age);
			g.setFont(SMALL_FONT);
			g.setColor(Ease.withAlpha(AfkOverlay.TEXT, alpha * 0.5));
			g.drawString(when, x + WIDTH - PADDING - g.getFontMetrics().stringWidth(when), (float) y + SENDER_BASELINE);
		}

		g.setColor(Ease.withAlpha(AfkOverlay.TEXT, alpha * 0.92));
		float baseline = (float) y + card.textBaseline;
		for (TextLayout line : card.lines)
		{
			line.draw(g, x + PADDING, baseline);
			baseline += LINE_HEIGHT;
		}
	}

	private static String when(double ageSeconds)
	{
		int minutes = (int) (ageSeconds / 60);
		if (minutes < 1)
		{
			return "now";
		}
		return minutes < 60 ? minutes + "m" : minutes / 60 + "h";
	}

	private static List<TextLayout> wrap(String text, FontRenderContext context)
	{
		List<TextLayout> lines = new ArrayList<>();
		if (text.isEmpty())
		{
			// LineBreakMeasurer throws on empty text.
			return lines;
		}
		AttributedString attributed = new AttributedString(text);
		attributed.addAttribute(TextAttribute.FONT, TEXT_FONT);
		LineBreakMeasurer measurer = new LineBreakMeasurer(attributed.getIterator(), context);
		while (measurer.getPosition() < text.length())
		{
			lines.add(measurer.nextLayout(WIDTH - 2 * PADDING));
		}
		return lines;
	}
}
