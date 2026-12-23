package de.andrew4224.mediawidget.ui.players

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.media.PlayerAction
import de.andrew4224.mediawidget.media.PlayerActions
import de.andrew4224.mediawidget.ui.common.AppTheme
import de.andrew4224.mediawidget.ui.common.PageHeader
import de.andrew4224.mediawidget.ui.common.cardBackground
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.pageBackground
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.ui.settings.PlayerOption
import kotlinx.coroutines.launch

@Composable
fun PlayersScreen(
    players: List<PlayerOption>,
    onBack: () -> Unit,
    onPlayerEnabledChange: (String, Boolean) -> Unit,
    onFavoriteChange: (String, Boolean) -> Unit,
    onWidgetActionChange: (String, PlayerAction, Boolean) -> Unit,
    onForget: (String) -> Unit,
    onOrderChange: (List<String>) -> Unit,
) {
    var showLegend by rememberSaveable { mutableStateOf(false) }
    val ordered = remember(players) { players.toMutableStateList() }
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState, PLAYER_ITEM)
    reorder.onMove = { from, to ->
        val fromIndex = ordered.indexOfFirst { it.packageName == from }
        val toIndex = ordered.indexOfFirst { it.packageName == to }
        if (fromIndex >= 0 && toIndex >= 0) ordered.add(toIndex, ordered.removeAt(fromIndex))
    }
    reorder.onDrop = {
        val order = ordered.map { it.packageName }
        if (order != players.map { it.packageName }) onOrderChange(order)
    }
    AppTheme {
        Scaffold(containerColor = pageBackground) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { PageHeader(stringResource(R.string.settings_players_title), onBack) }
                item {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (players.isEmpty()) {
                            Text(stringResource(R.string.settings_players_none))
                        } else {
                            Text(stringResource(R.string.settings_players_text))
                            Text(
                                stringResource(R.string.settings_players_favorite),
                                style = typography.bodySmall
                            )
                            Text(
                                stringResource(R.string.settings_players_switch),
                                style = typography.bodySmall
                            )
                            Text(
                                stringResource(R.string.settings_players_actions),
                                style = typography.bodySmall
                            )
                            Text(
                                stringResource(R.string.settings_players_connected),
                                style = typography.bodySmall
                            )
                            Text(
                                stringResource(R.string.settings_players_forget),
                                style = typography.bodySmall
                            )
                        }
                    }
                }
                if (players.isNotEmpty() && players.all { it.isIgnored }) {
                    item { AllPlayersOffWarning() }
                }
                items(ordered, key = { it.packageName }, contentType = { PLAYER_ITEM }) { player ->
                    val isDragged = reorder.draggedKey == player.packageName
                    Box(
                        modifier = if (isDragged) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer { translationY = reorder.offset }
                        } else {
                            Modifier.animateItem()
                        },
                    ) {
                        ForgettablePlayer(player, onForget) {
                            PlayerRow(
                                player,
                                Modifier.reorderHandle(reorder, player.packageName),
                                onPlayerEnabledChange,
                                onFavoriteChange,
                                onWidgetActionChange
                            )
                        }
                    }
                }
                if (players.any { it.actions.isNotEmpty() }) {
                    item {
                        OutlinedButton(
                            onClick = { showLegend = true },
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Text(stringResource(R.string.settings_players_legend_show))
                        }
                    }
                }
            }
            if (showLegend) {
                ButtonLegendDialog(
                    players.filter { it.actions.isNotEmpty() }.sortedBy { it.label.lowercase() }
                ) {
                    showLegend = false
                }
            }
        }
    }
}

@Composable
internal fun AllPlayersOffWarning() {
    Text(stringResource(R.string.settings_players_all_off), color = colorScheme.error)
}

@Composable
private fun ForgettablePlayer(
    player: PlayerOption,
    onForget: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        onDismiss = {
            onForget(player.packageName)
            // A player with an active session is known again right away and stays in the list.
            scope.launch { state.reset() }
        },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CardDefaults.shape)
                    .background(colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    stringResource(R.string.settings_players_forget_action),
                    color = colorScheme.onErrorContainer
                )
            }
        },
    ) {
        content()
    }
}

@Composable
private fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { APP_ICON_SIZE.roundToPx() }
    return remember(packageName, sizePx) { AppIcons.get(context, packageName, sizePx) }
}

private val APP_ICON_SIZE = 36.dp
private const val PLAYER_ITEM = "player"

