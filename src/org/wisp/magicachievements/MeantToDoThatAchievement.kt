package org.wisp.magicachievements

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.combat.CombatEntityAPI
import com.fs.starfarer.api.combat.ShipAPI
import com.fs.starfarer.api.combat.listeners.ApplyDamageResultAPI
import com.fs.starfarer.api.combat.listeners.DamageListener
import com.fs.starfarer.api.input.InputEventAPI

/**
 * Destroyed an enemy ship with your own ship's explosion.
 */
class MeantToDoThatAchievement : VanillaPackAchievement(paintjobRewards = listOf("cryo_phaeton")) {
    private val damageListener = object : DamageListener {
        override fun reportDamageApplied(source: Any?, target: CombatEntityAPI?, result: ApplyDamageResultAPI?) {
            if (Global.getSettings().isDevMode || result == null || result.isDps || result.damageToHull <= 0f) return
            if (target !is ShipAPI || source !is ShipAPI || source != Global.getCombatEngine().playerShip) return
            if (target.isAlive || source.isAlive) return
            // Only count enemy ships, not fighters or allies.
            if (target.isFighter || target.originalOwner == source.originalOwner) return

            logger.info("Damage (${result.damageToHull} ${result.type.name} to hull) applied to ${target.id} by ${source.id}, with both dead.")
            completeAchievement()
            Global.getCombatEngine().ships.forEach { it.removeListener(this) }
        }
    }

    override fun advanceInCombat(amount: Float, events: List<InputEventAPI>, isSimulation: Boolean) {
        super.advanceInCombat(amount, events, isSimulation)
        if (isSimulation) return

        for (ship in Global.getCombatEngine().ships) {
            if (ship.isAlive && !ship.hasListener(damageListener)) ship.addListener(damageListener)
        }
    }
}
