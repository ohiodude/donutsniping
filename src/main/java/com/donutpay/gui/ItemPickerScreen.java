package com.donutpay.gui;

import com.donutpay.core.ItemIds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Searchable list of every item in the game. Click one to pick it. */
public class ItemPickerScreen extends Screen {
	private record Entry(String id, String name, String haystack, ItemStack stack) {}

	private static List<Entry> ALL;
	private static final int W = 340, H = 316, ROW = 22;

	private final Screen parent;
	private final Consumer<String> onPick;
	private final String current;
	private EditBox box;
	private List<Entry> shown = new ArrayList<>();
	private double scroll;
	private int listTop, listBottom;
	private final List<int[]> rects = new ArrayList<>();
	private final List<Runnable> actions = new ArrayList<>();

	public ItemPickerScreen(Screen parent, String current, Consumer<String> onPick) {
		super(Component.literal("Choose an item"));
		this.parent = parent;
		this.current = current;
		this.onPick = onPick;
	}

	private static List<Entry> all() {
		if (ALL == null) {
			List<Entry> list = new ArrayList<>();
			for (String id : ItemIds.ids()) {
				ItemStack s = ItemIds.stack(id);
				if (s.isEmpty()) continue;
				String name = s.getHoverName().getString();
				list.add(new Entry(id, name, (name + " " + id).toLowerCase(Locale.ROOT), s));
			}
			list.sort(Comparator.comparing(e -> e.name().toLowerCase(Locale.ROOT)));
			ALL = list;
		}
		return ALL;
	}

	@Override
	protected void init() {
		box = new EditBox(this.font, 0, 0, W - 56, 12, Component.literal("Search"));
		box.setBordered(false);
		box.setHint(Component.literal("Search items, e.g. elytra, totem, netherite..."));
		box.setTextColor(Theme.text());
		box.setResponder(s -> refilter());
		addRenderableWidget(box);
		setInitialFocus(box);
		refilter();
	}

	private void refilter() {
		String q = box == null ? "" : box.getValue().trim().toLowerCase(Locale.ROOT);
		String[] tokens = q.isEmpty() ? new String[0] : q.split("\\s+");
		List<Entry> out = new ArrayList<>();
		for (Entry e : all()) {
			boolean ok = true;
			for (String t : tokens) {
				if (!e.haystack().contains(t)) {
					ok = false;
					break;
				}
			}
			if (ok) out.add(e);
		}
		shown = out;
		scroll = 0;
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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		double mx = event.x(), my = event.y();
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] r = rects.get(i);
			if (r[4] == 1 && (my < listTop || my >= listBottom)) continue;
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				actions.get(i).run();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= sy * ROW * 2;
		return true;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		rects.clear();
		actions.clear();
		int px = (this.width - W) / 2, py = (this.height - H) / 2;
		int accent = Theme.accent();

		if (Theme.DIM_BACKGROUND.get()) g.fill(0, 0, this.width, this.height, 0x88000000);
		if (Theme.BORDER.get()) Draw.round(g, px - 1, py - 1, W + 2, H + 2, Theme.radius() + 2, Theme.line());
		Draw.round(g, px, py, W, H, Theme.radius() + 2, (Theme.panelSolid() & 0xFFFFFF) | 0xEE000000);
		Draw.text(g, font, "Choose an item", px + 16, py + 14, Theme.text(), true);
		String cnt = shown.size() + " items";
		Draw.text(g, font, cnt, px + W - 16 - font.width(cnt), py + 14, Theme.muted(), false);
		Draw.rect(g, px, py + 32, W, 1, Theme.line());

		Draw.round(g, px + 16, py + 42, W - 32, 22, 6, Theme.field());
		Draw.iconSearch(g, px + 24, py + 49, Theme.muted());
		box.setX(px + 38);
		box.setY(py + 47);
		box.setWidth(W - 62);

		listTop = py + 74;
		listBottom = py + H - 30;
		double maxScroll = Math.max(0, shown.size() * ROW - (listBottom - listTop));
		scroll = Math.max(0, Math.min(maxScroll, scroll));

		g.enableScissor(px + 8, listTop, px + W - 8, listBottom);
		int first = (int) (scroll / ROW);
		int y = listTop - (int) (scroll % ROW);
		for (int i = first; i < shown.size() && y < listBottom; i++, y += ROW) {
			Entry e = shown.get(i);
			boolean on = e.id().equals(current);
			boolean hover = mx >= px + 16 && mx < px + W - 16 && my >= Math.max(y, listTop) && my < Math.min(y + ROW, listBottom) && my >= y;
			if (on) Draw.round(g, px + 14, y, W - 28, ROW - 2, 5, Draw.mix(Theme.panelSolid(), accent, 0.25f));
			else if (hover) Draw.round(g, px + 14, y, W - 28, ROW - 2, 5, 0x22FFFFFF);
			g.renderItem(e.stack(), px + 20, y + 1);
			Draw.text(g, font, e.name(), px + 42, y + 6, on ? Theme.text() : Theme.soft(), false);
			String id = e.id().startsWith("minecraft:") ? e.id().substring(10) : e.id();
			while (font.width(id) > 100 && id.length() > 4) id = id.substring(0, id.length() - 2);
			Draw.text(g, font, id, px + W - 22 - font.width(id), y + 6, Theme.muted(), false);
			final String pick = e.id();
			rects.add(new int[] {px + 14, y, W - 28, ROW - 2, 1});
			actions.add(() -> {
				onPick.accept(pick);
				onClose();
			});
		}
		g.disableScissor();
		if (shown.isEmpty()) Draw.text(g, font, "No items match.", px + 22, listTop + 6, Theme.muted(), false);

		Draw.rect(g, px, py + H - 28, W, 1, Theme.line());
		Draw.text(g, font, "Click an item to choose it", px + 16, py + H - 18, Theme.muted(), false);
		int bw = font.width("Cancel") + 20, bx = px + W - 16 - bw, by = py + H - 24;
		boolean hv = mx >= bx && mx < bx + bw && my >= by && my < by + 18;
		Draw.round(g, bx, by, bw, 18, 6, hv ? Theme.buttonHover() : Theme.button());
		Draw.text(g, font, "Cancel", bx + 10, by + 5, Theme.soft(), false);
		rects.add(new int[] {bx, by, bw, 18, 0});
		actions.add(this::onClose);

		super.render(g, mx, my, delta);
	}
}
