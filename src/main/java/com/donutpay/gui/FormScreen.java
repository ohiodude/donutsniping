package com.donutpay.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A small dialog with one or more text fields. The handler returns an error message, or null when accepted. */
public class FormScreen extends Screen {
	public interface Handler {
		String apply(String[] values);
	}

	private static final int W = 380;

	private final Screen parent;
	private final String title;
	private final String[] labels, initial;
	private final Handler handler;
	private final int maxLen;
	private final List<EditBox> boxes = new ArrayList<>();
	private String error = "";
	private final List<int[]> rects = new ArrayList<>();
	private final List<Runnable> actions = new ArrayList<>();

	public FormScreen(Screen parent, String title, String[] labels, String[] initial, int maxLen, Handler handler) {
		super(Component.literal(title));
		this.parent = parent;
		this.title = title;
		this.labels = labels;
		this.initial = initial;
		this.maxLen = maxLen;
		this.handler = handler;
	}

	@Override
	protected void init() {
		boxes.clear();
		for (int i = 0; i < labels.length; i++) {
			EditBox b = new EditBox(this.font, 0, 0, W - 44, 12, Component.literal(labels[i]));
			b.setBordered(false);
			b.setMaxLength(maxLen);
			b.setTextColor(Theme.text());
			b.setValue(initial[i]);
			addRenderableWidget(b);
			boxes.add(b);
		}
		if (!boxes.isEmpty()) setInitialFocus(boxes.get(0));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}

	private void save() {
		String[] v = new String[boxes.size()];
		for (int i = 0; i < v.length; i++) v[i] = boxes.get(i).getValue().trim();
		String err = handler.apply(v);
		if (err == null) onClose();
		else error = err;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] r = rects.get(i);
			if (event.x() >= r[0] && event.x() < r[0] + r[2] && event.y() >= r[1] && event.y() < r[1] + r[3]) {
				actions.get(i).run();
				return true;
			}
		}
		return false;
	}

	private void button(GuiGraphics g, int x, int y, int w, String label, boolean primary, int mx, int my, Runnable r) {
		boolean hover = mx >= x && mx < x + w && my >= y && my < y + 20;
		int base = primary ? Theme.accent() : Theme.button();
		Draw.round(g, x, y, w, 20, 6, hover ? Draw.mix(base, 0xFFFFFF, 0.14f) : base);
		Draw.text(g, font, label, x + (w - font.width(label)) / 2, y + 6, primary ? 0xFFFFFFFF : Theme.soft(), false);
		rects.add(new int[] {x, y, w, 20});
		actions.add(r);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		rects.clear();
		actions.clear();
		int H = 64 + labels.length * 38 + (error.isEmpty() ? 0 : 14);
		int px = (this.width - W) / 2, py = (this.height - H) / 2;
		if (Theme.DIM_BACKGROUND.get()) g.fill(0, 0, this.width, this.height, 0x88000000);
		if (Theme.BORDER.get()) Draw.round(g, px - 1, py - 1, W + 2, H + 2, Theme.radius() + 2, Theme.line());
		Draw.round(g, px, py, W, H, Theme.radius() + 2, (Theme.panelSolid() & 0xFFFFFF) | 0xF0000000);
		Draw.text(g, font, title, px + 16, py + 12, Theme.text(), true);

		for (int i = 0; i < boxes.size(); i++) {
			int y = py + 32 + i * 38;
			if (!labels[i].isEmpty()) Draw.text(g, font, labels[i], px + 16, y, Theme.muted(), false);
			Draw.round(g, px + 16, y + 11, W - 32, 20, 6, Theme.field());
			EditBox b = boxes.get(i);
			b.setX(px + 24);
			b.setY(y + 16);
			b.setWidth(W - 48);
		}
		int by = py + H - 30;
		if (!error.isEmpty()) Draw.text(g, font, error, px + 16, by - 14, 0xFFFF6B6B, false);
		button(g, px + W - 16 - 56, by, 56, "Save", true, mx, my, this::save);
		button(g, px + W - 16 - 56 - 8 - 56, by, 56, "Cancel", false, mx, my, this::onClose);
		super.render(g, mx, my, delta);
	}
}
