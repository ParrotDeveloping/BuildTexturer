package com.yukasu.buildtexturer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Flat dark-blue look: palette, smooth rounded shapes, vanilla font. */
final class Ui {
	static final int BACKGROUND = 0xFF0C1426;
	static final int BORDER = 0xFF22335A;
	static final int CARD = 0xFF14203B;
	static final int HOVER = 0xFF1E2F56;
	static final int TEXT = 0xFFE9EFFD;
	static final int DIM = 0xFF8090B4;
	static final int ACCENT = 0xFF5C9DFF;
	static final int GREEN = 0xFF4FE0A0;

	private Ui() {
	}

	private static int scale() {
		return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
	}

	static int width(Font font, String text) {
		return font.width(text);
	}

	static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
		g.text(font, text, x, y, color, false);
	}

	static void centered(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int color) {
		text(g, font, text, cx - width(font, text) / 2, y, color);
	}

	static String fit(Font font, String text, int max) {
		if (width(font, text) <= max) {
			return text;
		}
		int end = text.length();
		while (end > 0 && width(font, text.substring(0, end) + "...") > max) {
			end--;
		}
		return text.substring(0, end).stripTrailing() + "...";
	}

	/** On/off switch, 22x12. */
	static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		round(g, x, y, 22, 12, 6, on ? GREEN : BORDER);
		round(g, x + (on ? 12 : 2), y + 2, 8, 8, 4, on ? BACKGROUND : DIM);
	}

	/** Rounded rectangle, drawn in real screen pixels with softened corners. */
	static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int s = scale();
		g.pose().pushMatrix();
		g.pose().scale(1.0F / s, 1.0F / s);
		roundPixels(g, x * s, y * s, w * s, h * s, radius * s, color);
		g.pose().popMatrix();
	}

	static void bordered(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color, int border) {
		int s = scale();
		int line = Math.max(1, s / 2);
		g.pose().pushMatrix();
		g.pose().scale(1.0F / s, 1.0F / s);
		roundPixels(g, x * s, y * s, w * s, h * s, radius * s, border);
		roundPixels(g, x * s + line, y * s + line, w * s - 2 * line, h * s - 2 * line, radius * s - line, color);
		g.pose().popMatrix();
	}

	private static void roundPixels(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w, h) / 2);
		g.fill(x, y + r, x + w, y + h - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			double inset = r - Math.sqrt(r * r - dy * dy);
			int solid = Mth.ceil(inset);
			int edge = (int) ((color >>> 24) * (solid - inset)) << 24 | color & 0xFFFFFF;
			for (int row : new int[] {y + i, y + h - 1 - i}) {
				g.fill(x + solid, row, x + w - solid, row + 1, color);
				if (solid > 0) {
					g.fill(x + solid - 1, row, x + solid, row + 1, edge);
					g.fill(x + w - solid, row, x + w - solid + 1, row + 1, edge);
				}
			}
		}
	}
}
