package com.donutpay.core;

import com.donutpay.hud.Hud;
import com.donutpay.setting.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.component.DataComponents;

/**
 * Auction house sniper. On a random 10-30 second timer it opens the auction house with a command, reads
 * the listings like you would, works out each watched item's market value from what is listed, and
 * (in Auto-buy mode) clicks the listing and the confirm button when the price is low enough.
 *
 * It acts through the normal game UI (a chat command and inventory clicks), but it is automation:
 * check the server rules before using it. Hard limits: price per purchase and a session budget.
 */
public final class Sniper {
	public static final class Watch {
		public String id;
		public long maxPrice, manualValue;

		public Watch(String id, long maxPrice, long manualValue) {
			this.id = id;
			this.maxPrice = maxPrice;
			this.manualValue = manualValue;
		}
	}

	private record Listing(int slot, String id, int count, long price, double unit) {}

	private enum State { IDLE, WAIT_OPEN, SETTLE, WAIT_CONFIRM, CLOSING, RELIST_FIND, RELIST_SEND, RELIST_CONFIRM, RELIST_DONE }

	private static final class Relist {
		String id;
		int count, invBefore, prevSlot, hotbar;
		long cost, price;
		double ref;
	}

	public static final List<Watch> WATCH = new ArrayList<>();
	public static final List<String> LOG = new ArrayList<>();

	// ---- settings ----
	public static final BoolSetting ENABLED = Cfg.reg(Cfg.SNIPER, new BoolSetting("Sniper enabled", false).group("Sniper"));
	public static final ModeSetting MODE = Cfg.reg(Cfg.SNIPER, new ModeSetting("When a deal is found", "Auto-buy", "Auto-buy", "Alert only").group("Sniper"));

	public static final NumberSetting MIN_INT = Cfg.reg(Cfg.SNIPER, new NumberSetting("Check every (at least)", 10, 120, 1, 10, " s").group("Timing"));
	public static final NumberSetting MAX_INT = Cfg.reg(Cfg.SNIPER, new NumberSetting("Check every (at most)", 10, 120, 1, 30, " s").group("Timing"));
	public static final NumberSetting DELAY = Cfg.reg(Cfg.SNIPER, new NumberSetting("Click delay", 4, 20, 1, 8, " ticks").group("Timing"));

	public static final NumberSetting PERCENT = Cfg.reg(Cfg.SNIPER, new NumberSetting("Buy at or below", 10, 99, 1, 70, "% of market value").group("Deal"));
	public static final ModeSetting VALUE_MODE = Cfg.reg(Cfg.SNIPER, new ModeSetting("Market value is the", "Median", "Median", "Average").group("Deal"));
	public static final NumberSetting MIN_LISTINGS = Cfg.reg(Cfg.SNIPER, new NumberSetting("Listings needed to judge value", 2, 20, 1, 4, "").group("Deal"));
	public static final BoolSetting SKIP_SPECIAL = Cfg.reg(Cfg.SNIPER, new BoolSetting("Ignore enchanted / renamed items", true).group("Deal"));
	public static final NumberSetting PAGES = Cfg.reg(Cfg.SNIPER, new NumberSetting("Pages to scan", 1, 5, 1, 1, "").group("Deal"));

	public static final TextSetting MAX_PRICE = Cfg.reg(Cfg.SNIPER, new TextSetting("Max price per purchase", "1m", 20).group("Spending limits"));
	public static final TextSetting BUDGET = Cfg.reg(Cfg.SNIPER, new TextSetting("Session budget (stops when reached)", "5m", 20).group("Spending limits"));

	public static final TextSetting OPEN_CMD = Cfg.reg(Cfg.SNIPER, new TextSetting("Auction command", "ah", 60).group("Server"));
	public static final TextSetting SEARCH_CMD = Cfg.reg(Cfg.SNIPER, new TextSetting("Search command", "ah {item}", 80).group("Server"));
	public static final BoolSetting SEARCH_EACH = Cfg.reg(Cfg.SNIPER, new BoolSetting("Search for each watched item in turn", true).group("Server"));
	public static final TextSetting PRICE_RX = Cfg.reg(Cfg.SNIPER, new TextSetting("Price pattern",
		"\\$\\s?([0-9][0-9,]*(?:\\.[0-9]+)?\\s?[kKmMbBtT]?)", 200).group("Server"));
	public static final TextSetting CONFIRM_WORDS = Cfg.reg(Cfg.SNIPER, new TextSetting("Confirm button name contains", "confirm", 40).group("Server"));
	public static final TextSetting NEXT_WORDS = Cfg.reg(Cfg.SNIPER, new TextSetting("Next page button name contains", "next", 40).group("Server"));

