package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FractionTemplateCard
import com.example.ui.components.HistorySheet
import com.example.ui.components.MathKeyboard
import com.example.ui.screens.AlgebraDisplayPane
import com.example.ui.screens.CalculatorDisplayPane
import com.example.ui.screens.SetVisualizerDisplayPane
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.NearBlack
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiaziNohomApp(
    viewModel: MainViewModel,
) {
    val activeModule by viewModel.activeModule.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val algebraState by viewModel.algebraState.collectAsStateWithLifecycle()
    val setsState by viewModel.setsState.collectAsStateWithLifecycle()
    val fractionBuilder by viewModel.fractionBuilder.collectAsStateWithLifecycle()
    val isHistoryOpen by viewModel.isHistoryOpen.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val historyEntries by viewModel.allHistory.collectAsStateWithLifecycle()

    var isKeyboardVisible by rememberSaveable { mutableStateOf(true) }

    BackHandler(enabled = isHistoryOpen || fractionBuilder.isOpen) {
        when {
            isHistoryOpen -> viewModel.closeHistory()
            fractionBuilder.isOpen -> viewModel.closeFractionBuilder()
        }
    }

    val moduleTitle = when (activeModule) {
        AppModule.CALCULATOR -> stringResource(R.string.calc_title)
        AppModule.ALGEBRA -> stringResource(R.string.algebra_title)
        AppModule.SETS -> stringResource(R.string.sets_title)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack),
    ) {
        val isWideScreen = maxWidth >= 760.dp
        val isCompactHeight = maxHeight < 580.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                NavigationRail(
                    containerColor = NearBlack,
                    contentColor = PureWhite,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    AppModule.entries.forEach { mod ->
                        val selected = activeModule == mod
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectModule(mod) },
                            icon = {
                                Icon(
                                    imageVector = moduleIcon(mod, selected),
                                    contentDescription = mod.title,
                                )
                            },
                            label = { Text(mod.title, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = PureWhite,
                                selectedTextColor = PureWhite,
                                indicatorColor = CrimsonRed,
                                unselectedIconColor = NeutralGray,
                                unselectedTextColor = NeutralGray,
                            ),
                            modifier = Modifier.testTag("nav_${mod.name}"),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { viewModel.openHistory(activeModule.historyModule) },
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .testTag("open_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.action_history),
                            tint = PureWhite,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = moduleTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = PureBlack,
                            titleContentColor = PureWhite,
                        ),
                    )
                    HorizontalDivider(color = DarkBorder)

                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                            ActiveModuleDisplayPane(
                                activeModule = activeModule,
                                viewModel = viewModel,
                                calcState = calcState,
                                algebraState = algebraState,
                                setsState = setsState,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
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
                                activeModule = activeModule,
                                compact = false,
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = PureBlack,
                contentWindowInsets = WindowInsets.systemBars,
                topBar = {
                    Surface(color = PureBlack) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .height(48.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = { isKeyboardVisible = !isKeyboardVisible },
                                    modifier = Modifier.testTag("toggle_keyboard_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isKeyboardVisible) {
                                            Icons.Default.KeyboardHide
                                        } else {
                                            Icons.Default.Keyboard
                                        },
                                        contentDescription = if (isKeyboardVisible) "پنهان کردن صفحه‌کلید" else "نمایش صفحه‌کلید",
                                        tint = NeutralGray,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Text(
                                    text = moduleTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                                IconButton(
                                    onClick = { viewModel.openHistory(activeModule.historyModule) },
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
                            HorizontalDivider(color = DarkBorder)
                        }
                    }
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(color = DarkBorder)
                        NavigationBar(
                            containerColor = NearBlack,
                            contentColor = PureWhite,
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.testTag("bottom_nav_bar"),
                        ) {
                            AppModule.entries.forEach { mod ->
                                val selected = activeModule == mod
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        viewModel.selectModule(mod)
                                        isKeyboardVisible = true
                                    },
                                    alwaysShowLabel = true,
                                    icon = {
                                        Icon(
                                            imageVector = moduleIcon(mod, selected),
                                            contentDescription = mod.title,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = mod.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = CrimsonRed,
                                        indicatorColor = CrimsonRedSoft,
                                        unselectedIconColor = NeutralGray,
                                        unselectedTextColor = NeutralGray,
                                    ),
                                    modifier = Modifier.testTag("nav_${mod.name}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ActiveModuleDisplayPane(
                            activeModule = activeModule,
                            viewModel = viewModel,
                            calcState = calcState,
                            algebraState = algebraState,
                            setsState = setsState,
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
                            activeModule = activeModule,
                            compact = isCompactHeight,
                            viewModel = viewModel,
                        )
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
private fun ActiveModuleDisplayPane(
    activeModule: AppModule,
    viewModel: MainViewModel,
    calcState: CalculatorUiState,
    algebraState: AlgebraUiState,
    setsState: SetVisualizerUiState,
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
    }
}

@Composable
private fun ActiveMathKeyboard(
    activeModule: AppModule,
    compact: Boolean,
    viewModel: MainViewModel,
) {
    MathKeyboard(
        module = activeModule,
        compact = compact,
        onInsert = viewModel::onKeyInsert,
        onWrapAbs = viewModel::onWrapAbs,
        onOpenFractionBuilder = viewModel::openFractionBuilder,
        onBackspace = viewModel::onBackspace,
        onClear = viewModel::onClearActive,
        onMoveCursor = viewModel::onMoveCursor,
        onPrimaryAction = {
            when (activeModule) {
                AppModule.CALCULATOR -> viewModel.evaluateCalculator()
                AppModule.ALGEBRA -> viewModel.solveAlgebra()
                AppModule.SETS -> viewModel.visualizeSet()
            }
        },
    )
}

private fun moduleIcon(module: AppModule, selected: Boolean) = when (module) {
    AppModule.CALCULATOR -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
    AppModule.ALGEBRA -> if (selected) Icons.Filled.Functions else Icons.Outlined.Functions
    AppModule.SETS -> if (selected) Icons.Filled.Timeline else Icons.Outlined.Timeline
}
