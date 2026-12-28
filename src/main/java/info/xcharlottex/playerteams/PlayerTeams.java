package info.xcharlottex.playerteams;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Lets players make teams, and tells Player Claims and Player Homes who's in them. */
public final class PlayerTeams extends JavaPlugin implements Listener {

    private final TeamMap teams = new TeamMap();
    private final NameTags tags = new NameTags(this);
    private final HomesLink homes = new HomesLink(this);
    private Settings settings;
    private TeamStore store;
    private TeamChat chat;
    private Actions actions;

    @Override
    public void onEnable() {
        load();
        store = new TeamStore(getDataFolder(), getLogger());
        if (!store.load(teams)) {
            store = null;
            getLogger().severe("Your teams couldn't be read, so the plugin has turned off. The files haven't been changed.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        chat = new TeamChat(this);
        actions = new Actions(this);
        for (Listener listener : new Listener[]{this, chat, new Fights(this), new MenuListener()}) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
        TeamCommands commands = new TeamCommands(this);
        for (String name : new String[]{"team", "teamchat"}) {
            PluginCommand command = getCommand(name);
            if (command != null) command.setExecutor(commands);
        }
        tags.refresh();
    }

    @Override
    public void onDisable() {
        if (store == null) return;
        store.save(teams);
        tags.clear();
    }

    void load() {
        saveDefaultConfig();
        reloadConfig();
        settings = Settings.from(getConfig());
    }

    void save() {
        store.save(teams);
    }

    Settings settings() {
        return settings;
    }

    TeamMap teams() {
        return teams;
    }

    NameTags tags() {
        return tags;
    }

    HomesLink homes() {
        return homes;
    }

    TeamChat chat() {
        return chat;
    }

    Actions actions() {
        return actions;
    }

    /** Works out how big a team can be. The leader's permissions only count while they're on, so they're remembered. */
    int room(Team team) {
        UUID id = team.leader();
        Player leader = id == null ? null : Bukkit.getPlayer(id);
        if (leader != null) {
            team.leaderSize = TeamRules.size(leader.getEffectivePermissions().stream()
                    .filter(PermissionAttachmentInfo::getValue)
                    .map(PermissionAttachmentInfo::getPermission)
                    .toList());
        }
        return team.room(settings.maxSize());
    }

    void tell(CommandSender to, Component message) {
        to.sendMessage(Component.textOfChildren(settings.prefix(), Component.space(), message).colorIfAbsent(NamedTextColor.GRAY));
    }

    void tellTeam(Team team, Component message) {
        for (UUID id : team.members.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) tell(player, message);
        }
    }

    // names can change, so keep them up to date
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Team team = teams.of(player.getUniqueId());
        if (team == null) return;
        team.members.computeIfPresent(player.getUniqueId(), (id, member) -> new Team.Member(player.getName(), member.rank()));
        if (team.rank(player.getUniqueId()) == Rank.LEADER) room(team);
        tags.add(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tags.remove(event.getPlayer());
        chat.forget(event.getPlayer().getUniqueId());
    }

    /** For other plugins: whether two players are in the same team. */
    public boolean together(UUID one, UUID two) {
        return teams.together(one, two);
    }

    /** For other plugins: the name of someone's team, or null. */
    public String teamOf(UUID player) {
        Team team = teams.of(player);
        return team == null ? null : team.name;
    }

    /** For other plugins: everyone else in someone's team. */
    public List<UUID> teammates(UUID player) {
        Team team = teams.of(player);
        if (team == null) return List.of();
        List<UUID> others = new ArrayList<>(team.members.keySet());
        others.remove(player);
        return others;
    }
}