	public static final BoolSetting CONFIRM_SCREEN = Cfg.reg(Cfg.SNIPER, new BoolSetting("Server shows a confirm screen when buying", true).group("Server"));

	// ---- relisting ----
	public static final BoolSetting RELIST = Cfg.reg(Cfg.SNIPER, new BoolSetting("List bought items on the auction", false).group("Relist"));
	public static final ModeSetting LIST_MODE = Cfg.reg(Cfg.SNIPER, new ModeSetting("List price", "Undercut", "Market value", "Undercut").group("Relist")
		.when(() -> RELIST.get()));
	public static final NumberSetting UNDERCUT = Cfg.reg(Cfg.SNIPER, new NumberSetting("Undercut market by", 1, 50, 1, 5, "%").group("Relist")
		.when(() -> RELIST.get() && LIST_MODE.is("Undercut")));
	public static final NumberSetting MIN_PROFIT = Cfg.reg(Cfg.SNIPER, new NumberSetting("Never undercut below this profit", 0, 100, 1, 10, "%").group("Relist")
		.when(() -> RELIST.get() && LIST_MODE.is("Undercut")));
	public static final NumberSetting FEE = Cfg.reg(Cfg.SNIPER, new NumberSetting("Auction fee / tax", 0, 30, 1, 0, "%").group("Relist")
		.when(() -> RELIST.get()));
	public static final TextSetting SELL_CMD = Cfg.reg(Cfg.SNIPER, new TextSetting("Sell command", "ah sell {price}", 80).group("Relist")
		.when(() -> RELIST.get()));
	public static final ModeSetting PRICE_FMT = Cfg.reg(Cfg.SNIPER, new ModeSetting("Price in the command", "Full number", "Full number", "Short (1.5m)").group("Relist")
		.when(() -> RELIST.get()));
	public static final NumberSetting HOTBAR = Cfg.reg(Cfg.SNIPER, new NumberSetting("Hotbar slot used for listing", 1, 9, 1, 9, "").group("Relist")
		.when(() -> RELIST.get()));

	static {
		Cfg.reg(Cfg.SNIPER, new InfoSetting("Status", () -> Sniper.status, () -> 0xFFFFFFFF).group("Session"));
		Cfg.reg(Cfg.SNIPER, new InfoSetting("Spent", () -> Money.format(Sniper.spent), () -> 0xFFFF7A7A).group("Session"));
		Cfg.reg(Cfg.SNIPER, new InfoSetting("Purchases", () -> Integer.toString(Sniper.bought), () -> 0xFFFFFFFF).group("Session"));
		Cfg.reg(Cfg.SNIPER, new ActionSetting("Check the auction house now", "Check", () -> Sniper.nextAt = 0).group("Session"));
		Cfg.reg(Cfg.SNIPER, new ActionSetting("Reset spent / purchases", "Reset", () -> {
			Sniper.spent = 0;
			Sniper.bought = 0;
		}).group("Session"));
	}

	// ---- runtime ----
	public static String status = "Off";
	public static long spent;
	public static int bought;

	private static final Random R = new Random();
	private static State state = State.IDLE;
	private static int wait, pageNo, rotate, confirmDelay;
	private static long nextAt;
	private static final List<Listing> pool = new ArrayList<>();
	private static Listing pending;
	private static Relist job;
	private static int invBeforeBuy, heldWait;
	private static double pendingRef;
	private static String rxSrc;
	private static Pattern rx;

	private Sniper() {}

	public static void init() {}

	// ------------------------------------------------------------------ control

