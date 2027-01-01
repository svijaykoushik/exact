package io.github.svijaykoushik.exact.shell

import io.github.svijaykoushik.exact.design.LocalKeyInset
import io.github.svijaykoushik.exact.design.KeyInset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.CompositionLocalProvider
import android.content.ClipData
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.calccore.session.AngleMode
import io.github.svijaykoushik.exact.calccore.session.CalculatorState
import io.github.svijaykoushik.exact.calccore.session.Key
import io.github.svijaykoushik.exact.calccore.session.SessionMode
import io.github.svijaykoushik.exact.design.ActionChip
import io.github.svijaykoushik.exact.design.CalcDimens
import io.github.svijaykoushik.exact.design.CalcDisplay
import io.github.svijaykoushik.exact.design.CalcNavigationDrawer
import io.github.svijaykoushik.exact.design.label
import io.github.svijaykoushik.exact.design.CalcKey
import io.github.svijaykoushik.exact.design.HistoryPanel
import io.github.svijaykoushik.exact.design.KeyRole
import io.github.svijaykoushik.exact.design.MemoryPanel
import io.github.svijaykoushik.exact.design.StatusBadge
import io.github.svijaykoushik.exact.design.info
import io.github.svijaykoushik.exact.programmer.BitPanel
import io.github.svijaykoushik.exact.programmer.ProgrammerKeypad
import io.github.svijaykoushik.exact.programmer.RadixSelector
import io.github.svijaykoushik.exact.programmer.WordSizeSelector
import io.github.svijaykoushik.exact.scientific.ScientificKeypad
import io.github.svijaykoushik.exact.standard.StandardKeypad
import io.github.svijaykoushik.exact.units.ConverterScreen
import io.github.svijaykoushik.exact.units.ConverterViewModel
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import kotlinx.coroutines.launch
import io.github.svijaykoushik.exact.haptics.pulsing
import io.github.svijaykoushik.exact.haptics.Pulse
import io.github.svijaykoushik.exact.design.pulse
import io.github.svijaykoushik.exact.sounds.sound

private enum class Panel { None, History, Memory }

