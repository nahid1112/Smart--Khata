const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_1";
const STAFF_UID = "staff_uid_2";
const OUTSIDER_UID = "outsider_uid_3";
const SHOP_ID = "SHOP-1024";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate() {
  return new Date(Date.now() - 2000);
}

function validShopPayload(ownerUid = OWNER_UID) {
  const now = pastDate();
  return {
    ownerUid,
    memberUids: [ownerUid],
    shopCode: "SHOP-1024",
    shopName: "বিসমিল্লাহ গ্রোসারি",
    businessType: "GROCERY",
    ownerPhone: "01711000000",
    adminPin: "1234",
    staffPin: "1111",
    monthlyFee: 500,
    expiryEpochMs: Date.now() + 30 * 86400000,
    suspended: false,
    devPhone: "01700000000",
    devPaymentInfo: "বিকাশ: ০১৭০০-০০০০০০",
    connectedDevices: ["মালিক ফোন"],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write shops or developer configs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").where("memberUids", "array-contains", OWNER_UID).get());
  await assertFails(unauthDb.collection("shops").doc(SHOP_ID).set(validShopPayload()));
  await assertFails(unauthDb.collection("developer_configs").doc(OWNER_UID).get());
});

test("Developer config is strictly isolated to owner", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    ownerDb.collection("developer_configs").doc(OWNER_UID).set({
      userId: OWNER_UID,
      superAdminPin: "9999",
      devPhone: "01700000000",
      devPaymentInfo: "bKash 01700000000",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(outsiderDb.collection("developer_configs").doc(OWNER_UID).get());
  await assertFails(
    outsiderDb.collection("developer_configs").doc(OWNER_UID).update({
      superAdminPin: "0000",
      updatedAt: pastDate(),
    })
  );
});

test("Owner creates shop, queries with memberUids filter, and outsider is denied", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  await assertSucceeds(ownerDb.collection("shops").doc(SHOP_ID).set(validShopPayload()));

  // Matches Kotlin query: .whereArrayContains("memberUids", uid)
  await assertSucceeds(
    ownerDb.collection("shops").where("memberUids", "array-contains", OWNER_UID).get()
  );

  // Unfiltered list must fail
  await assertFails(ownerDb.collection("shops").get());

  // Outsider cannot read or suspend
  await assertFails(outsiderDb.collection("shops").doc(SHOP_ID).get());
  await assertFails(
    outsiderDb.collection("shops").doc(SHOP_ID).update({
      suspended: true,
      updatedAt: pastDate(),
    })
  );
});

test("Staff device can join shop ONLY with valid PIN, fails with wrong PIN", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();

  await assertSucceeds(ownerDb.collection("shops").doc(SHOP_ID).set(validShopPayload()));

  // Wrong PIN fails
  await assertFails(
    staffDb.collection("shops").doc(SHOP_ID).update({
      memberUids: [OWNER_UID, STAFF_UID],
      lastJoinPin: "0000",
      connectedDevices: ["মালিক ফোন", "কাউন্টার-১ (স্টাফ)"],
      updatedAt: pastDate(),
    })
  );

  // Valid Staff PIN succeeds
  await assertSucceeds(
    staffDb.collection("shops").doc(SHOP_ID).update({
      memberUids: [OWNER_UID, STAFF_UID],
      lastJoinPin: "1111",
      connectedDevices: ["মালিক ফোন", "কাউন্টার-১ (স্টাফ)"],
      updatedAt: pastDate(),
    })
  );

  // Now staff/member can read shop and update shopName (while empty shopName fails)
  await assertSucceeds(staffDb.collection("shops").doc(SHOP_ID).get());
  await assertSucceeds(
    staffDb.collection("shops").doc(SHOP_ID).update({
      shopName: "নতুন বিসমিল্লাহ স্টোর",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    staffDb.collection("shops").doc(SHOP_ID).update({
      shopName: "",
      updatedAt: pastDate(),
    })
  );
});

test("Customers, products, vouchers, and expenses enforce membership, schema, and immutable fields", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(ownerDb.collection("shops").doc(SHOP_ID).set(validShopPayload()));

  // Customer create without @DocumentId 'id' field
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("customers").doc("cust_101").set({
      shopId: SHOP_ID,
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      customerCode: "101",
      name: "করিম মিয়া",
      phone: "01712345678",
      address: "মিরপুর",
      totalDue: 1500,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer query aligned with allow list
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("customers")
      .where("memberUids", "array-contains", OWNER_UID).get()
  );

  // Outsider cannot read or write customer
  await assertFails(
    outsiderDb.collection("shops").doc(SHOP_ID).collection("customers").doc("cust_101").get()
  );

  // Shadow update with ghost field fails
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("customers").doc("cust_101").update({
      totalDue: 0,
      ghostField: true,
      updatedAt: pastDate(),
    })
  );

  // Product create
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("products").doc("prod_1").set({
      shopId: SHOP_ID,
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      name: "মিনিকেট চাল",
      unit: "কেজি",
      sellingPrice: 75,
      purchasePrice: 68,
      stockQty: 100,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Voucher create
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("vouchers").doc("vch_1").set({
      shopId: SHOP_ID,
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      voucherNo: "V-1001",
      customerId: "cust_101",
      customerCode: "101",
      customerName: "করিম মিয়া",
      customerPhone: "01712345678",
      voucherType: "SALE",
      itemsSummary: "মিনিকেট চাল ২ কেজি",
      items: [{ productId: "prod_1", productName: "মিনিকেট চাল", unit: "কেজি", qty: 2, unitPrice: 75, purchasePrice: 68, lineTotal: 150 }],
      previousDue: 1500,
      purchaseTotal: 150,
      costTotal: 136,
      grandTotal: 1650,
      paidAmount: 500,
      newDue: 1150,
      dateEpochMs: Date.now(),
      dayKey: "2026-12-14",
      monthKey: "2026-12",
      createdByName: "মালিক",
      createdByRole: "ADMIN",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Expense create
  await assertSucceeds(
    ownerDb.collection("shops").doc(SHOP_ID).collection("expenses").doc("exp_1").set({
      shopId: SHOP_ID,
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      title: "দোকানের নাস্তা",
      category: "নাস্তা ও আপ্যায়ন",
      amount: 120,
      dateEpochMs: Date.now(),
      dayKey: "2026-12-14",
      monthKey: "2026-12",
      createdByName: "মালিক",
      createdByRole: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Tampered future timestamp must fail
  await assertFails(
    ownerDb.collection("shops").doc(SHOP_ID).collection("expenses").doc("exp_2").set({
      shopId: SHOP_ID,
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      title: "Future tamper",
      category: "অন্যান্য",
      amount: 100,
      dateEpochMs: Date.now(),
      dayKey: "2026-12-14",
      monthKey: "2026-12",
      createdByName: "মালিক",
      createdByRole: "ADMIN",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
