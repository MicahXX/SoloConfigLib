package me.micahcode.soloconfiglib.api;

import me.micahcode.soloconfiglib.api.gui.Colors;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;

/**
 * Colors of a config screen, all ARGB. Start from a preset and change what you need:
 * <pre>{@code
 * Theme mine = Theme.DEEPSLATE.toBuilder().name("Redstone").accent(0xFFFF4040).build();
 * }</pre>
 * Players can override the theme in the SoloConfigLib settings.
 */
public final class Theme {
    /** Vanilla widgets and textures, so it follows resource packs. */
    public static final Theme VANILLA = builder()
            .name("Vanilla")
            .texturedPanels(true)
            .spriteControls(true)
            .backdrop(0)
            .sidePanel(0xDC0F1013).mainPanel(0xDC15161A)
            .panelLight(0x26FFFFFF).panelDark(0xC0000000).panelLine(0)
            .well(0xA0000000).wellEdge(0xFF3C3C3C)
            .popup(0xF0101010)
            .heading(0xFFFFFFFF).boldHeadings(true)
            .optionName(0xFFE0E0E0).description(0xFFA0A0A0).faint(0xFF808080).disabledText(0xFFA0A0A0)
            .accent(0xFFFFFFFF).accentText(0xFFFFFFFF).onAccent(0xFF000000)
            .frame(0xFF000000, 0xFFFFFFFF)
            .face(0xFF6E6E6E, 0xFF555555, 0xFF7E7E9E, 0xFF5F5F7F, 0xFF2C2C2C)
            .faceEdges(0x50FFFFFF, 0x60000000)
            .field(0xFFA0A0A0, 0xFFFFFFFF, 0xFF000000)
            .groove(0xFF000000, 0x30FFFFFF)
            .build();

    public static final Theme DEEPSLATE = builder()
            .name("Deepslate")
            .backdrop(0x90080A0C)
            .sidePanel(0xE6131518).mainPanel(0xE618191D)
            .panelLight(0x18FFFFFF).panelDark(0xC0000000).panelLine(0)
            .well(0xC0060708).wellEdge(0xFF34373C)
            .popup(0xF51A1C20)
            .heading(0xFFFFFFFF)
            .optionName(0xFFE2E4E8).description(0xFFA8ADB5).faint(0xFF7D838C).disabledText(0xFF5E636B)
            .accent(0xFF4AEDD9).accentText(0xFF7FF3E5).onAccent(0xFF04201C)
            .frame(0xFF000000, 0xFF4AEDD9)
            .face(0xFF3D4046, 0xFF2B2D32, 0xFF484C53, 0xFF33363C, 0xFF1C1E21)
            .faceEdges(0x2EFFFFFF, 0x60000000)
            .field(0xFF34373C, 0xFF4AEDD9, 0xFF09090B)
            .groove(0xFF0C0D0F, 0x304AEDD9)
            .build();

    public static final Theme GOLD = builder()
            .name("Gold")
            .backdrop(0x90100C05)
            .sidePanel(0xE6140F07).mainPanel(0xE61A140A)
            .panelLight(0x1CFFE7A3).panelDark(0xC0000000).panelLine(0)
            .well(0xC0080502).wellEdge(0xFF4A3B1E)
            .popup(0xF5181108)
            .heading(0xFFFFE7A3)
            .optionName(0xFFEDE6D6).description(0xFFB5A98E).faint(0xFF8C7F62).disabledText(0xFF6E6350)
            .accent(0xFFD4AF37).accentText(0xFFFFD86B).onAccent(0xFF140E05)
            .frame(0xFF000000, 0xFFD4AF37)
            .face(0xFF4D3C1F, 0xFF33270F, 0xFF5E4A26, 0xFF3F3014, 0xFF221A0E)
            .faceEdges(0x38FFE7A3, 0x60000000)
            .field(0xFF4A3B1E, 0xFFD4AF37, 0xFF0B0805)
            .groove(0xFF120D06, 0x34D4AF37)
            .build();

    public static final List<Theme> PRESETS = List.of(VANILLA, DEEPSLATE, GOLD);

