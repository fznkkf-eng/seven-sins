package com.sevensins;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Every balance number, saved in config/sevensins.json. Times are in seconds, distances
 * in blocks, and 0.10 means 10%. A file with a bad value is rejected as a whole.
 */
public final class Config {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface Range {
        double min() default 0;
        double max() default 100000;
    }

    public static final class Display {
        /** "always", "holding" (only with the gem in a hand) or "off". */
        public String cooldownText = "always";
        public boolean readyMessage = true;
    }

    public static final class Pride {
        public double extraHearts = 2;
        @Range(max = 1) public double knockbackResistance = 0.10;
        public double damageBonus = 0.10;
        @Range(max = 1) public double highHealth = 0.8;
        public double highHealthBonus = 0.10;
        @Range(max = 1) public double lowHealth = 0.3;
        @Range(max = 1) public double lowHealthPenalty = 0.15;
        @Range(max = 1) public double healingPenalty = 0.10;
        @Range(max = 64) public double radius = 8;
        public double effectSeconds = 5;
        @Range(min = 1, max = 255) public int slownessLevel = 2;
        @Range(min = 1, max = 255) public int weaknessLevel = 1;
        public double cooldownSeconds = 45;
    }

    public static final class Lust {
        public double speedBonus = 0.10;
        @Range(max = 9) public double lostHearts = 1;
        @Range(max = 1) public double meleePenalty = 0.05;
        @Range(min = 0.05) public double regenEverySeconds = 2.5;
        public double regenAmount = 1;
        @Range(max = 64) public double regenRadius = 8;
        public double hitHeal = 1;
        public double hitHealDelaySeconds = 1;
        @Range(min = 1, max = 5) public int villagerDiscountLevel = 1;
        @Range(max = 64) public double charmRadius = 8;
        @Range(max = 64) public double calmRadius = 24;
        public double charmSeconds = 6;
        public double slowSeconds = 5;
        @Range(min = 1, max = 255) public int slownessLevel = 2;
        public double cooldownSeconds = 40;
    }

    public static final class Wrath {
        public double meleeBonus = 0.15;
        public double attackSpeedBonus = 0.10;
        public double maxRageBonus = 0.25;
        public double extraDamageTaken = 0.10;
        public double exhaustionPerTick = 0.005;
        public double berserkSeconds = 8;
        @Range(min = 1, max = 255) public int strengthLevel = 1;
        @Range(min = 1, max = 255) public int speedLevel = 2;
        @Range(min = 1, max = 255) public int hasteLevel = 1;
        public double cooldownSeconds = 60;
    }

    public static final class Greed {
        @Range(max = 9) public double lostHearts = 1;
        @Range(max = 1) public double speedPenalty = 0.05;
        public double xpBonus = 0.25;
        @Range(max = 10) public int fortuneBonus = 1;
        @Range(max = 10) public int lootingBonus = 1;
        @Range(max = 32) public double magnetRadius = 6;
        @Range(max = 5) public double magnetSpeed = 0.35;
        @Range(max = 32) public int scanRadius = 12;
        @Range(max = 500) public int maxMarkers = 96;
        public double sightSeconds = 10;
        public double cooldownSeconds = 90;
    }

    public static final class Envy {
        public double speedBonus = 0.10;
        @Range(max = 9) public double lostHearts = 1;
        public double strongerBonus = 0.15;
        @Range(max = 1) public double weakerPenalty = 0.05;
        @Range(max = 64) public double range = 16;
        public double maxCopySeconds = 30;
        public double cooldownSeconds = 50;
    }

    public static final class Sloth {
        public double extraHearts = 3;
        @Range(max = 1) public double speedPenalty = 0.10;
        @Range(max = 1) public double miningPenalty = 0.10;
        @Range(max = 1) public double hungerReduction = 0.25;
        @Range(min = 1, max = 255) public int sneakResistanceLevel = 1;
        public double stillSeconds = 2;
        @Range(min = 0.05) public double regenEverySeconds = 2.5;
        public double regenAmount = 1;
        @Range(max = 64) public double radius = 8;
        public double slowSeconds = 4;
        @Range(min = 1, max = 255) public int slownessLevel = 5;
        public double cooldownSeconds = 60;
    }

