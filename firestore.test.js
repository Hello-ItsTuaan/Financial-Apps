const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsPast(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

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

test("Unauthenticated user cannot read or write any finance collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wallets").doc("w1").set({
      userId: ALICE_UID,
      name: "Tiền mặt",
      walletType: "CASH",
      currencyCode: "VND",
      balance: 1000000,
      creditLimit: 0,
      colorHex: "#059669",
      iconName: "payments",
      archived: false,
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or write Alice's collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = tsPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("w_cash").set({
      userId: ALICE_UID,
      name: "Ví tiền mặt",
      walletType: "CASH",
      currencyCode: "VND",
      balance: 500000,
      creditLimit: 0,
      colorHex: "#059669",
      iconName: "payments",
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wallets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wallets").doc("w_cash").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").doc("w_cash").update({
      balance: 0,
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wallets").doc("w_cash").delete());
});

test("UserProfile create, update, shadow-field rejection, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = tsPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      defaultCurrency: "VND",
      budgetMode: "CATEGORY",
      monthlyIncomeTarget: 0,
      privacyMode: false,
      darkThemeMode: "SYSTEM",
      noSpendStreak: 0,
      exchangeRates: { VND: 1.0, USD: 25400.0 },
      seeded: true,
      onboardingCompleted: false,
      largeTextMode: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Bác Minh Tuấn",
      avatarUri: "preset:elder_man",
      incomeSources: ["Lương hưu", "Cho thuê phòng"],
      privacyMode: true,
      noSpendStreak: 4,
      onboardingCompleted: true,
      largeTextMode: true,
      updatedAt: tsPast(1000),
    })
  );

  // Reject shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: tsPast(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: tsPast(100),
      updatedAt: tsPast(100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      privacyMode: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Transactions, Categories, and Budgets: Kotlin payloads and list queries succeed; @DocumentId id key rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = tsPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_food").set({
      userId: ALICE_UID,
      name: "Ăn uống",
      txType: "EXPENSE",
      ruleGroup: "NEEDS",
      fixedCost: false,
      subcategories: ["Cà phê", "Ăn trưa", "Siêu thị"],
      colorHex: "#F59E0B",
      iconName: "restaurant",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "EXPENSE",
      originalAmount: 10.5,
      currencyCode: "USD",
      exchangeRateToVnd: 25400.0,
      amountInVnd: 266700.0,
      walletId: "w_cash",
      categoryId: "cat_food",
      subcategory: "Ăn trưa",
      tags: ["cong-viec", "trua"],
      splitItems: [{ categoryId: "cat_food", categoryName: "Ăn uống", amountInVnd: 266700.0 }],
      note: "Cơm trưa văn phòng",
      merchant: "Bếp Nhà",
      occurredAtEpochMs: Date.now() - 3600000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject storing @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      id: "tx_bad",
      userId: ALICE_UID,
      txType: "EXPENSE",
      originalAmount: 50000,
      currencyCode: "VND",
      exchangeRateToVnd: 1.0,
      amountInVnd: 50000,
      walletId: "w_cash",
      categoryId: "cat_food",
      tags: [],
      splitItems: [],
      occurredAtEpochMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("b_food_2026_12").set({
      userId: ALICE_UID,
      categoryId: "cat_food",
      monthKey: "2026-12",
      limitVnd: 4000000,
      rolloverEnabled: true,
      rolloverBalanceVnd: 250000,
      alertThresholdPercent: 80,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("RecurringBills, Debts, Goals, Templates, and Cooling Wishlist enforce schema and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = tsPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurringBills").doc("bill_net").set({
      userId: ALICE_UID,
      title: "Internet Cáp quang",
      amount: 280000,
      currencyCode: "VND",
      cycle: "MONTHLY",
      nextDueEpochMs: Date.now() + 86400000 * 3,
      walletId: "w_bank",
      categoryId: "cat_bills",
      active: true,
      reminderDaysBefore: 3,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set({
      userId: ALICE_UID,
      debtType: "LEND",
      personName: "Minh Anh",
      totalAmountVnd: 2000000,
      paidAmountVnd: 500000,
      status: "ACTIVE",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Settle debt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paidAmountVnd: 2000000,
      status: "SETTLED",
      updatedAt: tsPast(1000),
    })
  );

  // Terminal state lock: cannot mutate SETTLED debt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paidAmountVnd: 1000000,
      status: "ACTIVE",
      updatedAt: tsPast(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Quỹ khẩn cấp 6 tháng",
      targetAmountVnd: 60000000,
      savedAmountVnd: 15000000,
      colorHex: "#059669",
      status: "ACTIVE",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("templates").doc("tpl_coffee").set({
      userId: ALICE_UID,
      title: "Cà phê sáng",
      txType: "EXPENSE",
      amountInVnd: 35000,
      walletId: "w_cash",
      categoryId: "cat_food",
      subcategory: "Cà phê",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("wish_1").set({
      userId: ALICE_UID,
      title: "Tai nghe chống ồn",
      priceVnd: 4500000,
      addedEpochMs: Date.now() - 7200000,
      coolingHours: 48,
      decision: "WAITING",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("wish_1").update({
      decision: "SKIPPED",
      updatedAt: tsPast(500),
    })
  );

  // Terminal state lock: cannot flip SKIPPED back to WAITING
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("wish_1").update({
      decision: "WAITING",
      updatedAt: tsPast(200),
    })
  );
});
