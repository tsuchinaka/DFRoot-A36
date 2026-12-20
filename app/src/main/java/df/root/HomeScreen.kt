@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package df.root

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: DfrootState,
    onRun: () -> Unit,
    onAutoEnabledChange: (Boolean) -> Unit,
    onKgEnabledChange: (Boolean) -> Unit,
    onShowOnUnlockChange: (Boolean) -> Unit,
    onReboot: () -> Unit,
    onOpenManager: () -> Unit,
    onCopySu: () -> Unit,
    onRepairRootSide: () -> Unit,
) {
    val status = LocalStatusColors.current
    val colors = MaterialTheme.colorScheme
    val chain = state.chain
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var confirmReboot by remember { mutableStateOf(false) }

    LaunchedEffect(chain.retryAt, state.running, state.runStartedAt) {
        now = SystemClock.elapsedRealtime()
        if (!state.running && chain.retryAt <= now) {
            return@LaunchedEffect
        }
        while (true) {
            delay(1000)
            now = SystemClock.elapsedRealtime()
            if (!state.running && chain.retryAt <= now) {
                break
            }
        }
    }
    val retryIn = if (chain.retryAt > now) chain.retryAt - now else -1L
    val elapsed = if (state.running && state.runStartedAt > 0) {
        (now - state.runStartedAt).coerceAtLeast(0L)
    } else {
        0L
    }
    // The boot chain runs in :chain, not in this process, so state.running is
    // false for it; the live marker is what tells the user what it is doing.
    val liveActive = !state.running && chain.liveActive()

    val tone = when {
        state.running || liveActive -> colors.primary
        !state.targetOk || chain.needsReboot() -> status.bad
        chain.noAllowlist() || chain.stalled() -> status.warn
        state.rootLive -> status.ok
        else -> colors.onSurface
    }
    val heroContainer = when {
        state.running || liveActive -> colors.primaryContainer
        !state.targetOk || chain.needsReboot() -> status.badContainer
        chain.noAllowlist() || chain.stalled() -> status.warnContainer
        state.rootLive -> status.okContainer
        else -> colors.surfaceContainerHigh
    }
    val title = when {
        !state.targetOk -> stringResource(R.string.home_big_unsupported)
        state.running || liveActive -> stringResource(R.string.home_big_running)
        chain.needsReboot() -> stringResource(R.string.chain_needs_reboot_title)
        chain.noAllowlist() -> stringResource(R.string.chain_no_allowlist_title)
        state.rootLive -> stringResource(R.string.home_big_live)
        chain.installed() || state.chainRan -> stringResource(R.string.home_big_installed)
        else -> stringResource(R.string.home_big_idle)
    }
    val subtitle = when {
        !state.targetOk -> state.targetDetail.ifEmpty {
            stringResource(R.string.target_unsupported)
        }
        state.running -> state.phase.ifEmpty { stringResource(R.string.action_running) }
        liveActive -> chain.live
        chain.needsReboot() -> stringResource(R.string.chain_needs_reboot_body)
        chain.noAllowlist() -> stringResource(R.string.chain_no_allowlist_body)
        state.rootLive -> stringResource(R.string.su_ok)
        chain.hasRun() -> stringResource(
            R.string.last_pass_value,
            chain.lastRc,
            (chain.lastMs / 1000L).coerceAtLeast(0L),
            shortAction(chain.lastAct),
        )
        !state.suProbed -> stringResource(R.string.root_checking)
        else -> stringResource(R.string.root_inactive)
    }
    val pillRes = when {
        !state.targetOk -> R.string.pill_unsupported
        state.running || liveActive -> R.string.pill_running
        chain.needsReboot() -> R.string.pill_reboot
        chain.noAllowlist() -> R.string.pill_no_allowlist
        state.rootLive -> R.string.pill_live
        chain.installed() || state.chainRan -> R.string.pill_installed
        else -> R.string.pill_idle
    }
    val runLabel = stringResource(
        when {
            state.running -> R.string.action_running
            state.rootLive -> R.string.action_reroot
            state.chainRan -> R.string.action_jailbreak_again
            else -> R.string.action_jailbreak
        },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroCard(
                title = title,
                subtitle = subtitle,
                tone = tone,
                container = heroContainer,
                pill = stringResource(pillRes),
                running = state.running || liveActive,
                phase = if (liveActive) chain.live else state.phase,
                elapsedMs = elapsed,
                runLabel = runLabel,
                runEnabled = !state.running && state.targetOk,
                deviceModel = state.deviceModel,
                onRun = onRun,
            )
        }

        item {
            SectionCard(
                icon = Icons.Rounded.Timeline,
                title = stringResource(R.string.section_chain),
                iconContainer = colors.tertiaryContainer,
                iconTint = colors.onTertiaryContainer,
            ) {
                ChainContent(
                    state = state,
                    status = status,
                    colors = colors,
                    retryIn = retryIn,
                    onReboot = { confirmReboot = true },
                    onOpenManager = onOpenManager,
                    onCopySu = onCopySu,
                )
            }
        }

        item {
            SectionCard(
                icon = Icons.Rounded.VerifiedUser,
                title = stringResource(R.string.section_root_side),
                iconContainer = colors.secondaryContainer,
                iconTint = colors.onSecondaryContainer,
            ) {
                RootSideContent(state, status, colors, onRepairRootSide)
            }
        }

        item {
            SectionCard(
                icon = Icons.Rounded.PhoneAndroid,
                title = stringResource(R.string.section_device),
                iconContainer = colors.primaryContainer,
                iconTint = colors.onPrimaryContainer,
            ) {
                FactRow(
                    stringResource(R.string.stat_kernel),
                    compactKernel(state.kernelVersion).ifEmpty { "—" },
                )
                FactRow(stringResource(R.string.stat_device), state.deviceModel.ifEmpty { "—" })
                FactRow(
                    stringResource(R.string.stat_su),
                    if (state.rootLive) stringResource(R.string.su_ok)
                    else state.suDetail.ifEmpty { "—" },
                )
                FactRow(
                    stringResource(R.string.stat_manager),
                    if (state.managerInstalled) {
                        listOf(state.managerName, state.managerVersion)
                            .filter { it.isNotEmpty() }
                            .joinToString(" ")
                            .ifEmpty { stringResource(R.string.root_live) }
                    } else {
                        stringResource(R.string.manager_absent)
                    },
                )
            }
        }

        item {
            SectionCard(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.section_options),
                iconContainer = colors.tertiaryContainer,
                iconTint = colors.onTertiaryContainer,
            ) {
                ToggleRow(
                    icon = Icons.Rounded.Autorenew,
                    title = stringResource(R.string.action_auto_root),
                    subtitle = stringResource(R.string.home_auto_note),
                    checked = state.autoEnabled,
                    onCheckedChange = onAutoEnabledChange,
                )
                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                ToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.kg_row),
                    subtitle = kgSubtitle(state),
                    checked = state.kgEnabled,
                    onCheckedChange = onKgEnabledChange,
                )
                HorizontalDivider(
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                ToggleRow(
                    icon = Icons.Rounded.Visibility,
                    title = stringResource(R.string.show_on_unlock_row),
                    subtitle = stringResource(R.string.show_on_unlock_note),
                    checked = state.showOnUnlock,
                    onCheckedChange = onShowOnUnlockChange,
                )
            }
        }
    }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text(stringResource(R.string.reboot_confirm_title)) },
            text = { Text(stringResource(R.string.reboot_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReboot = false
                        onReboot()
                    },
                ) { Text(stringResource(R.string.reboot_confirm_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReboot = false }) {
                    Text(stringResource(R.string.log_cancel))
                }
            },
        )
    }
}

