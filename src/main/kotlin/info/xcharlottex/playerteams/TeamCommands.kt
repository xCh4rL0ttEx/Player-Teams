package info.xcharlottex.playerteams

import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player

/** /team and /tc. */
internal class TeamCommands(private val plugin: PlayerTeams) : TabExecutor {

    private companion object {
        val WITHOUT = listOf("create", "join", "info", "help")
        val WITH = listOf("invite", "leave", "home", "chat", "info", "help")
        val OFFICER = listOf("kick", "sethome", "delhome")
        val LEADER = listOf("promote", "demote", "leader", "rename", "colour", "pvp", "ally", "unally", "disband")
        val ADMIN = listOf("delete", "reload")
    }

    private val act get() = plugin.actions()

    // so /team disband has to be typed twice
    private val disbanding = Asks<Any>(System::currentTimeMillis)

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val part = args.firstOrNull()?.lowercase()
        if (command.name.equals("team", true)) {
            if (part in ADMIN && sender.hasPermission("teams.admin")) {
                admin(sender, part, args.getOrNull(1))
                return true
            }
            if (part == "info" && args.size > 1) {
                val team = plugin.teams().named(args[1])
                if (team == null) act.say(sender, "no-such-team", unparsed("team", args[1])) else act.info(sender, team)
                return true
            }
        }
        if (sender !is Player) {
            act.say(sender, "players-only")
            return true
        }
        if (command.name.equals("teamchat", true)) chat(sender, args.toList()) else team(sender, part, args.drop(1))
        return true
    }

    private fun admin(sender: CommandSender, part: String?, name: String?) {
        if (part == "reload") {
            plugin.load()
            plugin.tags().refresh()
            return act.say(sender, "reloaded")
        }
        val team = name?.let { plugin.teams().named(it) } ?: return act.say(sender, "no-such-team", unparsed("team", name ?: "?"))
        act.disband(team)
        act.say(sender, "deleted", unparsed("team", team.name))
    }

    private fun team(player: Player, part: String?, rest: List<String>) {
        val first = rest.firstOrNull()
        when (part) {
            null -> plugin.teams().of(player.uniqueId)?.let { TeamMenu(plugin, player, it).open() } ?: act.say(player, "start")
            "create" -> act.create(player, first)
            "invite" -> act.invite(player, first)
            "join" -> act.join(player, first)
            "leave" -> act.leave(player)
            "kick" -> act.kick(player, first)
            "promote" -> act.rank(player, first, Rank.OFFICER)
            "demote" -> act.rank(player, first, Rank.MEMBER)
            "leader" -> act.rank(player, first, Rank.LEADER)
            "rename" -> act.rename(player, first)
            "colour", "color" -> act.colour(player, first?.let { NamedTextColor.NAMES.value(it.lowercase()) })
            "pvp" -> act.pvp(player)
            "ally" -> act.ally(player, first)
            "unally" -> act.unally(player, first)
            "home" -> act.home(player)
            "sethome" -> act.setHome(player)
            "delhome" -> act.deleteHome(player)
            "chat" -> chat(player, rest)
            "info" -> act.mine(player)?.let { act.info(player, it) }
            "disband" -> disband(player)
            else -> act.say(player, "help")
        }
    }

    private fun disband(player: Player) {
        val team = act.mine(player, Rank.LEADER) ?: return
        val ask = player.uniqueId to team.id
        if (disbanding.take(ask)) return act.disband(player)
        disbanding.add(ask, 15)
        act.say(player, "confirm-disband", unparsed("team", team.name))
    }

    private fun chat(player: Player, words: List<String>) {
        act.mine(player) ?: return
        if (words.isNotEmpty()) return plugin.chat().send(player, words.joinToString(" "))
        act.say(player, if (plugin.chat().toggle(player)) "chat-on" else "chat-off")
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> {
        if (!command.name.equals("team", true)) return emptyList()
        val id = (sender as? Player)?.uniqueId
        val team = id?.let { plugin.teams().of(it) }
        val admin = sender.hasPermission("teams.admin")
        val everyTeam = { plugin.teams().all().map { it.name } }
        val options: List<String> = when (args.size) {
            1 -> parts(team, id) + if (admin) ADMIN else emptyList()
            2 -> when (args[0].lowercase()) {
                "invite" -> Bukkit.getOnlinePlayers()
                    .filter { plugin.teams().of(it.uniqueId) == null && (sender as? Player)?.canSee(it) != false }.map { it.name }
                "kick", "promote", "demote", "leader" -> team?.members?.values?.map { it.name() }?.minus(sender.name) ?: emptyList()
                "join", "info" -> everyTeam()
                "ally" -> everyTeam() - listOfNotNull(team?.name).toSet()
                "unally" -> team?.allies?.mapNotNull { plugin.teams().get(it)?.name } ?: emptyList()
                "colour", "color" -> NamedTextColor.NAMES.keys().toList()
                "delete" -> if (admin) everyTeam() else emptyList()
                else -> emptyList()
            }
            else -> emptyList()
        }
        return options.filter { it.startsWith(args.last(), ignoreCase = true) }
    }

    private fun parts(team: Team?, id: java.util.UUID?): List<String> {
        if (team == null || id == null) return WITHOUT
        return WITH + (if (team.atLeast(id, Rank.OFFICER)) OFFICER else emptyList()) +
            (if (team.atLeast(id, Rank.LEADER)) LEADER else emptyList())
    }
}
