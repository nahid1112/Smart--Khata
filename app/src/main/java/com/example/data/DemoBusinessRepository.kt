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
import com.example.util.BanglaFormat
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

class DemoBusinessRepository : BusinessRepository {
    override val isDemoMode: Boolean = true

    private val now = System.currentTimeMillis()
    private val oneDayMs = 86_400_000L
    private val todayKey = BanglaFormat.dayKeyFromEpoch(now)
    private val monthKey = BanglaFormat.monthKeyFromEpoch(now)

    private val devConfigFlow = MutableStateFlow(
        DeveloperConfig(
            id = "demo_dev",
            userId = "demo_uid",
            superAdminPin = "9999",
            devPhone = "01700000000",
            devPaymentInfo = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    private val shopsFlow = MutableStateFlow(
        listOf(
            Shop(
                id = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                shopCode = "SHOP-1024",
                shopName = "বিসমিল্লাহ গ্রোসারি এন্ড স্টোর",
                businessType = BusinessType.GROCERY.name,
                ownerPhone = "01711223344",
                adminPin = "1234",
                staffPin = "1111",
                monthlyFee = 500L,
                expiryEpochMs = now + 25 * oneDayMs,
                suspended = false,
                devPhone = "01700000000",
                devPaymentInfo = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
                connectedDevices = listOf("মালিক ফোন", "কাউন্টার-১ (স্টাফ)", "মাঠকর্মী (স্টাফ)"),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Shop(
                id = "SHOP-2048",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                shopCode = "SHOP-2048",
                shopName = "শেফা মডেল ফার্মেসি",
                businessType = BusinessType.PHARMACY.name,
                ownerPhone = "01811334455",
                adminPin = "1234",
                staffPin = "1111",
                monthlyFee = 700L,
                expiryEpochMs = now + 2 * oneDayMs + 3_600_000L,
                suspended = false,
                devPhone = "01700000000",
                devPaymentInfo = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
                connectedDevices = listOf("মালিক ফোন", "ডিসপেনসারি-১ (স্টাফ)"),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Shop(
                id = "SHOP-3099",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                shopCode = "SHOP-3099",
                shopName = "সবুজ বাংলা নার্সারি",
                businessType = BusinessType.NURSERY.name,
                ownerPhone = "01911445566",
                adminPin = "1234",
                staffPin = "1111",
                monthlyFee = 500L,
                expiryEpochMs = now - 2 * oneDayMs,
                suspended = false,
                devPhone = "01700000000",
                devPaymentInfo = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
                connectedDevices = listOf("মালিক ফোন"),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    private val customersFlow = MutableStateFlow(
        listOf(
            Customer(
                id = "cust_101",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                customerCode = "101",
                name = "হাজী করিম উদ্দিন",
                phone = "01712000101",
                address = "পূর্ব বাজার, মিরপুর-১০",
                totalDue = 2450L,
                promiseDateEpochMs = now,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Customer(
                id = "cust_102",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                customerCode = "102",
                name = "মোঃ রফিকুল ইসলাম",
                phone = "01819000102",
                address = "শান্তিনগর রোড, বাসা-১২",
                totalDue = 1200L,
                promiseDateEpochMs = now,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Customer(
                id = "cust_1230",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                customerCode = "1230",
                name = "সালমা বেগম",
                phone = "01911001230",
                address = "কাজীপাড়া ৩নং গলি",
                totalDue = 650L,
                promiseDateEpochMs = now + 3 * oneDayMs,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Customer(
                id = "cust_201",
                shopId = "SHOP-2048",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                customerCode = "201",
                name = "আব্দুল মালেক",
                phone = "01715000201",
                address = "মেডিকেল মোড়",
                totalDue = 850L,
                promiseDateEpochMs = now,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    private val productsFlow = MutableStateFlow(
        listOf(
            Product(
                id = "prod_1", shopId = "SHOP-1024", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "মিনিকেট চাল (স্পেশাল)", unit = "কেজি", sellingPrice = 78L, purchasePrice = 70L, stockQty = 250L
            ),
            Product(
                id = "prod_2", shopId = "SHOP-1024", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "সয়াবিন তেল (রূপচাঁদা)", unit = "লিটার", sellingPrice = 175L, purchasePrice = 162L, stockQty = 80L
            ),
            Product(
                id = "prod_3", shopId = "SHOP-1024", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "মসুর ডাল (দেশি)", unit = "কেজি", sellingPrice = 140L, purchasePrice = 124L, stockQty = 120L
            ),
            Product(
                id = "prod_4", shopId = "SHOP-1024", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "চিনি (সাদা)", unit = "কেজি", sellingPrice = 135L, purchasePrice = 122L, stockQty = 90L
            ),
            Product(
                id = "prod_5", shopId = "SHOP-1024", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "আটা (তীর ২ কেজি)", unit = "প্যাকেট", sellingPrice = 115L, purchasePrice = 102L, stockQty = 60L
            ),
            Product(
                id = "prod_p1", shopId = "SHOP-2048", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "নাপা এক্সট্রা", unit = "পাতা", sellingPrice = 25L, purchasePrice = 21L, stockQty = 150L
            ),
            Product(
                id = "prod_p2", shopId = "SHOP-2048", ownerUid = "demo_uid", memberUids = listOf("demo_uid"),
                name = "সার্জেল ২০ মি.গ্রা.", unit = "পাতা", sellingPrice = 70L, purchasePrice = 58L, stockQty = 95L
            )
        )
    )

    private val vouchersFlow = MutableStateFlow(
        listOf(
            Voucher(
                id = "vch_1",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                voucherNo = "V-1001",
                customerId = "cust_101",
                customerCode = "101",
                customerName = "হাজী করিম উদ্দিন",
                customerPhone = "01712000101",
                voucherType = VoucherType.SALE.name,
                itemsSummary = "মিনিকেট চাল ৫ কেজি, সয়াবিন তেল ২ লিটার",
                items = listOf(
                    VoucherLineItem("prod_1", "মিনিকেট চাল (স্পেশাল)", "কেজি", 5L, 78L, 70L, 390L),
                    VoucherLineItem("prod_2", "সয়াবিন তেল (রূপচাঁদা)", "লিটার", 2L, 175L, 162L, 350L)
                ),
                previousDue = 2000L,
                purchaseTotal = 740L,
                costTotal = 674L,
                grandTotal = 2740L,
                paidAmount = 290L,
                newDue = 2450L,
                dateEpochMs = now - 3_600_000L,
                dayKey = todayKey,
                monthKey = monthKey,
                createdByName = "কাউন্টার-১",
                createdByRole = UserRole.STAFF.name,
                note = "আংশিক জমা",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Voucher(
                id = "vch_2",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                voucherNo = "V-1002",
                customerId = "cust_1230",
                customerCode = "1230",
                customerName = "সালমা বেগম",
                customerPhone = "01911001230",
                voucherType = VoucherType.SALE.name,
                itemsSummary = "চিনি ২ কেজি, মসুর ডাল ১ কেজি",
                items = listOf(
                    VoucherLineItem("prod_4", "চিনি (সাদা)", "কেজি", 2L, 135L, 122L, 270L),
                    VoucherLineItem("prod_3", "মসুর ডাল (দেশি)", "কেজি", 1L, 140L, 124L, 140L)
                ),
                previousDue = 650L,
                purchaseTotal = 410L,
                costTotal = 368L,
                grandTotal = 1060L,
                paidAmount = 410L,
                newDue = 650L,
                dateEpochMs = now - 1_800_000L,
                dayKey = todayKey,
                monthKey = monthKey,
                createdByName = "মালিক",
                createdByRole = UserRole.ADMIN.name,
                note = "নগদ পরিশোধ",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    private val expensesFlow = MutableStateFlow(
        listOf(
            Expense(
                id = "exp_1",
                shopId = "SHOP-1024",
                ownerUid = "demo_uid",
                memberUids = listOf("demo_uid"),
                title = "স্টাফ নাস্তা ও চা",
                category = "নাস্তা ও আপ্যায়ন",
                amount = 150L,
                dateEpochMs = now - 7_200_000L,
                dayKey = todayKey,
                monthKey = monthKey,
                createdByName = "মালিক",
                createdByRole = UserRole.ADMIN.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    override fun observeDeveloperConfig(): Flow<DeveloperConfig> = devConfigFlow

    override fun observeShops(): Flow<List<Shop>> = shopsFlow

    override fun observeShop(shopId: String): Flow<Shop?> =
        shopsFlow.map { list -> list.firstOrNull { it.id == shopId || it.shopCode == shopId } }

    override fun observeCustomers(shopId: String): Flow<List<Customer>> =
        customersFlow.map { list -> list.filter { it.shopId == shopId } }

    override fun observeProducts(shopId: String): Flow<List<Product>> =
        productsFlow.map { list -> list.filter { it.shopId == shopId } }

    override fun observeVouchers(shopId: String): Flow<List<Voucher>> =
        vouchersFlow.map { list ->
            list.filter { it.shopId == shopId }.sortedByDescending { it.dateEpochMs }
        }

    override fun observeExpenses(shopId: String): Flow<List<Expense>> =
        expensesFlow.map { list ->
            list.filter { it.shopId == shopId }.sortedByDescending { it.dateEpochMs }
        }

    override suspend fun ensureSeeded(): Result<Unit> = Result.success(Unit)

    override suspend fun updateDeveloperConfig(
        superAdminPin: String,
        devPhone: String,
        devPaymentInfo: String
    ): Result<Unit> {
        devConfigFlow.update {
            it.copy(
                superAdminPin = superAdminPin,
                devPhone = devPhone,
                devPaymentInfo = devPaymentInfo
            )
        }
        shopsFlow.update { list ->
            list.map { it.copy(devPhone = devPhone, devPaymentInfo = devPaymentInfo) }
        }
        return Result.success(Unit)
    }

    override suspend fun createShop(
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String,
        shopCode: String,
        adminPin: String,
        staffPin: String,
        monthlyFee: Long,
        expiryEpochMs: Long
    ): Result<Shop> {
        val code = BanglaFormat.normalizeShopCode(shopCode)
        if (shopsFlow.value.any { it.shopCode == code }) {
            return Result.failure(IllegalArgumentException("এই দোকান কোডটি আগে থেকেই রয়েছে"))
        }
        val cfg = devConfigFlow.value
        val newShop = Shop(
            id = code,
            ownerUid = "demo_uid",
            memberUids = listOf("demo_uid"),
            shopCode = code,
            shopName = shopName.trim(),
            businessType = businessType.name,
            ownerPhone = ownerPhone.trim(),
            adminPin = adminPin.trim(),
            staffPin = staffPin.trim(),
            monthlyFee = monthlyFee,
            expiryEpochMs = expiryEpochMs,
            suspended = false,
            devPhone = cfg.devPhone,
            devPaymentInfo = cfg.devPaymentInfo,
            connectedDevices = listOf("মালিক ফোন"),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        shopsFlow.update { listOf(newShop) + it }
        return Result.success(newShop)
    }

    override suspend fun extendShopSubscription(shopId: String, addDays: Long): Result<Unit> {
        val currentNow = System.currentTimeMillis()
        shopsFlow.update { list ->
            list.map { shop ->
                if (shop.id == shopId) {
                    val base = maxOf(shop.expiryEpochMs, currentNow)
                    shop.copy(expiryEpochMs = base + addDays * oneDayMs, suspended = false)
                } else shop
            }
        }
        return Result.success(Unit)
    }

    override suspend fun setShopSuspended(shopId: String, suspended: Boolean): Result<Unit> {
        shopsFlow.update { list ->
            list.map { shop -> if (shop.id == shopId) shop.copy(suspended = suspended) else shop }
        }
        return Result.success(Unit)
    }

    override suspend fun updateShopPins(
        shopId: String,
        adminPin: String,
        staffPin: String
    ): Result<Unit> {
        shopsFlow.update { list ->
            list.map { shop ->
                if (shop.id == shopId) shop.copy(adminPin = adminPin, staffPin = staffPin) else shop
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateShopProfile(
        shopId: String,
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String
    ): Result<Unit> {
        val cleanName = shopName.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("দোকানের নাম লিখুন"))
        }
        val cleanPhone = BanglaFormat.toAsciiDigits(ownerPhone).trim()
        shopsFlow.update { list ->
            list.map { shop ->
                if (shop.id == shopId) {
                    shop.copy(
                        shopName = cleanName,
                        businessType = businessType.name,
                        ownerPhone = cleanPhone
                    )
                } else shop
            }
        }
        return Result.success(Unit)
    }

    override suspend fun joinShopWithPin(
        shopCode: String,
        pin: String,
        role: UserRole,
        deviceName: String
    ): Result<Shop> {
        val normalizedCode = BanglaFormat.normalizeShopCode(shopCode)
        val normalizedPin = BanglaFormat.toAsciiDigits(pin).trim()
        val shop = shopsFlow.value.firstOrNull { it.shopCode == normalizedCode }
            ?: return Result.failure(IllegalArgumentException("দোকান কোড পাওয়া যায়নি"))

        val valid = when (role) {
            UserRole.ADMIN -> shop.adminPin == normalizedPin
            UserRole.STAFF -> shop.staffPin == normalizedPin || shop.adminPin == normalizedPin
        }
        if (!valid) {
            return Result.failure(IllegalArgumentException("ভুল পিন কোড! সঠিক পিন দিন।"))
        }

        val label = if (role == UserRole.STAFF && deviceName.isNotBlank()) {
            "${deviceName.trim()} (স্টাফ)"
        } else {
            "মালিক ফোন"
        }
        val updatedDevices = (shop.connectedDevices + label).distinct().takeLast(20)
        val updatedShop = shop.copy(connectedDevices = updatedDevices)
        shopsFlow.update { list -> list.map { if (it.id == shop.id) updatedShop else it } }
        return Result.success(updatedShop)
    }

    override suspend fun syncShopMembersIfNeeded(shop: Shop): Result<Unit> = Result.success(Unit)

    override suspend fun saveProduct(
        shop: Shop,
        existingProductId: String?,
        name: String,
        unit: String,
        sellingPrice: Long,
        purchasePrice: Long,
        stockQty: Long
    ): Result<Unit> {
        val id = existingProductId ?: "prod_${UUID.randomUUID().toString().take(8)}"
        val product = Product(
            id = id,
            shopId = shop.id,
            ownerUid = shop.ownerUid,
            memberUids = shop.memberUids,
            name = name.trim(),
            unit = unit.trim(),
            sellingPrice = sellingPrice,
            purchasePrice = purchasePrice,
            stockQty = stockQty,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        productsFlow.update { list ->
            if (existingProductId != null) {
                list.map { if (it.id == id) product else it }
            } else {
                listOf(product) + list
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteProduct(shopId: String, productId: String): Result<Unit> {
        productsFlow.update { list -> list.filterNot { it.shopId == shopId && it.id == productId } }
        return Result.success(Unit)
    }

    override suspend fun saveCustomer(
        shop: Shop,
        existingCustomerId: String?,
        customerCode: String,
        name: String,
        phone: String,
        address: String,
        totalDue: Long,
        promiseDateEpochMs: Long?
    ): Result<Customer> {
        val normalizedCode = BanglaFormat.normalizeCustomerCode(customerCode)
        val id = existingCustomerId ?: "cust_${normalizedCode}_${UUID.randomUUID().toString().take(4)}"
        val customer = Customer(
            id = id,
            shopId = shop.id,
            ownerUid = shop.ownerUid,
            memberUids = shop.memberUids,
            customerCode = normalizedCode,
            name = name.trim(),
            phone = BanglaFormat.toAsciiDigits(phone).trim(),
            address = address.trim(),
            totalDue = totalDue,
            promiseDateEpochMs = promiseDateEpochMs,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        customersFlow.update { list ->
            if (existingCustomerId != null) {
                list.map { if (it.id == id) customer else it }
            } else {
                listOf(customer) + list
            }
        }
        return Result.success(customer)
    }

    override suspend fun deleteCustomer(shopId: String, customerId: String): Result<Unit> {
        customersFlow.update { list -> list.filterNot { it.shopId == shopId && it.id == customerId } }
        return Result.success(Unit)
    }

    override suspend fun saveVoucherAndUpdateCustomer(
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
    ): Result<Voucher> {
        val normalizedCode = BanglaFormat.normalizeCustomerCode(customerCode)
        val prevDue = existingCustomer?.totalDue ?: openingOldDue
        val purchaseTotal = items.sumOf { it.lineTotal }
        val costTotal = items.sumOf { it.purchasePrice * it.qty }
        val grandTotal = prevDue + purchaseTotal
        val newDue = (grandTotal - paidAmount).coerceAtLeast(0L)
        val nowMs = System.currentTimeMillis()

        val savedCustomer = saveCustomer(
            shop = shop,
            existingCustomerId = existingCustomer?.id,
            customerCode = normalizedCode,
            name = customerName,
            phone = customerPhone,
            address = customerAddress,
            totalDue = newDue,
            promiseDateEpochMs = promiseDateEpochMs
        ).getOrThrow()

        // Deduct product stock locally
        if (items.isNotEmpty()) {
            productsFlow.update { list ->
                list.map { p ->
                    val qtySold = items.filter { it.productId == p.id }.sumOf { it.qty }
                    if (qtySold > 0) p.copy(stockQty = (p.stockQty - qtySold).coerceAtLeast(0L)) else p
                }
            }
        }

        val summary = items.joinToString(", ") {
            "${it.productName} ${BanglaFormat.toBanglaDigits(it.qty)} ${it.unit}"
        }.ifBlank { voucherType.labelBn }

        val voucher = Voucher(
            id = "vch_${UUID.randomUUID().toString().take(8)}",
            shopId = shop.id,
            ownerUid = shop.ownerUid,
            memberUids = shop.memberUids,
            voucherNo = "V-${(1000 + vouchersFlow.value.size + 1)}",
            customerId = savedCustomer.id,
            customerCode = savedCustomer.customerCode,
            customerName = savedCustomer.name,
            customerPhone = savedCustomer.phone,
            voucherType = voucherType.name,
            itemsSummary = summary,
            items = items,
            previousDue = prevDue,
            purchaseTotal = purchaseTotal,
            costTotal = costTotal,
            grandTotal = grandTotal,
            paidAmount = paidAmount,
            newDue = newDue,
            dateEpochMs = nowMs,
            dayKey = BanglaFormat.dayKeyFromEpoch(nowMs),
            monthKey = BanglaFormat.monthKeyFromEpoch(nowMs),
            createdByName = createdByName,
            createdByRole = createdByRole.name,
            note = note.trim(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        vouchersFlow.update { listOf(voucher) + it }
        return Result.success(voucher)
    }

    override suspend fun deleteVoucher(shopId: String, voucher: Voucher): Result<Unit> {
        vouchersFlow.update { list -> list.filterNot { it.shopId == shopId && it.id == voucher.id } }
        return Result.success(Unit)
    }

    override suspend fun addExpense(
        shop: Shop,
        title: String,
        category: String,
        amount: Long,
        createdByName: String,
        createdByRole: UserRole
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val expense = Expense(
            id = "exp_${UUID.randomUUID().toString().take(8)}",
            shopId = shop.id,
            ownerUid = shop.ownerUid,
            memberUids = shop.memberUids,
            title = title.trim(),
            category = category.trim(),
            amount = amount,
            dateEpochMs = nowMs,
            dayKey = BanglaFormat.dayKeyFromEpoch(nowMs),
            monthKey = BanglaFormat.monthKeyFromEpoch(nowMs),
            createdByName = createdByName,
            createdByRole = createdByRole.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        expensesFlow.update { listOf(expense) + it }
        return Result.success(Unit)
    }

    override suspend fun deleteExpense(shopId: String, expenseId: String): Result<Unit> {
        expensesFlow.update { list -> list.filterNot { it.shopId == shopId && it.id == expenseId } }
        return Result.success(Unit)
    }
}