/** The calculator: navigation drawer and top bar, display, memory bar, keypad, and the history and memory panels. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalculatorScreen(
    vm: CalculatorViewModel,
    onOpenLicenses: () -> Unit,
    converter: ConverterViewModel? = null,
) {
    val state by vm.state.collectAsState()
    val appMode by vm.appMode.collectAsState()
    val keySounds by vm.keySounds.collectAsState()
    val configuration = LocalConfiguration.current
    LaunchedEffect(configuration) {
        vm.refreshLocale(Locale.getDefault(Locale.Category.FORMAT))
    }
    val converting = appMode == AppMode.Converter
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val clipboard = LocalClipboard.current
    var panelOrdinal by rememberSaveable { mutableIntStateOf(Panel.None.ordinal) }
    val programmer = !converting && state.mode == SessionMode.Programmer
    // the programmer calculator has no history, whatever panel was open in the mode before
    val panel = Panel.values()[panelOrdinal].let { if (programmer && it == Panel.History) Panel.None else it }
    val rejected = stringResource(R.string.message_paste_rejected)
    val copied = stringResource(R.string.message_copied)

    LaunchedEffect(vm) {
        vm.messages.collect { snackbar.showSnackbar(rejected) }
    }

    val copy: () -> Unit = {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("calculator", vm.copyValue())))
            snackbar.showSnackbar(copied)
        }
    }
    val paste: () -> Unit = {
        scope.launch {
            val text = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            if (text != null) vm.paste(text)
        }
    }

    CalcNavigationDrawer(appMode, vm::setAppMode, keySounds, vm::setKeySounds, onOpenLicenses, drawerState) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = maxWidth >= CalcDimens.WideWindowDp.dp
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    TopBar(appMode, onMenu = { scope.launch { drawerState.open() } })
                    val historyLabel = stringResource(R.string.history)
                    if (converting) {
                        val activeConverter = converter ?: viewModel(factory = ConverterViewModel.Factory())
                        LaunchedEffect(configuration, activeConverter) {
                            activeConverter.refreshLocale(Locale.getDefault(Locale.Category.FORMAT))
                        }
                        // no history and no memory: the converter fills the rest of the window
                        ConverterScreen(activeConverter, snackbar, modifier = Modifier.weight(1f, fill = false))
                    } else {
                        CalcDisplay(
                            primary = state.primaryText,
                            expression = state.expressionText,
                            onCopy = copy,
                            onPaste = paste,
                            // the display takes the height the keypad leaves, so the keys sit at the bottom with no gap
                            // in programmer mode the controls are tall: the display keeps a fixed height and the controls scroll in the rest
                            modifier = if (programmer) Modifier.heightIn(min = 96.dp) else Modifier.weight(1f).heightIn(min = 128.dp),
                            primarySize = when (state.mode) {
                                SessionMode.Standard -> 72.sp
                                SessionMode.Scientific -> 52.sp
                                SessionMode.Programmer -> 40.sp
                            },
                            corner = if (wide || programmer) null else ({
                                IconButton(onClick = pulsing { panelOrdinal = Panel.History.ordinal }, modifier = Modifier.testTag("history-button").semantics { contentDescription = historyLabel }) {
                                    Icon(painterResource(R.drawable.ic_history), contentDescription = null)
                                }
                            }),
                        )
                        if (state.mode == SessionMode.Standard) {
                            StandardActionBar(state, vm, showList = !wide, onList = { panelOrdinal = Panel.Memory.ordinal })
                        } else {
                            if (state.mode == SessionMode.Scientific) {
                                ScientificAngleBar(state, vm)
                            }
                            MemoryBar(state, vm, showList = !wide, onList = { panelOrdinal = Panel.Memory.ordinal })
                        }
                        Column(modifier = Modifier.then(if (programmer) Modifier.weight(1f, fill = false) else Modifier).scrollWhenOverflowing().padding(horizontal = CalcDimens.ScreenPadding, vertical = 8.dp)) {
                            when (state.mode) {
                                SessionMode.Standard -> StandardKeypad(state, vm)
                                SessionMode.Scientific -> ScientificKeypad(state, vm)
                                SessionMode.Programmer -> {
                                    RadixSelector(state, vm)
                                    WordSizeSelector(state, vm, Modifier.padding(vertical = 4.dp))
                                    BitPanel(state, vm, Modifier.padding(vertical = 4.dp))
                                    ProgrammerKeypad(state, vm)
                                }
                            }
                        }
                    }
                    SnackbarHost(snackbar)
                }
                if (wide && !converting) {
                    SidePanel(state, vm, showHistory = !programmer, modifier = Modifier.width(CalcDimens.PanelWidth).fillMaxSize())
                }
            }
            if (!wide && !converting && panel != Panel.None) {
                ModalBottomSheet(onDismissRequest = { panelOrdinal = Panel.None.ordinal }) {
                    if (panel == Panel.History) {
                        HistoryPanel(state.history, onSelect = { vm.selectHistory(it); panelOrdinal = Panel.None.ordinal }, onDelete = vm::deleteHistory, onClear = vm::clearHistory)
                    } else {
                        MemoryPanel(state.memory, onLoad = { vm.memoryLoad(it); panelOrdinal = Panel.None.ordinal }, onAdd = vm::memoryAdd, onSubtract = vm::memorySubtract, onClear = vm::memoryClear, onClearAll = vm::memoryClearAll)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(mode: AppMode, onMenu: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val open = stringResource(R.string.menu_open_navigation)
        IconButton(onClick = onMenu, modifier = Modifier.testTag("menu").semantics { contentDescription = open }) {
            Icon(painterResource(R.drawable.ic_menu), contentDescription = null)
        }
        Text(mode.label(), style = MaterialTheme.typography.titleLarge, color = EvenTheme.colors.ink, modifier = Modifier.testTag("mode-title"))
        if (mode == AppMode.Programmer) {
            StatusBadge(stringResource(R.string.badge_beta), highlighted = true, modifier = Modifier.testTag("top-bar-beta"))
        }
    }
}

@Composable
private fun StandardActionBar(state: CalculatorState, vm: CalculatorViewModel, showList: Boolean, onList: () -> Unit) {
    val empty = state.memory.isEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = CalcDimens.ScreenPadding, vertical = 2.dp)
            .testTag("standard-action-bar"),
        horizontalArrangement = Arrangement.spacedBy(CalcDimens.KeyGap),
    ) {
        for (key in listOf(Key.Reciprocal, Key.Square, Key.SquareRoot)) {
            val info = key.info()
            ActionChip(
                description = stringResource(info.description),
                role = info.role,
                onClick = { vm.press(key) },
                label = info.label ?: "",
                testTag = "key-${key.name}",
            )
        }
        ActionChip(stringResource(R.string.mc_description), KeyRole.Memory, { vm.memoryClearAll() }, stringResource(R.string.mc), enabled = !empty, testTag = "mc", pulse = Pulse.Destructive)
        ActionChip(stringResource(R.string.mr_description), KeyRole.Memory, { vm.memoryLoad(0) }, stringResource(R.string.mr), enabled = !empty, testTag = "mr")
        ActionChip(stringResource(R.string.m_plus_description), KeyRole.Memory, { vm.memoryAdd(0) }, stringResource(R.string.m_plus), testTag = "mplus")
        ActionChip(stringResource(R.string.m_minus_description), KeyRole.Memory, { vm.memorySubtract(0) }, stringResource(R.string.m_minus), testTag = "mminus")
        ActionChip(stringResource(R.string.ms_description), KeyRole.Memory, { vm.memorize() }, stringResource(R.string.ms), testTag = "ms")
        if (showList) ActionChip(stringResource(R.string.memory_list_description), KeyRole.Memory, onList, "M", testTag = "memory-list")
    }
}

@Composable
private fun ScientificAngleBar(state: CalculatorState, vm: CalculatorViewModel) {
    val angle = when (state.angleMode) {
        AngleMode.Degrees -> "DEG"
        AngleMode.Radians -> "RAD"
        AngleMode.Grads -> "GRAD"
    }
    val next = when (state.angleMode) {
        AngleMode.Degrees -> Key.Radians
        AngleMode.Radians -> Key.Grads
        AngleMode.Grads -> Key.Degrees
    }
    val feInfo = Key.FToE.info()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CalcDimens.ScreenPadding)
            .testTag("scientific-angle-bar"),
        horizontalArrangement = Arrangement.spacedBy(CalcDimens.KeyGap),
    ) {
        ActionChip(
            description = stringResource(R.string.angle_description, angle),
            role = KeyRole.Toggle,
            onClick = { vm.press(next) },
            label = angle,
            testTag = "angle",
        )
        ActionChip(
            description = stringResource(feInfo.description),
            role = KeyRole.Toggle,
            onClick = { vm.press(Key.FToE) },
            label = feInfo.label ?: "F-E",
            selected = state.isExponentialFormat,
            testTag = "key-FToE",
        )
    }
}

@Composable
private fun MemoryBar(state: CalculatorState, vm: CalculatorViewModel, showList: Boolean, onList: () -> Unit) {
    val empty = state.memory.isEmpty()
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = CalcDimens.ScreenPadding)) {
        KeyRow {
            val m = Modifier.weight(1f)
            CalcKey(stringResource(R.string.mc_description), KeyRole.Memory, { vm.memoryClearAll() }, m, label = stringResource(R.string.mc), enabled = !empty, testTag = "mc", pulse = Pulse.Destructive)
            CalcKey(stringResource(R.string.mr_description), KeyRole.Memory, { vm.memoryLoad(0) }, m, label = stringResource(R.string.mr), enabled = !empty, testTag = "mr")
            CalcKey(stringResource(R.string.m_plus_description), KeyRole.Memory, { vm.memoryAdd(0) }, m, label = stringResource(R.string.m_plus), testTag = "mplus")
            CalcKey(stringResource(R.string.m_minus_description), KeyRole.Memory, { vm.memorySubtract(0) }, m, label = stringResource(R.string.m_minus), testTag = "mminus")
            CalcKey(stringResource(R.string.ms_description), KeyRole.Memory, { vm.memorize() }, m, label = stringResource(R.string.ms), testTag = "ms")
            if (showList) CalcKey(stringResource(R.string.memory_list_description), KeyRole.Memory, onList, m, label = "M", testTag = "memory-list")
        }
    }
}

@Composable
private fun SidePanel(state: CalculatorState, vm: CalculatorViewModel, showHistory: Boolean, modifier: Modifier) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier = modifier) {
        TabRow(selectedTabIndex = if (showHistory) tab else 0) {
            if (showHistory) Tab(selected = tab == 0, onClick = pulsing { tab = 0 }, text = { Text(stringResource(R.string.history)) }, modifier = Modifier.testTag("tab-history"))
            Tab(selected = !showHistory || tab == 1, onClick = pulsing { tab = 1 }, text = { Text(stringResource(R.string.memory)) }, modifier = Modifier.testTag("tab-memory"))
        }
        if (showHistory && tab == 0) {
            HistoryPanel(state.history, onSelect = vm::selectHistory, onDelete = vm::deleteHistory, onClear = vm::clearHistory)
        } else {
            MemoryPanel(state.memory, onLoad = vm::memoryLoad, onAdd = vm::memoryAdd, onSubtract = vm::memorySubtract, onClear = vm::memoryClear, onClearAll = vm::memoryClearAll)
        }
    }
}

// ---- keys ----

/** A key of the session's vocabulary, with its label, description and role from the generated table. */
@Composable
internal fun RowScope.SessionKey(key: Key, vm: CalculatorViewModel, selected: Boolean = false, roleOverride: KeyRole? = null, enabled: Boolean = true) {
    val info = key.info()
    val decimalSeparator by vm.decimalSeparator.collectAsState()
    val label = when (key) {
        Key.Decimal -> decimalSeparator.toString()
        else -> info.label
    }
    val pulse = if (key == Key.Backspace) Pulse.Tap else (roleOverride ?: info.role).pulse()
    CalcKey(
        description = stringResource(info.description),
        role = roleOverride ?: info.role,
        onClick = { vm.press(key) },
        modifier = Modifier.weight(1f),
        label = label,
        icon = if (key == Key.Backspace) ({ Icon(painterResource(R.drawable.ic_backspace), contentDescription = null) }) else null,
        selected = selected,
        enabled = enabled,
        testTag = "key-${key.name}",
        pulse = pulse,
        sound = key.sound(pulse),
    )
}

