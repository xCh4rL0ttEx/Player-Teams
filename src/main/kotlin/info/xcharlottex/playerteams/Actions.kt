package info.xcharlottex.playerteams

import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.styling
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.util.UUID

/** Everything that changes a team, shared by the commands and the menu. */
internal class Actions(private val plugin: PlayerTeams) {

    private val teams get() = plugin.teams()
    private val invites = Asks<Pair<Int, UUID>>(System::currentTimeMillis)
    private val allyAsks = Asks<Pair<Int, Int>>(System::currentTimeMillis)

    fun say(to: CommandSender, key: String, vararg tags: TagResolver) = plugin.tell(to, plugin.settings().message(key, *tags))

    private fun sayAll(team: Team, key: String, vararg tags: TagResolver) = plugin.tellTeam(team, plugin.settings().message(key, *tags))

    private fun name(team: Team) = TagResolver.resolver(unparsed("team", team.name), styling("team-colour", team.colour))

    private fun changed() {
        plugin.save()
        plugin.tags().refresh()
    }

    /** Their team, or says they need one, or a higher rank. */
    fun mine(player: Player, needed: Rank = Rank.MEMBER): Team? {
        val team = teams.of(player.uniqueId)
        if (team == null) {
            say(player, "no-team")
            return null
        }
        if (team.atLeast(player.uniqueId, needed)) return team
        say(player, if (needed == Rank.LEADER) "leader-only" else "officer-only")
        return null
    }

    fun create(player: Player, name: String?) {
        if (teams.of(player.uniqueId) != null) return say(player, "already-in-team")
        if (!TeamRules.validName(name)) return say(player, "bad-name")
        teams.named(name)?.let { return say(player, "name-used", name(it)) }
        val team = Team(teams.nextId(), name)
        team.pvp = plugin.settings().pvp()
        team.members[player.uniqueId] = Team.Member(player.name, Rank.LEADER)
        teams.add(team)
        plugin.room(team)
        changed()
        say(player, "created", name(team))
    }

    fun invite(player: Player, who: String?) {
        val team = mine(player, Rank.OFFICER) ?: return
        val other = who?.let { Bukkit.getPlayerExact(it) }?.takeIf { player.canSee(it) }
            ?: return say(player, "no-player", unparsed("player", who ?: "?"))
        if (teams.together(player.uniqueId, other.uniqueId)) return say(player, "already-here", unparsed("player", other.name))
        if (teams.of(other.uniqueId) != null) return say(player, "has-team", unparsed("player", other.name))
        if (plugin.room(team) <= 0) return say(player, "full", unparsed("size", team.members.size.toString()))
        val ask = team.id to other.uniqueId
        if (invites.waiting(ask)) return say(player, "already-invited", unparsed("player", other.name))
        invites.add(ask, plugin.settings().inviteSeconds())
        sayAll(team, "invited", unparsed("player", other.name))
        val command = "/team join ${team.name}"
        say(other, "invite", name(team), unparsed("player", player.name),
            styling("join", ClickEvent.runCommand(command), HoverEvent.showText(Component.text(command))))
    }

    fun join(player: Player, name: String?) {
        if (teams.of(player.uniqueId) != null) return say(player, "already-in-team")
        val team = name?.let { teams.named(it) } ?: return say(player, "no-such-team", unparsed("team", name ?: "?"))
        val ask = team.id to player.uniqueId
        if (!invites.waiting(ask)) return say(player, "not-invited", name(team))
        if (plugin.room(team) <= 0) return say(player, "full", unparsed("size", team.members.size.toString()))
        invites.take(ask)
        teams.join(team, player.uniqueId, player.name, Rank.MEMBER)
        changed()
        sayAll(team, "joined", unparsed("player", player.name), name(team))
    }

    fun leave(player: Player) {
        val team = mine(player) ?: return
        if (team.rank(player.uniqueId) == Rank.LEADER) {
            return say(player, if (team.members.size == 1) "leave-alone" else "leave-leader")
        }
        remove(team, player.uniqueId)
        say(player, "you-left", name(team))
        sayAll(team, "left", unparsed("player", player.name))
    }

    fun kick(player: Player, who: String?) {
        val team = mine(player, Rank.OFFICER) ?: return
        val id = member(player, team, who) ?: return
        kick(player, team, id)
    }

    fun kick(player: Player, team: Team, id: UUID) {
        val gone = team.members[id] ?: return
        if (!TeamRules.canKick(team.rank(player.uniqueId), gone.rank())) return say(player, "cant-kick", unparsed("player", gone.name()))
        remove(team, id)
        sayAll(team, "kicked", unparsed("player", gone.name()))
        Bukkit.getPlayer(id)?.let { say(it, "you-were-kicked", name(team)) }
    }

    private fun remove(team: Team, id: UUID) {
        teams.leave(team, id)
        plugin.chat().forget(id)
        changed()
    }

    private fun member(player: Player, team: Team, who: String?): UUID? {
        val id = who?.let { team.memberNamed(it) }
        if (id == null) say(player, "not-in-team", unparsed("player", who ?: "?"))
        return id
    }

