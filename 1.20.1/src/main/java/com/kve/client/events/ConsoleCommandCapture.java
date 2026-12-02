package com.kve.client.events;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Command line of the code editor console. Commands like {@code /kubejs errors} or {@code /reload}
 * answer in chat, not in the logs the console already shows, so for a few seconds after a
 * command is sent from the console the incoming system messages are copied here too.
 * Normal chat is untouched (the message also shows in chat).
 */
@OnlyIn(Dist.CLIENT)
public final class ConsoleCommandCapture {

    private ConsoleCommandCapture() {}

    private static final long CAPTURE_MS = 8000L;
    private static final int MAX_PENDING = 200;

    private static long captureUntil = 0L;
    private static final List<String> PENDING = new ArrayList<>();

    /** Called right before a command is sent from the console. */
    public static synchronized void startCapture() {
        captureUntil = System.currentTimeMillis() + CAPTURE_MS;
    }

    /** Returns (and clears) the lines captured since the last call. */
    public static synchronized List<String> drain() {
        if (PENDING.isEmpty()) return List.of();
        List<String> out = new ArrayList<>(PENDING);
        PENDING.clear();
        return out;
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        if (!event.isSystem()) return;
        synchronized (ConsoleCommandCapture.class) {
            if (System.currentTimeMillis() > captureUntil) return;
            if (PENDING.size() >= MAX_PENDING) return;
            for (String line : event.getMessage().getString().split("\n")) PENDING.add(line);
        }
    }
}
