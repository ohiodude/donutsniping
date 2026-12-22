package com.donutpay.core;

import com.donutpay.setting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

/**
 * Purely visual first-person tweaks. The server never sees any of this: swing packets, attack
 * timing and block interaction are untouched; only how your own arm and held item are drawn changes.
 */
public final class Anim {
	// ---- Speeds (below 1x is slower, above 1x is faster) ----
	public static final BoolSetting SPEEDS_ON = Cfg.reg(Cfg.ANIMATIONS, new BoolSetting("Custom arm speeds", true).group("Arm speed"));
	public static final NumberSetting SWING = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Swinging (attacks)", 0.2, 3.0, 0.05, 0.5, "x").group("Arm speed").when(() -> SPEEDS_ON.get()));
	public static final NumberSetting MINING = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Mining", 0.2, 3.0, 0.05, 0.5, "x").group("Arm speed").when(() -> SPEEDS_ON.get()));
	public static final NumberSetting PLACING = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Placing / using", 0.2, 3.0, 0.05, 0.5, "x").group("Arm speed").when(() -> SPEEDS_ON.get()));

	// ---- Size ----
	public static final BoolSetting SIZE_ON = Cfg.reg(Cfg.ANIMATIONS, new BoolSetting("Custom held item size", true).group("Held item size"));
	public static final NumberSetting TOOL_SIZE = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Tools and weapons", 10, 150, 1, 50, "%").group("Held item size").when(() -> SIZE_ON.get()));
	public static final NumberSetting BLOCK_SIZE = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Blocks", 10, 150, 1, 50, "%").group("Held item size").when(() -> SIZE_ON.get()));
	public static final NumberSetting OTHER_SIZE = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Everything else", 10, 150, 1, 50, "%").group("Held item size").when(() -> SIZE_ON.get()));
	public static final ModeSetting HANDS = Cfg.reg(Cfg.ANIMATIONS, new ModeSetting("Apply to", "Both hands", "Both hands", "Main hand", "Off hand").group("Held item size").when(() -> SIZE_ON.get()));
	public static final BoolSetting ONLY_ITEMS = Cfg.reg(Cfg.ANIMATIONS, new BoolSetting("Only when holding an item", true).group("Held item size").when(() -> SIZE_ON.get()));

	// ---- Position ----
	public static final NumberSetting OFF_X = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Move left / right", -1.0, 1.0, 0.01, 0.0, "").group("Held item position").when(() -> SIZE_ON.get()));
	public static final NumberSetting OFF_Y = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Move down / up", -1.0, 1.0, 0.01, 0.0, "").group("Held item position").when(() -> SIZE_ON.get()));
	public static final NumberSetting OFF_Z = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Move away / closer", -1.0, 1.0, 0.01, 0.0, "").group("Held item position").when(() -> SIZE_ON.get()));
	public static final NumberSetting TILT = Cfg.reg(Cfg.ANIMATIONS, new NumberSetting("Tilt", -90, 90, 1, 0, " deg").group("Held item position").when(() -> SIZE_ON.get()));

	// ---- Look ----
	public static final BoolSetting GLINT = Cfg.reg(Cfg.ANIMATIONS, new BoolSetting("Enchantment glint on held item", false).group("Held item look"));
	public static final BoolSetting REPLACE = Cfg.reg(Cfg.ANIMATIONS, new BoolSetting("Show a different item model", false).group("Held item look"));
	public static final TextSetting REPLACE_ID = Cfg.reg(Cfg.ANIMATIONS, new TextSetting("Replacement item", "minecraft:stick", 100).group("Held item look").when(() -> REPLACE.get()));

	private Anim() {}

	/** Touching this class registers the animation settings (they live in static fields). */
	public static void init() {}

	/** Swing duration in ticks for the local player (vanilla is 6, changed by Haste / Mining Fatigue). */
	public static int swingDuration(int vanilla) {
		if (!SPEEDS_ON.get()) return vanilla;
		Minecraft mc = Minecraft.getInstance();
		double speed = SWING.get();
		if (mc.options.keyUse.isDown()) speed = PLACING.get();
		else if (mc.options.keyAttack.isDown() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) speed = MINING.get();
		return Math.max(1, (int) Math.round(vanilla / speed));
	}

	/** Size multiplier for this hand's item, or -1 when nothing should change. */
	public static float handScale(InteractionHand hand, ItemStack stack) {
		if (!SIZE_ON.get()) return -1f;
		if (ONLY_ITEMS.get() && stack.isEmpty()) return -1f;
		if (HANDS.is("Main hand") && hand != InteractionHand.MAIN_HAND) return -1f;
		if (HANDS.is("Off hand") && hand != InteractionHand.OFF_HAND) return -1f;
		if (isTool(stack)) return TOOL_SIZE.percent();
		if (stack.getItem() instanceof BlockItem) return BLOCK_SIZE.percent();
		return OTHER_SIZE.percent();
	}

	private static boolean isTool(ItemStack s) {
		return s.is(ItemTags.SWORDS) || s.is(ItemTags.PICKAXES) || s.is(ItemTags.AXES) || s.is(ItemTags.SHOVELS) || s.is(ItemTags.HOES);
	}

	/** The stack that is drawn in first person (a visual copy: your real inventory is untouched). */
	public static ItemStack displayStack(ItemStack original) {
		if (original.isEmpty()) return original;
		ItemStack out = original;
		if (REPLACE.get()) {
			ItemStack repl = ItemIds.stack(REPLACE_ID.get());
			if (!repl.isEmpty()) out = repl;
		}
		if (GLINT.get()) {
			out = out == original ? original.copy() : out;
			out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
		}
		return out;
	}
}
