package com.donutpay.hud;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

/** Small helpers shared by the HUD pieces. All text uses the normal Minecraft font. */
public final class Hud {
	private Hud() {}

	static Component comp(String s, boolean bold) {
		return bold ? Component.literal(s).withStyle(ChatFormatting.BOLD) : Component.literal(s);
	}

	static int width(String s, boolean bold) {
		return Minecraft.getInstance().font.width(comp(s, bold));
	}

	static void text(GuiGraphics g, String s, int x, int y, int argb, boolean bold) {
		g.drawString(Minecraft.getInstance().font, comp(s, bold), x, y, argb, true);
	}

	static int alpha(int argb, float a) {
		int na = Math.max(0, Math.min(255, (int) (((argb >>> 24) & 255) * a)));
		return (na << 24) | (argb & 0xFFFFFF);
	}

	static float easeOutCubic(float t) {
		float u = 1 - Math.max(0, Math.min(1, t));
		return 1 - u * u * u;
	}

	static float easeOutBack(float t) {
		t = Math.max(0, Math.min(1, t));
		float c1 = 1.70158f, c3 = c1 + 1;
		float u = t - 1;
		return 1 + c3 * u * u * u + c1 * u * u;
	}

	public static void sound(SoundEvent ev, float pitch) {
		try {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch));
		} catch (Exception ignored) {}
	}
}
