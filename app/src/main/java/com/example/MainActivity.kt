package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.MedicationAlarmService
import com.example.data.Medication
import com.example.ui.MainViewModel
import com.example.ui.screens.AddEditMedicationScreen
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.YousefPillsTheme

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TODAY("امروز", Icons.Filled.Today, Icons.Outlined.Today, "nav_today"),
    MEDICATIONS("قرص‌ها", Icons.Filled.Medication, Icons.Outlined.Medication, "nav_medications"),
    SETTINGS("تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val medications by viewModel.medications.collectAsStateWithLifecycle()
            val todayState by viewModel.todayState.collectAsStateWithLifecycle()

            YousefPillsTheme(
                themeMode = settings.themeMode,
                userFontScale = settings.fontScale,
            ) {
                YousefPillsApp(
                    viewModel = viewModel,
                    medications = medications,
                    todayState = todayState,
                    settings = settings,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YousefPillsApp(
    viewModel: MainViewModel,
    medications: List<Medication>,
    todayState: com.example.ui.TodayUiState,
    settings: com.example.data.AppSettings,
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showAddEditScreen by remember { mutableStateOf(false) }
    var editingMedication by remember { mutableStateOf<Medication?>(null) }

    // Request notification permission politely on Android 13+ when app first opens
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    if (showAddEditScreen) {
        AddEditMedicationScreen(
            existingMedication = editingMedication,
            onDismiss = {
                showAddEditScreen = false
                editingMedication = null
            },
            onSave = { med ->
                viewModel.saveMedication(med)
                showAddEditScreen = false
                editingMedication = null
            },
        )
        return
    }

    // Back from secondary tabs returns to Today tab
    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = "قرص یوسف",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            )
        },
        floatingActionButton = {
            if (currentTab != AppTab.SETTINGS) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingMedication = null
                        showAddEditScreen = true
                    },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = "افزودن قرص",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.testTag("fab_add_medication"),
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                when (tab) {
                    AppTab.TODAY -> TodayScreen(
                        uiState = todayState,
                        onToggleTaken = viewModel::toggleDoseTaken,
                        onAddMedication = {
                            editingMedication = null
                            showAddEditScreen = true
                        },
                        onTestAlarm = { MedicationAlarmService.triggerTestAlarm(context) },
                    )

                    AppTab.MEDICATIONS -> MedicationsScreen(
                        medications = medications,
                        onAddMedication = {
                            editingMedication = null
                            showAddEditScreen = true
                        },
                        onEditMedication = { med ->
                            editingMedication = med
                            showAddEditScreen = true
                        },
                        onToggleActive = viewModel::toggleMedicationActive,
                        onDeleteMedication = viewModel::deleteMedication,
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onFontScaleChange = viewModel::setFontScale,
                        onRingtoneChange = viewModel::setRingtone,
                        onVibrateChange = viewModel::setVibrateEnabled,
                        onThemeModeChange = viewModel::setThemeMode,
                        onTestAlarm = { MedicationAlarmService.triggerTestAlarm(context) },
                    )
                }
            }
        }
    }
}
