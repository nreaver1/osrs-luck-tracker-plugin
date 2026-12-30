package com.osrslucktracker;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DropMatcherTest
{
    private static final long T0 = 1_000_000;

    private final DropMatcher matcher = new DropMatcher();

    private void kill(String message, long atMs)
    {
        matcher.onKill(KillCountMessage.parse(message), atMs);
    }

    private void assertMatched(String item, String source, int kc)
    {
        List<DropMatcher.Match> matches = matcher.onTick();
        assertEquals(1, matches.size());
        assertEquals(item, matches.get(0).itemName);
        assertEquals(source, matches.get(0).source);
        assertEquals(kc, matches.get(0).kc);
        assertTrue(matcher.onTick().isEmpty(), "a drop is only matched once");
    }

    @Test
    void matchesADropAfterItsKillCount()
    {
        kill("Your Zulrah kill count is: <col=ff0000>127</col>.", T0);
        assertTrue(matcher.onTick().isEmpty());
        matcher.onDrop("Tanzanite fang", T0 + 30_000);
        assertMatched("Tanzanite fang", "Zulrah", 127);
    }

    // The Lunar Chest logs the item first, minutes after the previous chest.
    @Test
    void matchesADropPrintedBeforeItsKillCountInTheSameTick()
    {
        kill("Your Lunar Chest count is: <col=ff0000>84</col>.", T0);
        matcher.onDrop("Blue moon helm", T0 + 300_000);
        kill("Your Lunar Chest count is: <col=ff0000>85</col>.", T0 + 300_001);
        assertMatched("Blue moon helm", "Lunar Chest", 85);
    }

    @Test
    void waitsAFewTicksForALateKillCount()
    {
        matcher.onDrop("Blue moon helm", T0);
        for (int i = 1; i < DropMatcher.WAIT_TICKS; i++)
        {
            assertTrue(matcher.onTick().isEmpty());
        }
        kill("Your Lunar Chest count is: <col=ff0000>85</col>.", T0 + 2_400);
        assertMatched("Blue moon helm", "Lunar Chest", 85);
    }

    @Test
    void aSameTickCountReplacesARecentOlderOne()
    {
        kill("Your Lunar Chest count is: <col=ff0000>84</col>.", T0);
        matcher.onDrop("Blue moon helm", T0 + 40_000);
        kill("Your Lunar Chest count is: <col=ff0000>85</col>.", T0 + 40_001);
        assertMatched("Blue moon helm", "Lunar Chest", 85);
    }

    @Test
    void givesUpOnADropWithNoKillCount()
    {
        kill("Your Zulrah kill count is: <col=ff0000>127</col>.", T0);
        matcher.onDrop("Ranger boots", T0 + DropMatcher.KILL_CONTEXT_WINDOW_MS + 1);
        for (int i = 0; i < DropMatcher.WAIT_TICKS; i++)
        {
            assertTrue(matcher.onTick().isEmpty());
        }
        kill("Your Zulrah kill count is: <col=ff0000>128</col>.", T0 + 70_000);
        assertTrue(matcher.onTick().isEmpty());
    }

    @Test
    void keepsRaidContextForTheRewardChest()
    {
        kill("Your completed Chambers of Xeric count is: <col=ff0000>51</col>.", T0);
        matcher.onDrop("Twisted bow", T0 + 5 * 60_000);
        assertMatched("Twisted bow", "Chambers of Xeric", 51);
    }

    @Test
    void matchesSeveralDropsFromOneChest()
    {
        matcher.onDrop("Blue moon helm", T0);
        matcher.onDrop("Blood moon helm", T0);
        kill("Your Lunar Chest count is: <col=ff0000>85</col>.", T0);
        assertEquals(2, matcher.onTick().size());
    }
}
