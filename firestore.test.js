const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rider_101";
const BOB_UID = "bob_rider_202";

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

test("Unauthenticated user cannot read or write user profiles or spots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rohan Verma",
      campusRole: "STUDENT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("spots").get()
  );
});

test("Authenticated owner can create and partially update UserProfile; shadow & immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rohan Verma",
      email: "rohan@lpu.in",
      vehicleName: "Honda Activa 6G",
      campusRole: "STUDENT",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial update (mutable fields only)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      vehicleName: "TVS Jupiter 125",
      campusRole: "STAFF",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing all users (PII protection)
  await assertFails(aliceDb.collection("users").get());

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      vehicleName: "Future Scooter",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to another rider's profile or spots is denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Prof. Meenakshi",
      email: "meenakshi@lpu.in",
      campusRole: "STAFF",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("spots").doc("spot_1").set({
      userId: BOB_UID,
      lotId: "lot_block_34",
      lotName: "Block 34",
      zoneCode: "B3",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("spots").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("spots").doc("spot_1").get()
  );
});

test("Owner can create, list, and clear CloudSpotRecord; terminal CLEARED state locks updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const spotRef = aliceDb.collection("users").doc(ALICE_UID).collection("spots").doc("spot_1");

  // Mirror Kotlin create payload (no @DocumentId `id` key)
  await assertSucceeds(
    spotRef.set({
      userId: ALICE_UID,
      lotId: "lot_block_34",
      lotName: "Block 34",
      zoneCode: "B3",
      landmarkChip: "Near blue pillar",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror Kotlin subcollection list query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("spots").get()
  );

  // Reject payload containing redundant `id` key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("spots").doc("spot_2").set({
      id: "spot_2",
      userId: ALICE_UID,
      lotId: "lot_uni_mall",
      lotName: "Uni-Mall",
      zoneCode: "C2",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mark spot CLEARED
  await assertSucceeds(
    spotRef.update({
      status: "CLEARED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: subsequent update after CLEARED must fail
  await assertFails(
    spotRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Phone-authenticated rider can store valid E.164 phoneNumber and rejects oversized phoneNumber", async () => {
  const phoneUid = "phone_rider_303";
  const phoneDb = testEnv.authenticatedContext(phoneUid).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    phoneDb.collection("users").doc(phoneUid).set({
      userId: phoneUid,
      displayName: "+919876543210",
      phoneNumber: "+919876543210",
      vehicleName: "Two-Wheeler",
      campusRole: "STUDENT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized phoneNumber (> 24 chars)
  await assertFails(
    phoneDb.collection("users").doc(phoneUid).update({
      phoneNumber: "+919876543210123456789012345",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

