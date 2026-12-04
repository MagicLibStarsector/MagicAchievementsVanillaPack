package org.wisp.magicachievements

import com.fs.starfarer.api.Global
import com.fs.starfarer.api.input.InputEventAPI
import com.fs.starfarer.api.util.IntervalUtil
import java.util.*

/**
 * Un-lost a battle: the player loads a save and fights the same fleets as in their last battle.
 */
class RevisionistAchievement : VanillaPackAchievement(
    paintjobRewards = listOf("champion_acidTrip", "conquest_acidTrip", "pegasus_acidTrip", "sunder_acidTrip", "hammerhead_acidTrip")
) {
    companion object {
        private const val FLEET_IDS_HASHED_KEY = "magicachievement_revisionist_fleetIdsInBattleHash"
        private const val LOADED_SAVE_KEY = "magicachievement_revisionist_loadedSave"
        private val interval = IntervalUtil(1f, 1f)
    }

    override fun onSaveGameLoaded(isComplete: Boolean) {
        super.onSaveGameLoaded(isComplete)
        if (!isComplete) achievementMemory[LOADED_SAVE_KEY] = true
    }

    override fun advanceInCombat(amount: Float, events: List<InputEventAPI>, isSimulation: Boolean) {
        super.advanceInCombat(amount, events, isSimulation)
        if (isSimulation) return

        // No need to check every frame.
        interval.advance(amount)
        if (!interval.intervalElapsed()) return

        // Uses each ship's campaign fleet. In a fleet encounter, a ship's fleetData.fleet is a temporary fleet the game
        // builds for the battle, with a new id every time, so the real fleet comes from the player's battle instead.
        // Fighters have no source fleet there, so they are left out. Outside a fleet encounter (a battle started by a
        // mod) there is no campaign battle, and fleetData.fleet is the real fleet.
        // A captain's fleet doesn't work either: it is only set for officers, not the player character.
        // Sorted so the order ships were deployed in doesn't change the hash.
        val battle = Global.getSector().playerFleet?.battle
        val allFleetIdsInBattle = Global.getCombatEngine().ships
            .mapNotNull { ship ->
                val member = ship.fleetMember ?: return@mapNotNull null
                if (battle != null) battle.getSourceFleet(member)?.id else member.fleetData?.fleet?.id
            }
            .distinct()
            .sorted()
        if (allFleetIdsInBattle.size < 2) return // During deployment, the other fleet is not in the battle yet.
        val fleetIdsHashed = Objects.hash(allFleetIdsInBattle)

        if (achievementMemory[FLEET_IDS_HASHED_KEY] as? Int == fleetIdsHashed) {
            // The same fleets as the last battle. After a load, that's the player fighting it again.
            if (achievementMemory[LOADED_SAVE_KEY] == true) completeAchievement()
        } else {
            // A different battle. Remember its fleets, and that it wasn't fought again after a load.
            achievementMemory[FLEET_IDS_HASHED_KEY] = fleetIdsHashed
            achievementMemory[LOADED_SAVE_KEY] = false
        }
    }
}
