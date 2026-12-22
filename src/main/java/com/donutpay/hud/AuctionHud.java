package com.donutpay.hud;

import com.donutpay.core.Auction;
import com.donutpay.core.Cfg;
import com.donutpay.core.ItemIds;
import com.donutpay.core.Money;
import com.donutpay.gui.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * Auction display: the item floats up and down and turns slowly, a ring of sparkles circles it, a
 * timer sits above it, and a panel shows the time left, the minimum price and the top bid.
 */
public final class AuctionHud {
	private static float t;
	private static boolean wasVisible, wasRunning;
	private static float appear;

	private AuctionHud() {}

	public static void render(GuiGraphics g, float dt, int W, int H) {
		boolean vis = Auction.visible();
		if (!vis) {
			wasVisible = false;
			wasRunning = false;
			return;
		}
		ItemStack stack = ItemIds.stack(Auction.itemId);
		if (stack.isEmpty()) return;

		t += dt;
		if (!wasVisible) {
			wasVisible = true;
			appear = 0;
			burst(W, H);
			if (Cfg.SOUNDS.get()) Hud.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
		}
		appear = Math.min(1f, appear + dt / 0.6f);
		if (wasRunning && !Auction.running && Cfg.SOUNDS.get()) Hud.sound(SoundEvents.PLAYER_LEVELUP, 1f);
		wasRunning = Auction.running;

		float S = Cfg.AUC_SCALE.percent();
		float cx = W - 90 + Cfg.AUC_X.getInt();
		float cy = 112 + Cfg.AUC_Y.getInt();
		float bob = (float) Math.sin(t * 2.2) * Cfg.BOB.getInt() * S;
		float angle = t * (float) Cfg.SPIN.get();
		float sx = (float) Math.cos(angle);
		if (Math.abs(sx) < 0.1f) sx = sx < 0 ? -0.1f : 0.1f;
		float pop = Hud.easeOutBack(appear);

		if (Cfg.AUC_GLOW.get()) {
			for (int i = 0; i < 6; i++) {
				float r = (48 - i * 7) * S * pop;
				Draw.round(g, (int) (cx - r), (int) (cy + bob * 0.3f - r), (int) (2 * r), (int) (2 * r), (int) r, Hud.alpha(0xFFFFD54A, 0.045f));
			}
			float shrink = 1f - Math.abs(bob) / (Math.max(1f, Cfg.BOB.getInt() * S)) * 0.15f;
			for (int row = -3; row <= 3; row++) {
				float half = 26 * S * pop * shrink * (float) Math.sqrt(1 - (row / 4f) * (row / 4f));
				int yy = (int) (cy + 38 * S + row * S);
				g.fill((int) (cx - half), yy, (int) (cx + half), yy + Math.max(1, (int) S), Hud.alpha(0xFF000000, 0.14f));
			}
		}

		// timer over the item
		String clock = Auction.running ? Money.clock(Auction.remainingMs()) : "ENDED";
		int clockColor = Auction.running ? (Auction.remainingMs() < 30_000 ? 0xFFFF6B6B : 0xFFFFFFFF) : 0xFFFFD54A;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy - 36 * S - 6);
		g.pose().scale(1.4f * S, 1.4f * S);
		Hud.text(g, clock, -Hud.width(clock, true) / 2, -4, clockColor, true);
		g.pose().popMatrix();

		// sparkle ring behind-and-around the item
		if (Cfg.SPARKLES.get()) {
			int n = 12;
			for (int i = 0; i < n; i++) {
				double a = t * 1.1 + i * Math.PI * 2 / n;
				float px = cx + (float) Math.cos(a) * 34 * S * pop;
				float py = cy + bob * 0.5f + (float) Math.sin(a) * 13 * S * pop - 2;
				float tw = 0.5f + 0.5f * (float) Math.sin(t * 5 + i * 1.7);
				star(g, (int) px, (int) py, tw > 0.75f ? 2 : 1, Hud.alpha(i % 3 == 0 ? 0xFFFFF1A8 : 0xFFFFFFFF, 0.45f + 0.55f * tw));
			}
		}

