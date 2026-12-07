package com.mhurston.ascendant.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mhurston.ascendant.domain.CardioIntensity
import com.mhurston.ascendant.domain.CardioMode
import com.mhurston.ascendant.domain.CardioRate
import com.mhurston.ascendant.domain.CustomExercise
import com.mhurston.ascendant.domain.ExerciseGoal
import com.mhurston.ascendant.domain.Profile
import com.mhurston.ascendant.domain.Sex
import com.mhurston.ascendant.domain.VideoLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ascendant_settings")

private const val VIDEO_SEP = "<|>" // delimiter — won't appear in titles/URLs

/** One stored custom-exercise definition -> its record. Null when the entry is too short to
 *  carry an id and a name. Every later field falls back to its default, so a definition
 *  written by an older build (which had fewer of them) still loads with its meaning intact. */
private fun decodeCustomExercise(encoded: String): CustomExercise? {
    val parts = encoded.split(VIDEO_SEP)
    if (parts.size < 2) return null
    fun <T : Enum<T>> pick(index: Int, values: Array<T>, fallback: T): T =
        values.firstOrNull { it.name == parts.getOrNull(index) } ?: fallback
    return CustomExercise(
        id = parts[0],
        name = parts[1],
        archived = parts.getOrNull(2) == "1",
        goal = ExerciseGoal.forName(parts.getOrNull(3) ?: ""),
        cardioMode = pick(4, CardioMode.entries.toTypedArray(), CardioMode.DISTANCE),
        cardioRate = pick(5, CardioRate.entries.toTypedArray(), CardioRate.WALK),
        cardioIntensity = pick(6, CardioIntensity.entries.toTypedArray(), CardioIntensity.MODERATE)
    )
}

private fun encodeCustomExercise(ex: CustomExercise): String = listOf(
    ex.id, ex.name, if (ex.archived) "1" else "0", ex.goal.name,
    ex.cardioMode.name, ex.cardioRate.name, ex.cardioIntensity.name
).joinToString(VIDEO_SEP)

/** Persists the user's body profile, first-run flags, and video favorites/additions. */
class ProfileStore(private val context: Context) {

    private object Keys {
        val SEX_MALE = booleanPreferencesKey("sex_male")
        val AGE = intPreferencesKey("age")
        val HEIGHT = doublePreferencesKey("height_cm")
        val WEIGHT = doublePreferencesKey("weight_kg")
        val GOAL_WEIGHT = doublePreferencesKey("goal_weight_kg")
        val START_WEIGHT = doublePreferencesKey("start_weight_kg")
        val DECAY_ANCHOR = stringPreferencesKey("decay_anchor") // ISO date of first app use
        val FAV_VIDEOS = stringSetPreferencesKey("fav_videos")  // favorited URLs
        val USER_VIDEOS = stringSetPreferencesKey("user_videos") // "key<|>title<|>url"
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val PASSIVE_SYNC_ON = booleanPreferencesKey("passive_sync_on") // Health Connect sync enabled
        val LAST_PASSIVE_SYNC = stringPreferencesKey("last_passive_sync") // ISO-8601 instant
        // v1 only reached 30 days back and missed older step days; v2 covers every step day.
        val BRISK_BACKFILL_DONE = booleanPreferencesKey("brisk_backfill_all_done")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val AVATAR = stringPreferencesKey("avatar")
        val CUSTOM_EXERCISES = stringSetPreferencesKey("custom_exercises") // "id<|>name"
    }

    // --- Custom (supplementary) exercise definitions --------------------------
    // Encoded "id<|>name<|>archived<|>GOAL<|>CARDIO_MODE<|>CARDIO_RATE<|>CARDIO_INTENSITY".
    // Every field after the name is optional and falls back to its default, so definitions
    // written by any older build still load (2 parts = name only, 4 = through the goal).
    val customExercises: Flow<List<CustomExercise>> =
        context.dataStore.data.map { p ->
            (p[Keys.CUSTOM_EXERCISES] ?: emptySet())
                .mapNotNull { decodeCustomExercise(it) }
                .sortedBy { it.name.lowercase() }
        }

