const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "hajisab9867@gmail.com";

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

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("appConfig").doc("global").get());
  await assertFails(db.collection("visitorStats").doc("global").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("supportTickets").get());
});

test("User profile isolation and strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ps",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read & role injection
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "en",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Conversations and messages strictly scoped to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Prayer times question",
      languageCode: "ps",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    convRef.collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "user",
      text: "د لمانځه فرضونه کوم دي؟",
      attachedImage: false,
      references: ["Sahih al-Bukhari"],
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").get());
});

test("AppConfig writable only by verified admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  const payload = {
    appNameEn: "AI Islam",
    appNamePs: "اسلامي AI",
    announcementTitle: "Welcome",
    announcementBody: "Ramadan reminders enabled.",
    announcementActive: true,
    defaultLanguage: "en",
    themePreset: "emerald",
    backgroundPreset: "parchment",
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("appConfig").doc("global").set(payload));
  await assertFails(spoofedAdminDb.collection("appConfig").doc("global").set(payload));
  await assertSucceeds(adminDb.collection("appConfig").doc("global").set(payload));
  await assertSucceeds(aliceDb.collection("appConfig").doc("global").get());
});

test("Visitor stats allows only +1 increment by regular users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const statsRef = aliceDb.collection("visitorStats").doc("global");

  await assertSucceeds(statsRef.set({ totalVisits: 1, updatedAt: now }));
  await assertSucceeds(statsRef.update({ totalVisits: 2, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(statsRef.update({ totalVisits: 999, updatedAt: new Date(Date.now() - 200) }));
});

test("Support tickets enforce ownership and admin reply permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("t_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      subject: "Audio Help",
      message: "How do I enable Pashto voice?",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user can list own tickets; unfiltered fails
  await assertSucceeds(aliceDb.collection("supportTickets").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("supportTickets").get());
  await assertFails(bobDb.collection("supportTickets").doc("t_1").get());
  await assertFails(aliceDb.collection("supportTickets").doc("t_1").update({ status: "replied", adminReply: "Self reply", updatedAt: now }));

  // Verified admin can list all and reply
  await assertSucceeds(adminDb.collection("supportTickets").get());
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("t_1").update({
      status: "replied",
      adminReply: "Open Settings and choose Pashto voice speed.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
