package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.hud.KeystrokesFeature;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Click source for the keystrokes HUD.
 *
 * <p>Target: {@code MouseHandler#onPress(long, int, int, int)} at the head.
 * Reason: this is the single place the game turns a raw mouse event into a
 * button press, and it runs before the screen or the player consumes it, so the
 * HUD sees every press exactly once. Fallback: without this injector the CPS
 * readout stays at zero; the key chips still work, because they read the key
 * mappings directly.</p>
 *
 * <p>Only press events are forwarded. Releases and repeats are ignored, and the
 * feature itself drops presses that happen while a screen is open, so clicking
 * through a menu cannot inflate the count.</p>
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Inject(method = "onPress", at = @At("HEAD"), require = 0)
	private void aurora$onPress(long window, int button, int action, int modifiers, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) {
			return;
		}

		KeystrokesFeature keystrokes = AuroraClient.keystrokesOrNull();

		if (keystrokes != null) {
			keystrokes.onClick(button);
		}
	}
}
