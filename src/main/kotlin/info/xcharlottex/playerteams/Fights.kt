package info.xcharlottex.playerteams

import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.AreaEffectCloudApplyEvent
import org.bukkit.event.entity.EntityCombustByEntityEvent
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.PotionSplashEvent
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

/** Stops teammates and allies hurting each other. */
internal class Fights(private val plugin: PlayerTeams) : Listener {

    private fun safe(attacker: Player, victim: Entity) =
        victim is Player && !plugin.teams().canHurt(attacker.uniqueId, victim.uniqueId, plugin.settings().allyPvp())

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onHit(event: EntityDamageByEntityEvent) {
        val attacker = Blame.of(event.damager) ?: return
        if (!safe(attacker, event.entity)) return
        event.isCancelled = true
        attacker.sendActionBar(plugin.settings().message("no-pvp"))
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onSetAlight(event: EntityCombustByEntityEvent) {
        val attacker = Blame.of(event.combuster) ?: return
        if (safe(attacker, event.entity)) event.isCancelled = true
    }

    // healing and speed are fine to throw at teammates
    private fun harmful(effects: Collection<PotionEffect>) = effects.any { it.type.effectCategory == PotionEffectType.Category.HARMFUL }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onSplash(event: PotionSplashEvent) {
        if (!harmful(event.potion.effects)) return
        val attacker = Blame.of(event.potion) ?: return
        for (hit in event.affectedEntities) if (safe(attacker, hit)) event.setIntensity(hit, 0.0)
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onCloud(event: AreaEffectCloudApplyEvent) {
        val cloud = event.entity
        if (cloud.basePotionType != null && !harmful(cloud.customEffects + cloud.basePotionType!!.potionEffects)) return
        val attacker = Blame.of(cloud) ?: return
        event.affectedEntities.removeIf { safe(attacker, it) }
    }
}
