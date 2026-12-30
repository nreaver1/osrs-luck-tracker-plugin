package com.osrslucktracker;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogPageSettlerTest
{
    private final LogPageSettler settler = new LogPageSettler();

    private static List<String> header(String boss, int kc)
    {
        return Arrays.asList("Obtained: <col=ff0000>0/9</col>", boss + " kills: <col=ffffff>" + kc + "</col>");
    }

    @Test
    void aPageIsReadOnceItHoldsForTwoTicks()
    {
        settler.drawn(15, 0, 0);
        assertFalse(settler.settled("Bryophyta", header("Bryophyta", 15), 15, 0, 0));
        assertTrue(settler.settled("Bryophyta", header("Bryophyta", 15), 15, 0, 0));
        assertFalse(settler.isWaiting());
        assertFalse(settler.settled("Bryophyta", header("Bryophyta", 15), 15, 0, 0));
    }

    @Test
    void thePreviousPagesCountIsNeverRead()
    {
        // Araxxor drawn with Bryophyta's 15 still in the shared counter, then redrawn.
        settler.drawn(15, 0, 0);
        assertFalse(settler.settled("Araxxor", header("Araxxor", 15), 15, 0, 0));
        settler.drawn(0, 0, 0);
        assertFalse(settler.settled("Araxxor", header("Araxxor", 0), 0, 0, 0));
        assertTrue(settler.settled("Araxxor", header("Araxxor", 0), 0, 0, 0));
    }

    @Test
    void aStaleHeaderThatIsNotRedrawnIsNeverRead()
    {
        settler.drawn(15, 0, 0);
        assertFalse(settler.settled("Araxxor", header("Araxxor", 15), 0, 0, 0));
        assertFalse(settler.settled("Araxxor", header("Araxxor", 15), 0, 0, 0));
        assertFalse(settler.settled("Araxxor", header("Araxxor", 15), 0, 0, 0));
        assertTrue(settler.isWaiting());
    }

    @Test
    void redrawsOfAnUnchangedPageDoNotStartOver()
    {
        settler.drawn(568, 0, 0);
        assertFalse(settler.settled("Brutus", header("Brutus", 568), 568, 0, 0));
        settler.drawn(568, 0, 0);
        assertTrue(settler.settled("Brutus", header("Brutus", 568), 568, 0, 0));
    }

    @Test
    void switchingPagesStartsOver()
    {
        settler.drawn(1, 0, 0);
        assertFalse(settler.settled("Zulrah", header("Zulrah", 1), 1, 0, 0));
        settler.drawn(1, 0, 0);
        assertFalse(settler.settled("Vardorvis", header("Vardorvis", 1), 1, 0, 0));
    }

    @Test
    void closingTheLogDropsThePage()
    {
        settler.drawn(1, 0, 0);
        assertFalse(settler.settled("Zulrah", header("Zulrah", 1), 1, 0, 0));
        settler.reset();
        assertFalse(settler.isWaiting());
        settler.drawn(1, 0, 0);
        assertFalse(settler.settled("Zulrah", header("Zulrah", 1), 1, 0, 0));
    }
}
