package ua.cpg;

import net.minecraft.client.gui.screens.Screen;

public final class LookupScreen extends FilterCommandScreen {
    public LookupScreen(Screen parent) {
        super(parent, "cpg.commands.lookup.title", "cpg.commands.lookup.summary", "lookup");
    }

    @Override
    protected String verb() {
        return "lookup";
    }

    @Override
    protected String runKey() {
        return "cpg.commands.lookup.run";
    }

    @Override
    protected String confirmKey() {
        return null;
    }
}
