package ua.cpg;

import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Notices {
    private static final long HOLD_MILLIS = 700L;
    private static final long MAX_HOLD_MILLIS = 4000L;
    static LongSupplier clock = System::currentTimeMillis;
    static Consumer<String> sink = Notices::toChat;
    private static String pending;
    private static int count;
    private static long firstAt;
    private static long lastAt;

    private Notices() {
    }

    public static synchronized void queue(String message) {
        long now = clock.getAsLong();
        if (message.equals(pending)) {
            count++;
            lastAt = now;
        } else {
            flush();
            pending = message;
            count = 1;
            firstAt = now;
            lastAt = now;
        }
    }

    public static synchronized void now(String message) {
        flush();
        emit(message);
    }

    public static synchronized void tick() {
        if (pending != null) {
            long now = clock.getAsLong();
            if (now - lastAt >= 700L || now - firstAt >= 4000L) {
                flush();
            }
        }
    }

    private static void flush() {
        if (pending != null) {
            emit(count > 1 ? pending + " §7×" + count : pending);
            pending = null;
            count = 0;
        }
    }

    private static void emit(String message) {
        sink.accept(message);
    }

    private static void toChat(String message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui != null) {
            Mc.chat().addClientSystemMessage(Component.literal("§7[CoreProtect] §f" + message));
        }
    }

    static synchronized void reset() {
        pending = null;
        count = 0;
    }
}
