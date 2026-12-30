package com.osrslucktracker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Decides when a drawn collection log page can be trusted. The game keeps
 * the open page's kill counts in variables every page shares
 * (COLLECTION_CATEGORY_COUNT and its siblings), so a page drawn while the
 * player switches can carry the previous page's count under its own title.
 * A page is ready once its title and header were the same on two game
 * ticks and those variables still hold what they held when it was drawn.
 */
final class LogPageSettler
{
    private boolean waiting;
    private int[] countersWhenDrawn;
    private String title;
    private List<String> header;

    /** The game drew a page while the shared counters held these values. */
    void drawn(int... counters)
    {
        waiting = true;
        countersWhenDrawn = counters.clone();
    }

    /** True while a drawn page still has to be checked. */
    boolean isWaiting()
    {
        return waiting;
    }

    /** Checks the open page once per game tick; true when it's ready to be read. */
    boolean settled(String title, List<String> header, int... counters)
    {
        if (!waiting)
        {
            return false;
        }
        if (title == null || !Arrays.equals(counters, countersWhenDrawn))
        {
            // Drawn from counts that have changed since: only a redraw can be right.
            forgetPage();
            return false;
        }
        if (title.equals(this.title) && header.equals(this.header))
        {
            waiting = false;
            return true;
        }
        this.title = title;
        this.header = new ArrayList<>(header);
        return false;
    }

    /** Drops the page being checked, e.g. when the log closes. */
    void reset()
    {
        waiting = false;
        countersWhenDrawn = null;
        forgetPage();
    }

    private void forgetPage()
    {
        title = null;
        header = null;
    }
}
