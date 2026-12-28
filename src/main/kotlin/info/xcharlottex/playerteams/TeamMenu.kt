package info.xcharlottex.playerteams

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.Component.text
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import java.util.UUID

/** The /team menu: who's in it on top, settings along the bottom. */
internal class TeamMenu(private val plugin: PlayerTeams, private val viewer: Player, private val team: Team) : InventoryHolder {

    private companion object {
        const val MOST_SHOWN = 45
        // everything a name shows up well in
        val COLOURS = listOf(NamedTextColor.WHITE, NamedTextColor.RED, NamedTextColor.GOLD, NamedTextColor.YELLOW, NamedTextColor.GREEN,
            NamedTextColor.AQUA, NamedTextColor.BLUE, NamedTextColor.LIGHT_PURPLE, NamedTextColor.DARK_PURPLE)
    }

    private val rows = minOf(6, (minOf(team.members.size, MOST_SHOWN) + 8) / 9 + 2)
    private val chest: Inventory = Bukkit.createInventory(this, rows * 9, text(team.name))
    private val clicks = HashMap<Int, (ClickType) -> Unit>()
    private var confirming: Any? = null

    override fun getInventory() = chest

    fun open() {
        fill()
        viewer.openInventory(chest)
    }

    private fun fill() {
        chest.clear()
        clicks.clear()
        val bottom = chest.size - 9
        val pane = ItemStack(Material.GRAY_STAINED_GLASS_PANE).apply { editMeta { it.isHideTooltip = true } }
        for (slot in bottom until chest.size) chest.setItem(slot, pane)

        val me = team.rank(viewer.uniqueId)
        val people = team.members.entries.sortedByDescending { it.value.rank() }
        people.take(minOf(bottom, MOST_SHOWN)).forEachIndexed { slot, (id, member) -> person(slot, id, member, me) }

        val leader = me == Rank.LEADER
        val allies = team.allies.mapNotNull { plugin.teams().get(it)?.name }
        put(bottom, item(Material.BOOK, team.name, line("Members: ${team.members.size} / ${team.members.size + maxOf(0, plugin.room(team))}"),
            line("Allies: ${if (allies.isEmpty()) "none" else allies.joinToString(", ")}"),
            line("/team help for all the commands", NamedTextColor.DARK_GRAY)))

        val home = team.home
        put(bottom + 2, item(Material.RED_BED, "Team home", line(home?.where() ?: "Not set yet"),
            if (home != null) line("Click to teleport", NamedTextColor.GREEN) else line("Officers can use /team sethome", NamedTextColor.DARK_GRAY))) {
            if (team.home != null) {
                viewer.closeInventory()
                plugin.actions().home(viewer)
            }
        }

        val chatting = plugin.chat().on(viewer.uniqueId)
        put(bottom + 3, item(Material.WRITABLE_BOOK, "Team chat", onOff(chatting), line("Click to talk ${if (chatting) "to everyone" else "to just the team"}", NamedTextColor.DARK_GRAY))) {
            plugin.actions().say(viewer, if (plugin.chat().toggle(viewer)) "chat-on" else "chat-off")
            fill()
        }

        put(bottom + 5, item(Material.IRON_SWORD, "Hurting each other", onOff(team.pvp), leaderLine(leader, "Click to turn ${if (team.pvp) "off" else "on"}"))) {
            if (leader) {
                plugin.actions().pvp(viewer)
                fill()
            }
        }
        put(bottom + 6, item(dye(), "Colour", text(team.colour.toString().replace('_', ' '), team.colour), leaderLine(leader, "Click for the next one"))) {
            if (leader) {
                plugin.actions().colour(viewer, COLOURS[(COLOURS.indexOf(team.colour) + 1) % COLOURS.size])
                fill()
            }
        }

        val sure = confirming == team
        put(bottom + 8, item(if (sure) Material.TNT else Material.BARRIER, if (leader) "Disband the team" else "Leave the team",
            line(if (sure) "Click again to do it" else "Click twice", if (sure) NamedTextColor.RED else NamedTextColor.DARK_GRAY))) {
            if (sure) {
                viewer.closeInventory()
                if (leader) plugin.actions().disband(viewer) else plugin.actions().leave(viewer)
            } else ask(team)
        }
    }

