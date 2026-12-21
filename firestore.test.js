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
const VALID_PIN = "482913";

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

test("Unauthenticated user: cannot read, list, create, or update linkSessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("linkSessions").doc(VALID_PIN);
  await assertFails(ref.get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("linkSessions").get());
  await assertFails(
    ref.set({
      userId: ALICE_UID,
      pin: VALID_PIN,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid stereo create, phone join, partial updates, and list succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("linkSessions").doc(VALID_PIN);
  const created = new Date(Date.now() - 10000);

  // Stereo session creation (mirrors CloudLinkRepository.createOrEnsureStereoSession)
  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      pin: VALID_PIN,
      stereoName: "Velo Estéreo",
      wifiIp: "10.234.31.31",
      wifiPort: 47471,
      btName: "jeep android bt",
      btUuid: "a9c6d2e0-7c4b-4b88-9b7a-5e2b8f64c101",
      phoneActive: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Phone joins session (partial update)
  await assertSucceeds(
    ref.update({
      phoneActive: true,
      phoneName: "Galaxy S24",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Phone publishes media, GPS, battery, chat, setting (partial updates)
  await assertSucceeds(
    ref.update({
      media: {
        title: "Blinding Lights",
        artist: "The Weeknd",
        album: "After Hours",
        positionMs: 42000,
        durationMs: 200000,
        playing: true,
        speed: 1.0,
        sourceApp: "YouTube Music",
        timestampMs: Date.now() - 1000,
      },
      gps: {
        latitude: 19.4326,
        longitude: -99.1332,
        speedKmh: 54.5,
        accuracyMeters: 8,
        timestampMs: Date.now() - 1000,
      },
      battery: {
        percent: 82,
        charging: true,
        pluggedSource: "usb",
        temperatureC: 31.4,
        timestampMs: Date.now() - 1000,
      },
      chat: {
        id: "msg_1",
        app: "whatsapp",
        sender: "Mamá",
        message: "Ya llegué",
        timestampMs: Date.now() - 1000,
      },
      setting: {
        seq: 1,
        key: "theme_mode",
        value: "oled",
        timestampMs: Date.now() - 1000,
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Stereo sends remote command
  await assertSucceeds(
    ref.update({
      command: {
        seq: 2,
        action: "next",
        valueMs: 0,
        timestampMs: Date.now() - 500,
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Stereo lists its own sessions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("linkSessions").get()
  );

  // Owner can delete session
  await assertSucceeds(ref.delete());
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's PIN session", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("linkSessions")
      .doc(VALID_PIN)
      .set({
        userId: ALICE_UID,
        pin: VALID_PIN,
        stereoName: "Alice Car",
        createdAt: new Date(Date.now() - 10000),
        updatedAt: new Date(Date.now() - 10000),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = bobDb.collection("users").doc(ALICE_UID).collection("linkSessions").doc(VALID_PIN);
  await assertFails(aliceRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("linkSessions").get());
  await assertFails(
    aliceRef.update({
      phoneActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceRef.delete());
});

test("Validation bounds: rejects invalid PIN, future timestamp, immutable mutations, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const baseCol = aliceDb.collection("users").doc(ALICE_UID).collection("linkSessions");
  const created = new Date(Date.now() - 5000);

  // Invalid PIN (not 6 digits)
  await assertFails(
    baseCol.doc("12345").set({
      userId: ALICE_UID,
      pin: "12345",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    baseCol.doc("abc123").set({
      userId: ALICE_UID,
      pin: "abc123",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ghost field / @DocumentId `id` rejected
  await assertFails(
    baseCol.doc("111222").set({
      id: "111222",
      userId: ALICE_UID,
      pin: "111222",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    baseCol.doc("222333").set({
      userId: ALICE_UID,
      pin: "222333",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    baseCol.doc("333444").set({
      userId: ALICE_UID,
      pin: "333444",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid doc created, then test immutable fields and out-of-range battery
  const ref = baseCol.doc(VALID_PIN);
  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      pin: VALID_PIN,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    ref.update({
      pin: "999999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    ref.update({
      battery: {
        percent: 150,
        charging: false,
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
