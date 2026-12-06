const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write any user finance collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        name: "Lunch",
        taka: 200,
        comment: "",
        paid: false,
        dateKey: 20261206,
        yearMonth: 202612,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can create/update profile, categories, subcategories (with batch), monthly income, and expenses", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // User profile create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@gmail.com",
      localMigrated: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      localMigrated: true,
      updatedAt: updated,
    })
  );

  // Batch create Category + Subcategory (exercises existsAfter)
  const batch = aliceDb.batch();
  const catRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("categories")
    .doc("cat_bills");
  const subRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subcategories")
    .doc("sub_wifi");

  batch.set(catRef, {
    name: "Bills & Wifi",
    colorHex: 0xffb6c4ff,
    iconKey: "receipt",
    active: true,
    sortOrder: 0,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(subRef, {
    categoryId: "cat_bills",
    name: "Wifi Bill",
    active: true,
    sortOrder: 0,
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Monthly Income create & update
  const incRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("monthly_incomes")
    .doc("202612");
  await assertSucceeds(
    incRef.set({
      yearMonth: 202612,
      totalIncome: 30000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    incRef.update({
      totalIncome: 32000,
      updatedAt: updated,
    })
  );

  // Expense create (with categoryId & subcategoryId), month query, and partial status toggle
  const expRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("expenses")
    .doc("exp_wifi");
  await assertSucceeds(
    expRef.set({
      name: "Wifi Bill",
      taka: 1000,
      comment: "Dec bill",
      paid: false,
      dateKey: 20261206,
      yearMonth: 202612,
      categoryId: "cat_bills",
      subcategoryId: "sub_wifi",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .where("yearMonth", "==", 202612)
      .get()
  );

  await assertSucceeds(
    expRef.update({
      paid: true,
      updatedAt: updated,
    })
  );

  // Expense without optional categoryId/subcategoryId succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_misc")
      .set({
        name: "Snacks",
        taka: 50,
        comment: "",
        paid: true,
        dateKey: 20261206,
        yearMonth: 202612,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Rejects cross-user access, ghost fields, immutable createdAt changes, and orphaned subcategories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      name: "Tea",
      taka: 20,
      comment: "",
      paid: false,
      dateKey: 20261206,
      yearMonth: 202612,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's data
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .update({ paid: true, updatedAt: new Date(Date.now() - 1000) })
  );

  // Rejects @DocumentId `id` field or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_2").set({
      id: "exp_2",
      name: "Bad",
      taka: 10,
      comment: "",
      paid: false,
      dateKey: 20261206,
      yearMonth: 202612,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rejects modifying createdAt
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .update({
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Rejects orphaned subcategory (non-existent category)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subcategories")
      .doc("sub_orphan")
      .set({
        categoryId: "missing_cat",
        name: "Orphan",
        active: true,
        sortOrder: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_future").set({
      name: "Future",
      taka: 100,
      comment: "",
      paid: false,
      dateKey: 20261206,
      yearMonth: 202612,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
