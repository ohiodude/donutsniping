package com.donutpay.hud;

import com.donutpay.core.Cfg;
import com.donutpay.core.Money;
import com.donutpay.gui.Draw;
import com.donutpay.gui.Theme;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Payment notifications. Every card slides in from the top of the screen and slides back out.
 * Tiers: 0 small, 1 avatar, 2 fireworks + big text, 3 mega, 4 rocket + thank you.
 */
public final class NotificationHud {
	private static final class Card {
		String name;
		long amount;
		boolean incoming;
		int tier;
		float age, life, y = Float.NaN;
	}

	private static final class Rocket {
		float x, y, vy, targetY;
		boolean big;
	}

	private static final List<Card> CARDS = new ArrayList<>();
	private static final ArrayDeque<Card> QUEUE = new ArrayDeque<>();
	private static final List<Rocket> ROCKETS = new ArrayList<>();
	private static Card show;
	private static float showT, nextLaunch, nextRing, soundCooldown;
	private static boolean bigExploded;

	private NotificationHud() {}

	// ------------------------------------------------------------------ input

	public static int tierOf(long amount, boolean incoming) {
		if (!incoming) return 0;
		double m = amount / 1e6;
		if (m >= Cfg.ROCKET_FROM.get()) return 4;
		if (m >= Cfg.MEGA_FROM.get()) return 3;
		if (m >= Cfg.FIREWORKS_FROM.get()) return 2;
		if (m >= Cfg.AVATAR_FROM.get()) return 1;
		return 0;
	}

