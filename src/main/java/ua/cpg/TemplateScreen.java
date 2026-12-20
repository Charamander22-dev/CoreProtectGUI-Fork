package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TemplateScreen extends SavedListScreen<Templates.Template> {
    private static final int ROW_HEIGHT = 26;
    private static final int MAX_WIDTH = 400;
    private static final int SAVE_WIDTH = 150;
    private static final int INSET = 4;
    private final String verb;
    private final Supplier<Templates.Saved> current;
    private final Consumer<Templates.Saved> apply;

    public TemplateScreen(Screen parent, String verb, Supplier<Templates.Saved> current, Consumer<Templates.Saved> apply) {
        super(parent, "cpg.commands.templates.title", "cpg.commands.templates.summary", 400, 26, "cpg.commands.templates");
        this.verb = verb;
        this.current = current;
        this.apply = apply;
    }

    @Override
    protected List<SavedListScreen.Entry<Templates.Template>> entries() {
        List<SavedListScreen.Entry<Templates.Template>> built = new ArrayList<>();
        built.add(SavedListScreen.Entry.header(Lang.str("cpg.commands.templates.builtin")));
        Templates.builtIn(this.verb).forEach(t -> built.add(SavedListScreen.Entry.of(t)));
        built.add(SavedListScreen.Entry.header(Lang.str("cpg.commands.templates.mine")));
        List<Templates.Template> mine = Templates.saved(this.verb);
        if (mine.isEmpty()) {
            built.add(SavedListScreen.Entry.none());
        } else {
            mine.forEach(t -> built.add(SavedListScreen.Entry.of(t)));
        }

        return built;
    }

    protected String nameOf(Templates.Template template) {
        return template.name();
    }

    protected boolean saved(Templates.Template template) {
        return template.saved();
    }

    protected void pick(Templates.Template template) {
        this.apply.accept(template.filters().copy());
        Telemetry.count("template");
        CoreProtectGui.notice(Lang.str("cpg.commands.templates.loaded", template.name()));
        Mc.setScreen(this.parent);
    }

    protected void delete(Templates.Template template) {
        Templates.delete(this.verb, template.name());
    }

    @Override
    protected boolean canSave() {
        return true;
    }

    @Override
    protected Component saveLabel() {
        return Lang.tr("cpg.commands.templates.save");
    }

    @Override
    protected Component saveHint() {
        return Lang.tr("cpg.commands.templates.save.hint");
    }

    @Override
    protected int saveButtonWidth() {
        return 150;
    }

    @Override
    protected void save(String name) {
        Templates.save(this.verb, name, this.current.get());
    }

    private String commandOf(Templates.Template template) {
        return Templates.preview(this.verb, template.filters());
    }

    private static int room(int width) {
        return width - 8;
    }

    protected void paintItem(GuiGraphicsExtractor graphics, Templates.Template template, int x, int y, int width, int height) {
        Theme t = Theme.now();
        String name = TextFit.line(template.name(), room(width), this.font::width).text();
        graphics.text(this.font, name, x + 4, y + 3, t.text, t.shadow());
        float scale = t.minorScale();
        String command = TextFit.line(this.commandOf(template), (int)(room(width) / scale), this.font::width).text();
        Draw.scaledText(graphics, this.font, command, x + 4, y + 3 + 9 + 1, t.muted, scale);
    }

    protected Component narrationOf(Templates.Template template) {
        return Component.literal(template.name() + ", " + this.commandOf(template));
    }

    protected Component tooltipOf(Templates.Template template, int width) {
        Component hint = Lang.tr("cpg.commands.templates.load.hint");
        boolean nameCut = this.font.width(template.name()) > room(width);
        boolean commandCut = this.font.width(this.commandOf(template)) > room(width) / Theme.now().minorScale();
        return !nameCut && !commandCut ? hint : Component.literal(template.name() + "\n" + this.commandOf(template) + "\n").append(hint);
    }
}
