package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CloudBusinessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : BusinessRepository {

    override val isDemoMode: Boolean = false

    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("ক্লাউড ডেটা ব্যবহার করতে Google দিয়ে সাইন ইন করা আবশ্যক।")
    }

    override fun observeDeveloperConfig(): Flow<DeveloperConfig> = flow {
        val uid = requireUserId()
        val path = "developer_configs/$uid"
        emitAll(
            db.collection("developer_configs").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        DeveloperConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: DeveloperConfig(id = uid, userId = uid)
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    override fun observeShops(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Shop::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeShop(shopId: String): Flow<Shop?> = flow {
        val uid = requireUserId()
        val path = "shops/$shopId"
        emitAll(
            db.collection("shops").document(shopId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        Shop::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    override fun observeCustomers(shopId: String): Flow<List<Customer>> = flow {
        val uid = requireUserId()
        val path = "shops/$shopId/customers"
        emitAll(
            db.collection("shops").document(shopId).collection("customers")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeProducts(shopId: String): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "shops/$shopId/products"
        emitAll(
            db.collection("shops").document(shopId).collection("products")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeVouchers(shopId: String): Flow<List<Voucher>> = flow {
        val uid = requireUserId()
        val path = "shops/$shopId/vouchers"
        emitAll(
            db.collection("shops").document(shopId).collection("vouchers")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Voucher::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateEpochMs }
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeExpenses(shopId: String): Flow<List<Expense>> = flow {
        val uid = requireUserId()
        val path = "shops/$shopId/expenses"
        emitAll(
            db.collection("shops").document(shopId).collection("expenses")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Expense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateEpochMs }
                }
                .catch { error ->
                    handleFlowFailure(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleFlowFailure(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    override suspend fun ensureSeeded(): Result<Unit> {
        var currentPath = "developer_configs"
        return try {
            val uid = requireUserId()
            currentPath = "developer_configs/$uid"
            val devRef = db.collection("developer_configs").document(uid)
            val devSnap = devRef.get().await()
            if (!devSnap.exists()) {
                val cfg = DeveloperConfig(userId = uid)
                devRef.set(cfg.toCreateMap()).await()
            }

            currentPath = "shops"
            val existingShops = db.collection("shops")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()

            if (existingShops.isEmpty) {
                val shopId = "SHOP-${uid.take(4).uppercase()}-1024".replace(Regex("[^A-Z0-9\\-_]"), "X")
                val now = System.currentTimeMillis()
                val oneDayMs = 86_400_000L
                val shop = Shop(
                    id = shopId,
                    ownerUid = uid,
                    memberUids = listOf(uid),
                    shopCode = shopId,
                    shopName = "বিসমিল্লাহ গ্রোসারি এন্ড স্টোর",
                    businessType = BusinessType.GROCERY.name,
                    ownerPhone = "01711223344",
                    adminPin = "1234",
                    staffPin = "1111",
                    monthlyFee = 500L,
                    expiryEpochMs = now + 30L * oneDayMs,
                    suspended = false,
                    devPhone = "01700000000",
                    devPaymentInfo = "বিকাশ / নগদ (পার্সোনাল): ০১৭০০-০০০০০০",
                    connectedDevices = listOf("মালিক ফোন")
                )
                currentPath = "shops/$shopId"
                db.collection("shops").document(shopId).set(shop.toCreateMap()).await()

                val seedProducts = listOf(
                    Product(
                        shopId = shopId, ownerUid = uid, memberUids = listOf(uid),
                        name = "মিনিকেট চাল (স্পেশাল)", unit = "কেজি", sellingPrice = 78L, purchasePrice = 70L, stockQty = 200L
                    ),
                    Product(
                        shopId = shopId, ownerUid = uid, memberUids = listOf(uid),
                        name = "সয়াবিন তেল", unit = "লিটার", sellingPrice = 175L, purchasePrice = 162L, stockQty = 60L
                    ),
                    Product(
                        shopId = shopId, ownerUid = uid, memberUids = listOf(uid),
                        name = "মসুর ডাল (দেশি)", unit = "কেজি", sellingPrice = 140L, purchasePrice = 124L, stockQty = 90L
                    )
                )
                seedProducts.forEachIndexed { idx, prod ->
                    val pRef = db.collection("shops").document(shopId).collection("products").document("seed_p_$idx")
                    pRef.set(prod.toCreateMap()).await()
                }

                val cust = Customer(
                    shopId = shopId,
                    ownerUid = uid,
                    memberUids = listOf(uid),
                    customerCode = "101",
                    name = "হাজী করিম উদ্দিন",
                    phone = "01712000101",
                    address = "পূর্ব বাজার, মিরপুর",
                    totalDue = 1500L,
                    promiseDateEpochMs = now
                )
                db.collection("shops").document(shopId).collection("customers")
                    .document("seed_c_101").set(cust.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    override suspend fun updateDeveloperConfig(
        superAdminPin: String,
        devPhone: String,
        devPaymentInfo: String
    ): Result<Unit> {
        var path = "developer_configs"
        return try {
            val uid = requireUserId()
            require(superAdminPin.length in 4..12) { "পিন ৪ থেকে ১২ অক্ষরের হতে হবে" }
            path = "developer_configs/$uid"
            val docRef = db.collection("developer_configs").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "superAdminPin" to superAdminPin.trim(),
                        "devPhone" to devPhone.trim().take(40),
                        "devPaymentInfo" to devPaymentInfo.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val cfg = DeveloperConfig(
                    userId = uid,
                    superAdminPin = superAdminPin.trim(),
                    devPhone = devPhone.trim().take(40),
                    devPaymentInfo = devPaymentInfo.trim().take(200)
                )
                docRef.set(cfg.toCreateMap()).await()
            }

            // Propagate developer contact info to owned shops
            val ownedShops = db.collection("shops")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(Shop::class.java)
                .filter { it.ownerUid == uid }

            ownedShops.forEach { shop ->
                db.collection("shops").document(shop.id).update(
                    mapOf(
                        "devPhone" to devPhone.trim().take(40),
                        "devPaymentInfo" to devPaymentInfo.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        var path = "shops/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 3..32) { "দোকান কোড কমপক্ষে ৩ অক্ষরের হতে হবে" }
            require(shopName.isNotBlank()) { "দোকানের নাম লিখুন" }
            require(adminPin.length in 4..12 && staffPin.length in 4..12) { "পিন ৪ থেকে ১২ অক্ষরের হতে হবে" }

            val devSnap = db.collection("developer_configs").document(uid).get().await()
            val devCfg = devSnap.toObject(DeveloperConfig::class.java) ?: DeveloperConfig(userId = uid)

            val docRef = db.collection("shops").document(code)
            path = docRef.path
            val shop = Shop(
                id = code,
                ownerUid = uid,
                memberUids = listOf(uid),
                shopCode = code,
                shopName = shopName.trim().take(120),
                businessType = businessType.name,
                ownerPhone = BanglaFormat.toAsciiDigits(ownerPhone).trim().take(40),
                adminPin = BanglaFormat.toAsciiDigits(adminPin).trim().take(12),
                staffPin = BanglaFormat.toAsciiDigits(staffPin).trim().take(12),
                monthlyFee = monthlyFee.coerceAtLeast(0L),
                expiryEpochMs = expiryEpochMs.coerceAtLeast(1L),
                suspended = false,
                devPhone = devCfg.devPhone,
                devPaymentInfo = devCfg.devPaymentInfo,
                connectedDevices = listOf("মালিক ফোন")
            )
            docRef.set(shop.toCreateMap()).await()
            Result.success(shop)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun extendShopSubscription(shopId: String, addDays: Long): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            val docRef = db.collection("shops").document(shopId)
            val snap = docRef.get().await()
            val shop = snap.toObject(Shop::class.java) ?: error("দোকান পাওয়া যায়নি")
            val base = maxOf(shop.expiryEpochMs, System.currentTimeMillis())
            val newExpiry = base + addDays * 86_400_000L
            docRef.update(
                mapOf(
                    "expiryEpochMs" to newExpiry,
                    "suspended" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setShopSuspended(shopId: String, suspended: Boolean): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateShopPins(
        shopId: String,
        adminPin: String,
        staffPin: String
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            require(adminPin.length in 4..12 && staffPin.length in 4..12) { "পিন ৪ থেকে ১২ অক্ষরের হতে হবে" }
            db.collection("shops").document(shopId).update(
                mapOf(
                    "adminPin" to BanglaFormat.toAsciiDigits(adminPin).trim(),
                    "staffPin" to BanglaFormat.toAsciiDigits(staffPin).trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateShopProfile(
        shopId: String,
        shopName: String,
        businessType: BusinessType,
        ownerPhone: String
    ): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            val cleanName = shopName.trim().take(120)
            require(cleanName.isNotBlank()) { "দোকানের নাম লিখুন" }
            val cleanPhone = BanglaFormat.toAsciiDigits(ownerPhone).trim().take(40)
            db.collection("shops").document(shopId).update(
                mapOf(
                    "shopName" to cleanName,
                    "businessType" to businessType.name,
                    "ownerPhone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun joinShopWithPin(
        shopCode: String,
        pin: String,
        role: UserRole,
        deviceName: String
    ): Result<Shop> {
        val code = BanglaFormat.normalizeShopCode(shopCode)
        val cleanPin = BanglaFormat.toAsciiDigits(pin).trim()
        val path = "shops/$code"
        return try {
            val uid = requireUserId()
            require(code.isNotBlank()) { "দোকান কোড লিখুন" }
            require(cleanPin.length in 4..12) { "সঠিক পিন কোড দিন" }

            // First check if user already has access to this shop via memberUids query
            val existingQuery = db.collection("shops")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.shopCode == code || it.id == code }

            val deviceLabel = if (role == UserRole.STAFF && deviceName.isNotBlank()) {
                "${deviceName.trim().take(40)} (স্টাফ)"
            } else {
                "মালিক ফোন"
            }

            if (existingQuery != null) {
                val pinValid = when (role) {
                    UserRole.ADMIN -> existingQuery.adminPin == cleanPin
                    UserRole.STAFF -> existingQuery.staffPin == cleanPin || existingQuery.adminPin == cleanPin
                }
                if (!pinValid) {
                    return Result.failure(IllegalArgumentException("ভুল পিন কোড! সঠিক পিন দিন।"))
                }
                val updatedDevices = (existingQuery.connectedDevices + deviceLabel).distinct().takeLast(20)
                if (updatedDevices != existingQuery.connectedDevices) {
                    db.collection("shops").document(existingQuery.id).update(
                        mapOf(
                            "connectedDevices" to updatedDevices,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existingQuery.copy(connectedDevices = updatedDevices))
            }

            // Cross-device Google account join: validate PIN directly via Firestore rules on update
            val docRef = db.collection("shops").document(code)
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "lastJoinPin" to cleanPin,
                    "connectedDevices" to FieldValue.arrayUnion(deviceLabel),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val joinedShop = docRef.get().await()
                .toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: error("দোকানের তথ্য লোড করা যায়নি")
            Result.success(joinedShop)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            val msg = if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "ভুল দোকান কোড অথবা ভুল পিন কোড"
            } else {
                e.localizedMessage ?: "লগইন করতে সমস্যা হয়েছে"
            }
            Result.failure(IllegalArgumentException(msg))
        }
    }

    override suspend fun syncShopMembersIfNeeded(shop: Shop): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            if (shop.memberUids.size <= 1) return Result.success(Unit)
            val targetMembers = shop.memberUids.take(25)
            val shopRef = db.collection("shops").document(shop.id)

            listOf("customers", "products", "vouchers", "expenses").forEach { subCol ->
                val docs = shopRef.collection(subCol)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                docs.documents.forEach { doc ->
                    val existingMembers = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    if (!existingMembers.containsAll(targetMembers)) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to targetMembers,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveProduct(
        shop: Shop,
        existingProductId: String?,
        name: String,
        unit: String,
        sellingPrice: Long,
        purchasePrice: Long,
        stockQty: Long
    ): Result<Unit> {
        val productId = existingProductId ?: "prod_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "shops/${shop.id}/products/$productId"
        return try {
            requireUserId()
            require(name.isNotBlank()) { "পণ্যের নাম লিখুন" }
            val docRef = db.collection("shops").document(shop.id).collection("products").document(productId)
            if (existingProductId != null) {
                docRef.update(
                    mapOf(
                        "name" to name.trim().take(120),
                        "unit" to unit.trim().ifBlank { "পিস" }.take(30),
                        "sellingPrice" to sellingPrice.coerceAtLeast(0L),
                        "purchasePrice" to purchasePrice.coerceAtLeast(0L),
                        "stockQty" to stockQty.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val product = Product(
                    shopId = shop.id,
                    ownerUid = shop.ownerUid,
                    memberUids = shop.memberUids,
                    name = name.trim().take(120),
                    unit = unit.trim().ifBlank { "পিস" }.take(30),
                    sellingPrice = sellingPrice.coerceAtLeast(0L),
                    purchasePrice = purchasePrice.coerceAtLeast(0L),
                    stockQty = stockQty.coerceAtLeast(0L)
                )
                docRef.set(product.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(shopId: String, productId: String): Result<Unit> {
        val path = "shops/$shopId/products/$productId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
        val code = BanglaFormat.normalizeCustomerCode(customerCode)
        val customerId = existingCustomerId ?: "cust_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "shops/${shop.id}/customers/$customerId"
        return try {
            requireUserId()
            require(code.isNotBlank()) { "কাস্টমার আইডি দিন" }
            require(name.isNotBlank()) { "কাস্টমারের নাম লিখুন" }

            val docRef = db.collection("shops").document(shop.id).collection("customers").document(customerId)
            val cleanPhone = BanglaFormat.toAsciiDigits(phone).trim().take(40)
            val cleanAddress = address.trim().take(250)
            val safeDue = totalDue.coerceAtLeast(0L)

            if (existingCustomerId != null) {
                val updates = mutableMapOf<String, Any>(
                    "name" to name.trim().take(120),
                    "phone" to cleanPhone,
                    "address" to cleanAddress,
                    "totalDue" to safeDue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (promiseDateEpochMs != null) {
                    updates["promiseDateEpochMs"] = promiseDateEpochMs
                }
                docRef.update(updates).await()
            } else {
                val customer = Customer(
                    shopId = shop.id,
                    ownerUid = shop.ownerUid,
                    memberUids = shop.memberUids,
                    customerCode = code.take(20),
                    name = name.trim().take(120),
                    phone = cleanPhone,
                    address = cleanAddress,
                    totalDue = safeDue,
                    promiseDateEpochMs = promiseDateEpochMs
                )
                docRef.set(customer.toCreateMap()).await()
            }

            Result.success(
                Customer(
                    id = customerId,
                    shopId = shop.id,
                    ownerUid = shop.ownerUid,
                    memberUids = shop.memberUids,
                    customerCode = code,
                    name = name.trim(),
                    phone = cleanPhone,
                    address = cleanAddress,
                    totalDue = safeDue,
                    promiseDateEpochMs = promiseDateEpochMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomer(shopId: String, customerId: String): Result<Unit> {
        val path = "shops/$shopId/customers/$customerId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("customers").document(customerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
        val voucherId = "vch_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "shops/${shop.id}/vouchers/$voucherId"
        return try {
            requireUserId()
            val prevDue = (existingCustomer?.totalDue ?: openingOldDue).coerceAtLeast(0L)
            val purchaseTotal = items.sumOf { it.lineTotal }.coerceAtLeast(0L)
            val costTotal = items.sumOf { it.purchasePrice * it.qty }.coerceAtLeast(0L)
            val grandTotal = (prevDue + purchaseTotal).coerceAtLeast(0L)
            val safePaid = paidAmount.coerceAtLeast(0L)
            val newDue = (grandTotal - safePaid).coerceAtLeast(0L)
            val nowMs = System.currentTimeMillis()

            val savedCustomer = saveCustomer(
                shop = shop,
                existingCustomerId = existingCustomer?.id,
                customerCode = customerCode,
                name = customerName,
                phone = customerPhone,
                address = customerAddress,
                totalDue = newDue,
                promiseDateEpochMs = promiseDateEpochMs
            ).getOrThrow()

            // Deduct product stock safely
            items.filter { it.productId.isNotBlank() && !it.productId.startsWith("custom_") }
                .groupBy { it.productId }
                .forEach { (prodId, prodItems) ->
                    val qtySold = prodItems.sumOf { it.qty }
                    val prodRef = db.collection("shops").document(shop.id).collection("products").document(prodId)
                    val snap = runCatching { prodRef.get().await() }.getOrNull()
                    if (snap != null && snap.exists()) {
                        val currentStock = snap.getLong("stockQty") ?: 0L
                        prodRef.update(
                            mapOf(
                                "stockQty" to (currentStock - qtySold).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

            val summary = items.joinToString(", ") {
                "${it.productName} ${BanglaFormat.toBanglaDigits(it.qty)} ${it.unit}"
            }.ifBlank { voucherType.labelBn }.take(1400)

            val voucher = Voucher(
                id = voucherId,
                shopId = shop.id,
                ownerUid = shop.ownerUid,
                memberUids = shop.memberUids,
                voucherNo = "V-${(nowMs % 90000L + 10000L)}",
                customerId = savedCustomer.id,
                customerCode = savedCustomer.customerCode,
                customerName = savedCustomer.name,
                customerPhone = savedCustomer.phone,
                voucherType = voucherType.name,
                itemsSummary = summary,
                items = items.take(50),
                previousDue = prevDue,
                purchaseTotal = purchaseTotal,
                costTotal = costTotal,
                grandTotal = grandTotal,
                paidAmount = safePaid,
                newDue = newDue,
                dateEpochMs = nowMs,
                dayKey = BanglaFormat.dayKeyFromEpoch(nowMs),
                monthKey = BanglaFormat.monthKeyFromEpoch(nowMs),
                createdByName = createdByName.ifBlank { "ব্যবহারকারী" }.take(60),
                createdByRole = createdByRole.name,
                note = note.trim().take(400)
            )
            db.collection("shops").document(shop.id).collection("vouchers")
                .document(voucherId).set(voucher.toCreateMap()).await()
            Result.success(voucher)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteVoucher(shopId: String, voucher: Voucher): Result<Unit> {
        val path = "shops/$shopId/vouchers/${voucher.id}"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("vouchers").document(voucher.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addExpense(
        shop: Shop,
        title: String,
        category: String,
        amount: Long,
        createdByName: String,
        createdByRole: UserRole
    ): Result<Unit> {
        val expenseId = "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "shops/${shop.id}/expenses/$expenseId"
        return try {
            requireUserId()
            require(title.isNotBlank()) { "খরচের বিবরণ লিখুন" }
            require(amount > 0L) { "সঠিক পরিমাণ লিখুন" }
            val nowMs = System.currentTimeMillis()
            val expense = Expense(
                shopId = shop.id,
                ownerUid = shop.ownerUid,
                memberUids = shop.memberUids,
                title = title.trim().take(150),
                category = category.trim().ifBlank { "অন্যান্য" }.take(60),
                amount = amount,
                dateEpochMs = nowMs,
                dayKey = BanglaFormat.dayKeyFromEpoch(nowMs),
                monthKey = BanglaFormat.monthKeyFromEpoch(nowMs),
                createdByName = createdByName.ifBlank { "ব্যবহারকারী" }.take(60),
                createdByRole = createdByRole.name
            )
            db.collection("shops").document(shop.id).collection("expenses")
                .document(expenseId).set(expense.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(shopId: String, expenseId: String): Result<Unit> {
        val path = "shops/$shopId/expenses/$expenseId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                firestore.firestoreSettings = settings
            }
            return firestore
        }
    }
}
