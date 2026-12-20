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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("records").doc("note_1").set({
      userId: ALICE_UID,
      kind: "note",
      title: "Secret",
      summary: "Should fail",
      payload: { content: "Private" },
      deleted: false,
      deletedAtMs: 0,
      clientUpdatedAtMs: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can create, update, soft-delete, restore, and delete own records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const recordRef = aliceDb.collection("users").doc(ALICE_UID).collection("records").doc("note_abc123");

  await assertSucceeds(
    recordRef.set({
      userId: ALICE_UID,
      kind: "note",
      title: "Study Plan",
      summary: "Math & Physics",
      payload: { content: "Math & Physics", category: "Study", pinned: true },
      deleted: false,
      deletedAtMs: 0,
      clientUpdatedAtMs: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Soft delete (Recently Deleted)
  await assertSucceeds(
    recordRef.update({
      deleted: true,
      deletedAtMs: Date.now() - 2000,
      clientUpdatedAtMs: Date.now() - 2000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Restore
  await assertSucceeds(
    recordRef.update({
      deleted: false,
      deletedAtMs: 0,
      clientUpdatedAtMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List own records
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("records").get());

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("records").doc("note_ghost").set({
      userId: ALICE_UID,
      kind: "note",
      title: "Bad",
      payload: {},
      deleted: false,
      deletedAtMs: 0,
      clientUpdatedAtMs: Date.now(),
      createdAt: created,
      updatedAt: created,
      isAdmin: true,
    })
  );

  // Reject changing immutable kind or createdAt
  await assertFails(
    recordRef.update({
      kind: "task",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    recordRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Permanent delete
  await assertSucceeds(recordRef.delete());
});

test("Cross-user access is strictly blocked across profile, records, and backups", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("records").doc("task_bob").set({
      userId: BOB_UID,
      kind: "task",
      title: "Bob Private Task",
      payload: { priority: "HIGH" },
      deleted: false,
      deletedAtMs: 0,
      clientUpdatedAtMs: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("backups").doc("bk_bob").set({
      userId: BOB_UID,
      label: "Bob Backup",
      backupType: "MANUAL",
      itemCount: 1,
      status: "COMPLETED",
      snapshotItems: [],
      createdAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("records").doc("task_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("records").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("records").doc("task_bob").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("backups").get());
});

test("User profile validates schema, allows partial updates, and rejects future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      themeMode: "LIGHT",
      autoBackupEnabled: true,
      lastBackupAtMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    profileRef.update({
      themeMode: "DARK",
      lastBackupAtMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Backup snapshots are create-only (immutable) and owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  const backupRef = aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bk_1");

  await assertSucceeds(
    backupRef.set({
      userId: ALICE_UID,
      label: "Manual Backup",
      backupType: "MANUAL",
      itemCount: 1,
      noteCount: 1,
      reminderCount: 0,
      taskCount: 0,
      eventCount: 0,
      habitCount: 0,
      status: "COMPLETED",
      snapshotItems: [
        { recordId: "note_1", kind: "note", title: "Ideas", summary: "App", payload: { content: "App" } },
      ],
      createdAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(backupRef.update({ label: "Tampered" }));
  await assertSucceeds(backupRef.delete());
});
