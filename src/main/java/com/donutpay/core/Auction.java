package com.donutpay.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** The auction state shown on the HUD. All client-side: nothing here talks to the server. */
public final class Auction {
	public record Bid(String name, long amount) {}

	public static String itemId = "";
	public static boolean running;
	public static long startMs, endMs, endedAtMs;
	public static final List<Bid> bids = new ArrayList<>();

	private Auction() {}

	public static long minPrice() {
		long v = Money.parse(Cfg.MIN_PRICE.get());
		return v < 0 ? 0 : v;
	}

	public static void start() {
		if (ItemIds.get(itemId) == null) return;
		running = true;
		startMs = System.currentTimeMillis();
		endMs = startMs + Cfg.AUCTION_MINUTES.getInt() * 60_000L;
		endedAtMs = 0;
	}

	public static void stop() {
		running = false;
		endedAtMs = 0;
	}

	public static long remainingMs() {
		return Math.max(0, endMs - System.currentTimeMillis());
	}

	public static Bid top() {
		Bid best = null;
		for (Bid b : bids) if (best == null || b.amount() > best.amount()) best = b;
		return best;
	}

	public static void addBid(String name, long amount) {
		bids.add(new Bid(name, amount));
	}

	/** Called every client tick. */
	public static void tick() {
		if (running && System.currentTimeMillis() >= endMs) {
			running = false;
			endedAtMs = System.currentTimeMillis();
		}
	}

	/** True while the HUD should draw the item (running, or the short "ended" display). */
	public static boolean visible() {
		return running || (endedAtMs != 0 && System.currentTimeMillis() - endedAtMs < 8000);
	}

	public static JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("item", itemId);
		o.addProperty("running", running);
		o.addProperty("endMs", endMs);
		o.addProperty("startMs", startMs);
		JsonArray arr = new JsonArray();
		for (Bid b : bids) {
			JsonObject bo = new JsonObject();
			bo.addProperty("name", b.name());
			bo.addProperty("amount", b.amount());
			arr.add(bo);
		}
		o.add("bids", arr);
		return o;
	}

	public static void load(JsonObject o) {
		if (o.has("item")) itemId = o.get("item").getAsString();
		if (o.has("running")) running = o.get("running").getAsBoolean();
		if (o.has("endMs")) endMs = o.get("endMs").getAsLong();
		if (o.has("startMs")) startMs = o.get("startMs").getAsLong();
		bids.clear();
		if (o.has("bids")) {
			for (var e : o.getAsJsonArray("bids")) {
				JsonObject bo = e.getAsJsonObject();
				bids.add(new Bid(bo.get("name").getAsString(), bo.get("amount").getAsLong()));
			}
		}
		if (running && System.currentTimeMillis() >= endMs) running = false;
	}
}