    private fun person(slot: Int, id: UUID, member: Team.Member, me: Rank?) {
        val online = Bukkit.getPlayer(id)?.let { viewer.canSee(it) } == true
        val canRank = me == Rank.LEADER && id != viewer.uniqueId
        val canKick = TeamRules.canKick(me, member.rank())
        val sure = confirming == id
        val lore = listOfNotNull(
            line(member.rank().key().replaceFirstChar { it.uppercase() }),
            if (online) line("Online", NamedTextColor.GREEN) else line("Offline", NamedTextColor.DARK_GRAY),
            if (canRank) line(if (member.rank() == Rank.OFFICER) "Click to make them a member" else "Click to make them an officer", NamedTextColor.DARK_GRAY) else null,
            if (canKick) line(if (sure) "Shift-right-click again to kick them" else "Shift-right-click to kick", if (sure) NamedTextColor.RED else NamedTextColor.DARK_GRAY) else null)
        val head = item(Material.PLAYER_HEAD, member.name(), *lore.toTypedArray())
        head.editMeta(SkullMeta::class.java) { it.playerProfile = Bukkit.createProfile(id, member.name()) }
        put(slot, head) { type ->
            when {
                type == ClickType.SHIFT_RIGHT && canKick -> if (sure) {
                    confirming = null
                    plugin.actions().kick(viewer, team, id)
                    fill()
                } else ask(id)
                type == ClickType.LEFT && canRank -> {
                    plugin.actions().rank(viewer, team, id, if (team.rank(id) == Rank.OFFICER) Rank.MEMBER else Rank.OFFICER)
                    fill()
                }
            }
        }
    }

    private fun dye() = when (team.colour) {
        NamedTextColor.RED, NamedTextColor.DARK_RED -> Material.RED_DYE
        NamedTextColor.GOLD -> Material.ORANGE_DYE
        NamedTextColor.YELLOW -> Material.YELLOW_DYE
        NamedTextColor.GREEN, NamedTextColor.DARK_GREEN -> Material.LIME_DYE
        NamedTextColor.AQUA, NamedTextColor.DARK_AQUA -> Material.LIGHT_BLUE_DYE
        NamedTextColor.BLUE, NamedTextColor.DARK_BLUE -> Material.BLUE_DYE
        NamedTextColor.LIGHT_PURPLE -> Material.PINK_DYE
        NamedTextColor.DARK_PURPLE -> Material.PURPLE_DYE
        else -> Material.WHITE_DYE
    }

    private fun onOff(on: Boolean) = line(if (on) "On" else "Off", if (on) NamedTextColor.GREEN else NamedTextColor.RED)

    private fun leaderLine(leader: Boolean, text: String) = line(if (leader) text else "Only the leader can change this", NamedTextColor.DARK_GRAY)

    private fun line(text: String, colour: NamedTextColor = NamedTextColor.GRAY): Component = text(text, colour)

    private fun item(material: Material, name: String, vararg lore: Component): ItemStack {
        val item = ItemStack(material)
        item.editMeta { meta ->
            meta.displayName(text(name, NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false))
            meta.lore(lore.map { it.decoration(TextDecoration.ITALIC, false) })
        }
        return item
    }

    private fun put(slot: Int, item: ItemStack, click: ((ClickType) -> Unit)? = null) {
        chest.setItem(slot, item)
        if (click != null) clicks[slot] = click
    }

    private fun ask(about: Any) {
        confirming = about
        fill()
    }

    fun click(slot: Int, type: ClickType) {
        // they could have been kicked while it was open
        if (plugin.teams().of(viewer.uniqueId) !== team) return viewer.closeInventory()
        clicks[slot]?.invoke(type)
    }
}

/** Stops items being taken from the menu and passes clicks on. */
internal class MenuListener : Listener {

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val menu = event.inventory.getHolder(false) as? TeamMenu ?: return
        event.isCancelled = true
        if (event.rawSlot in 0 until event.inventory.size) menu.click(event.rawSlot, event.click)
    }

    @EventHandler
    fun onDrag(event: InventoryDragEvent) {
        if (event.inventory.getHolder(false) is TeamMenu) event.isCancelled = true
    }
}
