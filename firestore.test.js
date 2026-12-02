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

test("Unauthenticated user: denied access across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      selectedThemeId: "arc_reactor",
      voiceAutoSpeak: true,
      touchlessMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("resumes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
});

test("User profile: owner create, partial update, and security guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Tony Stark",
      bio: "AI Architect",
      favouriteSong: "Back in Black",
      favouriteArtist: "AC/DC",
      selectedThemeId: "arc_reactor",
      voiceAutoSpeak: true,
      touchlessMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedThemeId: "stark_gold",
      customPrimaryHex: "#FFB300",
      voiceLanguage: "HINDI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid voiceLanguage enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      voiceLanguage: "KLINGON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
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
});

test("Cross-user isolation: Alice cannot read or write Bob's profile, resumes, or chats", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      selectedThemeId: "arc_reactor",
      voiceAutoSpeak: false,
      touchlessMode: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("resumes").doc("res_1").set({
      userId: BOB_UID,
      fullName: "Bob Builder",
      headline: "Engineer",
      summary: "Builds systems",
      skills: ["Kotlin", "Compose"],
      experience: "5 years",
      education: "B.Tech",
      contactInfo: "bob@example.com",
      templateStyle: "MODERN_TECH",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("conversations").doc("msg_1").set({
      userId: BOB_UID,
      sender: "USER",
      mode: "GENERAL",
      content: "Hello Maya",
      createdAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("resumes").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("resumes").doc("res_1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("conversations").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("conversations").doc("msg_1").update({
      reactions: ["❤️"],
    })
  );
});

test("Resumes & Conversations: Kotlin-mirrored create, list, update, delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("res_alpha").set({
      userId: ALICE_UID,
      fullName: "Alice Verma",
      headline: "Android & AI Developer",
      summary: "Building intelligent mobile apps.",
      skills: ["Kotlin", "Jetpack Compose", "Gemini AI"],
      experience: "Lead Android Dev at Maya Labs",
      education: "B.S. Computer Science",
      contactInfo: "alice@example.com",
      templateStyle: "BIODATA",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("res_alpha").update({
      headline: "Senior Android & AI Architect",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("res_bad").set({
      id: "res_bad",
      userId: ALICE_UID,
      fullName: "Bad",
      headline: "H",
      summary: "S",
      skills: [],
      experience: "E",
      education: "Ed",
      contactInfo: "C",
      templateStyle: "MODERN_TECH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid templateStyle enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("resumes").doc("res_bad_enum").set({
      userId: ALICE_UID,
      fullName: "Bad",
      headline: "H",
      summary: "S",
      skills: [],
      experience: "E",
      education: "Ed",
      contactInfo: "C",
      templateStyle: "INVALID_STYLE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Conversations create, valid emoji reactions update, immutable content guard, & delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "MAYA",
      mode: "CODING",
      content: "Here is your Kotlin coroutine snippet.",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );

  // Valid emoji reactions update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").update({
      reactions: ["❤️", "🔥"],
    })
  );

  // Removing reactions to empty list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").update({
      reactions: [],
    })
  );

  // Reject arbitrary non-emoji reaction string
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").update({
      reactions: ["not_an_emoji"],
    })
  );

  // Reject immutable content tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").update({
      content: "Tampered",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1").delete()
  );
});