    private final String name;
    private final boolean texturedPanels;
    private final boolean spriteControls;
    private final boolean boldHeadings;
    private final int backdrop;
    private final int sidePanel;
    private final int mainPanel;
    private final int panelLight;
    private final int panelDark;
    private final int panelLine;
    private final int well;
    private final int wellEdge;
    private final int popup;
    private final int rowHover;
    private final int groupTone;
    private final int rule;
    private final int text;
    private final int heading;
    private final int optionName;
    private final int description;
    private final int faint;
    private final int disabledText;
    private final int error;
    private final int accent;
    private final int accentText;
    private final int onAccent;
    private final int frameBorder;
    private final int frameBorderHover;
    private final int faceTop;
    private final int faceBottom;
    private final int faceTopHover;
    private final int faceBottomHover;
    private final int faceDisabled;
    private final int faceShine;
    private final int faceShade;
    private final int fieldBorder;
    private final int fieldBorderFocused;
    private final int fieldFill;
    private final int groove;
    private final int grooveFill;

    private Theme(Builder b) {
        this.name = b.name;
        this.texturedPanels = b.texturedPanels;
        this.spriteControls = b.spriteControls;
        this.boldHeadings = b.boldHeadings;
        this.backdrop = b.backdrop;
        this.sidePanel = b.sidePanel;
        this.mainPanel = b.mainPanel;
        this.panelLight = b.panelLight;
        this.panelDark = b.panelDark;
        this.panelLine = b.panelLine;
        this.well = b.well;
        this.wellEdge = b.wellEdge;
        this.popup = b.popup;
        this.rowHover = b.rowHover;
        this.groupTone = b.groupTone;
        this.rule = b.rule;
        this.text = b.text;
        this.heading = b.heading;
        this.optionName = b.optionName;
        this.description = b.description;
        this.faint = b.faint;
        this.disabledText = b.disabledText;
        this.error = b.error;
        this.accent = b.accent;
        this.accentText = b.accentText;
        this.onAccent = b.onAccent;
        this.frameBorder = b.frameBorder;
        this.frameBorderHover = b.frameBorderHover;
        this.faceTop = b.faceTop;
        this.faceBottom = b.faceBottom;
        this.faceTopHover = b.faceTopHover;
        this.faceBottomHover = b.faceBottomHover;
        this.faceDisabled = b.faceDisabled;
        this.faceShine = b.faceShine;
        this.faceShade = b.faceShade;
        this.fieldBorder = b.fieldBorder;
        this.fieldBorderFocused = b.fieldBorderFocused;
        this.fieldFill = b.fieldFill;
        this.groove = b.groove;
        this.grooveFill = b.grooveFill;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public Theme withAccent(int argb) {
        int opaque = argb | 0xFF000000;
        return toBuilder().accent(opaque)
                .accentText(Colors.lighten(opaque, 0.3))
                .onAccent(Colors.textOn(opaque & 0xFFFFFF))
                .frame(frameBorder, opaque)
                .field(fieldBorder, opaque, fieldFill)
                .groove(groove, Colors.fade(opaque, 0.2))
                .panelLine(panelLine == 0 ? 0 : Colors.fade(opaque, 0.56))
                .build();
    }

    public Component displayName() {
        return Component.literal(name);
    }

    public String name() {
        return name;
    }

    public boolean texturedPanels() {
        return texturedPanels;
    }

    public boolean spriteControls() {
        return spriteControls;
    }

    public boolean boldHeadings() {
        return boldHeadings;
    }

    public int backdrop() {
        return backdrop;
    }

    public int sidePanel() {
        return sidePanel;
    }

    public int mainPanel() {
        return mainPanel;
    }

    public int panelLight() {
        return panelLight;
    }

    public int panelDark() {
        return panelDark;
    }

    public int panelLine() {
        return panelLine;
    }

    public int well() {
        return well;
    }

    public int wellEdge() {
        return wellEdge;
    }

    public int popup() {
        return popup;
    }

    public int rowHover() {
        return rowHover;
    }

    public int groupTone() {
        return groupTone;
    }

    public int rule() {
        return rule;
    }

    public int text() {
        return text;
    }

    public int heading() {
        return heading;
    }

    public int optionName() {
        return optionName;
    }

    public int description() {
        return description;
    }

    public int faint() {
        return faint;
    }

    public int disabledText() {
        return disabledText;
    }

    public int error() {
        return error;
    }

    /** Open tab, unsaved marks, slider fill and the save button. */
    public int accent() {
        return accent;
    }

    public int accentText() {
        return accentText;
    }

    public int onAccent() {
        return onAccent;
    }

    public int frameBorder() {
        return frameBorder;
    }

    public int frameBorderHover() {
        return frameBorderHover;
    }

    public int faceTop() {
        return faceTop;
    }

    public int faceBottom() {
        return faceBottom;
    }

    public int faceTopHover() {
        return faceTopHover;
    }

    public int faceBottomHover() {
        return faceBottomHover;
    }

    public int faceDisabled() {
        return faceDisabled;
    }

    public int faceShine() {
        return faceShine;
    }

    public int faceShade() {
        return faceShade;
    }

    public int fieldBorder() {
        return fieldBorder;
    }

    public int fieldBorderFocused() {
        return fieldBorderFocused;
    }

    public int fieldFill() {
        return fieldFill;
    }

    public int groove() {
        return groove;
    }

    public int grooveFill() {
        return grooveFill;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Theme other && name.equals(other.name) && accent == other.accent
                && mainPanel == other.mainPanel && spriteControls == other.spriteControls;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, accent, mainPanel, spriteControls);
    }