	public static void setEnabled(boolean on) {
		ENABLED.set(on);
		Minecraft mc = Minecraft.getInstance();
		if (on) {
			state = State.IDLE;
			pool.clear();
			pageNo = 0;
			nextAt = System.currentTimeMillis() + 2500;
			log("Sniper on");
		} else {
			if (state != State.IDLE && mc.player != null && mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
			state = State.IDLE;
			pool.clear();
			job = null;
			status = "Off";
			log("Sniper off");
		}
	}

	public static void toggle() {
		setEnabled(!ENABLED.get());
	}

	public static void log(String s) {
		LOG.add(s);
		while (LOG.size() > 6) LOG.remove(0);
	}

	private static void schedule() {
		int lo = MIN_INT.getInt(), hi = Math.max(lo, MAX_INT.getInt());
		nextAt = System.currentTimeMillis() + (lo + R.nextInt(hi - lo + 1)) * 1000L;
	}

	private static void finish(Minecraft mc, boolean close) {
		if (close && mc.player != null && mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
		pool.clear();
		pending = null;
		job = null;
		pageNo = 0;
		state = State.IDLE;
		schedule();
	}

	// ------------------------------------------------------------------ tick

	public static void tick(Minecraft mc) {
		if (!ENABLED.get()) return;
		if (mc.player == null || mc.level == null || mc.gameMode == null) {
			state = State.IDLE;
			status = "Waiting for a world";
			return;
		}
		if (state == State.IDLE && budgetLeft() == 0) {
			setEnabled(false);
			log("Budget reached - stopped");
			return;
		}
		try {
			switch (state) {
				case IDLE -> idle(mc);
				case WAIT_OPEN -> waitOpen(mc);
				case SETTLE -> {
					status = "Reading listings";
					if (--wait <= 0) scan(mc);
				}
				case WAIT_CONFIRM -> waitConfirm(mc);
				case CLOSING -> {
					if (--wait <= 0) {
						if (job != null) startRelist(mc);
						else finish(mc, true);
					}
				}
				case RELIST_FIND -> relistFind(mc);
				case RELIST_SEND -> relistSend(mc);
				case RELIST_CONFIRM -> relistConfirm(mc);
				case RELIST_DONE -> {
					if (--wait <= 0) {
						if (job != null && job.prevSlot >= 0) mc.player.getInventory().setSelectedSlot(job.prevSlot);
						finish(mc, true);
					}
				}
			}
		} catch (Exception e) {
			System.err.println("[DonutPay] sniper error: " + e);
			log("Error: " + e.getClass().getSimpleName());
			finish(mc, true);
		}
	}

	private static void idle(Minecraft mc) {
		long left = nextAt - System.currentTimeMillis();
		if (left > 0) {
			status = "Next check in " + (left + 999) / 1000 + "s";
			return;
		}
		if (mc.screen != null || mc.player.isDeadOrDying()) {
			status = "Waiting (a screen is open)";
			return;
		}
		String cmd = OPEN_CMD.get().trim();
		if (SEARCH_EACH.get() && !WATCH.isEmpty()) {
			Watch w = WATCH.get(rotate++ % WATCH.size());
			cmd = SEARCH_CMD.get().replace("{item}", ItemIds.name(w.id)).trim();
		}
		if (cmd.startsWith("/")) cmd = cmd.substring(1);
		if (cmd.isEmpty()) return;
		pool.clear();
		pageNo = 0;
		mc.player.connection.sendCommand(cmd);
		state = State.WAIT_OPEN;
		wait = 100;
		status = "Opening auction house";
	}

	private static AbstractContainerScreen<?> container(Minecraft mc) {
		if (mc.screen instanceof AbstractContainerScreen<?> s && !(mc.screen instanceof InventoryScreen)) return s;
		return null;
	}

	private static int topSlots(AbstractContainerMenu menu) {
		return Math.max(0, menu.slots.size() - 36);
	}

	private static void waitOpen(Minecraft mc) {
		AbstractContainerScreen<?> s = container(mc);
		if (s != null) {
			AbstractContainerMenu menu = s.getMenu();
			int filled = 0;
			for (int i = 0; i < topSlots(menu); i++) if (!menu.slots.get(i).getItem().isEmpty()) filled++;
			if (filled > 0) {
				state = State.SETTLE;
				wait = DELAY.getInt() + R.nextInt(4);
				return;
			}
		}
		if (--wait <= 0) {
			log("Auction house did not open");
			finish(mc, true);
		}
	}

	// ------------------------------------------------------------------ reading listings

	private static Pattern priceRx() {
		if (rx == null || !PRICE_RX.get().equals(rxSrc)) {
			rxSrc = PRICE_RX.get();
			try {
				rx = Pattern.compile(rxSrc);
			} catch (Exception e) {
				rx = Pattern.compile("\\$\\s?([0-9][0-9,]*(?:\\.[0-9]+)?\\s?[kKmMbBtT]?)");
			}
		}
		return rx;
	}

	private static long priceOf(Minecraft mc, ItemStack st) {
		List<Component> lines = st.getTooltipLines(Item.TooltipContext.EMPTY, mc.player, TooltipFlag.NORMAL);
		for (int i = 1; i < lines.size(); i++) {
			String t = ChatFormatting.stripFormatting(lines.get(i).getString());
			if (t == null) continue;
			Matcher m = priceRx().matcher(t);
			if (m.find() && m.groupCount() >= 1) {
				long v = Money.parse(m.group(1));
				if (v > 0) return v;
			}
		}
		return -1;
	}

	private static String idOf(ItemStack st) {
		return BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
	}

	private static Watch watchFor(String id) {
		for (Watch w : WATCH) if (w.id.equals(id)) return w;
		return null;
	}

	private static boolean nameHas(ItemStack st, String words) {
		String n = st.getHoverName().getString().toLowerCase(Locale.ROOT);
		for (String w : words.toLowerCase(Locale.ROOT).split(",")) {
			w = w.trim();
			if (!w.isEmpty() && n.contains(w)) return true;
		}
		return false;
	}

	private static void click(Minecraft mc, AbstractContainerMenu menu, int slot) {
		mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.PICKUP, mc.player);
	}

	private static long parse(TextSetting t) {
		long v = Money.parse(t.get());
		return v < 0 ? 0 : v;
	}

	private static long budgetLeft() {
		long b = parse(BUDGET);
		return b <= 0 ? Long.MAX_VALUE : Math.max(0, b - spent);
	}

	private static void scan(Minecraft mc) {
		AbstractContainerScreen<?> s = container(mc);
		if (s == null) {
			log("Auction screen closed early");
			finish(mc, false);
			return;
		}
		AbstractContainerMenu menu = s.getMenu();
		List<Listing> page = new ArrayList<>();
		int nextSlot = -1;
		for (int i = 0; i < topSlots(menu); i++) {
			ItemStack st = menu.slots.get(i).getItem();
			if (st.isEmpty()) continue;
			long price = priceOf(mc, st);
			if (price <= 0) {
				if (nextSlot < 0 && nameHas(st, NEXT_WORDS.get())) nextSlot = i;
				continue;
			}
			if (SKIP_SPECIAL.get() && (st.isEnchanted() || st.has(DataComponents.CUSTOM_NAME))) continue;
			Listing l = new Listing(i, idOf(st), st.getCount(), price, price / (double) Math.max(1, st.getCount()));
			page.add(l);
			pool.add(l);
		}

		Listing best = null;
		double bestRef = 0, bestScore = 9;
		for (Listing l : page) {
			Watch w = watchFor(l.id());
			if (w == null) continue;
			double ref = w.manualValue;
			if (ref <= 0) {
				List<Double> units = new ArrayList<>();
				for (Listing p : pool) if (p.id().equals(l.id())) units.add(p.unit());
				if (units.size() < MIN_LISTINGS.getInt()) continue;
				ref = VALUE_MODE.is("Average") ? units.stream().mapToDouble(d -> d).average().orElse(0) : median(units);
			}
			if (ref <= 0 || l.unit() > ref * PERCENT.get() / 100.0) continue;
			long cap = w.maxPrice > 0 ? w.maxPrice : parse(MAX_PRICE);
			if (cap > 0 && l.price() > cap) continue;
			if (l.price() > budgetLeft()) continue;
			double score = l.unit() / ref;
			if (score < bestScore) {
				bestScore = score;
				best = l;
				bestRef = ref;
			}
		}

		if (best != null) {
			String what = ItemIds.name(best.id()) + " x" + best.count() + " for " + Money.format(best.price()) + " (" + Math.round(bestScore * 100) + "% of " + Money.format((long) bestRef) + " each)";
			if (MODE.is("Alert only")) {
				log("Deal: " + what);
				if (Cfg.SOUNDS.get()) Hud.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f);
				state = State.CLOSING;
				wait = 40;
				return;
			}
			// re-check the slot right before clicking so we never buy the wrong thing
			ItemStack now = menu.slots.get(best.slot()).getItem();
			if (now.isEmpty() || !idOf(now).equals(best.id()) || priceOf(mc, now) != best.price()) {
				log("Listing changed - skipped");
				finish(mc, true);
				return;
			}
			invBeforeBuy = countOf(mc, best.id());
			click(mc, menu, best.slot());
			pending = best;
			pendingRef = bestRef;
			log("Buying: " + what);
			if (!CONFIRM_SCREEN.get()) {
				countPurchase();
				state = State.CLOSING;
				wait = 12 + R.nextInt(6);
				return;
			}
			state = State.WAIT_CONFIRM;
			wait = 80;
			confirmDelay = DELAY.getInt() + R.nextInt(4);
			status = "Confirming purchase";
			return;
		}

		if (pageNo + 1 < PAGES.getInt() && nextSlot >= 0) {
			pageNo++;
			click(mc, menu, nextSlot);
			state = State.SETTLE;
			wait = DELAY.getInt() + 8 + R.nextInt(4);
			return;
		}
		status = "No deals found";
		state = State.CLOSING;
		wait = 6 + R.nextInt(5);
	}

