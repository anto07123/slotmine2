package com.draxcraft.staff.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Botón plano con estilos, casilla toggle, chip a la izquierda y texto a la derecha. */
public class FlatButton extends ButtonWidget {
    public enum Style { NORMAL, PRIMARY, SUCCESS, DANGER, TAB, ROW }

    private Style style = Style.NORMAL;
    private boolean on, toggle;
    private String tag, right;
    private int tagColor = Theme.MUTED;

    public FlatButton(int x, int y, int w, int h, String label, Runnable r) {
        super(x, y, w, h, Text.literal(label), b -> r.run(), DEFAULT_NARRATION_SUPPLIER);
    }

    public FlatButton style(Style s) { this.style = s; return this; }
    public FlatButton on(boolean v) { this.on = v; return this; }
    public FlatButton toggle(boolean state) { this.toggle = true; this.on = state; return this; }
    public FlatButton tag(String t, int col) { this.tag = t; this.tagColor = col; return this; }
    public FlatButton right(String r) { this.right = r; return this; }
    public FlatButton enabled(boolean v) { this.active = v; return this; }

    @Override
    public void renderWidget(DrawContext c, int mx, int my, float delta) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hov = active && mx >= x && mx < x + w && my >= y && my < y + h;
        int bg, bd, fg;
        switch (style) {
            case PRIMARY -> { bg = hov ? 0xFFF05A5F : Theme.ACCENT; bd = bg; fg = 0xFFFFFFFF; }
            case SUCCESS -> { bg = hov ? 0xFF6EEBA0 : Theme.GREEN; bd = bg; fg = 0xFF08150C; }
            case DANGER -> { bg = hov ? 0xFFFA8A8A : Theme.RED; bd = bg; fg = 0xFF1A0808; }
            case TAB -> { bg = on ? 0xFF2A1A1F : hov ? Theme.CARD2 : Theme.SIDEBAR; bd = bg; fg = on ? Theme.TEXT : Theme.MUTED; }
            case ROW -> { bg = on ? 0xFF2A1A1F : hov ? Theme.CARD2 : 0xFF1A1D25; bd = on ? Theme.ACCENT : 0xFF222733; fg = on ? Theme.TEXT : 0xFFC4C8D4; }
            default -> { bg = hov ? 0xFF2B3040 : 0xFF222733; bd = hov ? 0xFF3A4156 : Theme.BORDER; fg = Theme.TEXT; }
        }
        if (!active) { bg = 0xFF15171D; bd = 0xFF1E2129; fg = Theme.FAINT; }
        Theme.panel(c, x, y, w, h, bg, bd);
        if (style == Style.TAB && on) c.fill(x, y + 3, x + 2, y + h - 3, Theme.ACCENT);

        int ty = y + (h - 8) / 2;
        int start = x + 7;
        if (toggle) {
            int by = y + (h - 8) / 2;
            Theme.panel(c, x + 5, by, 8, 8, on ? Theme.GREEN : 0xFF0F1116, on ? Theme.GREEN : Theme.BORDER);
            start = x + 17;
        } else if (tag != null) {
            int cw = Theme.chip(c, tr, tag, x + 4, y + (h - 11) / 2, active ? tagColor : Theme.FAINT);
            start = x + 4 + cw + 6;
        }
        int rw = right == null ? 0 : tr.getWidth(right) + 6;
        String s = getMessage().getString();
        boolean centered = !toggle && tag == null && style != Style.ROW;
        if (centered) {
            s = tr.trimToWidth(s, w - 8);
            c.drawText(tr, s, x + (w - tr.getWidth(s)) / 2, ty, fg, false);
        } else {
            s = tr.trimToWidth(s, w - (start - x) - rw - 4);
            c.drawText(tr, s, start, ty, fg, false);
        }
        if (right != null) c.drawText(tr, right, x + w - rw, ty, Theme.FAINT, false);
    }
}
