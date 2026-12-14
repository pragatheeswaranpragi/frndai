const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureTime(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validUserPayload(uid) {
  const now = pastTime();
  return {
    userId: uid,
    displayName: "Karthik",
    email: "karthik@example.com",
    ageConfirmed: false,
    aiDisclosureAccepted: false,
    proactiveCheckInsEnabled: true,
    preferredLanguage: "TAMIL",
    createdAt: now,
    updatedAt: now,
  };
}

function validCharacterPayload(uid) {
  const now = pastTime();
  return {
    userId: uid,
    name: "Appa",
    role: "FATHER",
    language: "TAMIL",
    slangStyle: "Coimbatore Warm",
    personality: "Steady, warm, caring",
    speakingStyle: "Short grounded texts",
    relationshipDetails: "Calls every evening",
    portraitGenCount: 1,
    checkInsEnabled: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validMessagePayload(uid, characterId, sender = "USER") {
  const now = pastTime();
  return {
    userId: uid,
    characterId,
    sender,
    text: "Appa saaptiya?",
    crisisTriggered: false,
    failed: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validMemoryPayload(uid, characterId = "char_1") {
  const now = pastTime();
  return {
    userId: uid,
    characterId,
    characterName: "Appa",
    category: "EVENT",
    factText: "Has a job interview next Monday morning",
    sensitive: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validReportPayload(uid, characterId = "char_1") {
  return {
    userId: uid,
    targetType: "MESSAGE",
    characterId,
    messageId: "msg_1",
    reason: "Unnatural language or slang",
    details: "Sounded too formal",
    contentSnippet: "Sample text",
    createdAt: pastTime(),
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("characters").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("User profile: owner create, onboarding update, ghost-field block & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Onboarding partial update matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ageConfirmed: true,
      aiDisclosureAccepted: true,
      proactiveCheckInsEnabled: true,
      preferredLanguage: "TAMIL",
      updatedAt: pastTime(1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Cross-user isolation & no listing users collection
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(aliceDb.collection("users").get());
});

test("Characters: Kotlin create, profile edit, preview update, portrait cap & cross-user block", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("characters")
    .doc("char_1");

  await assertSucceeds(charRef.set(validCharacterPayload(ALICE_UID)));

  // List own characters succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").get()
  );

  // Action 1: Edit profile
  await assertSucceeds(
    charRef.update({
      name: "Appa Ji",
      slangStyle: "Chennai Casual",
      portraitGenCount: 2,
      updatedAt: pastTime(1000),
    })
  );

  // Action 2: Last message summary update
  await assertSucceeds(
    charRef.update({
      lastMessagePreview: "Saaptiya da?",
      lastMessageAt: pastTime(800),
      updatedAt: pastTime(800),
    })
  );

  // Reject portraitGenCount > 3
  await assertFails(
    charRef.update({
      portraitGenCount: 4,
      updatedAt: pastTime(500),
    })
  );

  // Reject @DocumentId 'id' inside written payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("characters")
      .doc("char_2")
      .set({
        ...validCharacterPayload(ALICE_UID),
        id: "char_2",
      })
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("characters")
      .doc("char_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("characters").get()
  );
});

test("Chat messages: parent character required, retry status update allowed, text immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("characters")
    .doc("char_1");

  // Orphan message without existing parent character must fail
  await assertFails(
    charRef
      .collection("messages")
      .doc("msg_orphan")
      .set(validMessagePayload(ALICE_UID, "char_1"))
  );

  // Create parent character first
  await assertSucceeds(charRef.set(validCharacterPayload(ALICE_UID)));

  const msgRef = charRef.collection("messages").doc("msg_1");
  await assertSucceeds(msgRef.set(validMessagePayload(ALICE_UID, "char_1")));

  // Ordered list query matching Kotlin observeMessages
  await assertSucceeds(
    charRef.collection("messages").orderBy("createdAt", "asc").get()
  );

  // Retry status update (failed / crisisTriggered) succeeds
  await assertSucceeds(
    msgRef.update({
      failed: true,
      crisisTriggered: false,
      updatedAt: pastTime(1000),
    })
  );

  // Mutating text or sender must fail
  await assertFails(
    msgRef.update({
      text: "Tampered history",
      updatedAt: pastTime(500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    charRef.collection("messages").doc("msg_future").set({
      ...validMessagePayload(ALICE_UID, "char_1"),
      createdAt: futureTime(),
      updatedAt: futureTime(),
    })
  );
});

test("Memories & Safety Reports: owner CRUD, immutable reports, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const memRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_1");
  await assertSucceeds(memRef.set(validMemoryPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  // Owner can create adaptive learning dimension memory with confidence & evidenceCount
  const adaptiveRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_adaptive_1");
  await assertSucceeds(
    adaptiveRef.set({
      ...validMemoryPayload(ALICE_UID),
      category: "PERSONALITY",
      factText: "Tends to be playful and uses short Tanglish replies when relaxed",
      confidence: "EMERGING",
      evidenceCount: 1,
    })
  );

  // Reinforce pattern and upgrade confidence
  await assertSucceeds(
    adaptiveRef.update({
      category: "COMMUNICATION",
      factText: "Prefers short Tanglish replies with light humour",
      confidence: "CONFIRMED",
      evidenceCount: 3,
      updatedAt: pastTime(900),
    })
  );

  // Reject invalid confidence value
  await assertFails(
    adaptiveRef.update({
      confidence: "GUESSED",
      updatedAt: pastTime(800),
    })
  );

  // Shared Memories Timeline milestone creation succeeds
  const milestoneRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_milestone_1");
  await assertSucceeds(
    milestoneRef.set({
      ...validMemoryPayload(ALICE_UID),
      category: "MILESTONE",
      factText: "Celebrated getting promoted at work and shared the news with Appa",
      confidence: "OBSERVED",
      evidenceCount: 1,
    })
  );
  await assertSucceeds(milestoneRef.delete());

  await assertSucceeds(adaptiveRef.delete());

  // Owner can edit and delete memory
  await assertSucceeds(
    memRef.update({
      category: "VULNERABILITY",
      factText: "Prefers quiet support without advice when stressed about work",
      sensitive: true,
      confidence: "OBSERVED",
      evidenceCount: 2,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .get()
  );
  await assertSucceeds(memRef.delete());

  // Safety report: create allowed, update forbidden, delete allowed for account wipe
  const repRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reports")
    .doc("rep_1");
  await assertSucceeds(repRef.set(validReportPayload(ALICE_UID)));
  await assertFails(repRef.update({ reason: "Edited" }));
  await assertSucceeds(repRef.delete());
});