    @Override
    public String toString() {
        return "Theme[" + name + "]";
    }

    public static final class Builder {
        private String name = "Custom";
        private boolean texturedPanels;
        private boolean spriteControls;
        private boolean boldHeadings;
        private int backdrop = 0x90080A0C;
        private int sidePanel = 0xE6131518;
        private int mainPanel = 0xE618191D;
        private int panelLight = 0x18FFFFFF;
        private int panelDark = 0xC0000000;
        private int panelLine;
        private int well = 0xC0060708;
        private int wellEdge = 0xFF34373C;
        private int popup = 0xF51A1C20;
        private int rowHover = 0x0EFFFFFF;
        private int groupTone = 0x0AFFFFFF;
        private int rule = 0x14FFFFFF;
        private int text = 0xFFFFFFFF;
        private int heading = 0xFFFFFFFF;
        private int optionName = 0xFFE2E4E8;
        private int description = 0xFFA8ADB5;
        private int faint = 0xFF7D838C;
        private int disabledText = 0xFF5E636B;
        private int error = 0xFFFF5555;
        private int accent = 0xFFFFFFFF;
        private int accentText = 0xFFFFFFFF;
        private int onAccent = 0xFF000000;
        private int frameBorder = 0xFF000000;
        private int frameBorderHover = 0xFFFFFFFF;
        private int faceTop = 0xFF3D4046;
        private int faceBottom = 0xFF2B2D32;
        private int faceTopHover = 0xFF484C53;
        private int faceBottomHover = 0xFF33363C;
        private int faceDisabled = 0xFF1C1E21;
        private int faceShine = 0x2EFFFFFF;
        private int faceShade = 0x60000000;
        private int fieldBorder = 0xFF34373C;
        private int fieldBorderFocused = 0xFFFFFFFF;
        private int fieldFill = 0xFF09090B;
        private int groove = 0xFF0C0D0F;
        private int grooveFill = 0x30FFFFFF;

        private Builder() {
        }

