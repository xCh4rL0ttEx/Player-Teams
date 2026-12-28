package info.xcharlottex.playerteams;

import net.kyori.adventure.text.format.NamedTextColor;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A team and everyone in it. */
final class Team {

    /** Someone in the team, with the name they had last time they joined. */
    record Member(String name, Rank rank) {
    }

    final int id;
    String name;
    NamedTextColor colour = NamedTextColor.WHITE;
    boolean pvp;
    // what the leader's permissions allow, kept for when they're offline
    int leaderSize;
    Spot home;
    final Map<UUID, Member> members = new LinkedHashMap<>();
    final Set<Integer> allies = new LinkedHashSet<>();

    Team(int id, String name) {
        this.id = id;
        this.name = name;
    }

    Rank rank(UUID player) {
        Member member = members.get(player);
        return member == null ? null : member.rank;
    }

    boolean atLeast(UUID player, Rank needed) {
        Rank rank = rank(player);
        return rank != null && rank.compareTo(needed) >= 0;
    }

    void setRank(UUID player, Rank rank) {
        members.computeIfPresent(player, (id, member) -> new Member(member.name, rank));
    }

    UUID leader() {
        for (Map.Entry<UUID, Member> member : members.entrySet()) {
            if (member.getValue().rank == Rank.LEADER) return member.getKey();
        }
        return null;
    }

    /** The old leader becomes an officer. */
    void handOver(UUID to) {
        UUID old = leader();
        if (old != null) setRank(old, Rank.OFFICER);
        setRank(to, Rank.LEADER);
    }

    UUID memberNamed(String name) {
        for (Map.Entry<UUID, Member> member : members.entrySet()) {
            if (member.getValue().name.equalsIgnoreCase(name)) return member.getKey();
        }
        return null;
    }

    int room(int maxSize) {
        return Math.max(maxSize, leaderSize) - members.size();
    }
}
