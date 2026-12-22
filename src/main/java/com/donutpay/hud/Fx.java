package com.donutpay.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/** Tiny 2D particle system for fireworks, confetti and sparkles. Pure drawing: no entities, no packets. */
final class Fx {
	private static final class P {
		float x, y, vx, vy, life, max, size, grav;
		int color;
	}

	private static final class Ring {
		float x, y, age, max, radius;
		int color;
	}

	static final Random R = new Random();
	private static final List<P> PARTS = new ArrayList<>();
	private static final List<Ring> RINGS = new ArrayList<>();
	private static final int CAP = 900;

	static final int[] GOLD = {0xFFFFD54A, 0xFFFFF1A8, 0xFFFFB02E, 0xFFFFFFFF};
	static final int[] RAINBOW = {0xFFFF5555, 0xFFFFAA33, 0xFFFFEE55, 0xFF55FF77, 0xFF55CCFF, 0xFFB57BFF, 0xFFFF77DD};

	private Fx() {}

	static void clear() {
		PARTS.clear();
		RINGS.clear();
	}

	static void spark(float x, float y, float vx, float vy, float life, float size, int color, float grav) {
		if (PARTS.size() >= CAP) return;
		P p = new P();
		p.x = x;
		p.y = y;
		p.vx = vx;
		p.vy = vy;
		p.life = life;
		p.max = life;
		p.size = size;
		p.color = color;
		p.grav = grav;
		PARTS.add(p);
	}

	static void burst(float cx, float cy, int count, float speed, int[] palette) {
		int color = palette[R.nextInt(palette.length)];
		for (int i = 0; i < count; i++) {
			double a = R.nextDouble() * Math.PI * 2;
			float s = speed * (0.35f + R.nextFloat() * 0.65f);
			int c = R.nextInt(5) == 0 ? palette[R.nextInt(palette.length)] : color;
			spark(cx, cy, (float) Math.cos(a) * s, (float) Math.sin(a) * s, 0.8f + R.nextFloat() * 0.7f, R.nextInt(3) == 0 ? 3 : 2, c, 70);
		}
	}

	static void ring(float x, float y, float maxRadius, float seconds, int color) {
		Ring r = new Ring();
		r.x = x;
		r.y = y;
		r.max = seconds;
		r.radius = maxRadius;
		r.color = color;
		RINGS.add(r);
	}

	static void confetti(float width, int count) {
		for (int i = 0; i < count; i++) {
			spark(R.nextFloat() * width, -4, (R.nextFloat() - 0.5f) * 40, 30 + R.nextFloat() * 50, 2.5f + R.nextFloat() * 1.5f, 2, RAINBOW[R.nextInt(RAINBOW.length)], 25);
		}
	}

	static void update(float dt) {
		for (int i = PARTS.size() - 1; i >= 0; i--) {
			P p = PARTS.get(i);
			p.life -= dt;
			if (p.life <= 0) {
				PARTS.remove(i);
				continue;
			}
			p.vx -= p.vx * dt * 1.3f;
			p.vy += p.grav * dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
		}
		for (int i = RINGS.size() - 1; i >= 0; i--) {
			Ring r = RINGS.get(i);
			r.age += dt;
			if (r.age >= r.max) RINGS.remove(i);
		}
	}

	static void render(GuiGraphics g) {
		for (Ring r : RINGS) {
			float t = r.age / r.max;
			float rad = r.radius * Hud.easeOutCubic(t);
			int c = Hud.alpha(r.color, 1 - t);
			int dots = Math.max(24, (int) (rad / 3));
			for (int i = 0; i < dots; i++) {
				double a = i * Math.PI * 2 / dots;
				int x = (int) (r.x + Math.cos(a) * rad), y = (int) (r.y + Math.sin(a) * rad);
				g.fill(x, y, x + 2, y + 2, c);
			}
		}
		for (P p : PARTS) {
			float a = Math.min(1f, p.life / p.max * 1.6f);
			int c = Hud.alpha(p.color, a);
			int s = (int) p.size;
			int x = (int) p.x, y = (int) p.y;
			g.fill(x, y, x + s, y + s, c);
			if (s >= 3) g.fill(x - 1, y + 1, x + s + 1, y + 2, Hud.alpha(p.color, a * 0.5f));
		}
	}
}
