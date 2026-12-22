package com.donutpay.render;

import com.donutpay.core.Anim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Collects the arguments of the first-person item renderer (pose stack, hand, item) from separate
 * mixin hooks, then scales and tilts the pose around the item's resting position once all are known.
 */
public final class HeldItemScaler {
	private static PoseStack pose;
	private static InteractionHand hand;
	private static ItemStack stack;
	private static boolean done, pushed;

	private HeldItemScaler() {}

	public static void pose(PoseStack p) {
		pose = p;
		tryApply();
	}

	public static void hand(InteractionHand h) {
		hand = h;
		tryApply();
	}

	/** Returns the stack to actually draw. */
	public static ItemStack stack(ItemStack s) {
		stack = s;
		tryApply();
		return Anim.displayStack(s);
	}

	private static void tryApply() {
		if (done || pose == null || hand == null || stack == null) return;
		done = true;

		float s = Anim.handScale(hand, stack);
		if (s < 0f) return;

		var player = Minecraft.getInstance().player;
		boolean rightArm = player == null || player.getMainArm() == HumanoidArm.RIGHT;
		float side = ((hand == InteractionHand.MAIN_HAND) == rightArm) ? 1f : -1f;
		double px = side * 0.56, py = -0.52, pz = -0.72;

		pose.pushPose();
		pose.translate(px + Anim.OFF_X.get() * side, py + Anim.OFF_Y.get(), pz - Anim.OFF_Z.get());
		pose.scale(s, s, s);
		if (Anim.TILT.getInt() != 0) pose.mulPose(Axis.ZP.rotationDegrees((float) (Anim.TILT.get() * side)));
		pose.translate(-px, -py, -pz);
		pushed = true;
	}

	/** Called when the vanilla method returns: undo our push and reset for the next hand. */
	public static void finish() {
		if (pushed && pose != null) pose.popPose();
		pose = null;
		hand = null;
		stack = null;
		done = false;
		pushed = false;
	}
}
