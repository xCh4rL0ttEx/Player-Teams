package info.xcharlottex.playerteams;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/** Where the team home is. The world is kept by name so it still loads if the world isn't there yet. */
record Spot(String world, double x, double y, double z, float yaw, float pitch) {

    static Spot at(Location loc) {
        return new Spot(loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
    }

    /** Null if the world isn't loaded. */
    Location location() {
        World w = Bukkit.getWorld(world);
        return w == null ? null : new Location(w, x, y, z, yaw, pitch);
    }

    String where() {
        return Math.round(x) + ", " + Math.round(y) + ", " + Math.round(z) + " in " + world;
    }
}
