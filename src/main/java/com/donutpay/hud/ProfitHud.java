package com.donutpay.hud;

import com.donutpay.core.Cfg;
import com.donutpay.core.Money;
import com.donutpay.core.Stats;
import com.donutpay.gui.Draw;
import net.minecraft.client.gui.GuiGraphics;

/** Profit (green / red / white) in a corner, or a plain Total above the XP bar when Profit is off. */
public final class ProfitHud {
	private ProfitHud() {}

	public static void render(GuiGraphics g, int W, int H) {
		float s = Cfg.PROFIT_SCALE.percent();
		if (Cfg.PROFIT_ON.get()) {
			long net = Stats.net();
			String label = "Profit: ";
			String value = Money.signed(net);
			int w = Hud.width(label, false) + Hud.width(value, true) + 12;
			String pos = Cfg.PROFIT_POS.get();
			float x, y;
			if (pos.equals("Top right")) {
				x = W - 6 - w * s;
				y = 6;
			} else if (pos.equals("Above XP bar")) {
				x = (W - w * s) / 2f;
				y = H - 47 + Cfg.TOTAL_Y.getInt();
			} else {
				x = 6;
				y = 6;
			}
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(s, s);
			Draw.round(g, 0, 0, w, 16, 4, 0x99000000);
			Hud.text(g, label, 6, 4, 0xFFBBBBBB, false);
			Hud.text(g, value, 6 + Hud.width(label, false), 4, Cfg.profitColor(net), true);
			g.pose().popMatrix();
		} else {
			long v = switch (Cfg.TOTAL_MODE.get()) {
				case "Sent" -> Stats.sent;
				case "Net" -> Stats.net();
				default -> Stats.received;
			};
			String text = "Total: " + Money.format(v);
			g.pose().pushMatrix();
			g.pose().translate(W / 2f, H - 47 + Cfg.TOTAL_Y.getInt());
			g.pose().scale(s, s);
			Hud.text(g, text, -Hud.width(text, false) / 2, 0, 0xFFFFFFFF, false);
			g.pose().popMatrix();
		}
	}
}
