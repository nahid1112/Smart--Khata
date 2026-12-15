package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.model.Shop
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.theme.CodeFontFamily
import com.example.util.BanglaFormat

@Composable
fun UnauthenticatedLandingScreen(
    onGoogleAuthSuccess: () -> Unit,
    onGoogleAuthError: (String) -> Unit,
    onStartDemoMode: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_khata_1797256372736),
                            contentDescription = "ব্যবসার খাতা ডিজিটাল হিসাব",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column {
                                Text(
                                    text = "ব্যবসার খাতা",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "মুদি, ফার্মেসি ও নার্সারির স্মার্ট ক্লাউড হিসাব",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = "ক্লাউড সিঙ্ক",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "রিয়েল-টাইম ক্লাউড সিঙ্ক",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "এক দোকানে ৩-৪টি ফোনে একসাথে হিসাব রাখুন",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            GoogleSignInButton(
                                onAuthSuccess = onGoogleAuthSuccess,
                                onAuthError = onGoogleAuthError
                            )

                            OutlinedButton(
                                onClick = onStartDemoMode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_demo_mode_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "ডেমো মোড"
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "তাৎক্ষণিক ডেমো মোড (অফলাইন পরীক্ষা)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Text(
                                text = "ডেমো মোডে সুপার অ্যাডমিন (পিন: ৯৯৯৯), দোকান মালিক (পিন: ১২৩৪) ও স্টাফ লগইন (পিন: ১১১১) সরাসরি পরীক্ষা করতে পারবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ShopLoginScreen(
    isDemoMode: Boolean,
    userDisplayLabel: String,
    prefilledShopCode: String,
    availableShops: List<Shop>,
    isBusy: Boolean,
    onLoginToShop: (shopCode: String, pin: String, role: UserRole, staffDeviceName: String) -> Unit,
    onVerifySuperAdminPin: (String) -> Boolean,
    onSignOutOrExitDemo: () -> Unit
) {
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.ADMIN) }
    var shopCode by rememberSaveable { mutableStateOf(prefilledShopCode.ifBlank { availableShops.firstOrNull()?.shopCode ?: "SHOP-1024" }) }
    var pin by rememberSaveable { mutableStateOf("1234") }
    var staffDeviceName by rememberSaveable { mutableStateOf("কাউন্টার-১") }
    var pinVisible by rememberSaveable { mutableStateOf(false) }

    var showSuperAdminDialog by rememberSaveable { mutableStateOf(false) }
    var superAdminPinInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(prefilledShopCode) {
        if (prefilledShopCode.isNotBlank()) {
            shopCode = prefilledShopCode
            selectedRole = UserRole.STAFF
            pin = ""
        }
    }

    LaunchedEffect(availableShops) {
        if (shopCode.isBlank() && availableShops.isNotEmpty()) {
            shopCode = availableShops.first().shopCode
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Header with Secret Long-Press for Super Admin
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    superAdminPinInput = ""
                                    showSuperAdminDialog = true
                                }
                            )
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "ব্যবসার খাতা",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ব্যবসার খাতা",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = if (isDemoMode) "ডেমো মোড সক্রিয়" else userDisplayLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    TextButton(
                        onClick = onSignOutOrExitDemo,
                        modifier = Modifier.testTag("exit_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "সাইন আউট",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isDemoMode) "বাইরে যান" else "সাইন আউট")
                    }
                }

                // Quick Select Existing Shops (great for testing Active / Expiring / Expired!)
                if (availableShops.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "দ্রুত দোকান বাছাই করুন (ট্যাপ করে কোড ভরুন):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableShops.forEach { shop ->
                                    val status = shop.subscriptionStatus()
                                    val badge = when (status) {
                                        SubscriptionStatus.ACTIVE -> "সক্রিয়"
                                        SubscriptionStatus.EXPIRING_SOON -> "মেয়াদ শেষের পথে"
                                        SubscriptionStatus.LOCKED_EXPIRED -> "লক/মেয়াদোত্তীর্ণ"
                                    }
                                    AssistChip(
                                        onClick = {
                                            shopCode = shop.shopCode
                                            pin = if (selectedRole == UserRole.ADMIN) shop.adminPin else shop.staffPin
                                        },
                                        label = {
                                            Text(
                                                text = "${shop.shopCode} • $badge",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Shop Login Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "দোকান বা স্টাফ লগইন",
                            style = MaterialTheme.typography.titleLarge
                        )

                        // Role toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = selectedRole == UserRole.ADMIN,
                                onClick = {
                                    selectedRole = UserRole.ADMIN
                                    if (pin == "1111" || pin.isBlank()) pin = "1234"
                                },
                                label = { Text("দোকানের মালিক") },
                                leadingIcon = {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("role_admin_chip")
                            )
                            FilterChip(
                                selected = selectedRole == UserRole.STAFF,
                                onClick = {
                                    selectedRole = UserRole.STAFF
                                    if (pin == "1234" || pin.isBlank()) pin = "1111"
                                },
                                label = { Text("স্টাফ লগইন") },
                                leadingIcon = {
                                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("role_staff_chip")
                            )
                        }

                        OutlinedTextField(
                            value = shopCode,
                            onValueChange = { shopCode = it.uppercase() },
                            label = { Text("দোকান কোড (যেমন: SHOP-1024)") },
                            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = CodeFontFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_code_input")
                        )

                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it },
                            label = {
                                Text(
                                    if (selectedRole == UserRole.ADMIN) "দোকান মালিক পিন (ডিফল্ট: ১২৩৪)"
                                    else "স্টাফ জয়েন্ট পিন (ডিফল্ট: ১১১১)"
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { pinVisible = !pinVisible }) {
                                    Icon(
                                        imageVector = if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "পিন দেখুন"
                                    )
                                }
                            },
                            visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_pin_input")
                        )

                        AnimatedVisibility(visible = selectedRole == UserRole.STAFF) {
                            OutlinedTextField(
                                value = staffDeviceName,
                                onValueChange = { staffDeviceName = it },
                                label = { Text("স্টাফ / ফোনের নাম (যেমন: কাউন্টার-১, মাঠকর্মী)") },
                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_device_name_input")
                            )
                        }

                        Button(
                            onClick = {
                                onLoginToShop(shopCode, pin, selectedRole, staffDeviceName)
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("shop_login_submit_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selectedRole == UserRole.ADMIN) "মালিক হিসেবে প্রবেশ করুন" else "স্টাফ হিসেবে প্রবেশ করুন",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Subtle Protected Developer / Super Admin Entry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            superAdminPinInput = ""
                            showSuperAdminDialog = true
                        },
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small
                            )
                            .testTag("super_admin_trigger_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "সুপার অ্যাডমিন প্যানেল",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "সুপার অ্যাডমিন (সফটওয়্যার মালিক)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showSuperAdminDialog) {
        AlertDialog(
            onDismissRequest = { showSuperAdminDialog = false },
            title = { Text("সুপার অ্যাডমিন প্যানেল") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "সফটওয়্যার মালিক / ডেভেলপার মাস্টার পিন দিন (ডেমো পিন: ৯৯৯৯)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = superAdminPinInput,
                        onValueChange = { superAdminPinInput = it },
                        label = { Text("মাস্টার পিন") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_admin_pin_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onVerifySuperAdminPin(superAdminPinInput)) {
                            showSuperAdminDialog = false
                        }
                    },
                    modifier = Modifier.testTag("super_admin_pin_confirm")
                ) {
                    Text("প্রবেশ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSuperAdminDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
