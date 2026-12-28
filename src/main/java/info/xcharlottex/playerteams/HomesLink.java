package info.xcharlottex.playerteams;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/** Uses Player Homes for the team home, so it has the same wait, cooldown and cost as any other. */
final class HomesLink {

    private final JavaPlugin plugin;

    HomesLink(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Whether Player Homes is there and new enough. */
    boolean ready() {
        Plugin homes = homes();
        if (homes == null) return false;
        try {
            homes.getClass().getMethod("goTo", Player.class, String.class, Location.class);
            return true;
        } catch (NoSuchMethodException e) {
            // before 0.3.0
            return false;
        }
    }

    /** False if it's in a claim they aren't trusted in. */
    boolean canHaveHome(Player player, Location at) {
        return !Boolean.FALSE.equals(ask("canHaveHome", new Class<?>[]{Player.class, Location.class}, player, at));
    }

    void goTo(Player player, String name, Location at) {
        ask("goTo", new Class<?>[]{Player.class, String.class, Location.class}, player, name, at);
    }

    private Plugin homes() {
        Plugin homes = plugin.getServer().getPluginManager().getPlugin("PlayerHomes");
        return homes == null || !homes.isEnabled() ? null : homes;
    }

    private Object ask(String question, Class<?>[] types, Object... about) {
        Plugin homes = homes();
        if (homes == null) return null;
        try {
            return homes.getClass().getMethod(question, types).invoke(homes, about);
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().warning("Couldn't ask Player Homes: " + e);
            return null;
        }
    }
}
