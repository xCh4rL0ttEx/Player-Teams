package info.xcharlottex.playerteams;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Saves teams to teams.yml, and keeps the save before it as a backup. */
final class TeamStore {

    private final Path file;
    private final Path backup;
    private final Logger log;

    TeamStore(File folder, Logger log) {
        this.file = folder.toPath().resolve("teams.yml");
        this.backup = folder.toPath().resolve("teams-backup.yml");
        this.log = log;
    }

    /** False if there are teams but they couldn't be read, so nothing should be saved over them. */
    boolean load(TeamMap teams) {
        teams.clear();
        if (!Files.exists(file) && !Files.exists(backup)) return true;
        if (read(file, teams)) return true;
        log.warning("Couldn't read teams.yml, trying teams-backup.yml");
        if (!read(backup, teams)) return false;
        // out of the way, so it doesn't replace the good backup
        if (Files.exists(file)) {
            try {
                Files.move(file, file.resolveSibling("teams-broken.yml"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                log.log(Level.WARNING, "Couldn't move the broken teams.yml", e);
            }
        }
        log.warning("Loaded " + teams.all().size() + " teams from the backup.");
        return true;
    }

    private boolean read(Path from, TeamMap teams) {
        if (!Files.exists(from)) return false;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(from.toFile());
        } catch (IOException | InvalidConfigurationException e) {
            log.log(Level.SEVERE, "Couldn't read " + from.getFileName(), e);
            return false;
        }
        ConfigurationSection all = yaml.getConfigurationSection("teams");
        // a file that got cut off or emptied has no teams section
        if (all == null) return false;
        teams.clear();
        for (String key : all.getKeys(false)) {
            ConfigurationSection s = all.getConfigurationSection(key);
            if (s == null) continue;
            try {
                teams.add(readTeam(Integer.parseInt(key), s));
            } catch (IllegalArgumentException | NullPointerException e) {
                log.warning("Skipped team " + key + ", it's missing something: " + e.getMessage());
            }
        }
        return true;
    }

    private static Team readTeam(int id, ConfigurationSection s) {
        Team team = new Team(id, s.getString("name", "team-" + id));
        NamedTextColor colour = NamedTextColor.NAMES.value(s.getString("colour", "white"));
        if (colour != null) team.colour = colour;
        team.pvp = s.getBoolean("pvp");
        team.leaderSize = s.getInt("leader-size");
        team.allies.addAll(s.getIntegerList("allies"));
        ConfigurationSection home = s.getConfigurationSection("home");
        if (home != null) {
            team.home = new Spot(home.getString("world", "world"), home.getDouble("x"), home.getDouble("y"), home.getDouble("z"),
                    (float) home.getDouble("yaw"), (float) home.getDouble("pitch"));
        }
        ConfigurationSection members = s.getConfigurationSection("members");
        if (members == null) throw new IllegalArgumentException("no members");
        for (String member : members.getKeys(false)) {
            Rank rank = Rank.read(members.getString(member + ".rank"));
            team.members.put(UUID.fromString(member),
                    new Team.Member(members.getString(member + ".name", "Unknown"), rank == null ? Rank.MEMBER : rank));
        }
        if (team.members.isEmpty()) throw new IllegalArgumentException("no members");
        // someone has to be in charge
        if (team.leader() == null) team.setRank(team.members.keySet().iterator().next(), Rank.LEADER);
        return team;
    }

    void save(TeamMap teams) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.createSection("teams");
        for (Team team : teams.all()) {
            ConfigurationSection s = yaml.createSection("teams." + team.id);
            s.set("name", team.name);
            s.set("colour", team.colour.toString());
            s.set("pvp", team.pvp);
            s.set("leader-size", team.leaderSize);
            s.set("allies", new ArrayList<>(team.allies));
            if (team.home != null) {
                s.set("home.world", team.home.world());
                s.set("home.x", team.home.x());
                s.set("home.y", team.home.y());
                s.set("home.z", team.home.z());
                s.set("home.yaw", team.home.yaw());
                s.set("home.pitch", team.home.pitch());
            }
            team.members.forEach((id, member) -> {
                s.set("members." + id + ".name", member.name());
                s.set("members." + id + ".rank", member.rank().key());
            });
        }
        // write it next to the old one first, so a crash halfway can't lose everything
        Path fresh = file.resolveSibling("teams-new.yml");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(fresh, yaml.saveToString());
            if (Files.exists(file)) Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Couldn't save teams.yml", e);
        }
    }
}
