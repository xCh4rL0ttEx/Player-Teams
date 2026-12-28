package info.xcharlottex.playerteams;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Every team, and which one each player is in. */
final class TeamMap {

    private final Map<Integer, Team> teams = new LinkedHashMap<>();
    private final Map<UUID, Team> byPlayer = new HashMap<>();
    private int nextId = 1;

    /** Null if they aren't in one. */
    Team of(UUID player) {
        return byPlayer.get(player);
    }

    Team get(int id) {
        return teams.get(id);
    }

    Team named(String name) {
        for (Team team : teams.values()) {
            if (team.name.equalsIgnoreCase(name)) return team;
        }
        return null;
    }

    Collection<Team> all() {
        return teams.values();
    }

    int nextId() {
        return nextId;
    }

    void add(Team team) {
        teams.put(team.id, team);
        nextId = Math.max(nextId, team.id + 1);
        for (UUID player : team.members.keySet()) byPlayer.put(player, team);
    }

    void remove(Team team) {
        teams.remove(team.id);
        byPlayer.values().removeIf(other -> other == team);
        for (Team other : teams.values()) other.allies.remove(team.id);
    }

    void join(Team team, UUID player, String name, Rank rank) {
        team.members.put(player, new Team.Member(name, rank));
        byPlayer.put(player, team);
    }

    void leave(Team team, UUID player) {
        team.members.remove(player);
        byPlayer.remove(player);
    }

    boolean together(UUID one, UUID two) {
        Team team = of(one);
        return team != null && team == of(two);
    }

    /** Whether one player can hurt another. Someone hurting themselves is always fine. */
    boolean canHurt(UUID attacker, UUID victim, boolean allyPvp) {
        if (attacker.equals(victim)) return true;
        Team mine = of(attacker);
        Team theirs = of(victim);
        if (mine == null || theirs == null) return true;
        if (mine == theirs) return mine.pvp;
        return allyPvp || !mine.allies.contains(theirs.id);
    }

    void ally(Team one, Team two) {
        one.allies.add(two.id);
        two.allies.add(one.id);
    }

    void unally(Team one, Team two) {
        one.allies.remove(two.id);
        two.allies.remove(one.id);
    }

    void clear() {
        teams.clear();
        byPlayer.clear();
        nextId = 1;
    }
}
