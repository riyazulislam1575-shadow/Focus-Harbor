package com.focusharbor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.focusharbor.service.accessibility.ActiveProfilePolicy
import com.focusharbor.ui.theme.FocusHarborTheme
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Reusable centred wheel pickers (`03_UI_Spec.md` §7.3, `actions.js` L275-293):
 * - [WheelTimePickerDialog]: shared by Focus Profile Start/End and Calm Space Worry Time.
 * - [WheelDatePickerDialog]: shared by Temporary Focus Profile Date and Study Manual Log Date.
 */
@Composable
fun WheelTimePickerDialog(
    title: String,
    initialTime24: String,
    hoursLabel: String = "Hours",
    minutesLabel: String = "Minutes",
    cancelLabel: String = "Cancel",
    doneLabel: String = "Done",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val parsedMinutes = remember(initialTime24) {
        ActiveProfilePolicy.parseMinutes(initialTime24) ?: (21 * 60)
    }
    val initialHour24 = (parsedMinutes / 60).coerceIn(0, 23)
    val initialMin = (parsedMinutes % 60).coerceIn(0, 59)

    var selectedHour12 by remember(initialTime24) {
        mutableIntStateOf(if (initialHour24 % 12 == 0) 12 else initialHour24 % 12)
    }
    var selectedMinute by remember(initialTime24) {
        mutableIntStateOf(initialMin)
    }
    var isPm by remember(initialTime24) {
        mutableStateOf(initialHour24 >= 12)
    }

    val hours = remember { (1..12).toList() }
    val minutes = remember { (0..59).toList() }

    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val bigReadout = remember(selectedHour12, selectedMinute, isPm) {
        String.format(
            Locale.US,
            "%02d:%02d %s",
            selectedHour12,
            selectedMinute,
            if (isPm) "PM" else "AM",
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.elevatedSurface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = title,
                    style = typography.h2.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.primarySage.copy(alpha = 0.12f))
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bigReadout,
                        style = typography.h1.copy(
                            fontFamily = typography.numericFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 38.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.primaryText,
                        maxLines = 1,
                    )
                }

                // AM / PM segmented toggle (62% width, 14% tint on chosen half)
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val chosenBg = colors.primarySage.copy(alpha = 0.14f).compositeOver(colors.surface)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isPm) chosenBg else Color.Transparent)
                            .clickable { isPm = false }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "AM",
                            style = typography.btn.copy(
                                fontFamily = typography.numericFamily,
                                fontSize = 13.5.sp,
                                fontWeight = if (!isPm) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (!isPm) colors.forestText else colors.secondaryText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isPm) chosenBg else Color.Transparent)
                            .clickable { isPm = true }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "PM",
                            style = typography.btn.copy(
                                fontFamily = typography.numericFamily,
                                fontSize = 13.5.sp,
                                fontWeight = if (isPm) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (isPm) colors.forestText else colors.secondaryText,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WheelPickerColumn(
                        label = hoursLabel.uppercase(Locale.US),
                        items = hours,
                        selectedItem = selectedHour12,
                        onItemSelected = { selectedHour12 = it },
                        formatItem = { String.format(Locale.US, "%02d", it) },
                        centerFontSize = 27.sp,
                        neighborFontSize = 21.sp,
                        modifier = Modifier.weight(1f),
                    )
                    WheelPickerColumn(
                        label = minutesLabel.uppercase(Locale.US),
                        items = minutes,
                        selectedItem = selectedMinute,
                        onItemSelected = { selectedMinute = it },
                        formatItem = { String.format(Locale.US, "%02d", it) },
                        centerFontSize = 27.sp,
                        neighborFontSize = 21.sp,
                        modifier = Modifier.weight(1f),
                    )
                }

                WheelPickerFooter(
                    cancelLabel = cancelLabel,
                    doneLabel = doneLabel,
                    onCancel = onDismiss,
                    onDone = {
                        val hour24 = (selectedHour12 % 12) + if (isPm) 12 else 0
                        onConfirm(String.format(Locale.US, "%02d:%02d", hour24, selectedMinute))
                    },
                )
            }
        }
    }
}

