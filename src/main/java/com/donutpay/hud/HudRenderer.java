package com.donutpay.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Single entry point for everything drawn over the game. Each piece is isolated so one bug can't break the others. */
public final class HudRenderer {
	private static long last = System.nanoTime();

	private HudRenderer() {}

	public static void render(GuiGraphics g, DeltaTracker tracker) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - last) / 1e9f);
		last = now;

		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		int W = g.guiWidth(), H = g.guiHeight();

		try {
			ProfitHud.render(g, W, H);
		} catch (Exception e) {
			System.err.println("[DonutPay] profit hud: " + e);
		}
		try {
			SniperHud.render(g, W, H);
		} catch (Exception e) {
			System.err.println("[DonutPay] sniper hud: " + e);
		}
		try {
			AuctionHud.render(g, dt, W, H);
		} catch (Exception e) {
			System.err.println("[DonutPay] auction hud: " + e);
		}
		try {
			NotificationHud.render(g, dt, W, H);
		} catch (Exception e) {
			System.err.println("[DonutPay] notifications: " + e);
		}
	}
}
