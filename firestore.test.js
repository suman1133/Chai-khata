const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_merchant_01";
const BOB_UID = "bob_merchant_02";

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

test("Unauthenticated user cannot read or write creditors, teaItems, or transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("creditors").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("teaItems").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").set({
      userId: ALICE_UID,
      name: "Himalaya Tea House",
      phone: "9841000000",
      address: "Thamel",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner can create and partially update Creditor with optional GPS coordinates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create without optional location fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").set({
      userId: ALICE_UID,
      name: "Everest Mart",
      phone: "9801234567",
      address: "Patan",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update with pinned coordinates
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").update({
      latitude: 27.671,
      longitude: 85.324,
      locationLabel: "Patan Durbar Road",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field or @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_2").set({
      id: "cred_2",
      userId: ALICE_UID,
      name: "Bad Doc",
      phone: "",
      address: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid latitude out of bounds
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").update({
      latitude: 95.0,
      longitude: 85.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can create, restock, and query TeaItems; rejects negative stock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").doc("tea_1").set({
      userId: ALICE_UID,
      name: "Ilam Orthodox",
      grade: "Orthodox",
      stockKg: 100.0,
      defaultRatePerKg: 850.0,
      defaultBagSizeKg: 25.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Restock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").doc("tea_1").update({
      stockKg: 150.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative stock
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").doc("tea_1").update({
      stockKg: -5.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").get()
  );
});

test("Authenticated owner can atomically assign tea and record payment; rejects orphan/tampered transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("creditors").doc("cred_1").set({
      userId: ALICE_UID,
      name: "Koshi Kirana",
      phone: "9811112222",
      address: "Biratnagar",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").doc("tea_1").set({
      userId: ALICE_UID,
      name: "Assam CTC",
      grade: "CTC",
      stockKg: 100.0,
      defaultRatePerKg: 420.0,
      defaultBagSizeKg: 25.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Atomic batch: deduct tea stock + create ASSIGN_TEA transaction
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID).collection("teaItems").doc("tea_1"), {
    stockKg: 45.0,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1"), {
    userId: ALICE_UID,
    creditorId: "cred_1",
    teaItemId: "tea_1",
    teaNameSnapshot: "Assam CTC",
    type: "ASSIGN_TEA",
    bags: 2.0,
    bagSizeKg: 25.0,
    looseKg: 5.0,
    quantityKg: 55.0,
    ratePerKg: 420.0,
    amount: 23100.0,
    note: "2 bags x 25kg",
    createdAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Record PAYMENT (omits teaItemId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      creditorId: "cred_1",
      teaNameSnapshot: "",
      type: "PAYMENT",
      bags: 0.0,
      bagSizeKg: 0.0,
      looseKg: 0.0,
      quantityKg: 0.0,
      ratePerKg: 0.0,
      amount: 10000.0,
      note: "eSewa QR",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Transactions are immutable (update rejected)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").update({
      amount: 1.0,
    })
  );

  // Orphan creditorId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_3").set({
      userId: ALICE_UID,
      creditorId: "nonexistent_cred",
      teaNameSnapshot: "",
      type: "PAYMENT",
      bags: 0.0,
      bagSizeKg: 0.0,
      looseKg: 0.0,
      quantityKg: 0.0,
      ratePerKg: 0.0,
      amount: 500.0,
      note: "Cash",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_4").set({
      userId: ALICE_UID,
      creditorId: "cred_1",
      teaNameSnapshot: "",
      type: "PAYMENT",
      bags: 0.0,
      bagSizeKg: 0.0,
      looseKg: 0.0,
      quantityKg: 0.0,
      ratePerKg: 0.0,
      amount: 500.0,
      note: "Future",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    const now = new Date(Date.now() - 5000);
    await adminDb.collection("users").doc(ALICE_UID).collection("creditors").doc("alice_c1").set({
      userId: ALICE_UID,
      name: "Alice Customer",
      phone: "9841111111",
      address: "Kathmandu",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("creditors").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("creditors").doc("alice_c1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("creditors").doc("alice_c1").delete());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("creditors").doc("bob_inject").set({
      userId: BOB_UID,
      name: "Injected",
      phone: "",
      address: "",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
