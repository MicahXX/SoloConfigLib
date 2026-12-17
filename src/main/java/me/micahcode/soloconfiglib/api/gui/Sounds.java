package me.micahcode.soloconfiglib.api.gui;

import me.micahcode.soloconfiglib.impl.LibSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Every control sounds like the block or item it stands for. Use these in custom controls too so
 * the volume setting applies.
 */
public final class Sounds {
    private Sounds() {
    }

    public static void click() {
        play(SoundEvents.UI_BUTTON_CLICK, 1, 0.25f);
    }

    public static void toggle(boolean on) {
        play(Holder.direct(SoundEvents.LEVER_CLICK), on ? 0.6f : 0.5f, 0.3f);
    }

    public static void page() {
        play(SoundEvents.BOOK_PAGE_TURN, 1, 0.8f);
    }

    public static void tick(double fraction) {
        play(SoundEvents.NOTE_BLOCK_HAT, 0.8f + (float) Math.clamp(fraction, 0, 1) * 0.6f, 0.2f);
    }

    public static void reset() {
        play(Holder.direct(SoundEvents.GRINDSTONE_USE), 1.1f, 0.25f);
    }

    public static void chime() {
        play(Holder.direct(SoundEvents.AMETHYST_BLOCK_CHIME), 1, 0.8f);
    }

    public static void dye() {
        play(Holder.direct(SoundEvents.DYE_USE), 1, 0.5f);
    }

    public static void bundle(boolean insert) {
        play(Holder.direct(insert ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE), 1, 0.5f);
    }

    public static void denied() {
        play(Holder.direct(SoundEvents.CRAFTER_FAIL), 1.2f, 0.25f);
    }

    public static void saved() {
        play(Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP), 1, 0.25f);
    }

    /** At the screen's volume with a bit of pitch variation. */
    public static void play(SoundEvent sound, float pitch, float volume) {
        play(Holder.direct(sound), pitch, volume);
    }

    private static void play(Holder<SoundEvent> sound, float pitch, float volume) {
        float scale = LibSettings.soundVolume();
        if (scale <= 0) return;
        // small random pitch so repeated clicks don't sound robotic
        float varied = pitch * (0.96f + (float) Math.random() * 0.08f);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, varied, volume * scale));
    }
}
