package com.draxcraft.staff.logic;

import com.draxcraft.staff.model.Suspect;

/** Plantillas oficiales de DraxCraft (texto exacto). */
public final class Templates {
    private Templates() {}

    public static final String[] NAMES = {"Ban", "Mute", "Solicitud", "Revisión"};
    public static final String[][] LABELS = {
        {"Staff que reporta", "Usuario sancionado", "Motivo del ban", "Evidencias (separa con ;)"},
        {"Staff que reporta", "Usuario muteado", "Motivo del mute", "Evidencias (separa con ;)"},
        {"Staff que solicita", "Usuario a sancionar", "Motivo", "Evidencias (separa con ;)"},
        {"Staff que revisa", "Usuario revisado", "Resultado", "Medida aplicada"}
    };
    public static final String[] KINDS = {"BAN", "MUTE", "SOLICITUD", "REVISION"};

    /** Convierte "a; b; c" en viñetas. */
    private static String bullets(String s) {
        StringBuilder sb = new StringBuilder();
        for (String p : s.split(";")) if (!p.isBlank()) sb.append("\n• ").append(p.trim());
        return sb.length() == 0 ? " —" : sb.toString();
    }

    public static String build(int type, String staff, String user, String a, String b) {
        return switch (type) {
            case 0 -> "🚫 Evidencias de Ban\n👤 Staff que reporta: " + staff + "\n🧍 Usuario sancionado: " + user
                    + "\n📄 Motivo del ban: " + a + "\n📸 Evidencias:" + bullets(b);
            case 1 -> "🔇 Evidencias de Mute\n👤 Staff que reporta: " + staff + "\n🧍 Usuario muteado: " + user
                    + "\n📄 Motivo del mute: " + a + "\n📸 Evidencias:" + bullets(b);
            case 2 -> "⚠️ Solicitud de Sanción\n🧍 Usuario a sancionar: " + user + "\n📄 Motivo: " + a
                    + "\n📸 Evidencias:" + bullets(b) + "\n🏷️ Staff que solicita: " + staff
                    + "\n\n🔔 Tag obligatorio:\n@Mod @Admin @Manager";
            default -> "⚠️ Revisión: " + user + "\n👤 Staff que revisa: " + staff
                    + "\n📄 Resultado: " + a + "\n🔧 Medida: " + b;
        };
    }

    public static String investigation(Suspect s, int sanctions) {
        String flags = s.flags.isEmpty() ? "ninguno" : String.join("; ", s.flags);
        return "🔎 Ficha de investigación: " + s.name
             + "\n• Indicios: " + flags
             + "\n• Notas: " + (s.notes.isBlank() ? "—" : s.notes)
             + "\n• Sanciones previas registradas: " + sanctions;
    }
}
