package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessRepository
import com.example.data.UiState
import com.example.model.BusinessType
import com.example.model.Customer
import com.example.model.DashboardSummary
import com.example.model.DeveloperConfig
import com.example.model.Expense
import com.example.model.MonthlyReportSummary
import com.example.model.Product
import com.example.model.Shop
import com.example.model.UserRole
import com.example.model.Voucher
import com.example.model.VoucherLineItem
import com.example.model.VoucherType
import com.example.util.BanglaFormat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppWorkspaceMode {
    SHOP_LOGIN,
    SUPER_ADMIN,
    SHOP_ACTIVE
}

@OptIn(ExperimentalCoroutinesApi::class)
class BusinessViewModel(
    private val repository: BusinessRepository,
    val sessionKey: String,
    initialInviteShopCode: String? = null
) : ViewModel() {

    val isDemoMode: Boolean get() = repository.isDemoMode

    private val _workspaceMode = MutableStateFlow(AppWorkspaceMode.SHOP_LOGIN)
    val workspaceMode: StateFlow<AppWorkspaceMode> = _workspaceMode.asStateFlow()

    private val _activeShopId = MutableStateFlow<String?>(null)
    val activeShopId: StateFlow<String?> = _activeShopId.asStateFlow()

    private val _activeRole = MutableStateFlow(UserRole.ADMIN)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _staffDeviceName = MutableStateFlow("")
    val staffDeviceName: StateFlow<String> = _staffDeviceName.asStateFlow()

    private val _prefilledShopCode = MutableStateFlow(
        initialInviteShopCode?.let { BanglaFormat.normalizeShopCode(it) }.orEmpty()
    )
    val prefilledShopCode: StateFlow<String> = _prefilledShopCode.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastSavedVoucher = MutableStateFlow<Voucher?>(null)
    val lastSavedVoucher: StateFlow<Voucher?> = _lastSavedVoucher.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun <T> Flow<T>.toSafeUiState(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("BusinessVM", "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "তথ্য লোড করতে সমস্যা হয়েছে"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val developerConfig: StateFlow<DeveloperConfig> = repository.observeDeveloperConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DeveloperConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DeveloperConfig()
        )

    val shopsState: StateFlow<UiState<List<Shop>>> = repository.observeShops()
        .toSafeUiState("shops")

    val activeShop: StateFlow<Shop?> = _activeShopId
        .flatMapLatest { shopId ->
            if (shopId.isNullOrBlank()) flowOf(null)
            else repository.observeShop(shopId)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val customersState: StateFlow<UiState<List<Customer>>> = _activeShopId
        .flatMapLatest { shopId ->
            if (shopId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCustomers(shopId)
        }
        .toSafeUiState("customers")

    val productsState: StateFlow<UiState<List<Product>>> = _activeShopId
        .flatMapLatest { shopId ->
            if (shopId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeProducts(shopId)
        }
        .toSafeUiState("products")

    val vouchersState: StateFlow<UiState<List<Voucher>>> = _activeShopId
        .flatMapLatest { shopId ->
            if (shopId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeVouchers(shopId)
        }
        .toSafeUiState("vouchers")

    val expensesState: StateFlow<UiState<List<Expense>>> = _activeShopId
        .flatMapLatest { shopId ->
            if (shopId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeExpenses(shopId)
        }
        .toSafeUiState("expenses")

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        customersState,
        vouchersState,
        expensesState
    ) { custState, vchState, expState ->
        val customers = (custState as? UiState.Success)?.data.orEmpty()
        val vouchers = (vchState as? UiState.Success)?.data.orEmpty()
        val expenses = (expState as? UiState.Success)?.data.orEmpty()

        val todayKey = BanglaFormat.dayKeyFromEpoch(System.currentTimeMillis())
        val todayVouchers = vouchers.filter { it.dayKey == todayKey }
        val todayExpensesList = expenses.filter { it.dayKey == todayKey }

        val totalDue = customers.sumOf { it.totalDue }
        val todayCashSales = todayVouchers.filter { it.voucherTypeEnum() == VoucherType.SALE }
            .sumOf { minOf(it.paidAmount, it.purchaseTotal) }
        val todayCredit = todayVouchers.filter { it.voucherTypeEnum() == VoucherType.SALE }
            .sumOf { (it.purchaseTotal - it.paidAmount).coerceAtLeast(0L) }
        val todayCollection = todayVouchers.sumOf { v ->
            when (v.voucherTypeEnum()) {
                VoucherType.PAYMENT -> v.paidAmount
                VoucherType.SALE -> (v.paidAmount - v.purchaseTotal).coerceAtLeast(0L)
                VoucherType.OPENING_DUE -> 0L
            }
        }
        val todayExpenses = todayExpensesList.sumOf { it.amount }
        val netCash = todayCashSales + todayCollection - todayExpenses

        DashboardSummary(
            totalDue = totalDue,
            todayCredit = todayCredit,
            todayCashSales = todayCashSales,
            todayCollection = todayCollection,
            todayExpenses = todayExpenses,
            netCashInHand = netCash
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardSummary()
    )

    val dueTodayCustomers: StateFlow<List<Customer>> = customersState
        .map { state ->
            val customers = (state as? UiState.Success)?.data.orEmpty()
            val start = BanglaFormat.startOfTodayEpoch()
            val end = BanglaFormat.endOfTodayEpoch()
            customers.filter { it.totalDue > 0L && (it.promiseDateEpochMs ?: -1L) in start..end }
                .sortedByDescending { it.totalDue }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val monthlyReportSummary: StateFlow<MonthlyReportSummary> = combine(
        vouchersState,
        expensesState
    ) { vchState, expState ->
        val monthKey = BanglaFormat.monthKeyFromEpoch(System.currentTimeMillis())
        val vouchers = (vchState as? UiState.Success)?.data.orEmpty().filter { it.monthKey == monthKey }
        val expenses = (expState as? UiState.Success)?.data.orEmpty().filter { it.monthKey == monthKey }

        val salesVouchers = vouchers.filter { it.voucherTypeEnum() == VoucherType.SALE }
        val totalSales = salesVouchers.sumOf { it.purchaseTotal }
        val totalCost = salesVouchers.sumOf { it.costTotal }
        val totalCashCollected = vouchers.sumOf { it.paidAmount }
        val totalCreditAdded = salesVouchers.sumOf { (it.purchaseTotal - it.paidAmount).coerceAtLeast(0L) }
        val totalExp = expenses.sumOf { it.amount }
        val netProfit = totalSales - totalCost - totalExp

        MonthlyReportSummary(
            monthKey = monthKey,
            totalSales = totalSales,
            totalCashCollected = totalCashCollected,
            totalCreditAdded = totalCreditAdded,
            totalCostOfGoods = totalCost,
            totalExpenses = totalExp,
            netProfit = netProfit,
            voucherCount = vouchers.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MonthlyReportSummary()
    )

    fun clearMessage() {
        _uiMessage.value = null
    }

    fun showMessage(msg: String) {
        _uiMessage.value = msg
    }

    fun clearLastSavedVoucher() {
        _lastSavedVoucher.value = null
    }

    fun applyInviteShopCode(code: String) {
        val norm = BanglaFormat.normalizeShopCode(code)
        if (norm.isNotBlank()) {
            _prefilledShopCode.value = norm
        }
    }

    fun openSuperAdminWithPin(enteredPin: String): Boolean {
        val clean = BanglaFormat.toAsciiDigits(enteredPin).trim()
        val expected = developerConfig.value.superAdminPin
        return if (clean == expected) {
            _workspaceMode.value = AppWorkspaceMode.SUPER_ADMIN
            true
        } else {
            _uiMessage.value = "ভুল সুপার অ্যাডমিন পিন! (ডিফল্ট: ৯৯৯৯)"
            false
        }
    }

    fun exitSuperAdminToLogin() {
        _workspaceMode.value = AppWorkspaceMode.SHOP_LOGIN
    }

    fun openShopFromSuperAdmin(shop: Shop) {
        _activeShopId.value = shop.id
        _activeRole.value = UserRole.ADMIN
        _staffDeviceName.value = "মালিক (অ্যাডমিন)"
        _workspaceMode.value = AppWorkspaceMode.SHOP_ACTIVE
    }

    fun loginToShop(
        shopCode: String,
        pin: String,
        role: UserRole,
        staffDeviceNameInput: String
    ) {
        if (role == UserRole.STAFF && staffDeviceNameInput.isBlank()) {
            _uiMessage.value = "স্টাফ বা ডিভাইসের নাম লিখুন (যেমন: কাউন্টার-১)"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinShopWithPin(
                shopCode = shopCode,
                pin = pin,
                role = role,
                deviceName = staffDeviceNameInput
            )
            _isBusy.value = false
            result.onSuccess { shop ->
                _activeShopId.value = shop.id
                _activeRole.value = role
                _staffDeviceName.value = if (role == UserRole.STAFF) {
                    staffDeviceNameInput.trim()
                } else {
                    "মালিক"
                }
                _workspaceMode.value = AppWorkspaceMode.SHOP_ACTIVE
                repository.syncShopMembersIfNeeded(shop)
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "দোকানে লগইন করা যায়নি"
            }
        }
    }

    fun logoutFromShop() {
        _activeShopId.value = null
        _workspaceMode.value = AppWorkspaceMode.SHOP_LOGIN
    }

    fun updateDeveloperConfig(pin: String, devPhone: String, paymentInfo: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateDeveloperConfig(
                superAdminPin = BanglaFormat.toAsciiDigits(pin).trim(),
                devPhone = BanglaFormat.toAsciiDigits(devPhone).trim(),
                devPaymentInfo = paymentInfo.trim()
            )
            _isBusy.value = false
            res.onSuccess { _uiMessage.value = "ডেভেলপার সেটিংস সংরক্ষিত হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "সংরক্ষণ ব্যর্থ হয়েছে" }
        }
    }

    fun createClientShop(
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String,
        shopCode: String,
        adminPin: String,
        staffPin: String,
        monthlyFee: Long,
        expiryDays: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val expiryEpoch = System.currentTimeMillis() + expiryDays * 86_400_000L
            val res = repository.createShop(
                shopName = shopName,
                businessType = businessType,
                ownerPhone = ownerPhone,
                shopCode = shopCode,
                adminPin = adminPin,
                staffPin = staffPin,
                monthlyFee = monthlyFee,
                expiryEpochMs = expiryEpoch
            )
            _isBusy.value = false
            res.onSuccess { _uiMessage.value = "নতুন ক্লায়েন্ট দোকান তৈরি হয়েছে: ${it.shopCode}" }
                .onFailure { _uiMessage.value = it.message ?: "দোকান তৈরি করা যায়নি" }
        }
    }

    fun extendShop30Days(shopId: String) {
        viewModelScope.launch {
            repository.extendShopSubscription(shopId, 30L)
                .onSuccess { _uiMessage.value = "মেয়াদ ১ মাস (৩০ দিন) বাড়ানো হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "মেয়াদ বাড়ানো যায়নি" }
        }
    }

    fun toggleShopSuspended(shopId: String, suspend: Boolean) {
        viewModelScope.launch {
            repository.setShopSuspended(shopId, suspend)
                .onSuccess {
                    _uiMessage.value = if (suspend) "দোকানটি সাময়িক বন্ধ করা হয়েছে" else "দোকানটি পুনরায় সক্রিয় করা হয়েছে"
                }
                .onFailure { _uiMessage.value = it.message ?: "অবস্থা পরিবর্তন করা যায়নি" }
        }
    }

    fun updateShopPins(adminPin: String, staffPin: String) {
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            repository.updateShopPins(shop.id, adminPin, staffPin)
                .onSuccess { _uiMessage.value = "মালিক ও স্টাফ পিন আপডেট হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "পিন আপডেট করা যায়নি" }
        }
    }

    fun updateShopProfile(shopName: String, businessType: BusinessType, ownerPhone: String) {
        if (_activeRole.value != UserRole.ADMIN) {
            _uiMessage.value = "শুধুমাত্র দোকানের মালিক দোকানের নাম ও তথ্য পরিবর্তন করতে পারবেন"
            return
        }
        val trimmedName = shopName.trim()
        if (trimmedName.isBlank()) {
            _uiMessage.value = "দোকানের নাম লিখুন"
            return
        }
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateShopProfile(shop.id, trimmedName, businessType, ownerPhone.trim())
                .onSuccess { _uiMessage.value = "দোকানের নাম ও তথ্য আপডেট হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "দোকানের তথ্য আপডেট করা যায়নি" }
            _isBusy.value = false
        }
    }

    fun saveProduct(
        existingProductId: String?,
        name: String,
        unit: String,
        sellingPrice: Long,
        purchasePrice: Long,
        stockQty: Long
    ) {
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveProduct(shop, existingProductId, name, unit, sellingPrice, purchasePrice, stockQty)
                .onSuccess { _uiMessage.value = "পণ্য সংরক্ষিত হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "পণ্য সংরক্ষণ ব্যর্থ" }
            _isBusy.value = false
        }
    }

    fun deleteProduct(productId: String) {
        if (_activeRole.value != UserRole.ADMIN) {
            _uiMessage.value = "স্টাফ অ্যাকাউন্ট থেকে মুছে ফেলার অনুমতি নেই"
            return
        }
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            repository.deleteProduct(shop.id, productId)
                .onSuccess { _uiMessage.value = "পণ্য মুছে ফেলা হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "মুছে ফেলা যায়নি" }
        }
    }

    fun saveCustomerOnly(
        existingCustomerId: String?,
        customerCode: String,
        name: String,
        phone: String,
        address: String,
        totalDue: Long,
        promiseDateEpochMs: Long?
    ) {
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCustomer(shop, existingCustomerId, customerCode, name, phone, address, totalDue, promiseDateEpochMs)
                .onSuccess { _uiMessage.value = "কাস্টমারের তথ্য সংরক্ষিত হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "কাস্টমার সংরক্ষণ ব্যর্থ" }
            _isBusy.value = false
        }
    }

    fun deleteCustomer(customerId: String) {
        if (_activeRole.value != UserRole.ADMIN) {
            _uiMessage.value = "স্টাফ অ্যাকাউন্ট থেকে কাস্টমার মুছে ফেলার অনুমতি নেই"
            return
        }
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            repository.deleteCustomer(shop.id, customerId)
                .onSuccess { _uiMessage.value = "কাস্টমার মুছে ফেলা হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "মুছে ফেলা যায়নি" }
        }
    }

    fun submitVoucher(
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
    ) {
        val shop = activeShop.value ?: return
        val role = _activeRole.value
        val creatorName = if (role == UserRole.STAFF) _staffDeviceName.value else "মালিক"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveVoucherAndUpdateCustomer(
                shop = shop,
                existingCustomer = existingCustomer,
                customerCode = customerCode,
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                openingOldDue = openingOldDue,
                promiseDateEpochMs = promiseDateEpochMs,
                voucherType = voucherType,
                items = items,
                paidAmount = paidAmount,
                note = note,
                createdByName = creatorName,
                createdByRole = role
            )
            _isBusy.value = false
            res.onSuccess { voucher ->
                _lastSavedVoucher.value = voucher
                _uiMessage.value = "মেমো (${BanglaFormat.toBanglaDigits(voucher.voucherNo)}) সংরক্ষিত হয়েছে"
            }.onFailure { err ->
                _uiMessage.value = err.message ?: "মেমো সংরক্ষণ ব্যর্থ হয়েছে"
            }
        }
    }

    fun collectPayment(customer: Customer, amount: Long, note: String, nextPromiseEpochMs: Long?) {
        if (amount <= 0L) {
            _uiMessage.value = "সঠিক টাকার পরিমাণ লিখুন"
            return
        }
        submitVoucher(
            existingCustomer = customer,
            customerCode = customer.customerCode,
            customerName = customer.name,
            customerPhone = customer.phone,
            customerAddress = customer.address,
            openingOldDue = 0L,
            promiseDateEpochMs = nextPromiseEpochMs ?: customer.promiseDateEpochMs,
            voucherType = VoucherType.PAYMENT,
            items = emptyList(),
            paidAmount = amount,
            note = note.ifBlank { "বকেয়া আদায়" }
        )
    }

    fun deleteVoucher(voucher: Voucher) {
        if (_activeRole.value != UserRole.ADMIN) {
            _uiMessage.value = "স্টাফ অ্যাকাউন্ট থেকে মেমো মুছে ফেলার অনুমতি নেই"
            return
        }
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            repository.deleteVoucher(shop.id, voucher)
                .onSuccess { _uiMessage.value = "মেমো মুছে ফেলা হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "মুছে ফেলা যায়নি" }
        }
    }

    fun addExpense(title: String, category: String, amount: Long) {
        val shop = activeShop.value ?: return
        val role = _activeRole.value
        val creatorName = if (role == UserRole.STAFF) _staffDeviceName.value else "মালিক"
        viewModelScope.launch {
            _isBusy.value = true
            repository.addExpense(shop, title, category, amount, creatorName, role)
                .onSuccess { _uiMessage.value = "দৈনিক খরচ যোগ হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "খরচ যোগ করা যায়নি" }
            _isBusy.value = false
        }
    }

    fun deleteExpense(expenseId: String) {
        if (_activeRole.value != UserRole.ADMIN) {
            _uiMessage.value = "স্টাফ অ্যাকাউন্ট থেকে খরচ মুছে ফেলার অনুমতি নেই"
            return
        }
        val shop = activeShop.value ?: return
        viewModelScope.launch {
            repository.deleteExpense(shop.id, expenseId)
                .onSuccess { _uiMessage.value = "খরচ মুছে ফেলা হয়েছে" }
                .onFailure { _uiMessage.value = it.message ?: "মুছে ফেলা যায়নি" }
        }
    }
}
