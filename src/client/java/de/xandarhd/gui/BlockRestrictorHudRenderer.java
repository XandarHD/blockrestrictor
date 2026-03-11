package de.xandarhd.gui;

import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.config.BlockRestrictorConfig.ConfigData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class BlockRestrictorHudRenderer {
	private BlockRestrictorHudRenderer() {
	}

	public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.options.hideGui || minecraft.player == null) {
			return;
		}

		ConfigData cfg = BlockRestrictorConfig.copyData();
		if (!cfg.overlayEnabled) {
			return;
		}

		boolean restrictionsActive = BlockRestrictorConfig.hasActiveRestrictions();
		if (!restrictionsActive && !cfg.overlayShowWhenInactive) {
			return;
		}

		renderOverlayInArea(graphics, minecraft.font, 0, 0,
				minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight(), cfg, false);
	}

	public static void renderOverlayInArea(GuiGraphics graphics, Font font, int areaX, int areaY, int areaWidth, int areaHeight, ConfigData cfg, boolean previewMode) {
		List<String> lines = collectLines(cfg, previewMode);
		if (lines.isEmpty()) {
			return;
		}

		int x = areaX + (int) Math.round(cfg.overlayX * areaWidth);
		int y = areaY + (int) Math.round(cfg.overlayY * areaHeight);
		int w = Math.max(160, (int) Math.round(cfg.overlayW * areaWidth));
		int h = Math.max(90, (int) Math.round(cfg.overlayH * areaHeight));

		if (x + w > areaX + areaWidth) x = areaX + areaWidth - w;
		if (y + h > areaY + areaHeight) y = areaY + areaHeight - h;
		if (x < areaX) x = areaX;
		if (y < areaY) y = areaY;

		int bg = ((cfg.overlayBackgroundAlpha & 0xFF) << 24) | (cfg.overlayBackgroundColor & 0xFFFFFF);
		if ((cfg.overlayBackgroundAlpha & 0xFF) > 0) {
			int borderAlpha = Math.min(cfg.overlayBackgroundAlpha & 0xFF, 80);
			int border = (borderAlpha << 24) | 0x000000;
			graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
			graphics.fill(x, y, x + w, y + h, bg);
		} else {
			graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x66FFFFFF);
		}

		drawBorder(graphics, x, y, w, h, 0xFFFFFFFF);

		float scale = Math.max(0.5f, Math.min(2.0f, cfg.overlayTextScale));
		int color = cfg.overlayTextColor | 0xFF000000;
		int lineHeight = Math.max(10, Math.round(12.0f * scale));
		int drawY = y + 6;
		for (int i = 0; i < lines.size(); i++) {
			if (drawY + 9 > y + h - 4) {
				break;
			}
			graphics.drawString(font, lines.get(i), x + 6, drawY, color, i == 0);
			drawY += lineHeight;
		}
	}

	public static void drawBorder(GuiGraphics gg, int x, int y, int w, int h, int col) {
		gg.fill(x, y, x + w, y + 1, col);
		gg.fill(x, y + h - 1, x + w, y + h, col);
		gg.fill(x, y, x + 1, y + h, col);
		gg.fill(x + w - 1, y, x + w, y + h, col);
	}

	private static List<String> collectLines(ConfigData cfg, boolean previewMode) {
		boolean restrictionsActive = previewMode || BlockRestrictorConfig.hasActiveRestrictions();
		List<String> lines = new ArrayList<>();
		if (cfg.overlayShowTitle) {
			lines.add("Blockrestrictor");
		}
		if (cfg.overlayShowStatus) {
			lines.add("Status: " + (restrictionsActive ? "Aktiv" : "Inaktiv"));
		}
		if (cfg.overlayShowMode) {
			lines.add("Modus: " + BlockRestrictorConfig.getModeSummary());
		}
		if (cfg.overlayShowActiveLists) {
			String active = previewMode ? "Standard" : BlockRestrictorConfig.getActiveSummary();
			lines.add("Listen: " + active);
		}
		return lines;
	}
}