        private Builder(Theme t) {
            name = t.name;
            texturedPanels = t.texturedPanels;
            spriteControls = t.spriteControls;
            boldHeadings = t.boldHeadings;
            backdrop = t.backdrop;
            sidePanel = t.sidePanel;
            mainPanel = t.mainPanel;
            panelLight = t.panelLight;
            panelDark = t.panelDark;
            panelLine = t.panelLine;
            well = t.well;
            wellEdge = t.wellEdge;
            popup = t.popup;
            rowHover = t.rowHover;
            groupTone = t.groupTone;
            rule = t.rule;
            text = t.text;
            heading = t.heading;
            optionName = t.optionName;
            description = t.description;
            faint = t.faint;
            disabledText = t.disabledText;
            error = t.error;
            accent = t.accent;
            accentText = t.accentText;
            onAccent = t.onAccent;
            frameBorder = t.frameBorder;
            frameBorderHover = t.frameBorderHover;
            faceTop = t.faceTop;
            faceBottom = t.faceBottom;
            faceTopHover = t.faceTopHover;
            faceBottomHover = t.faceBottomHover;
            faceDisabled = t.faceDisabled;
            faceShine = t.faceShine;
            faceShade = t.faceShade;
            fieldBorder = t.fieldBorder;
            fieldBorderFocused = t.fieldBorderFocused;
            fieldFill = t.fieldFill;
            groove = t.groove;
            grooveFill = t.grooveFill;
        }

        public Builder name(String name) {
            this.name = Objects.requireNonNull(name);
            return this;
        }

        public Builder texturedPanels(boolean textured) {
            this.texturedPanels = textured;
            return this;
        }

        public Builder spriteControls(boolean sprites) {
            this.spriteControls = sprites;
            return this;
        }

        public Builder boldHeadings(boolean bold) {
            this.boldHeadings = bold;
            return this;
        }

        public Builder backdrop(int argb) {
            this.backdrop = argb;
            return this;
        }

        public Builder sidePanel(int argb) {
            this.sidePanel = argb;
            return this;
        }

        public Builder mainPanel(int argb) {
            this.mainPanel = argb;
            return this;
        }

        public Builder panelLight(int argb) {
            this.panelLight = argb;
            return this;
        }

        public Builder panelDark(int argb) {
            this.panelDark = argb;
            return this;
        }

        public Builder panelLine(int argb) {
            this.panelLine = argb;
            return this;
        }

        public Builder well(int argb) {
            this.well = argb;
            return this;
        }

        public Builder wellEdge(int argb) {
            this.wellEdge = argb;
            return this;
        }

        public Builder popup(int argb) {
            this.popup = argb;
            return this;
        }

        public Builder rowHover(int argb) {
            this.rowHover = argb;
            return this;
        }

        public Builder groupTone(int argb) {
            this.groupTone = argb;
            return this;
        }

        public Builder rule(int argb) {
            this.rule = argb;
            return this;
        }

        public Builder text(int argb) {
            this.text = argb;
            return this;
        }

        public Builder heading(int argb) {
            this.heading = argb;
            return this;
        }

        public Builder optionName(int argb) {
            this.optionName = argb;
            return this;
        }

        public Builder description(int argb) {
            this.description = argb;
            return this;
        }

        public Builder faint(int argb) {
            this.faint = argb;
            return this;
        }

        public Builder disabledText(int argb) {
            this.disabledText = argb;
            return this;
        }

        public Builder error(int argb) {
            this.error = argb;
            return this;
        }

        public Builder accent(int argb) {
            this.accent = argb;
            return this;
        }

        public Builder accentText(int argb) {
            this.accentText = argb;
            return this;
        }

        public Builder onAccent(int argb) {
            this.onAccent = argb;
            return this;
        }

        public Builder frame(int border, int borderHover) {
            this.frameBorder = border;
            this.frameBorderHover = borderHover;
            return this;
        }

        public Builder face(int top, int bottom, int topHover, int bottomHover, int disabled) {
            this.faceTop = top;
            this.faceBottom = bottom;
            this.faceTopHover = topHover;
            this.faceBottomHover = bottomHover;
            this.faceDisabled = disabled;
            return this;
        }

        public Builder faceEdges(int shine, int shade) {
            this.faceShine = shine;
            this.faceShade = shade;
            return this;
        }

        public Builder field(int border, int borderFocused, int fill) {
            this.fieldBorder = border;
            this.fieldBorderFocused = borderFocused;
            this.fieldFill = fill;
            return this;
        }

        public Builder groove(int track, int fill) {
            this.groove = track;
            this.grooveFill = fill;
            return this;
        }

        public Theme build() {
            return new Theme(this);
        }
    }
}
