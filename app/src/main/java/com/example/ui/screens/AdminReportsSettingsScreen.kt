package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BusinessType
import com.example.model.MonthlyReportSummary
import com.example.model.Shop
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.BanglaFormat
import com.example.util.IntentActions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsSettingsScreen(
    shop: Shop,
    report: MonthlyReportSummary,
    onUpdateShopProfile: (shopName: String, businessType: BusinessType, ownerPhone: String) -> Unit,
    onUpdatePins: (adminPin: String, staffPin: String) -> Unit
) {
    val context = LocalContext.current
    var shopNameInput by remember(shop.shopName) { mutableStateOf(shop.shopName) }
    var businessTypeInput by remember(shop.businessType) { mutableStateOf(shop.businessTypeEnum()) }
    var ownerPhoneInput by remember(shop.ownerPhone) { mutableStateOf(shop.ownerPhone) }
    var adminPinInput by remember(shop.adminPin) { mutableStateOf(shop.adminPin) }
    var staffPinInput by remember(shop.staffPin) { mutableStateOf(shop.staffPin) }

    val inviteMessage = remember(shop) { IntentActions.buildStaffInviteMessage(shop) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Shop Name & Business Profile (Editable by Shop Admin)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("দোকানের নাম ও তথ্য পরিবর্তন", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "দোকান কোড: ${shop.shopCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = shopNameInput,
                        onValueChange = { shopNameInput = it },
                        label = { Text("দোকানের নাম*") },
                        placeholder = { Text("যেমন: বিসমিল্লাহ এন্টারপ্রাইজ") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_edit_shop_name_input")
                    )

                    Text("ব্যবসার ধরন", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BusinessType.entries.forEach { type ->
                            FilterChip(
                                selected = businessTypeInput == type,
                                onClick = { businessTypeInput = type },
                                label = { Text(type.labelBn) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ownerPhoneInput,
                        onValueChange = { ownerPhoneInput = it },
                        label = { Text("মালিকের মোবাইল নম্বর") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_edit_owner_phone_input")
                    )

                    Button(
                        onClick = { onUpdateShopProfile(shopNameInput, businessTypeInput, ownerPhoneInput) },
                        enabled = shopNameInput.isNotBlank(),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_shop_profile_button")
                    ) {
                        Text("দোকানের তথ্য সংরক্ষণ করুন")
                    }
                }
            }
        }

        // 1. Monthly Profit & Business Report (Admin Only)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("মাসিক ব্যবসা ও নিট লাভ রিপোর্ট", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "চলতি মাস (${BanglaFormat.toBanglaDigits(report.monthKey)}) • ${BanglaFormat.toBanglaDigits(report.voucherCount)}টি মেমো",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider()
                    ReportRow("মোট বিক্রি (নগদ + বাকি)", BanglaFormat.formatTaka(report.totalSales))
                    ReportRow("মোট নগদ আদায়", BanglaFormat.formatTaka(report.totalCashCollected), SuccessGreen)
                    ReportRow("নতুন বাকি যোগ", BanglaFormat.formatTaka(report.totalCreditAdded), CrimsonDue)
                    ReportRow("বিক্রিত পণ্যের ক্রয়মূল্য", BanglaFormat.formatTaka(report.totalCostOfGoods))
                    ReportRow("মোট দৈনিক খরচ", BanglaFormat.formatTaka(report.totalExpenses), CrimsonDue)
                    HorizontalDivider()

                    Surface(
                        color = if (report.netProfit >= 0) SuccessGreenBg else MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "চলতি মাসের নিট লাভ",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (report.netProfit >= 0) SuccessGreen else CrimsonDue
                            )
                            Text(
                                text = BanglaFormat.formatTaka(report.netProfit),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (report.netProfit >= 0) SuccessGreen else CrimsonDue
                            )
                        }
                    }
                }
            }
        }

        // 2. 1-Tap WhatsApp Staff Invite Link (?shop=SHOP-1024)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("৩-৪টি স্টাফ ফোন যুক্ত করুন", style = MaterialTheme.typography.titleMedium)
                    }

                    Text(
                        text = "আপনার দোকানের কর্মচারীদের ফোনে রিয়েল-টাইম হিসাব সিঙ্ক করতে ১-ট্যাপে WhatsApp আমন্ত্রণ পাঠান। লিংক: ?shop=${shop.shopCode}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "দোকান কোড: ${shop.shopCode}  •  স্টাফ পিন: ${BanglaFormat.toBanglaDigits(shop.staffPin)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = CodeFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { IntentActions.sendWhatsApp(context, "", inviteMessage) },
                            modifier = Modifier.weight(1f).testTag("whatsapp_staff_invite_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp ইনভাইট")
                        }
                        OutlinedButton(
                            onClick = { IntentActions.copyText(context, inviteMessage, "স্টাফ ইনভাইট লিংক কপি হয়েছে") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("কপি করুন")
                        }
                    }

                    if (shop.connectedDevices.isNotEmpty()) {
                        Text(
                            text = "যুক্ত ডিভাইসসমূহ: ${shop.connectedDevices.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Manage Shop Admin & Staff Joint PINs
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("মালিক ও স্টাফ পিন পরিবর্তন", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = adminPinInput,
                            onValueChange = { adminPinInput = it },
                            label = { Text("মালিক পিন") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = staffPinInput,
                            onValueChange = { staffPinInput = it },
                            label = { Text("স্টাফ জয়েন্ট পিন") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { onUpdatePins(adminPinInput, staffPinInput) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("পিন আপডেট করুন")
                    }
                }
            }
        }

        // 4. Subscription Info
        item {
            val daysLeft = BanglaFormat.daysRemainingUntil(shop.expiryEpochMs)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("সাবস্ক্রিপশন তথ্য", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "মেয়াদ শেষ: ${BanglaFormat.formatDateReadable(shop.expiryEpochMs)} (${BanglaFormat.toBanglaDigits(daysLeft.coerceAtLeast(0))} দিন বাকি)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "মাসিক ফি: ${BanglaFormat.formatTaka(shop.monthlyFee)} • সহায়তা: ${BanglaFormat.toBanglaDigits(shop.devPhone)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}
