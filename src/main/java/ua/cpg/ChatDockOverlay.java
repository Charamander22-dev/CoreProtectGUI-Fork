package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ChatDockOverlay extends AbstractWidget {
    private static final int DOCK_W = 340;
    private static final int HEADER_H = 17;
    private static final int ACTIONS_H = 22;
    private static final int ROW_H = 15;
    private static final int MAX_VISIBLE_ROWS = 7;

    private record Pill(String label, int x, int y, int w, int h, int accent, Runnable action) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final Screen parent;
    private final int screenW;
    private final int screenH;
    private final List<Pill> pills = new ArrayList<>();
    private final List<Pill> rowPills = new ArrayList<>();
    private int scrollOffset;
    private boolean dragging;
    private double dragOffX;
    private double dragOffY;

    public ChatDockOverlay(Screen parent, int screenW, int screenH) {
        super(
            clampX(Config.get().chatDockX, screenW),
            clampY(Config.get().chatDockY, screenH, computeHeight()),
            DOCK_W,
            computeHeight(),
            Component.literal("CoreProtect Dock")
        );
        this.parent = parent;
        this.screenW = screenW;
        this.screenH = screenH;
    }

    private static int computeHeight() {
        Config cfg = Config.get();
        if (cfg.chatDockCollapsed) {
            return HEADER_H;
        }
        int rows = CoreProtectGui.lastRowCount();
        int visibleRows = Math.min(rows, MAX_VISIBLE_ROWS);
        int listH = visibleRows > 0 ? visibleRows * ROW_H + 14 : 0;
        return HEADER_H + ACTIONS_H + listH;
    }

    private static int clampX(int x, int screenW) {
        return Math.max(2, Math.min(x, Math.max(2, screenW - DOCK_W - 2)));
    }

    private static int clampY(int y, int screenH, int h) {
        return Math.max(2, Math.min(y, Math.max(2, screenH - h - 20)));
    }

    private void rebuildPills() {
        this.pills.clear();
        Config cfg = Config.get();
        int x = this.getX();
        int y = this.getY();

        int collapseW = 14;
        int collapseX = x + DOCK_W - collapseW - 3;
        this.pills.add(new Pill(cfg.chatDockCollapsed ? "+" : "-", collapseX, y + 2, collapseW, 13, 0xFF3A4454, () -> {
            cfg.chatDockCollapsed = !cfg.chatDockCollapsed;
            cfg.save();
            this.setHeight(computeHeight());
            this.setY(clampY(this.getY(), this.screenH, this.getHeight()));
        }));

        String quietLabel = cfg.nonIntrusiveMode ? "Quiet:ON" : "Auto:ON";
        int quietW = 50;
        int quietX = collapseX - quietW - 3;
        int quietAccent = cfg.nonIntrusiveMode ? 0xFF1F6F50 : 0xFF9C5B19;
        this.pills.add(new Pill(quietLabel, quietX, y + 2, quietW, 13, quietAccent, () -> {
            cfg.nonIntrusiveMode = !cfg.nonIntrusiveMode;
            cfg.save();
            CoreProtectGui.notice(cfg.nonIntrusiveMode ? "CoreProtect: Non-Intrusive Mode ON" : "CoreProtect: Auto-Open Mode ON");
        }));

        String popLabel = cfg.autoOpenChat ? "ChatPop:ON" : "ChatPop:OFF";
        int popW = 64;
        int popX = quietX - popW - 3;
        int popAccent = cfg.autoOpenChat ? 0xFF235789 : 0xFF3A4454;
        this.pills.add(new Pill(popLabel, popX, y + 2, popW, 13, popAccent, () -> {
            cfg.autoOpenChat = !cfg.autoOpenChat;
            cfg.save();
            CoreProtectGui.notice(cfg.autoOpenChat ? "CoreProtect: Open Chat on lookup ON" : "CoreProtect: Open Chat on lookup OFF");
        }));

        if (cfg.chatDockCollapsed) {
            return;
        }

        int by = y + HEADER_H + 3;
        int bh = 16;
        int gap = 3;
        int bx = x + 4;
        int avail = DOCK_W - 8;

        int rows = CoreProtectGui.lastRowCount();
        String[] labels = {
            rows > 0 ? "Open(" + rows + ")" : "Open",
            "Inspect",
            "Lookup",
            "Rollback",
            "Restore",
            "Undo",
            "Cmds"
        };
        int[] accents = {
            rows > 0 ? 0xFF1E6A8A : 0xFF2D3542,
            0xFF2D3542,
            0xFF2D3542,
            0xFF6B2D2D,
            0xFF265C3A,
            0xFF4B3D28,
            0xFF2D3542
        };
        Runnable[] actions = {
            CoreProtectGui::openLastOrHistory,
            () -> sendCommand("co i"),
            () -> Mc.setScreen(new LookupScreen(this.parent)),
            () -> Mc.setScreen(new RollbackScreen(this.parent)),
            () -> Mc.setScreen(new RestoreScreen(this.parent)),
            () -> Mc.setScreen(new ChatScreen("/co undo", false)),
            () -> Mc.setScreen(new CommandsScreen(this.parent))
        };

        int totalGaps = gap * (labels.length - 1);
        int each = (avail - totalGaps) / labels.length;
        int extra = avail - totalGaps - each * labels.length;
        for (int i = 0; i < labels.length; i++) {
            int w = each + (i == 0 ? extra : 0);
            this.pills.add(new Pill(labels[i], bx, by, w, bh, accents[i], actions[i]));
            bx += w + gap;
        }
    }

    private static void sendCommand(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            mc.getConnection().sendCommand(cmd);
        }
    }

    private static void copyText(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
        CoreProtectGui.notice("Copied: " + text);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Config cfg = Config.get();
        int desiredH = computeHeight();
        if (this.getHeight() != desiredH) {
            this.setHeight(desiredH);
            this.setY(clampY(this.getY(), this.screenH, desiredH));
        }
        this.rebuildPills();
        this.rowPills.clear();

        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        Font font = Minecraft.getInstance().font;

        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xCC4CC9F0);
        graphics.fill(x, y, x + w, y + h, 0xD8141820);
        graphics.fill(x, y, x + w, y + HEADER_H, 0xEE1C2330);
        if (!cfg.chatDockCollapsed) {
            graphics.fill(x, y + HEADER_H, x + w, y + HEADER_H + 1, 0x804CC9F0);
        }

        int rows = CoreProtectGui.lastRowCount();
        String title = "CoreProtect";
        graphics.text(font, title, x + 5, y + 4, 0xFF4CC9F0, false);
        String badge = rows > 0 ? ("· " + rows + " rows") : "· ready";
        graphics.text(font, badge, x + 5 + font.width(title) + 4, y + 4, rows > 0 ? 0xFF8BE9FD : 0xFF8892A0, false);

        for (Pill p : this.pills) {
            drawPill(graphics, font, p, p.hit(mouseX, mouseY));
        }

        if (cfg.chatDockCollapsed) {
            return;
        }

        Lookup lookup = CoreProtectGui.lastLookup();
        if (lookup == null || lookup.rows().isEmpty()) {
            return;
        }

        List<Row> list = lookup.rows();
        int maxScroll = Math.max(0, list.size() - MAX_VISIBLE_ROWS);
        if (this.scrollOffset > maxScroll) {
            this.scrollOffset = maxScroll;
        }

        int listTop = y + HEADER_H + ACTIONS_H;
        graphics.fill(x, listTop, x + w, listTop + 1, 0x504CC9F0);
        int visible = Math.min(list.size(), MAX_VISIBLE_ROWS);

        for (int i = 0; i < visible; i++) {
            int idx = this.scrollOffset + i;
            if (idx >= list.size()) {
                break;
            }
            Row row = list.get(idx);
            LogEntry e = row.entry();
            int ry = listTop + 2 + i * ROW_H;
            boolean hovered = mouseX >= x + 2 && mouseX < x + w - 2 && mouseY >= ry && mouseY < ry + ROW_H;
            if (hovered) {
                graphics.fill(x + 2, ry, x + w - 2, ry + ROW_H, 0x552E4A66);
            } else if (i % 2 == 1) {
                graphics.fill(x + 2, ry, x + w - 2, ry + ROW_H, 0x22FFFFFF);
            }

            String age = formatAge(e);
            String sign = e.added() ? "+" : "-";
            int signCol = e.added() ? 0xFF50FA7B : 0xFFFF5555;
            String actor = e.cleanActor();
            String item = row.displayName().getString();
            String line = actor + " " + e.verb() + " " + item;

            int tx = x + 5;
            graphics.text(font, age, tx, ry + 3, 0xFF94A3B8, false);
            tx += font.width(age) + 4;
            graphics.text(font, sign, tx, ry + 3, signCol, false);
            tx += font.width(sign) + 4;

            int rightReserve = hovered ? 116 : 6;
            int maxTextW = Math.max(30, (x + w - rightReserve) - tx);
            String clipped = font.plainSubstrByWidth(line, maxTextW);
            graphics.text(font, clipped, tx, ry + 3, 0xFFE2E8F0, false);

            if (hovered) {
                String prevCmd = Rollback.broadCommand(row, "rollback", "1h", "100", true);
                String rbCmd = Rollback.broadCommand(row, "rollback", "1h", "100", false);
                String rsCmd = Rollback.broadCommand(row, "restore", "1h", "100", false);
                if (prevCmd != null && rbCmd != null && rsCmd != null) {
                    int px = x + w - 114;
                    Pill pPrev = new Pill("Prev", px, ry + 1, 28, 13, 0xFF235789, () -> sendCommand(prevCmd));
                    Pill pRb = new Pill("RB", px + 30, ry + 1, 24, 13, 0xFF7A2E2E, () -> Mc.setScreen(new ChatScreen("/" + rbCmd, false)));
                    Pill pRs = new Pill("RS", px + 56, ry + 1, 24, 13, 0xFF265C3A, () -> Mc.setScreen(new ChatScreen("/" + rsCmd, false)));
                    Pill pCp = new Pill("CP", px + 82, ry + 1, 28, 13, 0xFF3A4454, () -> copyText("/" + rbCmd));
                    this.rowPills.add(pPrev);
                    this.rowPills.add(pRb);
                    this.rowPills.add(pRs);
                    this.rowPills.add(pCp);
                    drawPill(graphics, font, pPrev, pPrev.hit(mouseX, mouseY));
                    drawPill(graphics, font, pRb, pRb.hit(mouseX, mouseY));
                    drawPill(graphics, font, pRs, pRs.hit(mouseX, mouseY));
                    drawPill(graphics, font, pCp, pCp.hit(mouseX, mouseY));
                }
            }
        }

        int footerY = listTop + 2 + visible * ROW_H + 1;
        String hint = list.size() > MAX_VISIBLE_ROWS
            ? ("Scroll (" + (this.scrollOffset + 1) + "-" + Math.min(list.size(), this.scrollOffset + visible) + "/" + list.size() + ") · Click=Full GUI · RClick=Fill RB")
            : "Click row=Full GUI · Right-click=Fill Rollback (1h, r:100)";
        graphics.text(font, font.plainSubstrByWidth(hint, w - 10), x + 5, footerY, 0xFF7B8794, false);
    }

    private static String formatAge(LogEntry e) {
        double amt = e.amount();
        String num = Math.abs(amt - Math.rint(amt)) < 0.05 ? String.valueOf((long)Math.rint(amt)) : String.format(java.util.Locale.ROOT, "%.1f", amt);
        return num + e.unit();
    }

    private static void drawPill(GuiGraphicsExtractor graphics, Font font, Pill p, boolean hover) {
        int bg = hover ? brighten(p.accent) : p.accent;
        graphics.fill(p.x, p.y, p.x + p.w, p.y + p.h, bg);
        graphics.fill(p.x, p.y, p.x + p.w, p.y + 1, hover ? 0x66FFFFFF : 0x26FFFFFF);
        int tw = font.width(p.label);
        int tx = p.x + Math.max(2, (p.w - tw) / 2);
        int ty = p.y + (p.h - 8) / 2;
        graphics.text(font, p.label, tx, ty, 0xFFF2F5FA, false);
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 28);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 28);
        int b = Math.min(255, (argb & 0xFF) + 28);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!this.isMouseOver(mouseX, mouseY) || Config.get().chatDockCollapsed) {
            return false;
        }
        Lookup lookup = CoreProtectGui.lastLookup();
        if (lookup == null || lookup.rows().size() <= MAX_VISIBLE_ROWS) {
            return false;
        }
        int maxScroll = lookup.rows().size() - MAX_VISIBLE_ROWS;
        this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset + (scrollY > 0 ? -1 : 1)));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mx = event.x();
        double my = event.y();
        if (!this.isMouseOver(mx, my)) {
            return false;
        }
        this.rebuildPills();
        for (Pill p : this.pills) {
            if (p.hit(mx, my)) {
                p.action.run();
                return true;
            }
        }
        for (Pill p : this.rowPills) {
            if (p.hit(mx, my)) {
                p.action.run();
                return true;
            }
        }
        if (my >= this.getY() && my < this.getY() + HEADER_H) {
            this.dragging = true;
            this.dragOffX = mx - this.getX();
            this.dragOffY = my - this.getY();
            return true;
        }
        if (!Config.get().chatDockCollapsed) {
            Lookup lookup = CoreProtectGui.lastLookup();
            int listTop = this.getY() + HEADER_H + ACTIONS_H + 2;
            if (lookup != null && !lookup.rows().isEmpty() && my >= listTop) {
                int rel = (int)((my - listTop) / ROW_H);
                int idx = this.scrollOffset + rel;
                if (rel >= 0 && rel < MAX_VISIBLE_ROWS && idx < lookup.rows().size()) {
                    Row row = lookup.rows().get(idx);
                    if (event.button() == 1) {
                        String rb = Rollback.broadCommand(row, "rollback", "1h", "100", false);
                        if (rb != null) {
                            Mc.setScreen(new ChatScreen("/" + rb, false));
                        }
                    } else {
                        CoreProtectGui.openLastOrHistory();
                    }
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!this.dragging) {
            return false;
        }
        int nx = clampX((int)Math.round(event.x() - this.dragOffX), this.screenW);
        int ny = clampY((int)Math.round(event.y() - this.dragOffY), this.screenH, this.getHeight());
        this.setX(nx);
        this.setY(ny);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragging) {
            this.dragging = false;
            Config cfg = Config.get();
            cfg.chatDockX = this.getX();
            cfg.chatDockY = this.getY();
            cfg.save();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
