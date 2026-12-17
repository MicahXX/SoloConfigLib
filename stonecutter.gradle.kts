stonecutter active "26.4-fabric"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // stonecutter.properties.toml values for this version and loader
    properties {
        tags(version, loader)
    }

    // lets sources use //? if fabric { and //? if neoforge {
    constants {
        match(loader, "fabric", "neoforge")
    }

    // Sources are written against 26.4. These are plain renames between versions, anything that
    // changes a signature uses //? if blocks in the source instead.
    replacements {
        string(current.parsed < "26.4") {
            replace("import net.minecraft.client.gui.GuiPipeline;", "import net.minecraft.client.renderer.RenderPipelines;")
            replace("GuiPipeline.TEXTURED", "RenderPipelines.GUI_TEXTURED")
            replace("event.isRightMouse()", "(event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)")
        }

        // 26.2 moved the open screen and toasts from Minecraft to Gui
        string(current.parsed < "26.2") {
            replace("minecraft.gui.screen()", "minecraft.screen")
            replace("minecraft.gui.setScreen(", "minecraft.setScreen(")
            replace("minecraft.gui.toastManager()", "minecraft.getToastManager()")
            replace("minecraft.gui.overlay()", "minecraft.getOverlay()")
        }

        // 26.1 renamed rendering to extracting render state
        string(current.parsed < "26.1") {
            replace("GuiGraphicsExtractor", "GuiGraphics")
            replace("extractRenderStateWithTooltipAndSubtitles", "renderWithTooltipAndSubtitles")
            replace("extractMenuBackground", "renderMenuBackground")
            replace("graphics.text(", "graphics.drawString(")
            replace("graphics.item(", "graphics.renderItem(")
        }
    }
}
