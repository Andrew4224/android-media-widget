package de.andrew4224.mediawidget.media

import android.content.Context
import android.media.session.MediaController
import android.media.session.PlaybackState.CustomAction
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** An extra button a player offers in its media session, e.g. "Add to Liked Songs". */
data class PlayerAction(val id: String, val name: String, val icon: Int)

/** Remembers the extra buttons each player offered last and which one the widget shows. */
object PlayerActions {

    private const val PREFS = "player_actions"
    private const val KEY_ACTIONS = "actions:"
    private const val KEY_CHOSEN = "chosen:"
    const val MAX_CHOSEN = 5

    fun remember(context: Context, controller: MediaController) {
        val actions = controller.offeredActions()
        if (actions.isEmpty()) return
        val key = KEY_ACTIONS + controller.packageName
        val encoded = encode(actions)
        val prefs = prefs(context)
        if (prefs.getString(key, null) != encoded) prefs.edit { putString(key, encoded) }
    }

    fun known(context: Context, packageName: String): List<PlayerAction> =
        prefs(context).getString(KEY_ACTIONS + packageName, null)?.let(::decode).orEmpty()

    fun chosen(context: Context, packageName: String): List<PlayerAction> =
        pick(context, packageName, known(context, packageName))

    /** Kept in the order the player offers them. */
    fun choose(context: Context, packageName: String, actions: List<PlayerAction>) {
        val known = known(context, packageName)
        val chosen = JSONArray(
            actions.sortedBy { known.indexOf(it) }.take(MAX_CHOSEN).map {
                JSONObject().put("id", it.id).put("index", known.indexOf(it))
            },
        )
        prefs(context).edit { putString(KEY_CHOSEN + packageName, chosen.toString()) }
    }

    /** The chosen buttons among the ones the player offers right now. */
    fun current(context: Context, controller: MediaController): List<PlayerAction> =
        pick(context, controller.packageName, controller.offeredActions())

    fun forget(context: Context, packageName: String) = prefs(context).edit {
        remove(KEY_ACTIONS + packageName)
        remove(KEY_CHOSEN + packageName)
    }

    // Toggles like "Like" / "Unlike" may swap their id, so the position is the fallback.
    private fun pick(
        context: Context,
        packageName: String,
        actions: List<PlayerAction>
    ): List<PlayerAction> {
        val json = prefs(context).getString(KEY_CHOSEN + packageName, null) ?: return emptyList()
        return runCatching {
            val chosen = JSONArray(json)
            (0 until chosen.length()).mapNotNull { i ->
                val item = chosen.getJSONObject(i)
                actions.firstOrNull { it.id == item.getString("id") }
                    ?: actions.getOrNull(item.getInt("index"))
            }.distinct()
        }.getOrDefault(emptyList())
    }

    private fun MediaController.offeredActions(): List<PlayerAction> =
        playbackState?.customActions.orEmpty().filter { it.icon != 0 }.map { it.toPlayerAction() }

    private fun CustomAction.toPlayerAction() = PlayerAction(action, name.toString(), icon)

    private fun encode(actions: List<PlayerAction>): String = JSONArray(
        actions.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon) },
    ).toString()

    private fun decode(json: String): List<PlayerAction> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            PlayerAction(item.getString("id"), item.getString("name"), item.getInt("icon"))
        }
    }.getOrDefault(emptyList())

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
