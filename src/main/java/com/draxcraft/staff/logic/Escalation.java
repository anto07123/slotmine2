package com.draxcraft.staff.logic;

import com.draxcraft.staff.data.DataStore;
import com.draxcraft.staff.model.HistoryEntry;
import com.draxcraft.staff.model.Offense;

import java.util.List;

/** Calculadora de reincidencia: sube un tramo de la escalera oficial por cada sanción previa de la misma falta. */
public final class Escalation {
    private Escalation() {}

    public static Offense suggest(Offense base, int prior) {
        List<Offense> ladder = Offense.ladder(base.kind);
        int i = ladder.indexOf(base);
        if (i < 0 || prior <= 0) return base;
        return ladder.get(Math.min(ladder.size() - 1, i + prior));
    }

    /** Número de sanciones previas registradas por la misma falta contra el mismo jugador. */
    public static int prior(String player, Offense o) {
        if (player == null || player.isBlank()) return 0;
        int n = 0;
        for (HistoryEntry e : DataStore.data.history) {
            if ("SANCION".equals(e.kind) && e.player.equalsIgnoreCase(player.trim()) && o.name().equals(e.offense)) n++;
        }
        return n;
    }
}
