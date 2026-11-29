package com.draxcraft.staff.model;

/** Rangos de staff de DraxCraft con su nivel jerárquico y resumen de accesos. */
public enum Rank {
    HELPER(1, "Helper",
        "Moderación básica, control de chat y sanciones menores.\n"
      + "Sanciones: /warn, /kick, /tempmute. NO puede banear.\n"
      + "Utilidades: /v, /fly, alertas Grim (grim.alerts), Chat Spy."),
    MOD(2, "Mod",
        "Hereda Helper + /tempban, /ban, /banip.\n"
      + "Inspección: /invsee, /enderchest, /tp, curar/alimentar, /freeze <jugador>.\n"
      + "/incognit o /incognito: nick aleatorio + apariencia USER ante rangos inferiores; "
      + "rango real visible para rangos superiores."),
    ADMIN(3, "Admin",
        "Gestión general, comandos globales, bypass de WorldGuard, acceso a kits.\n"
      + "Restricción: NO puede modificar rangos de staff."),
    MANAGER(4, "Manager",
        "Permisos totales. Único que se salta filtros de tiempos estrictos.\n"
      + "Kits de rango exclusivos. Ascender/degradar Helper/Mod/Admin vía LuckPerms.");

    public final int level;
    public final String label;
    public final String info;

    Rank(int level, String label, String info) {
        this.level = level;
        this.label = label;
        this.info = info;
    }

    public static Rank parse(String s) {
        try { return valueOf(s); } catch (Exception e) { return MOD; }
    }
}
