package com.donutpay.core;

import com.donutpay.setting.*;
import java.util.ArrayList;
import java.util.List;

/** Every user-editable setting, grouped by the menu section it appears in. */
public final class Cfg {
	public static final List<Setting> PAYMENTS = new ArrayList<>();
	public static final List<Setting> AUCTION = new ArrayList<>();
	public static final List<Setting> PROFIT = new ArrayList<>();
	public static final List<Setting> ANIMATIONS = new ArrayList<>();
	public static final List<Setting> SNIPER = new ArrayList<>();

	private Cfg() {}

	static <T extends Setting> T reg(List<Setting> list, T s) {
		list.add(s);
		return s;
	}

	// ------------------------------------------------------------------ payments
	public static final BoolSetting NOTIFY = reg(PAYMENTS, new BoolSetting("Payment notifications", true).group("General"));
	public static final BoolSetting SHOW_SENT = reg(PAYMENTS, new BoolSetting("Show payments I send", true).group("General"));
	public static final BoolSetting SOUNDS = reg(PAYMENTS, new BoolSetting("Play sounds", true).group("General"));

	public static final NumberSetting DURATION = reg(PAYMENTS, new NumberSetting("Notification time", 2, 15, 1, 5, " s").group("Timing"));
	public static final NumberSetting MEGA_DURATION = reg(PAYMENTS, new NumberSetting("100M+ reaction time", 5, 20, 1, 10, " s").group("Timing"));

	public static final NumberSetting AVATAR_FROM = reg(PAYMENTS, new NumberSetting("Show avatar from", 1, 1000, 1, 1, " M").group("Tiers"));
	public static final NumberSetting FIREWORKS_FROM = reg(PAYMENTS, new NumberSetting("Fireworks + big text from", 1, 10000, 1, 10, " M").group("Tiers"));
	public static final NumberSetting MEGA_FROM = reg(PAYMENTS, new NumberSetting("Mega reaction from", 1, 100000, 1, 100, " M").group("Tiers"));
	public static final NumberSetting ROCKET_FROM = reg(PAYMENTS, new NumberSetting("Rocket + thank you from", 1, 1000000, 1, 1000, " M").group("Tiers"));

	public static final NumberSetting TOP_OFFSET = reg(PAYMENTS, new NumberSetting("Distance from top", 0, 80, 1, 8, " px").group("Layout"));
	public static final NumberSetting NOTIF_SCALE = reg(PAYMENTS, new NumberSetting("Notification size", 60, 160, 5, 100, "%").group("Layout"));
	public static final NumberSetting BIG_TEXT_SCALE = reg(PAYMENTS, new NumberSetting("Big text size", 50, 150, 5, 100, "%").group("Layout"));
	public static final NumberSetting EFFECTS = reg(PAYMENTS, new NumberSetting("Effect amount", 20, 150, 5, 100, "%").group("Layout"));

	public static final TextSetting RX_IN = reg(PAYMENTS, new TextSetting("Received pattern",
		"^\\s*(?:\\[[^\\]]*\\]\\s*)?\\.?([A-Za-z0-9_]{3,16}) (?:has )?(?:paid|sent) you \\$?([0-9][0-9,]*(?:\\.[0-9]+)?\\s?[kKmMbBtT]?)", 300).group("Detection"));
	public static final TextSetting RX_OUT = reg(PAYMENTS, new TextSetting("Sent pattern",
		"^\\s*You (?:paid|sent) \\.?([A-Za-z0-9_]{3,16}) \\$?([0-9][0-9,]*(?:\\.[0-9]+)?\\s?[kKmMbBtT]?)", 300).group("Detection"));
	public static final BoolSetting DEBUG = reg(PAYMENTS, new BoolSetting("Log chat lines that mention money", false).group("Detection"));

