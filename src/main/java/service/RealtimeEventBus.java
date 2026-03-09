package service;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import jakarta.servlet.AsyncContext;

public class RealtimeEventBus {

    private static final Map<String, CopyOnWriteArrayList<AsyncContext>> CHANNELS = new ConcurrentHashMap<>();

    private RealtimeEventBus() {
    }

    public static void subscribe(String channel, AsyncContext asyncContext) {
        String safeChannel = normalizeChannel(channel);
        CHANNELS.computeIfAbsent(safeChannel, key -> new CopyOnWriteArrayList<>()).add(asyncContext);
        send(asyncContext, "connected", "{\"channel\":\"" + safeChannel + "\"}");
    }

    public static void unsubscribe(String channel, AsyncContext asyncContext) {
        String safeChannel = normalizeChannel(channel);
        CopyOnWriteArrayList<AsyncContext> contexts = CHANNELS.get(safeChannel);
        if (contexts != null) {
            contexts.remove(asyncContext);
            if (contexts.isEmpty()) {
                CHANNELS.remove(safeChannel);
            }
        }
    }

    public static void broadcast(String channel, String event, String dataJson) {
        String safeChannel = normalizeChannel(channel);
        CopyOnWriteArrayList<AsyncContext> contexts = CHANNELS.get(safeChannel);
        if (contexts == null || contexts.isEmpty()) {
            return;
        }

        for (AsyncContext context : contexts) {
            if (!send(context, event, dataJson)) {
                unsubscribe(safeChannel, context);
                try {
                    context.complete();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static boolean send(AsyncContext context, String event, String dataJson) {
        try {
            PrintWriter writer = context.getResponse().getWriter();
            writer.write("event: " + event + "\\n");
            writer.write("data: " + dataJson + "\\n\\n");
            writer.flush();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static String normalizeChannel(String channel) {
        if (channel == null || channel.trim().isEmpty()) {
            return "global";
        }
        return channel.trim().toLowerCase();
    }
}
