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

function validPresetPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Retrato Dorado",
    filterPreset: "CHAMPAGNE",
    brightness: 0.08,
    contrast: 1.08,
    saturation: 1.15,
    warmth: 0.25,
    vignette: 0.18,
    iso: 100,
    wbKelvin: 5600,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrefsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    gridEnabled: true,
    hevcEnabled: true,
    hrMotorEnabled: true,
    mirrorSelfie: false,
    histogramEnabled: false,
    cleanViewfinder: false,
    aspectRatio: "RATIO_4_3",
    timerMode: "OFF",
    photoResolution: "UHD_4K",
    videoResolution: "UHD_60",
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write presets or preferences", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("presets").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("presets").doc("p1").set(validPresetPayload(ALICE_UID))
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("default").get()
  );
});

test("Owner can create, list, partially update, and delete cloud presets", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("presets").doc("preset_1");

  await assertSucceeds(ref.set(validPresetPayload(ALICE_UID)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("presets").get());
  await assertSucceeds(
    ref.update({
      name: "Noir Studio",
      filterPreset: "NOIR",
      saturation: 0.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Rejects shadow fields, future timestamps, invalid ranges, and @DocumentId 'id' on preset create", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = db.collection("users").doc(ALICE_UID).collection("presets");

  await assertFails(col.doc("p_id").set(validPresetPayload(ALICE_UID, { id: "p_id" })));
  await assertFails(col.doc("p_ghost").set(validPresetPayload(ALICE_UID, { isAdmin: true })));
  await assertFails(
    col.doc("p_future").set(validPresetPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );
  await assertFails(col.doc("p_iso").set(validPresetPayload(ALICE_UID, { iso: 99999 })));
  await assertFails(col.doc("p_spoof").set(validPresetPayload(BOB_UID)));
});

test("Cross-user access is denied for presets and preferences", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("presets").doc("bob_p1")
      .set(validPresetPayload(BOB_UID));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("preferences").doc("default")
      .set(validPrefsPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("presets").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("presets").doc("bob_p1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("presets").doc("bob_p1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("preferences").doc("default").get()
  );
});

test("Owner can create and partially update synced preferences while createdAt stays immutable", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prefRef = db.collection("users").doc(ALICE_UID).collection("preferences").doc("default");

  await assertSucceeds(prefRef.set(validPrefsPayload(ALICE_UID)));
  await assertSucceeds(
    prefRef.update({
      gridEnabled: false,
      timerMode: "SEC_3",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    prefRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
