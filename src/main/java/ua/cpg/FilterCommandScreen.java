package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

abstract class FilterCommandScreen extends DialogScreen {
    private static final int MAX_WIDTH = 380;
    protected final List<String> users = new ArrayList<>();
    protected final List<String> include = new ArrayList<>();
    protected final List<String> exclude = new ArrayList<>();
    protected String time = "";
    protected String radius = "";
    protected String action = "";
    protected final List<String> flags = new ArrayList<>();
    private String status = "";
    private boolean armed;
    private final SettingRow.Stack stack = new SettingRow.Stack();
    private int linesTop;
    private int focusedChild = -1;
    private int pendingFocus = -1;
    private int heldKey = -1;

    FilterCommandScreen(Screen parent, String titleKey, String summaryKey, String verb) {
        super(parent, Lang.str(titleKey), Lang.str(summaryKey), "/co " + verb, 380);
    }

    public FilterCommandScreen prefill(String user, String time, String radius) {
        if (user != null && !user.isBlank()) {
            this.users.clear();
            this.users.add(user);
        }
        if (time != null && !time.isBlank()) {
            this.time = time;
        }
        if (radius != null && !radius.isBlank()) {
            this.radius = radius;
        }
        return this;
    }

    protected abstract String verb();

    protected abstract String runKey();

    protected abstract String confirmKey();

    protected boolean hasPreview() {
        return false;
    }

    protected String noteOrNull() {
        return null;
    }

    @Override
    protected int bodyHeight() {
        int lines = 4 + (this.noteOrNull() != null ? 2 : 0);
        return this.buildRows().size() * 22 + 6 + 6 + lines * 11 + 18;
    }

    @Override
    protected void initBody() {
        this.status = "";
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        int extrasY = this.layout.bodyBottom() - 18;
        int lines = 4 + (this.noteOrNull() != null ? 2 : 0);
        this.linesTop = extrasY - 6 - lines * 11;
        List<SettingRow> rows = this.buildRows();
        this.stack.reset(rows, left, this.layout.bodyTop(), FormLayout.rowsBottom(this.layout.bodyTop(), extrasY, 6 + lines * 11, 22), contentWidth);
        rows.forEach(x$0 -> this.addRenderableWidget(x$0));
        this.addCommandExtras(this.verb(), left, extrasY, contentWidth, () -> this.build().command(), this::currentFilters, this::applyFilters);
        this.heldKey = -1;
        this.pendingFocus = Minecraft.getInstance().getLastInputType().isKeyboard() ? this.focusedChild : -1;
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        List<DialogScreen.FooterButton> footer = new ArrayList<>();
        footer.add(new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false));
        if (this.hasPreview()) {
            footer.add(new DialogScreen.FooterButton(Lang.tr("cpg.commands.rollback.preview"), this::preview, false));
        }

