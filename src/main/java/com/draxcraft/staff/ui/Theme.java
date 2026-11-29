package com.draxcraft.staff.ui;

import com.draxcraft.staff.model.Rank;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Paleta y primitivas de dibujo (esquinas redondeadas "falsas", chips, texto). */
public final class Theme {
    private Theme() {}

    public static final int DIM = 0xB4000000, WINDOW = 0xFF0E1015, SIDEBAR = 0xFF12141A,
        CARD = 0xFF171A21, CARD2 = 0xFF1D212B, BORDER = 0xFF2A2F3C,
        TEXT = 0xFFE6E8EF, MUTED = 0xFF8B91A3, FAINT = 0xFF565C6E,
        ACCENT = 0xFFE5484D, GREEN = 0xFF4ADE80, BLUE = 0xFF60A5FA, ORANGE = 0xFFFB923C,
        YELLOW = 0xFFFACC15, RED = 0xFFF87171, PURPLE = 0xFFC084FC;

    /** Rectángulo con esquinas cortadas (sin solapar, válido con alfa). */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 1, y, x + w - 1, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    public static void panel(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        rrect(c, x, y, w, h, border);
        rrect(c, x + 1, y + 1, w - 2, h - 2, fill);
    }

    public static void card(DrawContext c, int x, int y, int w, int h) { panel(c, x, y, w, h, CARD, BORDER); }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int col) { c.drawText(tr, s, x, y, col, false); }

    public static void textR(DrawContext c, TextRenderer tr, String s, int rx, int y, int col) { c.drawText(tr, s, rx - tr.getWidth(s), y, col, false); }

    public static void textC(DrawContext c, TextRenderer tr, String s, int cx, int y, int col) { c.drawText(tr, s, cx - tr.getWidth(s) / 2, y, col, false); }

    /** Etiqueta pequeña tintada. Devuelve su anchura. */
    public static int chip(DrawContext c, TextRenderer tr, String s, int x, int y, int col) {
        int w = tr.getWidth(s) + 8;
        rrect(c, x, y, w, 11, (col & 0x00FFFFFF) | 0x40000000);
        c.drawText(tr, s, x + 4, y + 2, col, false);
        return w;
    }

    /** Texto con salto de línea; se detiene al llegar a maxY. Devuelve la Y final. */
    public static int wrap(DrawContext c, TextRenderer tr, String s, int x, int y, int w, int col, int maxY) {
        for (OrderedText l : tr.wrapLines(Text.literal(s), w)) {
            if (y + 8 > maxY) break;
            c.drawText(tr, l, x, y, col, false);
            y += 10;
        }
        return y;
    }

    public static int rankColor(Rank r) {
        return switch (r) { case HELPER -> GREEN; case MOD -> BLUE; case ADMIN -> ORANGE; case MANAGER -> RED; };
    }

    public static int kindColor(String kind) {
        return switch (kind) {
            case "BAN" -> RED; case "MUTE" -> ORANGE; case "WARN" -> YELLOW; case "SOLICITUD" -> YELLOW;
            case "REVISION" -> BLUE; case "INVESTIGACION" -> PURPLE; default -> ACCENT;
        };
    }

    /** Quita emojis (la fuente de Minecraft no los dibuja). El portapapeles conserva el original. */
    public static String clean(String s) {
        return s.replaceAll("[\\x{1F000}-\\x{1FFFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}]", "").replaceAll(" +", " ").trim();
    }
}
