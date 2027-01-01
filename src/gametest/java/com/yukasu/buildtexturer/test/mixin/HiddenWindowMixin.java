package com.yukasu.buildtexturer.test.mixin;

import com.mojang.renderpearl.backend.opengl.GlBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keeps the test window hidden, so tests can run while the user is playing. */
@Mixin({GlBackend.class, VulkanBackend.class})
abstract class HiddenWindowMixin {
	@ModifyVariable(method = "createWindow", at = @At("HEAD"), argsOnly = true)
	private long buildtexturer$hide(long flags) {
		return flags | SDLVideo.SDL_WINDOW_HIDDEN;
	}
}
