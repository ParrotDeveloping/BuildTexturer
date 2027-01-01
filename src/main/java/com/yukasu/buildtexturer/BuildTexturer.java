package com.yukasu.buildtexturer;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;

/**
 * After the player places a block, selects the next hotbar slot. It never clicks, places or sends packets itself:
 * the game reports the new slot on its own next tick, as it does after the mouse wheel.
 */
public final class BuildTexturer implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("main"));
	public static final KeyMapping TOGGLE = new KeyMapping("key.buildtexturer.toggle", InputConstants.KEY_N, CATEGORY);
	public static final KeyMapping MENU = new KeyMapping("key.buildtexturer.menu", InputConstants.KEY_B, CATEGORY);

	private static final int NONE = -1;
	private static boolean active;
	private static int placedFrom = NONE;
	private static Picker picker = new Picker();

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(TOGGLE);
		KeyMappingHelper.registerKeyMapping(MENU);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, id("hud"), TexturerHud::extract);
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
			active = false;
			placedFrom = NONE;
		}));
		ClientTickEvents.END_CLIENT_TICK.register(BuildTexturer::tick);
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("buildtexturer", path);
	}

	private static void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}
		while (TOGGLE.consumeClick()) {
			setActive(!active);
			client.player.sendOverlayMessage(Component.translatable(active ? "buildtexturer.on" : "buildtexturer.off")
				.withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));
		}
		while (MENU.consumeClick()) {
			client.gui.setScreen(new TexturerScreen());
		}
		int from = placedFrom;
		placedFrom = NONE;
		Inventory inventory = client.player.getInventory();
		// A slot outside the selection, or one the player just switched to, is the player's own choice.
		if (active && from != NONE && inventory.getSelectedSlot() == from && Config.get().slots[from]) {
			picker.used(from);
			int next = picker.next(weights(inventory), Config.get().avoidRepeats, ThreadLocalRandom.current());
			if (next != NONE) {
				inventory.setSelectedSlot(next);
			}
		}
	}

	/** Called when the local player has placed a block from the main hand. */
	public static void onPlaced(LocalPlayer player) {
		placedFrom = player.getInventory().getSelectedSlot();
	}

	public static boolean isActive() {
		return active;
	}

	public static void setActive(boolean value) {
		active = value;
		picker = new Picker();
	}

	/** Weight of every hotbar slot; 0 for slots that are switched off or hold no block. */
	public static int[] weights(Inventory inventory) {
		Config config = Config.get();
		int[] weights = new int[Config.SLOTS];
		for (int i = 0; i < weights.length; i++) {
			if (config.slots[i] && inventory.getItem(i).getItem() instanceof BlockItem) {
				weights[i] = config.weights[i];
			}
		}
		return weights;
	}
}
