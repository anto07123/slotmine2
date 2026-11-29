package com.draxcraft.staff.model;

import java.util.ArrayList;
import java.util.List;

/** Ficha de investigación de un sospechoso. */
public class Suspect {
    public static final String[] INDICATORS = {
        "Uso repetido de /pv", "Apertura masiva de cajas/llaves", "Dinero obtenido sospechoso",
        "Menciones en chat (dupe/hacks)", "Grim: Reach", "Grim: Hitboxes",
        "Transferencias por /trade", "IP compartida con otro", "Cuenta creada hoy / alt",
        "Inventario con ítems duplicados", "Autoclicker / cliente de hacks", "/freeze aplicado"
    };

    public String name = "";
    public List<String> flags = new ArrayList<>();
    public String notes = "";

    public Suspect() {}
    public Suspect(String name) { this.name = name; }
}