@Composable
fun WheelDatePickerDialog(
    title: String,
    initialDateIso: String,
    minYear: Int = Year.now().value,
    maxYear: Int = Year.now().value + 5,
    monthShortNames: List<String> = DEFAULT_MONTH_SHORT_NAMES,
    isBengali: Boolean = false,
    dayColumnLabel: String = "Day",
    monthColumnLabel: String = "Month",
    yearColumnLabel: String = "Year",
    cancelLabel: String = "Cancel",
    doneLabel: String = "Done",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val safeMinYear = minYear.coerceAtMost(maxYear)
    val safeMaxYear = maxYear.coerceAtLeast(safeMinYear)

    val parsedDate = remember(initialDateIso, safeMinYear, safeMaxYear) {
        val raw = runCatching { LocalDate.parse(initialDateIso) }.getOrElse { LocalDate.now() }
        val clampedYear = raw.year.coerceIn(safeMinYear, safeMaxYear)
        val clampedMonth = raw.monthValue.coerceIn(1, 12)
        val maxDay = YearMonth.of(clampedYear, clampedMonth).lengthOfMonth()
        LocalDate.of(clampedYear, clampedMonth, raw.dayOfMonth.coerceIn(1, maxDay))
    }

    var selectedDay by remember(initialDateIso) { mutableIntStateOf(parsedDate.dayOfMonth) }
    var selectedMonth by remember(initialDateIso) { mutableIntStateOf(parsedDate.monthValue) }
    var selectedYear by remember(initialDateIso) { mutableIntStateOf(parsedDate.year) }

    val maxDaysInMonth = remember(selectedYear, selectedMonth) {
        YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    }
    LaunchedEffect(maxDaysInMonth) {
        if (selectedDay > maxDaysInMonth) {
            selectedDay = maxDaysInMonth
        }
    }
    val clampedDay = selectedDay.coerceIn(1, maxDaysInMonth)

    val dayOptions = remember(maxDaysInMonth) { (1..maxDaysInMonth).toList() }
    val monthOptions = remember { (1..12).toList() }
    val yearOptions = remember(safeMinYear, safeMaxYear) { (safeMinYear..safeMaxYear).toList() }

    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val formattedReadout = remember(clampedDay, selectedMonth, selectedYear, monthShortNames, isBengali) {
        val monthName = monthShortNames.getOrElse(selectedMonth - 1) {
            DEFAULT_MONTH_SHORT_NAMES[selectedMonth - 1]
        }
        if (isBengali) {
            "$clampedDay $monthName $selectedYear"
        } else {
            "$monthName $clampedDay, $selectedYear"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.elevatedSurface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = title,
                    style = typography.h2.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.primarySage.copy(alpha = 0.12f))
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formattedReadout,
                        style = typography.h1.copy(
                            fontFamily = typography.numericFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 32.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.primaryText,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WheelPickerColumn(
                        label = dayColumnLabel.uppercase(Locale.US),
                        items = dayOptions,
                        selectedItem = clampedDay,
                        onItemSelected = { selectedDay = it },
                        formatItem = { it.toString() },
                        centerFontSize = 23.sp,
                        neighborFontSize = 19.sp,
                        modifier = Modifier.weight(0.9f),
                    )
                    WheelPickerColumn(
                        label = monthColumnLabel.uppercase(Locale.US),
                        items = monthOptions,
                        selectedItem = selectedMonth,
                        onItemSelected = { selectedMonth = it },
                        formatItem = { m ->
                            monthShortNames.getOrElse(m - 1) { DEFAULT_MONTH_SHORT_NAMES[m - 1] }
                        },
                        centerFontSize = 23.sp,
                        neighborFontSize = 19.sp,
                        modifier = Modifier.weight(1.25f),
                    )
                    WheelPickerColumn(
                        label = yearColumnLabel.uppercase(Locale.US),
                        items = yearOptions,
                        selectedItem = selectedYear,
                        onItemSelected = { selectedYear = it },
                        formatItem = { it.toString() },
                        centerFontSize = 23.sp,
                        neighborFontSize = 19.sp,
                        modifier = Modifier.weight(1.1f),
                    )
                }

                WheelPickerFooter(
                    cancelLabel = cancelLabel,
                    doneLabel = doneLabel,
                    onCancel = onDismiss,
                    onDone = {
                        val finalDate = LocalDate.of(selectedYear, selectedMonth, clampedDay)
                        onConfirm(finalDate.toString())
                    },
                )
            }
        }
    }
}

