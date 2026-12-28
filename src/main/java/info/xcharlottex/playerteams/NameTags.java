package info.xcharlottex.playerteams;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;

/** Shows the team in front of players' names, using the server's own scoreboard. */
final class NameTags {

    private static final String OURS = "playerteams_";

    private final PlayerTeams plugin;

    NameTags(PlayerTeams plugin) {
        this.plugin = plugin;
    }

    private static Scoreboard board() {
        return Bukkit.getScoreboardManager().getMainScoreboard();
    }

    /** Puts every tag right again, after anything changes. */
    void refresh() {
        clear();
        if (!plugin.settings().nameTags()) return;
        for (Player player : Bukkit.getOnlinePlayers()) add(player);
    }

    void add(Player player) {
        Team team = plugin.teams().of(player.getUniqueId());
        if (team == null || !plugin.settings().nameTags()) return;
        Scoreboard board = board();
        // leave them alone if another plugin or the server has put them in one
        if (board.getEntryTeam(player.getName()) != null) return;
        org.bukkit.scoreboard.Team tag = board.getTeam(OURS + team.id);
        if (tag == null) {
            tag = board.registerNewTeam(OURS + team.id);
            tag.color(team.colour);
            tag.prefix(Component.textOfChildren(
                    Component.text("[", NamedTextColor.DARK_GRAY),
                    Component.text(team.name, team.colour),
                    Component.text("] ", NamedTextColor.DARK_GRAY)));
        }
        tag.addEntry(player.getName());
    }

    void remove(Player player) {
        org.bukkit.scoreboard.Team tag = board().getEntryTeam(player.getName());
        if (tag != null && tag.getName().startsWith(OURS)) tag.removeEntry(player.getName());
    }

    void clear() {
        for (org.bukkit.scoreboard.Team tag : new ArrayList<>(board().getTeams())) {
            if (tag.getName().startsWith(OURS)) tag.unregister();
        }
    }
}
