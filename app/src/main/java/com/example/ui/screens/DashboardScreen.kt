package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Customer
import com.example.model.DashboardSummary
import com.example.model.Shop
import com.example.model.UserRole
import com.example.model.Voucher
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CashBlue
import com.example.ui.theme.CashBlueBg
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.CrimsonDueBg
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.BanglaFormat
import com.example.util.IntentActions
import com.example.util.ReceiptPrinter

@Composable
fun DashboardScreen(
    shop: Shop,
    role: UserRole,
    summary: DashboardSummary,
    customers: List<Customer>,
    dueTodayCustomers: List<Customer>,
    recentVouchers: List<Voucher>,
    onOpenNewVoucher: (prefillCustomerId: String?) -> Unit,
    onOpenProducts: () -> Unit,
    onOpenExpenses: () -> Unit,
    onSelectCustomer: (Customer) -> Unit,
    onDeleteVoucher: (Voucher) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val searchResults = remember(searchQuery, customers) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else {
            val qAscii = BanglaFormat.toAsciiDigits(q).lowercase()
            customers.filter { c ->
                c.customerCode.lowercase().contains(qAscii) ||
                    c.name.lowercase().contains(q.lowercase()) ||
                    c.phone.lowercase().contains(qAscii)
            }.take(6)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Quick Search Bar by 1-to-4 Digit Customer ID, Name, or Phone
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("আইডি (যেমন: ১০১, ১২৩০), নাম বা মোবাইল দিয়ে খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "খুঁজুন") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "পরিষ্কার করুন")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_search_input")
            )
        }

        // Quick Search Results
        if (searchQuery.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "খোঁজার ফলাফল (${BanglaFormat.toBanglaDigits(searchResults.size)}টি)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (searchResults.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "এই আইডি/নামে কোনো কাস্টমার নেই",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                TextButton(onClick = {
                                    val codeGuess = BanglaFormat.toAsciiDigits(searchQuery).filter { it.isDigit() }
                                    onOpenNewVoucher(codeGuess.ifBlank { null })
                                }) {
                                    Text("+ নতুন যোগ করুন")
                                }
                            }
                        } else {
                            searchResults.forEach { customer ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onSelectCustomer(customer) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${BanglaFormat.toBanglaDigits(customer.customerCode)} • ${customer.name}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = BanglaFormat.toBanglaDigits(customer.phone),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = BanglaFormat.formatTaka(customer.totalDue),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (customer.totalDue > 0) CrimsonDue else SuccessGreen
                                        )
                                        TextButton(
                                            onClick = { onOpenNewVoucher(customer.customerCode) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("+ মেমো", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Prominent Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onOpenNewVoucher(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("dashboard_new_voucher_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "+ কাস্টমার ও নতুন মেমো",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenProducts,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_products_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ পণ্য তালিকা", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenExpenses,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_expenses_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.Wallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ দৈনিক খরচ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 3. 6 Summary Cards in 2-column grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = "মোট বকেয়া",
                        amount = summary.totalDue,
                        containerColor = CrimsonDueBg,
                        accentColor = CrimsonDue,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "আজকের বাকি",
                        amount = summary.todayCredit,
                        containerColor = AmberContainer,
                        accentColor = OnAmberContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = "আজকের নগদ বিক্রি",
                        amount = summary.todayCashSales,
                        containerColor = SuccessGreenBg,
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "আজকের আদায়",
                        amount = summary.todayCollection,
                        containerColor = CashBlueBg,
                        accentColor = CashBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = "আজকের খরচ",
                        amount = summary.todayExpenses,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "হাতে নগদ",
                        amount = summary.netCashInHand,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Priority Alert Box: "আজ যাদের টাকা দেওয়ার কথা"
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AmberContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, AmberContainer),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AmberContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "আজকের তাগাদা",
                                tint = OnAmberContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "আজ যাদের টাকা দেওয়ার কথা (${BanglaFormat.toBanglaDigits(dueTodayCustomers.size)} জন)",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnAmberContainer
                            )
                            Text(
                                text = "১-ট্যাপে কল, WhatsApp বা SMS তাগাদা পাঠান",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnAmberContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    if (dueTodayCustomers.isEmpty()) {
                        Text(
                            text = "আজ নির্ধারিত তারিখের কোনো বকেয়া তাগাদা নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnAmberContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        dueTodayCustomers.forEach { customer ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clickable { onSelectCustomer(customer) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${BanglaFormat.toBanglaDigits(customer.customerCode)} • ${customer.name}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = BanglaFormat.toBanglaDigits(customer.phone),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = BanglaFormat.formatTaka(customer.totalDue),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CrimsonDue
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { IntentActions.dialPhone(context, customer.phone) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = "কল", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("কল", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val msg = IntentActions.buildDueReminderMessage(shop, customer)
                                                IntentActions.sendWhatsApp(context, customer.phone, msg)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val msg = IntentActions.buildDueReminderMessage(shop, customer)
                                                IntentActions.sendSms(context, customer.phone, msg)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Sms, contentDescription = "SMS", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("SMS", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Vouchers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("সাম্প্রতিক মেমো ও লেনদেন", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${BanglaFormat.toBanglaDigits(recentVouchers.size)}টি",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (recentVouchers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_khata_1797256372713),
                            contentDescription = "খালি খাতা",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(120.dp, 90.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                        Text("এখনো কোনো মেমো তৈরি হয়নি", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "উপরের '+ কাস্টমার ও নতুন মেমো' বাটনে চাপ দিয়ে বিক্রি বা বাকি হিসাব শুরু করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentVouchers.take(15), key = { it.id }) { voucher ->
                VoucherRowCard(
                    shop = shop,
                    voucher = voucher,
                    canDelete = role == UserRole.ADMIN,
                    onDelete = { onDeleteVoucher(voucher) }
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    amount: Long,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor.copy(alpha = 0.88f)
            )
            Text(
                text = BanglaFormat.formatTaka(amount),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VoucherRowCard(
    shop: Shop,
    voucher: Voucher,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (voucher.purchaseTotal > 0) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${voucher.customerName} (#${BanglaFormat.toBanglaDigits(voucher.customerCode)})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "মেমো: ${BanglaFormat.toBanglaDigits(voucher.voucherNo)} • ${BanglaFormat.formatDateTimeReadable(voucher.dateEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "মেমো মুছুন",
                            tint = CrimsonDue
                        )
                    }
                }
            }

            if (voucher.items.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    voucher.items.take(4).forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = "${BanglaFormat.toBanglaDigits(item.qty)} ${item.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = BanglaFormat.formatTaka(item.lineTotal),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                    if (voucher.items.size > 4) {
                        Text(
                            text = "...আরও ${BanglaFormat.toBanglaDigits(voucher.items.size - 4)}টি পণ্য",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (voucher.itemsSummary.isNotBlank()) {
                Text(
                    text = voucher.itemsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "মোট: ${BanglaFormat.formatTaka(voucher.grandTotal)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "জমা: ${BanglaFormat.formatTaka(voucher.paidAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "বাকি: ${BanglaFormat.formatTaka(voucher.newDue)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (voucher.newDue > 0) CrimsonDue else SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "এন্ট্রি: ${voucher.createdByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(
                        onClick = { ReceiptPrinter.printVoucherReceipt(context, shop, voucher) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("print_voucher_button_${voucher.voucherNo}")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("প্রিন্ট", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            val msg = IntentActions.buildVoucherReceiptMessage(shop, voucher)
                            IntentActions.sendWhatsApp(context, voucher.customerPhone, msg)
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("WhatsApp", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            val msg = IntentActions.buildVoucherReceiptMessage(shop, voucher)
                            IntentActions.sendSms(context, voucher.customerPhone, msg)
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("SMS", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
