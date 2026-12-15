package com.example.model

import androidx.annotation.Keep
import com.example.util.BanglaFormat
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BusinessType(val labelBn: String) {
    GROCERY("মুদি দোকান"),
    PHARMACY("ফার্মেসি"),
    NURSERY("নার্সারি ও চারা"),
    OTHER("অন্যান্য ব্যবসা");

    companion object {
        fun fromRaw(raw: String): BusinessType =
            entries.firstOrNull { it.name == raw } ?: GROCERY
    }
}

enum class SubscriptionStatus(val labelBn: String) {
    ACTIVE("সক্রিয়"),
    EXPIRING_SOON("মেয়াদ প্রায় শেষ"),
    LOCKED_EXPIRED("বন্ধ / মেয়াদোত্তীর্ণ")
}

enum class UserRole(val labelBn: String) {
    ADMIN("দোকানের মালিক"),
    STAFF("স্টাফ");

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: STAFF
    }
}

enum class VoucherType(val labelBn: String) {
    SALE("কেনাকাটা ও মেমো"),
    PAYMENT("বকেয়া আদায়"),
    OPENING_DUE("পূর্বের খাতার বকেয়া");

    companion object {
        fun fromRaw(raw: String): VoucherType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

@Keep
@IgnoreExtraProperties
data class DeveloperConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val superAdminPin: String = "9999",
    val devPhone: String = "01700000000",
    val devPaymentInfo: String = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "superAdminPin" to superAdminPin,
        "devPhone" to devPhone,
        "devPaymentInfo" to devPaymentInfo,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val shopCode: String = "",
    val shopName: String = "",
    val businessType: String = BusinessType.GROCERY.name,
    val ownerPhone: String = "",
    val adminPin: String = "1234",
    val staffPin: String = "1111",
    val monthlyFee: Long = 500L,
    val expiryEpochMs: Long = 0L,
    val suspended: Boolean = false,
    val devPhone: String = "01700000000",
    val devPaymentInfo: String = "বিকাশ / নগদ: ০১৭০০-০০০০০০",
    val connectedDevices: List<String> = emptyList(),
    val lastJoinPin: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun businessTypeEnum(): BusinessType = BusinessType.fromRaw(businessType)

    fun subscriptionStatus(nowMs: Long = System.currentTimeMillis()): SubscriptionStatus {
        if (suspended || nowMs > expiryEpochMs) {
            return SubscriptionStatus.LOCKED_EXPIRED
        }
        val daysLeft = BanglaFormat.daysRemainingUntil(expiryEpochMs, nowMs)
        return if (daysLeft in 0L..3L) {
            SubscriptionStatus.EXPIRING_SOON
        } else {
            SubscriptionStatus.ACTIVE
        }
    }

    fun isLocked(nowMs: Long = System.currentTimeMillis()): Boolean =
        subscriptionStatus(nowMs) == SubscriptionStatus.LOCKED_EXPIRED

    fun isExpiringSoon(nowMs: Long = System.currentTimeMillis()): Boolean =
        subscriptionStatus(nowMs) == SubscriptionStatus.EXPIRING_SOON

    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "memberUids" to memberUids,
        "shopCode" to shopCode,
        "shopName" to shopName,
        "businessType" to businessType,
        "ownerPhone" to ownerPhone,
        "adminPin" to adminPin,
        "staffPin" to staffPin,
        "monthlyFee" to monthlyFee,
        "expiryEpochMs" to expiryEpochMs,
        "suspended" to suspended,
        "devPhone" to devPhone,
        "devPaymentInfo" to devPaymentInfo,
        "connectedDevices" to connectedDevices,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val customerCode: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val totalDue: Long = 0L,
    val promiseDateEpochMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isDueToday(startOfTodayMs: Long, endOfTodayMs: Long): Boolean {
        val promise = promiseDateEpochMs ?: return false
        return totalDue > 0L && promise in startOfTodayMs..endOfTodayMs
    }

    fun toCreateMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any?>(
            "shopId" to shopId,
            "ownerUid" to ownerUid,
            "memberUids" to memberUids,
            "customerCode" to customerCode,
            "name" to name,
            "phone" to phone,
            "address" to address,
            "totalDue" to totalDue,
            "promiseDateEpochMs" to promiseDateEpochMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return map.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val unit: String = "পিস",
    val sellingPrice: Long = 0L,
    val purchasePrice: Long = 0L,
    val stockQty: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "shopId" to shopId,
        "ownerUid" to ownerUid,
        "memberUids" to memberUids,
        "name" to name,
        "unit" to unit,
        "sellingPrice" to sellingPrice,
        "purchasePrice" to purchasePrice,
        "stockQty" to stockQty,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VoucherLineItem(
    val productId: String = "",
    val productName: String = "",
    val unit: String = "পিস",
    val qty: Long = 1L,
    val unitPrice: Long = 0L,
    val purchasePrice: Long = 0L,
    val lineTotal: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "unit" to unit,
        "qty" to qty,
        "unitPrice" to unitPrice,
        "purchasePrice" to purchasePrice,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class Voucher(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val voucherNo: String = "",
    val customerId: String = "",
    val customerCode: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val voucherType: String = VoucherType.SALE.name,
    val itemsSummary: String = "",
    val items: List<VoucherLineItem> = emptyList(),
    val previousDue: Long = 0L,
    val purchaseTotal: Long = 0L,
    val costTotal: Long = 0L,
    val grandTotal: Long = 0L,
    val paidAmount: Long = 0L,
    val newDue: Long = 0L,
    val dateEpochMs: Long = 0L,
    val dayKey: String = "",
    val monthKey: String = "",
    val createdByName: String = "",
    val createdByRole: String = UserRole.ADMIN.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun voucherTypeEnum(): VoucherType = VoucherType.fromRaw(voucherType)
    fun createdByRoleEnum(): UserRole = UserRole.fromRaw(createdByRole)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "shopId" to shopId,
        "ownerUid" to ownerUid,
        "memberUids" to memberUids,
        "voucherNo" to voucherNo,
        "customerId" to customerId,
        "customerCode" to customerCode,
        "customerName" to customerName,
        "customerPhone" to customerPhone,
        "voucherType" to voucherType,
        "itemsSummary" to itemsSummary,
        "items" to items.map { it.toMap() },
        "previousDue" to previousDue,
        "purchaseTotal" to purchaseTotal,
        "costTotal" to costTotal,
        "grandTotal" to grandTotal,
        "paidAmount" to paidAmount,
        "newDue" to newDue,
        "dateEpochMs" to dateEpochMs,
        "dayKey" to dayKey,
        "monthKey" to monthKey,
        "createdByName" to createdByName,
        "createdByRole" to createdByRole,
        "note" to note,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = "",
    val amount: Long = 0L,
    val dateEpochMs: Long = 0L,
    val dayKey: String = "",
    val monthKey: String = "",
    val createdByName: String = "",
    val createdByRole: String = UserRole.ADMIN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "shopId" to shopId,
        "ownerUid" to ownerUid,
        "memberUids" to memberUids,
        "title" to title,
        "category" to category,
        "amount" to amount,
        "dateEpochMs" to dateEpochMs,
        "dayKey" to dayKey,
        "monthKey" to monthKey,
        "createdByName" to createdByName,
        "createdByRole" to createdByRole,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class DashboardSummary(
    val totalDue: Long = 0L,
    val todayCredit: Long = 0L,
    val todayCashSales: Long = 0L,
    val todayCollection: Long = 0L,
    val todayExpenses: Long = 0L,
    val netCashInHand: Long = 0L
)

data class MonthlyReportSummary(
    val monthKey: String = "",
    val totalSales: Long = 0L,
    val totalCashCollected: Long = 0L,
    val totalCreditAdded: Long = 0L,
    val totalCostOfGoods: Long = 0L,
    val totalExpenses: Long = 0L,
    val netProfit: Long = 0L,
    val voucherCount: Int = 0
)