@Composable
private fun WheelPickerFooter(
    cancelLabel: String,
    doneLabel: String,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onCancel)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = cancelLabel,
                style = typography.btn.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onDone)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = doneLabel,
                style = typography.btn.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = colors.success,
            )
        }
    }
}

@Composable
private fun <T> WheelPickerColumn(
    label: String,
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    formatItem: (T) -> String,
    centerFontSize: TextUnit,
    neighborFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val coroutineScope = rememberCoroutineScope()

    val targetIndex = remember(items, selectedItem) {
        items.indexOf(selectedItem).coerceIn(0, (items.size - 1).coerceAtLeast(0))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = targetIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val currentItems by rememberUpdatedState(items)
    val currentSelected by rememberUpdatedState(selectedItem)
    val currentOnSelect by rememberUpdatedState(onItemSelected)
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    val centerIndex by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index
        }
    }

    LaunchedEffect(listState) {
        var userDragActive = false
        snapshotFlow { Triple(listState.isScrollInProgress, isProgrammaticScroll, centerIndex) }
            .collect { (scrolling, programmatic, cIdx) ->
                if (scrolling && !programmatic) {
                    userDragActive = true
                    if (cIdx != null && cIdx in currentItems.indices) {
                        val candidate = currentItems[cIdx]
                        if (candidate != currentSelected) {
                            currentOnSelect(candidate)
                        }
                    }
                } else if (!scrolling && userDragActive) {
                    userDragActive = false
                    if (cIdx != null && cIdx in currentItems.indices) {
                        val candidate = currentItems[cIdx]
                        if (candidate != currentSelected) {
                            currentOnSelect(candidate)
                        }
                    }
                }
            }
    }

    LaunchedEffect(targetIndex, items.size) {
        if (!listState.isScrollInProgress && !isProgrammaticScroll && centerIndex != targetIndex) {
            listState.scrollToItem(targetIndex)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = typography.tinyLabel.copy(
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
            ),
            color = colors.secondaryText,
            maxLines = 1,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle center selection frame (hard edges, no fade mask per 03_UI_Spec.md §7.3)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(colors.primarySage.copy(alpha = 0.09f)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                HorizontalDivider(color = colors.outline.copy(alpha = 0.65f), thickness = 1.dp)
                HorizontalDivider(color = colors.outline.copy(alpha = 0.65f), thickness = 1.dp)
            }

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(vertical = 50.dp),
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                itemsIndexed(items) { index, item ->
                    val isCenter = (centerIndex ?: targetIndex) == index
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable {
                                if (index in items.indices) {
                                    isProgrammaticScroll = true
                                    onItemSelected(item)
                                    coroutineScope.launch {
                                        try {
                                            listState.animateScrollToItem(index)
                                        } finally {
                                            isProgrammaticScroll = false
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatItem(item),
                            style = typography.h2.copy(
                                fontFamily = typography.numericFamily,
                                fontSize = if (isCenter) centerFontSize else neighborFontSize,
                                fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isCenter) {
                                colors.primaryText
                            } else {
                                colors.secondaryText.copy(alpha = 0.65f)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private val DEFAULT_MONTH_SHORT_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)
