package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Medication
import com.example.data.ScheduleCalculator
import com.example.data.TimeModes
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.theme.PillColors
import com.example.util.PersianFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMedicationScreen(
    existingMedication: Medication?,
    onDismiss: () -> Unit,
    onSave: (Medication) -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var name by remember { mutableStateOf(existingMedication?.name.orEmpty()) }
    var dosage by remember { mutableStateOf(existingMedication?.dosage.orEmpty()) }
    var nameError by remember { mutableStateOf(false) }
    var selectedColor by remember {
        mutableLongStateOf(existingMedication?.colorArgb ?: PillColors.first())
    }

    var everyDay by remember { mutableStateOf(existingMedication?.everyDay ?: true) }
    var selectedDays by remember {
        mutableStateOf(
            if (existingMedication != null && !existingMedication.everyDay) {
                PersianFormat.parseDaysCsv(existingMedication.daysOfWeekCsv)
            } else {
                PersianFormat.weekdays.map { it.calendarDay }.toSet()
            }
        )
    }

    var timeMode by remember {
        mutableStateOf(existingMedication?.timeMode ?: TimeModes.FIXED_TIME)
    }
    var fixedTimes by remember {
        val initial = existingMedication?.let {
            ScheduleCalculator.parseFixedTimes(it.fixedTimesCsv)
        }.orEmpty()
        mutableStateOf(if (initial.isEmpty()) listOf(8 * 60) else initial)
    }
    var startHour by remember { mutableIntStateOf(existingMedication?.startHour ?: 8) }
    var startMinute by remember { mutableIntStateOf(existingMedication?.startMinute ?: 0) }
    var intervalHours by remember { mutableIntStateOf(existingMedication?.intervalHours ?: 8) }

    var editingFixedTimeIndex by remember { mutableStateOf<Int?>(null) }
    var addingNewFixedTime by remember { mutableStateOf(false) }
    var pickingIntervalStart by remember { mutableStateOf(false) }

    val previewMedication = remember(
        everyDay, selectedDays, timeMode, fixedTimes, startHour, startMinute, intervalHours
    ) {
        Medication(
            name = name,
            everyDay = everyDay,
            daysOfWeekCsv = selectedDays.sorted().joinToString(","),
            timeMode = timeMode,
            startHour = startHour,
            startMinute = startMinute,
            intervalHours = intervalHours,
            fixedTimesCsv = ScheduleCalculator.formatFixedTimesCsv(fixedTimes),
        )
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
                        text = if (existingMedication == null) "معرفی قرص جدید" else "ویرایش قرص",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("add_med_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .safeDrawingPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            val trimmed = name.trim()
                            if (trimmed.isEmpty()) {
                                nameError = true
                                return@Button
                            }
                            val finalEveryDay = everyDay || selectedDays.size == 7 || selectedDays.isEmpty()
                            val saved = Medication(
                                id = existingMedication?.id ?: 0L,
                                name = trimmed,
                                dosage = dosage.trim(),
                                colorArgb = selectedColor,
                                everyDay = finalEveryDay,
                                daysOfWeekCsv = if (finalEveryDay) "" else selectedDays.sorted().joinToString(","),
                                timeMode = timeMode,
                                startHour = if (timeMode == TimeModes.INTERVAL_HOURS) startHour else (fixedTimes.firstOrNull()?.div(60) ?: 8),
                                startMinute = if (timeMode == TimeModes.INTERVAL_HOURS) startMinute else (fixedTimes.firstOrNull()?.rem(60) ?: 0),
                                intervalHours = intervalHours.coerceIn(1, 24),
                                fixedTimesCsv = ScheduleCalculator.formatFixedTimesCsv(fixedTimes),
                                isActive = existingMedication?.isActive ?: true,
                                createdAt = existingMedication?.createdAt ?: System.currentTimeMillis(),
                            )
                            onSave(saved)
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("save_medication_button"),
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (existingMedication == null) "ثبت قرص و تنظیم آلارم" else "ذخیره تغییرات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Card 1: Name, dosage, and color
                SectionCard(
                    icon = Icons.Filled.Medication,
                    title = "مشخصات قرص",
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError && it.isNotBlank()) nameError = false
                        },
                        label = { Text("نام قرص") },
                        placeholder = { Text("مثلاً: قرص فشار، ویتامین دی، آسپرین") },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text("لطفاً نام قرص را وارد کنید") }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("medication_name_input"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        label = { Text("مقدار یا توضیح (اختیاری)") },
                        placeholder = { Text("مثلاً: یک عدد بعد از صبحانه") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("medication_dosage_input"),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "رنگ نشانه قرص (برای تشخیص سریع):",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PillColors.forEach { argb ->
                            val isSelected = selectedColor == argb
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedColor = argb },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "رنگ انتخاب شده",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Day selection
                SectionCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = "روزهای مصرف",
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = everyDay,
                            onClick = { everyDay = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("days_every_day"),
                        ) {
                            Text("هر روز هفته", style = MaterialTheme.typography.labelLarge)
                        }
                        SegmentedButton(
                            selected = !everyDay,
                            onClick = {
                                everyDay = false
                                if (selectedDays.isEmpty()) {
                                    selectedDays = setOf(java.util.Calendar.SATURDAY)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("days_specific"),
                        ) {
                            Text("روزهای مشخص", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (!everyDay) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "روزهایی که باید قرص مصرف شود را انتخاب کنید:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PersianFormat.weekdays.forEach { day ->
                                val checked = day.calendarDay in selectedDays
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        val next = selectedDays.toMutableSet()
                                        if (checked) {
                                            if (next.size > 1) next.remove(day.calendarDay)
                                        } else {
                                            next.add(day.calendarDay)
                                        }
                                        selectedDays = next
                                    },
                                    label = {
                                        Text(
                                            text = day.fullName,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }

                // Card 3: Time selection
                SectionCard(
                    icon = Icons.Filled.AccessTime,
                    title = "ساعت مصرف",
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = timeMode == TimeModes.FIXED_TIME,
                            onClick = { timeMode = TimeModes.FIXED_TIME },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("time_mode_fixed"),
                        ) {
                            Text("ساعت مشخص", style = MaterialTheme.typography.labelLarge)
                        }
                        SegmentedButton(
                            selected = timeMode == TimeModes.INTERVAL_HOURS,
                            onClick = { timeMode = TimeModes.INTERVAL_HOURS },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("time_mode_interval"),
                        ) {
                            Text("هر چند ساعت", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (timeMode == TimeModes.FIXED_TIME) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            fixedTimes.forEachIndexed { idx, totalMinutes ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    onClick = { editingFixedTimeIndex = idx },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.AccessTime,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "ساعت ${PersianFormat.formatTimeMinutes(totalMinutes)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "تغییر",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            if (fixedTimes.size > 1) {
                                                IconButton(
                                                    onClick = {
                                                        fixedTimes = fixedTimes.toMutableList().apply { removeAt(idx) }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "حذف این ساعت",
                                                        tint = MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = { addingNewFixedTime = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("add_fixed_time_button"),
                            ) {
                                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("افزودن یک ساعت دیگر در روز", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        // Interval hours mode
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { pickingIntervalStart = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "شروع از ساعت",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = PersianFormat.formatTime(startHour, startMinute),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "فاصله بین نوبت‌ها:",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalIconButton(
                                        onClick = { if (intervalHours > 1) intervalHours-- },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "کاهش ساعت")
                                    }
                                    Text(
                                        text = "هر ${PersianFormat.toPersianDigits(intervalHours)} ساعت",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                    FilledTonalIconButton(
                                        onClick = { if (intervalHours < 24) intervalHours++ },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "افزایش ساعت")
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(2, 4, 6, 8, 12).forEach { hrs ->
                                    FilterChip(
                                        selected = intervalHours == hrs,
                                        onClick = { intervalHours = hrs },
                                        label = {
                                            Text("هر ${PersianFormat.toPersianDigits(hrs)} ساعت")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }

                            // Helpful live summary preview
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "زمان‌های یادآوری در روز: ${
                                        ScheduleCalculator.getDailyTimesMinutes(previewMedication)
                                            .joinToString("، ") { PersianFormat.formatTimeMinutes(it) }
                                    }",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    editingFixedTimeIndex?.let { index ->
        val current = fixedTimes.getOrNull(index) ?: (8 * 60)
        PersianTimePickerDialog(
            initialHour = current / 60,
            initialMinute = current % 60,
            title = "ویرایش ساعت مصرف",
            onDismiss = { editingFixedTimeIndex = null },
            onConfirm = { h, m ->
                val updated = fixedTimes.toMutableList()
                updated[index] = h * 60 + m
                fixedTimes = updated.distinct().sorted()
                editingFixedTimeIndex = null
            },
        )
    }

    if (addingNewFixedTime) {
        PersianTimePickerDialog(
            initialHour = 20,
            initialMinute = 0,
            title = "افزودن ساعت جدید",
            onDismiss = { addingNewFixedTime = false },
            onConfirm = { h, m ->
                fixedTimes = (fixedTimes + (h * 60 + m)).distinct().sorted()
                addingNewFixedTime = false
            },
        )
    }

    if (pickingIntervalStart) {
        PersianTimePickerDialog(
            initialHour = startHour,
            initialMinute = startMinute,
            title = "ساعت شروع",
            onDismiss = { pickingIntervalStart = false },
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                pickingIntervalStart = false
            },
        )
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
