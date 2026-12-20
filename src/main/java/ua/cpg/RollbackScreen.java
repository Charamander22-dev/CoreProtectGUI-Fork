package ua.cpg;

import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;

public final class RollbackScreen extends FilterCommandScreen {
    public RollbackScreen(Screen parent) {
        super(parent, "cpg.commands.rollback", "cpg.commands.rollback.summary", "rollback");
        this.time = "1h";
        this.radius = "100";
    }

    @Override
    protected String verb() {
        return "rollback";
    }

    @Override
    protected String runKey() {
        return "cpg.commands.rollback.run";
    }

    @Override
    protected String confirmKey() {
        return "cpg.commands.rollback.confirm";
    }

    @Override
    protected boolean hasPreview() {
        return true;
    }

    @Override
    protected String noteOrNull() {
        String chosen = this.action.toLowerCase(Locale.ROOT).strip();
        return !chosen.contains("container") && !chosen.contains("inventory") ? null : Lang.str("cpg.commands.rollback.preview_refused");
    }
}
