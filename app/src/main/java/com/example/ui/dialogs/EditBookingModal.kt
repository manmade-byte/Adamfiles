package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun EditBookingModal(
    currentEvent: String,
    currentDates: String,
    currentCollectionDate: String = DateUtils.getTodayDateString(),
    currentReturnDate: String = DateUtils.getDefaultReturnDateString(),
    currentLocation: String,
    onDismiss: () -> Unit,
    onSave: (event: String, dates: String, collectionDate: String, returnDate: String, location: String) -> Unit
) {
    var eventName by rememberSaveable { mutableStateOf(currentEvent) }
    var dateRange by rememberSaveable { mutableStateOf(currentDates) }
    var collectionDate by rememberSaveable { mutableStateOf(currentCollectionDate) }
    var returnDate by rememberSaveable { mutableStateOf(currentReturnDate) }
    var location by rememberSaveable { mutableStateOf(currentLocation) }

    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showCollectionPickerModal by remember { mutableStateOf(false) }
    var showReturnPickerModal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 620.dp, max = 820.dp)
            .fillMaxWidth(0.92f),
        containerColor = DarkRightPaneBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Edit Booking Details",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            }
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Left Column: Event Name & Store Location
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it },
                        label = { Text("Event / Function Name", color = TextGrayMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Store Location", color = TextGrayMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Right Column: Date Range, Collection Date, Return Date (No inline previews, clean Calendar Icons!)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Date Range Field with Calendar Icon
                    OutlinedTextField(
                        value = dateRange,
                        onValueChange = { dateRange = it },
                        label = { Text("Date Range (Event Schedule)", color = TextGrayMuted) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showDatePickerDialog = true },
                                modifier = Modifier.testTag("open_date_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pick Date Range",
                                    tint = GoldPrimary
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Collection Date Field with Calendar Icon
                    OutlinedTextField(
                        value = collectionDate,
                        onValueChange = { collectionDate = it },
                        label = { Text("Collection Date (Pickup)", color = TextGrayMuted) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showCollectionPickerModal = true },
                                modifier = Modifier.testTag("open_collection_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pick Collection Date",
                                    tint = GoldPrimary
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Return Date Field with Calendar Icon
                    OutlinedTextField(
                        value = returnDate,
                        onValueChange = { returnDate = it },
                        label = { Text("Return Date", color = TextGrayMuted) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showReturnPickerModal = true },
                                modifier = Modifier.testTag("open_return_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pick Return Date",
                                    tint = StatusRed
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = StatusRed,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(eventName, dateRange, collectionDate, returnDate, location) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("save_booking_details_button")
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )

    // Interactive Calendar Date Picker Modal Dialog
    if (showDatePickerDialog) {
        InteractiveDateRangePickerModal(
            onDismiss = { showDatePickerDialog = false },
            onDateRangeSelected = { selectedRange ->
                dateRange = selectedRange
                showDatePickerDialog = false
            }
        )
    }

    // Interactive Collection Date Picker Modal Dialog
    if (showCollectionPickerModal) {
        InteractiveSingleDatePickerModal(
            title = "Select Collection Date",
            accentColor = GoldPrimary,
            onDismiss = { showCollectionPickerModal = false },
            onDateSelected = { selectedDate ->
                collectionDate = selectedDate
                showCollectionPickerModal = false
            }
        )
    }

    // Interactive Return Date Picker Modal Dialog
    if (showReturnPickerModal) {
        InteractiveSingleDatePickerModal(
            title = "Select Return Date",
            accentColor = StatusRed,
            onDismiss = { showReturnPickerModal = false },
            onDateSelected = { selectedDate ->
                returnDate = selectedDate
                showReturnPickerModal = false
            }
        )
    }
}

@Composable
fun InteractiveDateRangePickerModal(
    onDismiss: () -> Unit,
    onDateRangeSelected: (String) -> Unit
) {
    var calendarState by remember { mutableStateOf(Calendar.getInstance()) }
    val monthYearFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.ENGLISH) }
    val monthNumFormat = remember { SimpleDateFormat("MM", Locale.ENGLISH) }
    val yearNumFormat = remember { SimpleDateFormat("yyyy", Locale.ENGLISH) }

    val currentMonthLabel = monthYearFormat.format(calendarState.time)
    val monthNumStr = monthNumFormat.format(calendarState.time)
    val yearNumStr = yearNumFormat.format(calendarState.time)

    val maxDaysInMonth = calendarState.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayDay = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }

    var startDay by remember { mutableStateOf<Int?>(todayDay) }
    var endDay by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Interactive Calendar Picker", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                Text(
                    text = currentMonthLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Month Header Navigator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val newCal = calendarState.clone() as Calendar
                        newCal.add(Calendar.MONTH, -1)
                        calendarState = newCal
                        startDay = null
                        endDay = null
                    }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Prev", tint = TextWhite)
                    }
                    Text(
                        text = when {
                            startDay != null && endDay != null -> {
                                val startStr = "${startDay.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr"
                                val endStr = "${endDay.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr"
                                "$startStr - $endStr"
                            }
                            startDay != null -> {
                                "Start: ${startDay.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr (Tap end date)"
                            }
                            else -> "Tap dates on calendar to highlight range"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        textAlign = TextAlign.Center
                    )
                    IconButton(onClick = {
                        val newCal = calendarState.clone() as Calendar
                        newCal.add(Calendar.MONTH, 1)
                        calendarState = newCal
                        startDay = null
                        endDay = null
                    }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = TextWhite)
                    }
                }

                // Days of week header
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                        Text(day, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextGrayMuted, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                    }
                }

                // Calendar Days Grid 1..maxDaysInMonth
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(maxDaysInMonth) { index ->
                        val day = index + 1
                        val isStart = startDay == day
                        val isEnd = endDay == day
                        val inRange = startDay != null && endDay != null && day > startDay!! && day < endDay!!

                        val bgColor = when {
                            isStart || isEnd -> GoldPrimary
                            inRange -> GoldPrimary.copy(alpha = 0.35f)
                            else -> DarkRightPaneCard
                        }
                        val textColor = when {
                            isStart || isEnd -> GoldOnPrimary
                            inRange -> TextWhite
                            else -> TextWhite
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bgColor)
                                .clickable {
                                    if (startDay == null || (startDay != null && endDay != null)) {
                                        startDay = day
                                        endDay = null
                                    } else {
                                        if (day >= startDay!!) {
                                            endDay = day
                                        } else {
                                            startDay = day
                                            endDay = null
                                        }
                                    }
                                }
                        ) {
                            Text(
                                text = day.toString(),
                                fontSize = 11.sp,
                                fontWeight = if (isStart || isEnd) FontWeight.Bold else FontWeight.Normal,
                                color = textColor
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = startDay ?: todayDay
                    val e = endDay ?: s
                    val formattedRange = if (s == e) {
                        "${s.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr"
                    } else {
                        "${s.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr - ${e.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr"
                    }
                    onDateRangeSelected(formattedRange)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Apply Selection", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )
}

@Composable
fun InteractiveSingleDatePickerModal(
    title: String = "Select Date",
    accentColor: Color = GoldPrimary,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    var calendarState by remember { mutableStateOf(Calendar.getInstance()) }
    val monthYearFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.ENGLISH) }
    val monthNumFormat = remember { SimpleDateFormat("MM", Locale.ENGLISH) }
    val yearNumFormat = remember { SimpleDateFormat("yyyy", Locale.ENGLISH) }

    val currentMonthLabel = monthYearFormat.format(calendarState.time)
    val monthNumStr = monthNumFormat.format(calendarState.time)
    val yearNumStr = yearNumFormat.format(calendarState.time)

    val maxDaysInMonth = calendarState.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayDay = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }

    var selectedDay by remember { mutableStateOf(todayDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                Text(currentMonthLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Month Navigator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val newCal = calendarState.clone() as Calendar
                        newCal.add(Calendar.MONTH, -1)
                        calendarState = newCal
                    }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Prev", tint = TextWhite)
                    }
                    Text(
                        text = "Selected: ${selectedDay.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    IconButton(onClick = {
                        val newCal = calendarState.clone() as Calendar
                        newCal.add(Calendar.MONTH, 1)
                        calendarState = newCal
                    }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = TextWhite)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                        Text(day, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextGrayMuted, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(maxDaysInMonth) { index ->
                        val day = index + 1
                        val isSelected = selectedDay == day

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) accentColor else DarkRightPaneCard)
                                .clickable { selectedDay = day }
                        ) {
                            Text(
                                text = day.toString(),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected && accentColor == GoldPrimary) GoldOnPrimary else Color.White
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val formattedDate = "${selectedDay.toString().padStart(2, '0')}/$monthNumStr/$yearNumStr"
                    onDateSelected(formattedDate)
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = if (accentColor == GoldPrimary) GoldOnPrimary else Color.White),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Confirm Date", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )
}