    suspend fun addCustomExercise(
        name: String,
        goal: com.mhurston.ascendant.domain.ExerciseGoal =
            com.mhurston.ascendant.domain.ExerciseGoal.NONE
    ) {
        val clean = name.trim().take(40)
        if (clean.isBlank()) return
        val id = "c${System.currentTimeMillis()}"
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.CUSTOM_EXERCISES] ?: emptySet()
            prefs[Keys.CUSTOM_EXERCISES] =
                cur + encodeCustomExercise(CustomExercise(id, clean, goal = goal))
        }
    }

    /** Re-point an existing definition at a different category (or NONE). Applies to every
     *  day it was ever logged, since credit is resolved at read time, not stored per day. */
    suspend fun setCustomExerciseGoal(id: String, goal: com.mhurston.ascendant.domain.ExerciseGoal) {
        editCustomExercise(id) { it.copy(goal = goal) }
    }

    /** Set how a Cardio exercise is measured and what a unit of it is worth. Like the goal,
     *  this re-scores every day it was ever logged. */
    suspend fun setCustomExerciseCardio(
        id: String,
        mode: com.mhurston.ascendant.domain.CardioMode,
        rate: com.mhurston.ascendant.domain.CardioRate,
        intensity: com.mhurston.ascendant.domain.CardioIntensity
    ) {
        editCustomExercise(id) {
            it.copy(cardioMode = mode, cardioRate = rate, cardioIntensity = intensity)
        }
    }

    /** Rewrite one definition in place, leaving every other entry untouched. */
    private suspend fun editCustomExercise(id: String, change: (CustomExercise) -> CustomExercise) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.CUSTOM_EXERCISES] ?: emptySet()
            prefs[Keys.CUSTOM_EXERCISES] = cur.map { entry ->
                val ex = decodeCustomExercise(entry)
                if (ex != null && ex.id == id) encodeCustomExercise(change(ex)) else entry
            }.toSet()
        }
    }

    /** Hard-delete a definition. Only safe when it has no logged history. */
    suspend fun removeCustomExercise(id: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.CUSTOM_EXERCISES] ?: emptySet()
            prefs[Keys.CUSTOM_EXERCISES] = cur.filterNot { it.substringBefore(VIDEO_SEP) == id }.toSet()
        }
    }

    /** Merge restored custom-exercise definitions (backup import). Entries whose id already
     *  exists on-device are kept as-is; unknown ids are added, so past logs resolve again. */
    suspend fun mergeCustomExercises(imported: List<com.mhurston.ascendant.domain.CustomExercise>) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.CUSTOM_EXERCISES] ?: emptySet()
            val existingIds = cur.map { it.substringBefore(VIDEO_SEP) }.toSet()
            val added = imported
                .filter { it.id.isNotBlank() && it.name.isNotBlank() && it.id !in existingIds }
                .map { encodeCustomExercise(it.copy(name = it.name.take(40))) }
            prefs[Keys.CUSTOM_EXERCISES] = cur + added
        }
    }

    /** Soft-remove: hide from active options but keep the name so past logs still resolve. */
    suspend fun archiveCustomExercise(id: String) {
        editCustomExercise(id) { it.copy(archived = true) }
    }

    val avatar: Flow<com.mhurston.ascendant.domain.Avatar> = context.dataStore.data.map {
        runCatching { com.mhurston.ascendant.domain.Avatar.valueOf(it[Keys.AVATAR] ?: "MALE") }
            .getOrDefault(com.mhurston.ascendant.domain.Avatar.MALE)
    }

    suspend fun setAvatar(a: com.mhurston.ascendant.domain.Avatar) {
        context.dataStore.edit { it[Keys.AVATAR] = a.name }
    }

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.REMINDER_ON] ?: false }

    suspend fun setReminderEnabled(on: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_ON] = on }
    }

    // --- Passive activity sync (Health Connect) -------------------------------
    val passiveSyncEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.PASSIVE_SYNC_ON] ?: false }

    suspend fun setPassiveSyncEnabled(on: Boolean) {
        context.dataStore.edit { it[Keys.PASSIVE_SYNC_ON] = on }
    }

    /** ISO-8601 instant of the last successful passive sync, or null if never synced. */
    val lastPassiveSync: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_PASSIVE_SYNC] }

    suspend fun setLastPassiveSync(instant: String) {
        context.dataStore.edit { it[Keys.LAST_PASSIVE_SYNC] = instant }
    }

    /** True once the one-time brisk-minute backfill of every step day has run successfully. */
    val briskBackfillDone: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.BRISK_BACKFILL_DONE] ?: false }

    suspend fun setBriskBackfillDone() {
        context.dataStore.edit { it[Keys.BRISK_BACKFILL_DONE] = true }
    }

    // Default to IMPERIAL (US units) unless the user switches to metric.
    val unitSystem: Flow<com.mhurston.ascendant.domain.UnitSystem> =
        context.dataStore.data.map {
            runCatching { com.mhurston.ascendant.domain.UnitSystem.valueOf(it[Keys.UNIT_SYSTEM] ?: "IMPERIAL") }
                .getOrDefault(com.mhurston.ascendant.domain.UnitSystem.IMPERIAL)
        }

    suspend fun setUnitSystem(u: com.mhurston.ascendant.domain.UnitSystem) {
        context.dataStore.edit { it[Keys.UNIT_SYSTEM] = u.name }
    }

    val profile: Flow<Profile> = context.dataStore.data.map { p ->
        Profile(
            sex = if (p[Keys.SEX_MALE] != false) Sex.MALE else Sex.FEMALE,
            age = p[Keys.AGE] ?: 30,
            heightCm = p[Keys.HEIGHT] ?: 178.0,
            weightKg = p[Keys.WEIGHT] ?: 80.0,
            goalWeightKg = p[Keys.GOAL_WEIGHT] ?: 0.0,
            startWeightKg = p[Keys.START_WEIGHT] ?: 0.0
        )
    }

    /** The date inactivity decay starts counting from (first app use). */
    val decayAnchor: Flow<String?> = context.dataStore.data.map { it[Keys.DECAY_ANCHOR] }

    suspend fun ensureDecayAnchor(today: String) {
        context.dataStore.edit {
            if (it[Keys.DECAY_ANCHOR] == null) it[Keys.DECAY_ANCHOR] = today
        }
    }

    suspend fun saveProfile(p: Profile) {
        context.dataStore.edit {
            it[Keys.SEX_MALE] = p.sex == Sex.MALE
            it[Keys.AGE] = p.age
            it[Keys.HEIGHT] = p.heightCm
            it[Keys.WEIGHT] = p.weightKg
            it[Keys.GOAL_WEIGHT] = p.goalWeightKg
            // Capture the starting weight the first time a goal is set so progress has an anchor.
            val existingStart = it[Keys.START_WEIGHT] ?: 0.0
            it[Keys.START_WEIGHT] = when {
                p.startWeightKg > 0.0 -> p.startWeightKg
                p.goalWeightKg > 0.0 && existingStart <= 0.0 -> p.weightKg
                else -> existingStart
            }
        }
    }

    suspend fun resetGoalStart(toWeight: Double) {
        context.dataStore.edit { it[Keys.START_WEIGHT] = toWeight }
    }

    // --- Videos: favorites + user-added ---------------------------------------
    val favoriteVideoUrls: Flow<Set<String>> =
        context.dataStore.data.map { it[Keys.FAV_VIDEOS] ?: emptySet() }

    val userVideos: Flow<List<VideoLink>> = context.dataStore.data.map { p ->
        (p[Keys.USER_VIDEOS] ?: emptySet()).mapNotNull { encoded ->
            val parts = encoded.split(VIDEO_SEP)
            if (parts.size == 3) VideoLink(parts[0], parts[1], parts[2], userAdded = true) else null
        }
    }

    suspend fun toggleFavorite(url: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.FAV_VIDEOS] ?: emptySet()
            prefs[Keys.FAV_VIDEOS] = if (url in cur) cur - url else cur + url
        }
    }

    suspend fun addUserVideo(v: VideoLink) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.USER_VIDEOS] ?: emptySet()
            prefs[Keys.USER_VIDEOS] = cur + "${v.exerciseKey}$VIDEO_SEP${v.title}$VIDEO_SEP${v.url}"
        }
    }

    /** Merge restored favorite URLs into the on-device set (backup import). */
    suspend fun mergeFavorites(urls: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FAV_VIDEOS] = (prefs[Keys.FAV_VIDEOS] ?: emptySet()) + urls
        }
    }

    /** Merge restored user-added videos (backup import); the string-set union dedupes. */
    suspend fun mergeUserVideos(videos: List<VideoLink>) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.USER_VIDEOS] ?: emptySet()
            prefs[Keys.USER_VIDEOS] = cur + videos
                .filter { it.exerciseKey.isNotBlank() && it.url.isNotBlank() }
                .map { "${it.exerciseKey}$VIDEO_SEP${it.title}$VIDEO_SEP${it.url}" }
        }
    }
}