	static {
		String[] names = {"$250K", "$2M", "$15M", "$150M", "$2B"};
		long[] vals = {250_000L, 2_000_000L, 15_000_000L, 150_000_000L, 2_000_000_000L};
		for (int i = 0; i < names.length; i++) {
			final long v = vals[i];
			reg(PAYMENTS, new ActionSetting("Preview " + names[i], "Play", () -> PaymentListener.test(v)).group("Preview"));
		}
	}

	// ------------------------------------------------------------------ auction
	public static final NumberSetting AUCTION_MINUTES = reg(AUCTION, new NumberSetting("Auction length", 1, 180, 1, 10, " min").group("Auction"));
	public static final TextSetting MIN_PRICE = reg(AUCTION, new TextSetting("Minimum price", "1m", 20).group("Auction"));
	public static final BoolSetting AUTO_BIDS = reg(AUCTION, new BoolSetting("Record incoming payments as bids", true).group("Auction"));
	public static final BoolSetting SHOW_TIMER = reg(AUCTION, new BoolSetting("Timer panel on screen", true).group("Display"));
	public static final BoolSetting SPARKLES = reg(AUCTION, new BoolSetting("Sparkle ring around item", true).group("Display"));
	public static final NumberSetting AUC_SCALE = reg(AUCTION, new NumberSetting("Item size", 50, 200, 5, 100, "%").group("Display"));
	public static final NumberSetting AUC_X = reg(AUCTION, new NumberSetting("Move left / right", -300, 300, 1, 0, " px").group("Display"));
	public static final NumberSetting AUC_Y = reg(AUCTION, new NumberSetting("Move up / down", -100, 300, 1, 0, " px").group("Display"));
	public static final NumberSetting BOB = reg(AUCTION, new NumberSetting("Bobbing", 0, 10, 1, 4, " px").group("Display"));
	public static final NumberSetting AUC_DEPTH = reg(AUCTION, new NumberSetting("3D thickness", 0, 12, 1, 6, "").group("Display"));
	public static final BoolSetting AUC_GLOW = reg(AUCTION, new BoolSetting("Glow and floor shadow", true).group("Display"));
	public static final NumberSetting SPIN = reg(AUCTION, new NumberSetting("Rotation speed", 0.1, 3.0, 0.1, 0.8, "x").group("Display"));

	// ------------------------------------------------------------------ profit
	public static final BoolSetting PROFIT_ON = reg(PROFIT, new BoolSetting("Profit", true).group("Display"));
	public static final ModeSetting PROFIT_POS = reg(PROFIT, new ModeSetting("Profit position", "Top left", "Top left", "Top right", "Above XP bar").group("Display")
		.when(() -> PROFIT_ON.get()));
	public static final ModeSetting TOTAL_MODE = reg(PROFIT, new ModeSetting("Total shows", "Received", "Received", "Sent", "Net").group("Total (when Profit is off)"));
	public static final NumberSetting TOTAL_Y = reg(PROFIT, new NumberSetting("Total height offset", -40, 40, 1, 0, " px").group("Total (when Profit is off)"));
	public static final NumberSetting PROFIT_SCALE = reg(PROFIT, new NumberSetting("Text size", 70, 200, 5, 100, "%").group("Total (when Profit is off)"));

	static {
		reg(PROFIT, new InfoSetting("Received", () -> Money.format(Stats.received), () -> 0xFF8DFF9A).group("Tracked so far"));
		reg(PROFIT, new InfoSetting("Sent", () -> Money.format(Stats.sent), () -> 0xFFFF7A7A).group("Tracked so far"));
		reg(PROFIT, new InfoSetting("Net profit", () -> Money.signed(Stats.net()), () -> profitColor(Stats.net())).group("Tracked so far"));
		reg(PROFIT, new ActionSetting("Reset tracked totals", "Reset", Stats::reset).group("Tracked so far"));
	}

	/** Green for profit, red for loss, white for break-even. */
	public static int profitColor(long net) {
		return net > 0 ? 0xFF55FF55 : net < 0 ? 0xFFFF5555 : 0xFFFFFFFF;
	}
}
