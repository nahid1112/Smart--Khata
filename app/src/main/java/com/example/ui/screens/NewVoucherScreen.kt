package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Customer
import com.example.model.Product
import com.example.model.Shop
import com.example.model.Voucher
import com.example.model.VoucherLineItem
import com.example.model.VoucherType
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonDue
import com.example.ui.theme.CrimsonDueBg
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.BanglaFormat
import com.example.util.IntentActions
import com.example.util.ReceiptPrinter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewVoucherScreen(
    shop: Shop,
    customers: List<Customer>,
    products: List<Product>,
    prefillCustomerId: String?,
    isBusy: Boolean,
    lastSavedVoucher: Voucher?,
    onClearSavedVoucher: () -> Unit,
    onSaveVoucher: (
        existingCustomer: Customer?,
        customerCode: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        openingOldDue: Long,
        promiseDateEpochMs: Long?,
        voucherType: VoucherType,
        items: List<VoucherLineItem>,
        paidAmount: Long,
        note: String
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val oneDayMs = 86_400_000L

    var customerIdInput by rememberSaveable { mutableStateOf(prefillCustomerId.orEmpty()) }
    val normalizedId = remember(customerIdInput) { BanglaFormat.normalizeCustomerCode(customerIdInput) }

    // Smart Auto-Detect existing customer by ID!
    val matchedCustomer = remember(normalizedId, customers) {
        if (normalizedId.isBlank()) null
        else customers.firstOrNull { it.customerCode == normalizedId }
    }

    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var customerAddress by rememberSaveable { mutableStateOf("") }
    var openingOldDueInput by rememberSaveable { mutableStateOf("") }
    var lastAutoFilledId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(matchedCustomer, normalizedId) {
        if (matchedCustomer != null) {
            if (lastAutoFilledId != matchedCustomer.id) {
                customerName = matchedCustomer.name
                customerPhone = matchedCustomer.phone
                customerAddress = matchedCustomer.address
                openingOldDueInput = ""
                lastAutoFilledId = matchedCustomer.id
            }
        } else if (lastAutoFilledId != null) {
            customerName = ""
            customerPhone = ""
            customerAddress = ""
            lastAutoFilledId = null
        }
    }

    // Cart items
    val lineItems = remember { mutableStateListOf<VoucherLineItem>() }
    var customItemName by remember { mutableStateOf("") }
    var customItemQty by remember { mutableStateOf("1") }
    var customItemPrice by remember { mutableStateOf("") }
    var showCustomItemBox by remember { mutableStateOf(false) }
    var productSearch by remember { mutableStateOf("") }

    var paidAmountInput by rememberSaveable { mutableStateOf("") }
    var noteInput by rememberSaveable { mutableStateOf("") }
    var promiseChoice by rememberSaveable { mutableStateOf("NONE") } // NONE, TODAY, TOMORROW, THREE_DAYS, SEVEN_DAYS

    val previousDueAmount = matchedCustomer?.totalDue ?: BanglaFormat.parseLongFlexible(openingOldDueInput, 0L)
    val purchaseTotal = lineItems.sumOf { it.lineTotal }
    val grandTotal = previousDueAmount + purchaseTotal
    val paidAmount = BanglaFormat.parseLongFlexible(paidAmountInput, 0L)
    val newRemainingDue = (grandTotal - paidAmount).coerceAtLeast(0L)

    val filteredProducts = remember(productSearch, products) {
        val q = productSearch.trim().lowercase()
        if (q.isBlank()) products else products.filter { it.name.lowercase().contains(q) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("নতুন কাস্টমার ও কেনাকাটা / ভাউচার", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = shop.shopName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voucher_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION A: Customer ID & Smart Auto-Detect
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "১. কাস্টমারের তথ্য ও আইডি",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = customerIdInput,
                        onValueChange = { customerIdInput = it },
                        label = { Text("কাস্টমার আইডি নম্বর (যেমন: ১০১ বা ১২৩০)*") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_customer_id_input")
                    )

                    // Quick ID suggestions
                    if (customers.isNotEmpty() && matchedCustomer == null) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customers.take(6), key = { it.id }) { c ->
                                AssistChip(
                                    onClick = { customerIdInput = c.customerCode },
                                    label = {
                                        Text(
                                            text = "#${BanglaFormat.toBanglaDigits(c.customerCode)} ${c.name}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Highlighted Old Due Box if existing customer detected!
                    AnimatedVisibility(visible = matchedCustomer != null) {
                        matchedCustomer?.let { existing ->
                            Surface(
                                color = CrimsonDueBg,
                                border = BorderStroke(1.dp, CrimsonDue.copy(alpha = 0.4f)),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("previous_due_highlight_box")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = CrimsonDue
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "পুরাতন কাস্টমার শনাক্ত হয়েছে!",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CrimsonDue
                                            )
                                            Text(
                                                text = "পুরাতন বকেয়া (Previous Due): ${BanglaFormat.formatTaka(existing.totalDue)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CrimsonDue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("কাস্টমারের নাম*") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_customer_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("মোবাইল নম্বর") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voucher_customer_phone_input")
                        )
                        OutlinedTextField(
                            value = customerAddress,
                            onValueChange = { customerAddress = it },
                            label = { Text("ঠিকানা") },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Opening Old Due field ONLY for brand-new customer IDs
                    AnimatedVisibility(visible = matchedCustomer == null) {
                        OutlinedTextField(
                            value = openingOldDueInput,
                            onValueChange = { openingOldDueInput = it },
                            label = { Text("আগের খাতার পুরাতন বকেয়া (Opening / Old Due ৳) — ডিফল্ট ৳০") },
                            placeholder = { Text("০") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voucher_opening_due_input")
                        )
                    }
                }
            }

            // SECTION B: Product Picker & Line Items
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "২. পণ্যের তালিকা ও কেনাকাটা",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { showCustomItemBox = !showCustomItemBox }) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("কাস্টম পণ্য")
                        }
                    }

                    if (products.isNotEmpty()) {
                        OutlinedTextField(
                            value = productSearch,
                            onValueChange = { productSearch = it },
                            placeholder = { Text("সংরক্ষিত পণ্য খুঁজুন ও ট্যাপ করে যোগ করুন...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val rows = remember(filteredProducts) { filteredProducts.chunked(2) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { prod ->
                                        val inCartQty = lineItems.firstOrNull { it.productId == prod.id }?.qty ?: 0L
                                        Surface(
                                            color = if (inCartQty > 0L) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (inCartQty > 0L) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 60.dp)
                                                .clip(MaterialTheme.shapes.medium)
                                                .clickable {
                                                    val idx = lineItems.indexOfFirst { it.productId == prod.id }
                                                    if (idx >= 0) {
                                                        val old = lineItems[idx]
                                                        val newQty = old.qty + 1L
                                                        lineItems[idx] = old.copy(qty = newQty, lineTotal = newQty * old.unitPrice)
                                                    } else {
                                                        lineItems.add(
                                                            VoucherLineItem(
                                                                productId = prod.id,
                                                                productName = prod.name,
                                                                unit = prod.unit,
                                                                qty = 1L,
                                                                unitPrice = prod.sellingPrice,
                                                                purchasePrice = prod.purchasePrice,
                                                                lineTotal = prod.sellingPrice
                                                            )
                                                        )
                                                    }
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = prod.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (inCartQty > 0L) {
                                                        Text(
                                                            text = "×${BanglaFormat.toBanglaDigits(inCartQty)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${BanglaFormat.formatTaka(prod.sellingPrice)} / ${prod.unit}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "যোগ করুন",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCustomItemBox || products.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("কাস্টম পণ্য / বিবরণ যোগ করুন", style = MaterialTheme.typography.labelMedium)
                                OutlinedTextField(
                                    value = customItemName,
                                    onValueChange = { customItemName = it },
                                    label = { Text("পণ্যের নাম") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("custom_item_name_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customItemQty,
                                        onValueChange = { customItemQty = it },
                                        label = { Text("পরিমাণ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = customItemPrice,
                                        onValueChange = { customItemPrice = it },
                                        label = { Text("দর (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("custom_item_price_input")
                                    )
                                }
                                Button(
                                    onClick = {
                                        val qty = BanglaFormat.parseLongFlexible(customItemQty, 1L).coerceAtLeast(1L)
                                        val price = BanglaFormat.parseLongFlexible(customItemPrice, 0L)
                                        if (customItemName.isNotBlank() && price > 0L) {
                                            lineItems.add(
                                                VoucherLineItem(
                                                    productId = "custom_${System.currentTimeMillis()}",
                                                    productName = customItemName.trim(),
                                                    unit = "পিস",
                                                    qty = qty,
                                                    unitPrice = price,
                                                    purchasePrice = 0L,
                                                    lineTotal = qty * price
                                                )
                                            )
                                            customItemName = ""
                                            customItemQty = "1"
                                            customItemPrice = ""
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End).testTag("add_custom_item_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("যোগ করুন")
                                }
                            }
                        }
                    }

                    if (lineItems.isNotEmpty()) {
                        HorizontalDivider()
                        // Column Header for Selected Bazar/Market Products
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "পণ্য ও দর",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1.35f)
                                )
                                Text(
                                    text = "পরিমাণ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1.05f)
                                )
                                Text(
                                    text = "মোট",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.75f)
                                )
                                Spacer(Modifier.width(34.dp))
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            lineItems.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Col 1: Product Name + Unit Price
                                    Column(modifier = Modifier.weight(1.35f).padding(end = 4.dp)) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${BanglaFormat.formatTaka(item.unitPrice)} / ${item.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Col 2: Quantity Stepper
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1.05f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clickable {
                                                        if (item.qty > 1L) {
                                                            val newQty = item.qty - 1L
                                                            lineItems[index] = item.copy(qty = newQty, lineTotal = newQty * item.unitPrice)
                                                        } else {
                                                            lineItems.removeAt(index)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "কমান", modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = BanglaFormat.toBanglaDigits(item.qty),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                                    .clickable {
                                                        val newQty = item.qty + 1L
                                                        lineItems[index] = item.copy(qty = newQty, lineTotal = newQty * item.unitPrice)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "বাড়ান", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    // Col 3: Line Total
                                    Text(
                                        text = BanglaFormat.formatTaka(item.lineTotal),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.75f).padding(start = 4.dp)
                                    )

                                    // Col 4: Delete
                                    IconButton(
                                        onClick = { lineItems.removeAt(index) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "বাদ দিন",
                                            tint = CrimsonDue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (index < lineItems.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }

            // SECTION C: Live Calculation & Payment Summary
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "৩. সর্বমোট হিসাব ও জমা",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SummaryLine("নতুন কেনাকাটা", BanglaFormat.formatTaka(purchaseTotal))
                    SummaryLine(
                        label = if (matchedCustomer != null) "পূর্বের বকেয়া (আইডি #${BanglaFormat.toBanglaDigits(matchedCustomer.customerCode)})" else "আগের খাতার বকেয়া",
                        value = BanglaFormat.formatTaka(previousDueAmount),
                        valueColor = if (previousDueAmount > 0) CrimsonDue else MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("সর্বমোট পাওনা (Grand Total)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = BanglaFormat.formatTaka(grandTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = { paidAmountInput = grandTotal.toString() },
                            label = { Text("সম্পূর্ণ নগদ (${BanglaFormat.formatTaka(grandTotal)})") }
                        )
                        if (purchaseTotal > 0L) {
                            AssistChip(
                                onClick = { paidAmountInput = purchaseTotal.toString() },
                                label = { Text("শুধু নতুনটা (${BanglaFormat.formatTaka(purchaseTotal)})") }
                            )
                        }
                        AssistChip(
                            onClick = { paidAmountInput = "0" },
                            label = { Text("সম্পূর্ণ বাকি (৳০)") }
                        )
                    }

                    OutlinedTextField(
                        value = paidAmountInput,
                        onValueChange = { paidAmountInput = it },
                        label = { Text("আজকের জমা / নগদ পরিশোধ (৳)") },
                        placeholder = { Text("০") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_paid_amount_input")
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (newRemainingDue > 0) CrimsonDueBg else SuccessGreenBg)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বর্তমান মোট বকেয়া থাকবে",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (newRemainingDue > 0) CrimsonDue else SuccessGreen
                            )
                            Text(
                                text = BanglaFormat.formatTaka(newRemainingDue),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (newRemainingDue > 0) CrimsonDue else SuccessGreen
                            )
                        }
                    }

                    if (newRemainingDue > 0L) {
                        Text("টাকা দেওয়ার সম্ভাব্য তারিখ (তাগাদার জন্য):", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "TODAY" to "আজ",
                                "TOMORROW" to "আগামীকাল",
                                "THREE_DAYS" to "৩ দিন পর",
                                "SEVEN_DAYS" to "৭ দিন পর",
                                "NONE" to "তারিখ নেই"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = promiseChoice == key,
                                    onClick = { promiseChoice = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("নোট / মন্তব্য (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val now = System.currentTimeMillis()
                            val promiseMs = when (promiseChoice) {
                                "TODAY" -> now
                                "TOMORROW" -> now + oneDayMs
                                "THREE_DAYS" -> now + 3L * oneDayMs
                                "SEVEN_DAYS" -> now + 7L * oneDayMs
                                else -> matchedCustomer?.promiseDateEpochMs
                            }
                            val vType = when {
                                lineItems.isNotEmpty() -> VoucherType.SALE
                                paidAmount > 0L -> VoucherType.PAYMENT
                                else -> VoucherType.OPENING_DUE
                            }
                            onSaveVoucher(
                                matchedCustomer,
                                normalizedId.ifBlank { (100 + customers.size + 1).toString() },
                                customerName.ifBlank { "নগদ কাস্টমার" },
                                customerPhone,
                                customerAddress,
                                BanglaFormat.parseLongFlexible(openingOldDueInput, 0L),
                                promiseMs,
                                vType,
                                lineItems.toList(),
                                paidAmount,
                                noteInput
                            )
                        },
                        enabled = !isBusy && (normalizedId.isNotBlank() || customerName.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_voucher_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("মেমো সংরক্ষণ ও রসিদ তৈরি করুন", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }

    // Digital Receipt Preview Dialog after Save (with Tabular Items + Print/PDF + WhatsApp/SMS/Share)
    if (lastSavedVoucher != null) {
        val msg = remember(lastSavedVoucher) {
            IntentActions.buildVoucherReceiptMessage(shop, lastSavedVoucher)
        }
        AlertDialog(
            onDismissRequest = {
                onClearSavedVoucher()
                onBack()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("মেমো সংরক্ষিত হয়েছে!")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = shop.shopName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "মেমো নং: ${BanglaFormat.toBanglaDigits(lastSavedVoucher.voucherNo)} • ${BanglaFormat.formatDateTimeReadable(lastSavedVoucher.dateEpochMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "কাস্টমার: ${lastSavedVoucher.customerName} (#${BanglaFormat.toBanglaDigits(lastSavedVoucher.customerCode)})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            HorizontalDivider()

                            if (lastSavedVoucher.items.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("পণ্য", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                                    Text("পরিমাণ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.75f))
                                    Text("দর", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.65f))
                                    Text("মোট", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                                }
                                HorizontalDivider()
                                lastSavedVoucher.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1.4f).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = "${BanglaFormat.toBanglaDigits(item.qty)} ${item.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(0.75f)
                                        )
                                        Text(
                                            text = BanglaFormat.formatTaka(item.unitPrice),
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.65f)
                                        )
                                        Text(
                                            text = BanglaFormat.formatTaka(item.lineTotal),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                    }
                                }
                                HorizontalDivider()
                            } else if (lastSavedVoucher.itemsSummary.isNotBlank()) {
                                Text("বিবরণ: ${lastSavedVoucher.itemsSummary}", style = MaterialTheme.typography.bodySmall)
                                HorizontalDivider()
                            }

                            if (lastSavedVoucher.purchaseTotal > 0L) {
                                SummaryLine("আজকের কেনাকাটা", BanglaFormat.formatTaka(lastSavedVoucher.purchaseTotal))
                            }
                            if (lastSavedVoucher.previousDue > 0L) {
                                SummaryLine("পূর্বের বকেয়া", BanglaFormat.formatTaka(lastSavedVoucher.previousDue), CrimsonDue)
                            }
                            SummaryLine("সর্বমোট পাওনা", BanglaFormat.formatTaka(lastSavedVoucher.grandTotal))
                            SummaryLine("জমা / পরিশোধ", BanglaFormat.formatTaka(lastSavedVoucher.paidAmount), SuccessGreen)
                            SummaryLine(
                                "বর্তমান মোট বকেয়া",
                                BanglaFormat.formatTaka(lastSavedVoucher.newDue),
                                if (lastSavedVoucher.newDue > 0L) CrimsonDue else SuccessGreen
                            )
                        }
                    }

                    Button(
                        onClick = { ReceiptPrinter.printVoucherReceipt(context, shop, lastSavedVoucher) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("print_receipt_dialog_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("রসিদ প্রিন্ট / PDF সেভ করুন")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { IntentActions.sendWhatsApp(context, lastSavedVoucher.customerPhone, msg) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { IntentActions.sendSms(context, lastSavedVoucher.customerPhone, msg) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SMS", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { IntentActions.shareText(context, msg) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("শেয়ার", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSavedVoucher()
                        onBack()
                    }
                ) {
                    Text("সম্পন্ন")
                }
            }
        )
    }
}

@Composable
private fun SummaryLine(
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
