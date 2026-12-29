package com.rupeeledger.app.kharcha.ui

import com.rupeeledger.app.kharcha.ui.components.SmsDisclosureDialog
import com.rupeeledger.app.kharcha.ui.login.LoginScreen
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rupeeledger.app.BuildConfig
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.ui.add.AddExpenseScreen
import com.rupeeledger.app.kharcha.ui.budgets.BudgetsScreen
import com.rupeeledger.app.kharcha.ui.components.SmsReviewSheet
import com.rupeeledger.app.kharcha.ui.home.HomeScreen
import com.rupeeledger.app.kharcha.ui.profile.ProfileScreen
import com.rupeeledger.app.kharcha.ui.stats.StatsScreen
import com.rupeeledger.app.kharcha.ui.transactions.TransactionsScreen
import com.rupeeledger.app.kharcha.ui.welcome.WelcomeScreen
import com.rupeeledger.app.ui.theme.KharchaColors
import com.rupeeledger.app.ui.theme.KharchaTheme
import kotlinx.coroutines.launch

enum class KharchaTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    ACTIVITY("Activity", Icons.Rounded.FormatListBulleted),
    STATS("Stats", Icons.Rounded.PieChartOutline),
    BUDGETS("Budgets", Icons.Rounded.TrackChanges)
}

