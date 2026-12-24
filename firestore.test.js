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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles, subscriptions, or payment_events", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("subscriptions").doc(ALICE_UID).get());
  await assertFails(db.collection("payment_events").doc("pay_1").get());
  await assertFails(
    db.collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create and update their own profile without privilege escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / privilege escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isPro: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user access
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack" }));
  await assertFails(bobDb.collection("users").get());
});

test("Subscription doc is strictly owner-read-only; client cannot forge ACTIVE status", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("subscriptions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      status: "ACTIVE",
      planId: "monthly_pro",
      expiresAt: new Date(Date.now() + 30 * 86400000),
      lastPaymentId: "pay_verified_123",
      currency: "XOF",
      network: "mtn_bj",
      updatedAt: new Date(Date.now() - 1000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner can read own subscription
  await assertSucceeds(aliceDb.collection("subscriptions").doc(ALICE_UID).get());

  // Cross-user read & list denied
  await assertFails(bobDb.collection("subscriptions").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("subscriptions").get());

  // Client CANNOT create, update, or delete subscription status
  await assertFails(
    aliceDb.collection("subscriptions").doc(ALICE_UID).update({
      status: "ACTIVE",
      expiresAt: new Date(Date.now() + 365 * 86400000),
    })
  );
  await assertFails(
    bobDb.collection("subscriptions").doc(BOB_UID).set({
      userId: BOB_UID,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("subscriptions").doc(ALICE_UID).delete());
});

test("payment_events ledger is completely inaccessible from client SDKs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("payment_events").doc("pay_1").get());
  await assertFails(aliceDb.collection("payment_events").get());
  await assertFails(
    aliceDb.collection("payment_events").doc("pay_1").set({
      paymentId: "pay_1",
      userId: ALICE_UID,
      status: "SUCCESS",
    })
  );
});
