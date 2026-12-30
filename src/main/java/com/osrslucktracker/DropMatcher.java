package com.osrslucktracker;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pairs new collection log items with the kill they came from. Most bosses
 * print the kill count before the loot, but some reward chests (the Lunar
 * Chest) print "New item added to your collection log" first and the count
 * after it, so a drop is held until the end of the tick, and for a few ticks
 * more when no recent kill explains it. Client thread only.
 */
@Slf4j
final class DropMatcher
{
    // How long after a kill-count message we'll still attribute a
    // collection log drop to that kill. Loot that lands on the floor only
    // enters the log when it's picked up, which can be well after the
    // kill-count message, so this is a generous margin; the server rejects
    // any item with no drop rate from the boss, so a stray non-boss item
    // can't be misattributed. Drops from non-boss sources (clues, skilling,
    // minigames that don't print a "kill count" message) will not match
    // any recent kill context and are intentionally skipped — see the
    // KNOWN LIMITATIONS note in the README.
    static final long KILL_CONTEXT_WINDOW_MS = 60_000;
    // Raid uniques arrive when the player loots the reward chest, which
    // can be well after the completion-count message. A later kill-count
    // message replaces the context, and the server rejects any item that
    // has no drop rate from the raid.
    static final long RAID_CONTEXT_WINDOW_MS = 10 * 60_000;
    // Ticks a drop with no recent kill waits for a count printed after it.
    static final int WAIT_TICKS = 5;

    /** A drop and the kill it's credited to. */
    static final class Match
    {
        final String itemName;
        final String source;
        final int kc;

        private Match(String itemName, String source, int kc)
        {
            this.itemName = itemName;
            this.source = source;
            this.kc = kc;
        }
    }

    private static final class PendingDrop
    {
        final String itemName;
        final long seenAtMs;
        int ticksLeft = WAIT_TICKS;

        PendingDrop(String itemName, long seenAtMs)
        {
            this.itemName = itemName;
            this.seenAtMs = seenAtMs;
        }
    }

    private final List<PendingDrop> pending = new ArrayList<>();
    private KillCountMessage lastKill;
    private long lastKillAtMs;

    void onKill(KillCountMessage kill, long nowMs)
    {
        lastKill = kill;
        lastKillAtMs = nowMs;
    }

    void onDrop(String itemName, long nowMs)
    {
        pending.add(new PendingDrop(itemName, nowMs));
    }

    /**
     * Called once at the end of each game tick: the drops that now have a
     * kill. A count printed in the same tick as the drop replaces an older
     * one, whichever of the two messages came first.
     */
    List<Match> onTick()
    {
        List<Match> matches = new ArrayList<>();
        for (Iterator<PendingDrop> it = pending.iterator(); it.hasNext(); )
        {
            PendingDrop drop = it.next();
            if (explains(drop))
            {
                matches.add(new Match(drop.itemName, lastKill.source, lastKill.kc));
                it.remove();
            }
            else if (--drop.ticksLeft <= 0)
            {
                log.debug("Collection log drop '{}' had no kill count around it (last kill: {}) — skipping "
                        + "(likely a non-boss source this plugin doesn't track yet)",
                    drop.itemName, lastKill == null ? null : lastKill.source);
                it.remove();
            }
        }
        return matches;
    }

    // A kill newer than the drop always counts: the drop only waits a few ticks.
    private boolean explains(PendingDrop drop)
    {
        return lastKill != null && drop.seenAtMs - lastKillAtMs
            <= (lastKill.isRaid() ? RAID_CONTEXT_WINDOW_MS : KILL_CONTEXT_WINDOW_MS);
    }

    void clearPending()
    {
        pending.clear();
    }

    void reset()
    {
        pending.clear();
        lastKill = null;
    }
}
