package com.draxcraft.staff.model;

import java.util.ArrayList;
import java.util.List;

/** Ficha de investigación de un sospechoso. */
public class Suspect {
    public static final String[] INDICATORS = {
        "/pv repetido", "Cajas masivas", "Dinero sospechoso", "Menciones en chat",
        "Grim: Reach", "Grim: Hitboxes", "Trades (/trade)", "IP compartida",
        "Cuenta nueva / alt", "Ítems duplicados", "Autoclicker/hacks", "/freeze aplicado"
    };

    public String name = "";
    public List<String> flags = new ArrayList<>();
    public String notes = "";

    public Suspect() {}
    public Suspect(String name) { this.name = name; }
}
