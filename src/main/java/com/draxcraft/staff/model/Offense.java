package com.draxcraft.staff.model;

import java.util.ArrayList;
import java.util.List;

/** Tabla oficial de sanciones (Full PvP). El orden de declaración define la escalera de reincidencia. */
public enum Offense {
    // WARNS
    WARN_1(Kind.WARN, "Advertencia leve / aviso (1/3)", "1/3", "", Rank.HELPER, true),
    WARN_2(Kind.WARN, "Advertencia seria / último aviso (2/3)", "2/3", "", Rank.HELPER, true),
    WARN_3(Kind.WARN, "Suspensión automática o demote (3/3)", "3/3", "", Rank.HELPER, true),
    // MUTES
    MUTE_5(Kind.MUTE, "Spam (muchos mensajes seguidos)", "5 min", "5m", Rank.HELPER, true),
    MUTE_15(Kind.MUTE, "Molestar por el chat / provocar", "15 min", "15m", Rank.HELPER, true),
    MUTE_30(Kind.MUTE, "Insultar o faltar al respeto", "30 min", "30m", Rank.HELPER, true),
    MUTE_60(Kind.MUTE, "Insultar gravemente / molestar repetidamente", "1 hora", "1h", Rank.HELPER, true),
    MUTE_360(Kind.MUTE, "Seguir insultando tras varias sanciones", "6 horas", "6h", Rank.HELPER, true),
    MUTE_720(Kind.MUTE, "Publicidad de otros servidores", "12 horas", "12h", Rank.HELPER, true),
    // BANS
    BAN_1H(Kind.BAN, "Aprovechar errores del servidor (ventajas)", "1 hora", "1h", Rank.MOD, true),
    BAN_6H(Kind.BAN, "Molestar gravemente / impedir jugar", "6 horas", "6h", Rank.MOD, true),
    BAN_12H(Kind.BAN, "FreeKill (dejarse matar para beneficios)", "12 horas", "12h", Rank.MOD, true),
    BAN_1D(Kind.BAN, "Errores del juego para ganar combates", "1 día", "1d", Rank.MOD, true),
    BAN_3D(Kind.BAN, "Programas con ventajas injustas en PvP", "3 días", "3d", Rank.MOD, true),
    BAN_5D(Kind.BAN, "Repetir trampas / abuso grave de errores", "5 días", "5d", Rank.MOD, true),
    BAN_7D(Kind.BAN, "Seguir con trampas tras ser sancionado", "7 días", "7d", Rank.MOD, true),
    BAN_14D(Kind.BAN, "Repetir faltas muy graves tras varias sanciones", "14 días", "14d", Rank.MOD, true),
    // Fuera de tabla (requiere autorización)
    BAN_PERM(Kind.BAN, "Ban permanente (caso extremo, p.ej. dupeo)", "PERMA", "", Rank.MOD, false);

    public enum Kind {
        WARN("Warn"), MUTE("Mute"), BAN("Ban");
        public final String label;
        Kind(String l) { this.label = l; }
    }

    public final Kind kind;
    public final String label;
    public final String durText;
    public final String cmdDur;
    public final Rank minRank;
    /** true = forma parte de la escalera oficial de reincidencia. */
    public final boolean ladder;

    Offense(Kind kind, String label, String durText, String cmdDur, Rank minRank, boolean ladder) {
        this.kind = kind; this.label = label; this.durText = durText;
        this.cmdDur = cmdDur; this.minRank = minRank; this.ladder = ladder;
    }

    public static List<Offense> of(Kind k) {
        List<Offense> l = new ArrayList<>();
        for (Offense o : values()) if (o.kind == k) l.add(o);
        return l;
    }

    public static List<Offense> ladder(Kind k) {
        List<Offense> l = new ArrayList<>();
        for (Offense o : values()) if (o.kind == k && o.ladder) l.add(o);
        return l;
    }

    /** Construye el comando de Essentials/LiteBans-style correspondiente. */
    public String command(String player, String customDur) {
        String p = player.isBlank() ? "<jugador>" : player;
        String dur = (customDur == null || customDur.isBlank()) ? cmdDur : customDur.trim();
        return switch (kind) {
            case WARN -> "/warn " + p + " " + label;
            case MUTE -> "/tempmute " + p + " " + dur + " " + label;
            case BAN -> this == BAN_PERM ? "/ban " + p + " " + label
                                         : "/tempban " + p + " " + dur + " " + label;
        };
    }
}