	private static double median(List<Double> v) {
		List<Double> s = new ArrayList<>(v);
		Collections.sort(s);
		int n = s.size();
		return n == 0 ? 0 : n % 2 == 1 ? s.get(n / 2) : (s.get(n / 2 - 1) + s.get(n / 2)) / 2.0;
	}

	private static void waitConfirm(Minecraft mc) {
		AbstractContainerScreen<?> s = container(mc);
		if (s != null) {
			AbstractContainerMenu menu = s.getMenu();
			for (int i = 0; i < topSlots(menu); i++) {
				ItemStack st = menu.slots.get(i).getItem();
				if (st.isEmpty() || !nameHas(st, CONFIRM_WORDS.get())) continue;
				if (nameHas(st, "cancel,deny,decline")) continue;
				if (--confirmDelay > 0) return;
				click(mc, menu, i);
				countPurchase();
				state = State.CLOSING;
				wait = 12 + R.nextInt(6);
				return;
			}
		}
		if (--wait <= 0) {
			log("No confirm screen - counted as spent to be safe");
			countPurchase();
			state = State.CLOSING;
			wait = 6;
		}
	}

	private static void countPurchase() {
		spent += pending.price();
		bought++;
		log("Bought: " + ItemIds.name(pending.id()) + " x" + pending.count() + " for " + Money.format(pending.price()));
		if (Cfg.SOUNDS.get()) Hud.sound(SoundEvents.PLAYER_LEVELUP, 1.2f);
		if (RELIST.get()) {
			Relist r = new Relist();
			r.id = pending.id();
			r.count = pending.count();
			r.cost = pending.price();
			r.ref = pendingRef;
			r.invBefore = invBeforeBuy;
			job = r;
		}
	}

