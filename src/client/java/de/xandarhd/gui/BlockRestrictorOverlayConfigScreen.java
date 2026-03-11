package de.xandarhd.gui;

import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.config.BlockRestrictorConfig.ConfigData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("DataFlowIssue")
public class BlockRestrictorOverlayConfigScreen extends Screen {

	private final Screen parent;
	private ConfigData cfg;

	private Checkbox cbEnabled;
	private Checkbox cbShowWhenInactive;
	private Checkbox cbShowTitle;
	private Checkbox cbShowStatus;
	private Checkbox cbShowMode;
	private Checkbox cbShowActiveLists;

	private Button btnLayout;
	private Button btnBackToRestrictor;

	private TextScaleSlider textScale;

	private TextColorSlider textR;
	private TextColorSlider textG;
	private TextColorSlider textB;
	private ColorPreviewWidget textPreview;

	private BgAlphaSlider bgAlpha;
	private BgColorSlider bgR;
	private BgColorSlider bgG;
	private BgColorSlider bgB;
	private BgPreviewWidget bgPreview;

	private Button btnResetText;
	private Button btnResetBg;
	private Button btnResetLayout;
	private Button btnClose;

	private final List<AbstractWidget> scrollWidgets = new ArrayList<>();
	private final Map<AbstractWidget, Integer> baseY = new HashMap<>();

	private int scrollOffset = 0;
	private int maxScroll = 0;

	private static final int SCROLL_SPEED_PX = 18;
	private static final int TOP_PADDING = 22;
	private static final int BOTTOM_PADDING = 70;

	private static final int FULL_W = 220;
	private static final int COL_W = 105;
	private static final int ROW_H = 20;
	private static final int ROW_GAP = 22;