    fun rank(player: Player, who: String?, rank: Rank) {
        val team = mine(player, Rank.LEADER) ?: return
        val id = member(player, team, who) ?: return
        rank(player, team, id, rank)
    }

    fun rank(player: Player, team: Team, id: UUID, rank: Rank) {
        if (team.rank(player.uniqueId) != Rank.LEADER) return say(player, "leader-only")
        val member = team.members[id] ?: return
        if (id == player.uniqueId) return say(player, "not-yourself")
        if (member.rank() == rank) return say(player, "already-rank", unparsed("player", member.name()), unparsed("rank", rank.key()))
        if (rank == Rank.LEADER) {
            team.handOver(id)
            plugin.room(team)
        } else {
            team.setRank(id, rank)
        }
        plugin.save()
        sayAll(team, "ranked", unparsed("player", member.name()), unparsed("rank", rank.key()))
    }

    fun rename(player: Player, name: String?) {
        val team = mine(player, Rank.LEADER) ?: return
        if (!TeamRules.validName(name)) return say(player, "bad-name")
        val other = teams.named(name)
        if (other != null && other !== team) return say(player, "name-used", name(other))
        team.name = name
        changed()
        sayAll(team, "renamed", name(team))
    }

    fun colour(player: Player, colour: NamedTextColor?) {
        val team = mine(player, Rank.LEADER) ?: return
        team.colour = colour ?: return say(player, "bad-colour")
        changed()
        sayAll(team, "coloured", name(team), unparsed("name", colour.toString().replace('_', ' ')))
    }

    fun pvp(player: Player) {
        val team = mine(player, Rank.LEADER) ?: return
        team.pvp = !team.pvp
        plugin.save()
        sayAll(team, if (team.pvp) "pvp-on" else "pvp-off")
    }

    fun disband(player: Player) {
        val team = mine(player, Rank.LEADER) ?: return
        disband(team)
    }

    fun disband(team: Team) {
        sayAll(team, "disbanded", name(team))
        for (id in team.members.keys) plugin.chat().forget(id)
        teams.remove(team)
        changed()
    }

    fun ally(player: Player, who: String?) {
        val team = mine(player, Rank.LEADER) ?: return
        val other = who?.let { teams.named(it) } ?: return say(player, "no-such-team", unparsed("team", who ?: "?"))
        if (other === team) return say(player, "not-yourself")
        if (other.id in team.allies) return say(player, "already-allies", name(other))
        val most = plugin.settings().maxAllies()
        if (team.allies.size >= most || other.allies.size >= most) return say(player, "too-many-allies", unparsed("max", most.toString()))
        if (allyAsks.take(other.id to team.id)) {
            teams.ally(team, other)
            plugin.save()
            sayAll(team, "allied", name(other))
            return sayAll(other, "allied", name(team))
        }
        val leader = other.leader()?.let { Bukkit.getPlayer(it) } ?: return say(player, "leader-offline", name(other))
        allyAsks.add(team.id to other.id, plugin.settings().inviteSeconds())
        say(player, "ally-asked", name(other))
        val command = "/team ally ${team.name}"
        say(leader, "ally-ask", name(team), styling("accept", ClickEvent.runCommand(command), HoverEvent.showText(Component.text(command))))
    }

    fun unally(player: Player, who: String?) {
        val team = mine(player, Rank.LEADER) ?: return
        val other = who?.let { teams.named(it) } ?: return say(player, "no-such-team", unparsed("team", who ?: "?"))
        if (other.id !in team.allies) return say(player, "not-allies", name(other))
        teams.unally(team, other)
        plugin.save()
        sayAll(team, "unallied", name(other))
        sayAll(other, "unallied", name(team))
    }

    fun home(player: Player) {
        val team = mine(player) ?: return
        if (!plugin.homes().ready()) return say(player, "needs-homes")
        val home = team.home ?: return say(player, "no-home")
        val at = home.location() ?: return say(player, "world-gone")
        plugin.homes().goTo(player, "team home", at)
    }

    fun setHome(player: Player) {
        val team = mine(player, Rank.OFFICER) ?: return
        if (!plugin.homes().ready()) return say(player, "needs-homes")
        if (!plugin.homes().canHaveHome(player, player.location)) return say(player, "home-claimed")
        team.home = Spot.at(player.location)
        plugin.save()
        sayAll(team, "home-set", unparsed("player", player.name))
    }

    fun deleteHome(player: Player) {
        val team = mine(player, Rank.OFFICER) ?: return
        if (team.home == null) return say(player, "no-home")
        team.home = null
        plugin.save()
        sayAll(team, "home-deleted", unparsed("player", player.name))
    }

    fun info(to: CommandSender, team: Team) {
        val members = team.members.values.sortedByDescending { it.rank() }.joinToString(", ") {
            if (it.rank() == Rank.MEMBER) it.name() else "${it.name()} (${it.rank().key()})"
        }
        val allies = team.allies.mapNotNull { teams.get(it)?.name }.ifEmpty { listOf("none") }.joinToString(", ")
        say(to, "info", name(team), unparsed("members", members), unparsed("allies", allies))
    }
}
