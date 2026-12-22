package com.donutpay.mixin;

import com.donutpay.render.HeldItemScaler;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private PoseStack donutpay$pose(PoseStack poseStack) {
		HeldItemScaler.pose(poseStack);
		return poseStack;
	}

	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private InteractionHand donutpay$hand(InteractionHand hand) {
		HeldItemScaler.hand(hand);
		return hand;
	}

	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private ItemStack donutpay$stack(ItemStack stack) {
		return HeldItemScaler.stack(stack);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void donutpay$finish(CallbackInfo ci) {
		HeldItemScaler.finish();
	}
}
