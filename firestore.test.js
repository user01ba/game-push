const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user cannot read or write profiles or level progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("level_progress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      totalDeaths: 0,
      levelsCompleted: 0,
      soundEnabled: true,
      hapticsEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update UserProfile, rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Isaac",
      totalDeaths: 0,
      levelsCompleted: 0,
      soundEnabled: true,
      hapticsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update of soundEnabled & hapticsEnabled
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: false,
      hapticsEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject modifying immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalDeaths: 5,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can list, create, and update LevelProgress; rejects invalid bounds or extra id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // List on empty subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("level_progress").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_01").set({
      levelId: "level_01",
      worldId: "world_1",
      levelNumber: 1,
      completed: false,
      deaths: 2,
      bestDeaths: 0,
      bestTimeMs: 0,
      attempts: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on clear
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_01").update({
      completed: true,
      deaths: 3,
      bestDeaths: 1,
      bestTimeMs: 8420,
      attempts: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' leakage in document payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_02").set({
      id: "level_02",
      levelId: "level_02",
      worldId: "world_1",
      levelNumber: 2,
      completed: false,
      deaths: 0,
      bestDeaths: 0,
      bestTimeMs: 0,
      attempts: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative deaths
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_01").update({
      deaths: -1,
      attempts: 4,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Cross-user isolation prevents Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalDeaths: 10,
      levelsCompleted: 2,
      soundEnabled: true,
      hapticsEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_01").set({
      levelId: "level_01",
      worldId: "world_1",
      levelNumber: 1,
      completed: true,
      deaths: 4,
      bestDeaths: 2,
      bestTimeMs: 5200,
      attempts: 5,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("level_progress").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_01").update({
      deaths: 99,
      attempts: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
