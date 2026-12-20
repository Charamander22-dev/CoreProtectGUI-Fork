package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class AutoLoadScreen extends DialogScreen {
    static final int MAX_PAGES = 50;
    private static final int ROW_HEIGHT = 26;
    private static final int MAX_WIDTH = 380;
    private static final int SLIDER_WIDTH = 140;
    private static final Pattern VERB = Pattern.compile("^/*(?:co|core|coreprotect)\\s+(l|lookup|near)\\b.*", 2);
    private static final Set<String> NOT_CONTAINER = Set.of("sign messages", "player interactions");
    private final List<ThemedSlider> sliders = new ArrayList<>();

    static AutoLoadScreen.Kind kindOf(CoProtParser.Header header, String asked) {
        if (header != null && header.located()) {
            String type = header.type().toLowerCase(Locale.ROOT);
            boolean block = type.contains("coreprotect") || type.equals(Config.get().headerKeyword.toLowerCase(Locale.ROOT)) || NOT_CONTAINER.contains(type);
            return block ? AutoLoadScreen.Kind.BLOCK : AutoLoadScreen.Kind.CONTAINER;
        } else {
            Matcher m = asked == null ? null : VERB.matcher(asked.strip());
            if (m != null && m.matches()) {
                return m.group(1).equalsIgnoreCase("near") ? AutoLoadScreen.Kind.NEAR : AutoLoadScreen.Kind.LOOKUP;
            } else {
                return AutoLoadScreen.Kind.OTHER;
            }
        }
    }

    static int pagesFor(Config config, CoProtParser.Header header, String asked) {
        return Math.max(1, Math.min(50, kindOf(header, asked).get.applyAsInt(config)));
    }

    AutoLoadScreen(Screen parent) {
        super(parent, Lang.str("cpg.auto_load.title"), Lang.str("cpg.auto_load.subtitle"), null, 380);
    }

    @Override
    protected int bodyHeight() {
        return AutoLoadScreen.Kind.values().length * 26;
    }

    @Override
    protected void initBody() {
        this.sliders.clear();
        int x = this.layout.left() + this.layout.contentWidth() - 140;

        for (AutoLoadScreen.Kind kind : AutoLoadScreen.Kind.values()) {
            int y = this.layout.bodyTop() + kind.ordinal() * 26 + 3;
            ThemedSlider slider = new ThemedSlider(
                    x,
                    y,
                    140,
                    20,
                    new ThemedSlider.Scale(1, 50, 1),
                    kind.get.applyAsInt(Config.get()),
                    value -> Component.literal(String.valueOf(value)),
                    value -> {
                        kind.set.accept(Config.get(), value);
                        Config.get().save();
                    }
                )
                .named(Lang.tr(kind.key));
            slider.setTooltip(Draw.tooltip(hint(kind)));
            this.sliders.add(this.addRenderableWidget(slider));
        }

        this.setInitialFocus(this.sliders.getFirst());
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false),
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.reset"), () -> {
                Config.get().resetAutoLoad();
                Config.get().save();

                for (AutoLoadScreen.Kind kind : AutoLoadScreen.Kind.values()) {
                    this.sliders.get(kind.ordinal()).show(kind.get.applyAsInt(Config.get()));
                }
            }, false)
        );
    }

    private static Component hint(AutoLoadScreen.Kind kind) {
        return Lang.tr(kind.key).copy().append("\n").append(Lang.tr(kind.key + ".hint"));
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        int room = this.layout.contentWidth() - 140 - 8;

        for (AutoLoadScreen.Kind kind : AutoLoadScreen.Kind.values()) {
            int top = this.layout.bodyTop() + kind.ordinal() * 26;
            int textY = top + (26 - 9) / 2 + 1;
            if (AtlasAnim.ready(left, textY)) {
                Stepper.text(graphics, this.font, Lang.str(kind.key), left, textY, room, t.text, 1.0F, false, -1, -1);
                if (mouseX >= left && mouseX < left + room && mouseY >= top && mouseY < top + 26) {
                    Draw.tooltipNow(graphics, this.font, this.font.split(hint(kind), 220), mouseX, mouseY);
                }
            }
        }
    }

    enum Kind {
        BLOCK("cpg.auto_load.block", c -> c.autoLoadBlock, (c, v) -> c.autoLoadBlock = v),
        CONTAINER("cpg.auto_load.container", c -> c.autoLoadContainer, (c, v) -> c.autoLoadContainer = v),
        LOOKUP("cpg.auto_load.lookup", c -> c.autoLoadLookup, (c, v) -> c.autoLoadLookup = v),
        NEAR("cpg.auto_load.near", c -> c.autoLoadNear, (c, v) -> c.autoLoadNear = v),
        OTHER("cpg.auto_load.other", c -> c.autoLoadOther, (c, v) -> c.autoLoadOther = v);

        final String key;
        final ToIntFunction<Config> get;
        final ObjIntConsumer<Config> set;

        Kind(String key, ToIntFunction<Config> get, ObjIntConsumer<Config> set) {
            this.key = key;
            this.get = get;
            this.set = set;
        }
    }
}
