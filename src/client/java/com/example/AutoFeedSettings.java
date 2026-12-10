package com.example;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AutoFeedSettings {
    public enum TargetMode {
        COMMON("Common (bees, cows, turtles)", "COMMON"),
        ALL("All adult animals", "ALL");

        private final String label;
        private final String configValue;

        TargetMode(String label, String configValue) {
            this.label = label;
            this.configValue = configValue;
        }

        public String label() {
            return label;
        }

        public String configValue() {
            return configValue;
        }

        public static TargetMode fromConfig(String value) {
            if (value == null) {
                return COMMON;
            }
            for (TargetMode mode : values()) {
                if (mode.configValue.equalsIgnoreCase(value.trim())) {
                    return mode;
                }
            }
            return COMMON;
        }

        public TargetMode next() {
            return this == COMMON ? ALL : COMMON;
        }
    }

    private static final String ENABLED_KEY = "enabled";
    private static final String TARGET_MODE_KEY = "target_mode";
    private boolean enabled;
    private TargetMode targetMode;

    public AutoFeedSettings() {
        this(false, TargetMode.COMMON);
    }

    public AutoFeedSettings(boolean enabled, TargetMode targetMode) {
        this.enabled = enabled;
        this.targetMode = targetMode == null ? TargetMode.COMMON : targetMode;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void toggleEnabled() {
        enabled = !enabled;
    }

    public TargetMode getTargetMode() {
        return targetMode;
    }

    public void setTargetMode(TargetMode targetMode) {
        this.targetMode = targetMode == null ? TargetMode.COMMON : targetMode;
    }

    public void cycleTargetMode() {
        targetMode = targetMode.next();
    }

    public static AutoFeedSettings load() {
        Properties properties = new Properties();
        Path configPath = configPath();
        if (!Files.isRegularFile(configPath)) {
            return new AutoFeedSettings();
        }

        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
        } catch (IOException exception) {
            return new AutoFeedSettings();
        }

        boolean enabled = Boolean.parseBoolean(properties.getProperty(ENABLED_KEY, "false"));
        TargetMode targetMode = TargetMode.fromConfig(properties.getProperty(TARGET_MODE_KEY));
        return new AutoFeedSettings(enabled, targetMode);
    }

    public void save() {
        Path configPath = configPath();
        try {
            Files.createDirectories(configPath.getParent());
            Properties properties = new Properties();
            properties.setProperty(ENABLED_KEY, Boolean.toString(enabled));
            properties.setProperty(TARGET_MODE_KEY, targetMode.configValue());
            try (OutputStream output = Files.newOutputStream(configPath)) {
                properties.store(output, "Donutfarmer AutoFeed settings");
            }
        } catch (IOException ignored) {
            // The in-memory setting remains usable if the config file cannot be written.
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutfarmer-autofeed.properties");
    }
}
