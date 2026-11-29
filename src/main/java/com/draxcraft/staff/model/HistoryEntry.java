package com.draxcraft.staff.model;

/** Entrada del historial: sanción, plantilla, ficha de investigación, etc. */
public class HistoryEntry {
    public long time;
    /** SANCION, BAN, MUTE, SOLICITUD, REVISION, INVESTIGACION */
    public String kind = "";
    public String player = "";
    /** Nombre del enum Offense (solo para SANCION; sirve para contar reincidencias). */
    public String offense = "";
    public String text = "";

    public HistoryEntry() {}

    public HistoryEntry(String kind, String player, String offense, String text) {
        this.time = System.currentTimeMillis();
        this.kind = kind; this.player = player; this.offense = offense; this.text = text;
    }
}
