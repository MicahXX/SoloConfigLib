# SoloConfigLib

A config library for Minecraft mods whose screens feel like part of the game.

## For players

You only need this if a mod you use asks for it. What you get in those mods' settings:

- **Tabs and groups**, so long configs stay easy to get around
- **Search**: start typing anywhere to find a setting
- **Undo and redo** (Ctrl+Z, Ctrl+Y), and nothing changes until you press Save (Ctrl+S)
- **A description** of whatever you point at, with a live preview where it helps
- **Sounds** that fit each control
- **Keyboard control**: arrow keys to move, Enter to change, Tab for the next tab
- Color picker, dropdowns with item icons, lists, key bindings and more

A button beside Mods on the title and pause screens opens the settings of every mod using SoloConfigLib. With one mod it shows that mod's logo and opens its settings, with several it opens a list to pick from.

SoloConfigLib has its own settings too (theme, sound volume, reduced motion, the menu button), under SCL Settings in that list or under SoloConfigLib in Mod Menu.

Works on Fabric and NeoForge with no other mods needed. Mod Menu is optional.

## For developers

```java
public final class MyConfig {
    public static final SoloConfig CONFIG = SoloConfig.of("mymod");

    private static final Group HUD = CONFIG.category("hud").group("overlay");
    public static final BooleanOption SHOW_HUD = HUD.toggle("showHud", true);
    public static final NumberOption<Double> OPACITY = HUD.slider("opacity", 0.8, 0.0, 1.0)
            .step(0.05).percent()
            .enabledWhen(SHOW_HUD);
    public static final ChoiceOption<Corner> CORNER = HUD.choice("corner", Corner.TOP_LEFT);
}

if (MyConfig.SHOW_HUD.get()) { ... }
MyConfig.CONFIG.open();
```

- Values are saved to `config/mymod.json5`, with comments for ranges and choices.
- Names and descriptions come from your lang file (`mymod.config.showHud`, `mymod.config.showHud.desc`). Without a translation the id is turned into words, so `showHud` shows as "Show hud".
- In a dev environment, missing translations are logged as ready-to-paste `en_us.json` lines.
- If a config file can't be read, it's kept as a backup and the player sees a toast, instead of the game crashing.
- Option types: toggle, slider, number, choice (enum or list), text, color, list, key binding, button, label, custom widget and custom option.

### Listing your config

List your config so the menu button and Mod Menu find it before its class is loaded. In `fabric.mod.json`:

```json
"entrypoints": {
  "soloconfiglib": ["com.example.mymod.MyConfig::CONFIG"]
}
```

In `neoforge.mods.toml`:

```toml
[modproperties.mymod]
soloconfiglib = "com.example.mymod.MyConfig::CONFIG"
```

## License

MIT
