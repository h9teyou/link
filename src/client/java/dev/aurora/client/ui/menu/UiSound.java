package dev.aurora.client.ui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Tiny UI sound helper so every widget sounds the same. */
public final class UiSound {
	private UiSound() {
	}

	public static void click() {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.getSoundManager() != null) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		}
	}

	public static void toggle() {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.getSoundManager() != null) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.35F));
		}
	}
}
