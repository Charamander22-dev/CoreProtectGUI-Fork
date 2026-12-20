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
    private static final int DOCK_W = 390;
    private static final int HEADER_H = 17;
    private static final int ACTIONS_H = 21;
    private static final int PARAMS_H = 20;
    private static final int ROW_H = 16;
    private static final int MAX_VISIBLE_ROWS = 7;

    private static final List<String> TIMES = List.of("10m", "30m", "1h", "3h", "6h", "12h", "1d", "3d", "7d", "30d");
    private static final List<String> RADII = List.of("5", "10", "25", "50", "75", "100", "#global", "#worldedit");
    private static final List<String> ACTIONS = List.of("", "block", "+block", "-block", "container", "kill", "chat", "command");

    private record Pill(String label, String tooltip, int x, int y, int w, int h, int accent, Runnable leftAction, Runnable rightAction) {
        Pill(String label, String tooltip, int x, int y, int w, int h, int accent, Runnable leftAction) {
            this(label, tooltip, x, y, w, h, accent, leftAction, leftAction);
        }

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
        return HEADER_H + ACTIONS_H + PARAMS_H + listH;
    }

    private static int clampX(int x, int screenW) {
        return Math.max(2, Math.min(x, Math.max(2, screenW - DOCK_W - 2)));
    }

    private static int clampY(int y, int screenH, int h) {
        return Math.max(2, Math.min(y, Math.max(2, screenH - h - 20)));
    }

    private static String activeTime() {
        String t = Config.get().dockTime;
        return (t == null || t.isBlank()) ? "1h" : t;
    }

    private static String activeRadius() {
        String r = Config.get().dockRadius;
        return (r == null || r.isBlank()) ? "100" : r;
    }

    private static String activeAction() {
        String a = Config.get().dockAction;
        return a == null ? "" : a;
    }

    private static String cycle(List<String> list, String cur, int delta) {
        int idx = list.indexOf(cur);
        if (idx < 0) idx = 0;
        int next = Math.floorMod(idx + delta, list.size());
        return list.get(next);
    }

    private static String buildRowCmd(String verb, String actor, boolean preview) {
        StringBuilder sb = new StringBuilder("co ").append(verb);
        if (actor != null && !actor.isBlank()) {
            sb.append(" u:").append(actor);
        }
        sb.append(" t:").append(activeTime());
        sb.append(" r:").append(activeRadius());
        String act = activeAction();
        if (!act.isEmpty()) {
            sb.append(" a:").append(act);
        }
        if (preview) {
            sb.append(" #preview");
        }
        return sb.toString();
    }

    private void rebuildPills() {
        this.pills.clear();
        Config cfg = Config.get();
        int x = this.getX();
        int y = this.getY();

        // Header right-side toggles
        int collapseW = 14;
        int collapseX = x + DOCK_W - collapseW - 3;
        this.pills.add(new Pill(
            cfg.chatDockCollapsed ? "+" : "-",
            cfg.chatDockCollapsed ? "Expand CoreProtect dock" : "Collapse CoreProtect dock",
            collapseX, y + 2, collapseW, 13, 0xFF3A4454,
            () -> {
                cfg.chatDockCollapsed = !cfg.chatDockCollapsed;
                cfg.save();
                this.setHeight(computeHeight());
                this.setY(clampY(this.getY(), this.screenH, this.getHeight()));
            }
        ));

        String quietLabel = cfg.nonIntrusiveMode ? "Quiet:ON" : "Auto:ON";
        int quietW = 50;
        int quietX = collapseX - quietW - 3;
        int quietAccent = cfg.nonIntrusiveMode ? 0xFF1F6F50 : 0xFF9C5B19;
        this.pills.add(new Pill(
            quietLabel,
            cfg.nonIntrusiveMode
                ? "Non-Intrusive Mode: ON\nKeeps CoreProtect in chat & never blurs/blinds your screen.\nClick to switch to classic Auto-Open."
                : "Auto-Open Mode: ON\nOpens full CoreProtect window automatically.\nClick to switch to Non-Intrusive Mode.",
            quietX, y + 2, quietW, 13, quietAccent,
            () -> {
                cfg.nonIntrusiveMode = !cfg.nonIntrusiveMode;
                cfg.save();
                CoreProtectGui.notice(cfg.nonIntrusiveMode ? "CoreProtect: Non-Intrusive Mode ON" : "CoreProtect: Auto-Open Mode ON");
            }
        ));

        String popLabel = cfg.autoOpenChat ? "ChatPop:ON" : "ChatPop:OFF";
        int popW = 64;
        int popX = quietX - popW - 3;
        int popAccent = cfg.autoOpenChat ? 0xFF235789 : 0xFF3A4454;
        this.pills.add(new Pill(
            popLabel,
            cfg.autoOpenChat
                ? "Open Chat on lookup: ON\nInspecting/lookup opens Chat so this dock shows without blinding you."
                : "Open Chat on lookup: OFF\nStay in-game; press T whenever you want to see the dock.",
            popX, y + 2, popW, 13, popAccent,
            () -> {
                cfg.autoOpenChat = !cfg.autoOpenChat;
                cfg.save();
                CoreProtectGui.notice(cfg.autoOpenChat ? "CoreProtect: Open Chat on lookup ON" : "CoreProtect: Open Chat on lookup OFF");
            }
        ));

        if (cfg.chatDockCollapsed) {
            return;
        }

        // Row 1: Main quick actions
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
        String[] tips = {
            rows > 0 ? "Open full CoreProtect table (" + rows + " rows)" : "Open CoreProtect Commands menu",
            "LClick: Toggle Inspector (/co i)\nRClick: Fill /co i in chat",
            "LClick: Open Lookup GUI (" + activeTime() + ", r:" + activeRadius() + ")\nRClick: Fill /" + buildRowCmd("l", null, false),
            "LClick: Open Rollback GUI (" + activeTime() + ", r:" + activeRadius() + ")\nRClick: Fill /" + buildRowCmd("rb", null, false),
            "LClick: Open Restore GUI (" + activeTime() + ", r:" + activeRadius() + ")\nRClick: Fill /" + buildRowCmd("rs", null, false),
            "Fill /co undo in chat (no autosend)",
            "Open full CoreProtect Commands & Settings"
        };
        int[] accents = {
            rows > 0 ? 0xFF1E6A8A : 0xFF2D3542,
            0xFF2D3542,
            0xFF2D4A68,
            0xFF6B2D2D,
            0xFF265C3A,
            0xFF4B3D28,
            0xFF2D3542
        };
        Runnable[] leftActions = {
            CoreProtectGui::openLastOrHistory,
            () -> sendCommand("co i"),
            () -> Mc.setScreen(new LookupScreen(this.parent).prefill(null, activeTime(), activeRadius())),
            () -> Mc.setScreen(new RollbackScreen(this.parent).prefill(null, activeTime(), activeRadius())),
            () -> Mc.setScreen(new RestoreScreen(this.parent).prefill(null, activeTime(), activeRadius())),
            () -> Mc.setScreen(new ChatScreen("/co undo", false)),
            () -> Mc.setScreen(new CommandsScreen(this.parent))
        };
        Runnable[] rightActions = {
            CoreProtectGui::openLastOrHistory,
            () -> Mc.setScreen(new ChatScreen("/co i", false)),
            () -> Mc.setScreen(new ChatScreen("/" + buildRowCmd("l", null, false), false)),
            () -> Mc.setScreen(new ChatScreen("/" + buildRowCmd("rb", null, false), false)),
            () -> Mc.setScreen(new ChatScreen("/" + buildRowCmd("rs", null, false), false)),
            () -> Mc.setScreen(new ChatScreen("/co undo", false)),
            () -> Mc.setScreen(new CommandsScreen(this.parent))
        };

        int totalGaps = gap * (labels.length - 1);
        int each = (avail - totalGaps) / labels.length;
        int extra = avail - totalGaps - each * labels.length;
        for (int i = 0; i < labels.length; i++) {
            int w = each + (i == 0 ? extra : 0);
            this.pills.add(new Pill(labels[i], tips[i], bx, by, w, bh, accents[i], leftActions[i], rightActions[i]));
            bx += w + gap;
        }

        // Row 2: Live Parameter Bar (Time, Radius, Action, Apply, Cancel)
        int py = y + HEADER_H + ACTIONS_H + 2;
        int ph = 15;
        int px = x + 4;

        String tLbl = "Time: " + activeTime();
        String rLbl = "Rad: " + activeRadius();
        String aLbl = "Act: " + (activeAction().isEmpty() ? "all" : activeAction());

        int tW = 74;
        int rW = 92;
        int aW = 88;
        int applyW = 54;
        int cancelW = avail - (tW + rW + aW + applyW + gap * 4);

        this.pills.add(new Pill(
            tLbl,
            "Duration (t:" + activeTime() + ")\nLClick: Next (" + cycle(TIMES, activeTime(), 1) + ")\nRClick: Prev (" + cycle(TIMES, activeTime(), -1) + ")",
            px, py, tW, ph, 0xFF283447,
            () -> {
                cfg.dockTime = cycle(TIMES, activeTime(), 1);
                cfg.save();
            },
            () -> {
                cfg.dockTime = cycle(TIMES, activeTime(), -1);
                cfg.save();
            }
        ));
        px += tW + gap;

        this.pills.add(new Pill(
            rLbl,
            "Radius (r:" + activeRadius() + ", server max 100 or #global)\nLClick: Next (" + cycle(RADII, activeRadius(), 1) + ")\nRClick: Prev (" + cycle(RADII, activeRadius(), -1) + ")",
            px, py, rW, ph, 0xFF283447,
            () -> {
                cfg.dockRadius = cycle(RADII, activeRadius(), 1);
                cfg.save();
            },
            () -> {
                cfg.dockRadius = cycle(RADII, activeRadius(), -1);
                cfg.save();
            }
        ));
        px += rW + gap;

        String nextAct = cycle(ACTIONS, activeAction(), 1);
        String prevAct = cycle(ACTIONS, activeAction(), -1);
        this.pills.add(new Pill(
            aLbl,
            "Action filter (" + (activeAction().isEmpty() ? "all" : "a:" + activeAction()) + ")\nLClick: Next (" + (nextAct.isEmpty() ? "all" : nextAct) + ")\nRClick: Prev (" + (prevAct.isEmpty() ? "all" : prevAct) + ")",
            px, py, aW, ph, 0xFF283447,
            () -> {
                cfg.dockAction = nextAct;
                cfg.save();
            },
            () -> {
                cfg.dockAction = prevAct;
                cfg.save();
            }
        ));
        px += aW + gap;

        this.pills.add(new Pill(
            "Apply",
            "Apply active #preview rollback/restore\nFills /co apply in chat (no autosend)",
            px, py, applyW, ph, 0xFF215E40,
            () -> Mc.setScreen(new ChatScreen("/co apply", false))
        ));
        px += applyW + gap;

        this.pills.add(new Pill(
            "Cancel",
            "Cancel active #preview\nLClick: Run /co cancel\nRClick: Fill /co cancel in chat",
            px, py, cancelW, ph, 0xFF5C2B2B,
            () -> sendCommand("co cancel"),
            () -> Mc.setScreen(new ChatScreen("/co cancel", false))
        ));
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

        String hoveredTip = null;
        for (Pill p : this.pills) {
            boolean hit = p.hit(mouseX, mouseY);
            drawPill(graphics, font, p, hit);
            if (hit && p.tooltip != null && !p.tooltip.isEmpty()) {
                hoveredTip = p.tooltip;
            }
        }

        if (!cfg.chatDockCollapsed) {
            Lookup lookup = CoreProtectGui.lastLookup();
            if (lookup != null && !lookup.rows().isEmpty()) {
                List<Row> list = lookup.rows();
                int maxScroll = Math.max(0, list.size() - MAX_VISIBLE_ROWS);
                if (this.scrollOffset > maxScroll) {
                    this.scrollOffset = maxScroll;
                }

                int listTop = y + HEADER_H + ACTIONS_H + PARAMS_H;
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
                    graphics.text(font, age, tx, ry + 4, 0xFF94A3B8, false);
                    tx += font.width(age) + 4;
                    graphics.text(font, sign, tx, ry + 4, signCol, false);
                    tx += font.width(sign) + 4;

                    int rightReserve = hovered ? 164 : 6;
                    int maxTextW = Math.max(30, (x + w - rightReserve) - tx);
                    String clipped = font.plainSubstrByWidth(line, maxTextW);
                    graphics.text(font, clipped, tx, ry + 4, 0xFFE2E8F0, false);

                    if (hovered && actor != null && !actor.isBlank()) {
                        String lookupCmd = buildRowCmd("l", actor, false);
                        String prevCmd = buildRowCmd("rb", actor, true);
                        String rbCmd = buildRowCmd("rb", actor, false);
                        String rsCmd = buildRowCmd("rs", actor, false);

                        int px = x + w - 162;
                        Pill pUser = new Pill("User", "Copy username: " + actor, px, ry + 1, 28, 14, 0xFF3E4C63, () -> copyText(actor));
                        Pill pLook = new Pill(
                            "L",
                            "Lookup " + actor + "\nLClick: Run /" + lookupCmd + "\nRClick: Fill in chat",
                            px + 30, ry + 1, 16, 14, 0xFF2A5B84,
                            () -> sendCommand(lookupCmd),
                            () -> Mc.setScreen(new ChatScreen("/" + lookupCmd, false))
                        );
                        Pill pPrev = new Pill(
                            "Prev",
                            "Preview Rollback (#preview)\nLClick: Run /" + prevCmd + "\nRClick: Fill in chat",
                            px + 48, ry + 1, 28, 14, 0xFF235789,
                            () -> sendCommand(prevCmd),
                            () -> Mc.setScreen(new ChatScreen("/" + prevCmd, false))
                        );
                        Pill pRb = new Pill(
                            "RB",
                            "Rollback\nLClick: Fill /" + rbCmd + "\nRClick: Copy command",
                            px + 78, ry + 1, 24, 14, 0xFF7A2E2E,
                            () -> Mc.setScreen(new ChatScreen("/" + rbCmd, false)),
                            () -> copyText("/" + rbCmd)
                        );
                        Pill pRs = new Pill(
                            "RS",
                            "Restore\nLClick: Fill /" + rsCmd + "\nRClick: Copy command",
                            px + 104, ry + 1, 24, 14, 0xFF265C3A,
                            () -> Mc.setScreen(new ChatScreen("/" + rsCmd, false)),
                            () -> copyText("/" + rsCmd)
                        );
                        Pill pCp = new Pill(
                            "CP",
                            "Copy Command\nLClick: Copy /" + rbCmd + "\nRClick: Copy /" + rsCmd,
                            px + 130, ry + 1, 28, 14, 0xFF3A4454,
                            () -> copyText("/" + rbCmd),
                            () -> copyText("/" + rsCmd)
                        );

                        Pill[] rPills = {pUser, pLook, pPrev, pRb, pRs, pCp};
                        boolean pillHit = false;
                        for (Pill rp : rPills) {
                            this.rowPills.add(rp);
                            boolean hit = rp.hit(mouseX, mouseY);
                            drawPill(graphics, font, rp, hit);
                            if (hit) {
                                hoveredTip = rp.tooltip;
                                pillHit = true;
                            }
                        }
                        if (!pillHit) {
                            hoveredTip = age + " ago · " + line + "\nLClick: Open full table\nRClick: Fill /" + rbCmd;
                        }
                    }
                }

                int footerY = listTop + 2 + visible * ROW_H + 1;
                if (lookup.totalPages() > 1) {
                    int cur = lookup.currentPage();
                    int tot = lookup.totalPages();
                    String prevPageCmd = cur > 1 ? lookup.commandForPage(cur - 1) : null;
                    String nextPageCmd = cur < tot ? lookup.commandForPage(cur + 1) : null;
                    if (prevPageCmd == null && cur > 1) prevPageCmd = "co l " + (cur - 1);
                    if (nextPageCmd == null && cur < tot) nextPageCmd = "co l " + (cur + 1);
                    String prevClean = prevPageCmd != null ? prevPageCmd.replaceFirst("^/+", "") : null;
                    String nextClean = nextPageCmd != null ? nextPageCmd.replaceFirst("^/+", "") : null;

                    int navX = x + w - 42;
                    if (prevClean != null) {
                        Pill pPrevPage = new Pill("<", "Previous page (" + (cur - 1) + "/" + tot + ")\n/" + prevClean, navX, footerY - 1, 18, 11, 0xFF283447, () -> {
                            this.scrollOffset = 0;
                            sendCommand(prevClean);
                        });
                        this.rowPills.add(pPrevPage);
                        boolean hit = pPrevPage.hit(mouseX, mouseY);
                        drawPill(graphics, font, pPrevPage, hit);
                        if (hit) hoveredTip = pPrevPage.tooltip;
                    }
                    if (nextClean != null) {
                        Pill pNextPage = new Pill(">", "Next page (" + (cur + 1) + "/" + tot + ")\n/" + nextClean, navX + 20, footerY - 1, 18, 11, 0xFF283447, () -> {
                            this.scrollOffset = 0;
                            sendCommand(nextClean);
                        });
                        this.rowPills.add(pNextPage);
                        boolean hit = pNextPage.hit(mouseX, mouseY);
                        drawPill(graphics, font, pNextPage, hit);
                        if (hit) hoveredTip = pNextPage.tooltip;
                    }

                    String hint = "Page " + cur + "/" + tot + " · Hover buttons for commands · LClick/RClick Time & Rad";
                    graphics.text(font, font.plainSubstrByWidth(hint, w - 52), x + 5, footerY, 0xFF8BE9FD, false);
                } else {
                    String hint = list.size() > MAX_VISIBLE_ROWS
                        ? ("Scroll " + (this.scrollOffset + 1) + "-" + Math.min(list.size(), this.scrollOffset + visible) + "/" + list.size() + " · User=Copy · L=Lookup · Prev=#preview · RB/RS=Fill")
                        : "Hover any button for command · LClick/RClick Time & Rad to change";
                    graphics.text(font, font.plainSubstrByWidth(hint, w - 10), x + 5, footerY, 0xFF7B8794, false);
                }
            }
        }

        if (hoveredTip != null) {
            Draw.tooltipNow(graphics, font, Component.literal(hoveredTip), mouseX, mouseY);
        }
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
        boolean right = event.button() == 1;
        this.rebuildPills();
        for (Pill p : this.pills) {
            if (p.hit(mx, my)) {
                (right ? p.rightAction : p.leftAction).run();
                return true;
            }
        }
        for (Pill p : this.rowPills) {
            if (p.hit(mx, my)) {
                (right ? p.rightAction : p.leftAction).run();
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
            int listTop = this.getY() + HEADER_H + ACTIONS_H + PARAMS_H + 2;
            if (lookup != null && !lookup.rows().isEmpty() && my >= listTop) {
                int rel = (int)((my - listTop) / ROW_H);
                int idx = this.scrollOffset + rel;
                if (rel >= 0 && rel < MAX_VISIBLE_ROWS && idx < lookup.rows().size()) {
                    Row row = lookup.rows().get(idx);
                    if (right) {
                        String rb = buildRowCmd("rb", row.entry().cleanActor(), false);
                        Mc.setScreen(new ChatScreen("/" + rb, false));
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
