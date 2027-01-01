package com.yukasu.buildtexturer.mixin;

import com.yukasu.buildtexturer.BuildTexturer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void buildtexturer$placed(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> info) {
		if (info.getReturnValue().consumesAction() && context.getHand() == InteractionHand.MAIN_HAND
			&& context.getPlayer() instanceof LocalPlayer player) {
			BuildTexturer.onPlaced(player);
		}
	}
}
