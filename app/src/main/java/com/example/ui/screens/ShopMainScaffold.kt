package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.model.BusinessType
import com.example.model.Customer
import com.example.model.DashboardSummary
import com.example.model.Expense
import com.example.model.MonthlyReportSummary
import com.example.model.Product
import com.example.model.Shop
import com.example.model.UserRole
import com.example.model.Voucher
import com.example.model.VoucherLineItem
import com.example.model.VoucherType
import com.example.ui.theme.WarningBannerBg
import com.example.ui.theme.WarningBannerBorder
import com.example.ui.theme.WarningBannerText
import com.example.util.BanglaFormat

enum class ShopTab(val labelBn: String, val icon: ImageVector) {
    DASHBOARD("ড্যাশবোর্ড", Icons.Default.Dashboard),
    CUSTOMERS("কাস্টমার", Icons.Default.Group),
    PRODUCTS("পণ্য", Icons.Default.Inventory2),
    EXPENSES("খরচ", Icons.Default.Wallet),
    REPORTS("রিপোর্ট", Icons.Default.Assessment)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopMainScaffold(
    shop: Shop,
    role: UserRole,
    staffDeviceName: String,
    isDemoMode: Boolean,
    dashboardSummary: DashboardSummary,
    monthlyReportSummary: MonthlyReportSummary,
    dueTodayCustomers: List<Customer>,
    customersState: UiState<List<Customer>>,
    productsState: UiState<List<Product>>,
    vouchersState: UiState<List<Voucher>>,
    expensesState: UiState<List<Expense>>,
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
    onCollectPayment: (Customer, Long, String) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onDeleteVoucher: (Voucher) -> Unit,
    onSaveProduct: (String?, String, String, Long, Long, Long) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onAddExpense: (String, String, Long) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onUpdateShopProfile: (String, BusinessType, String) -> Unit,
    onUpdatePins: (String, String) -> Unit,
    onLogoutFromShop: () -> Unit
) {
    // Auto-Lock Gate on Subscription Expiry or Suspension
    if (shop.isLocked()) {
        SubscriptionLockScreen(
            shop = shop,
            onSwitchShop = onLogoutFromShop
        )
        return
    }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val vouchers = (vouchersState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()

    var currentTab by rememberSaveable { mutableStateOf(ShopTab.DASHBOARD) }
    var showNewVoucherPage by rememberSaveable { mutableStateOf(false) }
    var prefillVoucherCustomerId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedLedgerCustomerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditShopNameDialog by rememberSaveable { mutableStateOf(false) }

    if (showNewVoucherPage) {
        NewVoucherScreen(
            shop = shop,
            customers = customers,
            products = products,
            prefillCustomerId = prefillVoucherCustomerId,
            isBusy = isBusy,
            lastSavedVoucher = lastSavedVoucher,
            onClearSavedVoucher = onClearSavedVoucher,
            onSaveVoucher = onSaveVoucher,
            onBack = {
                showNewVoucherPage = false
                prefillVoucherCustomerId = null
            }
        )
        return
    }

    if (currentTab != ShopTab.DASHBOARD && selectedLedgerCustomerId == null) {
        BackHandler { currentTab = ShopTab.DASHBOARD }
    }

    val visibleTabs = if (role == UserRole.ADMIN) {
        ShopTab.entries
    } else {
        listOf(ShopTab.DASHBOARD, ShopTab.CUSTOMERS, ShopTab.PRODUCTS, ShopTab.EXPENSES)
    }

    val roleBadge = if (role == UserRole.ADMIN) {
        "মালিক"
    } else {
        "স্টাফ: $staffDeviceName"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = shop.shopName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${shop.shopCode} • $roleBadge" + if (isDemoMode) " • ডেমো" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (role == UserRole.ADMIN) {
                                IconButton(
                                    onClick = { showEditShopNameDialog = true },
                                    modifier = Modifier.testTag("topbar_edit_shop_name_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "দোকানের নাম পরিবর্তন করুন",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onLogoutFromShop,
                            modifier = Modifier.testTag("shop_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "দোকান থেকে বের হন")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        visibleTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    selectedLedgerCustomerId = null
                                    currentTab = tab
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.labelBn) },
                                label = { Text(tab.labelBn, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        visibleTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = {
                                    selectedLedgerCustomerId = null
                                    currentTab = tab
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.labelBn) },
                                label = { Text(tab.labelBn) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // 3-Day Subscription Warning Banner
                    AnimatedVisibility(visible = shop.isExpiringSoon()) {
                        Surface(
                            color = WarningBannerBg,
                            border = BorderStroke(1.dp, WarningBannerBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("subscription_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "সতর্কতা",
                                    tint = WarningBannerText,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "সতর্কতা: আপনার মাসিক সাবস্ক্রিপশনের মেয়াদ ${BanglaFormat.formatDateNumeric(shop.expiryEpochMs)} তারিখে শেষ হবে। নিরবচ্ছিন্ন সেবা পেতে পেমেন্ট সম্পন্ন করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarningBannerText
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentTab) {
                            ShopTab.DASHBOARD -> DashboardScreen(
                                shop = shop,
                                role = role,
                                summary = dashboardSummary,
                                customers = customers,
                                dueTodayCustomers = dueTodayCustomers,
                                recentVouchers = vouchers,
                                onOpenNewVoucher = { custId ->
                                    prefillVoucherCustomerId = custId
                                    showNewVoucherPage = true
                                },
                                onOpenProducts = { currentTab = ShopTab.PRODUCTS },
                                onOpenExpenses = { currentTab = ShopTab.EXPENSES },
                                onSelectCustomer = { customer ->
                                    selectedLedgerCustomerId = customer.id
                                    currentTab = ShopTab.CUSTOMERS
                                },
                                onDeleteVoucher = onDeleteVoucher
                            )

                            ShopTab.CUSTOMERS -> CustomersAndLedgerScreen(
                                shop = shop,
                                role = role,
                                customers = customers,
                                vouchers = vouchers,
                                selectedCustomerId = selectedLedgerCustomerId,
                                onSelectCustomer = { selectedLedgerCustomerId = it?.id },
                                onOpenNewVoucherForCustomer = { code ->
                                    prefillVoucherCustomerId = code.ifBlank { null }
                                    showNewVoucherPage = true
                                },
                                onCollectPayment = onCollectPayment,
                                onDeleteCustomer = onDeleteCustomer,
                                onDeleteVoucher = onDeleteVoucher
                            )

                            ShopTab.PRODUCTS -> ProductsScreen(
                                role = role,
                                products = products,
                                onSaveProduct = onSaveProduct,
                                onDeleteProduct = onDeleteProduct
                            )

                            ShopTab.EXPENSES -> ExpensesScreen(
                                role = role,
                                expenses = expenses,
                                onAddExpense = onAddExpense,
                                onDeleteExpense = onDeleteExpense
                            )

                            ShopTab.REPORTS -> if (role == UserRole.ADMIN) {
                                AdminReportsSettingsScreen(
                                    shop = shop,
                                    report = monthlyReportSummary,
                                    onUpdateShopProfile = onUpdateShopProfile,
                                    onUpdatePins = onUpdatePins
                                )
                            } else {
                                DashboardScreen(
                                    shop = shop,
                                    role = role,
                                    summary = dashboardSummary,
                                    customers = customers,
                                    dueTodayCustomers = dueTodayCustomers,
                                    recentVouchers = vouchers,
                                    onOpenNewVoucher = { custId ->
                                        prefillVoucherCustomerId = custId
                                        showNewVoucherPage = true
                                    },
                                    onOpenProducts = { currentTab = ShopTab.PRODUCTS },
                                    onOpenExpenses = { currentTab = ShopTab.EXPENSES },
                                    onSelectCustomer = { customer ->
                                        selectedLedgerCustomerId = customer.id
                                        currentTab = ShopTab.CUSTOMERS
                                    },
                                    onDeleteVoucher = onDeleteVoucher
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditShopNameDialog && role == UserRole.ADMIN) {
        var editedName by remember(shop.shopName) { mutableStateOf(shop.shopName) }
        AlertDialog(
            onDismissRequest = { showEditShopNameDialog = false },
            title = { Text("দোকানের নাম পরিবর্তন করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "আপনার দোকানের নতুন নাম লিখুন। এটি সকল স্টাফ ফোনে এবং মেমোতে দেখা যাবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("দোকানের নাম*") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_shop_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateShopProfile(editedName, shop.businessTypeEnum(), shop.ownerPhone)
                        showEditShopNameDialog = false
                    },
                    enabled = editedName.isNotBlank(),
                    modifier = Modifier.testTag("quick_save_shop_name_button")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditShopNameDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
