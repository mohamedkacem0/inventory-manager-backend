package inventory_manager.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Daily limit of AI calls, per user and for the whole app.
 * The demo is public (anyone can register), so the total limit matters.
 * Counters live in memory: they restart when the server restarts.
 */
public class LimiteUso {

    private final int maxPerUser;
    private final int maxTotal;
    private final Clock clock;

    private final Map<String, Integer> perUser = new HashMap<>();
    private int total = 0;
    private LocalDate day;

    public LimiteUso(int maxPerUser, int maxTotal, Clock clock) {
        this.maxPerUser = maxPerUser;
        this.maxTotal = maxTotal;
        this.clock = clock;
    }

    /** Counts one call. Returns false if today's limit is already reached. */
    public synchronized boolean permitir(String user) {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(day)) {
            day = today;
            total = 0;
            perUser.clear();
        }

        int used = perUser.getOrDefault(user, 0);
        if (total >= maxTotal || used >= maxPerUser) {
            return false;
        }

        perUser.put(user, used + 1);
        total++;
        return true;
    }
}
