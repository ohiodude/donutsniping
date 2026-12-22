package com.donutpay;

import com.donutpay.config.ConfigManager;
import com.donutpay.core.Auction;
import com.donutpay.core.PaymentListener;
import com.donutpay.gui.PayScreen;
import com.donutpay.hud.HudRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Entry point. Client only: it reads messages the server already sent and draws on your own screen. */
public class DonutPayClient implements ClientModInitializer {
	public static KeyMapping openMenu, toggleSniper;

	@Override
	public void onInitializeClient() {
		com.donutpay.core.Anim.init();
		com.donutpay.core.Sniper.init();
		ConfigManager.load();

		openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.donutpay.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, KeyMapping.Category.MISC));

		toggleSniper = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.donutpay.toggle_sniper", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, KeyMapping.Category.MISC));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Auction.tick();
			com.donutpay.core.Sniper.tick(client);
			while (toggleSniper.consumeClick()) {
				if (client.level != null && client.screen == null) com.donutpay.core.Sniper.toggle();
			}
			while (openMenu.consumeClick()) {
				if (client.screen == null && client.level != null) client.setScreen(new PayScreen());
			}
		});

		ClientReceiveMessageEvents.GAME.register(PaymentListener::onGameMessage);
		HudRenderCallback.EVENT.register(HudRenderer::render);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());
	}
}