		// the item itself: a stack of thin slices gives it thickness while it turns
		boolean block = stack.getItem() instanceof BlockItem;
		int depth = block ? Math.min(2, Cfg.AUC_DEPTH.getInt()) : Cfg.AUC_DEPTH.getInt();
		float sinA = (float) Math.sin(angle);
		float step = 0.55f * 3f * S * pop;
		boolean facing = Math.cos(angle) >= 0;
		for (int n = 0; n <= depth; n++) {
			int k = facing ? n : depth - n;           // always draw back to front
			float z = k - depth / 2f;
			g.pose().pushMatrix();
			g.pose().translate(cx + z * step * sinA, cy + bob);
			g.pose().scale(3f * S * sx * pop, 3f * S * pop);
			g.pose().translate(-8f, -8f);
			g.renderItem(stack, 0, 0);
			g.pose().popMatrix();
		}

		if (Cfg.SHOW_TIMER.get()) panel(g, stack, cx, cy + 34 * S + 8);
	}

	private static void burst(int W, int H) {
		float S = Cfg.AUC_SCALE.percent();
		float cx = W - 90 + Cfg.AUC_X.getInt();
		float cy = 112 + Cfg.AUC_Y.getInt();
		for (int i = 0; i < 26; i++) {
			double a = Fx.R.nextDouble() * Math.PI * 2;
			float sp = 25 + Fx.R.nextFloat() * 45;
			Fx.spark(cx, cy, (float) Math.cos(a) * sp * S, (float) Math.sin(a) * sp * S, 0.7f + Fx.R.nextFloat() * 0.5f, 2, Fx.GOLD[Fx.R.nextInt(Fx.GOLD.length)], 0);
		}
	}

	private static void star(GuiGraphics g, int x, int y, int r, int color) {
		g.fill(x - r, y, x + r + 1, y + 1, color);
		g.fill(x, y - r, x + 1, y + r + 1, color);
		if (r > 1) g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
	}

	private static void panel(GuiGraphics g, ItemStack stack, float cx, float top) {
		float S = Cfg.AUC_SCALE.percent();
		String name = stack.getHoverName().getString();
		Auction.Bid best = Auction.top();
		String l1 = name;
		String l2 = "Min " + Money.format(Auction.minPrice());
		String l3 = best == null ? "No payments yet" : "Top " + Money.format(best.amount()) + " - " + best.name();
		String l0 = Auction.running ? "Time left " + Money.clock(Auction.remainingMs()) : "Auction ended";
		int w = Math.max(Math.max(Hud.width(l1, true), Hud.width(l3, false)), Math.max(Hud.width(l0, false), Hud.width(l2, false))) + 16;
		w = Math.max(w, 110);
		int h = 52;
		g.pose().pushMatrix();
		g.pose().translate(cx, top);
		g.pose().scale(S, S);
		int x = -w / 2;
		Draw.round(g, x, 0, w, h, 5, 0xAA000000);
		Hud.text(g, l1, -Hud.width(l1, true) / 2, 5, 0xFFFFD54A, true);
		Hud.text(g, l0, -Hud.width(l0, false) / 2, 17, 0xFFFFFFFF, false);
		Hud.text(g, l2, -Hud.width(l2, false) / 2, 28, 0xFFBBBBBB, false);
		Hud.text(g, l3, -Hud.width(l3, false) / 2, 39, best == null ? 0xFF999999 : 0xFF6BE675, false);
		if (Auction.running) {
			float frac = Math.max(0f, Math.min(1f, Auction.remainingMs() / (float) Math.max(1, Auction.endMs - Auction.startMs)));
			g.fill(x + 4, h - 3, x + 4 + (int) ((w - 8) * frac), h - 1, 0xFFFFD54A);
		}
		g.pose().popMatrix();
	}
}