@Composable
private fun PlayerRow(
    player: PlayerOption,
    dragHandle: Modifier,
    onEnabledChange: (String, Boolean) -> Unit,
    onFavoriteChange: (String, Boolean) -> Unit,
    onWidgetActionChange: (String, PlayerAction, Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = !player.isIgnored,
                    role = Role.Switch,
                    onValueChange = { onEnabledChange(player.packageName, it) },
                )
                .padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle),
                contentDescription = stringResource(R.string.cd_reorder),
                tint = colorScheme.onSurfaceVariant,
                modifier = dragHandle.padding(
                    start = 12.dp,
                    end = 4.dp,
                    top = 12.dp,
                    bottom = 12.dp
                ),
            )
            IconToggleButton(
                checked = player.isFavorite,
                onCheckedChange = { onFavoriteChange(player.packageName, it) },
                enabled = !player.isIgnored,
            ) {
                Icon(
                    painter = painterResource(if (player.isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (player.isIgnored) colorScheme.outlineVariant else colorScheme.primary,
                )
            }
            val icon = rememberAppIcon(player.packageName)
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier.size(APP_ICON_SIZE)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_music_note),
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(APP_ICON_SIZE)
                        .padding(6.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(player.label)
                Text(
                    player.packageName,
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = !player.isIgnored, onCheckedChange = null)
        }
        if (player.actions.isNotEmpty()) {
            WidgetActionChooser(player, onWidgetActionChange)
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun WidgetActionChooser(
    player: PlayerOption,
    onWidgetActionChange: (String, PlayerAction, Boolean) -> Unit,
) {
    val enabled = !player.isIgnored
    val isFull = player.widgetActions.size >= PlayerActions.MAX_CHOSEN
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.settings_players_selectable_icons),
            style = typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            player.actions.forEach { action ->
                val selected = action in player.widgetActions
                ActionToggle(
                    packageName = player.packageName,
                    action = action,
                    selected = selected,
                    enabled = enabled && (selected || !isFull),
                    onToggle = { onWidgetActionChange(player.packageName, action, it) },
                )
            }
        }
    }
}

@Composable
private fun ActionToggle(
    packageName: String,
    action: PlayerAction,
    selected: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val selectedBackground = colorResource(R.color.selected_icon_background)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) selectedBackground else Color.Transparent)
            .border(
                1.dp,
                if (selected) selectedBackground else colorScheme.outlineVariant,
                CircleShape
            )
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onToggle
            ),
        contentAlignment = Alignment.Center,
    ) {
        ActionIcon(
            packageName,
            action,
            tint = when {
                selected -> colorResource(R.color.selected_icon)
                enabled -> colorScheme.onSurfaceVariant
                else -> colorScheme.outlineVariant
            },
        )
    }
}

@Composable
private fun ButtonLegendDialog(players: List<PlayerOption>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_players_legend_close)) }
        },
        title = { Text(stringResource(R.string.settings_players_legend_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                players.forEach { player ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            player.label,
                            style = typography.titleSmall,
                            color = colorScheme.primary
                        )
                        player.actions.forEach { action ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ActionIcon(player.packageName, action)
                                Spacer(Modifier.width(12.dp))
                                Text(action.name)
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ActionIcon(
    packageName: String,
    action: PlayerAction,
    tint: Color = colorScheme.onSurfaceVariant,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { ACTION_ICON_SIZE.roundToPx() }
    val icon = remember(packageName, action.icon, sizePx) {
        AppIcons.resource(context, packageName, action.icon, sizePx)
    } ?: return
    Icon(
        bitmap = icon,
        contentDescription = action.name,
        tint = tint,
        modifier = Modifier.size(ACTION_ICON_SIZE),
    )
}

private val ACTION_ICON_SIZE = 24.dp

@Preview(name = "Players", showBackground = true)
@Composable
private fun PlayersScreenPreview() {
    PlayersScreen(
        players = listOf(
            PlayerOption(
                SPOTIFY_PACKAGE,
                "Spotify",
                isIgnored = false,
                isFavorite = true,
                actions = listOf(PlayerAction("like", "Add to Liked Songs", 0)),
                widgetActions = listOf(PlayerAction("like", "Add to Liked Songs", 0)),
            ),
            PlayerOption("com.google.android.youtube", "YouTube", isIgnored = true),
        ),
        onBack = {},
        onPlayerEnabledChange = { _, _ -> },
        onFavoriteChange = { _, _ -> },
        onWidgetActionChange = { _, _, _ -> },
        onForget = {},
        onOrderChange = {},
    )
}

@Preview(name = "All players off", showBackground = true)
@Composable
private fun PlayersScreenAllOffPreview() {
    PlayersScreen(
        players = listOf(PlayerOption(SPOTIFY_PACKAGE, "Spotify", isIgnored = true)),
        onBack = {},
        onPlayerEnabledChange = { _, _ -> },
        onFavoriteChange = { _, _ -> },
        onWidgetActionChange = { _, _, _ -> },
        onForget = {},
        onOrderChange = {},
    )
}
