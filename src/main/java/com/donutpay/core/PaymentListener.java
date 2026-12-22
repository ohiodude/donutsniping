package com.donutpay.core;

import com.donutpay.hud.NotificationHud;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Reads server messages that are already on the client and turns payment lines into events.
 * It only listens: nothing is ever sent to the server.
 */
public final class PaymentListener {
	private static String lastKey = "";
	private static long lastAt;
	private static String inSrc, outSrc;
	private static Pattern inPat, outPat;

	private PaymentListener() {}

	private static Pattern compile(String src, boolean in) {
		try {
			return Pattern.compile(src);
		} catch (PatternSyntaxException e) {
			return null;
		}
	}

	/** Hooked to ClientReceiveMessageEvents.GAME (server system messages and the action bar). */
	public static void onGameMessage(Component message, boolean overlay) {
		try {
			String text = ChatFormatting.stripFormatting(message.getString());
			if (text == null || text.isBlank()) return;

			if (Cfg.DEBUG.get() && text.contains("$")) System.out.println("[DonutPay] money line: " + text);

			if (inPat == null || !Cfg.RX_IN.get().equals(inSrc)) {
				inSrc = Cfg.RX_IN.get();
				inPat = compile(inSrc, true);
			}
			if (outPat == null || !Cfg.RX_OUT.get().equals(outSrc)) {
				outSrc = Cfg.RX_OUT.get();
				outPat = compile(outSrc, false);
			}

			if (inPat != null) {
				Matcher m = inPat.matcher(text);
				if (m.find() && m.groupCount() >= 2) {
					handle(m.group(1), Money.parse(m.group(2)), true, true);
					return;
				}
			}
			if (outPat != null) {
				Matcher m = outPat.matcher(text);
				if (m.find() && m.groupCount() >= 2) handle(m.group(1), Money.parse(m.group(2)), false, true);
			}
		} catch (Exception e) {
			System.err.println("[DonutPay] payment parse error: " + e);
		}
	}

	private static void handle(String name, long amount, boolean incoming, boolean record) {
		if (amount <= 0) return;

		// The same payment can show up in chat and on the action bar: count it once.
		String key = (incoming ? "in:" : "out:") + name.toLowerCase(Locale.ROOT) + ":" + amount;
		long now = System.currentTimeMillis();
		if (record) {
			if (key.equals(lastKey) && now - lastAt < 400) return;
			lastKey = key;
			lastAt = now;
			Stats.record(incoming, amount);
			if (incoming && Auction.running && Cfg.AUTO_BIDS.get() && amount >= Auction.minPrice()) Auction.addBid(name, amount);
			com.donutpay.config.ConfigManager.save();
		}

		if (!Cfg.NOTIFY.get()) return;
		if (!incoming && !Cfg.SHOW_SENT.get()) return;
		NotificationHud.push(name, amount, incoming);
	}

	/** Plays a fake incoming payment (does not change your totals). */
	public static void test(long amount) {
		handle("Steve", amount, true, false);
	}
}
