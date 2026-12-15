package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.model.Customer
import com.example.model.Shop
import com.example.model.UserRole
import com.example.model.Voucher
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.CrimsonDueBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.BanglaFormat
import com.example.util.IntentActions

@Composable
fun CustomersAndLedgerScreen(
    shop: Shop,
    role: UserRole,
    customers: List<Customer>,
    vouchers: List<Voucher>,
    selectedCustomerId: String?,
    onSelectCustomer: (Customer?) -> Unit,
    onOpenNewVoucherForCustomer: (String) -> Unit,
    onCollectPayment: (Customer, Long, String) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onDeleteVoucher: (Voucher) -> Unit
) {
    val selectedCustomer = remember(selectedCustomerId, customers) {
        customers.firstOrNull { it.id == selectedCustomerId }
    }

    if (selectedCustomer != null) {
        BackHandler { onSelectCustomer(null) }
        CustomerLedgerDetailView(
            shop = shop,
            role = role,
            customer = selectedCustomer,
            customerVouchers = vouchers.filter { it.customerId == selectedCustomer.id || it.customerCode == selectedCustomer.customerCode },
            onBack = { onSelectCustomer(null) },
            onOpenNewVoucher = { onOpenNewVoucherForCustomer(selectedCustomer.customerCode) },
            onCollectPayment = { amount, note -> onCollectPayment(selectedCustomer, amount, note) },
            onDeleteCustomer = {
                onDeleteCustomer(selectedCustomer.id)
                onSelectCustomer(null)
            },
            onDeleteVoucher = onDeleteVoucher
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, DUE_ONLY, TODAY_DUE

    val startOfToday = remember { BanglaFormat.startOfTodayEpoch() }
    val endOfToday = remember { BanglaFormat.endOfTodayEpoch() }

    val filteredCustomers = remember(customers, searchQuery, filterMode) {
        val qAscii = BanglaFormat.toAsciiDigits(searchQuery.trim()).lowercase()
        val qRaw = searchQuery.trim().lowercase()
        customers.filter { c ->
            val matchesSearch = qRaw.isBlank() ||
                c.customerCode.lowercase().contains(qAscii) ||
                c.name.lowercase().contains(qRaw) ||
                c.phone.lowercase().contains(qAscii)
            val matchesFilter = when (filterMode) {
                "DUE_ONLY" -> c.totalDue > 0L
                "TODAY_DUE" -> c.isDueToday(startOfToday, endOfToday)
                else -> true
            }
            matchesSearch && matchesFilter
        }.sortedByDescending { it.totalDue }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("কাস্টমার ও বাকি খাতা", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "মোট কাস্টমার: ${BanglaFormat.toBanglaDigits(customers.size)} জন • মোট বকেয়া: ${BanglaFormat.formatTaka(customers.sumOf { it.totalDue })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onOpenNewVoucherForCustomer("") },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("customers_add_new_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("আইডি, নাম বা মোবাইল নম্বর লিখুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterMode == "ALL",
                    onClick = { filterMode = "ALL" },
                    label = { Text("সবাই (${BanglaFormat.toBanglaDigits(customers.size)})") }
                )
                FilterChip(
                    selected = filterMode == "DUE_ONLY",
                    onClick = { filterMode = "DUE_ONLY" },
                    label = { Text("বাকি আছে (${BanglaFormat.toBanglaDigits(customers.count { it.totalDue > 0 })})") }
                )
                FilterChip(
                    selected = filterMode == "TODAY_DUE",
                    onClick = { filterMode = "TODAY_DUE" },
                    label = { Text("আজকের তাগাদা") }
                )
            }
        }

        if (filteredCustomers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("কোনো কাস্টমার পাওয়া যায়নি", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        } else {
            items(filteredCustomers, key = { it.id }) { customer ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCustomer(customer) }
                        .testTag("customer_card_${customer.customerCode}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${BanglaFormat.toBanglaDigits(customer.customerCode)} • ${customer.name}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${BanglaFormat.toBanglaDigits(customer.phone)} • ${customer.address.ifBlank { "ঠিকানা নেই" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            customer.promiseDateEpochMs?.let { promise ->
                                if (customer.totalDue > 0L) {
                                    Text(
                                        text = "পরিশোধের তারিখ: ${BanglaFormat.formatDateNumeric(promise)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BanglaFormat.formatTaka(customer.totalDue),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (customer.totalDue > 0) CrimsonDue else SuccessGreen
                            )
                            Text(
                                text = if (customer.totalDue > 0) "বকেয়া" else "পরিশোধিত",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (customer.totalDue > 0) CrimsonDue else SuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerLedgerDetailView(
    shop: Shop,
    role: UserRole,
    customer: Customer,
    customerVouchers: List<Voucher>,
    onBack: () -> Unit,
    onOpenNewVoucher: () -> Unit,
    onCollectPayment: (Long, String) -> Unit,
    onDeleteCustomer: () -> Unit,
    onDeleteVoucher: (Voucher) -> Unit
) {
    val context = LocalContext.current
    var showPaymentDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                    Column {
                        Text(
                            text = "${customer.name} (#${BanglaFormat.toBanglaDigits(customer.customerCode)})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${BanglaFormat.toBanglaDigits(customer.phone)} • ${customer.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (role == UserRole.ADMIN) {
                    IconButton(onClick = onDeleteCustomer) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "কাস্টমার মুছুন", tint = CrimsonDue)
                    }
                }
            }
        }

        item {
            Surface(
                color = if (customer.totalDue > 0) CrimsonDueBg else SuccessGreenBg,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "মোট বকেয়া ব্যালেন্স",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (customer.totalDue > 0) CrimsonDue else SuccessGreen
                        )
                        Text(
                            text = BanglaFormat.formatTaka(customer.totalDue),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (customer.totalDue > 0) CrimsonDue else SuccessGreen
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (customer.totalDue > 0) {
                            Button(onClick = { showPaymentDialog = true }) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("জমা নিন")
                            }
                        }
                        OutlinedButton(onClick = onOpenNewVoucher) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("মেমো")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { IntentActions.dialPhone(context, customer.phone) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কল")
                }
                OutlinedButton(
                    onClick = {
                        val msg = IntentActions.buildDueReminderMessage(shop, customer)
                        IntentActions.sendWhatsApp(context, customer.phone, msg)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp")
                }
                OutlinedButton(
                    onClick = {
                        val msg = IntentActions.buildDueReminderMessage(shop, customer)
                        IntentActions.sendSms(context, customer.phone, msg)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SMS")
                }
            }
        }

        item {
            Text(
                text = "লেনদেন ও মেমো ইতিহাস (${BanglaFormat.toBanglaDigits(customerVouchers.size)}টি)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(customerVouchers, key = { it.id }) { voucher ->
            VoucherRowCard(
                shop = shop,
                voucher = voucher,
                canDelete = role == UserRole.ADMIN,
                onDelete = { onDeleteVoucher(voucher) }
            )
        }
    }

    if (showPaymentDialog) {
        var amountInput by remember { mutableStateOf(customer.totalDue.toString()) }
        var noteInput by remember { mutableStateOf("বকেয়া আদায়") }
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("বকেয়া টাকা জমা নিন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${customer.name} • বর্তমান বকেয়া: ${BanglaFormat.formatTaka(customer.totalDue)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("জমার পরিমাণ (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("বিবরণ / নোট") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = BanglaFormat.parseLongFlexible(amountInput, 0L)
                    if (amt > 0L) {
                        onCollectPayment(amt, noteInput)
                        showPaymentDialog = false
                    }
                }) {
                    Text("জমা সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("বাতিল") }
            }
        )
    }
}
