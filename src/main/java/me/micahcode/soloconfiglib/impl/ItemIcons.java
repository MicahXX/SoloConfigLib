package me.micahcode.soloconfiglib.impl;

import me.micahcode.soloconfiglib.api.gui.Draw;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//? if >=26.1
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.ApiStatus;

/**
 * Item stacks can only be made once a world has loaded, so on the title screen items are drawn
 * from their flat texture instead.
 */
@ApiStatus.Internal
public final class ItemIcons {
    private ItemIcons() {
    }

    public static boolean stacksReady() {
        //? if >=26.1 {
        return Items.STONE.builtInRegistryHolder().areComponentsBound();
        //?} else {
        /*// items carry their components from the start before 26.1
        return true;
        *///?}
    }

    public static void drawFlat(Draw d, Item item, int x, int y) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        // animated ones like the compass only have numbered frames, block items use the block texture
        TextureAtlasSprite sprite = sprite(d, TextureAtlas.LOCATION_ITEMS, id.withPrefix("item/"));
        if (sprite == null) sprite = sprite(d, TextureAtlas.LOCATION_ITEMS, id.withPath(path -> "item/" + path + "_00"));
        if (sprite == null) sprite = sprite(d, TextureAtlas.LOCATION_BLOCKS, id.withPrefix("block/"));
        if (sprite != null) d.graphics().blitSprite(GuiPipeline.TEXTURED, sprite, x, y, 16, 16);
    }

    private static TextureAtlasSprite sprite(Draw d, Identifier atlas, Identifier texture) {
        //? if >=26.1 {
        TextureAtlasSprite sprite = d.graphics().getSprite(new SpriteId(atlas, texture));
        //?} else {
        /*TextureAtlasSprite sprite = d.graphics().getSprite(new net.minecraft.client.resources.model.Material(atlas, texture));
        *///?}
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : sprite;
    }
}
