package com.example.ui.views

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.StoreLocation
import com.example.data.model.User
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuxuryLoginScreen(
    usersList: List<User>,
    storesList: List<StoreLocation>,
    onLoginSuccess: (user: User, store: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedUser by remember { 
        mutableStateOf(usersList.firstOrNull() ?: User("usr_elbek", "elbek", "1111", "Elbek", "Admin", "ELBE Weybridge Store", true)) 
    }

    LaunchedEffect(usersList) {
        if (usersList.isNotEmpty()) {
            val matching = usersList.find { it.id == selectedUser.id || it.username == selectedUser.username }
            if (matching != null) {
                selectedUser = matching
            } else {
                selectedUser = usersList.first()
            }
        }
    }

    var selectedStore by remember(storesList) { 
        mutableStateOf(storesList.firstOrNull()?.name ?: "1 Church Street, Weybridge, KT13 8BY") 
    }
    
    LaunchedEffect(storesList) {
        if (storesList.isNotEmpty() && storesList.none { it.name == selectedStore }) {
            selectedStore = storesList.first().name
        }
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showUserDropdown by remember { mutableStateOf(false) }
    var showStoreDropdown by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    val goldBrush = Brush.horizontalGradient(
        colors = listOf(GoldGradientStart, GoldPrimary, GoldGradientEnd)
    )

    val ukTimeZone = remember { java.util.TimeZone.getTimeZone("Europe/London") }
    val timeFormat = remember { java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.UK).apply { timeZone = ukTimeZone } }
    val dateFormat = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.UK).apply { timeZone = ukTimeZone } }

    var loginTime by remember { mutableStateOf("") }
    var loginDate by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            val now = java.util.Date()
            loginTime = timeFormat.format(now)
            loginDate = dateFormat.format(now)
            kotlinx.coroutines.delay(1000)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        // Ambient Radial Gold Glow Background
        Box(
            modifier = Modifier
                .size(720.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(GoldPrimary.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )

        // Glassmorphic Luxury Container Card
        Card(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 820.dp else 520.dp)
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp, horizontal = 12.dp)
                .testTag("luxury_login_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header Brand Logo & Crest
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(2.dp, GoldPrimary, RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_elbe_logo_1785584783639),
                            contentDescription = "ELBE Menswear Business Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                    }

                    Text(
                        text = "POS SECURITY TERMINAL",
                        color = GoldPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (loginTime.isNotBlank()) "🕒 $loginTime  |  📅 $loginDate" else "Loading clock...",
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Terminal Locked",
                                tint = GoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MANDATORY TERMINAL LOGIN • Verify staff credentials to access POS",
                                color = TextWhite,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B), thickness = 1.dp)

                // Layout according to orientation
                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Column: User Account & Location Selectors
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            UserAndStorePickers(
                                selectedUser = selectedUser,
                                selectedStore = selectedStore,
                                usersList = usersList,
                                storesList = storesList,
                                showUserDropdown = showUserDropdown,
                                showStoreDropdown = showStoreDropdown,
                                onUserDropdownToggle = { showUserDropdown = it },
                                onStoreDropdownToggle = { showStoreDropdown = it },
                                onUserSelected = { 
                                    selectedUser = it
                                    enteredPin = ""
                                    errorMessage = null
                                },
                                onStoreSelected = { selectedStore = it }
                            )

                            // Role Security Badge Card
                            Surface(
                                color = Color(0xFF1E293B),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, GoldPrimary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                     Icon(Icons.Default.LockOpen, contentDescription = null, tint = GoldPrimary)
                                    Column {
                                        Text(text = "AUTHENTICATED ROLE: ${selectedUser.role.uppercase()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                        Text(text = "Enter security PIN/Password for ${selectedUser.fullName}", fontSize = 10.sp, color = TextGrayMuted)
                                    }
                                }
                            }
                        }

                        // Right Column: Responsive Large Keypad
                        Column(
                            modifier = Modifier.weight(1.1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PinDisplayAndKeypad(
                                enteredPin = enteredPin,
                                errorMessage = errorMessage,
                                onDigitClick = { digit ->
                                    when (digit) {
                                        "C" -> { 
                                            enteredPin = ""
                                            errorMessage = null 
                                        }
                                        "⌫" -> { 
                                            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                            errorMessage = null 
                                        }
                                        else -> {
                                            if (enteredPin.length < 4) {
                                                val newPin = enteredPin + digit
                                                enteredPin = newPin
                                                errorMessage = null
                                                if (newPin.length == 4) {
                                                    if (newPin == selectedUser.pin) {
                                                        onLoginSuccess(selectedUser, selectedStore)
                                                    } else {
                                                        errorMessage = "Incorrect PIN/password for ${selectedUser.fullName}."
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                onUnlockClick = {
                                    if (enteredPin == selectedUser.pin) {
                                        onLoginSuccess(selectedUser, selectedStore)
                                    } else {
                                        errorMessage = "Incorrect PIN/password for ${selectedUser.fullName}."
                                    }
                                },
                                goldBrush = goldBrush
                            )
                        }
                    }
                } else {
                    // Portrait Layout
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        UserAndStorePickers(
                            selectedUser = selectedUser,
                            selectedStore = selectedStore,
                            usersList = usersList,
                            storesList = storesList,
                            showUserDropdown = showUserDropdown,
                            showStoreDropdown = showStoreDropdown,
                            onUserDropdownToggle = { showUserDropdown = it },
                            onStoreDropdownToggle = { showStoreDropdown = it },
                            onUserSelected = { 
                                selectedUser = it
                                enteredPin = ""
                                errorMessage = null
                            },
                            onStoreSelected = { selectedStore = it }
                        )

                        PinDisplayAndKeypad(
                            enteredPin = enteredPin,
                            errorMessage = errorMessage,
                            onDigitClick = { digit ->
                                when (digit) {
                                    "C" -> { 
                                        enteredPin = ""
                                        errorMessage = null 
                                    }
                                    "⌫" -> { 
                                        if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                        errorMessage = null 
                                    }
                                    else -> {
                                        if (enteredPin.length < 4) {
                                            val newPin = enteredPin + digit
                                            enteredPin = newPin
                                            errorMessage = null
                                            if (newPin.length == 4) {
                                                if (newPin == selectedUser.pin) {
                                                    onLoginSuccess(selectedUser, selectedStore)
                                                } else {
                                                    errorMessage = "Incorrect PIN/password for ${selectedUser.fullName}."
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            onUnlockClick = {
                                if (enteredPin == selectedUser.pin) {
                                    onLoginSuccess(selectedUser, selectedStore)
                                } else {
                                    errorMessage = "Incorrect PIN/password for ${selectedUser.fullName}."
                                }
                            },
                            goldBrush = goldBrush
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserAndStorePickers(
    selectedUser: User,
    selectedStore: String,
    usersList: List<User>,
    storesList: List<StoreLocation>,
    showUserDropdown: Boolean,
    showStoreDropdown: Boolean,
    onUserDropdownToggle: (Boolean) -> Unit,
    onStoreDropdownToggle: (Boolean) -> Unit,
    onUserSelected: (User) -> Unit,
    onStoreSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // User Account Dropdown
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "SELECT USER ACCOUNT",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = GoldPrimary,
                letterSpacing = 0.8.sp
            )

            ExposedDropdownMenuBox(
                expanded = showUserDropdown,
                onExpandedChange = { onUserDropdownToggle(!showUserDropdown) }
            ) {
                OutlinedTextField(
                    value = "${selectedUser.fullName} (${selectedUser.role})",
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = GoldPrimary) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showUserDropdown) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("login_user_dropdown"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedContainerColor = Color(0xFF1E293B),
                        unfocusedContainerColor = Color(0xFF1E293B)
                    )
                )

                ExposedDropdownMenu(
                    expanded = showUserDropdown,
                    onDismissRequest = { onUserDropdownToggle(false) },
                    modifier = Modifier.background(DarkRightPaneCard)
                ) {
                    usersList.filter { it.isActive }.forEach { u ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(u.fullName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("(${u.role})", color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            },
                            onClick = {
                                onUserSelected(u)
                                onUserDropdownToggle(false)
                            }
                        )
                    }
                }
            }
        }

        // Store Location Dropdown
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "STORE LOCATION / BRANCH",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = GoldPrimary,
                letterSpacing = 0.8.sp
            )

            ExposedDropdownMenuBox(
                expanded = showStoreDropdown,
                onExpandedChange = { onStoreDropdownToggle(!showStoreDropdown) }
            ) {
                OutlinedTextField(
                    value = selectedStore,
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = GoldPrimary) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showStoreDropdown) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("login_store_dropdown"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedContainerColor = Color(0xFF1E293B),
                        unfocusedContainerColor = Color(0xFF1E293B)
                    )
                )

                ExposedDropdownMenu(
                    expanded = showStoreDropdown,
                    onDismissRequest = { onStoreDropdownToggle(false) },
                    modifier = Modifier.background(DarkRightPaneCard)
                ) {
                    if (storesList.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("1 Church Street, Weybridge, KT13 8BY", color = TextWhite) },
                            onClick = { onStoreSelected("1 Church Street, Weybridge, KT13 8BY"); onStoreDropdownToggle(false) }
                        )
                    } else {
                        storesList.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.name, color = TextWhite) },
                                onClick = { onStoreSelected(st.name); onStoreDropdownToggle(false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDisplayAndKeypad(
    enteredPin: String,
    errorMessage: String?,
    onDigitClick: (String) -> Unit,
    onUnlockClick: () -> Unit,
    goldBrush: Brush
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "ENTER 4-DIGIT SECURITY PIN",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite,
            letterSpacing = 1.2.sp
        )

        // PIN Indicator Dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val isFilled = index < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isFilled) GoldPrimary else Color(0xFF1E293B))
                        .border(1.5.dp, if (isFilled) GoldPrimary else Color(0xFF475569), CircleShape)
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = StatusRed,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        val keyRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "⌫")
        )

        // Ultra-Fast Tactile Keypad Matrix (Large 68dp Touch Target, Instant Feedback)
        keyRows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit ->
                    Surface(
                        onClick = { onDigitClick(digit) },
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("pin_key_$digit"),
                        shape = CircleShape,
                        color = if (digit == "C" || digit == "⌫") Color(0xFF1E293B) else Color(0xFF0F172A),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.6f)),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (digit == "C" || digit == "⌫") GoldPrimary else TextWhite
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Large Responsive Unlock Terminal Button
        Button(
            onClick = onUnlockClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(goldBrush)
                .testTag("unlock_terminal_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = "Unlock", tint = GoldOnPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "UNLOCK POS TERMINAL",
                    color = GoldOnPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        Text(
            text = "Staff Access: Elbek (PIN: 1111) • Adam (PIN: 2222)",
            color = TextGrayMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}