        footer.add(new DialogScreen.FooterButton(this.runLabel(), this::runOrArm, true));
        return footer;
    }

    private Component runLabel() {
        return this.armed && this.confirmKey() != null ? Lang.tr(this.confirmKey()) : Lang.tr(this.runKey());
    }

    private Button previewButton() {
        return this.hasPreview() ? this.footer(1) : null;
    }

    private Button runButton() {
        return this.footer(this.hasPreview() ? 2 : 1);
    }

    @Override
    protected List<Layout.Slot> footerSlots(int count) {
        return FormLayout.footer(this.layout.left(), this.layout.contentWidth(), count);
    }

    private List<SettingRow> buildRows() {
        List<SettingRow> rows = new ArrayList<>();
        rows.add(
            new SettingRow(
                Icons.HISTORY, "cpg.commands.field.time", () -> RowValues.time(this.time), () -> Mc.setScreen(new TimePickScreen(this, this.time, value -> {
                    this.time = value;
                    this.onFilterChanged();
                }))
            )
        );
        rows.add(
            new SettingRow(
                Icons.PERSON,
                "cpg.commands.field.user",
                () -> RowValues.people(this.users),
                () -> Mc.setScreen(new PlayerAddScreen(this, this.users, this::onFilterChanged))
            )
        );
        rows.add(
            new SettingRow(
                Icons.preview("clicked"),
                "cpg.commands.field.action",
                () -> RowValues.action(this.action),
                () -> Mc.setScreen(
                    new ChoiceScreen(
                        this, Lang.str("cpg.commands.field.action"), Lang.str("cpg.commands.action.summary"), actionChoices(), this.action, value -> {
                            this.action = value;
                            this.onFilterChanged();
                        }
                    )
                )
            )
        );
        rows.add(
            new SettingRow(
                Icons.IN,
                "cpg.commands.field.include",
                () -> RowValues.items(this.include),
                () -> Mc.setScreen(
                    new BlockAddScreen(this, this.include, Names::knownTargetIds, () -> this.exclude, "cpg.commands.field.include", this::onFilterChanged)
                )
            )
        );
        rows.add(
            new SettingRow(
                Icons.OUT,
                "cpg.commands.field.exclude",
                () -> RowValues.items(this.exclude),
                () -> Mc.setScreen(
                    new BlockAddScreen(this, this.exclude, Names::knownTargetIds, () -> this.include, "cpg.commands.field.exclude", this::onFilterChanged)
                )
            )
        );
        rows.add(
            new SettingRow(
                Icons.preview("clicked"),
                "cpg.commands.field.flags",
                () -> SettingRow.Value.of(this.flags.isEmpty() ? Lang.str("cpg.commands.flags.none") : Flags.summary(this.flags)),
                () -> Mc.setScreen(new FlagPickScreen(this, this.verb(), this.flags, this::onFilterChanged))
            )
        );
        rows.add(
            new SettingRow(
                Icons.HIGHLIGHT,
                "cpg.commands.field.radius",
                () -> SettingRow.Value.of(this.radiusLabel()),
                () -> Mc.setScreen(new RadiusPickScreen(this, this.radius, value -> {
                    this.radius = value;
                    this.onFilterChanged();
                }))
            )
        );
        return rows;
    }

    private static List<ChoiceScreen.Choice> actionChoices() {
        List<ChoiceScreen.Choice> choices = new ArrayList<>();
        choices.add(new ChoiceScreen.Choice("", Lang.tr("cpg.commands.value.all_actions"), Component.empty()));

        for (String action : AdminCommand.ACTIONS) {
            ActionStyles.Style style = ActionStyles.of(action);
            choices.add(
                new ChoiceScreen.Choice(
                    action,
                    Component.literal(action),
                    Lang.tr(ActionStyles.descriptionKey(action)),
                    style == null ? null : style.icon(),
                    style == null ? null : style.verb(),
                    style == null ? -7358232 : style.colour()
                )
            );
        }

        return choices;
    }

    private String radiusLabel() {
        return RadiusPickScreen.label(this.radius);
    }

    private static String join(List<String> values) {
        return String.join(",", values);
    }

    private Map<String, String> params() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("u", join(this.users));
        params.put("t", this.time);
        params.put("r", this.radius);
        params.put("a", this.action);
        params.put("i", join(this.include));
        params.put("e", join(this.exclude));
        return params;
    }

    private AdminCommand.Result build() {
        return AdminCommand.build(this.verb(), this.params(), List.copyOf(this.flags));
    }

    private Templates.Saved currentFilters() {
        Templates.Saved filters = new Templates.Saved();
        filters.time = this.time;
        filters.action = this.action;
        filters.radius = this.radius;
        filters.users = new ArrayList<>(this.users);
        filters.include = new ArrayList<>(this.include);
        filters.exclude = new ArrayList<>(this.exclude);
        filters.flags = new ArrayList<>(this.flags);
        return filters;
    }

    private void applyFilters(Templates.Saved filters) {
        this.time = filters.time;
        this.action = filters.action;
        this.radius = filters.radius;
        this.users.clear();
        this.users.addAll(filters.users);
        this.include.clear();
        this.include.addAll(filters.include);
        this.exclude.clear();
        this.exclude.addAll(filters.exclude);
        this.flags.clear();
        this.flags.addAll(filters.flags);
        this.onFilterChanged();
    }

    private boolean ready() {
        return CommandRules.isComplete(this.verb(), this.currentFilters());
    }

    private String missingOrNull() {
        String key = CommandRules.problemKey(this.verb(), this.currentFilters());
        return key == null ? null : Lang.str(key);
    }

    private void updateButtons() {
        boolean valid = this.ready();
        Button run = this.runButton();
        if (run != null) {
            run.active = valid;
        }

        Button preview = this.previewButton();
        if (preview != null) {
            preview.active = valid;
        }
    }

    protected void onFilterChanged() {
        if (this.armed) {
            this.armed = false;
            Button run = this.runButton();
            if (run != null) {
                run.setMessage(Lang.tr(this.runKey()));
            }
        }

        this.updateButtons();
    }

    private void send(AdminCommand.Result result) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() != null) {
            CoreProtectGui.expectResult(result.command());
            minecraft.getConnection().sendCommand(result.command());
            Telemetry.count("sent." + this.verb());
            Templates.remember(this.verb(), this.currentFilters());
            CoreProtectGui.notice(Lang.str("cpg.commands.sent", "/" + result.command()));
        }
    }

    private void preview() {
        if (this.ready()) {
            List<String> withPreview = new ArrayList<>(this.flags);
            withPreview.add("preview");
            AdminCommand.Result result = AdminCommand.build(this.verb(), this.params(), withPreview);
            if (!result.fits()) {
                this.status = Lang.str("cpg.commands.too_long");
            } else {
                this.send(result);
            }
        }
    }

    private void runOrArm() {
        if (this.ready()) {
            AdminCommand.Result result = this.build();
            if (!result.fits()) {
                this.status = Lang.str("cpg.commands.too_long");
            } else if (this.confirmKey() != null && !this.armed) {
                this.armed = true;
                Button run = this.runButton();
                if (run != null) {
                    run.setMessage(Lang.tr(this.confirmKey()));
                }
            } else {
                this.send(result);
                Mc.setScreen(this.parent);
            }
        }
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        super.setFocused(focused);
        if (focused != null) {
            this.focusedChild = this.children().indexOf(focused);
            this.stack.reveal(focused);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isSelection()) {
            if (event.key() == this.heldKey) {
                return true;
            }

            this.heldKey = event.key();
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldKey) {
            this.heldKey = -1;
        }

        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (unwritten(event)) {
            return true;
        } else {
            return ThemedButton.dropsDoubleClick(doubled, this.armed) ? true : this.stack.pressed(event.x(), event.y()) || super.mouseClicked(event, doubled);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return this.stack.dragged(event.y()) || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.stack.released();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.stack.wheel(mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.pendingFocus >= 0 && this.pendingFocus < this.children().size()) {
            this.setFocused(this.children().get(this.pendingFocus));
        }

        this.pendingFocus = -1;
        this.updateButtons();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.stack.paint(graphics, mouseX, mouseY);
        Theme t = Theme.now();
        int left = this.layout.left();
        int right = this.layout.right();
        AdminCommand.Result preview = this.build();
        int y = SettingRow.paintNote(
            graphics,
            this.font,
            preview.fits() ? Lang.str("cpg.commands.preview", preview.command()) : Lang.str("cpg.commands.too_long"),
            left,
            right,
            this.linesTop,
            2,
            preview.fits() ? t.muted : t.removed,
            mouseX,
            mouseY
        );
        y = SettingRow.paintNote(graphics, this.font, this.missingOrNull(), left, right, y, 1, t.warning(), mouseX, mouseY);
        y = SettingRow.paintNote(graphics, this.font, this.noteOrNull(), left, right, y, 2, t.warning(), mouseX, mouseY);
        SettingRow.paintNote(graphics, this.font, this.status, left, right, y, 1, t.removed, mouseX, mouseY);
    }
}
