package com.donutpay.setting;

import com.google.gson.JsonElement;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** A read-only row: a label with a live, optionally colored value. Nothing is saved. */
public class InfoSetting extends Setting {
	public final Supplier<String> value;
	public final IntSupplier color;

	public InfoSetting(String name, Supplier<String> value, IntSupplier color) {
		super(name);
		this.value = value;
		this.color = color;
	}

	@Override
	public JsonElement save() {
		return com.google.gson.JsonNull.INSTANCE;
	}

	@Override
	public void load(JsonElement element) {}
}
