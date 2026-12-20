package ua.cpg;

interface LiveTable {
    boolean isIdle();

    boolean isLive(Lookup var1);

    void beginLive(Lookup var1);

    void pushLiveRow(Row var1);

    void endLive(Lookup var1);

    void applyLookup(Lookup var1);

    void showRawBecauseUnreadable();

    void clientTick();

    boolean databaseBusy();
}
