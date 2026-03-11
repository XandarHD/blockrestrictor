package de.xandarhd.gui;

import de.xandarhd.config.BlockRestrictorConfig;
import de.xandarhd.config.BlockRestrictorConfig.ConfigData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class BlockRestrictorOverlayLayoutScreen extends Screen {

	private final Screen parent;

	private boolean dragging = false;
	private boolean resizing = false;

	private Handle activeHandle = Handle.NONE;

	private static final int MIN_W_PX = 160;
	private static final int MIN_H_PX = 90;

	private static final int HANDLE_SIZE = 4;
	private static final int HANDLE_HIT = 8;

	public BlockRestrictorOverlayLayoutScreen(Screen parent) {
		super(Component.literal("Blockrestrictor Layout"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y = this.height - 52;

		Button btnReset = Button.builder(
				Component.literal("Layout Reset"),
				b -> {
					ConfigData cfg = BlockRestrictorConfig.copyData();
					cfg.overlayX = 0.70;
					cfg.overlayY = 0.18;
					cfg.overlayW = 0.28;
					cfg.overlayH = 0.22;
					cfg.syncLegacyToHud();
					BlockRestrictorConfig.replaceData(cfg);
				}
		).bounds(cx - 110, y, 220, 20).build();
		addRenderableWidget(btnReset);

		y += 24;

		Button btnBack = Button.builder(
				Component.literal("Zurück"),
				b -> onClose()
		).bounds(cx - 110, y, 220, 20).build();
		addRenderableWidget(btnBack);
	}

	@Override
	public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
		gg.fill(0, 0, this.width, this.height, 0xAA000000);
		super.render(gg, mouseX, mouseY, partialTick);

		Font font = this.font;

		gg.drawCenteredString(font, "Blockrestrictor - Position / Größe einstellen", this.width / 2, 8, 0xFFFFFF);
		gg.drawCenteredString(font, "Ziehen = bewegen | Rand/Ecken ziehen = Größe ändern", this.width / 2, 20, 0xD0D0D0);

		ConfigData cfg = BlockRestrictorConfig.copyData();

		Rect r = rectFromConfig(cfg, this.width, this.height);

		int alpha = clamp(cfg.overlayBackgroundAlpha, 0, 255);
		int bg = (alpha << 24) | (cfg.overlayBackgroundColor & 0xFFFFFF);
		int textCol = cfg.overlayTextColor | 0xFF000000;

		if (alpha > 0) {
			int a = Math.max(0, Math.min(255, alpha));
			int borderAlpha = Math.min(a, 80);
			int border = (borderAlpha << 24) | 0x000000;

			gg.fill(r.x - 1, r.y - 1, r.x + r.w + 1, r.y + r.h + 1, border);
			gg.fill(r.x, r.y, r.x + r.w, r.y + r.h, bg);
		} else {
			gg.fill(r.x - 1, r.y - 1, r.x + r.w + 1, r.y + r.h + 1, 0x66FFFFFF);
		}

		drawBorder(gg, r.x, r.y, r.w, r.h, 0xFFFFFFFF);

		drawHandle(gg, r.x, r.y);
		drawHandle(gg, r.x + r.w, r.y);
		drawHandle(gg, r.x, r.y + r.h);
		drawHandle(gg, r.x + r.w, r.y + r.h);

		drawHandle(gg, r.x + r.w / 2, r.y);
		drawHandle(gg, r.x + r.w / 2, r.y + r.h);
		drawHandle(gg, r.x, r.y + r.h / 2);
		drawHandle(gg, r.x + r.w, r.y + r.h / 2);

		gg.drawString(font, "Blockrestrictor", r.x + 6, r.y + 6, textCol, true);
		gg.drawString(font, "Status: Aktiv", r.x + 6, r.y + 18, textCol, false);
		gg.drawString(font, "Modus: Erlaubnisliste", r.x + 6, r.y + 30, textCol, false);
		gg.drawString(font, "Listen: Standard", r.x + 6, r.y + 42, textCol, false);

		String info = String.format("X=%.3f  Y=%.3f  W=%.3f  H=%.3f",
				cfg.overlayX, cfg.overlayY, cfg.overlayW, cfg.overlayH);
		gg.drawCenteredString(font, info, this.width / 2, this.height - 78, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (e.button() != 0) return super.mouseClicked(e, doubleClick);

		ConfigData cfg = BlockRestrictorConfig.copyData();
		Rect r = rectFromConfig(cfg, this.width, this.height);

		double mx = e.x();
		double my = e.y();

		activeHandle = detectHandle(r, mx, my);

		if (activeHandle != Handle.NONE) {
			resizing = (activeHandle != Handle.MOVE);
			dragging = (activeHandle == Handle.MOVE);
			return true;
		}

		if (inside(r, mx, my)) {
			activeHandle = Handle.MOVE;
			dragging = true;
			resizing = false;
			return true;
		}

		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging && !resizing) return super.mouseDragged(e, dx, dy);

		ConfigData cfg = BlockRestrictorConfig.copyData();

		int sw = this.width;
		int sh = this.height;

		double dxf = dx / (double) sw;
		double dyf = dy / (double) sh;

		double x = cfg.overlayX;
		double y = cfg.overlayY;
		double w = cfg.overlayW;
		double h = cfg.overlayH;

		if (activeHandle == Handle.MOVE) {
			x += dxf;
			y += dyf;
		} else {
			if (activeHandle.left) {
				x += dxf;
				w -= dxf;
			}
			if (activeHandle.right) {
				w += dxf;
			}
			if (activeHandle.top) {
				y += dyf;
				h -= dyf;
			}
			if (activeHandle.bottom) {
				h += dyf;
			}
		}

		double minW = MIN_W_PX / (double) sw;
		double minH = MIN_H_PX / (double) sh;
		if (w < minW) w = minW;
		if (h < minH) h = minH;

		if (x < 0) x = 0;
		if (y < 0) y = 0;
		if (x + w > 1.0) x = 1.0 - w;
		if (y + h > 1.0) y = 1.0 - h;

		cfg.overlayX = clamp01(x);
		cfg.overlayY = clamp01(y);
		cfg.overlayW = clamp01(w);
		cfg.overlayH = clamp01(h);
		cfg.syncLegacyToHud();
		BlockRestrictorConfig.replaceData(cfg);

		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging || resizing) {
			dragging = false;
			resizing = false;
			activeHandle = Handle.NONE;
			return true;
		}
		return super.mouseReleased(e);
	}

	private static Rect rectFromConfig(ConfigData cfg, int sw, int sh) {
		int w = (int) Math.round(cfg.overlayW * sw);
		int h = (int) Math.round(cfg.overlayH * sh);

		w = Math.max(MIN_W_PX, Math.min(sw, w));
		h = Math.max(MIN_H_PX, Math.min(sh, h));

		int x = (int) Math.round(cfg.overlayX * sw);
		int y = (int) Math.round(cfg.overlayY * sh);

		x = Math.max(0, Math.min(sw - w, x));
		y = Math.max(0, Math.min(sh - h, y));

		return new Rect(x, y, w, h);
	}

	private static void drawBorder(GuiGraphics gg, int x, int y, int w, int h, int col) {
		gg.fill(x, y, x + w, y + 1, col);
		gg.fill(x, y + h - 1, x + w, y + h, col);
		gg.fill(x, y, x + 1, y + h, col);
		gg.fill(x + w - 1, y, x + w, y + h, col);
	}

	private static void drawHandle(GuiGraphics gg, int x, int y) {
		int s = HANDLE_SIZE;
		gg.fill(x - s, y - s, x + s, y + s, 0xFFFFFFFF);
	}

	private static boolean inside(Rect r, double mx, double my) {
		return mx >= r.x && mx <= (r.x + r.w) && my >= r.y && my <= (r.y + r.h);
	}

	private static Handle detectHandle(Rect r, double mx, double my) {
		Point tl = new Point(r.x, r.y);
		Point tr = new Point(r.x + r.w, r.y);
		Point bl = new Point(r.x, r.y + r.h);
		Point br = new Point(r.x + r.w, r.y + r.h);

		Point t = new Point(r.x + r.w / 2, r.y);
		Point b = new Point(r.x + r.w / 2, r.y + r.h);
		Point l = new Point(r.x, r.y + r.h / 2);
		Point rr = new Point(r.x + r.w, r.y + r.h / 2);

		if (hit(mx, my, tl)) return Handle.TL;
		if (hit(mx, my, tr)) return Handle.TR;
		if (hit(mx, my, bl)) return Handle.BL;
		if (hit(mx, my, br)) return Handle.BR;

		if (hit(mx, my, t)) return Handle.T;
		if (hit(mx, my, b)) return Handle.B;
		if (hit(mx, my, l)) return Handle.L;
		if (hit(mx, my, rr)) return Handle.R;

		return Handle.NONE;
	}

	private static boolean hit(double mx, double my, Point p) {
		return Math.abs(mx - p.x) <= HANDLE_HIT && Math.abs(my - p.y) <= HANDLE_HIT;
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	private static double clamp01(double v) {
		if (v < 0) return 0;
		if (v > 1) return 1;
		return v;
	}

	private record Rect(int x, int y, int w, int h) {}
	private record Point(int x, int y) {}

	private enum Handle {
		NONE(false,false,false,false),
		MOVE(false,false,false,false),

		L(true,false,false,false),
		R(false,true,false,false),
		T(false,false,true,false),
		B(false,false,false,true),

		TL(true,false,true,false),
		TR(false,true,true,false),
		BL(true,false,false,true),
		BR(false,true,false,true);

		final boolean left;
		final boolean right;
		final boolean top;
		final boolean bottom;

		Handle(boolean left, boolean right, boolean top, boolean bottom) {
			this.left = left;
			this.right = right;
			this.top = top;
			this.bottom = bottom;
		}
	}

	@Override
	public void onClose() {
		if (this.parent instanceof BlockRestrictorOverlayConfigScreen overlayConfigScreen) {
			overlayConfigScreen.refreshFromChild();
		}
		Minecraft.getInstance().setScreen(parent);
	}
}