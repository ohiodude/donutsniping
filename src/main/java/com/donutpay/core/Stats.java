package com.donutpay.core;

import com.google.gson.JsonObject;

/** Money in and out, tracked from payment messages. Profit = received - sent. */
public final class Stats {
	public static long received, sent;

	private Stats() {}

	public static long net() {
		return received - sent;
	}

	public static void record(boolean incoming, long amount) {
		if (incoming) received += amount;
		else sent += amount;
	}

	public static void reset() {
		received = 0;
		sent = 0;
	}

	public static JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("received", received);
		o.addProperty("sent", sent);
		return o;
	}

	public static void load(JsonObject o) {
		if (o.has("received")) received = o.get("received").getAsLong();
		if (o.has("sent")) sent = o.get("sent").getAsLong();
	}
}
