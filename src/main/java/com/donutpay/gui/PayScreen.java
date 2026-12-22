package com.donutpay.gui;

import com.donutpay.config.ConfigManager;
import com.donutpay.core.*;
import com.donutpay.setting.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The Donut Pay menu (opened with the backslash key). */
public class PayScreen extends Screen {
	private enum Section {
		PAYMENTS("Payments", "Reactions for money you receive.", Cfg.PAYMENTS),
		AUCTION("Auction", "Show an item with a countdown.", Cfg.AUCTION),
		SNIPER("Sniper", "Buy cheap auction listings.", Cfg.SNIPER),
		PROFIT("Profit", "Track money in and out.", Cfg.PROFIT),
		ANIMATIONS("Animations", "Arm speed, item size and look.", Cfg.ANIMATIONS),
		CONFIGURE("Configure", "Make the menu yours.", Theme.SETTINGS);

		final String label, sub;
		final List<Setting> settings;

		Section(String label, String sub, List<Setting> settings) {
			this.label = label;
			this.sub = sub;
			this.settings = settings;
		}
	}

	private static Section last = Section.PAYMENTS;

	private static final int W = 500, H = 330;

	private Section section = last;
	private double scroll, contentHeight;
	private int viewTop, viewBottom, px, py;

	private final List<Hit> hits = new ArrayList<>();
	private Hit dragging;
	private int clipTop = Integer.MIN_VALUE, clipBottom = Integer.MAX_VALUE;

	private static final class Hit {
		int x, y, w, h, clipTop, clipBottom;
		DoubleConsumer action;
		boolean drag;
	}

