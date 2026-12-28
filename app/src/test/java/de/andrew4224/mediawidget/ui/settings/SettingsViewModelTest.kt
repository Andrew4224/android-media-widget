package de.andrew4224.mediawidget.ui.settings

import de.andrew4224.mediawidget.media.MediaState
import de.andrew4224.mediawidget.media.PlayerAction
import de.andrew4224.mediawidget.ui.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private var access = false
    private var widgetPlaced = false
    private var progressInterval = 5
    private var openPlayerAfter = 4
    private var retryDuration = 15
    private var retryInterval = 2
    private var coverColors = true
    private var backgroundOpacity = 100
    private var cornerRadius = 16
    private var textSize = 100
    private var ownColor: Int? = null
    private val mediaState = MutableStateFlow<MediaState>(MediaState.NoAccess)
    private var refreshMediaCalls = 0
    private var widgetUpdates = 0
    private val knownPlayers = mutableListOf<String>()
    private val ignoredPlayers = mutableSetOf<String>()
    private val favoritePlayers = mutableSetOf<String>()
    private val appLabels = mutableMapOf<String, String>()
    private val widgetActions = mutableMapOf<String, List<PlayerAction>>()

    private fun createViewModel() = SettingsViewModel(
        checkAccess = { access },
        checkWidget = { widgetPlaced },
        loadProgressInterval = { progressInterval },
        saveProgressInterval = { progressInterval = it },
        loadOpenPlayerAfter = { openPlayerAfter },
        saveOpenPlayerAfter = { openPlayerAfter = it },
        loadRetryDuration = { retryDuration },
        saveRetryDuration = { retryDuration = it },
        loadRetryInterval = { retryInterval },
        saveRetryInterval = { retryInterval = it },
        loadCoverColors = { coverColors },
        saveCoverColors = { coverColors = it },
        loadBackgroundOpacity = { backgroundOpacity },
        saveBackgroundOpacity = { backgroundOpacity = it },
        loadCornerRadius = { cornerRadius },
        saveCornerRadius = { cornerRadius = it },
        loadTextSize = { textSize },
        saveTextSize = { textSize = it },
        loadOwnColor = { ownColor },
        saveOwnColor = { ownColor = it },
        loadPlayers = {
            knownPlayers.map {
                PlayerOption(
                    it,
                    it,
                    it in ignoredPlayers,
                    it in favoritePlayers
                )
            }
        },
        savePlayerIgnored = { packageName, ignored ->
            if (ignored) ignoredPlayers += packageName else ignoredPlayers -= packageName
        },
        saveFavorite = { packageName, favorite ->
            if (favorite) favoritePlayers += packageName else favoritePlayers -= packageName
        },
        saveWidgetActions = { packageName, actions -> widgetActions[packageName] = actions },
        forgetPlayer = { knownPlayers -= it },
        savePlayerOrder = {
            knownPlayers.clear()
            knownPlayers += it
        },
        appLabel = { appLabels[it] },
        mediaState = mediaState,
        refreshMedia = { refreshMediaCalls++ },
        updateWidgets = { widgetUpdates++ },
    )

    /** uiState only updates while collected (WhileSubscribed), like in the real UI. */
    private fun TestScope.collect(viewModel: SettingsViewModel) {
        backgroundScope.launch(mainDispatcherRule.dispatcher) { viewModel.uiState.collect {} }
    }

    @Test
    fun `initial state reflects missing access and no session`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)

        assertEquals(SettingsUiState(hasNotificationAccess = false), viewModel.uiState.value)
    }

    @Test
    fun `initial state reflects granted access`() = runTest {
        access = true
        mediaState.value = MediaState.NoSession
        val viewModel = createViewModel()
        collect(viewModel)

        assertTrue(viewModel.uiState.value.hasNotificationAccess)
        assertNull(viewModel.uiState.value.sessionPackage)
    }

    @Test
    fun `active session is exposed with package, title and artist`() = runTest {
        access = true
        val viewModel = createViewModel()
        collect(viewModel)

        mediaState.value = MediaState.Active(
            packageName = "com.spotify.music",
            title = "Song",
            artist = "Artist",
            cover = null,
            isPlaying = true,
        )

        assertEquals(
            SettingsUiState(
                hasNotificationAccess = true,
                sessionPackage = "com.spotify.music",
                sessionTitle = "Song",
                sessionArtist = "Artist",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `remembered track is exposed as remembered`() = runTest {
        access = true
        val viewModel = createViewModel()
        collect(viewModel)

        mediaState.value = MediaState.Active(
            "com.spotify.music",
            "Song",
            null,
            null,
            isPlaying = false,
            isRemembered = true
        )

        assertEquals(
            SettingsUiState(
                hasNotificationAccess = true,
                sessionPackage = "com.spotify.music",
                sessionTitle = "Song",
                isRemembered = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `session disappears when playback ends`() = runTest {
        access = true
        mediaState.value =
            MediaState.Active("com.example.player", "Song", null, null, isPlaying = false)
        val viewModel = createViewModel()
        collect(viewModel)

        mediaState.value = MediaState.NoSession

        assertNull(viewModel.uiState.value.sessionPackage)
        assertNull(viewModel.uiState.value.sessionTitle)
    }

    @Test
    fun `refresh picks up newly granted access and updates widgets`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)

        access = true
        viewModel.refresh()

        assertTrue(viewModel.uiState.value.hasNotificationAccess)
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `refresh picks up revoked access`() = runTest {
        access = true
        val viewModel = createViewModel()
        collect(viewModel)

        access = false
        viewModel.refresh()

        assertFalse(viewModel.uiState.value.hasNotificationAccess)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `refresh picks up a newly placed widget`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertFalse(viewModel.uiState.value.hasWidget)

        widgetPlaced = true
        viewModel.refresh()

        assertTrue(viewModel.uiState.value.hasWidget)
    }

    @Test
    fun `changing the progress interval saves it and updates widgets`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertEquals(5, viewModel.uiState.value.progressInterval)

        viewModel.setProgressInterval(2)

        assertEquals(2, progressInterval)
        assertEquals(2, viewModel.uiState.value.progressInterval)
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `progress can be turned off`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setProgressInterval(0)

        assertEquals(0, progressInterval)
        assertEquals(0, viewModel.uiState.value.progressInterval)
    }

    @Test
    fun `opening the player when playback does not start can be turned off`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertEquals(4, viewModel.uiState.value.openPlayerAfter)

        viewModel.setOpenPlayerAfter(0)

        assertEquals(0, openPlayerAfter)
        assertEquals(0, viewModel.uiState.value.openPlayerAfter)
    }

    @Test
    fun `turning cover colors off saves it and updates widgets`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertTrue(viewModel.uiState.value.coverColors)

        viewModel.setCoverColors(false)

        assertFalse(coverColors)
        assertFalse(viewModel.uiState.value.coverColors)
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `changing opacity and corner radius saves them and updates widgets`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setBackgroundOpacity(40)
        viewModel.setCornerRadius(0)

        assertEquals(40, backgroundOpacity)
        assertEquals(0, cornerRadius)
        assertEquals(40, viewModel.uiState.value.backgroundOpacity)
        assertEquals(0, viewModel.uiState.value.cornerRadius)
        assertEquals(2, widgetUpdates)
    }

    @Test
    fun `changing text size and own color saves them and updates widgets`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setTextSize(130)
        viewModel.setOwnColor(0xFF1565C0.toInt())

        assertEquals(130, textSize)
        assertEquals(0xFF1565C0.toInt(), ownColor)
        assertEquals(130, viewModel.uiState.value.textSize)
        assertEquals(0xFF1565C0.toInt(), viewModel.uiState.value.ownColor)
        assertEquals(2, widgetUpdates)

        viewModel.setOwnColor(null)

        assertEquals(null, ownColor)
        assertEquals(null, viewModel.uiState.value.ownColor)
    }

    @Test
    fun `changing the retry interval saves it`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertEquals(2, viewModel.uiState.value.retryInterval)

        viewModel.setRetryInterval(4)

        assertEquals(4, retryInterval)
        assertEquals(4, viewModel.uiState.value.retryInterval)
    }

    @Test
    fun `changing the retry duration saves it`() = runTest {
        val viewModel = createViewModel()
        collect(viewModel)
        assertEquals(15, viewModel.uiState.value.retryDuration)

        viewModel.setRetryDuration(30)

        assertEquals(30, retryDuration)
        assertEquals(30, viewModel.uiState.value.retryDuration)
    }

    @Test
    fun `refresh without access change does not update widgets`() = runTest {
        access = true
        val viewModel = createViewModel()

        viewModel.refresh()
        viewModel.refresh()

        assertEquals(2, refreshMediaCalls)
        assertEquals(0, widgetUpdates)
    }

    @Test
    fun `refresh picks up newly detected players`() = runTest {
        access = true
        val viewModel = createViewModel()
        collect(viewModel)
        assertTrue(viewModel.uiState.value.players.isEmpty())

        knownPlayers += "com.example.player"
        viewModel.refresh()

        assertEquals(
            listOf(PlayerOption("com.example.player", "com.example.player", isIgnored = false)),
            viewModel.uiState.value.players,
        )
    }

    @Test
    fun `turning a player off ignores it and updates widgets`() = runTest {
        access = true
        knownPlayers += listOf("com.example.player", "com.spotify.music")
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setPlayerEnabled("com.example.player", enabled = false)

        assertEquals(setOf("com.example.player"), ignoredPlayers)
        assertEquals(
            listOf(true, false),
            viewModel.uiState.value.players.map { it.isIgnored },
        )
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `turning a player back on stops ignoring it`() = runTest {
        knownPlayers += "com.example.player"
        ignoredPlayers += "com.example.player"
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setPlayerEnabled("com.example.player", enabled = true)

        assertTrue(ignoredPlayers.isEmpty())
        assertFalse(viewModel.uiState.value.players.single().isIgnored)
    }

    @Test
    fun `choosing a favorite saves it and updates widgets`() = runTest {
        knownPlayers += listOf("com.example.player", "com.spotify.music")
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setFavorite("com.example.player", favorite = true)

        assertEquals(setOf("com.example.player"), favoritePlayers)
        assertEquals(listOf(true, false), viewModel.uiState.value.players.map { it.isFavorite })
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `removing the favorite clears it`() = runTest {
        knownPlayers += "com.example.player"
        favoritePlayers += "com.example.player"
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setFavorite("com.example.player", favorite = false)

        assertTrue(favoritePlayers.isEmpty())
        assertFalse(viewModel.uiState.value.players.single().isFavorite)
    }

    @Test
    fun `choosing a widget button saves it and updates widgets`() = runTest {
        knownPlayers += "com.spotify.music"
        val action = PlayerAction("like", "Add to Liked Songs", 1)
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.setWidgetActionEnabled("com.spotify.music", action, enabled = true)

        assertEquals(listOf(action), widgetActions["com.spotify.music"])
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `forgetting a player removes it and updates widgets`() = runTest {
        knownPlayers += listOf("com.example.player", "com.spotify.music")
        val viewModel = createViewModel()
        collect(viewModel)

        viewModel.forget("com.example.player")

        assertEquals(
            listOf("com.spotify.music"),
            viewModel.uiState.value.players.map { it.packageName })
        assertEquals(1, refreshMediaCalls)
        assertEquals(1, widgetUpdates)
    }

    @Test
    fun `active session is exposed with the app name`() = runTest {
        access = true
        appLabels["com.spotify.music"] = "Spotify"
        val viewModel = createViewModel()
        collect(viewModel)

        mediaState.value =
            MediaState.Active("com.spotify.music", "Song", null, null, isPlaying = true)

        assertEquals("Spotify", viewModel.uiState.value.sessionLabel)
        assertEquals("com.spotify.music", viewModel.uiState.value.sessionPackage)
    }
}
