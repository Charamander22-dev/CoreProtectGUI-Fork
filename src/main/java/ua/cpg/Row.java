package ua.cpg;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class Row {
    private static final DateTimeFormatter EXACT_TIME_DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final LogEntry entry;
    private final ItemStack detail;
    private final String exactTime;
    private final Component itemInfo;
    private ItemStack icon;
    private Component displayName;
    private String searchName;
    private List<Component> enchantments;
    private String enchantmentSummary;
    private List<String> extraLines;
    private String timeAgo;
    private String timeAgoLanguage;
    private Boolean rich;
    private Boolean customName;
    private CoProtParser.Location location;
    private LocalDateTime timestamp;
    private Integer timestampOffsetMinutes;
    private Long secondsAgo;
    private String teleportCommand;
    private long ageInstant;
    private static final Pattern ID_SHAPE = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");
    private static final Pattern LABELLED_ID = Pattern.compile("^[^:]{1,24}:\\s*(\\S+)$");
    private Component line;
    private Component locationLine;

    public Row(LogEntry entry, ItemStack detail, String exactTime) {
        this(entry, detail, exactTime, null);
    }

    public Row(LogEntry entry, ItemStack detail, String exactTime, Component itemInfo) {
        this.entry = entry;
        this.detail = detail;
        this.exactTime = exactTime;
        this.itemInfo = itemInfo;
        this.ageInstant = System.currentTimeMillis() / 1000L - entry.secondsAgo();
    }

    public long ageInstant() {
        return this.ageInstant;
    }

    void restoreAgeInstant(long epochSeconds) {
        this.ageInstant = epochSeconds > 0L ? epochSeconds : -1L;
    }

    public Component itemInfo() {
        return this.itemInfo;
    }

    public String serverName() {
        if (this.itemInfo == null) {
            return null;
        }

        String first = this.itemInfo.getString().split("\n", 2)[0].strip();
        return !first.isEmpty() && !isIdRestatement(first, this.entry.rawId()) ? first : null;
    }

    static boolean isIdRestatement(String line, String rawId) {
        if (line != null && rawId != null) {
            String candidate = line.strip();
            Matcher labelled = LABELLED_ID.matcher(candidate);
            if (labelled.matches()) {
                candidate = labelled.group(1);
            }

            return !ID_SHAPE.matcher(candidate).matches() ? false : idPath(candidate).equals(idPath(rawId));
        } else {
            return false;
        }
    }

    private static String idPath(String id) {
        String text = id.toLowerCase(Locale.ROOT).strip();

        while (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1);
        }

        int separator = text.lastIndexOf(58);
        return separator >= 0 ? text.substring(separator + 1) : text;
    }

    public Component serverNameStyled() {
        if (this.itemInfo != null && this.serverName() != null) {
            MutableComponent name = Component.empty();
            this.itemInfo.visit((style, text) -> {
                int newline = text.indexOf(10);
                String part = newline >= 0 ? text.substring(0, newline) : text;
                if (!part.isEmpty()) {
                    name.append(Component.literal(part).setStyle(style));
                }

                return newline >= 0 ? Optional.of(Boolean.TRUE) : Optional.empty();
            }, Style.EMPTY);
            return name.getString().isBlank() ? null : name;
        } else {
            return null;
        }
    }

    private ItemStack named(ItemStack stack) {
        String name = this.serverName();
        if (name == null || stack.isEmpty()) {
            return stack;
        }

        if (name.equals(stack.getItem().getDefaultInstance().getHoverName().getString())) {
            return stack;
        }

        Component styled = this.serverNameStyled();
        ItemStack renamed = stack.copy();
        renamed.set(DataComponents.CUSTOM_NAME, styled != null ? styled : Component.literal(name));
        return renamed;
    }

    public List<String> extraLines() {
        if (this.extraLines == null) {
            List<String> found = new ArrayList<>();
            if (this.itemInfo != null) {
                String[] lines = this.itemInfo.getString().split("\n");

                for (int i = 1; i < lines.length; i++) {
                    String line = lines[i].strip();
                    if (!line.isEmpty()) {
                        found.add(line);
                    }
                }
            }

            this.extraLines = List.copyOf(found);
        }

        return this.extraLines;
    }

    public LogEntry entry() {
        return this.entry;
    }

    public CoProtParser.Location location() {
        return this.location;
    }

    public boolean hasLocation() {
        return this.location != null;
    }

    void attachLocation(CoProtParser.Location value) {
        this.location = value;
    }

    void attachTeleport(String command) {
        this.teleportCommand = command;
    }

    public String teleportCommand() {
        return this.teleportCommand;
    }

    void keepLine(Component value) {
        this.line = value;
    }

    void keepLocationLine(Component value) {
        this.locationLine = value;
    }

    Component line() {
        return this.line;
    }

    Component locationLine() {
        return this.locationLine;
    }

    public boolean canTeleport() {
        return this.teleportCommand != null && !this.teleportCommand.isBlank();
    }

    public ItemStack detail() {
        return this.detail;
    }

    public String exactTime() {
        return this.exactTime;
    }

    public boolean hasDetail() {
        return this.detail != null && !this.detail.isEmpty();
    }

    public boolean hasExactTime() {
        return this.exactTime != null && !this.exactTime.isBlank();
    }

    public String identity() {
        if (!this.hasExactTime()) {
            return null;
        }

        StringBuilder key = new StringBuilder(this.exactTime)
            .append('|')
            .append(this.entry.cleanActor())
            .append('|')
            .append(this.entry.verb())
            .append('|')
            .append(this.entry.count())
            .append('|')
            .append(this.entry.rawId());
        if (this.location != null) {
            key.append('|')
                .append(this.location.world())
                .append(':')
                .append(this.location.x())
                .append(':')
                .append(this.location.y())
                .append(':')
                .append(this.location.z());
        }

        return key.toString();
    }

    public ItemStack icon() {
        if (this.icon == null) {
            if (this.hasDetail()) {
                this.icon = this.detail;
            } else if (this.entry.rawId() == null) {
                this.icon = ItemStack.EMPTY;
            } else {
                ItemStack base = Names.stack(this.entry.rawId());
                boolean book = this.entry.rawId().endsWith("enchanted_book");
                this.icon = this.named(this.extraLines().isEmpty() ? base : Enchantments.enrich(base, this.extraLines(), book));
            }
        }

        return this.icon;
    }

    public boolean isRich() {
        if (this.rich == null) {
            this.rich = !this.icon().getComponentsPatch().isEmpty();
        }

        return this.rich;
    }

    public boolean hasCustomName() {
        if (this.customName == null) {
            this.customName = !this.icon().isEmpty() && this.icon().get(DataComponents.CUSTOM_NAME) != null;
        }

        return this.customName;
    }

    public Component displayName() {
        if (this.displayName == null) {
            Component custom = this.icon().isEmpty() ? null : this.icon().get(DataComponents.CUSTOM_NAME);
            if (custom != null) {
                this.displayName = custom;
            } else if (this.hasDetail()) {
                this.displayName = this.detail.getStyledHoverName();
            } else {
                this.displayName = this.entry.rawId() == null ? Component.empty() : Names.display(this.entry.rawId());
            }
        }

        return this.displayName;
    }

    public String searchName() {
        if (this.searchName == null) {
            this.searchName = this.displayName().getString().toLowerCase(Locale.ROOT);
        }

        return this.searchName;
    }

    public LocalDateTime timestamp() {
        this.refreshTimestampForConfiguredOffset();
        return this.timestamp;
    }

    private void refreshTimestampForConfiguredOffset() {
        int offsetMinutes = this.hasExactTime() ? Config.get().serverUtcOffsetMinutes : 0;
        if (this.timestamp == null || this.timestampOffsetMinutes == null || this.timestampOffsetMinutes != offsetMinutes) {
            this.timestamp = null;
            this.timestampOffsetMinutes = offsetMinutes;
            this.secondsAgo = null;
            this.timeAgo = null;
            if (this.hasExactTime() && this.exactTime.length() >= 19) {
                try {
                    LocalDateTime serverClock = LocalDateTime.parse(this.exactTime.substring(0, 19), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    ZoneOffset serverZone = ZoneOffset.ofTotalSeconds(ServerOffset.stampOffsetMinutes(this.exactTime, offsetMinutes) * 60);
                    this.timestamp = serverClock.toInstant(serverZone).atZone(ZoneId.systemDefault()).toLocalDateTime();
                } catch (RuntimeException var4) {
                }
            }

            if (this.timestamp == null) {
                this.timestamp = ZonedDateTime.now().minusSeconds(this.entry.secondsAgo()).toLocalDateTime();
            }
        }
    }

    public String exactTimeLocal() {
        return !this.hasExactTime() ? null : this.timestamp().format(EXACT_TIME_DISPLAY);
    }

    public String timeAgo() {
        this.refreshTimestampForConfiguredOffset();
        Minecraft mc = Minecraft.getInstance();
        String language = mc != null && mc.options != null ? mc.options.languageCode : "";
        if (this.timeAgo == null || !language.equals(this.timeAgoLanguage)) {
            this.timeAgo = Names.timeAgo(this.secondsAgo());
            this.timeAgoLanguage = language;
        }

        return this.timeAgo;
    }

    public long secondsAgo() {
        this.refreshTimestampForConfiguredOffset();
        if (this.secondsAgo == null) {
            this.secondsAgo = this.hasExactTime()
                ? Math.max(0L, Duration.between(this.timestamp.atZone(ZoneId.systemDefault()), ZonedDateTime.now()).toSeconds())
                : this.entry.secondsAgo();
        }

        return this.secondsAgo;
    }

    public List<Component> enchantments() {
        if (this.enchantments == null) {
            List<Component> found = new ArrayList<>();
            ItemStack stack = this.icon();
            if (!stack.isEmpty()) {
                collect(stack.get(DataComponents.ENCHANTMENTS), found);
                collect(stack.get(DataComponents.STORED_ENCHANTMENTS), found);
            }

            this.enchantments = List.copyOf(found);
        }

        return this.enchantments;
    }

    public String enchantmentSummary() {
        if (this.enchantmentSummary == null) {
            StringBuilder builder = new StringBuilder();

            for (Component enchantment : this.enchantments()) {
                if (!builder.isEmpty()) {
                    builder.append(", ");
                }

                builder.append(enchantment.getString());
            }

            this.enchantmentSummary = builder.toString();
        }

        return this.enchantmentSummary;
    }

    private static void collect(ItemEnchantments source, List<Component> into) {
        if (source != null && !source.isEmpty()) {
            for (Entry<Holder<Enchantment>> entry : source.entrySet()) {
                into.add(Enchantment.getFullname((Holder<Enchantment>)entry.getKey(), entry.getIntValue()));
            }
        }
    }
}
