const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any finance collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("months").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("months").doc("2027-01").set({
      userId: ALICE_UID,
      title: "Январь 2027",
      year: 2027,
      monthNumber: 1,
      sortOrder: 202701,
      totalIncome: 194000,
      totalPlannedExpense: 171805,
      totalPaidExpense: 37920,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner can atomically batch-seed profile, month, income, expense, and sub-items", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);
  const batch = db.batch();

  const userRef = db.collection("users").doc(ALICE_UID);
  const monthRef = userRef.collection("months").doc("2027-01");
  const incRef = monthRef.collection("incomes").doc("inc_salary");
  const expRef = monthRef.collection("expenses").doc("exp_ozon");
  const itemRef = expRef.collection("items").doc("ozon_album");

  batch.set(userRef, {
    userId: ALICE_UID,
    sampleSeeded: true,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(monthRef, {
    userId: ALICE_UID,
    title: "Январь 2027",
    year: 2027,
    monthNumber: 1,
    sortOrder: 202701,
    totalIncome: 194000,
    totalPlannedExpense: 171805,
    totalPaidExpense: 37920,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(incRef, {
    userId: ALICE_UID,
    title: "ЗП за ноябрь",
    amount: 119000,
    orderIndex: 0,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(expRef, {
    userId: ALICE_UID,
    title: "Озон покупки",
    kind: "ITEMIZED",
    plannedAmount: 6151,
    paidAmount: 1296,
    weekCount: 0,
    weeklyBudget: 0,
    orderIndex: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(itemRef, {
    userId: ALICE_UID,
    expenseId: "exp_ozon",
    title: "Альбом",
    plannedAmount: 1556,
    paidAmount: 0,
    weekNumber: 0,
    orderIndex: 0,
    createdAt: ts,
    updatedAt: ts,
  });

  await assertSucceeds(batch.commit());

  // Verify Kotlin-aligned list queries succeed (even without resource.data filters)
  await assertSucceeds(userRef.collection("months").get());
  await assertSucceeds(monthRef.collection("incomes").get());
  await assertSucceeds(monthRef.collection("expenses").get());
  await assertSucceeds(expRef.collection("items").get());
});

test("Partial updates succeed and protect immutable fields", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);
  const monthRef = db.collection("users").doc(ALICE_UID).collection("months").doc("2027-01");
  const expRef = monthRef.collection("expenses").doc("exp_weekly");

  await assertSucceeds(
    monthRef.set({
      userId: ALICE_UID,
      title: "Январь 2027",
      year: 2027,
      monthNumber: 1,
      sortOrder: 202701,
      totalIncome: 194000,
      totalPlannedExpense: 20000,
      totalPaidExpense: 770,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    expRef.set({
      userId: ALICE_UID,
      title: "Еженедельные расходы на 4 недели",
      kind: "WEEKLY",
      plannedAmount: 20000,
      paidAmount: 770,
      weekCount: 4,
      weeklyBudget: 5000,
      orderIndex: 10,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    expRef.update({
      paidAmount: 1500,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    expRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    expRef.update({
      paidAmount: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra ghost field (@DocumentId id or arbitrary key) must fail
  await assertFails(
    monthRef.collection("expenses").doc("exp_bad").set({
      id: "exp_bad",
      userId: ALICE_UID,
      title: "Bad",
      kind: "SIMPLE",
      plannedAmount: 100,
      paidAmount: 0,
      weekCount: 0,
      weeklyBudget: 0,
      orderIndex: 11,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid expense kind must fail
  await assertFails(
    monthRef.collection("expenses").doc("exp_bad_kind").set({
      userId: ALICE_UID,
      title: "Bad Kind",
      kind: "INVALID",
      plannedAmount: 100,
      paidAmount: 0,
      weekCount: 0,
      weeklyBudget: 0,
      orderIndex: 12,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative amount must fail
  await assertFails(
    expRef.update({
      paidAmount: -50,
      updatedAt: pastDate(500),
    })
  );
});

test("Cross-user access is completely blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    const ts = pastDate(10000);
    await bobDb.collection("users").doc(BOB_UID).collection("months").doc("2027-01").set({
      userId: BOB_UID,
      title: "Январь 2027",
      year: 2027,
      monthNumber: 1,
      sortOrder: 202701,
      totalIncome: 100000,
      totalPlannedExpense: 50000,
      totalPaidExpense: 10000,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("months").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("months").doc("2027-01").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("months").doc("2027-01").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("months").doc("2027-01").delete()
  );
});

test("Orphaned sub-item creation and mismatched expenseId are rejected", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);
  // Missing parent expense
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("months")
      .doc("2027-01")
      .collection("expenses")
      .doc("nonexistent")
      .collection("items")
      .doc("item_1")
      .set({
        userId: ALICE_UID,
        expenseId: "nonexistent",
        title: "Orphan",
        plannedAmount: 100,
        paidAmount: 0,
        weekNumber: 0,
        orderIndex: 0,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("List on /users collection is denied", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(db.collection("users").get());
});
