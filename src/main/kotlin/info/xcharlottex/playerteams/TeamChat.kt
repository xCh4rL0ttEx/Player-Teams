package info.xcharlottex.playerteams

import io.papermc.paper.event.player.AsyncChatEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.styling
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Messages only the team sees. */
internal class TeamChat(private val plugin: PlayerTeams) : Listener {

    // chat isn't on the main thread
    private val talking = ConcurrentHashMap.newKeySet<UUID>()

    /** True if their chat now goes to the team. */
    fun toggle(player: Player): Boolean {
        if (talking.remove(player.uniqueId)) return false
        talking.add(player.uniqueId)
        return true
    }

    fun on(id: UUID) = id in talking

    fun forget(id: UUID) {
        talking.remove(id)
    }

    fun send(player: Player, message: String) {
        val team = plugin.teams().of(player.uniqueId)
        if (team == null) {
            forget(player.uniqueId)
            return plugin.tell(player, plugin.settings().message("no-team"))
        }
        val line = plugin.settings().message("chat", unparsed("team", team.name), unparsed("player", player.name),
            component("message", Component.text(message)), styling("team-colour", team.colour))
        for (id in team.members.keys) Bukkit.getPlayer(id)?.sendMessage(line)
        // so staff can look back if someone reports it
        Bukkit.getConsoleSender().sendMessage(line)
    }

    // first, so chat plugins don't show it to everyone
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onChat(event: AsyncChatEvent) {
        val player = event.player
        if (!on(player.uniqueId)) return
        event.isCancelled = true
        val message = PlainTextComponentSerializer.plainText().serialize(event.message())
        Bukkit.getScheduler().runTask(plugin, Runnable { if (player.isOnline) send(player, message) })
    }
}
