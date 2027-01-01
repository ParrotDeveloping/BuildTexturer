package com.yukasu.buildtexturer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Marks the hotbar slots in use while the mod is on. */
final class TexturerHud {
	private TexturerHud() {
	}

	static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (!BuildTexturer.isActive() || !Config.get().showHud || client.player == null || client.player.isSpectator()) {
			return;
		}
		int[] weights = BuildTexturer.weights(client.player.getInventory());
		int selected = client.player.getInventory().getSelectedSlot();
		int left = g.guiWidth() / 2 - 90;
		int top = g.guiHeight() - 22;
		for (int i = 0; i < weights.length; i++) {
			if (weights[i] > 0) {
				int x = left + i * 20 + 4;
				g.fill(x, top - 1, x + 12, top + 1, i == selected ? Ui.GREEN : Ui.ACCENT);
			}
		}
	}
}