    public static final class Gluttony {
        public double extraHearts = 2;
        @Range(max = 1) public double speedPenalty = 0.05;
        public double extraHunger = 0.25;
        public double extraFood = 0.25;
        @Range(max = 20) public int killFood = 2;
        public double killSaturation = 0.3;
        public double killHeal = 2;
        @Range(max = 16) public double biteRange = 4;
        public double biteDamage = 6;
        public double cooldownSeconds = 30;
    }

    public static final class Sicnorp {
        public double extraHearts = 10;
        public double damageBonus = 1.0;
        public double attackSpeedBonus = 0.5;
        public double speedBonus = 0.3;
        @Range(max = 1) public double knockbackResistance = 1.0;
        public double safeFallDistance = 1000;
        @Range(min = 1, max = 255) public int resistanceLevel = 2;
        public double plotArmorCooldownSeconds = 60;
        public double lifeSteal = 0.5;
        @Range(max = 64) public double auraRadius = 6;
        @Range(min = 1, max = 255) public int weaknessLevel = 2;
        @Range(min = 1, max = 255) public int slownessLevel = 2;
    }

    public Display display = new Display();
    public Pride pride = new Pride();
    public Lust lust = new Lust();
    public Wrath wrath = new Wrath();
    public Greed greed = new Greed();
    public Envy envy = new Envy();
    public Sloth sloth = new Sloth();
    public Gluttony gluttony = new Gluttony();
    public Sicnorp sicnorp = new Sicnorp();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config current = new Config();

    public static Config get() {
        return current;
    }

    public static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    /** ok is false when the file was rejected and the old numbers stay in use. */
    public record Result(boolean ok, String message) {}

    /** Reads the file, creating it with the defaults if it does not exist. */
    public static Result load(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.toAbsolutePath().getParent());
                Files.writeString(file, GSON.toJson(new Config()), StandardCharsets.UTF_8);
                current = new Config();
                return new Result(true, "Created " + file.getFileName() + " with default numbers.");
            }
            JsonElement json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!json.isJsonObject()) return new Result(false, "The file is not a JSON object.");
            Config loaded = GSON.fromJson(json, Config.class);
            List<String> errors = new ArrayList<>();
            List<String> unknown = new ArrayList<>();
            check(loaded, json.getAsJsonObject(), "", errors, unknown);
            if (!errors.isEmpty()) return new Result(false, String.join("; ", errors));
            current = loaded;
            return new Result(true, unknown.isEmpty() ? "Config loaded."
                    : "Config loaded. Ignored unknown names: " + String.join(", ", unknown));
        } catch (IOException | RuntimeException | IllegalAccessException e) {
            return new Result(false, String.valueOf(e.getMessage()));
        }
    }

    private static void check(Object section, JsonObject json, String path, List<String> errors,
            List<String> unknown) throws IllegalAccessException {
        List<String> known = new ArrayList<>();
        for (Field field : section.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            known.add(field.getName());
            String name = path + field.getName();
            Object value = field.get(section);
            if (value == null) {
                errors.add(name + " is empty");
            } else if (value instanceof Number number) {
                Range range = field.getAnnotation(Range.class);
                double min = range == null ? 0 : range.min();
                double max = range == null ? 100000 : range.max();
                double n = number.doubleValue();
                if (!(n >= min && n <= max)) errors.add(name + " must be from " + min + " to " + max);
            } else if (value instanceof String text) {
                if (!List.of("always", "holding", "off").contains(text)) {
                    errors.add(name + " must be always, holding or off");
                }
            } else if (!(value instanceof Boolean)) {
                JsonElement child = json.get(field.getName());
                check(value, child != null && child.isJsonObject() ? child.getAsJsonObject()
                        : new JsonObject(), name + ".", errors, unknown);
            }
        }
        for (String key : json.keySet()) {
            if (!known.contains(key)) unknown.add(path + key);
        }
    }
}
