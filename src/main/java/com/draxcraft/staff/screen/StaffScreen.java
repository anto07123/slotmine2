package com.draxcraft.staff.screen;

import com.draxcraft.staff.data.DataStore;
import com.draxcraft.staff.logic.Escalation;
import com.draxcraft.staff.logic.Templates;
import com.draxcraft.staff.model.HistoryEntry;
import com.draxcraft.staff.model.Offense;
import com.draxcraft.staff.model.Rank;
import com.draxcraft.staff.model.Suspect;
import com.draxcraft.staff.ui.FlatButton;
import com.draxcraft.staff.ui.FlatButton.Style;
import com.draxcraft.staff.ui.FlatField;
import com.draxcraft.staff.ui.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Panel principal: barra lateral con pestañas + área de contenido con tarjetas.
 * Todo se dibuja en render() (el fondo de vanilla está anulado); el estado es estático para persistir al cerrar.
 */
public class StaffScreen extends Screen {
    private static final String[] TABS = {"Sanciones", "Plantillas", "Investigación", "Staff", "Historial"};
    private static final String[] SUBS = {
        "Tabla oficial, reincidencia y permisos", "Evidencias, solicitudes y revisiones",
        "Dupes, cajas, combate y alts", "Jerarquía, warns internos y normas", "Registro de la sesión"};
    private static final String[] CHECKS = {"Hechos", "Pruebas", "Neutral"};
    private static final String[] NORMAS = {
        "/sc para todo lo interno; nada de sanciones en el chat global",
        "Comprueba los hechos y guarda pruebas antes de sancionar",
        "No ignores reportes ni tickets; mantén disponibilidad",
        "Mismo trato para todos; sin favorecer amigos ni abusar del rango",
        "No pertenecer a otro servidor siendo staff",
        "Duda de hacks: /freeze <jugador> (MOD+)"};
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault());

    // ---- estado persistente de la GUI
    private static int tab = 0;
    private static String toast = "";
    private static long toastUntil = 0;
    private static String sPlayer = "", sCustom = "";
    private static Offense.Kind sKind = Offense.Kind.MUTE;
    private static Offense sOffense = Offense.MUTE_5;
    private static boolean sEscalate = true;
    private static final boolean[] sCheck = new boolean[3];
    private static int tplType = 0;
    private static final String[] tplF = {"", "", "", ""};
    private static String suspName = "";
    private static Suspect cur;
    private static String warnName = "";
    private static String hQuery = "";
    private static int hPage = 0;

    // ---- geometría
    private int wx, wy, ww, wh, cx, cy, cw, ch;
    private static final int SIDE = 98;
    private FlatButton execBtn, regBtn;
    private int hCount, hPages;

    public StaffScreen() { super(Text.literal("DraxCraft Staff")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { DataStore.save(); }
    /** Anulado: el fondo (panel, blur) lo dibujamos nosotros en render(). */
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) { }

    private DataStore.Data d() { return DataStore.data; }
    private Rank rank() { return Rank.parse(d().rank); }
    private void toast(String s) { toast = s; toastUntil = System.currentTimeMillis() + 3000; }
    private void copy(String s) { if (client != null) client.keyboard.setClipboard(s); }
    private void sendCmd(String cmd) { if (client != null && client.player != null) client.player.networkHandler.sendChatCommand(cmd); }

    private final List<FlatButton> flats = new ArrayList<>();

    private FlatButton b(int x, int y, int w, int h, String label, Runnable r) {
        FlatButton fb = new FlatButton(x, y, w, h, label, r);
        addDrawableChild(fb.widget());
        flats.add(fb);
        return fb;
    }

    private FlatField f(int x, int y, int w, String hint, String val, Consumer<String> on, int max) {
        FlatField t = new FlatField(textRenderer, x, y, w, 16, hint);
        t.setMaxLength(max);
        t.setText(val);
        t.setChangedListener(on);
        return addDrawableChild(t);
    }

    // =================================================================== INIT
    @Override
    protected void init() {
        flats.clear();
        if ("Staff".equals(d().staffName) && client != null) d().staffName = client.getSession().getUsername();
        ww = Math.min(width - 12, 620);
        wh = Math.min(height - 12, 330);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        cx = wx + SIDE + 8;
        cy = wy + 38;
        cw = ww - SIDE - 16;
        ch = wh - 38 - 8;

        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            b(wx + 6, wy + 40 + i * 22, SIDE - 12, 20, TABS[i], () -> { tab = idx; clearAndInit(); }).style(Style.TAB).on(tab == i);
        }
        switch (tab) {
            case 0 -> initSanctions();
            case 1 -> initTemplates();
            case 2 -> initInvestigation();
            case 3 -> initStaff();
            default -> initHistory();
        }
    }

    // ---- Sanciones
    private void initSanctions() {
        int fw = cw / 3;
        f(cx, cy, fw, "Jugador", sPlayer, v -> sPlayer = v, 16);
        int sx = cx + fw + 6, sw = (cw - fw - 6 - 8) / 3, i = 0;
        for (Offense.Kind k : Offense.Kind.values()) {
            b(sx + i * (sw + 4), cy, sw, 16, k.label, () -> { sKind = k; sOffense = Offense.of(k).get(0); clearAndInit(); })
                .style(sKind == k ? Style.PRIMARY : Style.NORMAL);
            i++;
        }
        int by = cy + 22, lw = cw * 44 / 100, rx = cx + lw + 6, rw = cw - lw - 6, idx = 0;
        for (Offense o : Offense.of(sKind)) {
            b(cx + 4, by + 4 + idx * 18, lw - 8, 16, o.label, () -> { sOffense = o; clearAndInit(); })
                .style(Style.ROW).on(o == sOffense).tag(o.durText, Theme.kindColor(o.kind.name()));
            idx++;
        }
        int cb = (rw - 16) / 3;
        for (int j = 0; j < 3; j++) {
            final int jj = j;
            b(rx + 4 + j * (cb + 4), by + 76, cb, 16, CHECKS[j], () -> { sCheck[jj] = !sCheck[jj]; clearAndInit(); }).toggle(sCheck[j]);
        }
        int mw = (rw - 12) * 55 / 100;
        f(rx + 4, by + 96, mw, "Duración manual (ej. 2d)", sCustom, v -> sCustom = v, 10);
        b(rx + 8 + mw, by + 96, rw - 12 - mw, 16, "Escalado", () -> { sEscalate = !sEscalate; clearAndInit(); }).toggle(sEscalate);
        int ab = (rw - 16) / 3;
        b(rx + 4, by + 118, ab, 18, "Copiar", () -> { copy(effective().command(sPlayer, sCustom)); toast("Comando copiado"); });
        execBtn = b(rx + 8 + ab, by + 118, ab, 18, "Ejecutar", () -> {
            sendCmd(effective().command(sPlayer, sCustom).substring(1));
            toast("Comando ejecutado");
        }).style(Style.PRIMARY);
        regBtn = b(rx + 12 + 2 * ab, by + 118, ab, 18, "Registrar", () -> {
            Offense e = effective();
            DataStore.addHistory(new HistoryEntry("SANCION", sPlayer.trim(), sOffense.name(),
                "🔨 " + e.kind.label + " a " + sPlayer.trim() + " — " + e.label + " (" + e.durText + ")\n" + e.command(sPlayer, sCustom)));
            toast("Registrado en el historial");
        }).style(Style.SUCCESS);
    }

    private Offense effective() {
        return sEscalate ? Escalation.suggest(sOffense, Escalation.prior(sPlayer, sOffense)) : sOffense;
    }

    // ---- Plantillas
    private void initTemplates() {
        int sw = (cw - 12) / 4;
        for (int i = 0; i < 4; i++) {
            final int t = i;
            b(cx + i * (sw + 4), cy, sw, 16, Templates.NAMES[i], () -> { tplType = t; clearAndInit(); })
                .style(tplType == i ? Style.PRIMARY : Style.NORMAL);
        }
        int by = cy + 22, lw = cw * 46 / 100;
        for (int i = 0; i < 4; i++) {
            final int j = i;
            f(cx + 6, by + 18 + i * 32, lw - 12, Templates.LABELS[tplType][i], tplF[i], v -> tplF[j] = v, 500);
        }
        int bw = (lw - 16) * 62 / 100;
        b(cx + 6, by + 138, bw, 18, "Copiar + guardar", () -> {
            String t = preview();
            copy(t);
            DataStore.addHistory(new HistoryEntry(Templates.KINDS[tplType], tplF[1], "", t));
            toast("Copiado y guardado en el historial");
        }).style(Style.PRIMARY);
        b(cx + 10 + bw, by + 138, lw - 16 - bw, 18, "Limpiar", () -> {
            for (int i = 0; i < 4; i++) tplF[i] = "";
            clearAndInit();
        });
    }

    private String preview() {
        String staff = tplF[0].isBlank() ? d().staffName : tplF[0];
        return Templates.build(tplType, staff, tplF[1], tplF[2], tplF[3]);
    }

    // ---- Investigación
    private void initInvestigation() {
        int lw = cw * 40 / 100, rx = cx + lw + 6, rw = cw - lw - 6;
        f(cx + 4, cy + 4, lw - 60, "Sospechoso", suspName, v -> suspName = v, 16);
        b(cx + lw - 52, cy + 4, 48, 16, "Abrir", () -> {
            if (suspName.isBlank()) return;
            cur = d().suspects.stream().filter(s -> s.name.equalsIgnoreCase(suspName.trim())).findFirst().orElse(null);
            if (cur == null) { cur = new Suspect(suspName.trim()); d().suspects.add(cur); DataStore.save(); }
            clearAndInit();
        }).style(Style.PRIMARY);
        List<Suspect> sl = d().suspects;
        int max = Math.max(1, (ch - 30) / 18), shown = 0;
        for (int i = sl.size() - 1; i >= 0 && shown < max; i--, shown++) {
            Suspect s = sl.get(i);
            b(cx + 4, cy + 26 + shown * 18, lw - 8, 16, s.name, () -> { cur = s; suspName = s.name; clearAndInit(); })
                .style(Style.ROW).on(s == cur).tag(String.valueOf(s.flags.size()), riskColor(s.flags.size()));
        }
        int gw = (rw - 12) / 2;
        for (int i = 0; i < Suspect.INDICATORS.length; i++) {
            String ind = Suspect.INDICATORS[i];
            b(rx + 4 + (i % 2) * (gw + 4), cy + 30 + (i / 2) * 18, gw, 16, ind, () -> {
                if (cur.flags.contains(ind)) cur.flags.remove(ind); else cur.flags.add(ind);
                DataStore.save(); clearAndInit();
            }).toggle(cur != null && cur.flags.contains(ind)).enabled(cur != null);
        }
        FlatField nf = f(rx + 4, cy + 142, rw - 8, "Notas (menciones, alts, IPs, links...)", cur == null ? "" : cur.notes, v -> { if (cur != null) cur.notes = v; }, 400);
        nf.setEditable(cur != null);
        int bw = (rw - 16) / 3;
        b(rx + 4, cy + 164, bw, 18, "Guardar", () -> { DataStore.save(); toast("Ficha guardada"); }).enabled(cur != null);
        b(rx + 8 + bw, cy + 164, bw, 18, "Resumen", () -> {
            String t = Templates.investigation(cur, countSanctions(cur.name));
            copy(t);
            DataStore.addHistory(new HistoryEntry("INVESTIGACION", cur.name, "", t));
            toast("Resumen copiado y guardado");
        }).style(Style.PRIMARY).enabled(cur != null);
        b(rx + 12 + 2 * bw, cy + 164, bw, 18, "Eliminar", () -> {
            d().suspects.remove(cur); cur = null; DataStore.save(); clearAndInit();
        }).style(Style.DANGER).enabled(cur != null);
    }

    private static int riskColor(int n) { return n <= 2 ? Theme.GREEN : n <= 5 ? Theme.YELLOW : Theme.RED; }

    private int countSanctions(String name) {
        int n = 0;
        for (HistoryEntry e : d().history) if ("SANCION".equals(e.kind) && e.player.equalsIgnoreCase(name)) n++;
        return n;
    }

    // ---- Staff
    private void initStaff() {
        int lw = cw * 48 / 100, th = 108, y2 = cy + th + 4;
        int hw = (lw - 16) / 2;
        for (Rank r : Rank.values()) {
            int i = r.level - 1;
            b(cx + 6 + (i % 2) * (hw + 4), cy + 16 + (i / 2) * 20, hw, 18, r.label, () -> { d().rank = r.name(); DataStore.save(); clearAndInit(); })
                .style(rank() == r ? Style.PRIMARY : Style.NORMAL);
        }
        f(cx + 6, cy + 58, lw - 12, "Tu nick de staff", d().staffName, v -> d().staffName = v, 16);
        boolean mod = rank().level >= Rank.MOD.level;
        int iw = (lw - 16) * 60 / 100;
        b(cx + 6, cy + 80, iw, 16, "Incógnito", () -> { d().incognito = !d().incognito; DataStore.save(); clearAndInit(); })
            .toggle(d().incognito).enabled(mod);
        b(cx + 10 + iw, cy + 80, lw - 16 - iw, 16, "/incognito", () -> sendCmd("incognito")).enabled(mod);
        int ww2 = lw - 12 - 80;
        f(cx + 6, y2 + 16, ww2, "Staff a advertir", warnName, v -> warnName = v, 16);
        b(cx + 10 + ww2, y2 + 16, 36, 16, "+1", () -> adjustWarn(1)).style(Style.DANGER);
        b(cx + 50 + ww2, y2 + 16, 36, 16, "-1", () -> adjustWarn(-1));
    }

    private void adjustWarn(int delta) {
        if (warnName.isBlank()) return;
        int v = Math.max(0, Math.min(3, d().staffWarns.getOrDefault(warnName.trim(), 0) + delta));
        if (v == 0) d().staffWarns.remove(warnName.trim()); else d().staffWarns.put(warnName.trim(), v);
        DataStore.save();
        toast(v >= 3 ? "3/3: suspensión o demote del staff" : "Warn interno: " + v + "/3");
    }

    // ---- Historial
    private List<HistoryEntry> filtered() {
        List<HistoryEntry> out = new ArrayList<>();
        String q = hQuery.toLowerCase().trim();
        List<HistoryEntry> h = d().history;
        for (int i = h.size() - 1; i >= 0; i--) {
            HistoryEntry e = h.get(i);
            if (q.isEmpty() || (e.player + " " + e.kind + " " + e.text).toLowerCase().contains(q)) out.add(e);
        }
        return out;
    }

    private void initHistory() {
        int fw = cw * 40 / 100;
        f(cx, cy, fw, "Buscar jugador, tipo o texto", hQuery, v -> hQuery = v, 40);
        b(cx + fw + 4, cy, 54, 16, "Buscar", () -> { hPage = 0; clearAndInit(); }).style(Style.PRIMARY);
        List<HistoryEntry> list = filtered();
        int per = Math.max(3, (ch - 30) / 20);
        hCount = list.size();
        hPages = Math.max(1, (hCount + per - 1) / per);
        hPage = Math.max(0, Math.min(hPage, hPages - 1));
        b(cx + fw + 62, cy, 22, 16, "<", () -> { hPage--; clearAndInit(); }).enabled(hPage > 0);
        b(cx + fw + 88, cy, 22, 16, ">", () -> { hPage++; clearAndInit(); }).enabled(hPage < hPages - 1);
        for (int i = 0; i < per && hPage * per + i < hCount; i++) {
            HistoryEntry e = list.get(hPage * per + i);
            String first = Theme.clean(e.text.split("\n")[0]);
            b(cx + 4, cy + 26 + i * 20, cw - 8, 18, (e.player.isBlank() ? "" : e.player + " — ") + first, () -> {
                copy(e.text); toast("Copiado al portapapeles");
            }).style(Style.ROW).tag(e.kind, Theme.kindColor(e.kind)).right(FMT.format(Instant.ofEpochMilli(e.time)));
        }
    }

    // =================================================================== RENDER
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, Theme.DIM);
        Theme.panel(c, wx, wy, ww, wh, Theme.WINDOW, Theme.BORDER);
        Theme.rrect(c, wx + 1, wy + 2, SIDE - 1, wh - 3, Theme.SIDEBAR);
        c.fill(wx + 1, wy, wx + ww - 1, wy + 2, Theme.ACCENT);

        // logo
        int lx = wx + 10;
        c.drawText(textRenderer, Text.literal("DRAX").formatted(Formatting.BOLD), lx, wy + 10, Theme.ACCENT, false);
        c.drawText(textRenderer, Text.literal("CRAFT").formatted(Formatting.BOLD), lx + 28, wy + 10, Theme.TEXT, false);
        Theme.text(c, textRenderer, "STAFF PANEL", lx, wy + 22, Theme.FAINT);

        // tarjeta de rango (abajo en la barra lateral)
        Rank r = rank();
        int ry = wy + wh - 46;
        Theme.panel(c, wx + 6, ry, SIDE - 12, 40, Theme.CARD, Theme.BORDER);
        Theme.text(c, textRenderer, textRenderer.trimToWidth(d().staffName, SIDE - 28), wx + 12, ry + 6, Theme.TEXT);
        Theme.chip(c, textRenderer, r.label.toUpperCase(), wx + 12, ry + 18, Theme.rankColor(r));
        Theme.text(c, textRenderer, d().incognito ? "Incógnito ON" : "Visible", wx + 12, ry + 31 - 1, d().incognito ? Theme.YELLOW : Theme.FAINT);

        // cabecera
        c.drawText(textRenderer, Text.literal(TABS[tab]).formatted(Formatting.BOLD), cx, wy + 9, Theme.TEXT, false);
        Theme.text(c, textRenderer, SUBS[tab], cx, wy + 21, Theme.MUTED);
        c.fill(cx, wy + 33, cx + cw, wy + 34, Theme.BORDER);

        switch (tab) {
            case 0 -> renderSanctions(c);
            case 1 -> renderTemplates(c);
            case 2 -> renderInvestigation(c);
            case 3 -> renderStaff(c);
            default -> renderHistory(c);
        }

        for (FlatButton fb : flats) fb.draw(c, mx, my);
        super.render(c, mx, my, delta);

        if (System.currentTimeMillis() < toastUntil) {
            int w = textRenderer.getWidth(toast) + 8;
            Theme.chip(c, textRenderer, toast, wx + ww - 8 - w, wy + 9, Theme.GREEN);
        }
    }

    private void renderSanctions(DrawContext c) {
        int by = cy + 22, bh = ch - 22, lw = cw * 44 / 100, rx = cx + lw + 6, rw = cw - lw - 6;
        Theme.card(c, cx, by, lw, bh);
        Theme.card(c, rx, by, rw, bh);

        Offense eff = effective();
        int prior = Escalation.prior(sPlayer, sOffense);
        boolean perm = rank().level >= sOffense.minRank.level;
        boolean checked = sCheck[0] && sCheck[1] && sCheck[2];
        if (execBtn != null) execBtn.enabled(perm && checked && !sPlayer.isBlank());
        if (regBtn != null) regBtn.enabled(!sPlayer.isBlank());

        // duración + falta
        int cwid = Theme.chip(c, textRenderer, eff.durText, rx + 6, by + 6, Theme.kindColor(eff.kind.name()));
        Theme.text(c, textRenderer, textRenderer.trimToWidth(eff.label, rw - cwid - 20), rx + 12 + cwid, by + 8, Theme.TEXT);

        // escalera de reincidencia
        List<Offense> ladder = Offense.ladder(sOffense.kind);
        int n = ladder.size();
        if (n > 0 && sOffense.ladder) {
            int bi = ladder.indexOf(sOffense), ei = ladder.indexOf(eff), gap = 2;
            int segW = (rw - 12 - (n - 1) * gap) / n;
            for (int k = 0; k < n; k++) {
                int col = k == ei ? Theme.ACCENT : k == bi ? Theme.YELLOW : k < ei ? 0xFF4A5166 : 0xFF262A36;
                c.fill(rx + 6 + k * (segW + gap), by + 24, rx + 6 + k * (segW + gap) + segW, by + 28, col);
            }
        }
        Theme.text(c, textRenderer, "Reincidencias previas: " + prior + (sEscalate && eff != sOffense ? "  ->  escalado" : ""), rx + 6, by + 32, prior > 0 ? Theme.YELLOW : Theme.MUTED);

        // permisos / avisos
        int y;
        if (perm) {
            y = Theme.wrap(c, textRenderer, "Permiso OK (" + rank().label + ")", rx + 6, by + 44, rw - 12, Theme.GREEN, by + 64);
            if (!sCustom.isBlank())
                Theme.wrap(c, textRenderer, "Duración manual: requiere Owner/Admin" + (rank() == Rank.MANAGER ? "" : "; filtros de tiempo solo Manager"), rx + 6, y, rw - 12, Theme.ORANGE, by + 64);
            else if (sOffense == Offense.BAN_PERM)
                Theme.wrap(c, textRenderer, "Ban permanente: confirma con Owner/Admin", rx + 6, y, rw - 12, Theme.ORANGE, by + 64);
        } else {
            Theme.wrap(c, textRenderer, "Sin permiso: requiere " + sOffense.minRank.label + "+. Haz una Solicitud de Sanción (@Mod @Admin @Manager).", rx + 6, by + 44, rw - 12, Theme.RED, by + 64);
        }
        Theme.text(c, textRenderer, "Checklist previo (obligatorio)", rx + 6, by + 66, Theme.MUTED);

        // comando
        int boxY = by + 142, boxH = bh - 146;
        if (boxH > 14) {
            Theme.panel(c, rx + 4, boxY, rw - 8, boxH, 0xFF0F1116, Theme.BORDER);
            c.enableScissor(rx + 6, boxY + 2, rx + rw - 6, boxY + boxH - 2);
            Theme.wrap(c, textRenderer, eff.command(sPlayer, sCustom), rx + 8, boxY + 4, rw - 16, Theme.MUTED, boxY + boxH);
            c.disableScissor();
        }
    }

    private void renderTemplates(DrawContext c) {
        int by = cy + 22, bh = ch - 22, lw = cw * 46 / 100, rx = cx + lw + 6, rw = cw - lw - 6;
        Theme.card(c, cx, by, lw, bh);
        Theme.card(c, rx, by, rw, bh);
        for (int i = 0; i < 4; i++) Theme.text(c, textRenderer, Templates.LABELS[tplType][i].toUpperCase(), cx + 8, by + 8 + i * 32, Theme.MUTED);

        Theme.text(c, textRenderer, "VISTA PREVIA", rx + 8, by + 6, Theme.MUTED);
        Theme.panel(c, rx + 4, by + 18, rw - 8, bh - 36, 0xFF0F1116, Theme.BORDER);
        String[] lines = Theme.clean(preview()).split("\n", 2);
        int col = new int[]{Theme.RED, Theme.ORANGE, Theme.YELLOW, Theme.BLUE}[tplType];
        c.enableScissor(rx + 6, by + 20, rx + rw - 6, by + bh - 20);
        Theme.text(c, textRenderer, lines[0], rx + 10, by + 24, col);
        if (lines.length > 1) Theme.wrap(c, textRenderer, lines[1], rx + 10, by + 38, rw - 20, Theme.TEXT, by + bh - 20);
        c.disableScissor();
        Theme.text(c, textRenderer, "El portapapeles incluye los emojis oficiales", rx + 8, by + bh - 13, Theme.FAINT);
    }

    private void renderInvestigation(DrawContext c) {
        int lw = cw * 40 / 100, rx = cx + lw + 6, rw = cw - lw - 6;
        Theme.card(c, cx, cy, lw, ch);
        Theme.card(c, rx, cy, rw, ch);
        if (d().suspects.isEmpty()) Theme.text(c, textRenderer, "Sin fichas todavía", cx + 8, cy + 30, Theme.FAINT);
        if (cur == null) {
            Theme.wrap(c, textRenderer, "Escribe un nick y pulsa Abrir para crear o abrir una ficha.", rx + 8, cy + 8, rw - 16, Theme.MUTED, cy + 40);
            return;
        }
        int n = cur.flags.size();
        Theme.text(c, textRenderer, cur.name, rx + 8, cy + 6, Theme.TEXT);
        Theme.chip(c, textRenderer, n <= 2 ? "RIESGO BAJO" : n <= 5 ? "RIESGO MEDIO" : "RIESGO ALTO", rx + rw - 8 - (textRenderer.getWidth(n <= 2 ? "RIESGO BAJO" : n <= 5 ? "RIESGO MEDIO" : "RIESGO ALTO") + 8), cy + 5, riskColor(n));
        c.fill(rx + 8, cy + 20, rx + rw - 8, cy + 24, 0xFF262A36);
        c.fill(rx + 8, cy + 20, rx + 8 + (rw - 16) * Math.min(n, 12) / 12, cy + 24, riskColor(n));
    }

    private void renderStaff(DrawContext c) {
        int lw = cw * 48 / 100, rx = cx + lw + 6, rw = cw - lw - 6, th = 108, y2 = cy + th + 4, h2 = ch - th - 4;
        Theme.card(c, cx, cy, lw, th);
        Theme.card(c, rx, cy, rw, th);
        Theme.card(c, cx, y2, lw, h2);
        Theme.card(c, rx, y2, rw, h2);

        Theme.text(c, textRenderer, "PERFIL", cx + 8, cy + 5, Theme.MUTED);
        Rank r = rank();
        Theme.text(c, textRenderer, "ACCESOS · " + r.label.toUpperCase(), rx + 8, cy + 5, Theme.rankColor(r));
        c.enableScissor(rx + 4, cy + 16, rx + rw - 4, cy + th - 3);
        Theme.wrap(c, textRenderer, r.info.replace("\n", "\n"), rx + 8, cy + 18, rw - 16, Theme.TEXT, cy + th - 3);
        c.disableScissor();

        Theme.text(c, textRenderer, "WARNS INTERNOS", cx + 8, y2 + 5, Theme.MUTED);
        int y = y2 + 38;
        for (Map.Entry<String, Integer> e : d().staffWarns.entrySet()) {
            if (y + 10 > y2 + h2) break;
            int v = e.getValue();
            Theme.text(c, textRenderer, textRenderer.trimToWidth(e.getKey(), lw - 90), cx + 8, y, v >= 3 ? Theme.RED : Theme.TEXT);
            for (int k = 0; k < 3; k++) {
                int bx = cx + lw - 62 + k * 18;
                c.fill(bx, y + 2, bx + 16, y + 7, k < v ? (v >= 3 ? Theme.RED : Theme.YELLOW) : Theme.BORDER);
            }
            y += 13;
        }
        if (d().staffWarns.isEmpty()) Theme.text(c, textRenderer, "Sin warns internos", cx + 8, y, Theme.FAINT);

        Theme.text(c, textRenderer, "NORMAS", rx + 8, y2 + 5, Theme.MUTED);
        c.enableScissor(rx + 4, y2 + 16, rx + rw - 4, y2 + h2 - 3);
        int ny = y2 + 17;
        for (String s : NORMAS) ny = Theme.wrap(c, textRenderer, "• " + s, rx + 8, ny, rw - 16, Theme.MUTED, y2 + h2 - 3) + 1;
        c.disableScissor();
    }

    private void renderHistory(DrawContext c) {
        Theme.card(c, cx, cy + 22, cw, ch - 22);
        int fw = cw * 40 / 100;
        Theme.text(c, textRenderer, "pág " + (hPage + 1) + "/" + hPages + " · " + hCount + " entradas · clic = copiar", cx + fw + 116, cy + 4, Theme.MUTED);
        if (hCount == 0) Theme.textC(c, textRenderer, "Sin registros todavía", cx + cw / 2, cy + 22 + (ch - 22) / 2 - 4, Theme.FAINT);
    }
}
