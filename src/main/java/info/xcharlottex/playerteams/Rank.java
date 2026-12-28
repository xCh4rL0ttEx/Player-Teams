package info.xcharlottex.playerteams;

import java.util.Locale;

/** Lowest first, so they can be compared. */
enum Rank {
    MEMBER, OFFICER, LEADER;

    String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Null if it isn't one of them. */
    static Rank read(String text) {
        for (Rank rank : values()) {
            if (rank.name().equalsIgnoreCase(text)) return rank;
        }
        return null;
    }
}
