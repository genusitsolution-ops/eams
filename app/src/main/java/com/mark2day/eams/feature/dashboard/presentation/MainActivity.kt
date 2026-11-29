package com.mark2day.eams.feature.dashboard.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mark2day.eams.core.location.tracking.LocationTrackingService
import com.mark2day.eams.core.ui.MotionTokens
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.clearTask
import com.mark2day.eams.feature.attendance.model.AttendanceMode
import com.mark2day.eams.feature.attendance.presentation.QrScanActivity
import com.mark2day.eams.feature.auth.presentation.ChangePasswordActivity
import com.mark2day.eams.feature.auth.presentation.LoginActivity
import com.mark2day.eams.feature.leave.presentation.LeaveScreen
import com.mark2day.eams.feature.leave.presentation.LeaveViewModel
import com.mark2day.eams.feature.notices.presentation.NoticesScreen
import com.mark2day.eams.feature.notices.presentation.NoticesViewModel
import com.mark2day.eams.feature.notices.presentation.NotificationsScreen
import com.mark2day.eams.feature.notices.presentation.NotificationsViewModel
import com.mark2day.eams.feature.profile.presentation.ProfileScreen
import com.mark2day.eams.feature.verification.presentation.FaceEnrollmentActivity
import com.mark2day.eams.feature.verification.presentation.FaceVerificationActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : BaseActivity() {
    private val homeViewModel: HomeViewModel by viewModels()

    private val locationGranted = mutableStateOf(false)
    private var lastLaunchAt = 0L
    private var askedNotifications = false

    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationGranted.value = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (locationGranted.value) syncTracking(homeViewModel.state.value.onDuty)
    }

    // Optional: without it the service still runs, Android just hides its notification.
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EAMSTheme {
                MainDashboardRoot(
                    homeViewModel = homeViewModel,
                    deviceUuid = preferences.getDeviceUuid(),
                    locationGranted = locationGranted.value,
                    onRequestLocationPermission = ::requestLocationPermission,
                    onMarkAttendance = ::startAttendance,
                    onFaceEnrollment = { startActivity(Intent(this, FaceEnrollmentActivity::class.java)) },
                    onChangePassword = { hasPassword ->
                        startActivity(ChangePasswordActivity.intent(this, forced = false, hasPassword = hasPassword,
                            mobile = homeViewModel.state.value.profile?.mobile))
                    },
                    onLogout = {
                        LocationTrackingService.stop(this)
                        homeViewModel.logout(::openLogin)
                    }
                )
            }
        }
        // Start / stop periodic location from the server's on-duty state, only while visible.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                homeViewModel.state
                    .map { it.loadedOnce to it.onDuty }
                    .distinctUntilChanged()
                    .collect { (loaded, onDuty) -> if (loaded) syncTracking(onDuty) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        locationGranted.value = hasLocationPermission()
        // Attendance changes happen on other screens; always show the server's current state.
        homeViewModel.refresh()
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun requestLocationPermission() {
        locationPermission.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    /**
     * On duty + permission → make sure the service runs (it re-checks `tracking-config` itself and
     * stops when the server says collection is not active). The service is never started for an
     * employee who is not checked in.
     */
    private fun syncTracking(onDuty: Boolean) {
        if (!onDuty || !hasLocationPermission()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotifications &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        LocationTrackingService.start(this)
    }

    /** Launches the chosen verification mode for the server's `next_action`. */
    private fun startAttendance(mode: String) {
        // Duplicate-tap guard: one verification flow per tap, even if the button is hit twice
        // before the next screen covers it. The server also rejects duplicate punches.
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < LAUNCH_GUARD_MS) return
        lastLaunchAt = now
        val state = homeViewModel.state.value
        if (!state.actionState.enabled) return
        val purpose = HomeViewModel.purposeFor(state.nextAction)
        val intent = when (mode) {
            AttendanceMode.QR -> if (state.status?.qr?.requireFace == true) {
                FaceVerificationActivity.intent(this, purpose, FaceVerificationActivity.NEXT_QR)
            } else {
                QrScanActivity.intent(this)
            }
            else -> FaceVerificationActivity.intent(this, purpose)
        }
        startActivity(intent)
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).clearTask())
        finish()
    }

    private companion object {
        const val LAUNCH_GUARD_MS = 1_500L
    }
}

sealed class MainTab(val title: String, val icon: ImageVector) {
    data object Home : MainTab("Home", Icons.Default.Home)
    data object History : MainTab("History", Icons.Default.History)
    data object Leave : MainTab("Leave", Icons.Default.DateRange)
    data object More : MainTab("More", Icons.Default.Person)
}

private enum class SubScreen { None, Notices, Profile, Notifications }

private val tabs = listOf(MainTab.Home, MainTab.History, MainTab.Leave, MainTab.More)

