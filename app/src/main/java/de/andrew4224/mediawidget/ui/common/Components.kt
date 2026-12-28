package de.andrew4224.mediawidget.ui.common

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.andrew4224.mediawidget.R

/** [ChoicePills] of second values; 0 is shown as "Off". */
@Composable
internal fun SecondsChoice(options: List<Int>, selected: Int, onSelect: (Int) -> Unit) =
    ChoicePills(options, selected, onSelect) { secondsLabel(it) }

/** "5 s", or "Off" for 0. */
@Composable
internal fun secondsLabel(seconds: Int): String =
    if (seconds == 0) {
        stringResource(R.string.settings_off)
    } else {
        stringResource(R.string.settings_seconds, seconds)
    }

@Composable
internal fun ValueChoice(
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: @Composable (Int) -> String,
) = ChoicePills(options, selected, onSelect, label)

/**
 * One rounded pill per option, as wide as its text, wrapping onto a new line when they do not
 * fit; the selected one is filled.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoicePills(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val container by animateColorAsState(
                if (isSelected) colorScheme.primary else colorScheme.surfaceContainerHighest,
                label = "pill",
            )
            val content by animateColorAsState(
                if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                label = "pillText",
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(container)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = typography.labelLarge,
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A single pill that switches something on and off, styled like [ChoicePills]. */
@Composable
internal fun TogglePill(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val container by animateColorAsState(
        if (checked) colorScheme.tertiary else colorScheme.surfaceContainerHighest,
        label = "toggle",
    )
    val content by animateColorAsState(
        if (checked) colorScheme.onTertiary else colorScheme.onSurface,
        label = "toggleText",
    )
    Row(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(container)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(if (checked) R.drawable.ic_star else R.drawable.ic_star_outline),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = typography.labelLarge, color = content, maxLines = 1)
    }
}

/** A setting's name, an optional hint below it and its pills. */
@Composable
internal fun <T> LabeledChoice(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    hint: String? = null,
    label: @Composable (T) -> String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = typography.titleSmall)
        ChoicePills(options, selected, onSelect, label)
        if (hint != null) {
            Text(hint, style = typography.bodySmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/**
 * Large title at the top of a page; with [onBack] it gets a back button, [actions] sit at the
 * right end.
 */
@Composable
internal fun PageHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = if (onBack == null) typography.headlineLarge else typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/**
 * A scrolling page with a [PageHeader]. Tabs leave [onBack] out; [overlay] is drawn above the
 * content, e.g. for a toast.
 */
@Composable
internal fun SubPage(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBackground),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PAGE_PADDING, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                PageHeader(title, onBack, actions)
                content()
                Spacer(Modifier.height(8.dp))
            }
            overlay()
        }
    }
}

internal val PAGE_PADDING = 20.dp

@Composable
internal fun SettingsButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) {
        Text(text)
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
    }
}

/** A thin line between the settings of one [Section]. */
@Composable
internal fun SectionDivider() =
    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

/** A titled card; the title sits above it, like a group label. */
@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = typography.titleSmall,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        AppCard {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

/** A rounded surface in the card color of the app. */
@Composable
internal fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = cardBackground,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (onClick == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = color,
            content = content,
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = color,
            content = content,
        )
    }
}

/** Rows like [NavRow] in one card, separated by thin lines, with an optional group label. */
@Composable
internal fun RowGroup(title: String?, vararg rows: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Text(
                title,
                style = typography.titleSmall,
                color = colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        AppCard {
            Column {
                rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 76.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    row()
                }
            }
        }
    }
}

/** A list row with an icon badge, a title, an optional subtitle and a chevron. */
@Composable
internal fun NavRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    subtitleColor: Color = colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = typography.bodyMedium, color = subtitleColor)
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
        )
    }
}

/** An icon on a round tinted background. */
@Composable
internal fun IconBadge(
    icon: Int,
    container: Color = colorScheme.primaryContainer,
    content: Color = colorScheme.onPrimaryContainer,
    size: Dp = 44.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size / 2),
        )
    }
}

/** "How it works" with a short [summary]; the [details] unfold with a tap. */
@Composable
internal fun HowItWorksCard(summary: String, details: List<Int>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "expand")
    AppCard(onClick = { expanded = !expanded }) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(R.drawable.ic_info, size = 40.dp)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.players_howto_title),
                        style = typography.titleMedium
                    )
                    Text(
                        summary,
                        style = typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 56.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    details.forEach {
                        Text(
                            stringResource(it),
                            style = typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Calls [onBack] on the system back gesture while [enabled]. */
@Composable
internal fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val dispatcher = (LocalContext.current as? ComponentActivity)?.onBackPressedDispatcher ?: return
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBack by rememberUpdatedState(onBack)
    val callback = remember {
        object : OnBackPressedCallback(enabled) {
            override fun handleOnBackPressed() = currentOnBack()
        }
    }
    SideEffect { callback.isEnabled = enabled }
    DisposableEffect(dispatcher, lifecycleOwner) {
        dispatcher.addCallback(lifecycleOwner, callback)
        onDispose { callback.remove() }
    }
}
