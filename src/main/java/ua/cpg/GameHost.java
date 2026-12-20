package ua.cpg;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

interface GameHost {
    GameHost REAL = new GameHost() {
        @Override
        public Object screen() {
            return Mc.screen();
        }

        @Override
        public void openTable(Lookup lookup, ViewMode mode) {
            Recorder.opened(mode == ViewMode.RAW ? "table_raw" : "table", lookup.title());
            Mc.setScreen(new CoProtScreen(lookup, mode));
        }

        @Override
        public void openReply(String command, List<String> lines) {
            Recorder.opened("reply", command);
            Mc.setScreen(new CommandReplyScreen(command, lines));
        }

        @Override
        public void openHelp(List<HelpEntry> entries) {
            Recorder.opened("help", entries.size() + " entries");
            Mc.setScreen(new HelpResultScreen(Mc.screen(), entries));
        }

        @Override
        public String server() {
            ServerData data = Minecraft.getInstance().getCurrentServer();
            return data == null ? null : data.ip;
        }

        @Override
        public long nowMillis() {
            return System.currentTimeMillis();
        }
    };

    Object screen();

    void openTable(Lookup var1, ViewMode var2);

    void openReply(String var1, List<String> var2);

    void openHelp(List<HelpEntry> var1);

    String server();

    long nowMillis();
}
