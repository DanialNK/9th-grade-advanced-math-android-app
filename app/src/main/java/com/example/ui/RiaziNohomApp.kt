package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FractionTemplateCard
import com.example.ui.components.HistorySheet
import com.example.ui.components.MathKeyboard
import com.example.ui.screens.AlgebraDisplayPane
import com.example.ui.screens.CalculatorDisplayPane
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RationalizeDisplayPane
import com.example.ui.screens.RepeatingDecimalDisplayPane
import com.example.ui.screens.SetVisualizerDisplayPane
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedBorder
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@Composable
fun RiaziNohomApp(
    viewModel: MainViewModel,
) {
    val activeModule by viewModel.activeModule.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val algebraState by viewModel.algebraState.collectAsStateWithLifecycle()
    val setsState by viewModel.setsState.collectAsStateWithLifecycle()
    val repeatingState by viewModel.repeatingState.collectAsStateWithLifecycle()
    val rationalizeState by viewModel.rationalizeState.collectAsStateWithLifecycle()
    val fractionBuilder by viewModel.fractionBuilder.collectAsStateWithLifecycle()
    val isHistoryOpen by viewModel.isHistoryOpen.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historyEntries by viewModel.allHistory.collectAsStateWithLifecycle()

    var isKeyboardVisible by rememberSaveable { mutableStateOf(true) }

    BackHandler(enabled = isHistoryOpen || fractionBuilder.isOpen || activeModule != null) {
        when {
            isHistoryOpen -> viewModel.closeHistory()
            fractionBuilder.isOpen -> viewModel.closeFractionBuilder()
            activeModule != null -> viewModel.returnToDashboard()
        }
    }

    val currentModule = activeModule
    if (currentModule == null) {
        DashboardScreen(
            onOpenModule = { module ->
                isKeyboardVisible = true
                viewModel.selectModule(module)
            },
            onOpenHistory = { viewModel.openHistory(null) },
        )
    } else {
        val moduleTitle = when (currentModule) {
            AppModule.CALCULATOR -> stringResource(R.string.calc_title)
            AppModule.ALGEBRA -> stringResource(R.string.algebra_title)
            AppModule.SETS -> stringResource(R.string.sets_title)
            AppModule.REPEATING_DECIMAL -> stringResource(R.string.repeating_title)
            AppModule.RATIONALIZE -> stringResource(R.string.rationalize_title)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack),
        ) {
            val isWideScreen = maxWidth >= 760.dp
            val isCompactHeight = maxHeight < 580.dp

            if (isWideScreen) {
                Scaffold(
                    containerColor = PureBlack,
                    contentWindowInsets = WindowInsets.systemBars,
                    topBar = {
                        ModuleTopBar(
                            title = moduleTitle,
                            isWideScreen = true,
                            isKeyboardVisible = isKeyboardVisible,
                            onBackToDashboard = viewModel::returnToDashboard,
                            onToggleKeyboard = { isKeyboardVisible = !isKeyboardVisible },
                            onOpenHistory = { viewModel.openHistory(currentModule.historyModule) },
                        )
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                        ) {
                            ActiveModuleDisplayPane(
                                activeModule = currentModule,
                                viewModel = viewModel,
                                calcState = calcState,
                                algebraState = algebraState,
                                setsState = setsState,
                                repeatingState = repeatingState,
                                rationalizeState = rationalizeState,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            FractionTemplateCard(
                                state = fractionBuilder,
                                onSelectSlot = viewModel::setFractionSlot,
                                onNumeratorChange = viewModel::updateFractionNumerator,
                                onDenominatorChange = viewModel::updateFractionDenominator,
                                onInsert = viewModel::commitFractionBuilder,
                                onCancel = viewModel::closeFractionBuilder,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            ActiveMathKeyboard(
                                activeModule = currentModule,
                                repeatingQuickMode = repeatingState.isQuickMode,
                                compact = false,
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = PureBlack,
                    contentWindowInsets = WindowInsets.systemBars,
                    topBar = {
                        ModuleTopBar(
                            title = moduleTitle,
                            isWideScreen = false,
                            isKeyboardVisible = isKeyboardVisible,
                            onBackToDashboard = viewModel::returnToDashboard,
                            onToggleKeyboard = { isKeyboardVisible = !isKeyboardVisible },
                            onOpenHistory = { viewModel.openHistory(currentModule.historyModule) },
                        )
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            ActiveModuleDisplayPane(
                                activeModule = currentModule,
                                viewModel = viewModel,
                                calcState = calcState,
                                algebraState = algebraState,
                                setsState = setsState,
                                repeatingState = repeatingState,
                                rationalizeState = rationalizeState,
                            )
                            FractionTemplateCard(
                                state = fractionBuilder,
                                onSelectSlot = viewModel::setFractionSlot,
                                onNumeratorChange = viewModel::updateFractionNumerator,
                                onDenominatorChange = viewModel::updateFractionDenominator,
                                onInsert = viewModel::commitFractionBuilder,
                                onCancel = viewModel::closeFractionBuilder,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        AnimatedVisibility(visible = isKeyboardVisible) {
                            ActiveMathKeyboard(
                                activeModule = currentModule,
                                repeatingQuickMode = repeatingState.isQuickMode,
                                compact = isCompactHeight,
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            }
        }
    }

    if (isHistoryOpen) {
        HistorySheet(
            entries = historyEntries,
            selectedFilter = historyFilter,
            onSelectFilter = viewModel::setHistoryFilter,
            onReuseEntry = viewModel::reuseHistoryEntry,
            onDeleteEntry = viewModel::deleteHistoryEntry,
            onClearAll = { viewModel.clearHistory(historyFilter) },
            onDismiss = viewModel::closeHistory,
        )
    }
}

@Composable
private fun ModuleTopBar(
    title: String,
    isWideScreen: Boolean,
    isKeyboardVisible: Boolean,
    onBackToDashboard: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Surface(color = PureBlack) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onBackToDashboard,
                    shape = RoundedCornerShape(10.dp),
                    color = CrimsonRedSoft,
                    border = BorderStroke(1.dp, CrimsonRedBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("back_to_dashboard_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_to_dashboard),
                            tint = CrimsonRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_back_to_dashboard),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .testTag("module_top_bar_title"),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isWideScreen) {
                        IconButton(
                            onClick = onToggleKeyboard,
                            modifier = Modifier.testTag("toggle_keyboard_button"),
                        ) {
                            Icon(
                                imageVector = if (isKeyboardVisible) {
                                    Icons.Default.KeyboardHide
                                } else {
                                    Icons.Default.Keyboard
                                },
                                contentDescription = if (isKeyboardVisible) {
                                    "پنهان کردن صفحه‌کلید"
                                } else {
                                    "نمایش صفحه‌کلید"
                                },
                                tint = NeutralGray,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("open_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.action_history),
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = DarkBorder)
        }
    }
}

@Composable
private fun ActiveModuleDisplayPane(
    activeModule: AppModule,
    viewModel: MainViewModel,
    calcState: CalculatorUiState,
    algebraState: AlgebraUiState,
    setsState: SetVisualizerUiState,
    repeatingState: RepeatingDecimalUiState,
    rationalizeState: RationalizeUiState,
) {
    when (activeModule) {
        AppModule.CALCULATOR -> CalculatorDisplayPane(
            state = calcState,
            onInputChange = viewModel::updateCalcInput,
            onModeChange = viewModel::setCalcDisplayMode,
        )
        AppModule.ALGEBRA -> AlgebraDisplayPane(
            state = algebraState,
            onInputChange = viewModel::updateAlgebraInput,
            onModeChange = viewModel::setAlgebraMode,
            onToggleShowSteps = viewModel::setShowAlgebraSteps,
        )
        AppModule.SETS -> SetVisualizerDisplayPane(
            state = setsState,
            onInputChange = viewModel::updateSetsInput,
            onSelectDomainTemplate = viewModel::insertSetTemplateForDomain,
        )
        AppModule.REPEATING_DECIMAL -> RepeatingDecimalDisplayPane(
            state = repeatingState,
            onToggleSign = viewModel::toggleRepeatingNegative,
            onSelectSlot = viewModel::setRepeatingSlot,
            onIntChange = viewModel::updateRepeatingInteger,
            onNonRepChange = viewModel::updateRepeatingNonRep,
            onRepChange = viewModel::updateRepeatingRep,
            onQuickModeChange = viewModel::setRepeatingQuickMode,
            onQuickNotationChange = viewModel::updateRepeatingQuickNotation,
            onLoadExample = viewModel::loadRepeatingExample,
            onToggleShowSteps = viewModel::setShowRepeatingSteps,
        )
        AppModule.RATIONALIZE -> RationalizeDisplayPane(
            state = rationalizeState,
            onSelectSlot = viewModel::setRationalizeSlot,
            onNumeratorChange = viewModel::updateRationalizeNumerator,
            onDenominatorChange = viewModel::updateRationalizeDenominator,
            onLoadExample = viewModel::loadRationalizeExample,
            onToggleShowSteps = viewModel::setShowRationalizeSteps,
        )
    }
}

@Composable
private fun ActiveMathKeyboard(
    activeModule: AppModule,
    repeatingQuickMode: Boolean,
    compact: Boolean,
    viewModel: MainViewModel,
) {
    MathKeyboard(
        module = activeModule,
        compact = compact,
        repeatingQuickMode = repeatingQuickMode,
        onInsert = viewModel::onKeyInsert,
        onWrapAbs = viewModel::onWrapAbs,
        onOpenFractionBuilder = viewModel::openFractionBuilder,
        onBackspace = viewModel::onBackspace,
        onClear = viewModel::onClearActive,
        onMoveCursor = viewModel::onMoveCursor,
        onSwitchSlot = {
            when (activeModule) {
                AppModule.REPEATING_DECIMAL -> viewModel.cycleRepeatingSlot()
                AppModule.RATIONALIZE -> viewModel.toggleRationalizeSlot()
                else -> {}
            }
        },
        onPrimaryAction = {
            when (activeModule) {
                AppModule.CALCULATOR -> viewModel.evaluateCalculator()
                AppModule.ALGEBRA -> viewModel.solveAlgebra()
                AppModule.SETS -> viewModel.visualizeSet()
                AppModule.REPEATING_DECIMAL -> viewModel.convertRepeatingDecimal()
                AppModule.RATIONALIZE -> viewModel.rationalizeDenominator()
            }
        },
    )
}
