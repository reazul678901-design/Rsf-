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

test("Unauthenticated user: denied all reads and writes on memories and tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const nowPast = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .set({
        userId: ALICE_UID,
        category: "Preference",
        title: "Voice",
        content: "Prefers Bengali",
        pinned: true,
        createdAt: nowPast,
        updatedAt: nowPast,
      })
  );
});

test("Authenticated owner: valid Kotlin create, partial update, list & delete payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const memRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_1");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      category: "Preference",
      title: "Language",
      content: "Speak natural Bengali",
      source: "Chat",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    memRef.update({
      content: "Speak natural Bengali with emotion",
      pinned: false,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  const taskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("tasks")
    .doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Call Mom",
      kind: "Reminder",
      timeLabel: "08:00",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  await assertSucceeds(memRef.delete());
  await assertSucceeds(taskRef.delete());
});

test("Cross-user isolation: Alice cannot read, create, update or delete Bob's memories or tasks", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("memories")
      .doc("bob_mem")
      .set({
        userId: BOB_UID,
        category: "Fact",
        title: "Secret",
        content: "Bob private info",
        pinned: false,
        createdAt: created,
        updatedAt: created,
      });
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .set({
        userId: BOB_UID,
        title: "Bob Private Task",
        kind: "Task",
        completed: false,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("memories").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("memories")
      .doc("bob_mem")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("memories")
      .doc("bob_mem")
      .update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_task")
      .delete()
  );
});

test("Hardened schema bounds: rejects @DocumentId 'id' field, ghost keys, future timestamps, immutable mutations, and bad IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const future = new Date(Date.now() + 60000);

  // Reject extra @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_with_id")
      .set({
        id: "mem_with_id",
        userId: ALICE_UID,
        category: "Fact",
        title: "Bad",
        content: "Should fail",
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_ghost")
      .set({
        userId: ALICE_UID,
        title: "Task",
        kind: "Task",
        completed: false,
        isAdmin: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_future")
      .set({
        userId: ALICE_UID,
        category: "Fact",
        title: "Future",
        content: "Should fail",
        pinned: false,
        createdAt: future,
        updatedAt: future,
      })
  );

  // Reject immutable createdAt modification on update
  const memRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_immutable");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      category: "Fact",
      title: "Original",
      content: "Detail",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    memRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid document ID characters
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("bad id!")
      .set({
        userId: ALICE_UID,
        title: "Invalid ID",
        kind: "Task",
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );
});
