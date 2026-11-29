package com.draxcraft.staff.screen;

import com.draxcraft.staff.data.DataStore;
import com.draxcraft.staff.logic.Escalation;
import com.draxcraft.staff.logic.Templates;
import com.draxcraft.staff.model.HistoryEntry;
import com.draxcraft.staff.model.Offense;
import com.draxcraft.staff.model.Rank;
import com.draxcraft.staff.model.Suspect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** GUI principal por pestañas. El estado es estático para sobrevivir al cerrar/reabrir. */
public class StaffScreen extends Screen {
    private static final String[] TABS = {"Sanciones", "Plantillas", "Investigación", "Staff", "Historial"};
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFAAAAAA, RED = 0xFFFF5555,
                             GREEN = 0xFF55FF55, YELLOW = 0xFFFFFF55, GOLD = 0xFFFFAA00;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault());

    // Estado global de la GUI
    private static int tab = 0;
    private static String status = "";
    // Tab 0
    private static String sPlayer = "", sCustom = "";
    private static Offense.Kind sKind = Offense.Kind.MUTE;
    private static Offense sOffense = Offense.MUTE_5;
    private static boolean sEscalate = true;
    private static final boolean[] sCheck = new boolean[3];
    private static final String[] CHECKS = {"Hechos comprobados", "Pruebas guardadas", "Imparcialidad (mismo trato)"};
    // Tab 1
    private static int tplType = 0;
    private static final String[] tplF = {"", "", "", ""};
    // Tab 2
    private static String suspName = "";
    private static Suspect cur;
    // Tab 3
    private static String warnName = "";
    // Tab 4
    private static String hQuery = "";
    private static int hPage = 0;

    private static final String REMINDERS =
        "Normas: /sc para comunicación interna; nunca discutas sanciones en el chat global. "
      + "Comprueba lo ocurrido y guarda pruebas antes de sancionar. No ignores reportes/tickets. "
      + "Mantén disponibilidad. No pertenezcas a otro servidor. Mismo trato para todos; no favorezcas "
      + "amigos ni uses el rango en beneficio propio. Duda de hacks: /freeze <jugador> (MOD+). "
      + "Duración distinta a la tabla: solo Owner/Admin; saltar filtros de tiempo: solo Manager.";

    public StaffScreen() { super(Text.literal("DraxCraft Staff")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void removed() { DataStore.save(); }

    private DataStore.Data d() { return DataStore.data; }
    private Rank rank() { return Rank.parse(d().rank); }

    // ------------------------------------------------------------------ helpers
    private ButtonWidget btn(int x, int y, int w, String label, Runnable r) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> r.run()).dimensions(x, y, w, 20).build());
    }

    private TextFieldWidget field(int x, int y, int w, String hint, String val, Consumer<String> on, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 20, Text.literal(hint));
        f.setMaxLength(max);
        f.setText(val);
        f.setPlaceholder(Text.literal(hint));
        f.setChangedListener(on);
        addDrawableChild(f);
        return f;
    }

    private void text(DrawContext c, String s, int x, int y, int col) { c.drawTextWithShadow(textRenderer, s, x, y, col); }

    private int wrapped(DrawContext c, String s, int x, int y, int w, int col) {
        for (OrderedText l : textRenderer.wrapLines(Text.literal(s), w)) {
            c.drawTextWithShadow(textRenderer, l, x, y, col);
            y += 10;
        }
        return y;
    }

    private void copy(String s) { if (client != null) client.keyboard.setClipboard(s); }

    private String trim(String s, int w) { return textRenderer.trimToWidth(s, w); }

    // ------------------------------------------------------------------ init
    @Override
    protected void init() {
        if ("Staff".equals(d().staffName) && client != null) d().staffName = client.getSession().getUsername();
        int tw = (width - 20) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            btn(10 + i * tw, 6, tw - 2, TABS[i], () -> { tab = idx; status = ""; clearAndInit(); }).active = tab != i;
        }
        switch (tab) {
            case 0 -> initSanctions();
            case 1 -> initTemplates();
            case 2 -> initInvestigation();
            case 3 -> initStaff();
            default -> initHistory();
        }
    }

    // ---- Tab 0: sanciones rápidas & escalado
    private void initSanctions() {
        field(60, 32, 150, "Jugador", sPlayer, v -> sPlayer = v, 16);
        int kx = 230;
        for (Offense.Kind k : Offense.Kind.values()) {
            btn(kx, 32, 70, k.label, () -> {
                sKind = k; sOffense = Offense.of(k).get(0); clearAndInit();
            }).active = sKind != k;
            kx += 72;
        }
        int oy = 62;
        for (Offense o : Offense.of(sKind)) {
            btn(10, oy, 230, trim(o.durText + " · " + o.label, 218), () -> { sOffense = o; clearAndInit(); }).active = o != sOffense;
            oy += 22;
        }
        int rx = 250, rw = Math.max(140, width - rx - 10);
        field(rx, 62, rw, "Duración manual (opcional, ej. 2d)", sCustom, v -> sCustom = v, 16);
        btn(rx, 86, rw, "Escalado automático: " + (sEscalate ? "ON" : "OFF"), () -> { sEscalate = !sEscalate; clearAndInit(); });
        for (int i = 0; i < 3; i++) {
            final int j = i;
            btn(rx, 110 + i * 22, rw, (sCheck[i] ? "[x] " : "[  ] ") + CHECKS[i], () -> { sCheck[j] = !sCheck[j]; clearAndInit(); });
        }
        Offense eff = effective();
        boolean ok = rank().level >= sOffense.minRank.level;
        boolean checked = sCheck[0] && sCheck[1] && sCheck[2];
        int bw = (rw - 8) / 3;
        btn(rx, 178, bw, "Copiar cmd", () -> { copy(eff.command(sPlayer, sCustom)); status = "Comando copiado"; });
        btn(rx + bw + 4, 178, bw, "Ejecutar", () -> {
            if (client != null && client.player != null) {
                client.player.networkHandler.sendChatCommand(eff.command(sPlayer, sCustom).substring(1));
                status = "Comando ejecutado";
            }
        }).active = ok && checked && !sPlayer.isBlank();
        btn(rx + 2 * (bw + 4), 178, bw, "Registrar", () -> {
            DataStore.addHistory(new HistoryEntry("SANCION", sPlayer.trim(), sOffense.name(),
                "🔨 " + eff.kind.label + " a " + sPlayer.trim() + " — " + eff.label + " (" + eff.durText + ")\n" + eff.command(sPlayer, sCustom)));
            status = "Registrado en historial";
        }).active = !sPlayer.isBlank();
    }

    private Offense effective() {
        return sEscalate ? Escalation.suggest(sOffense, Escalation.prior(sPlayer, sOffense)) : sOffense;
    }

    // ---- Tab 1: plantillas & evidencias
    private void initTemplates() {
        int bw = (width - 20) / Templates.NAMES.length;
        for (int i = 0; i < Templates.NAMES.length; i++) {
            final int t = i;
            btn(10 + i * bw, 30, bw - 2, Templates.NAMES[i], () -> { tplType = t; clearAndInit(); }).active = tplType != i;
        }
        int fw = width / 2 - 15;
        for (int i = 0; i < 4; i++) {
            final int j = i;
            field(10, 66 + i * 32, fw, Templates.LABELS[tplType][i], tplF[i], v -> tplF[j] = v, 500);
        }
        btn(10, 66 + 4 * 32, fw / 2 - 2, "Copiar + guardar", () -> {
            String t = preview();
            copy(t);
            DataStore.addHistory(new HistoryEntry(Templates.KINDS[tplType], tplF[1], "", t));
            status = "Copiado al portapapeles y guardado";
        });
        btn(10 + fw / 2 + 2, 66 + 4 * 32, fw / 2 - 2, "Limpiar", () -> {
            for (int i = 0; i < 4; i++) tplF[i] = "";
            clearAndInit();
        });
    }

    private String preview() {
        String staff = tplF[0].isBlank() ? d().staffName : tplF[0];
        return Templates.build(tplType, staff, tplF[1], tplF[2], tplF[3]);
    }

    // ---- Tab 2: investigación
    private void initInvestigation() {
        field(10, 32, 160, "Sospechoso", suspName, v -> suspName = v, 16);
        btn(175, 32, 70, "Abrir", () -> {
            if (suspName.isBlank()) return;
            cur = d().suspects.stream().filter(s -> s.name.equalsIgnoreCase(suspName.trim())).findFirst().orElse(null);
            if (cur == null) { cur = new Suspect(suspName.trim()); d().suspects.add(cur); DataStore.save(); }
            clearAndInit();
        });
        List<Suspect> sl = d().suspects;
        int shown = 0;
        for (int i = sl.size() - 1; i >= 0 && shown < 7; i--, shown++) {
            Suspect s = sl.get(i);
            btn(10, 58 + shown * 22, 235, trim(s.name + " (" + s.flags.size() + " indicios)", 225), () -> {
                cur = s; suspName = s.name; clearAndInit();
            }).active = s != cur;
        }
        int cw = Math.max(100, (width - 255 - 10 - 4) / 2);
        for (int i = 0; i < Suspect.INDICATORS.length; i++) {
            String ind = Suspect.INDICATORS[i];
            boolean on = cur != null && cur.flags.contains(ind);
            btn(255 + (i % 2) * (cw + 4), 58 + (i / 2) * 22, cw, trim((on ? "[x] " : "[  ] ") + ind, cw - 8), () -> {
                if (cur.flags.contains(ind)) cur.flags.remove(ind); else cur.flags.add(ind);
                DataStore.save(); clearAndInit();
            }).active = cur != null;
        }
        int nw = width - 265;
        field(255, 194, nw, "Notas (menciones, alts, IPs, links...)", cur == null ? "" : cur.notes, v -> { if (cur != null) cur.notes = v; }, 400).active = cur != null;
        int bw = (nw - 8) / 3;
        btn(255, 218, bw, "Guardar", () -> { DataStore.save(); status = "Ficha guardada"; }).active = cur != null;
        btn(255 + bw + 4, 218, bw, "Resumen+copiar", () -> {
            String t = Templates.investigation(cur, countSanctions(cur.name));
            copy(t);
            DataStore.addHistory(new HistoryEntry("INVESTIGACION", cur.name, "", t));
            status = "Resumen copiado y guardado";
        }).active = cur != null;
        btn(255 + 2 * (bw + 4), 218, bw, "Eliminar", () -> {
            d().suspects.remove(cur); cur = null; DataStore.save(); clearAndInit();
        }).active = cur != null;
    }

    private int countSanctions(String name) {
        int n = 0;
        for (HistoryEntry e : d().history) if ("SANCION".equals(e.kind) && e.player.equalsIgnoreCase(name)) n++;
        return n;
    }

    // ---- Tab 3: staff, jerarquía & normas
    private void initStaff() {
        int rw = (width - 20) / 4;
        for (Rank r : Rank.values()) {
            btn(10 + (r.level - 1) * rw, 30, rw - 2, r.label, () -> { d().rank = r.name(); DataStore.save(); clearAndInit(); })
                .active = rank() != r;
        }
        field(10, 56, 150, "Tu nick de staff", d().staffName, v -> d().staffName = v, 16);
        boolean mod = rank().level >= Rank.MOD.level;
        btn(165, 56, 140, "Incógnito: " + (d().incognito ? "ON" : "OFF"), () -> {
            d().incognito = !d().incognito; DataStore.save(); clearAndInit();
        }).active = mod;
        btn(310, 56, 90, "/incognito", () -> {
            if (client != null && client.player != null) client.player.networkHandler.sendChatCommand("incognito");
        }).active = mod;
        field(10, 82, 150, "Staff a advertir (warn interno)", warnName, v -> warnName = v, 16);
        btn(165, 82, 40, "+1", () -> adjustWarn(1));
        btn(209, 82, 40, "-1", () -> adjustWarn(-1));
    }

    private void adjustWarn(int delta) {
        if (warnName.isBlank()) return;
        int v = Math.max(0, Math.min(3, d().staffWarns.getOrDefault(warnName.trim(), 0) + delta));
        if (v == 0) d().staffWarns.remove(warnName.trim()); else d().staffWarns.put(warnName.trim(), v);
        DataStore.save();
        status = v >= 3 ? "3/3: suspensión automática o demote/expulsión del staff" : "Warn interno: " + v + "/3";
    }

    // ---- Tab 4: historial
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
        field(10, 32, 200, "Buscar (jugador, tipo, texto)", hQuery, v -> hQuery = v, 40);
        btn(215, 32, 60, "Buscar", () -> { hPage = 0; clearAndInit(); });
        List<HistoryEntry> list = filtered();
        int pages = Math.max(1, (list.size() + 7) / 8);
        hPage = Math.max(0, Math.min(hPage, pages - 1));
        btn(280, 32, 30, "<", () -> { hPage--; clearAndInit(); }).active = hPage > 0;
        btn(314, 32, 30, ">", () -> { hPage++; clearAndInit(); }).active = hPage < pages - 1;
        for (int i = 0; i < 8 && hPage * 8 + i < list.size(); i++) {
            HistoryEntry e = list.get(hPage * 8 + i);
            String first = e.text.split("\n")[0];
            btn(10, 58 + i * 22, width - 20,
                trim(FMT.format(Instant.ofEpochMilli(e.time)) + " [" + e.kind + "] " + e.player + " — " + first, width - 30),
                () -> { copy(e.text); status = "Copiado al portapapeles"; });
        }
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        switch (tab) {
            case 0 -> renderSanctions(c);
            case 1 -> renderTemplates(c);
            case 2 -> renderInvestigation(c);
            case 3 -> renderStaff(c);
            default -> renderHistory(c);
        }
        if (!status.isEmpty()) text(c, status, 10, height - 12, GREEN);
    }

    private void renderSanctions(DrawContext c) {
        text(c, "Jugador:", 10, 38, WHITE);
        text(c, "Duración:", 250, 52, GRAY);
        int rx = 250, w = Math.max(140, width - rx - 10), y = 206;
        Offense eff = effective();
        int prior = Escalation.prior(sPlayer, sOffense);
        y = wrapped(c, "Falta: " + sOffense.label + " — oficial: " + sOffense.durText, rx, y, w, WHITE);
        if (sEscalate && prior > 0 && eff != sOffense)
            y = wrapped(c, "Reincidencia (" + prior + " previas): escalado a " + eff.durText + " — " + eff.label, rx, y, w, YELLOW);
        else if (prior > 0)
            y = wrapped(c, "Reincidencia: " + prior + " previas (sin tramo superior / escalado OFF).", rx, y, w, YELLOW);
        if (rank().level >= sOffense.minRank.level)
            y = wrapped(c, "Permiso OK (" + rank().label + ").", rx, y, w, GREEN);
        else
            y = wrapped(c, "SIN PERMISO: requiere " + sOffense.minRank.label + "+ (tu rango: " + rank().label
                + "). Genera una Solicitud de Sanción con tag @Mod @Admin @Manager.", rx, y, w, RED);
        if (!sCustom.isBlank())
            y = wrapped(c, "Duración manual: requiere autorización Owner/Admin" + (rank() == Rank.MANAGER
                ? "." : "; el bypass de filtros de tiempo es solo de Manager."), rx, y, w, GOLD);
        if (sOffense == Offense.BAN_PERM)
            y = wrapped(c, "Ban permanente fuera de tabla: confirma con Owner/Admin y guarda todas las pruebas.", rx, y, w, GOLD);
        if (sOffense.kind == Offense.Kind.BAN && !sCheck[1])
            y = wrapped(c, "Antes de banear: logs, capturas, /pv, cajas, economía, /trade, IPs, Grim.", rx, y, w, GRAY);
        wrapped(c, eff.command(sPlayer, sCustom), rx, y + 4, w, GRAY);
    }

    private void renderTemplates(DrawContext c) {
        for (int i = 0; i < 4; i++) text(c, Templates.LABELS[tplType][i], 10, 56 + i * 32, GRAY);
        int px = width / 2 + 5;
        text(c, "Vista previa (el portapapeles incluye emojis):", px, 56, GOLD);
        wrapped(c, preview(), px, 70, width - px - 10, WHITE);
    }

    private void renderInvestigation(DrawContext c) {
        if (cur == null) {
            wrapped(c, "Escribe un nick y pulsa Abrir para crear/abrir una ficha.", 255, 70, width - 265, GRAY);
        } else {
            text(c, "Ficha: " + cur.name, 255, 46, GOLD);
        }
        int y = wrapped(c, "Uso: marca indicios, añade notas y pulsa Resumen+copiar para obtener el texto de pruebas. "
            + "Si hay duda de hacks usa /freeze <jugador> (MOD+) y registra el indicio.", 10, 220, 235, GRAY);
    }

    private void renderStaff(DrawContext c) {
        text(c, "Rango activo: " + rank().label + (d().incognito ? " (incógnito)" : ""), 255, 62, GOLD);
        int half = width / 2 - 15;
        int y1 = wrapped(c, rank().info, 10, 112, half, WHITE);
        text(c, "Warns internos del staff:", width / 2 + 5, 112, GOLD);
        int y2 = 124;
        for (var e : d().staffWarns.entrySet())
            text(c, e.getKey() + ": " + e.getValue() + "/3" + (e.getValue() >= 3 ? "  -> demote/expulsión" : ""), width / 2 + 5, y2 += 11, e.getValue() >= 3 ? RED : WHITE);
        wrapped(c, REMINDERS, 10, Math.max(y1, y2) + 14, width - 20, GRAY);
    }

    private void renderHistory(DrawContext c) {
        int n = filtered().size();
        text(c, n + " entradas · pág " + (hPage + 1) + " · clic = copiar", 350, 38, GRAY);
    }
}
