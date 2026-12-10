package com.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoFeedSettingsTest {
    @Test
    void defaultsToDisabledCommonTargetMode() {
        AutoFeedSettings settings = new AutoFeedSettings();

        assertFalse(settings.isEnabled());
        assertEquals(AutoFeedSettings.TargetMode.COMMON, settings.getTargetMode());
    }

    @Test
    void togglingAndCyclingUpdateSettings() {
        AutoFeedSettings settings = new AutoFeedSettings();

        settings.toggleEnabled();
        settings.cycleTargetMode();

        assertTrue(settings.isEnabled());
        assertEquals(AutoFeedSettings.TargetMode.ALL, settings.getTargetMode());
        assertEquals(AutoFeedSettings.TargetMode.COMMON, settings.getTargetMode().next());
    }

    @Test
    void unknownConfigValueFallsBackToCommon() {
        assertEquals(
                AutoFeedSettings.TargetMode.COMMON,
                AutoFeedSettings.TargetMode.fromConfig("not-a-valid-mode")
        );
    }
}
