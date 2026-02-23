package com.ordersniper.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;

public class OrsConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("ordersniper.json");

    // ── Fields ────────────────────────────────────────────────────────────────
    public String targetItem  = "minecraft:stone";
    public double minPrice    = 500.0;
    public Boolean automaticRestart = false;

    // ── Singleton ─────────────────────────────────────────────────────────────
    private static OrsConfig INSTANCE;

    public static OrsConfig get() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    // ── IO ────────────────────────────────────────────────────────────────────
    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader r = Files.newBufferedReader(CONFIG_PATH)) {
                INSTANCE = GSON.fromJson(r, OrsConfig.class);
                if (INSTANCE == null) INSTANCE = new OrsConfig();
            } catch (IOException e) {
                INSTANCE = new OrsConfig();
            }
        } else {
            INSTANCE = new OrsConfig();
            save(); // write defaults
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer w = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}