@Composable
fun MainDashboardRoot(
    homeViewModel: HomeViewModel,
    deviceUuid: String,
    locationGranted: Boolean,
    onRequestLocationPermission: () -> Unit,
    onMarkAttendance: (String) -> Unit,
    onFaceEnrollment: () -> Unit,
    onChangePassword: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var subScreen by rememberSaveable { mutableStateOf(SubScreen.None) }
    var leaveSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showModeChooser by rememberSaveable { mutableStateOf(false) }
    val selectedTab = tabs[selectedTabIndex]

    val homeState by homeViewModel.state.collectAsState()
    val historyViewModel: HistoryViewModel = hiltViewModel()
    val leaveViewModel: LeaveViewModel = hiltViewModel()
    val noticesViewModel: NoticesViewModel = hiltViewModel()
    val notificationsViewModel: NotificationsViewModel = hiltViewModel()

    BackHandler(enabled = subScreen != SubScreen.None || selectedTabIndex != 0) {
        if (subScreen != SubScreen.None) subScreen = SubScreen.None else selectedTabIndex = 0
    }

    val markAttendance: () -> Unit = {
        val available = homeState.modeOptions.filter { it.available }
        when {
            homeState.modeOptions.size > 1 -> showModeChooser = true
            available.size == 1 -> onMarkAttendance(available.first().mode)
            else -> showModeChooser = true
        }
    }

    Scaffold(
        // Scaffold paints behind the edge-to-edge status bar. Keep that area teal
        // instead of letting the light Material theme show through above the content.
        containerColor = Color(0xFF003447),
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                contentColor = Color.Gray,
                tonalElevation = 8.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTabIndex == index && subScreen == SubScreen.None
                    NavigationBarItem(
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) },
                        selected = selected,
                        onClick = {
                            selectedTabIndex = index
                            subScreen = SubScreen.None
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF00B0FF),
                            selectedTextColor = Color(0xFF00B0FF),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray,
                            indicatorColor = Color(0x2200B0FF)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val openProfile = { subScreen = SubScreen.Profile }
            val profileScreen: @Composable (onBack: (() -> Unit)?) -> Unit = { back ->
                ProfileScreen(
                    profile = homeState.profile,
                    loading = homeState.loading,
                    error = if (homeState.profile == null) homeState.error else null,
                    currentDeviceUuid = deviceUuid,
                    onBack = back,
                    onAttendanceHistory = {
                        subScreen = SubScreen.None
                        selectedTabIndex = tabs.indexOf(MainTab.History)
                    },
                    onLeaveHistory = {
                        subScreen = SubScreen.None
                        leaveSubTab = 1
                        selectedTabIndex = tabs.indexOf(MainTab.Leave)
                    },
                    onFaceEnrollment = onFaceEnrollment,
                    onRefresh = homeViewModel::refresh,
                    onLogout = onLogout,
                    photo = homeState.photo,
                    onChangePassword = onChangePassword
                )
            }

            AnimatedContent(
                targetState = subScreen to selectedTab,
                transitionSpec = { fadeIn(tween(MotionTokens.MEDIUM)) togetherWith fadeOut(tween(MotionTokens.SHORT)) },
                label = "mainContent",
                modifier = Modifier.fillMaxSize()
            ) { (screen, tab) ->
            when (screen) {
                SubScreen.Notices -> NoticesScreen(viewModel = noticesViewModel, onBack = { subScreen = SubScreen.None })
                SubScreen.Notifications -> NotificationsScreen(
                    viewModel = notificationsViewModel,
                    onBack = {
                        subScreen = SubScreen.None
                        homeViewModel.refresh()
                    }
                )
                SubScreen.Profile -> profileScreen { subScreen = SubScreen.None }
                SubScreen.None -> when (tab) {
                    MainTab.Home -> HomeScreen(
                        state = homeState,
                        onMarkAttendance = markAttendance,
                        onStartBreak = homeViewModel::startBreak,
                        onEndBreak = homeViewModel::endBreak,
                        onNavigateToLeave = {
                            leaveSubTab = 0
                            selectedTabIndex = tabs.indexOf(MainTab.Leave)
                        },
                        onNavigateToProfile = openProfile,
                        onNavigateToHistory = { selectedTabIndex = tabs.indexOf(MainTab.History) },
                        onNavigateToNotices = { subScreen = SubScreen.Notices },
                        onNavigateToNotifications = { subScreen = SubScreen.Notifications },
                        onRefresh = homeViewModel::refresh,
                        locationPermissionGranted = locationGranted,
                        onRequestLocationPermission = onRequestLocationPermission
                    )
                    MainTab.History -> {
                        val historyState by historyViewModel.state.collectAsState()
                        HistoryScreen(
                            state = historyState,
                            onRefresh = historyViewModel::refresh,
                            onLoadMore = historyViewModel::loadMore
                        )
                    }
                    MainTab.Leave -> LeaveScreen(
                        viewModel = leaveViewModel,
                        selectedSubTab = leaveSubTab,
                        onSubTabChange = { leaveSubTab = it }
                    )
                    MainTab.More -> profileScreen(null)
                }
            }
            }
        }
    }

    if (showModeChooser) {
        ModeChooserDialog(
            options = homeState.modeOptions,
            onDismiss = { showModeChooser = false },
            onSelect = { mode ->
                showModeChooser = false
                onMarkAttendance(mode)
            }
        )
    }
}
