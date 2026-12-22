package com.donutpay.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A free-text value, edited through the menu's text dialog. */
public class TextSetting extends Setting {
	public final int maxLength;
	private String value;

	public TextSetting(String name, String def, int maxLength) {
		super(name);
		this.value = def;
		this.maxLength = maxLength;
	}

	public String get() {
		return value;
	}

	public void set(String v) {
		value = v == null ? "" : v;
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement e) {
		if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) value = e.getAsString();
	}
}
