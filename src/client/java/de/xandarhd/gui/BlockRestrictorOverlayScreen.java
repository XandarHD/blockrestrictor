package de.xandarhd.gui;

import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.config.BlockRestrictorConfig.ConfigData;
import de.xandarhd.config.BlockRestrictorConfig.HudSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

public class BlockRestrictorOverlayScreen extends Screen {
    private static final int OUTER = 14;
    private static final int ROW_HEIGHT = 24;

    private final BlockRestrictorScreen parent;
    private final ConfigData configData;
    private HudSettings hud;

    private int scrollOffset = 0;
    private int maxScroll = 0;
    private int previewX;
    private int previewY;
    private int previewWidth;
    private int previewHeight;

    public BlockRestrictorOverlayScreen(Component title, BlockRestrictorScreen parent, ConfigData configData) {
        super(title);
        this.parent = parent;
        this.configData = configData;
        this.hud = configData.hud == null ? HudSettings.createDefault() : configData.hud;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.hud = this.configData.hud == null ? HudSettings.createDefault() : this.configData.hud;
        this.hud.normalizeLegacy();

        int usableWidth = this.width - OUTER * 2;
        boolean wide = this.width >= 720;
        int columnGap = 10;
        int columnWidth = wide ? (usableWidth - columnGap) / 2 : usableWidth;
        int leftX = OUTER;
        int rightX = leftX + columnWidth + columnGap;

        this.previewWidth = Math.min(usableWidth, 340);
        this.previewHeight = Math.min(112, Math.max(78, this.height / 5));
        this.previewX = (this.width - this.previewWidth) / 2;
        this.previewY = 36;

        int y = this.previewY + this.previewHeight + 18 - this.scrollOffset;

        if (wide) {
            final int rowY = y;
            addIfVisible(Button.builder(getHudToggleLabel(), button -> {
                this.hud.enabled = !this.hud.enabled;
                save();
                refresh();
            }).bounds(leftX, rowY, columnWidth, 20).build(), rowY);
            addIfVisible(Button.builder(Component.literal("Layout bearbeiten"), button -> openLayout()).bounds(rightX, rowY, columnWidth, 20).build(), rowY);
            y += ROW_HEIGHT;

            final int rowY2 = y;
            addIfVisible(Button.builder(Component.literal("Zurücksetzen"), button -> {
                this.configData.hud = HudSettings.createDefault();
                this.hud = this.configData.hud;
                save();
                refresh();
            }).bounds(leftX, rowY2, columnWidth, 20).build(), rowY2);
            addIfVisible(Button.builder(Component.literal("Fertig"), button -> onClose()).bounds(rightX, rowY2, columnWidth, 20).build(), rowY2);
            y += ROW_HEIGHT;

            y = addWideSliderRow(y,
                    new DoubleValueSlider(leftX, y, columnWidth, 20, "Textgröße", 0.5D, 2.0D, this.hud.textScale, value -> {
                        this.hud.textScale = (float) value;
                        save();
                    }),
                    new IntValueSlider(rightX, y, columnWidth, 20, "BG Alpha", 0, 255, this.hud.backgroundAlpha, value -> {
                        this.hud.backgroundAlpha = value;
                        save();
                    }));

            y = addWideSliderRow(y,
                    new IntValueSlider(leftX, y, columnWidth, 20, "Text R", 0, 255, (this.hud.textColor >>> 16) & 0xFF, value -> {
                        this.hud.textColor = (this.hud.textColor & 0x00FFFF) | (value << 16);
                        save();
                    }),
                    new IntValueSlider(rightX, y, columnWidth, 20, "Text G", 0, 255, (this.hud.textColor >>> 8) & 0xFF, value -> {
                        this.hud.textColor = (this.hud.textColor & 0xFF00FF) | (value << 8);
                        save();
                    }));

            y = addWideSliderRow(y,
                    new IntValueSlider(leftX, y, columnWidth, 20, "Text B", 0, 255, this.hud.textColor & 0xFF, value -> {
                        this.hud.textColor = (this.hud.textColor & 0xFFFF00) | value;
                        save();
                    }),
                    new IntValueSlider(rightX, y, columnWidth, 20, "BG R", 0, 255, (this.hud.backgroundColor >>> 16) & 0xFF, value -> {
                        this.hud.backgroundColor = (this.hud.backgroundColor & 0x00FFFF) | (value << 16);
                        save();
                    }));

            y = addWideSliderRow(y,
                    new IntValueSlider(leftX, y, columnWidth, 20, "BG G", 0, 255, (this.hud.backgroundColor >>> 8) & 0xFF, value -> {
                        this.hud.backgroundColor = (this.hud.backgroundColor & 0xFF00FF) | (value << 8);
                        save();
                    }),
                    new IntValueSlider(rightX, y, columnWidth, 20, "BG B", 0, 255, this.hud.backgroundColor & 0xFF, value -> {
                        this.hud.backgroundColor = (this.hud.backgroundColor & 0xFFFF00) | value;
                        save();
                    }));
        } else {
            y = addNarrowButton(y, leftX, usableWidth, getHudToggleLabel(), () -> {
                this.hud.enabled = !this.hud.enabled;
                save();
                refresh();
            });
            y = addNarrowButton(y, leftX, usableWidth, Component.literal("Layout bearbeiten"), this::openLayout);
            y = addNarrowButton(y, leftX, usableWidth, Component.literal("Zurücksetzen"), () -> {
                this.configData.hud = HudSettings.createDefault();
                this.hud = this.configData.hud;
                save();
                refresh();
            });
            y = addNarrowButton(y, leftX, usableWidth, Component.literal("Fertig"), this::onClose);

            y = addNarrowSlider(y, new DoubleValueSlider(leftX, y, usableWidth, 20, "Textgröße", 0.5D, 2.0D, this.hud.textScale, value -> {
                this.hud.textScale = (float) value;
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "BG Alpha", 0, 255, this.hud.backgroundAlpha, value -> {
                this.hud.backgroundAlpha = value;
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "Text R", 0, 255, (this.hud.textColor >>> 16) & 0xFF, value -> {
                this.hud.textColor = (this.hud.textColor & 0x00FFFF) | (value << 16);
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "Text G", 0, 255, (this.hud.textColor >>> 8) & 0xFF, value -> {
                this.hud.textColor = (this.hud.textColor & 0xFF00FF) | (value << 8);
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "Text B", 0, 255, this.hud.textColor & 0xFF, value -> {
                this.hud.textColor = (this.hud.textColor & 0xFFFF00) | value;
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "BG R", 0, 255, (this.hud.backgroundColor >>> 16) & 0xFF, value -> {
                this.hud.backgroundColor = (this.hud.backgroundColor & 0x00FFFF) | (value << 16);
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "BG G", 0, 255, (this.hud.backgroundColor >>> 8) & 0xFF, value -> {
                this.hud.backgroundColor = (this.hud.backgroundColor & 0xFF00FF) | (value << 8);
                save();
            }));
            y = addNarrowSlider(y, new IntValueSlider(leftX, y, usableWidth, 20, "BG B", 0, 255, this.hud.backgroundColor & 0xFF, value -> {
                this.hud.backgroundColor = (this.hud.backgroundColor & 0xFFFF00) | value;
                save();
            }));
        }

        int visibleBottom = this.height - 34;
        int contentBottom = y + this.scrollOffset + 8;
        this.maxScroll = Math.max(0, contentBottom - visibleBottom);
        this.scrollOffset = clampInt(this.scrollOffset, 0, this.maxScroll);
    }

    private int addWideSliderRow(int y, AbstractWidget left, AbstractWidget right) {
        addIfVisible(left, y);
        addIfVisible(right, y);
        return y + ROW_HEIGHT;
    }

    private int addNarrowButton(int y, int x, int width, Component text, Runnable action) {
        final int rowY = y;
        addIfVisible(Button.builder(text, button -> action.run()).bounds(x, rowY, width, 20).build(), rowY);
        return y + ROW_HEIGHT;
    }

    private int addNarrowSlider(int y, AbstractWidget widget) {
        addIfVisible(widget, y);
        return y + ROW_HEIGHT;
    }

    private void addIfVisible(AbstractWidget widget, int y) {
        if (y + 20 >= this.previewY && y <= this.height - 30) {
            this.addRenderableWidget(widget);
        }
    }

    private void openLayout() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(new BlockRestrictorOverlayLayoutScreen(this));
        }
    }

    private Component getHudToggleLabel() {
        return Component.literal("Overlay: " + (this.hud.enabled ? "AN" : "AUS"));
    }

    private void save() {
        this.hud.normalizeLegacy();
        this.configData.hud = this.hud;
        this.configData.syncHudToLegacyFields();
        BlockRestrictorConfig.replaceData(this.configData.copy());
    }

    private void refresh() {
        this.init(this.width, this.height);
    }

    public void refreshFromChild() {
        ConfigData updated = BlockRestrictorConfig.copyData();
        this.hud = updated.hud == null ? HudSettings.createDefault() : updated.hud;
        refresh();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.maxScroll <= 0) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        int direction = 0;
        if (verticalAmount < 0) direction = 18;
        if (verticalAmount > 0) direction = -18;
        if (direction == 0) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }
        int next = clampInt(this.scrollOffset + direction, 0, this.maxScroll);
        if (next != this.scrollOffset) {
            this.scrollOffset = next;
            refresh();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xAA000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal("Overlay an/aus, Layout, Farben und Textgröße"), this.width / 2, 28, 0xA0D8FF);
        BlockRestrictorHudRenderer.drawBorder(graphics, this.previewX, this.previewY, this.previewWidth, this.previewHeight, 0xFF606060);
        graphics.fill(this.previewX, this.previewY, this.previewX + this.previewWidth, this.previewY + this.previewHeight, 0x60101010);
        BlockRestrictorHudRenderer.renderOverlayInArea(
                graphics,
                this.font,
                this.previewX,
                this.previewY,
                this.previewWidth,
                this.previewHeight,
                createPreviewConfig(),
                true
        );
        if (this.maxScroll > 0) {
            drawScrollbar(graphics);
        }
    }

    private ConfigData createPreviewConfig() {
        ConfigData preview = this.configData.copy();
        preview.hud = createPreviewHud();
        preview.syncHudToLegacyFields();
        return preview;
    }

    private HudSettings createPreviewHud() {
        HudSettings preview = this.hud.copy();
        preview.x = 0.03D;
        preview.y = 0.08D;
        preview.width = Math.min(0.92D, Math.max(0.40D, this.hud.width));
        preview.height = Math.min(0.70D, Math.max(0.30D, this.hud.height));
        preview.textScale = (float) Math.max(0.55D, Math.min(1.2D, this.hud.textScale));
        return preview;
    }

    private void drawScrollbar(GuiGraphics graphics) {
        int barX = this.width - 8;
        int top = this.previewY + this.previewHeight + 8;
        int bottom = this.height - 34;
        graphics.fill(barX, top, barX + 3, bottom, 0x50505050);
        int knobHeight = Math.max(18, (bottom - top) / 4);
        int travel = Math.max(1, (bottom - top) - knobHeight);
        int knobY = top + (int) ((this.scrollOffset / (double) Math.max(1, this.maxScroll)) * travel);
        graphics.fill(barX, knobY, barX + 3, knobY + knobHeight, 0xFF80B8FF);
    }

    @Override
    public void onClose() {
        save();
        this.parent.refreshFromChild();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class IntValueSlider extends AbstractSliderButton {
        private final String label;
        private final int min;
        private final int max;
        private final IntConsumer onChanged;

        private IntValueSlider(int x, int y, int width, int height, String label, int min, int max, int value, IntConsumer onChanged) {
            super(x, y, width, height, Component.empty(), valueToUnit(value, min, max));
            this.label = label;
            this.min = min;
            this.max = max;
            this.onChanged = onChanged;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(this.label + ": " + getIntValue()));
        }

        @Override
        protected void applyValue() {
            this.onChanged.accept(getIntValue());
            updateMessage();
        }

        private int getIntValue() {
            return (int) Math.round(this.min + (this.max - this.min) * this.value);
        }
    }

    private static final class DoubleValueSlider extends AbstractSliderButton {
        private final String label;
        private final double min;
        private final double max;
        private final DoubleConsumer onChanged;

        private DoubleValueSlider(int x, int y, int width, int height, String label, double min, double max, double value, DoubleConsumer onChanged) {
            super(x, y, width, height, Component.empty(), valueToUnit(value, min, max));
            this.label = label;
            this.min = min;
            this.max = max;
            this.onChanged = onChanged;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(this.label + ": " + String.format(Locale.ROOT, "%.2f", getDoubleValue())));
        }

        @Override
        protected void applyValue() {
            this.onChanged.accept(getDoubleValue());
            updateMessage();
        }

        private double getDoubleValue() {
            return this.min + (this.max - this.min) * this.value;
        }
    }

    private static double valueToUnit(double value, double min, double max) {
        if (max <= min) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, (value - min) / (max - min)));
    }
}
