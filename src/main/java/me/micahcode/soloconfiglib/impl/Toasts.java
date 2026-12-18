package me.micahcode.soloconfiglib.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds messages that come up before the game can show them (like a broken config at startup) until
 * the loading screen is gone. Before that there are no translations either.
 */
@ApiStatus.Internal
public final class Toasts {
    private record Message(Component title, Component text) {
    }

    private static final List<Message> QUEUE = new ArrayList<>();

    private Toasts() {
    }

    public static synchronized void queue(Component title, Component text) {
        QUEUE.add(new Message(title, text));
    }

    public static void show(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null) return;
        List<Message> ready;
        synchronized (Toasts.class) {
            if (QUEUE.isEmpty()) return;
            ready = List.copyOf(QUEUE);
            QUEUE.clear();
        }
        for (Message message : ready) {
            SystemToast.add(minecraft.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, message.title(), message.text());
        }
    }
}