	public static void push(String name, long amount, boolean incoming) {
		Card c = new Card();
		c.name = name;
		c.amount = amount;
		c.incoming = incoming;
		c.tier = tierOf(amount, incoming);
		c.life = c.tier >= 3 ? Cfg.MEGA_DURATION.getInt() : Cfg.DURATION.getInt();
		if (c.tier >= 2) {
			QUEUE.add(c);
		} else {
			add(c);
			if (Cfg.SOUNDS.get() && incoming) Hud.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, c.tier == 1 ? 1.2f : 1.0f);
		}
	}

	private static void add(Card c) {
		CARDS.add(c);
		int small = 0;
		for (Card x : CARDS) if (x != show) small++;
		if (small > 4) {
			for (Card x : CARDS) {
				if (x != show && x != c) {
					x.age = Math.max(x.age, x.life - 0.4f);
					break;
				}
			}
		}
	}

	// ------------------------------------------------------------------ frame

	public static void render(GuiGraphics g, float dt, int W, int H) {
		for (int i = CARDS.size() - 1; i >= 0; i--) {
			Card c = CARDS.get(i);
			c.age += dt;
			if (c.age >= c.life) {
				CARDS.remove(i);
				if (c == show) endShow();
			}
		}
		if (show == null && !QUEUE.isEmpty()) startShow(QUEUE.poll());

		if (show != null) runShow(g, dt, W, H);
		Fx.update(dt);
		Fx.render(g);
		drawCards(g, dt, W, H);
	}

	private static void startShow(Card c) {
		show = c;
		showT = 0;
		nextLaunch = 0.1f;
		nextRing = 0;
		bigExploded = false;
		ROCKETS.clear();
		add(c);
		if (Cfg.SOUNDS.get()) Hud.sound(c.tier >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1f);
	}

	private static void endShow() {
		show = null;
		ROCKETS.clear();
	}

	// ------------------------------------------------------------------ big reactions

	private static void runShow(GuiGraphics g, float dt, int W, int H) {
		Card c = show;
		showT += dt;
		soundCooldown -= dt;
		float fx = Cfg.EFFECTS.percent();
		int tier = c.tier;
		boolean sides = tier == 2;

		// --- launch fireworks
		if (tier == 4 && ROCKETS.isEmpty() && !bigExploded && showT < 0.2f) {
			Rocket r = new Rocket();
			r.x = W / 2f;
			r.y = H + 24;
			r.vy = -H * 0.62f;
			r.targetY = H * 0.17f;
			r.big = true;
			ROCKETS.add(r);
			if (Cfg.SOUNDS.get()) Hud.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7f);
		}
		boolean regular = tier != 4 || bigExploded;
		float interval = tier == 2 ? 0.6f : tier == 3 ? 0.3f : 0.2f;
		nextLaunch -= dt;
		if (regular && nextLaunch <= 0) {
			nextLaunch = interval / Math.max(0.3f, fx);
			Rocket r = new Rocket();
			float side = Fx.R.nextBoolean() ? 1 : 0;
			r.x = sides ? (side == 1 ? W * (0.72f + 0.2f * Fx.R.nextFloat()) : W * (0.08f + 0.2f * Fx.R.nextFloat())) : W * (0.06f + 0.88f * Fx.R.nextFloat());
			r.y = H + 6;
			r.vy = -H * (0.7f + 0.3f * Fx.R.nextFloat());
			r.targetY = H * (0.12f + 0.28f * Fx.R.nextFloat());
			ROCKETS.add(r);
			if (Cfg.SOUNDS.get() && soundCooldown <= 0) {
				Hud.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.9f + Fx.R.nextFloat() * 0.3f);
				soundCooldown = 0.25f;
			}
		}

		// --- rockets
		for (int i = ROCKETS.size() - 1; i >= 0; i--) {
			Rocket r = ROCKETS.get(i);
			if (r.big) r.vy -= H * 0.5f * dt;
			r.y += r.vy * dt;
			int trail = r.big ? 4 : 2;
			for (int k = 0; k < trail; k++) {
				Fx.spark(r.x + (Fx.R.nextFloat() - 0.5f) * (r.big ? 8 : 2), r.y + 6, (Fx.R.nextFloat() - 0.5f) * 30, 40 + Fx.R.nextFloat() * 80,
					0.35f + Fx.R.nextFloat() * 0.3f, r.big ? 3 : 2, Fx.R.nextBoolean() ? 0xFFFFA23A : 0xFFFFE066, 0);
			}
			if (r.y <= r.targetY) {
				ROCKETS.remove(i);
				if (r.big) {
					bigExploded = true;
					Fx.burst(r.x, r.y, (int) (200 * fx), 330, Fx.RAINBOW);
					Fx.burst(r.x, r.y, (int) (120 * fx), 200, Fx.GOLD);
					Fx.ring(r.x, r.y, H * 0.7f, 1.4f, 0xFFFFD54A);
					Fx.ring(r.x, r.y, H * 0.45f, 1.0f, 0xFFFFFFFF);
					if (Cfg.SOUNDS.get()) Hud.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f);
				} else {
					int[] pal = Fx.R.nextInt(3) == 0 ? Fx.GOLD : Fx.RAINBOW;
					Fx.burst(r.x, r.y, (int) ((tier == 2 ? 46 : 70) * fx), tier == 2 ? 150 : 200, pal);
					if (Cfg.SOUNDS.get() && soundCooldown <= 0) {
						Hud.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f + Fx.R.nextFloat() * 0.3f);
						soundCooldown = 0.2f;
					}
				}
			}
		}

		// --- mega extras
		if (tier >= 3) {
			nextRing -= dt;
			if (nextRing <= 0) {
				nextRing = 1.5f;
				Fx.ring(W / 2f, H * 0.28f, H * 0.6f, 1.2f, 0xFFFFD54A);
			}
			if (Fx.R.nextFloat() < dt * 40 * fx) Fx.confetti(W, 1);
			edgeGlow(g, W, H, tier == 4 ? 0xFFFF4DDE : 0xFFFF9A3D, 0.22f + 0.08f * (float) Math.sin(showT * 6));
			if (showT < 0.25f) g.fill(0, 0, W, H, Hud.alpha(0xFFFFF2C0, 0.35f * (1 - showT / 0.25f)));
		} else if (Fx.R.nextFloat() < dt * 8 * fx) {
			Fx.confetti(W, 1);
		}

		if (tier == 4 && !bigExploded) drawBigRocket(g);

		drawBigText(g, c, W, H);
	}

	private static void drawBigRocket(GuiGraphics g) {
		for (Rocket r : ROCKETS) {
			if (!r.big) continue;
			int x = (int) r.x, y = (int) r.y;
			g.fill(x - 5, y - 6, x + 5, y + 22, 0xFFEDEDED);       // body
			g.fill(x - 5, y + 4, x + 5, y + 8, 0xFFCC3333);        // stripe
			g.fill(x - 3, y - 12, x + 3, y - 6, 0xFFCC3333);       // nose
			g.fill(x - 1, y - 16, x + 1, y - 12, 0xFFCC3333);
			g.fill(x - 10, y + 12, x - 5, y + 24, 0xFFCC3333);     // fins
			g.fill(x + 5, y + 12, x + 10, y + 24, 0xFFCC3333);
			g.fill(x - 2, y + 2, x + 2, y + 6, 0xFF55CCFF);        // window
			int flick = Fx.R.nextInt(6);
			g.fill(x - 4, y + 22, x + 4, y + 30 + flick, 0xFFFFA23A);
			g.fill(x - 2, y + 22, x + 2, y + 26 + flick, 0xFFFFF2A0);
		}
	}

	private static void edgeGlow(GuiGraphics g, int W, int H, int color, float strength) {
		int steps = 12, w = 4;
		for (int i = 0; i < steps; i++) {
			int c = Hud.alpha(color, strength * (1 - i / (float) steps));
			g.fill(i * w, 0, i * w + w, H, c);
			g.fill(W - i * w - w, 0, W - i * w, H, c);
			g.fill(0, i * w, W, i * w + w, Hud.alpha(c, 0.7f));
			g.fill(0, H - i * w - w, W, H - i * w, Hud.alpha(c, 0.7f));
		}
	}

	private static void drawBigText(GuiGraphics g, Card c, int W, int H) {
		float fadeOut = Math.max(0, Math.min(1, (c.life - c.age) / 0.6f));
		float pop = Hud.easeOutBack(showT / 0.45f);
		if (c.tier == 4 && showT < 0.5f) return;
		if (c.tier == 4) pop = Hud.easeOutBack((showT - 0.5f) / 0.45f);
		if (pop <= 0.01f) return;

		String amount = Money.format(c.amount);
		float base = (c.tier == 2 ? 3f : c.tier == 3 ? 4f : 5f) * Cfg.BIG_TEXT_SCALE.percent();
		float s = Math.min(base, W * 0.7f / Math.max(1, Hud.width(amount, true)));
		int color = c.tier == 2 ? 0xFFFFD54A : c.tier == 3 ? 0xFFFF9A3D : 0xFFFF6FE5;
		int cy = (int) (H * 0.27f);

		// soft band behind the text so it stays readable without covering the screen
		float bandH = 9 * s + 34;
		int top = (int) (cy - bandH / 2 - 14), bot = (int) (cy + bandH / 2 + 14);
		g.fillGradient(0, top, W, cy, 0x00000000, Hud.alpha(0x66000000, fadeOut * pop));
		g.fillGradient(0, cy, W, bot, Hud.alpha(0x66000000, fadeOut * pop), 0x00000000);

		g.pose().pushMatrix();
		g.pose().translate(W / 2f, cy);
		g.pose().scale(s * pop, s * pop);
		Hud.text(g, amount, -Hud.width(amount, true) / 2, -4, Hud.alpha(color, fadeOut), true);
		g.pose().popMatrix();

		String sub = c.tier == 4 ? "Thank you, " + c.name + "!" : "from " + c.name;
		float ss = c.tier == 4 ? Math.min(2.4f, W * 0.8f / Math.max(1, Hud.width(sub, true))) : 1.3f;
		float subY = cy + 4.5f * s * pop + 6 + 4.5f * ss;
		g.pose().pushMatrix();
		g.pose().translate(W / 2f, subY);
		g.pose().scale(ss, ss);
		Hud.text(g, sub, -Hud.width(sub, c.tier == 4) / 2, -4, Hud.alpha(0xFFFFFFFF, fadeOut * Math.min(1, showT / 0.6f)), c.tier == 4);
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ cards

	private static int accentFor(Card c) {
		if (!c.incoming) return 0xFFFF6B6B;
		return switch (c.tier) {
			case 0 -> 0xFF6BE675;
			case 1 -> 0xFF55FF77;
			case 2 -> 0xFFFFD54A;
			case 3 -> 0xFFFF9A3D;
			default -> 0xFFFF6FE5;
		};
	}

	private static void drawCards(GuiGraphics g, float dt, int W, int H) {
		float S = Cfg.NOTIF_SCALE.percent();
		float top = Cfg.TOP_OFFSET.getInt();
		float cursor = top;

		for (Card c : CARDS) {
			boolean head = c.tier >= 1;
			String amount = (c.incoming ? "+" : "-") + Money.format(c.amount).replace("-", "");
			String line2 = c.incoming ? c.name + " paid you" : "You paid " + c.name;
			int accent = accentFor(c);

			int w, h;
			if (head) {
				w = 44 + Math.max(Hud.width(amount, true), Hud.width(line2, false)) + 14;
				h = 32;
			} else {
				w = Hud.width(amount + "  " + (c.incoming ? "from " : "to ") + c.name, false) + 22;
				h = 20;
			}

			float slot = cursor;
			cursor += h * S + 4;
			if (Float.isNaN(c.y)) c.y = slot;
			c.y += (slot - c.y) * Math.min(1f, dt * 12f);

			float inT = Math.min(1f, c.age / 0.4f);
			float outT = Math.max(0f, Math.min(1f, (c.age - (c.life - 0.4f)) / 0.4f));
			float travel = h * S + top + 12;
			float yy = c.y - travel * (1 - Hud.easeOutCubic(inT)) - travel * outT * outT;
			float alpha = 1f - outT * 0.6f;

			g.pose().pushMatrix();
			g.pose().translate(W / 2f, yy);
			g.pose().scale(S, S);
			int x = -w / 2;

			Draw.roundBorder(g, x, 0, w, h, 5, Draw.argb(Theme.PANEL.rgb(), Theme.NOTIF_OPACITY.percent() * alpha), Hud.alpha(accent, alpha));
			if (head) {
				drawHead(g, c.name, x + 6, 4, 24, Hud.alpha(accent, alpha));
				Hud.text(g, amount, x + 38, 6, Hud.alpha(accent, alpha), true);
				Hud.text(g, line2, x + 38, 19, Hud.alpha(0xFFDDDDDD, alpha), false);
			} else {
				String tail = "  " + (c.incoming ? "from " : "to ") + c.name;
				Hud.text(g, amount, x + 10, 6, Hud.alpha(accent, alpha), true);
				Hud.text(g, tail, x + 10 + Hud.width(amount, true), 6, Hud.alpha(0xFFCFCFCF, alpha), false);
			}
			// time left
			float frac = Math.max(0f, 1f - c.age / c.life);
			g.fill(x + 4, h - 3, x + 4 + (int) ((w - 8) * frac), h - 2, Hud.alpha(accent, alpha * 0.8f));
			g.pose().popMatrix();
		}
	}

	private static void drawHead(GuiGraphics g, String name, int x, int y, int size, int border) {
		g.fill(x - 1, y - 1, x + size + 1, y + size + 1, border);
		try {
			PlayerFaceRenderer.draw(g, skinFor(name), x, y, size);
		} catch (Exception e) {
			g.fill(x, y, x + size, y + size, 0xFF555555);
		}
	}

	private static PlayerSkin skinFor(String name) {
		try {
			var conn = Minecraft.getInstance().getConnection();
			if (conn != null) {
				PlayerInfo info = conn.getPlayerInfo(name);
				if (info != null) return info.getSkin();
			}
			return DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
		} catch (Exception e) {
			return DefaultPlayerSkin.getDefaultSkin();
		}
	}
}
