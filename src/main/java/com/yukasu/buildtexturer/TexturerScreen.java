package com.yukasu.buildtexturer;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Slot selection, ratios and a sample wall. */
public final class TexturerScreen extends Screen {
	private static final int WIDTH = 290;
	private static final int HEIGHT = 224;
	private static final int PAD = 11;
	private static final int CARD_W = 28;
	private static final int CARD_STEP = 30;
	private static final int CARD_Y = 42;
	private static final int CARD_H = 60;
	/** Offset inside a card at which the minus and plus buttons start. */
	private static final int BUTTONS_Y = 46;
	private static final int OPTIONS_Y = 109;
	private static final int OPTION_W = 131;
	private static final int OPTION_H = 18;
	private static final int PREVIEW_Y = 149;
	private static final int COLUMNS = 16;
	private static final int ROWS = 4;
	private static final int REFRESH_W = 54;

	private final Inventory inventory;
	private long previewSeed = System.nanoTime();
	private int left;
	private int top;

	public TexturerScreen() {
		super(Component.literal("BuildTexturer"));
		this.inventory = Minecraft.getInstance().player.getInventory();
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		int mx = mouseX - this.left;
		int my = mouseY - this.top;
		g.pose().pushMatrix();
		g.pose().translate(this.left, this.top);
		Ui.bordered(g, 0, 0, WIDTH, HEIGHT, 8, Ui.BACKGROUND, Ui.BORDER);

		Ui.text(g, this.font, "BuildTexturer", PAD, 11, Ui.TEXT);
		boolean on = BuildTexturer.isActive();
		String state = tr(on ? "state.on" : "state.off") + " [" + BuildTexturer.TOGGLE.getTranslatedKeyMessage().getString() + "]";
		Ui.text(g, this.font, state, WIDTH - PAD - 28 - Ui.width(this.font, state), 11, on ? Ui.GREEN : Ui.DIM);
		Ui.toggle(g, WIDTH - PAD - 22, 9, on);
		Ui.text(g, this.font, Ui.fit(this.font, tr("hint"), WIDTH - 2 * PAD), PAD, 28, Ui.DIM);

		int[] weights = BuildTexturer.weights(this.inventory);
		int total = 0;
		for (int weight : weights) {
			total += weight;
		}
		for (int i = 0; i < Config.SLOTS; i++) {
			this.card(g, i, weights[i], total, mx, my);
		}

		Config config = Config.get();
		this.option(g, PAD, tr("option.repeats"), config.avoidRepeats, mx, my);
		this.option(g, WIDTH - PAD - OPTION_W, tr("option.hud"), config.showHud, mx, my);

		Ui.text(g, this.font, tr("preview"), PAD, 136, Ui.DIM);
		if (total > 0) {
			boolean hover = inRefresh(mx, my);
			Ui.round(g, WIDTH - PAD - REFRESH_W, 132, REFRESH_W, 14, 4, hover ? Ui.HOVER : Ui.CARD);
			Ui.centered(g, this.font, tr("refresh"), WIDTH - PAD - REFRESH_W / 2, 135, hover ? Ui.TEXT : Ui.ACCENT);
		}
		this.preview(g, weights, total);
		g.pose().popMatrix();

		int slot = slotAt(mx, my);
		if (slot >= 0 && my < CARD_Y + BUTTONS_Y && !this.inventory.getItem(slot).isEmpty()) {
			ItemStack stack = this.inventory.getItem(slot);
			g.setTooltipForNextFrame(
				stack.getItem() instanceof BlockItem ? stack.getHoverName() : Component.translatable("buildtexturer.not_block"), mouseX, mouseY
			);
		}
	}

	private void card(GuiGraphicsExtractor g, int slot, int weight, int total, int mx, int my) {
		Config config = Config.get();
		boolean on = config.slots[slot];
		int x = PAD + slot * CARD_STEP;
		boolean hover = slotAt(mx, my) == slot;
		Ui.bordered(g, x, CARD_Y, CARD_W, CARD_H, 5, hover ? Ui.HOVER : Ui.CARD, on ? Ui.ACCENT : Ui.BORDER);
		Ui.centered(g, this.font, String.valueOf(slot + 1), x + CARD_W / 2, CARD_Y + 4, on ? Ui.ACCENT : Ui.DIM);
		ItemStack stack = this.inventory.getItem(slot);
		if (!stack.isEmpty()) {
			g.fakeItem(stack, x + 6, CARD_Y + 14);
			if (weight == 0) {
				// Dims items that will not be placed.
				g.fill(x + 6, CARD_Y + 14, x + 22, CARD_Y + 30, 0xA014203B);
			}
		}
		String share = weight > 0 ? "%" + Math.round(100.0F * weight / total) : "-";
		Ui.centered(g, this.font, share, x + CARD_W / 2, CARD_Y + 34, weight > 0 ? Ui.GREEN : Ui.DIM);
		if (on) {
			boolean buttons = hover && my >= CARD_Y + BUTTONS_Y;
			boolean plus = mx - x >= CARD_W / 2;
			Ui.centered(g, this.font, "-", x + 6, CARD_Y + 48, buttons && !plus ? Ui.TEXT : Ui.DIM);
			Ui.centered(g, this.font, String.valueOf(config.weights[slot]), x + CARD_W / 2, CARD_Y + 48, Ui.TEXT);
			Ui.centered(g, this.font, "+", x + CARD_W - 6, CARD_Y + 48, buttons && plus ? Ui.TEXT : Ui.DIM);
		}
	}

