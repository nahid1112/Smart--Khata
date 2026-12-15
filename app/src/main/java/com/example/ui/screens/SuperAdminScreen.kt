package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.model.BusinessType
import com.example.model.DeveloperConfig
import com.example.model.Shop
import com.example.model.SubscriptionStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.CrimsonDueBg
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.BanglaFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperAdminScreen(
    shopsState: UiState<List<Shop>>,
    developerConfig: DeveloperConfig,
    onCreateShop: (
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String,
        shopCode: String,
        adminPin: String,
        staffPin: String,
        monthlyFee: Long,
        expiryDays: Long
    ) -> Unit,
    onExtend30Days: (String) -> Unit,
    onToggleSuspended: (String, Boolean) -> Unit,
    onUpdateDeveloperConfig: (pin: String, phone: String, paymentInfo: String) -> Unit,
    onOpenShopPreview: (Shop) -> Unit,
    onBackToLogin: () -> Unit
) {
    BackHandler { onBackToLogin() }

    var showCreateShopDialog by rememberSaveable { mutableStateOf(false) }
    var showDevSettingsDialog by rememberSaveable { mutableStateOf(false) }

    val shops = (shopsState as? UiState.Success)?.data.orEmpty()
    val activeCount = shops.count { it.subscriptionStatus() == SubscriptionStatus.ACTIVE }
    val expiringCount = shops.count { it.subscriptionStatus() == SubscriptionStatus.EXPIRING_SOON }
    val lockedCount = shops.count { it.subscriptionStatus() == SubscriptionStatus.LOCKED_EXPIRED }
    val expectedMonthlyRevenue = shops.filter { !it.isLocked() }.sumOf { it.monthlyFee }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("সুপার অ্যাডমিন প্যানেল", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "সফটওয়্যার মালিক ও ক্লায়েন্ট সাবস্ক্রিপশন কন্ট্রোল",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToLogin,
                        modifier = Modifier.testTag("super_admin_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDevSettingsDialog = true },
                        modifier = Modifier.testTag("dev_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "ডেভেলপার পেমেন্ট সেটিংস")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateShopDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_shop_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AddBusiness, contentDescription = "নতুন দোকান")
                    Spacer(Modifier.width(8.dp))
                    Text("নতুন দোকান", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Summary KPI Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatCard(
                        label = "মোট দোকান",
                        value = BanglaFormat.toBanglaDigits(shops.size),
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        label = "সক্রিয়",
                        value = BanglaFormat.toBanglaDigits(activeCount),
                        containerColor = SuccessGreenBg,
                        valueColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        label = "প্রায় শেষ",
                        value = BanglaFormat.toBanglaDigits(expiringCount),
                        containerColor = AmberContainer,
                        valueColor = OnAmberContainer,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        label = "বন্ধ/লক",
                        value = BanglaFormat.toBanglaDigits(lockedCount),
                        containerColor = CrimsonDueBg,
                        valueColor = CrimsonDue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                // Monthly revenue + Dev payment summary card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "মাসিক সম্ভাব্য সাবস্ক্রিপশন আয়",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = BanglaFormat.formatTaka(expectedMonthlyRevenue),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(onClick = { showDevSettingsDialog = true }) {
                                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("পেমেন্ট তথ্য")
                            }
                        }
                        Text(
                            text = "ডেভেলপার যোগাযোগ: ${BanglaFormat.toBanglaDigits(developerConfig.devPhone)} • ${developerConfig.devPaymentInfo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = "ক্লায়েন্ট দোকান ব্যবস্থাপনা (${BanglaFormat.toBanglaDigits(shops.size)}টি)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (shops.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "কোনো ক্লায়েন্ট দোকান তৈরি করা হয়নি",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "নিচের 'নতুন দোকান' বাটনে চাপ দিয়ে প্রথম ক্লায়েন্ট দোকান যোগ করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(shops, key = { it.id }) { shop ->
                    ClientShopControlCard(
                        shop = shop,
                        onExtend30Days = { onExtend30Days(shop.id) },
                        onToggleSuspended = { onToggleSuspended(shop.id, !shop.suspended) },
                        onOpenShop = { onOpenShopPreview(shop) }
                    )
                }
            }
        }
    }

    if (showCreateShopDialog) {
        CreateClientShopDialog(
            suggestedCode = "SHOP-${(1050 + shops.size * 111)}",
            onDismiss = { showCreateShopDialog = false },
            onCreate = { name, type, phone, code, adminPin, staffPin, fee, days ->
                onCreateShop(name, type, phone, code, adminPin, staffPin, fee, days)
                showCreateShopDialog = false
            }
        )
    }

    if (showDevSettingsDialog) {
        DeveloperSettingsDialog(
            config = developerConfig,
            onDismiss = { showDevSettingsDialog = false },
            onSave = { pin, phone, info ->
                onUpdateDeveloperConfig(pin, phone, info)
                showDevSettingsDialog = false
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = valueColor)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = valueColor.copy(alpha = 0.85f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientShopControlCard(
    shop: Shop,
    onExtend30Days: () -> Unit,
    onToggleSuspended: () -> Unit,
    onOpenShop: () -> Unit
) {
    val status = shop.subscriptionStatus()
    val daysLeft = BanglaFormat.daysRemainingUntil(shop.expiryEpochMs)
    val (badgeBg, badgeText, badgeLabel) = when (status) {
        SubscriptionStatus.ACTIVE -> Triple(SuccessGreenBg, SuccessGreen, "সক্রিয় (${BanglaFormat.toBanglaDigits(daysLeft)} দিন বাকি)")
        SubscriptionStatus.EXPIRING_SOON -> Triple(AmberContainer, OnAmberContainer, "মেয়াদ প্রায় শেষ (${BanglaFormat.toBanglaDigits(daysLeft.coerceAtLeast(0))} দিন)")
        SubscriptionStatus.LOCKED_EXPIRED -> Triple(
            CrimsonDueBg,
            CrimsonDue,
            if (shop.suspended) "সাময়িক বন্ধ" else "বন্ধ / মেয়াদোত্তীর্ণ"
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = shop.shopName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${shop.businessTypeEnum().labelBn} • কোড: ${shop.shopCode}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = CodeFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "মালিকের ফোন: ${BanglaFormat.toBanglaDigits(shop.ownerPhone)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "মাসিক ফি: ${BanglaFormat.formatTaka(shop.monthlyFee)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "মেয়াদ শেষ: ${BanglaFormat.formatDateNumeric(shop.expiryEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "মালিক পিন: ${BanglaFormat.toBanglaDigits(shop.adminPin)} | স্টাফ: ${BanglaFormat.toBanglaDigits(shop.staffPin)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExtend30Days,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("extend_30_${shop.shopCode}")
                ) {
                    Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+ ১ মাস মেয়াদ বাড়ান", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onToggleSuspended,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (shop.suspended) SuccessGreen else CrimsonDue
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("suspend_toggle_${shop.shopCode}")
                ) {
                    Icon(
                        imageVector = if (shop.suspended) Icons.Default.CheckCircle else Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (shop.suspended) "সক্রিয় করুন" else "সাময়িক বন্ধ করুন",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                TextButton(
                    onClick = onOpenShop,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("প্রবেশ", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateClientShopDialog(
    suggestedCode: String,
    onDismiss: () -> Unit,
    onCreate: (
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String,
        shopCode: String,
        adminPin: String,
        staffPin: String,
        monthlyFee: Long,
        expiryDays: Long
    ) -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var businessType by remember { mutableStateOf(BusinessType.GROCERY) }
    var ownerPhone by remember { mutableStateOf("") }
    var shopCode by remember { mutableStateOf(suggestedCode) }
    var adminPin by remember { mutableStateOf("1234") }
    var staffPin by remember { mutableStateOf("1111") }
    var monthlyFee by remember { mutableStateOf("500") }
    var expiryDays by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ক্লায়েন্ট দোকান যোগ করুন") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("দোকানের নাম*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_shop_name_input")
                )

                Text("ব্যবসার ধরন:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BusinessType.entries.forEach { type ->
                        FilterChip(
                            selected = businessType == type,
                            onClick = { businessType = type },
                            label = { Text(type.labelBn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = ownerPhone,
                    onValueChange = { ownerPhone = it },
                    label = { Text("মালিকের মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shopCode,
                    onValueChange = { shopCode = it.uppercase() },
                    label = { Text("দোকান কোড (যেমন: SHOP-1050)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_shop_code_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adminPin,
                        onValueChange = { adminPin = it },
                        label = { Text("মালিক পিন") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = staffPin,
                        onValueChange = { staffPin = it },
                        label = { Text("স্টাফ পিন") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyFee,
                        onValueChange = { monthlyFee = it },
                        label = { Text("মাসিক ফি (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiryDays,
                        onValueChange = { expiryDays = it },
                        label = { Text("মেয়াদ (দিন)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (shopName.isNotBlank() && shopCode.isNotBlank()) {
                        onCreate(
                            shopName,
                            businessType,
                            ownerPhone,
                            shopCode,
                            adminPin.ifBlank { "1234" },
                            staffPin.ifBlank { "1111" },
                            BanglaFormat.parseLongFlexible(monthlyFee, 500L),
                            BanglaFormat.parseLongFlexible(expiryDays, 30L).coerceAtLeast(1L)
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_create_shop_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("তৈরি করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun DeveloperSettingsDialog(
    config: DeveloperConfig,
    onDismiss: () -> Unit,
    onSave: (pin: String, phone: String, paymentInfo: String) -> Unit
) {
    var pin by remember { mutableStateOf(config.superAdminPin) }
    var phone by remember { mutableStateOf(config.devPhone) }
    var paymentInfo by remember { mutableStateOf(config.devPaymentInfo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ডেভেলপার যোগাযোগ ও পেমেন্ট সেটিংস") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("ডেভেলপার ফোন নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentInfo,
                    onValueChange = { paymentInfo = it },
                    label = { Text("বিকাশ / নগদ পেমেন্ট তথ্য") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("সুপার অ্যাডমিন পিন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(pin, phone, paymentInfo) }) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
