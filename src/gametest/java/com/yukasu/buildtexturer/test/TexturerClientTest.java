package com.yukasu.buildtexturer.test;

import com.yukasu.buildtexturer.BuildTexturer;
import com.yukasu.buildtexturer.Config;
import com.yukasu.buildtexturer.Picker;
import com.yukasu.buildtexturer.TexturerScreen;
import java.util.Arrays;
import java.util.Random;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class TexturerClientTest implements FabricClientGameTest {
	private static final Item[] HOTBAR = {Items.STONE, Items.COBBLESTONE, Items.ANDESITE, Items.TUFF, Items.OAK_PLANKS};

	@Override
	public void runTest(ClientGameTestContext context) {
		picker();
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected("tr_tr");
			mc.options.languageCode = "tr_tr";
			// The hidden window never has the focus.
			mc.options.pauseOnLostFocus = false;
		});
		var reload = context.computeOnClient(mc -> mc.reloadResourcePacks());
		context.waitFor(mc -> reload.isDone(), 1200);
		context.waitTicks(20);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				for (int i = 0; i < HOTBAR.length; i++) {
					player.getInventory().setItem(i, new ItemStack(HOTBAR[i], 64));
				}
				player.getInventory().setItem(7, new ItemStack(Items.STICK));
			});
			context.waitTicks(10);
			context.runOnClient(mc -> {
				Config config = Config.get();
				Arrays.fill(config.slots, false);
				Arrays.fill(config.slots, 0, 4, true);
				Arrays.fill(config.weights, 1);
				config.avoidRepeats = true;
				config.showHud = true;
				mc.player.getInventory().setSelectedSlot(0);
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(player.getBlockX() + 0.5, player.getY(), player.getBlockZ() + 0.5);
			});
			context.waitTicks(5);
			BlockPos feet = context.computeOnClient(mc -> mc.player.blockPosition());

			context.takeScreenshot("0-start");
			context.runOnClient(mc -> check(mc.gui.screen() == null, "unexpected screen " + mc.gui.screen()));
			// Off: nothing may change.
			int[] used = this.placeAll(context, world, feet, false);
			check(used[0] == 9, "slot changed while off: " + Arrays.toString(used));

			context.getInput().pressKey(BuildTexturer.TOGGLE);
			context.waitTicks(2);
			context.runOnClient(mc -> check(BuildTexturer.isActive(), "toggle key did not work"));
			Arrays.fill(used, 0);
			for (int round = 0; round < 3; round++) {
				int[] more = this.placeAll(context, world, feet, true);
				for (int i = 0; i < used.length; i++) {
					used[i] += more[i];
				}
			}
			System.out.println("[TEXTURER-TEST] used per slot " + Arrays.toString(used));
			check(Arrays.stream(used, 0, 4).filter(n -> n > 0).count() >= 3 && used[4] == 0, "bad spread " + Arrays.toString(used));
			context.takeScreenshot("1-placed");

			// Without clicks the mod does nothing, and clicking the air does not move the slot.
			int slot = slot(context);
			context.getInput().lookAt(0.0F, -90.0F);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(40);
			check(slot(context) == slot, "slot moved without placing");

			// A slot that is not chosen stays selected.
			clear(world, feet);
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(4));
			aimAtGround(context, 0, 3);
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(5);
			check(slot(context) == 4, "left a slot that is not chosen");
			world.getServer().runOnServer(server -> check(server.overworld().getBlockState(feet.offset(0, 0, 3)).is(Blocks.OAK_PLANKS), "planks not placed"));

			// The menu, driven by real clicks.
			context.getInput().pressKey(BuildTexturer.MENU);
			context.waitForScreen(TexturerScreen.class);
			context.waitTicks(3);
			context.takeScreenshot("2-menu");
			this.click(context, 11 + 4 * 30 + 14, 60);
			context.runOnClient(mc -> check(Config.get().slots[4], "card click did not choose the slot"));
			this.click(context, 11 + 20, 94);
			this.click(context, 11 + 20, 94);
			context.runOnClient(mc -> check(Config.get().weights[0] == 3, "plus did not work"));
			this.click(context, 11 + 7 * 30 + 14, 60);
			context.waitTicks(3);
			context.takeScreenshot("3-menu-changed");
			this.click(context, 268, 15);
			context.runOnClient(mc -> check(!BuildTexturer.isActive(), "header switch did not work"));
			context.getInput().pressKey(BuildTexturer.MENU);
			context.waitTicks(3);
			context.runOnClient(mc -> check(mc.gui.screen() == null, "menu key did not close the menu"));
			System.out.println("[TEXTURER-TEST] ALL OK");
		}
	}

	private static void picker() {
		Random random = new Random(1);
		Picker picker = new Picker();
		int[] weights = {3, 0, 1, 0, 0, 0, 0, 0, 0};
		int[] counts = new int[9];
		for (int i = 0; i < 40000; i++) {
			int next = picker.next(weights, false, random);
			picker.used(next);
			counts[next]++;
		}
		check(counts[0] + counts[2] == 40000 && Math.abs(counts[0] - 30000) < 600, "weights are off: " + Arrays.toString(counts));
		int last = -1;
		int run = 0;
		for (int i = 0; i < 40000; i++) {
			int next = picker.next(weights, true, random);
			picker.used(next);
			run = next == last ? run + 1 : 1;
			last = next;
			check(i < 3 || run <= 2, "three in a row");
		}
		check(new Picker().next(new int[9], true, random) == -1, "picked from nothing");
		picker = new Picker();
		for (int i = 0; i < 5; i++) {
			picker.used(0);
		}
		check(picker.next(new int[] {1, 0, 0, 0, 0, 0, 0, 0, 0}, true, random) == 0, "single slot must keep working");
	}

	/** Places 9 blocks on the ground, one click each, and returns how often each slot was used. */
	private int[] placeAll(ClientGameTestContext context, TestSingleplayerContext world, BlockPos feet, boolean on) {
		clear(world, feet);
		context.waitTicks(3);
		int[] used = new int[9];
		int placed = 0;
		for (int z = 4; z >= 2; z--) {
			for (int x = -1; x <= 1; x++) {
				BlockPos target = feet.offset(x, 0, z);
				aimAtGround(context, x, z);
				context.waitTicks(3);
				int slot = slot(context);
				used[slot]++;
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(4);
				int after = slot(context);
				int expected = ++placed;
				world.getServer().runOnServer(server -> {
					var block = server.overworld().getBlockState(target).getBlock();
					check(block == ((BlockItem) HOTBAR[slot]).getBlock(), "wrong block at " + target + ": " + block + ", held slot " + slot);
					int found = 0;
					for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, 0, -6), feet.offset(6, 4, 6))) {
						found += server.overworld().getBlockState(pos).isAir() ? 0 : 1;
					}
					check(found == expected, "one click must place one block, found " + found + " after " + expected);
					check(player(server).getInventory().getSelectedSlot() == after, "server and client disagree about the slot");
				});
				check(on || after == slot, "slot changed while off");
			}
		}
		return used;
	}

	/** Looks at the middle of the ground at an offset from the player, who stands in the middle of a block. */
	private static void aimAtGround(ClientGameTestContext context, int x, int z) {
		context.getInput().lookAt((float) -Math.toDegrees(Math.atan2(x, z)), (float) Math.toDegrees(Math.atan2(1.62, Math.hypot(x, z))));
	}

	private static void clear(TestSingleplayerContext world, BlockPos feet) {
		world.getServer().runOnServer(server -> BlockPos.betweenClosed(feet.offset(-6, 0, -6), feet.offset(6, 4, 6))
			.forEach(pos -> server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
	}

	private static int slot(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
	}

	/** Clicks at a position relative to the panel's corner. */
	private void click(ClientGameTestContext context, int x, int y) {
		double[] pos = context.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			return new double[] {((mc.gui.screen().width - 290) / 2 + x) * scale, ((mc.gui.screen().height - 224) / 2 + y) * scale};
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTick();
		context.getInput().pressMouse(1);
		context.waitTick();
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}
}