	// ------------------------------------------------------------------ relisting

	private static int countOf(Minecraft mc, String id) {
		int n = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack st = inv.getItem(i);
			if (!st.isEmpty() && idOf(st).equals(id)) n += st.getCount();
		}
		return n;
	}

	/** Chooses the listing price: market value, or an undercut that still keeps the minimum profit. */
	private static long listPrice(Relist r) {
		double market = r.ref * r.count;
		double fee = FEE.get() / 100.0;
		double price = market;
		if (LIST_MODE.is("Undercut")) {
			double undercut = market * (1 - UNDERCUT.get() / 100.0);
			double floor = r.cost * (1 + MIN_PROFIT.get() / 100.0) / (1 - fee);
			price = Math.min(market, Math.max(undercut, floor));
		}
		return Math.round(price);
	}

	private static String priceText(long price) {
		if (PRICE_FMT.is("Short (1.5m)")) {
			long[] unit = {1_000_000_000L, 1_000_000L, 1_000L};
			String[] suf = {"b", "m", "k"};
			for (int i = 0; i < unit.length; i++) {
				if (price >= unit[i] && price % (unit[i] / 100) == 0) {
					String v = String.format(Locale.ROOT, "%.2f", price / (double) unit[i]).replaceAll("0+$", "").replaceAll("\\.$", "");
					return v + suf[i];
				}
			}
		}
		return Long.toString(price);
	}

	private static void startRelist(Minecraft mc) {
		if (mc.player != null && mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
		state = State.RELIST_FIND;
		wait = 200;
		status = "Waiting for the item";
	}

	private static void relistFind(Minecraft mc) {
		if (mc.screen instanceof AbstractContainerScreen<?>) mc.player.closeContainer();
		var inv = mc.player.getInventory();
		int found = -1;
		if (countOf(mc, job.id) >= job.invBefore + job.count) {
			for (int i = 0; i < 36; i++) {
				ItemStack st = inv.getItem(i);
				if (!st.isEmpty() && idOf(st).equals(job.id) && st.getCount() == job.count) {
					found = i;
					break;
				}
			}
		}
		if (found < 0) {
			if (--wait <= 0) {
				log(countOf(mc, job.id) >= job.invBefore + job.count
					? "Stack merged with other items - list it yourself"
					: "Bought item never arrived - not listing");
				finish(mc, false);
			}
			return;
		}

		job.price = listPrice(job);
		if (job.price * (1 - FEE.get() / 100.0) <= job.cost) {
			log("Would not profit - not listing " + ItemIds.name(job.id));
			finish(mc, false);
			return;
		}

		job.hotbar = HOTBAR.getInt() - 1;
		if (found < 9) {
			job.hotbar = found;
		} else {
			mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, found, job.hotbar, ClickType.SWAP, mc.player);
		}
		job.prevSlot = inv.getSelectedSlot();
		inv.setSelectedSlot(job.hotbar);
		state = State.RELIST_SEND;
		wait = DELAY.getInt() + 6 + R.nextInt(4);
		status = "Listing " + ItemIds.name(job.id);
	}

	private static void relistSend(Minecraft mc) {
		if (--wait > 0) return;
		ItemStack held = mc.player.getMainHandItem();
		if (held.isEmpty() || !idOf(held).equals(job.id) || held.getCount() != job.count) {
			log("Item not in hand - not listing");
			if (job.prevSlot >= 0) mc.player.getInventory().setSelectedSlot(job.prevSlot);
			finish(mc, false);
			return;
		}
		String cmd = SELL_CMD.get().replace("{price}", priceText(job.price)).trim();
		if (cmd.startsWith("/")) cmd = cmd.substring(1);
		mc.player.connection.sendCommand(cmd);
		state = State.RELIST_CONFIRM;
		wait = 80;
		confirmDelay = DELAY.getInt() + R.nextInt(4);
	}

	private static void relistConfirm(Minecraft mc) {
		AbstractContainerScreen<?> s = container(mc);
		if (s != null) {
			AbstractContainerMenu menu = s.getMenu();
			for (int i = 0; i < topSlots(menu); i++) {
				ItemStack st = menu.slots.get(i).getItem();
				if (st.isEmpty() || !nameHas(st, CONFIRM_WORDS.get()) || nameHas(st, "cancel,deny,decline")) continue;
				if (--confirmDelay > 0) return;
				click(mc, menu, i);
				log("Listed " + ItemIds.name(job.id) + " x" + job.count + " for " + Money.format(job.price));
				state = State.RELIST_DONE;
				wait = 12 + R.nextInt(6);
				return;
			}
		}
		if (--wait <= 0) {
			ItemStack held = mc.player.getMainHandItem();
			boolean gone = held.isEmpty() || !idOf(held).equals(job.id);
			log(gone ? "Listed " + ItemIds.name(job.id) + " for " + Money.format(job.price) + " (no confirm screen)"
				: "Sell command sent but item is still in hand - check chat");
			state = State.RELIST_DONE;
			wait = 6;
		}
	}

	// ------------------------------------------------------------------ save / load

	public static JsonObject save() {
		JsonObject o = new JsonObject();
		JsonArray arr = new JsonArray();
		for (Watch w : WATCH) {
			JsonObject wo = new JsonObject();
			wo.addProperty("id", w.id);
			wo.addProperty("maxPrice", w.maxPrice);
			wo.addProperty("manualValue", w.manualValue);
			arr.add(wo);
		}
		o.add("watch", arr);
		return o;
	}

	public static void load(JsonObject o) {
		WATCH.clear();
		if (!o.has("watch")) return;
		for (var e : o.getAsJsonArray("watch")) {
			JsonObject wo = e.getAsJsonObject();
			WATCH.add(new Watch(wo.get("id").getAsString(),
				wo.has("maxPrice") ? wo.get("maxPrice").getAsLong() : 0,
				wo.has("manualValue") ? wo.get("manualValue").getAsLong() : 0));
		}
	}
}
