package com.donutpay.hud;

import com.donutpay.core.Sniper;
import com.donutpay.gui.Draw;
import net.minecraft.client.gui.GuiGraphics;

/** Small status box for the sniper (top left, under the Profit pill). */
public final class SniperHud {
	private SniperHud() {}

	public static void render(GuiGraphics g, int W, int H) {
		if (!Sniper.ENABLED.get()) return;
		int lines = 1 + Math.min(3, Sniper.LOG.size());
		int w = Hud.width("Sniper: " + Sniper.status, false);
		for (int i = Math.max(0, Sniper.LOG.size() - 3); i < Sniper.LOG.size(); i++) w = Math.max(w, Hud.width(Sniper.LOG.get(i), false));
		w += 12;
		int h = lines * 11 + 6;
		Draw.round(g, 6, 28, w, h, 4, 0x99000000);
		Hud.text(g, "Sniper: " + Sniper.status, 12, 31, 0xFFFFD54A, false);
		int y = 42;
		for (int i = Math.max(0, Sniper.LOG.size() - 3); i < Sniper.LOG.size(); i++) {
			Hud.text(g, Sniper.LOG.get(i), 12, y, 0xFFCFCFCF, false);
			y += 11;
		}
	}
}