/**
 * One row of a keypad grid. Its keys share the gaps between them ([LocalKeyInset]), so the row is wider than its
 * container by half a gap on each side and the keys are drawn flush with the container.
 */
@Composable
internal fun KeyRow(verticalInset: Dp = CalcDimens.KeyGap / 2, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val inset = KeyInset(horizontal = CalcDimens.KeyGap / 2, vertical = verticalInset)
    CompositionLocalProvider(LocalKeyInset provides inset) {
        Row(modifier = Modifier.bleed(inset.horizontal).fillMaxWidth(), content = content)
    }
}

/**
 * Scrolls vertically only when the content does not fit. A scroll container that has nothing to scroll still takes a
 * press that drifts past the touch slop, and the key under it is then not pressed.
 */
@Composable
internal fun Modifier.scrollWhenOverflowing(): Modifier {
    val scroll = rememberScrollState()
    return verticalScroll(scroll, enabled = scroll.maxValue > 0)
}

/** Lays the content out [by] wider than the space given, on each side. */
private fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    // a menu measures its content with an unbounded width to find how wide it wants to be: that stays unbounded
    val maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extra * 2 else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra * 2, maxWidth = maxWidth))
    layout((placeable.width - extra * 2).coerceAtLeast(0), placeable.height) { placeable.place(-extra, 0) }
}

/** Shared 5x4 core keypad (smart CE/C, backspace, percent, operators, digits, equals) used by Standard and Scientific modes. */
@Composable
internal fun CoreKeypadGrid(state: CalculatorState, vm: CalculatorViewModel, modifier: Modifier = Modifier) {
    val pending = pendingOperator(state.expressionText)
    @Composable fun row(vararg keys: Key) = KeyRow { keys.forEach { SessionKey(it, vm, selected = it == pending) } }
    val clearKey = if (state.canClearEntry) Key.ClearEntry else Key.Clear
    Column(modifier) {
        row(clearKey, Key.Backspace, Key.Percent, Key.Divide)
        row(Key.Seven, Key.Eight, Key.Nine, Key.Multiply)
        row(Key.Four, Key.Five, Key.Six, Key.Subtract)
        row(Key.One, Key.Two, Key.Three, Key.Add)
        row(Key.Negate, Key.Zero, Key.Decimal, Key.Equals)
    }
}
