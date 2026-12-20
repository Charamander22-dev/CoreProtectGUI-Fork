package ua.cpg;

public record LogEntry(double amount, char unit, boolean added, String actor, String verb, int count, String rawId, String signText, int grouped) {
    public boolean isSign() {
        return this.signText != null;
    }

    public boolean isContainer() {
        return this.actor.startsWith("#");
    }

    public boolean isCreature() {
        return !this.isContainer() && !this.actor.startsWith(".") && Names.isEntity(this.cleanActor());
    }

    public String cleanActor() {
        return !this.actor.startsWith("#") && !this.actor.startsWith(".") ? this.actor : this.actor.substring(1);
    }

    public long secondsAgo() {
        double mult = switch (this.unit) {
            case 'd' -> 86400.0;
            case 'h' -> 3600.0;
            case 'm' -> 60.0;
            case 's' -> 1.0;
            case 'w' -> 604800.0;
            case 'y' -> 3.1536E7;
            default -> 1.0;
        };
        return (long)(this.amount * mult);
    }
}
