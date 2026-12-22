package com.donutpay.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Item id <-> item lookups that avoid naming the id class (which was renamed in 1.21.11). */
public final class ItemIds {
	private static Map<String, Item> MAP;

	private ItemIds() {}

	public static Map<String, Item> all() {
		if (MAP == null) {
			Map<String, Item> m = new LinkedHashMap<>();
			for (Item i : BuiltInRegistries.ITEM) {
				if (i == Items.AIR) continue;
				m.put(BuiltInRegistries.ITEM.getKey(i).toString(), i);
			}
			MAP = m;
		}
		return MAP;
	}

	public static Item get(String id) {
		if (id == null || id.isEmpty()) return null;
		Item i = all().get(id.contains(":") ? id : "minecraft:" + id);
		return i;
	}

	public static ItemStack stack(String id) {
		Item i = get(id);
		return i == null ? ItemStack.EMPTY : new ItemStack(i);
	}

	public static String name(String id) {
		ItemStack s = stack(id);
		return s.isEmpty() ? "None selected" : s.getHoverName().getString();
	}

	public static List<String> ids() {
		return new ArrayList<>(all().keySet());
	}
}