	public PayScreen() {
		super(Component.literal("Donut Pay"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

	@Override
	public void removed() {
		ConfigManager.save();
	}

	// ------------------------------------------------------------------ hit registry

	private void hit(int x, int y, int w, int h, DoubleConsumer action, boolean drag) {
		Hit hit = new Hit();
		hit.x = x;
		hit.y = y;
		hit.w = w;
		hit.h = h;
		hit.clipTop = clipTop;
		hit.clipBottom = clipBottom;
		hit.action = action;
		hit.drag = drag;
		hits.add(hit);
	}

	private void click(int x, int y, int w, int h, Runnable r) {
		hit(x, y, w, h, mx -> r.run(), false);
	}

	private boolean over(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
	}

	private void button(GuiGraphics g, int x, int y, int w, String label, boolean primary, int mx, int my, Runnable r) {
		boolean hover = over(mx, my, x, y, w, 20);
		int base = primary ? Theme.accent() : Theme.button();
		Draw.round(g, x, y, w, 20, 6, hover ? (primary ? Draw.mix(base, 0xFFFFFF, 0.14f) : Theme.buttonHover()) : base);
		Draw.text(g, font, label, x + (w - font.width(label)) / 2, y + 6, primary ? 0xFFFFFFFF : Theme.soft(), false);
		click(x, y, w, 20, r);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		double mx = event.x(), my = event.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h && my >= h.clipTop && my < h.clipBottom) {
				h.action.accept(mx);
				if (h.drag) dragging = h;
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragging.action.accept(event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			ConfigManager.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		scroll -= scrollY * 18;
		return true;
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		hits.clear();
		clipTop = Integer.MIN_VALUE;
		clipBottom = Integer.MAX_VALUE;
		px = (this.width - W) / 2;
		py = (this.height - H) / 2;
		int r = Theme.radius();

		if (Theme.DIM_BACKGROUND.get()) g.fill(0, 0, this.width, this.height, 0x88000000);
		if (Theme.BORDER.get()) Draw.round(g, px - 1, py - 1, W + 2, H + 2, r + 2, Theme.line());
		Draw.round(g, px, py, W, H, r + 2, Theme.panel());

		topBar(g);
		sidebar(g, mouseX, mouseY);
		content(g, mouseX, mouseY);

		Draw.rect(g, px, py + H - 28, W, 1, Theme.line());
		Draw.round(g, px + 16, py + H - 16, 5, 5, 2, Theme.accent());
		Draw.text(g, font, "Changes save automatically", px + 27, py + H - 18, Theme.soft(), false);
		String esc = "ESC  Close";
		Draw.text(g, font, esc, px + W - 16 - font.width(esc), py + H - 18, Theme.muted(), false);

		super.render(g, mouseX, mouseY, delta);
	}

	private void topBar(GuiGraphics g) {
		Draw.round(g, px + 14, py + 9, 20, 20, 10, Theme.accent());
		Draw.round(g, px + 21, py + 16, 6, 6, 3, Theme.panelSolid());
		Draw.text(g, font, "DONUT PAY", px + 40, py + 14, Theme.text(), true);

		String v = Money.signed(Stats.net());
		String label = "Profit  ";
		int w = font.width(label) + Draw.width(font, v, true) + 18;
		int x = px + W - 16 - w;
		Draw.round(g, x, py + 8, w, 22, 6, Theme.card());
		Draw.text(g, font, label, x + 9, py + 15, Theme.muted(), false);
		Draw.text(g, font, v, x + 9 + font.width(label), py + 15, Cfg.profitColor(Stats.net()), true);
		Draw.rect(g, px, py + 36, W, 1, Theme.line());
	}

	private void sidebar(GuiGraphics g, int mx, int my) {
		Draw.rect(g, px + 112, py + 37, 1, H - 37 - 28, Theme.line());
		int accent = Theme.accent();
		Draw.text(g, font, "MENU", px + 16, py + 50, Theme.muted(), false);
		Section[] all = Section.values();
		for (int i = 0; i < all.length; i++) {
			Section s = all[i];
			int x = px + 10, y = py + 66 + i * 26, w = 94, h = 22;
			boolean active = s == section;
			boolean hover = over(mx, my, x, y, w, h);
			if (active) {
				Draw.round(g, x, y, w, h, 6, Draw.mix(Theme.panelSolid(), accent, 0.22f));
				Draw.round(g, x + 1, y + 5, 2, 12, 1, accent);
			} else if (hover) {
				Draw.round(g, x, y, w, h, 6, 0x18FFFFFF);
			}
			Draw.text(g, font, s.label, x + 12, y + 7, active ? Theme.text() : Theme.soft(), false);
			click(x, y, w, h, () -> {
				section = s;
				last = s;
				scroll = 0;
			});
		}
		int by = py + H - 66;
		Draw.text(g, font, "Fabric 1.21.11", px + 16, by, Theme.muted(), false);
		Draw.text(g, font, "Client-side only", px + 16, by + 13, Theme.text(), false);
		Draw.text(g, font, "Press \\ to open", px + 16, by + 26, Theme.muted(), false);
	}

	private void content(GuiGraphics g, int mx, int my) {
		int cx = px + 126, cw = W - 126 - 14;
		viewTop = py + 74;
		viewBottom = py + H - 32;

		Draw.text(g, font, section.label, cx, py + 47, Theme.text(), true);
		Draw.text(g, font, section.sub, cx, py + 59, Theme.muted(), false);

		double maxScroll = Math.max(0, contentHeight - (viewBottom - viewTop));
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		g.enableScissor(cx - 4, viewTop, cx + cw + 4, viewBottom);
		clipTop = viewTop;
		clipBottom = viewBottom;
		int y = viewTop - (int) scroll;
		int startY = y;

		if (section == Section.AUCTION) y += auctionTop(g, cx, y, cw, mx, my);
		if (section == Section.SNIPER) y += sniperTop(g, cx, y, cw);
		y += settingsList(g, section.settings, cx, y, cw, mx, my);
		if (section == Section.AUCTION) y += bidList(g, cx, y, cw, mx, my);
		if (section == Section.SNIPER) y += watchList(g, cx, y, cw, mx, my);
		contentHeight = y - startY + 6;

		g.disableScissor();
		clipTop = Integer.MIN_VALUE;
		clipBottom = Integer.MAX_VALUE;
	}

	// ------------------------------------------------------------------ auction page

	private int auctionTop(GuiGraphics g, int x, int y, int w, int mx, int my) {
		int h = 52;
		Draw.round(g, x, y, w, h, 8, Theme.card());
		Draw.round(g, x + 8, y + 8, 36, 36, 7, Theme.field());
		ItemStack stack = ItemIds.stack(Auction.itemId);
		if (!stack.isEmpty()) g.renderItem(stack, x + 18, y + 18);
		else Draw.text(g, font, "?", x + 24, y + 22, Theme.muted(), false);

		Draw.text(g, font, stack.isEmpty() ? "No item chosen" : stack.getHoverName().getString(), x + 54, y + 10, Theme.text(), true);
		String status = Auction.running ? "Running - " + Money.clock(Auction.remainingMs()) + " left" : "Not running";
		Draw.text(g, font, status, x + 54, y + 23, Auction.running ? 0xFF6BE675 : Theme.muted(), false);
		Draw.text(g, font, "Minimum " + Money.format(Auction.minPrice()), x + 54, y + 35, Theme.soft(), false);

		button(g, x + w - 94, y + 6, 86, "Choose item", false, mx, my, () -> this.minecraft.setScreen(
			new ItemPickerScreen(this, Auction.itemId, id -> {
				Auction.itemId = id;
				ConfigManager.save();
			})));
		if (Auction.running) {
			button(g, x + w - 94, y + 28, 86, "Stop auction", false, mx, my, () -> {
				Auction.stop();
				ConfigManager.save();
			});
		} else {
			button(g, x + w - 94, y + 28, 86, "Start auction", true, mx, my, () -> {
				Auction.start();
				ConfigManager.save();
			});
		}
		return h + 10;
	}

	private int bidList(GuiGraphics g, int x, int y, int w, int mx, int my) {
		int used = 8;
		String head = "PAYMENTS (" + Auction.bids.size() + ")";
		Draw.text(g, font, head, x + 2, y + used + 2, Theme.accent(), false);
		Draw.rect(g, x + 2 + font.width(head) + 8, y + used + 6, w - font.width(head) - 12, 1, Theme.line());
		used += 16;

		if (Auction.bids.isEmpty()) {
			Draw.text(g, font, "No payments yet. Add them by hand, or turn on auto-record.", x + 6, y + used + 2, Theme.muted(), false);
			used += 18;
		}
		Auction.Bid top = Auction.top();
		for (int i = 0; i < Auction.bids.size(); i++) {
			Auction.Bid b = Auction.bids.get(i);
			int ry = y + used;
			boolean isTop = b == top;
			Draw.round(g, x, ry, w, 20, 6, isTop ? Draw.mix(Theme.cardSolid(), 0x6BE675, 0.18f) : Theme.card());
			Draw.text(g, font, b.name(), x + 8, ry + 6, Theme.text(), false);
			String amt = Money.format(b.amount());
			Draw.text(g, font, amt, x + w - 34 - font.width(amt), ry + 6, isTop ? 0xFF6BE675 : Theme.soft(), isTop);
			boolean hv = over(mx, my, x + w - 24, ry + 2, 18, 16);
			Draw.round(g, x + w - 24, ry + 2, 18, 16, 5, hv ? 0xFFB84040 : Theme.button());
			Draw.text(g, font, "x", x + w - 18, ry + 6, 0xFFFFFFFF, false);
			final int idx = i;
			click(x + w - 24, ry + 2, 18, 16, () -> {
				Auction.bids.remove(idx);
				ConfigManager.save();
			});
			used += 24;
		}
		used += 4;
		button(g, x, y + used, 96, "Add payment", true, mx, my, () -> this.minecraft.setScreen(new FormScreen(this, "Add payment",
			new String[] {"Player name", "Amount (like 250k, 1.5m, 2b)"}, new String[] {"", ""}, 40, v -> {
				long amt = Money.parse(v[1]);
				if (v[0].isEmpty()) return "Enter a player name.";
				if (amt <= 0) return "Enter an amount like 250k, 1.5m or 2b.";
				Auction.addBid(v[0], amt);
				ConfigManager.save();
				return null;
			})));
		button(g, x + 104, y + used, 90, "Clear all", false, mx, my, () -> {
			Auction.bids.clear();
			ConfigManager.save();
		});
		return used + 28;
	}

	// ------------------------------------------------------------------ sniper page

	private int sniperTop(GuiGraphics g, int x, int y, int w) {
		int h = 50;
		Draw.round(g, x, y, w, h, 8, Draw.mix(Theme.cardSolid(), 0xFFB020, 0.16f));
		Draw.text(g, font, "Use at your own risk", x + 10, y + 8, 0xFFFFC857, true);
		Draw.text(g, font, "This sends /ah and clicks for you. Most servers treat that", x + 10, y + 21, Theme.soft(), false);
		Draw.text(g, font, "as automation. Press ] to switch it on or off.", x + 10, y + 32, Theme.soft(), false);
		return h + 10;
	}

	private int watchList(GuiGraphics g, int x, int y, int w, int mx, int my) {
		int used = 8;
		String head = "WATCHED ITEMS (" + Sniper.WATCH.size() + ")";
		Draw.text(g, font, head, x + 2, y + used + 2, Theme.accent(), false);
		Draw.rect(g, x + 2 + font.width(head) + 8, y + used + 6, w - font.width(head) - 12, 1, Theme.line());
		used += 16;

		if (Sniper.WATCH.isEmpty()) {
			Draw.text(g, font, "Nothing watched yet. Add the items you want to snipe.", x + 6, y + used + 2, Theme.muted(), false);
			used += 18;
		}
		for (int i = 0; i < Sniper.WATCH.size(); i++) {
			Sniper.Watch wt = Sniper.WATCH.get(i);
			int ry = y + used;
			Draw.round(g, x, ry, w, 28, 6, Theme.card());
			ItemStack st = ItemIds.stack(wt.id);
			if (!st.isEmpty()) g.renderItem(st, x + 6, ry + 6);
			Draw.text(g, font, ItemIds.name(wt.id), x + 28, ry + 4, Theme.text(), false);
			String info = "Max " + (wt.maxPrice > 0 ? Money.format(wt.maxPrice) : "default") + "  |  Value " + (wt.manualValue > 0 ? Money.format(wt.manualValue) + " each" : "auto");
			Draw.text(g, font, info, x + 28, ry + 15, Theme.muted(), false);
			final Sniper.Watch fw = wt;
			final int idx = i;
			button(g, x + w - 92, ry + 4, 40, "Edit", false, mx, my, () -> this.minecraft.setScreen(new FormScreen(this, ItemIds.name(fw.id),
				new String[] {"Max price per purchase (blank = default)", "Market value per item (blank = auto)"},
				new String[] {fw.maxPrice > 0 ? Money.format(fw.maxPrice).substring(1) : "", fw.manualValue > 0 ? Money.format(fw.manualValue).substring(1) : ""}, 20, v -> {
					long mp = v[0].isEmpty() ? 0 : Money.parse(v[0]);
					long mv = v[1].isEmpty() ? 0 : Money.parse(v[1]);
					if (mp < 0 || mv < 0) return "Use amounts like 250k, 1.5m or 2b.";
					fw.maxPrice = mp;
					fw.manualValue = mv;
					ConfigManager.save();
					return null;
				})));
			boolean hv = over(mx, my, x + w - 46, ry + 4, 38, 20);
			Draw.round(g, x + w - 46, ry + 4, 38, 20, 6, hv ? 0xFFB84040 : Theme.button());
			Draw.text(g, font, "Remove", x + w - 43, ry + 10, 0xFFFFFFFF, false);
			click(x + w - 46, ry + 4, 38, 20, () -> {
				Sniper.WATCH.remove(idx);
				ConfigManager.save();
			});
			used += 32;
		}
		used += 4;
		button(g, x, y + used, 96, "Add item", true, mx, my, () -> this.minecraft.setScreen(new ItemPickerScreen(this, "", id -> {
			for (Sniper.Watch e : Sniper.WATCH) if (e.id.equals(id)) return;
			Sniper.WATCH.add(new Sniper.Watch(id, 0, 0));
			ConfigManager.save();
		})));
		used += 30;

		String head2 = "RECENT ACTIVITY";
		Draw.text(g, font, head2, x + 2, y + used + 2, Theme.accent(), false);
		Draw.rect(g, x + 2 + font.width(head2) + 8, y + used + 6, w - font.width(head2) - 12, 1, Theme.line());
		used += 16;
		if (Sniper.LOG.isEmpty()) {
			Draw.text(g, font, "Nothing yet.", x + 6, y + used + 2, Theme.muted(), false);
			used += 14;
		}
		for (int i = Sniper.LOG.size() - 1; i >= 0; i--) {
			Draw.text(g, font, Sniper.LOG.get(i), x + 6, y + used + 2, Theme.soft(), false);
			used += 12;
		}
		return used + 6;
	}

	// ------------------------------------------------------------------ settings rows

	private int settingsList(GuiGraphics g, List<Setting> list, int x, int y, int w, int mx, int my) {
		int used = 0;
		String lastGroup = null;
		for (Setting s : list) {
			if (!s.isVisible()) continue;
			if (!s.group.equals(lastGroup)) {
				lastGroup = s.group;
				if (!s.group.isEmpty()) {
					used += used == 0 ? 0 : 6;
					String up = s.group.toUpperCase(Locale.ROOT);
					Draw.text(g, font, up, x + 2, y + used + 2, Theme.accent(), false);
					Draw.rect(g, x + 2 + font.width(up) + 8, y + used + 6, w - font.width(up) - 12, 1, Theme.line());
					used += 16;
				}
			}
			int ry = y + used;
			if (s instanceof BoolSetting b) used += boolRow(g, b, x, ry, w, mx, my);
			else if (s instanceof NumberSetting n) used += numberRow(g, n, x, ry, w);
			else if (s instanceof ModeSetting m) used += modeRow(g, m, x, ry, w, mx, my);
			else if (s instanceof ColorSetting c) used += colorRow(g, c, x, ry, w);
			else if (s instanceof TextSetting t) used += textRow(g, t, x, ry, w, mx, my);
			else if (s instanceof ActionSetting a) used += actionRow(g, a, x, ry, w, mx, my);
			else if (s instanceof InfoSetting i) used += infoRow(g, i, x, ry, w);
		}
		return used + 4;
	}

	private int boolRow(GuiGraphics g, BoolSetting b, int x, int y, int w, int mx, int my) {
		if (over(mx, my, x, y, w, 24)) Draw.round(g, x, y, w, 24, 6, 0x10FFFFFF);
		Draw.text(g, font, b.name, x + 6, y + 8, Theme.text(), false);
		Draw.toggle(g, x + w - 34, y + 5, b.get());
		click(x, y, w, 24, () -> {
			b.toggle();
			ConfigManager.save();
		});
		return 26;
	}

	private int numberRow(GuiGraphics g, NumberSetting n, int x, int y, int w) {
		Draw.text(g, font, n.name, x + 6, y + 3, Theme.text(), false);
		String v = n.display();
		Draw.text(g, font, v, x + w - 6 - font.width(v), y + 3, Theme.soft(), false);
		int tx = x + 6, tw = w - 12, ty = y + 18;
		Draw.round(g, tx, ty, tw, 4, 2, Theme.button());
		int fw = (int) (tw * n.ratio());
		if (fw > 0) Draw.round(g, tx, ty, Math.max(4, fw), 4, 2, Theme.accent());
		Draw.round(g, tx + fw - 4, ty - 2, 8, 8, 4, 0xFFFFFFFF);
		hit(tx - 4, y + 11, tw + 8, 18, mxv -> n.setFromRatio((mxv - tx) / tw), true);
		return 32;
	}

	private int modeRow(GuiGraphics g, ModeSetting m, int x, int y, int w, int mx, int my) {
		Draw.text(g, font, m.name, x + 6, y + 3, Theme.text(), false);
		int cx = x + 6;
		for (int i = 0; i < m.modes.length; i++) {
			String label = m.modes[i];
			int cw = font.width(label) + 14;
			boolean active = m.index() == i;
			boolean hover = over(mx, my, cx, y + 15, cw, 18);
			Draw.round(g, cx, y + 15, cw, 18, 6, active ? Theme.accent() : hover ? Theme.buttonHover() : Theme.button());
			Draw.text(g, font, label, cx + 7, y + 20, active ? 0xFFFFFFFF : Theme.soft(), false);
			final int idx = i;
			click(cx, y + 15, cw, 18, () -> {
				m.setIndex(idx);
				ConfigManager.save();
			});
			cx += cw + 5;
		}
		return 38;
	}

	private int textRow(GuiGraphics g, TextSetting t, int x, int y, int w, int mx, int my) {
		boolean isItem = t == Anim.REPLACE_ID;
		Draw.text(g, font, t.name, x + 6, y + 5, Theme.text(), false);
		String shown = isItem ? ItemIds.name(t.get()) : t.get();
		int max = w - 110 - font.width(t.name);
		if (isItem) {
			ItemStack st = ItemIds.stack(t.get());
			if (!st.isEmpty()) g.renderItem(st, x + 12 + font.width(t.name), y + 0);
			max -= 20;
		}
		String cut = shown;
		while (font.width(cut) > max && cut.length() > 3) cut = cut.substring(0, cut.length() - 2);
		if (!cut.equals(shown)) cut += "...";
		Draw.text(g, font, cut, x + 14 + font.width(t.name) + (isItem ? 18 : 0), y + 5, Theme.soft(), false);

		button(g, x + w - 62, y + 1, 56, isItem ? "Choose" : "Edit", false, mx, my, () -> {
			if (isItem) {
				this.minecraft.setScreen(new ItemPickerScreen(this, t.get(), id -> {
					t.set(id);
					ConfigManager.save();
				}));
			} else {
				this.minecraft.setScreen(new FormScreen(this, t.name, new String[] {""}, new String[] {t.get()}, t.maxLength, v -> {
					String err = validate(t, v[0]);
					if (err != null) return err;
					t.set(v[0]);
					ConfigManager.save();
					return null;
				}));
			}
		});
		return 28;
	}

	private static String validate(TextSetting t, String value) {
		if (t == Sniper.MAX_PRICE || t == Sniper.BUDGET) return Money.parse(value) >= 0 ? null : "Use an amount like 250k, 1.5m or 2b (0 = no limit).";
		if (t == Sniper.PRICE_RX) {
			try {
				if (Pattern.compile(value).matcher("").groupCount() < 1) return "Needs one group around the amount.";
			} catch (Exception e) {
				return "That is not a valid pattern.";
			}
			return null;
		}
		if (t == Cfg.MIN_PRICE) return Money.parse(value) >= 0 ? null : "Use an amount like 250k, 1.5m or 2b.";
		if (t == Cfg.RX_IN || t == Cfg.RX_OUT) {
			try {
				if (Pattern.compile(value).matcher("").groupCount() < 2) return "Needs two groups: (name) and (amount).";
			} catch (Exception e) {
				return "That is not a valid pattern.";
			}
		}
		return null;
	}

	private int actionRow(GuiGraphics g, ActionSetting a, int x, int y, int w, int mx, int my) {
		Draw.text(g, font, a.name, x + 6, y + 5, Theme.text(), false);
		button(g, x + w - 62, y + 1, 56, a.label, false, mx, my, () -> {
			a.action.run();
			ConfigManager.save();
		});
		return 24;
	}

	private int infoRow(GuiGraphics g, InfoSetting i, int x, int y, int w) {
		Draw.text(g, font, i.name, x + 6, y + 4, Theme.text(), false);
		String v = i.value.get();
		Draw.text(g, font, v, x + w - 6 - font.width(v), y + 4, i.color.getAsInt(), true);
		return 18;
	}

	private int colorRow(GuiGraphics g, ColorSetting c, int x, int y, int w) {
		Draw.text(g, font, c.name, x + 6, y + 3, Theme.text(), false);
		Draw.roundBorder(g, x + w - 34, y + 1, 28, 12, 4, 0xFF000000 | c.rgb(), 0x55FFFFFF);

		int tx = x + 6, tw = w - 12;
		boolean visible = y + 58 >= viewTop && y <= viewBottom;
		String[] labels = {"H", "S", "B"};
		for (int row = 0; row < 3; row++) {
			int ry = y + 18 + row * 14;
			final int which = row;
			if (!visible) continue;
			Draw.text(g, font, labels[row], tx, ry, Theme.muted(), false);
			int sx = tx + 12, sw = tw - 12;
			for (int p = 0; p < sw; p += 3) {
				float t = p / (float) sw;
				int col = switch (row) {
					case 0 -> java.awt.Color.HSBtoRGB(t, 0.85f, 0.95f);
					case 1 -> java.awt.Color.HSBtoRGB(c.h, t, Math.max(0.35f, c.b));
					default -> java.awt.Color.HSBtoRGB(c.h, c.s, t);
				};
				Draw.rect(g, sx + p, ry, Math.min(3, sw - p), 8, 0xFF000000 | (col & 0xFFFFFF));
			}
			float val = row == 0 ? c.h : row == 1 ? c.s : c.b;
			int kx = sx + (int) (val * (sw - 1));
			Draw.rect(g, kx - 2, ry - 2, 5, 12, 0xFF000000);
			Draw.rect(g, kx - 1, ry - 1, 3, 10, 0xFFFFFFFF);
			hit(sx - 3, ry - 3, sw + 6, 14, mxv -> {
				float t = (float) Math.max(0, Math.min(1, (mxv - sx) / (double) (sw - 1)));
				if (which == 0) c.h = t;
				else if (which == 1) c.s = t;
				else c.b = t;
			}, true);
		}
		return 64;
	}
}