	public BlockRestrictorOverlayConfigScreen(Screen parent) {
		super(Component.literal("Blockrestrictor - Overlay"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.clearWidgets();
		this.cfg = BlockRestrictorConfig.copyData();
		this.cfg.syncHudToLegacyFields();

		scrollWidgets.clear();
		baseY.clear();
		scrollOffset = 0;

		int cx = this.width / 2;
		int y = 24;

		int xLeft = cx - 110;
		int xRight = cx + 5;

		addScrollWidget(new SectionLabel(xLeft, y, FULL_W, "Allgemein", this.font));
		y += 18;

		cbEnabled = checkbox(xLeft, y, "Blockrestrictor Overlay aktiv", cfg.overlayEnabled, v -> {
			cfg.overlayEnabled = v;
			saveConfig();
		});
		addScrollWidget(cbEnabled);
		y += 26;

		cbShowWhenInactive = checkbox(xLeft, y, "Overlay zeigen wenn aus", cfg.overlayShowWhenInactive, v -> {
			cfg.overlayShowWhenInactive = v;
			saveConfig();
		});
		addScrollWidget(cbShowWhenInactive);
		y += 26;

		cbShowTitle = checkbox(xLeft, y, "Titel anzeigen", cfg.overlayShowTitle, v -> {
			cfg.overlayShowTitle = v;
			saveConfig();
		});
		addScrollWidget(cbShowTitle);
		y += 26;

		cbShowStatus = checkbox(xLeft, y, "Status anzeigen", cfg.overlayShowStatus, v -> {
			cfg.overlayShowStatus = v;
			saveConfig();
		});
		addScrollWidget(cbShowStatus);
		y += 26;

		cbShowMode = checkbox(xLeft, y, "Modus anzeigen", cfg.overlayShowMode, v -> {
			cfg.overlayShowMode = v;
			saveConfig();
		});
		addScrollWidget(cbShowMode);
		y += 26;

		cbShowActiveLists = checkbox(xLeft, y, "Aktive Listen anzeigen", cfg.overlayShowActiveLists, v -> {
			cfg.overlayShowActiveLists = v;
			saveConfig();
		});
		addScrollWidget(cbShowActiveLists);
		y += 30;

		addScrollWidget(new SectionLabel(xLeft, y, FULL_W, "Weitere Einstellungen", this.font));
		y += 18;

		btnLayout = Button.builder(
				Component.literal("Position / Größe einstellen"),
				btn -> Minecraft.getInstance().setScreen(new BlockRestrictorOverlayLayoutScreen(this))
		).bounds(xLeft, y, FULL_W, ROW_H).build();
		addScrollWidget(btnLayout);
		y += 24;

		btnBackToRestrictor = Button.builder(
				Component.literal("Zurück zum Block-Menü"),
				btn -> Minecraft.getInstance().setScreen(new BlockRestrictorScreen(Component.literal("Blockrestrictor"), this.parent))
		).bounds(xLeft, y, FULL_W, ROW_H).build();
		addScrollWidget(btnBackToRestrictor);
		y += 30;

		addScrollWidget(new SectionLabel(xLeft, y, FULL_W, "Hintergrund", this.font));
		bgPreview = new BgPreviewWidget(xLeft + FULL_W - 18, y + 1, 16, 16, cfg);
		addScrollWidget(bgPreview);
		y += 18;

		bgAlpha = new BgAlphaSlider(xLeft, y, COL_W, ROW_H, cfg);
		addScrollWidget(bgAlpha);

		bgR = new BgColorSlider(xRight, y, COL_W, ROW_H, cfg, BgAxis.R);
		addScrollWidget(bgR);
		y += ROW_GAP;

		bgG = new BgColorSlider(xLeft, y, COL_W, ROW_H, cfg, BgAxis.G);
		addScrollWidget(bgG);

		bgB = new BgColorSlider(xRight, y, COL_W, ROW_H, cfg, BgAxis.B);
		addScrollWidget(bgB);
		y += 30;

		textScale = new TextScaleSlider(xLeft, y, FULL_W, ROW_H, cfg);
		addScrollWidget(textScale);
		y += 26;

		addScrollWidget(new SectionLabel(xLeft, y, FULL_W, "Text", this.font));
		textPreview = new ColorPreviewWidget(xLeft + FULL_W - 18, y + 1, 16, 16,
				() -> cfg.overlayTextColor);
		addScrollWidget(textPreview);
		y += 18;

		textR = new TextColorSlider(xLeft, y, COL_W, ROW_H, cfg, ColorAxis.R);
		addScrollWidget(textR);

		textG = new TextColorSlider(xRight, y, COL_W, ROW_H, cfg, ColorAxis.G);
		addScrollWidget(textG);
		y += ROW_GAP;

		textB = new TextColorSlider(xLeft, y, FULL_W, ROW_H, cfg, ColorAxis.B);
		addScrollWidget(textB);
		y += 30;

		btnResetText = Button.builder(
				Component.literal("Text Reset"),
				btn -> {
					cfg.overlayTextColor = 0xFFFFFFFF;
					cfg.overlayTextScale = 1.0f;
					saveConfig();

					textR.syncFromConfig();
					textG.syncFromConfig();
					textB.syncFromConfig();
					textScale.syncFromConfig();
				}
		).bounds(xLeft, y, COL_W, ROW_H).build();
		addScrollWidget(btnResetText);

		btnResetBg = Button.builder(
				Component.literal("BG Reset"),
				btn -> {
					cfg.overlayBackgroundColor = 0x000000;
					cfg.overlayBackgroundAlpha = 128;
					saveConfig();

					bgAlpha.syncFromConfig();
					bgR.syncFromConfig();
					bgG.syncFromConfig();
					bgB.syncFromConfig();
				}
		).bounds(xRight, y, COL_W, ROW_H).build();
		addScrollWidget(btnResetBg);
		y += 24;

		btnResetLayout = Button.builder(
				Component.literal("Layout Reset"),
				btn -> {
					cfg.overlayX = 0.70;
					cfg.overlayY = 0.18;
					cfg.overlayW = 0.28;
					cfg.overlayH = 0.22;
					saveConfig();
				}
		).bounds(xLeft, y, FULL_W, ROW_H).build();
		addScrollWidget(btnResetLayout);
		y += 30;

		btnClose = Button.builder(
				Component.literal("Schließen"),
				btn -> onClose()
		).bounds(xLeft, y, FULL_W, ROW_H).build();
		addScrollWidget(btnClose);

		recomputeMaxScroll();
		applyScroll();
	}

	private void saveConfig() {
		this.cfg.syncLegacyToHud();
		BlockRestrictorConfig.replaceData(this.cfg.copy());
		this.cfg = BlockRestrictorConfig.copyData();
		this.cfg.syncHudToLegacyFields();
	}

	private Checkbox checkbox(int x, int y, String text, boolean selected, ValueConsumer cb) {
		return Checkbox.builder(Component.literal(text), this.font)
				.pos(x, y)
				.selected(selected)
				.onValueChange((box, value) -> cb.accept(value))
				.build();
	}

	@FunctionalInterface
	private interface ValueConsumer {
		void accept(boolean value);
	}

	private <T extends AbstractWidget> void addScrollWidget(T w) {
		this.addRenderableWidget(w);
		scrollWidgets.add(w);
		baseY.put(w, w.getY());
	}

	private void recomputeMaxScroll() {
		int contentBottom = 0;
		for (AbstractWidget w : scrollWidgets) {
			Integer by = baseY.get(w);
			if (by == null) continue;
			contentBottom = Math.max(contentBottom, by + w.getHeight());
		}

		int visibleHeight = this.height - BOTTOM_PADDING;
		maxScroll = Math.max(0, contentBottom - visibleHeight);

		if (scrollOffset > maxScroll) scrollOffset = maxScroll;
		if (scrollOffset < 0) scrollOffset = 0;
	}

	private void applyScroll() {
		for (AbstractWidget w : scrollWidgets) {
			Integer by = baseY.get(w);
			if (by == null) continue;
			w.setY(by - scrollOffset);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (maxScroll <= 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);

		if (mouseY < TOP_PADDING || mouseY > (this.height - 35)) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}

		scrollOffset -= (int) (scrollY * SCROLL_SPEED_PX);
		if (scrollOffset < 0) scrollOffset = 0;
		if (scrollOffset > maxScroll) scrollOffset = maxScroll;

		applyScroll();
		return true;
	}

	@Override
	public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
		gfx.fill(0, 0, this.width, this.height, 0xAA000000);
		super.render(gfx, mouseX, mouseY, partialTick);

		int cx = this.width / 2;
		gfx.drawCenteredString(this.font, "Blockrestrictor - Overlay", cx, 8, 0xFFFFFFFF);

		drawScrollbar(gfx);
	}

	private void drawScrollbar(GuiGraphics gfx) {
		if (maxScroll <= 0) return;

		int barX = this.width - 8;
		int top = TOP_PADDING;
		int bottom = this.height - BOTTOM_PADDING + 10;

		int trackH = Math.max(1, bottom - top);

		gfx.fill(barX, top, barX + 3, bottom, 0x55000000);

		float ratio = (float) (this.height - BOTTOM_PADDING) / (float) (this.height - BOTTOM_PADDING + maxScroll);
		int thumbH = Math.max(18, (int) (trackH * ratio));

		float t = (maxScroll <= 0) ? 0.0f : (scrollOffset / (float) maxScroll);
		int thumbY = top + (int) ((trackH - thumbH) * t);

		gfx.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xAAFFFFFF);
	}

