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
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class PurgeScreen extends DialogScreen {
    private static final String CONFIRM_WORD = "PURGE";
    private static final int MAX_WIDTH = 380;
    private static final int BOX_HEIGHT = 18;
    private static final int SECTION_GAP = 10;
    private final SettingRow.Stack stack = new SettingRow.Stack();
    private final List<String> include = new ArrayList<>();
    private String time = "";
    private String world = "";
    private String confirmText = "";
    private String confirmedScope = "";
    private boolean optimize;
    private String status = "";
    private ThemedEditBox confirmBox;
    private int confirmCursor = -1;
    private int confirmLabelY;
    private int previewY;
    private int focusedChild = -1;
    private int pendingFocus = -1;

    public PurgeScreen(Screen parent) {
        super(parent, Lang.str("cpg.commands.purge"), null, null, 380);
    }

    private ThemedCheckbox optimizeBox() {
        return new ThemedCheckbox(this.font, Lang.tr("cpg.commands.purge.optimize"), this.layout.contentWidth(), this.optimize, value -> this.optimize = value);
    }

    @Override
    protected int bodyHeight() {
        return this.buildRows().size() * 22 + 6 + 18 + 10 + this.optimizeBox().getHeight() + 10 + 10 + 18 + 6 + 22 + 11;
    }

    @Override
    protected void initBody() {
        this.status = "";
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        int rowsTop = this.layout.bodyTop();
        ThemedCheckbox checkbox = this.optimizeBox();
        int statusY = this.layout.bodyBottom() - 11;
        this.previewY = statusY - 22;
        int boxY = this.previewY - 6 - 18;
        this.confirmLabelY = boxY - 10;
        int checkY = this.confirmLabelY - 10 - checkbox.getHeight();
        int extrasY = checkY - 10 - 18;
        List<SettingRow> rows = this.buildRows();
        this.stack.reset(rows, left, rowsTop, FormLayout.rowsBottom(rowsTop, extrasY, 0, 22), contentWidth);
        rows.forEach(x$0 -> this.addRenderableWidget(x$0));
        this.addCommandExtras("purge", left, extrasY, contentWidth, () -> this.build().command(), this::currentFilters, this::applyFilters);
        checkbox.setPosition(left, checkY);
        this.addRenderableWidget(checkbox);
        if (this.confirmBox != null) {
            this.confirmCursor = this.confirmBox.getCursorPosition();
        }

        this.confirmBox = new ThemedEditBox(this.font, left, boxY, contentWidth, 18, Lang.tr("cpg.commands.purge.confirm_label", "PURGE"));
        this.confirmBox.setMaxLength(32);
        boolean themed = !Theme.now().stripesRows();
        this.confirmBox.setBordered(!themed);
        if (themed) {
            this.confirmBox.setTextColor(Theme.now().text);
            this.confirmBox.centreText();
            this.confirmBox.padText();
        }

        this.confirmBox.setValue(this.confirmText);
        if (this.confirmCursor >= 0) {
            this.confirmBox.setCursorPosition(Math.min(this.confirmCursor, this.confirmText.length()));
            this.confirmBox.setHighlightPos(this.confirmBox.getCursorPosition());
        }

        this.confirmBox.setResponder(text -> {
            this.confirmText = text;
            this.confirmedScope = scope(this.currentFilters());
            this.updateRunButton();
        });
        this.addRenderableWidget(this.confirmBox);
        this.pendingFocus = Minecraft.getInstance().getLastInputType().isKeyboard() ? this.focusedChild : -1;
    }

    @Override
    protected Component headerNotice() {
        return Lang.tr("cpg.commands.purge.warning");
    }

    @Override
    protected int headerNoticeColour() {
        return Theme.now().danger();
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false),
            new DialogScreen.FooterButton(Lang.tr("cpg.commands.purge.run"), this::run, true)
        );
    }

    private Button runButton() {
        return this.footer(1);
    }

    private List<SettingRow> buildRows() {
        List<SettingRow> rows = new ArrayList<>();
        rows.add(
            new SettingRow(
                Icons.HISTORY, "cpg.commands.field.time", () -> RowValues.time(this.time), () -> Mc.setScreen(new TimePickScreen(this, this.time, value -> {
                    this.time = value;
                    this.updateRunButton();
                }))
            )
        );
        rows.add(
            new SettingRow(
                Icons.HIGHLIGHT,
                "cpg.commands.purge.world",
                () -> SettingRow.Value.of(this.worldLabel()),
                () -> Mc.setScreen(
                    new ChoiceScreen(
                        this,
                        Lang.str("cpg.commands.purge.world"),
                        Lang.str("cpg.commands.purge.world.summary"),
                        worldChoices(),
                        this.world,
                        value -> this.world = value
                    )
                )
            )
        );
        rows.add(
            new SettingRow(
                Icons.IN,
                "cpg.commands.field.include",
                () -> RowValues.items(this.include),
                () -> Mc.setScreen(new BlockAddScreen(this, this.include, Names::knownTargetIds, List::of, "cpg.commands.field.include", () -> {}))
            )
        );
        return rows;
    }

    private static List<ChoiceScreen.Choice> worldChoices() {
        List<ChoiceScreen.Choice> choices = new ArrayList<>();
        choices.add(new ChoiceScreen.Choice("", Lang.tr("cpg.commands.purge.world.all"), Lang.tr("cpg.commands.purge.world.all.hint")));
        String here = currentWorldId();
        if (here != null) {
            choices.add(new ChoiceScreen.Choice(here, Component.literal(here), Lang.tr("cpg.commands.purge.world.current")));
        }

        return choices;
    }

    private Templates.Saved currentFilters() {
        Templates.Saved filters = new Templates.Saved();
        filters.time = this.time;
        filters.world = this.world;
        filters.optimize = this.optimize;
        filters.include = new ArrayList<>(this.include);
        return filters;
    }

    private void applyFilters(Templates.Saved filters) {
        this.time = filters.time;
        this.world = filters.world;
        this.optimize = filters.optimize;
        this.include.clear();
        this.include.addAll(filters.include);
        this.confirmText = "";
        this.rebuildWidgets();
    }

    private String worldLabel() {
        return this.world.isEmpty() ? Lang.str("cpg.commands.purge.world.all") : this.world;
    }

    private static String currentWorldId() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? null : serverWorldName(minecraft.level.dimension().identifier().getPath());
    }

    static String serverWorldName(String dimensionPath) {
        return switch (dimensionPath) {
            case "overworld" -> "world";
            case "the_nether" -> "world_nether";
            case "the_end" -> "world_the_end";
            default -> dimensionPath;
        };
    }

    private boolean confirmed() {
        return "PURGE".equals(this.confirmText);
    }

    static boolean canRun(String confirmText, String confirmedScope, Templates.Saved filters) {
        return "PURGE".equals(confirmText) && scope(filters).equals(confirmedScope) && CommandRules.isComplete("purge", filters);
    }

    static String scope(Templates.Saved filters) {
        return AdminCommand.build("purge", params(filters), List.of()).command();
    }

    private void updateRunButton() {
        if (!this.confirmText.isEmpty() && !scope(this.currentFilters()).equals(this.confirmedScope)) {
            this.confirmText = "";
            if (this.confirmBox != null) {
                this.confirmBox.setValue("");
            }
        }

        Button run = this.runButton();
        if (run != null) {
            run.active = canRun(this.confirmText, this.confirmedScope, this.currentFilters());
        }
    }

    private static Map<String, String> params(Templates.Saved filters) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("t", filters.time);
        params.put("r", filters.world.isEmpty() ? "" : "#" + filters.world);
        params.put("i", String.join(",", filters.include));
        return params;
    }

    private AdminCommand.Result build() {
        return AdminCommand.build("purge", params(this.currentFilters()), this.optimize ? List.of("optimize") : List.of());
    }

    private void run() {
        if (!canRun(this.confirmText, this.confirmedScope, this.currentFilters())) {
            String problem = CommandRules.problemKey("purge", this.currentFilters());
            if (problem != null) {
                this.status = Lang.str(problem);
            }
        } else {
            AdminCommand.Result result = this.build();
            if (!result.fits()) {
                this.status = Lang.str("cpg.commands.too_long");
            } else {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.getConnection() != null) {
                    CoreProtectGui.expectResult(result.command());
                    minecraft.getConnection().sendCommand(result.command());
                    Telemetry.count("sent.purge");
                    Templates.remember("purge", this.currentFilters());
                    CoreProtectGui.notice(Lang.str("cpg.commands.sent", "/" + result.command()));
                    Mc.setScreen(this.parent);
                }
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return unwritten(event) ? true : this.stack.pressed(event.x(), event.y()) || super.mouseClicked(event, doubled);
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
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        DialogChrome.fieldBacking(graphics, this.layout.left(), this.confirmBox.getY(), this.layout.right(), this.confirmBox.getY() + 18);
    }

    @Override
    protected List<Layout.Slot> footerSlots(int count) {
        return FormLayout.footer(this.layout.left(), this.layout.contentWidth(), count);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.pendingFocus >= 0 && this.pendingFocus < this.children().size()) {
            this.setFocused(this.children().get(this.pendingFocus));
        }

        this.pendingFocus = -1;
        this.updateRunButton();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        int right = this.layout.right();
        this.stack.paint(graphics, mouseX, mouseY);
        String label = Lang.str("cpg.commands.purge.confirm_label", "PURGE");
        TextFit.Line fitted = TextFit.line(label, this.layout.contentWidth(), this.font::width);
        graphics.text(this.font, fitted.text(), left, this.confirmLabelY + 1, this.confirmed() ? t.added : t.muted, t.shadow());
        if (fitted.cut() && mouseX >= left && mouseX < right && mouseY >= this.confirmLabelY && mouseY < this.confirmLabelY + 10) {
            Draw.tooltipNow(graphics, this.font, this.font.split(Component.literal(label), 220), mouseX, mouseY);
        }

        AdminCommand.Result preview = this.build();
        SettingRow.paintNote(
            graphics,
            this.font,
            preview.fits() ? Lang.str("cpg.commands.preview", preview.command()) : Lang.str("cpg.commands.too_long"),
            left,
            right,
            this.previewY,
            2,
            preview.fits() ? t.muted : t.removed,
            mouseX,
            mouseY
        );
        SettingRow.paintNote(graphics, this.font, this.status, left, right, this.previewY + 22, 1, t.removed, mouseX, mouseY);
    }
}
