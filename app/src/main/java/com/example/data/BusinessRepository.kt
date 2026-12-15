package com.example.data

import com.example.model.BusinessType
import com.example.model.Customer
import com.example.model.DeveloperConfig
import com.example.model.Expense
import com.example.model.Product
import com.example.model.Shop
import com.example.model.UserRole
import com.example.model.Voucher
import com.example.model.VoucherLineItem
import com.example.model.VoucherType
import kotlinx.coroutines.flow.Flow

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

interface BusinessRepository {
    val isDemoMode: Boolean

    fun observeDeveloperConfig(): Flow<DeveloperConfig>
    fun observeShops(): Flow<List<Shop>>
    fun observeShop(shopId: String): Flow<Shop?>
    fun observeCustomers(shopId: String): Flow<List<Customer>>
    fun observeProducts(shopId: String): Flow<List<Product>>
    fun observeVouchers(shopId: String): Flow<List<Voucher>>
    fun observeExpenses(shopId: String): Flow<List<Expense>>

    suspend fun ensureSeeded(): Result<Unit>

    suspend fun updateDeveloperConfig(
        superAdminPin: String,
        devPhone: String,
        devPaymentInfo: String
    ): Result<Unit>

    suspend fun createShop(
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String,
        shopCode: String,
        adminPin: String,
        staffPin: String,
        monthlyFee: Long,
        expiryEpochMs: Long
    ): Result<Shop>

    suspend fun extendShopSubscription(shopId: String, addDays: Long = 30L): Result<Unit>
    suspend fun setShopSuspended(shopId: String, suspended: Boolean): Result<Unit>
    suspend fun updateShopPins(shopId: String, adminPin: String, staffPin: String): Result<Unit>
    suspend fun updateShopProfile(
        shopId: String,
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String
    ): Result<Unit>

    suspend fun joinShopWithPin(
        shopCode: String,
        pin: String,
        role: UserRole,
        deviceName: String
    ): Result<Shop>

    suspend fun syncShopMembersIfNeeded(shop: Shop): Result<Unit>

    suspend fun saveProduct(
        shop: Shop,
        existingProductId: String?,
        name: String,
        unit: String,
        sellingPrice: Long,
        purchasePrice: Long,
        stockQty: Long
    ): Result<Unit>

    suspend fun deleteProduct(shopId: String, productId: String): Result<Unit>

    suspend fun saveCustomer(
        shop: Shop,
        existingCustomerId: String?,
        customerCode: String,
        name: String,
        phone: String,
        address: String,
        totalDue: Long,
        promiseDateEpochMs: Long?
    ): Result<Customer>

    suspend fun deleteCustomer(shopId: String, customerId: String): Result<Unit>

    suspend fun saveVoucherAndUpdateCustomer(
        shop: Shop,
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
        note: String,
        createdByName: String,
        createdByRole: UserRole
    ): Result<Voucher>

    suspend fun deleteVoucher(shopId: String, voucher: Voucher): Result<Unit>

    suspend fun addExpense(
        shop: Shop,
        title: String,
        category: String,
        amount: Long,
        createdByName: String,
        createdByRole: UserRole
    ): Result<Unit>

    suspend fun deleteExpense(shopId: String, expenseId: String): Result<Unit>
}