	private void option(GuiGraphicsExtractor g, int x, String label, boolean on, int mx, int my) {
		boolean hover = in(mx, my, x, OPTIONS_Y, OPTION_W, OPTION_H);
		Ui.round(g, x, OPTIONS_Y, OPTION_W, OPTION_H, 5, hover ? Ui.HOVER : Ui.CARD);
		Ui.text(g, this.font, Ui.fit(this.font, label, OPTION_W - 36), x + 6, OPTIONS_Y + 5, Ui.TEXT);
		Ui.toggle(g, x + OPTION_W - 27, OPTIONS_Y + 3, on);
	}

	/** A wall filled by the same picker that is used in the world. */
	private void preview(GuiGraphicsExtractor g, int[] weights, int total) {
		int x = (WIDTH - COLUMNS * 16) / 2;
		if (total == 0) {
			Ui.round(g, x, PREVIEW_Y, COLUMNS * 16, ROWS * 16, 5, Ui.CARD);
			Ui.centered(g, this.font, tr("empty"), WIDTH / 2, PREVIEW_Y + ROWS * 8 - 4, Ui.DIM);
			return;
		}
		BlockStateModelSet models = this.minecraft.getModelManager().getBlockStateModelSet();
		TextureAtlasSprite[] sprites = new TextureAtlasSprite[Config.SLOTS];
		for (int i = 0; i < sprites.length; i++) {
			if (weights[i] > 0 && this.inventory.getItem(i).getItem() instanceof BlockItem item) {
				sprites[i] = models.getParticleMaterial(item.getBlock().defaultBlockState()).sprite();
			}
		}
		Random random = new Random(this.previewSeed);
		Picker picker = new Picker();
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				int slot = picker.next(weights, Config.get().avoidRepeats, random);
				picker.used(slot);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, sprites[slot], x + column * 16, PREVIEW_Y + row * 16, 16, 16);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		double mx = event.x() - this.left;
		double my = event.y() - this.top;
		Config config = Config.get();
		int slot = slotAt(mx, my);
		if (slot >= 0) {
			if (config.slots[slot] && my >= CARD_Y + BUTTONS_Y) {
				changeWeight(slot, mx - PAD - slot * CARD_STEP >= CARD_W / 2.0 ? 1 : -1);
			} else {
				config.slots[slot] = !config.slots[slot];
			}
		} else if (in(mx, my, WIDTH - PAD - 90, 5, 90, 20)) {
			BuildTexturer.setActive(!BuildTexturer.isActive());
		} else if (in(mx, my, PAD, OPTIONS_Y, OPTION_W, OPTION_H)) {
			config.avoidRepeats = !config.avoidRepeats;
		} else if (in(mx, my, WIDTH - PAD - OPTION_W, OPTIONS_Y, OPTION_W, OPTION_H)) {
			config.showHud = !config.showHud;
		} else if (inRefresh(mx, my)) {
			this.previewSeed = System.nanoTime();
		} else {
			return super.mouseClicked(event, doubleClick);
		}
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int slot = slotAt(x - this.left, y - this.top);
		if (slot >= 0 && Config.get().slots[slot] && scrollY != 0) {
			changeWeight(slot, scrollY > 0 ? 1 : -1);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (BuildTexturer.MENU.matches(event) || this.minecraft.options.keyInventory.matches(event)) {
			this.onClose();
			return true;
		}
		if (BuildTexturer.TOGGLE.matches(event)) {
			BuildTexturer.setActive(!BuildTexturer.isActive());
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		Config.get().save();
	}

	private static void changeWeight(int slot, int change) {
		int[] weights = Config.get().weights;
		weights[slot] = Math.clamp(weights[slot] + change, 1, Config.MAX_WEIGHT);
	}

	/** The card under a point relative to the panel, or -1. */
	private static int slotAt(double mx, double my) {
		for (int i = 0; i < Config.SLOTS; i++) {
			if (in(mx, my, PAD + i * CARD_STEP, CARD_Y, CARD_W, CARD_H)) {
				return i;
			}
		}
		return -1;
	}

	private static boolean inRefresh(double mx, double my) {
		return in(mx, my, WIDTH - PAD - REFRESH_W, 132, REFRESH_W, 14);
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static String tr(String key) {
		return Component.translatable("buildtexturer." + key).getString();
	}
}
