package app.languageexchange.util;

import java.time.Clock;
import java.time.Instant;

public class ClockProvider {
    private static Clock clock = Clock.systemUTC();

    public static Instant now() {
        return Instant.now(clock);
    }

    public static void setClock(Clock c) {
        clock = c;
    }
}

