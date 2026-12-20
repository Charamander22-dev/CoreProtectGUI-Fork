package ua.cpg;

import net.minecraft.client.gui.screens.Screen;

public final class RestoreScreen extends FilterCommandScreen {
    public RestoreScreen(Screen parent) {
        super(parent, "cpg.commands.restore", "cpg.commands.restore.summary", "restore");
        this.time = "1h";
        this.radius = "100";
    }

    @Override
    protected String verb() {
        return "restore";
    }

    @Override
    protected String runKey() {
        return "cpg.commands.restore.run";
    }

    @Override
    protected String confirmKey() {
        return "cpg.commands.restore.confirm";
    }

    @Override
    protected boolean hasPreview() {
        return true;
    }
}
