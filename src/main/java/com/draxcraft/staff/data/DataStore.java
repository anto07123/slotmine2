package com.draxcraft.staff.data;

import com.draxcraft.staff.model.HistoryEntry;
import com.draxcraft.staff.model.Suspect;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Persistencia local en JSON: config/draxcraft_staff.json */
public final class DataStore {
    public static class Data {
        public String staffName = "Staff";
        public String rank = "MOD";
        public boolean incognito = false;
        public List<HistoryEntry> history = new ArrayList<>();
        public List<Suspect> suspects = new ArrayList<>();
        /** Warns internos del staff (1..3). */
        public Map<String, Integer> staffWarns = new HashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Data data = new Data();

    private DataStore() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("draxcraft_staff.json");
    }

    public static void load() {
        try (Reader r = Files.newBufferedReader(file())) {
            Data d = GSON.fromJson(r, Data.class);
            if (d != null) data = d;
        } catch (Exception ignored) { /* primer arranque o JSON inválido: se usan valores por defecto */ }
        if (data.history == null) data.history = new ArrayList<>();
        if (data.suspects == null) data.suspects = new ArrayList<>();
        if (data.staffWarns == null) data.staffWarns = new HashMap<>();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(data));
        } catch (Exception e) {
            System.err.println("[DraxStaff] No se pudo guardar: " + e);
        }
    }

    public static void addHistory(HistoryEntry e) {
        data.history.add(e);
        save();
    }
}
