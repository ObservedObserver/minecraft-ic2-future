package dev.music;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Built from the validated source catalogue. Changes require rebuilding both sides. */
public record Catalog(int schema, Economy economy, List<Track> tracks) {
    public record Economy(int emeralds_per_ticket, int ticket_xp, int ticket_stock,
                          int jukebox_emeralds, int note_block_emeralds, int equipment_xp,
                          int equipment_stock, int disc_stock, int disc_xp) {}
    public record Track(String id, String title, String artist, int tier, int tickets,
                        double duration_seconds, String sha256) {}

    public static Catalog load() {
        var stream = Catalog.class.getResourceAsStream("/music_catalog.json");
        if (stream == null) throw new IllegalStateException("Missing generated music catalogue");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Catalog catalog = new Gson().fromJson(reader, Catalog.class);
            if (catalog.schema != 1 || catalog.economy.emeralds_per_ticket != 64)
                throw new IllegalStateException("Unsupported music catalogue");
            return new Catalog(catalog.schema, catalog.economy, List.copyOf(catalog.tracks));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read music catalogue", e);
        }
    }
}
