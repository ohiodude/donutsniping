package com.donutpay.config;

import com.donutpay.core.*;
import com.donutpay.gui.Theme;
import com.donutpay.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ConfigManager() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("donutpay.json");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
			loadList(Cfg.PAYMENTS, root, "payments");
			loadList(Cfg.AUCTION, root, "auction");
			loadList(Cfg.PROFIT, root, "profit");
			loadList(Cfg.ANIMATIONS, root, "animations");
			loadList(Theme.SETTINGS, root, "theme");
			loadList(Cfg.SNIPER, root, "sniper");
			if (root.has("sniperState")) Sniper.load(root.getAsJsonObject("sniperState"));
			Sniper.ENABLED.set(false); // the sniper always starts off
			if (root.has("stats")) Stats.load(root.getAsJsonObject("stats"));
			if (root.has("auctionState")) Auction.load(root.getAsJsonObject("auctionState"));
		} catch (Exception e) {
			System.err.println("[DonutPay] Failed to read config, using defaults: " + e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		root.add("payments", saveList(Cfg.PAYMENTS));
		root.add("auction", saveList(Cfg.AUCTION));
		root.add("profit", saveList(Cfg.PROFIT));
		root.add("animations", saveList(Cfg.ANIMATIONS));
		root.add("theme", saveList(Theme.SETTINGS));
		root.add("sniper", saveList(Cfg.SNIPER));
		root.add("sniperState", Sniper.save());
		root.add("stats", Stats.save());
		root.add("auctionState", Auction.save());
		try {
			Files.writeString(file(), GSON.toJson(root));
		} catch (IOException e) {
			System.err.println("[DonutPay] Failed to save config: " + e);
		}
	}

	private static JsonObject saveList(List<Setting> list) {
		JsonObject o = new JsonObject();
		for (Setting s : list) o.add(s.name, s.save());
		return o;
	}

	private static void loadList(List<Setting> list, JsonObject root, String key) {
		if (!root.has(key)) return;
		JsonObject o = root.getAsJsonObject(key);
		for (Setting s : list) if (o.has(s.name)) s.load(o.get(s.name));
	}
}
