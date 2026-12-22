package com.donutpay.core;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses and formats amounts the way Donut SMP writes them: 1,500 / 2.5K / 10M / 1.2B. */
public final class Money {
	private static final Pattern P = Pattern.compile("^\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([kKmMbBtT]?)$");

	private Money() {}

	/** Returns the amount in whole dollars, or -1 when the text is not an amount. */
	public static long parse(String s) {
		if (s == null) return -1;
		Matcher m = P.matcher(s.trim());
		if (!m.matches()) return -1;
		try {
			double v = Double.parseDouble(m.group(1).replace(",", ""));
			double mul = switch (m.group(2).toLowerCase(Locale.ROOT)) {
				case "k" -> 1e3;
				case "m" -> 1e6;
				case "b" -> 1e9;
				case "t" -> 1e12;
				default -> 1;
			};
			return Math.round(v * mul);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	public static String format(long v) {
		long a = Math.abs(v);
		String s;
		if (a >= 1_000_000_000_000L) s = trim(a / 1e12) + "T";
		else if (a >= 1_000_000_000L) s = trim(a / 1e9) + "B";
		else if (a >= 1_000_000L) s = trim(a / 1e6) + "M";
		else if (a >= 1_000L) s = trim(a / 1e3) + "K";
		else s = Long.toString(a);
		return (v < 0 ? "-$" : "$") + s;
	}

	/** Like {@link #format} but with an explicit + for positive values. */
	public static String signed(long v) {
		return v > 0 ? "+" + format(v) : format(v);
	}

	private static String trim(double d) {
		String s = String.format(Locale.ROOT, "%.2f", d);
		return s.replaceAll("0+$", "").replaceAll("\\.$", "");
	}

	public static String clock(long ms) {
		long s = Math.max(0, (ms + 999) / 1000);
		return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}
}