@Composable
private fun HeroCard(
    title: String,
    subtitle: String,
    tone: Color,
    container: Color,
    pill: String,
    running: Boolean,
    phase: String,
    elapsedMs: Long,
    runLabel: String,
    runEnabled: Boolean,
    deviceModel: String,
    onRun: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animatedTone by animateColorAsState(tone, label = "heroTone")
    Surface(
        color = container,
        contentColor = colors.onSurface,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(pill, tone, colors.surface)
                Spacer(Modifier.weight(1f))
                Text(
                    text = ("DFROOT" + if (deviceModel.isNotEmpty()) " · $deviceModel" else "")
                        .uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = if (title.length > 16) {
                    MaterialTheme.typography.headlineLarge
                } else {
                    MaterialTheme.typography.displaySmall
                },
                color = animatedTone,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            AnimatedVisibility(visible = running) {
                Column(Modifier.padding(top = 14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = phase.ifEmpty { stringResource(R.string.action_running) },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (elapsedMs > 0) {
                            Text(
                                text = "${elapsedMs / 1000L}s",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRun,
                enabled = runEnabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Box(
                    modifier = Modifier.size(28.dp).background(colors.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(runLabel, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ChainContent(
    state: DfrootState,
    status: StatusColors,
    colors: androidx.compose.material3.ColorScheme,
    retryIn: Long,
    onReboot: () -> Unit,
    onOpenManager: () -> Unit,
    onCopySu: () -> Unit,
) {
    val chain = state.chain
    val pill = when {
        chain.needsReboot() -> stringResource(R.string.pill_reboot) to status.bad
        chain.noAllowlist() -> stringResource(R.string.pill_no_allowlist) to status.warn
        state.rootLive -> stringResource(R.string.pill_live) to status.ok
        chain.installed() || state.chainRan -> stringResource(R.string.pill_installed) to colors.onSurfaceVariant
        else -> stringResource(R.string.pill_idle) to colors.onSurfaceVariant
    }
    StatusPill(pill.first, pill.second, colors.surfaceContainerHigh)
    Spacer(Modifier.height(10.dp))
    when {
        chain.needsReboot() -> {
            Text(
                text = stringResource(R.string.chain_needs_reboot_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onReboot) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_reboot))
            }
        }
        chain.noAllowlist() -> {
            Text(
                text = stringResource(R.string.chain_no_allowlist_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            ActionRow {
                Button(onClick = onOpenManager) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_open_manager))
                }
                OutlinedButton(onClick = onCopySu) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_copy_su))
                }
            }
        }
        else -> {
            if (retryIn > 0) {
                InfoRow(
                    icon = Icons.Rounded.Schedule,
                    text = stringResource(R.string.chain_retry_in, formatRetry(retryIn)),
                )
            } else if (chain.fails == 0 && !chain.hasRun()) {
                Caption(stringResource(R.string.chain_waiting))
            }
            if (chain.fails > 0) {
                Caption(stringResource(R.string.chain_fails, chain.fails), color = status.warn)
            }
            if (chain.stalled()) {
                Caption(stringResource(R.string.chain_backed_off), color = status.warn)
            }
        }
    }
    if (chain.hasRun()) {
        HorizontalDivider(
            color = colors.outlineVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        FactRow(
            label = stringResource(R.string.last_pass_title),
            value = stringResource(
                R.string.last_pass_value,
                chain.lastRc,
                (chain.lastMs / 1000L).coerceAtLeast(0L),
                shortAction(chain.lastAct),
            ),
        )
    } else if (state.lastPass.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Caption(
            stringResource(R.string.home_last_auto_root, previousPassDetail(state.lastPass)),
        )
    }
}

@Composable
private fun RootSideContent(
    state: DfrootState,
    status: StatusColors,
    colors: androidx.compose.material3.ColorScheme,
    onRepairRootSide: () -> Unit,
) {
    val side = state.rootSide
    if (!side.any()) {
        Text(
            text = stringResource(R.string.root_side_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        return
    }
    val known = side.published
    if (!known) {
        Caption(stringResource(R.string.root_side_unpublished))
        if (state.rootLive) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onRepairRootSide) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.root_side_repair))
            }
        }
        Spacer(Modifier.height(10.dp))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusTile(
            icon = Icons.Rounded.Favorite,
            label = stringResource(R.string.root_side_heartbeat),
            value = when {
                !known -> stringResource(R.string.state_unknown)
                side.heartbeatFresh -> stringResource(R.string.state_fresh, side.heartbeatAgeSec)
                else -> stringResource(R.string.state_stale)
            },
            ok = if (known) side.heartbeatFresh else null,
            modifier = Modifier.weight(1f),
        )
        StatusTile(
            icon = Icons.Rounded.Person,
            label = stringResource(R.string.root_side_supervisor),
            value = if (!known) stringResource(R.string.state_unknown)
            else if (side.supervisorAlive) stringResource(R.string.state_running)
            else stringResource(R.string.state_absent),
            ok = if (known) side.supervisorAlive else null,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusTile(
            icon = Icons.Rounded.Visibility,
            label = stringResource(R.string.root_side_watchdog),
            value = if (!known) stringResource(R.string.state_unknown)
            else if (side.watchdogAlive) stringResource(R.string.state_running)
            else stringResource(R.string.state_absent),
            ok = if (known) side.watchdogAlive else null,
            modifier = Modifier.weight(1f),
        )
        StatusTile(
            icon = Icons.Rounded.Memory,
            label = stringResource(R.string.root_side_module),
            value = if (!known) stringResource(R.string.state_unknown)
            else if (side.moduleLoaded) stringResource(R.string.state_loaded)
            else stringResource(R.string.state_absent),
            ok = if (known) side.moduleLoaded else null,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusTile(
            icon = Icons.Rounded.Lock,
            label = stringResource(R.string.root_side_mutex),
            value = stringResource(
                if (side.mutexHeld) R.string.state_held else R.string.state_absent,
            ),
            ok = !side.mutexHeld || side.supervisorAlive,
            modifier = Modifier.weight(1f),
        )
        StatusTile(
            icon = Icons.Rounded.Description,
            label = stringResource(R.string.root_side_scripts),
            value = when {
                !known -> stringResource(R.string.state_unknown)
                side.scriptsInstalled -> stringResource(R.string.state_installed)
                else -> stringResource(R.string.state_missing)
            },
            ok = if (known) side.scriptsInstalled else null,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatusTile(
    icon: ImageVector,
    label: String,
    value: String,
    ok: Boolean?,
    modifier: Modifier = Modifier,
) {
    val status = LocalStatusColors.current
    val colors = MaterialTheme.colorScheme
    val container = when (ok) {
        true -> status.okContainer
        false -> status.badContainer
        null -> colors.surfaceContainerHigh
    }
    val content = when (ok) {
        true -> status.ok
        false -> status.bad
        null -> colors.onSurfaceVariant
    }
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.heightIn(min = 86.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = content)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    iconContainer: Color,
    iconTint: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).background(iconContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = iconTint,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun StatusPill(label: String, tone: Color, container: Color) {
    Surface(color = container, contentColor = tone, shape = CircleShape) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dot(tone, 7.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tone,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = color)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun FactRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.2f),
            )
        }
    }
}

@Composable
private fun Caption(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    monospace: Boolean = false,
) {
    val style = if (monospace) {
        MaterialTheme.typography.bodySmall.copy(
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
        )
    } else {
        MaterialTheme.typography.bodySmall
    }
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ActionRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(colors.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Dot(color: Color, size: Dp = 9.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(color, CircleShape),
    )
}

@Composable
private fun kgSubtitle(state: DfrootState): String {
    val last = state.kgLast
    return if (last.known) {
        val base = stringResource(R.string.kg_last, last.unlock, kgStateLabel(last.post))
        if (last.parked) "$base · ${stringResource(R.string.kg_parked)}" else base
    } else {
        kgStateLabel(state.kgState)
    }
}

@Composable
private fun kgStateLabel(state: Int): String = stringResource(
    when (state) {
        0 -> R.string.kg_state_prenormal
        1 -> R.string.kg_state_checking
        2 -> R.string.kg_state_active
        3 -> R.string.kg_state_locked
        4 -> R.string.kg_state_completed
        5 -> R.string.kg_state_error
        else -> R.string.kg_state_unknown
    },
)

private fun previousPassDetail(raw: String): String = when {
    raw.startsWith("chain: total ") ->
        raw.removePrefix("chain: total ").substringBefore(' ').replace("ms", " ms")
    raw.startsWith("chain: rooted") -> "rooted"
    raw.startsWith("chain: target refused") -> "target refused"
    raw.startsWith("chain: no kernel patch") -> "no kernel patch"
    else -> raw.removePrefix("chain: ").take(48)
}

private fun compactKernel(version: String): String {
    if (version.isEmpty()) return version
    val parts = version.split('-')
    return if (parts.size > 3) parts.take(3).joinToString("-") else version
}

private fun formatRetry(ms: Long): String {
    val seconds = (ms / 1000L).coerceAtLeast(0L)
    return if (seconds >= 60) "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}" else "${seconds}s"
}

private fun shortAction(action: String): String = when {
    action.isEmpty() -> "—"
    action.endsWith("LOCKED_BOOT_COMPLETED") -> "locked boot"
    action.endsWith("BOOT_COMPLETED") -> "boot"
    action.endsWith("USER_PRESENT") -> "unlock"
    action.endsWith("USER_UNLOCKED") -> "user unlocked"
    action.endsWith("MY_PACKAGE_REPLACED") -> "app update"
    action == "adb" -> "adb"
    action == "tick" -> "tick"
    action == "su-drop" -> "su drop"
    action == "alarm" -> "alarm"
    else -> action.substringAfterLast('.')
}