@Composable
fun KharchaAppHost(viewModel: KharchaMainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val smsReviewItems by viewModel.smsReview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(KharchaTab.HOME) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showAddModal by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<KharchaTransaction?>(null) }
    var autoSmsRequested by remember { mutableStateOf(false) }
    // Play policy: explain SMS use in the app before Android's permission prompt.
    var showSmsDisclosure by remember { mutableStateOf(false) }

    val smsPermissions = remember {
        buildList {
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.READ_SMS] == true) {
            viewModel.syncSmsInbox(silentIfEmpty = false)
        } else {
            viewModel.onSmsPermissionDenied()
        }
    }

    val triggerSmsAction: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.syncSmsInbox(silentIfEmpty = false)
        } else {
            showSmsDisclosure = true
        }
    }

    if (showSmsDisclosure) {
        SmsDisclosureDialog(
            onAllow = {
                showSmsDisclosure = false
                smsPermissionLauncher.launch(smsPermissions)
            },
            onNotNow = {
                showSmsDisclosure = false
                viewModel.dismissSmsPrompt()
            }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Drive the ViewModel's foreground flag so live-SMS toasts that arrive while the app is away
    // are replayed when it returns, instead of being shown to a hidden (stopped) composition.
    // addObserver immediately brings this observer to the lifecycle's current state, so ON_START
    // fires right after (re)composition and inForeground is set correctly without a first-launch gap.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onEnterForeground()
                Lifecycle.Event.ON_STOP -> viewModel.onLeaveForeground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // "Past login": either signed in with Google, or chose "Skip for now" (local-only use).
    val signedIn = state.settings.googleEmail.isNotBlank()
    val skipped = state.settings.skippedSignIn
    val proceeded = signedIn || skipped
    val wantSignIn by viewModel.wantSignIn.collectAsStateWithLifecycle()

    // In smsSync build: auto-request SMS permission & auto-read inbox on first entry to Home
    LaunchedEffect(state.isReady, state.settings.hasOnboarded, proceeded) {
        if (BuildConfig.ENABLE_SMS_SYNC && state.isReady && proceeded && state.settings.hasOnboarded && !autoSmsRequested) {
            autoSmsRequested = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.syncSmsInbox(silentIfEmpty = true)
            } else if (!state.settings.smsPromptDismissed) {
                showSmsDisclosure = true
            }
        }
    }

    // Play Store build: the reminder is on by default, but on Android 13+ a notification needs
    // POST_NOTIFICATIONS, which nothing else asks for there. Ask once after onboarding.
    // (The SMS build asks for it together with the SMS permissions above.)
    var notifAsked by rememberSaveable { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(state.isReady, state.settings.hasOnboarded, state.settings.dailyReminder) {
        if (!BuildConfig.ENABLE_SMS_SYNC && !notifAsked && state.isReady &&
            state.settings.hasOnboarded && state.settings.dailyReminder &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifAsked = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Arm (or cancel) the daily-reminder alarm to match the saved setting on every launch.
    LaunchedEffect(state.isReady, state.settings.dailyReminder, state.settings.reminderTime) {
        if (state.isReady) viewModel.syncDailyReminder(context, state.settings)
    }

    // Login shows until the user signs in or skips; a skipped user can re-open it from Profile (wantSignIn).
    val isLoginVisible = state.isReady && !signedIn && (!skipped || wantSignIn)
    val isWelcomeVisible = state.isReady && proceeded && !state.settings.hasOnboarded && !isLoginVisible
    val signInUi by viewModel.signIn.collectAsStateWithLifecycle()

    KharchaTheme(darkStatusBar = isWelcomeVisible || isLoginVisible) {
        if (!state.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KharchaColors.Bg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KharchaColors.Primary)
            }
            return@KharchaTheme
        }

        if (isLoginVisible) {
            LoginScreen(
                signIn = signInUi,
                onStarted = viewModel::onSignInStarted,
                onAuthorized = viewModel::onGoogleAuthorized,
                onFailed = viewModel::onSignInFailed,
                onCancelled = viewModel::onSignInCancelled,
                onRestore = viewModel::restoreFromDrive,
                onSkipRestore = viewModel::skipRestore,
                onSkip = viewModel::skipSignIn
            )
            return@KharchaTheme
        }

        if (isWelcomeVisible) {
            WelcomeScreen(onGetStarted = { viewModel.completeOnboarding() })
            return@KharchaTheme
        }

        // Back order (last registered wins): Add/Edit screen -> Profile (its own handler) -> other tab -> Home -> exit.
        BackHandler(enabled = !showProfile && !showAddModal && currentTab != KharchaTab.HOME) {
            currentTab = KharchaTab.HOME
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = KharchaColors.Bg,
                bottomBar = {
                    if (!showProfile && !showAddModal) {
                        KharchaBottomTabBar(
                            selectedTab = currentTab,
                            onSelectTab = { currentTab = it },
                            onAddClick = {
                                editingTx = null
                                showAddModal = true
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(bottom = innerPadding.calculateBottomPadding().coerceAtLeast(0.dp))
                ) {
                    if (showProfile) {
                        ProfileScreen(
                            state = state,
                            onBack = { showProfile = false },
                            onUpdateProfile = viewModel::updateProfile,
                            onUpdateMonthlyBudget = viewModel::updateMonthlyBudget,
                            onToggleDailyReminder = { enable ->
                                viewModel.toggleDailyReminder(
                                    context = context,
                                    enabled = enable
                                )
                            },
                            onToggleWeeklySummary = { enable ->
                                viewModel.toggleWeeklySummary(context = context, enabled = enable)
                            },
                            onToggleMonthlySummary = { enable ->
                                viewModel.toggleMonthlySummary(context = context, enabled = enable)
                            },
                            onSetAppLock = viewModel::setAppLock,
                            onExportCsv = viewModel::exportCsv,
                            onDeleteRecurring = viewModel::deleteRecurring,
                            onSaveRecurring = viewModel::saveRecurring,
                            onSyncSmsInbox = { viewModel.syncSmsInbox(silentIfEmpty = false) },
                            onSmsPermissionDenied = viewModel::onSmsPermissionDenied,
                            onShowMessage = viewModel::showMessage,
                            onBackUpNow = viewModel::backUpNow,
                            onSetSpendAlert = viewModel::setSpendAlert,
                            onSetSpendAlertPercent = viewModel::setSpendAlertPercent,
                            onSignOut = {
                                showProfile = false
                                currentTab = KharchaTab.HOME
                                viewModel.signOut()
                            },
                            onSignIn = viewModel::requestSignIn,
                            onResetApp = {
                                viewModel.resetApp {
                                    showProfile = false
                                    currentTab = KharchaTab.HOME
                                }
                            }
                        )
                    } else {
                        when (currentTab) {
                            KharchaTab.HOME -> HomeScreen(
                                state = state,
                                onOpenProfile = { showProfile = true },
                                onSeeAllTransactions = { currentTab = KharchaTab.ACTIVITY },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showAddModal = true
                                },
                                onAddExpense = {
                                    editingTx = null
                                    showAddModal = true
                                },
                                onSmsActionClick = triggerSmsAction,
                                onClearNotifications = viewModel::clearUnreadNotification
                            )

                            KharchaTab.ACTIVITY -> TransactionsScreen(
                                state = state,
                                onSelectMonth = viewModel::selectMonth,
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showAddModal = true
                                },
                                onDeleteWithUndo = { deleted ->
                                    viewModel.deleteTransaction(deleted.id)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Deleted ${deleted.title}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.saveTransaction(deleted)
                                        }
                                    }
                                },
                                onAddExpense = {
                                    editingTx = null
                                    showAddModal = true
                                }
                            )

                            KharchaTab.STATS -> StatsScreen(
                                state = state,
                                onSelectMonth = viewModel::selectMonth,
                                onSelectPeriod = viewModel::selectStatsPeriod,
                                onSelectChartType = viewModel::selectStatsChartType
                            )

                            KharchaTab.BUDGETS -> BudgetsScreen(
                                state = state,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget
                            )
                        }
                    }
                }
            }

            // Full-screen slide-up Add / Edit Expense & Income Modal. Back closes it, not the app.
            BackHandler(enabled = showAddModal) {
                showAddModal = false
                editingTx = null
            }
            AnimatedVisibility(
                visible = showAddModal,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AddExpenseScreen(
                    existing = editingTx,
                    today = state.today,
                    zoneId = viewModel.zoneId,
                    onClose = {
                        showAddModal = false
                        editingTx = null
                    },
                    onSave = { tx ->
                        viewModel.saveTransaction(tx)
                        showAddModal = false
                        editingTx = null
                    },
                    onDelete = { id ->
                        viewModel.deleteTransaction(id)
                        showAddModal = false
                        editingTx = null
                    }
                )
            }

            if (smsReviewItems.isNotEmpty()) {
                SmsReviewSheet(
                    items = smsReviewItems,
                    today = state.today,
                    zoneId = state.zoneId,
                    onConfirm = { viewModel.confirmSmsReview(it) },
                    onDismiss = { viewModel.dismissSmsReview() }
                )
            }

            // Hosted above the Scaffold and every overlay (add/edit modal, review sheet) so toast
            // messages are never drawn behind them. Lifts clear of the custom tab bar when it shows.
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showProfile || showAddModal) 12.dp else 92.dp)
            ) { data ->
                // The message Text is spelled out because bodyMedium carries Ink as its colour, which
                // would override contentColor and paint dark slate on the green bar.
                Snackbar(
                    containerColor = KharchaColors.Primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    action = data.visuals.actionLabel?.let { label ->
                        {
                            TextButton(onClick = { data.performAction() }) {
                                Text(label, color = KharchaColors.Accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                ) {
                    Text(data.visuals.message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/**
 * Exact 5-column white tab bar with center raised 56x56 ink FAB and lime + icon (§4).
 */
@Composable
private fun KharchaBottomTabBar(
    selectedTab: KharchaTab,
    onSelectTab: (KharchaTab) -> Unit,
    onAddClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(KharchaColors.Surface)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column {
            HorizontalDivider(color = KharchaColors.Border, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabButton(
                    tab = KharchaTab.HOME,
                    selected = selectedTab == KharchaTab.HOME,
                    onClick = { onSelectTab(KharchaTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    tab = KharchaTab.ACTIVITY,
                    selected = selectedTab == KharchaTab.ACTIVITY,
                    onClick = { onSelectTab(KharchaTab.ACTIVITY) },
                    modifier = Modifier.weight(1f)
                )
                // Reserve center column for the raised FAB
                Spacer(modifier = Modifier.weight(1f))
                TabButton(
                    tab = KharchaTab.STATS,
                    selected = selectedTab == KharchaTab.STATS,
                    onClick = { onSelectTab(KharchaTab.STATS) },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    tab = KharchaTab.BUDGETS,
                    selected = selectedTab == KharchaTab.BUDGETS,
                    onClick = { onSelectTab(KharchaTab.BUDGETS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Raised center FAB (+12dp above bar top edge)
        Surface(
            modifier = Modifier
                .offset(y = (-12).dp)
                .size(56.dp),
            shape = RoundedCornerShape(18.dp),
            color = KharchaColors.Primary,
            onClick = onAddClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add expense or income",
                    tint = KharchaColors.Accent,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun TabButton(
    tab: KharchaTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) KharchaColors.Primary else KharchaColors.TextMuted
    Column(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color,
            maxLines = 1
        )
    }
}
