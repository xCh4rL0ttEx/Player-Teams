package info.xcharlottex.playerteams;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

/** Everything read from config.yml. */
record Settings(
        int maxSize,
        int maxAllies,
        int inviteSeconds,
        boolean pvp,
        boolean allyPvp,
        boolean nameTags,
        Component prefix,
        FileConfiguration config) {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    static Settings from(FileConfiguration config) {
        return new Settings(
                Math.max(1, config.getInt("max-size", 4)),
                Math.max(0, config.getInt("max-allies", 3)),
                Math.max(10, config.getInt("invite-seconds", 120)),
                config.getBoolean("new-teams-pvp", false),
                config.getBoolean("ally-pvp", false),
                config.getBoolean("name-tags", true),
                MINI.deserialize(config.getString("prefix", "[Teams]")),
                config);
    }

    Component message(String key, TagResolver... tags) {
        // no default here, so messages missing from an older config.yml come from the one in the jar
        String text = config.getString("messages." + key);
        return MINI.deserialize(text == null ? key : text, tags);
    }
}
