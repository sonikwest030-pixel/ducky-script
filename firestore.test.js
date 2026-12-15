const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_uid";
const BOB_UID = "bob_store_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validScriptPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    authorName: "CyberAuthor",
    title: "Смешной баг терминала",
    description: "Выводит шутливые сообщения в изолированный лог.",
    category: "FUNNY",
    languageKey: "PYTHON",
    code: 'print("Привет из песочницы!")',
    visibility: "PUBLIC",
    likesCount: 0,
    downloadsCount: 0,
    tags: ["юмор", "тест"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated users cannot read or write store_scripts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("store_scripts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb
      .collection("store_scripts")
      .doc("script_unauth")
      .set(validScriptPayload(ALICE_UID))
  );
});

test("Authenticated user can publish valid script and query PUBLIC catalog", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("store_scripts")
      .doc("script_1")
      .set(validScriptPayload(ALICE_UID))
  );

  // Filtered query matching allow list
  await assertSucceeds(
    bobDb.collection("store_scripts").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered query must be rejected
  await assertFails(bobDb.collection("store_scripts").get());
});

test("Rejects forged userId, non-zero initial counters, ghost fields, and @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Spoofed userId
  await assertFails(
    aliceDb
      .collection("store_scripts")
      .doc("forged_uid")
      .set(validScriptPayload(BOB_UID))
  );

  // Inflated initial likes
  await assertFails(
    aliceDb
      .collection("store_scripts")
      .doc("bad_likes")
      .set(validScriptPayload(ALICE_UID, { likesCount: 500 }))
  );

  // Ghost field
  await assertFails(
    aliceDb
      .collection("store_scripts")
      .doc("ghost")
      .set(validScriptPayload(ALICE_UID, { isVerified: true }))
  );

  // Embedded @DocumentId `id` field must be rejected
  await assertFails(
    aliceDb
      .collection("store_scripts")
      .doc("with_id")
      .set(validScriptPayload(ALICE_UID, { id: "with_id" }))
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb
      .collection("store_scripts")
      .doc("future_ts")
      .set(
        validScriptPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );
});

test("Owner can edit/delete own script; others can only increment likes/downloads by +1", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("store_scripts")
      .doc("script_pub")
      .set(validScriptPayload(ALICE_UID))
  );

  // Non-owner cannot overwrite code or delete
  await assertFails(
    bobDb.collection("store_scripts").doc("script_pub").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("store_scripts").doc("script_pub").delete()
  );

  // Non-owner can increment likes by +1
  await assertSucceeds(
    bobDb.collection("store_scripts").doc("script_pub").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot jump likes by +10
  await assertFails(
    bobDb.collection("store_scripts").doc("script_pub").update({
      likesCount: 11,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner edit preserves createdAt and succeeds
  await assertSucceeds(
    aliceDb.collection("store_scripts").doc("script_pub").update({
      title: "Обновлённый заголовок",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    aliceDb.collection("store_scripts").doc("script_pub").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can delete
  await assertSucceeds(
    aliceDb.collection("store_scripts").doc("script_pub").delete()
  );
});

test("Per-user store_likes are isolated by userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("store_scripts")
      .doc("script_liked")
      .set(validScriptPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("store_likes")
      .doc("script_liked")
      .set({
        scriptId: "script_liked",
        createdAt: new Date(Date.now() - 1000),
      })
  );

  // Alice cannot read or write Bob's store_likes
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("store_likes").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("store_likes")
      .doc("script_liked")
      .delete()
  );
});
