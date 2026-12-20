package ua.cpg;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NotesStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = (new TypeToken<LinkedHashMap<String, RowNotes.Note>>() {}).getType();
    private static RowNotes notes;
    private static String loadedFor;
    private static boolean readOnly;

    private NotesStore() {
    }

    private static Path file(String server) {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("coreprotectgui-data").resolve("notes-" + server + ".json");
    }

    public static synchronized RowNotes get() {
        String server = ServerScope.key();
        if (notes != null && server.equals(loadedFor)) {
            return notes;
        }

        notes = new RowNotes();
        loadedFor = server;
        readOnly = false;

        try {
            Map<String, RowNotes.Note> stored = HistoryStore.read(file(server), NotesStore::read);
            if (stored != null) {
                notes.load(stored);
            }
        } catch (IOException e) {
            readOnly = true;
        }

        return notes;
    }

    static Map<String, RowNotes.Note> read(String json) {
        Map<String, RowNotes.Note> stored = (Map<String, RowNotes.Note>)GSON.fromJson(json, TYPE);
        return stored == null ? Map.of() : stored;
    }

    static String write(RowNotes notes) {
        return GSON.toJson(notes.snapshot(), TYPE);
    }

    public static synchronized void save() {
        if (notes != null && loadedFor != null && !readOnly) {
            Path path = file(loadedFor);

            try {
                HistoryStore.writeAtomically(path, write(notes));
            } catch (Exception e) {
                LOGGER.warn("[CPG] Could not save the row notes", e);
                Telemetry.error(e, "NotesStore.save");
            }
        }
    }
}
