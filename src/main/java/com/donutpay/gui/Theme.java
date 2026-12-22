package com.donutpay.gui;

import com.donutpay.setting.*;
import java.util.ArrayList;
import java.util.List;

/** Menu look. Everything here is editable from the Configure section. */
public final class Theme {
	public static final List<Setting> SETTINGS = new ArrayList<>();

	public static final ColorSetting PANEL = reg(new ColorSetting("Menu color", 0x141414).group("Colors"));
	public static final ColorSetting CARD = reg(new ColorSetting("Card color", 0x262626).group("Colors"));
	public static final ColorSetting ACCENT = reg(new ColorSetting("Accent color", 0x4DA3FF).group("Colors"));
	public static final ColorSetting TEXT_COLOR = reg(new ColorSetting("Text color", 0xEDEDED).group("Colors"));
	public static final NumberSetting PANEL_OPACITY = reg(new NumberSetting("Menu transparency (opacity)", 20, 100, 1, 72, "%").group("Window"));
	public static final NumberSetting CARD_OPACITY = reg(new NumberSetting("Card opacity", 20, 100, 1, 70, "%").group("Window"));
	public static final NumberSetting ROUNDNESS = reg(new NumberSetting("Corner roundness", 0, 10, 1, 6, " px").group("Window"));
	public static final BoolSetting BORDER = reg(new BoolSetting("Menu outline", true).group("Window"));
	public static final BoolSetting DIM_BACKGROUND = reg(new BoolSetting("Dim game behind menu", true).group("Window"));
	public static final NumberSetting NOTIF_OPACITY = reg(new NumberSetting("Notification opacity", 30, 100, 1, 85, "%").group("Notifications"));

	private Theme() {}

	private static <T extends Setting> T reg(T s) {
		SETTINGS.add(s);
		return s;
	}

	public static int accent() {
		return 0xFF000000 | ACCENT.rgb();
	}

	public static int radius() {
		return ROUNDNESS.getInt();
	}

	public static int panel() {
		return Draw.argb(PANEL.rgb(), PANEL_OPACITY.percent());
	}

	public static int panelSolid() {
		return 0xFF000000 | PANEL.rgb();
	}

	public static int card() {
		return Draw.argb(CARD.rgb(), CARD_OPACITY.percent());
	}

	public static int cardSolid() {
		return 0xFF000000 | CARD.rgb();
	}

	public static int line() {
		return Draw.mix(panelSolid(), 0xFFFFFF, 0.12f);
	}

	public static int field() {
		return Draw.mix(panelSolid(), 0x000000, 0.35f);
	}

	public static int button() {
		return Draw.mix(cardSolid(), 0xFFFFFF, 0.06f);
	}

	public static int buttonHover() {
		return Draw.mix(cardSolid(), 0xFFFFFF, 0.16f);
	}

	public static int text() {
		return 0xFF000000 | TEXT_COLOR.rgb();
	}

	public static int soft() {
		return Draw.mix(text(), panelSolid(), 0.25f);
	}

	public static int muted() {
		return Draw.mix(text(), panelSolid(), 0.5f);
	}
}
