package com.example.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.YousefPillsApplication
import com.example.data.AppSettings
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.YousefPillsTheme
import com.example.util.PersianFormat
import java.util.Calendar

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        val app = application as YousefPillsApplication
        setContent {
            val settings by app.settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val medId = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_ID, -1L)
            val medName = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_NAME)
                .orEmpty().ifBlank { "قرص روزانه" }
            val medDosage = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE).orEmpty()
            val medColor = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, 0xFF0F6B5E)
            val scheduledMinutes = intent.getIntExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, 0)
            val isTest = intent.getBooleanExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, false)

            YousefPillsTheme(
                themeMode = settings.themeMode,
                userFontScale = settings.fontScale,
            ) {
                BackHandler {
                    // Prevent accidental back swipe from dismissing an active pill alarm silently
                }
                AlarmScreenContent(
                    medName = medName,
                    medDosage = medDosage,
                    pillColor = Color(medColor),
                    isTest = isTest,
                    onTakenClick = {
                        val actionIntent = Intent(this, MedicationAlarmService::class.java).apply {
                            action = MedicationAlarmService.ACTION_TAKEN
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, medId)
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, medName)
                            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, scheduledMinutes)
                            putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, isTest)
                        }
                        startService(actionIntent)
                        finish()
                    },
                    onSnoozeClick = {
                        val actionIntent = Intent(this, MedicationAlarmService::class.java).apply {
                            action = MedicationAlarmService.ACTION_SNOOZE
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, medId)
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, medName)
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE, medDosage)
                            putExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, medColor)
                            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, scheduledMinutes)
                        }
                        startService(actionIntent)
                        finish()
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmScreenContent(
    medName: String,
    medDosage: String,
    pillColor: Color,
    isTest: Boolean,
    onTakenClick: () -> Unit,
    onSnoozeClick: () -> Unit,
) {
    val now = Calendar.getInstance()
    val currentTimeText = PersianFormat.formatTime(
        now.get(Calendar.HOUR_OF_DAY),
        now.get(Calendar.MINUTE),
    )

    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val bgGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top current time badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isTest) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "حالت آزمایشی آلارم",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = currentTimeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "زمان خوردن قرص است",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }

            // Center pulsing medication badge and name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(pulseScale)
                            .background(pillColor.copy(alpha = 0.18f), CircleShape)
                    )
                    Surface(
                        modifier = Modifier.size(120.dp),
                        shape = CircleShape,
                        color = pillColor,
                        shadowElevation = 8.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Medication,
                                contentDescription = "آیکون قرص",
                                tint = Color.White,
                                modifier = Modifier.size(64.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = medName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        if (medDosage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = medDosage,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Bottom giant elderly-friendly action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Button(
                    onClick = onTakenClick,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .testTag("alarm_taken_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "خوردم",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onSnoozeClick,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("alarm_snooze_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Snooze,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "۱۰ دقیقه بعد یادآوری کن",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}