	@Override
	public void onClose() {
		saveConfig();

		if (this.parent instanceof BlockRestrictorScreen blockScreen) {
			blockScreen.refreshFromChild();
		}

		Minecraft.getInstance().setScreen(parent);
	}

	private static final class SectionLabel extends AbstractWidget {
		private final Font font;

		SectionLabel(int x, int y, int w, String text, Font font) {
			super(x, y, w, 12, Component.literal(text));
			this.font = font;
			this.active = false;
			this.visible = true;
		}

		@Override
		protected void renderWidget(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
			gfx.drawString(font, this.getMessage(), this.getX(), this.getY(), 0xFFFFFFFF, true);
			int lineY = this.getY() + 10;
			gfx.fill(this.getX(), lineY, this.getX() + this.getWidth(), lineY + 1, 0x33FFFFFF);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput narration) {}
	}

	private interface ColorSupplier {
		int get();
	}

	private static final class ColorPreviewWidget extends AbstractWidget {
		private final ColorSupplier supplier;

		ColorPreviewWidget(int x, int y, int w, int h, ColorSupplier supplier) {
			super(x, y, w, h, Component.empty());
			this.supplier = supplier;
		}

		@Override
		protected void renderWidget(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
			int col = (supplier.get() | 0xFF000000);
			gfx.fill(getX() - 1, getY() - 1, getX() + getWidth() + 1, getY() + getHeight() + 1, 0xFF000000);
			gfx.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), col);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput narration) {}
	}

	private static final class BgPreviewWidget extends AbstractWidget {
		private final ConfigData cfg;

		BgPreviewWidget(int x, int y, int w, int h, ConfigData cfg) {
			super(x, y, w, h, Component.empty());
			this.cfg = cfg;
		}

		@Override
		protected void renderWidget(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
			int bg = ((cfg.overlayBackgroundAlpha & 0xFF) << 24) | (cfg.overlayBackgroundColor & 0xFFFFFF);
			gfx.fill(getX() - 1, getY() - 1, getX() + getWidth() + 1, getY() + getHeight() + 1, 0xFF000000);
			gfx.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput narration) {}
	}

	private static final class TextScaleSlider extends AbstractSliderButton {
		private final ConfigData cfg;

		TextScaleSlider(int x, int y, int w, int h, ConfigData cfg) {
			super(x, y, w, h, Component.empty(), 0.5);
			this.cfg = cfg;
			syncFromConfig();
		}

		void syncFromConfig() {
			float sc = cfg.overlayTextScale;
			sc = Math.max(0.5f, Math.min(2.0f, sc));
			this.value = (sc - 0.5f) / 1.5f;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			float sc = (float) (0.5f + (this.value * 1.5f));
			int pct = Math.round(sc * 100.0f);
			this.setMessage(Component.literal("Textgröße: " + pct + "%"));
		}

		@Override
		protected void applyValue() {
			float sc = (float) (0.5f + (this.value * 1.5f));
			sc = Math.max(0.5f, Math.min(2.0f, sc));
			cfg.overlayTextScale = sc;
			persist(cfg);
		}
	}

	private enum ColorAxis { R, G, B }

	private static final class TextColorSlider extends AbstractSliderButton {
		private final ConfigData cfg;
		private final ColorAxis axis;

		TextColorSlider(int x, int y, int w, int h, ConfigData cfg, ColorAxis axis) {
			super(x, y, w, h, Component.empty(), 0.0);
			this.cfg = cfg;
			this.axis = axis;
			syncFromConfig();
		}

		void syncFromConfig() {
			int c = cfg.overlayTextColor | 0xFF000000;
			int v = switch (axis) {
				case R -> (c >> 16) & 0xFF;
				case G -> (c >> 8) & 0xFF;
				case B -> c & 0xFF;
			};
			this.value = v / 255.0;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			int v = (int) Math.round(this.value * 255.0);
			v = Math.max(0, Math.min(255, v));
			this.setMessage(Component.literal("Text " + axis.name() + ": " + v));
		}

		@Override
		protected void applyValue() {
			int v = (int) Math.round(this.value * 255.0);
			v = Math.max(0, Math.min(255, v));

			int c = cfg.overlayTextColor | 0xFF000000;
			int r = (c >> 16) & 0xFF;
			int g = (c >> 8) & 0xFF;
			int b = c & 0xFF;

			switch (axis) {
				case R -> r = v;
				case G -> g = v;
				case B -> b = v;
			}

			cfg.overlayTextColor = (0xFF << 24) | (r << 16) | (g << 8) | b;
			persist(cfg);
		}
	}

	private static final class BgAlphaSlider extends AbstractSliderButton {
		private final ConfigData cfg;

		BgAlphaSlider(int x, int y, int w, int h, ConfigData cfg) {
			super(x, y, w, h, Component.empty(), 0.0);
			this.cfg = cfg;
			syncFromConfig();
		}

		void syncFromConfig() {
			int a = Math.max(0, Math.min(255, cfg.overlayBackgroundAlpha));
			this.value = a / 255.0;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			int a = (int) Math.round(this.value * 255.0);
			a = Math.max(0, Math.min(255, a));
			this.setMessage(Component.literal("Alpha: " + a));
		}

		@Override
		protected void applyValue() {
			int a = (int) Math.round(this.value * 255.0);
			a = Math.max(0, Math.min(255, a));
			cfg.overlayBackgroundAlpha = a;
			persist(cfg);
		}
	}

	private enum BgAxis { R, G, B }

	private static final class BgColorSlider extends AbstractSliderButton {
		private final ConfigData cfg;
		private final BgAxis axis;

		BgColorSlider(int x, int y, int w, int h, ConfigData cfg, BgAxis axis) {
			super(x, y, w, h, Component.empty(), 0.0);
			this.cfg = cfg;
			this.axis = axis;
			syncFromConfig();
		}

		void syncFromConfig() {
			int rgb = cfg.overlayBackgroundColor & 0xFFFFFF;
			int v = switch (axis) {
				case R -> (rgb >> 16) & 0xFF;
				case G -> (rgb >> 8) & 0xFF;
				case B -> rgb & 0xFF;
			};
			this.value = v / 255.0;
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			int v = (int) Math.round(this.value * 255.0);
			v = Math.max(0, Math.min(255, v));
			this.setMessage(Component.literal("BG " + axis.name() + ": " + v));
		}

		@Override
		protected void applyValue() {
			int v = (int) Math.round(this.value * 255.0);
			v = Math.max(0, Math.min(255, v));

			int rgb = cfg.overlayBackgroundColor & 0xFFFFFF;
			int r = (rgb >> 16) & 0xFF;
			int g = (rgb >> 8) & 0xFF;
			int b = rgb & 0xFF;

			switch (axis) {
				case R -> r = v;
				case G -> g = v;
				case B -> b = v;
			}

			cfg.overlayBackgroundColor = (r << 16) | (g << 8) | b;
			persist(cfg);
		}
	}

	@Override
	public void renderBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
		gfx.fill(0, 0, this.width, this.height, 0xAA000000);
	}

	private static void persist(ConfigData cfg) {
		cfg.syncLegacyToHud();
		BlockRestrictorConfig.replaceData(cfg.copy());
	}

	public void refreshFromChild() {
		this.cfg = BlockRestrictorConfig.copyData();
		this.cfg.syncHudToLegacyFields();
		this.init(this.width, this.height);
	}
}