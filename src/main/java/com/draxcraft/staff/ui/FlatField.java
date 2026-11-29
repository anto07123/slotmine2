package com.draxcraft.staff.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Campo de texto con fondo propio; resalta el borde al enfocarse. */
public class FlatField extends TextFieldWidget {
    private final int ox, oy, ow, oh;

    public FlatField(TextRenderer tr, int x, int y, int w, int h, String hint) {
        super(tr, x + 6, y + (h - 8) / 2, w - 12, h - (h - 8) / 2, Text.literal(hint));
        ox = x; oy = y; ow = w; oh = h;
        setDrawsBackground(false);
        setPlaceholder(Text.literal(hint));
        setEditableColor(Theme.TEXT);
    }

    @Override
    public void renderWidget(DrawContext c, int mx, int my, float delta) {
        Theme.panel(c, ox, oy, ow, oh, active ? 0xFF0F1116 : 0xFF13151B, isFocused() ? Theme.ACCENT : Theme.BORDER);
        super.renderWidget(c, mx, my, delta);
    }
}
