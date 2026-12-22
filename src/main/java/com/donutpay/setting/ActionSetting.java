package com.donutpay.setting;

import com.google.gson.JsonElement;

/** A button row. Holds no value, so nothing is saved. */
public class ActionSetting extends Setting {
	public final String label;
	public final Runnable action;

	public ActionSetting(String name, String label, Runnable action) {
		super(name);
		this.label = label;
		this.action = action;
	}

	@Override
	public JsonElement save() {
		return com.google.gson.JsonNull.INSTANCE;
	}

	@Override
	public void load(JsonElement element) {}
}
