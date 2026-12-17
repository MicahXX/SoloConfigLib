package me.micahcode.soloconfiglib.impl;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/** A square button showing a mod's logo, or the lib's own icon. */
@ApiStatus.Internal
final class MenuIconButton extends Button {
    private static final Identifier SPRITE = Identifier.fromNamespaceAndPath("soloconfiglib", "icon/menu");

    private final @Nullable Identifier logo;

    MenuIconButton(int size, Component label, @Nullable Identifier logo, OnPress onPress) {
        super(0, 0, size, size, label, onPress, DEFAULT_NARRATION);
        this.logo = logo;
        setTooltip(Tooltip.create(label));
    }

    //? if >=26.4 {
    @Override
    protected void extractContents(GuiGraphicsExtractor g) {
        extractDefaultSprite(g);
        icon(g);
    }
    //?} else if >=26.1 {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        extractDefaultSprite(g);
        icon(g);
    }
    *///?} else {
    /*@Override
    protected void renderContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        renderDefaultSprite(g);
        icon(g);
    }
    *///?}

    private void icon(GuiGraphicsExtractor g) {
        int size = logo != null ? 16 : 15;
        int x = getX() + getWidth() / 2 - size / 2;
        int y = getY() + getHeight() / 2 - size / 2;
        if (logo != null) {
            int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
            g.blit(GuiPipeline.TEXTURED, logo, x, y, 0, 0, size, size, size, size, color);
        } else {
            g.blitSprite(GuiPipeline.TEXTURED, SPRITE, x, y, size, size, alpha);
        }
    }
}
