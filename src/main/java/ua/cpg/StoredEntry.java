package ua.cpg;

public record StoredEntry(
    String at, String actor, String verb, int count, String itemId, boolean added, String world, int x, int y, int z, int grouped, long ageInstant
) {
    public String key() {
        return this.at + "|" + this.actor + "|" + this.verb + "|" + this.count + "|" + this.itemId;
    }

    public String blockKey() {
        return this.world + ":" + this.x + ":" + this.y + ":" + this.z;
    }
}
