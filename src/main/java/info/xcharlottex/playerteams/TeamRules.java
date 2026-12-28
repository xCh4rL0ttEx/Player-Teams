package info.xcharlottex.playerteams;

import java.util.Collection;
import java.util.regex.Pattern;

/** Name and size rules, kept apart so they can be tested. */
final class TeamRules {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{2,16}");
    private static final String SIZE = "teams.size.";

    private TeamRules() {
    }

    static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    /** The biggest teams.size.N they have, or 0. */
    static int size(Collection<String> permissions) {
        int best = 0;
        for (String permission : permissions) {
            if (!permission.startsWith(SIZE)) continue;
            try {
                best = Math.max(best, Integer.parseInt(permission.substring(SIZE.length())));
            } catch (NumberFormatException ignored) {
                // not a number, skip it
            }
        }
        return best;
    }

    /** Officers can kick members, and the leader can kick anyone else. */
    static boolean canKick(Rank kicker, Rank kicked) {
        return kicker != null && kicked != null && kicker != Rank.MEMBER && kicker.compareTo(kicked) > 0;
    }
}
