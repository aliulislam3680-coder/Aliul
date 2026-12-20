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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/documents`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/prompts`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/testResults`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/documents/doc_1`).set({
      userId: ALICE_UID,
      title: "Hacked",
      subject: "Biology",
      docType: "notes",
      content: "Bad",
      pageCount: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, partially update, and delete StudyDocument; rejects invalid fields and cross-user access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/documents/doc_1`).set({
      userId: ALICE_UID,
      title: "Human Physiology Notes",
      subject: "Biology",
      chapter: "Breathing and Exchange of Gases",
      docType: "notes",
      content: "# Alveolar Gas Exchange\nPartial pressure of O2 = 104 mmHg",
      accentHex: "#38BDF8",
      sourceSummary: "AI Notes Studio",
      validationSummary: "",
      pageCount: 2,
      flaggedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection(`users/${ALICE_UID}/documents`).get());
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      title: "Human Physiology - Revised",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId id field
  await assertFails(
    alice.doc(`users/${ALICE_UID}/documents/doc_2`).set({
      id: "doc_2",
      userId: ALICE_UID,
      title: "Bad ID",
      subject: "Physics",
      docType: "notes",
      content: "Text",
      pageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.doc(`users/${ALICE_UID}/documents/doc_future`).set({
      userId: ALICE_UID,
      title: "Future",
      subject: "Physics",
      docType: "notes",
      content: "Text",
      pageCount: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bob.doc(`users/${ALICE_UID}/documents/doc_1`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/documents`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/documents/doc_1`).delete());
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/documents/doc_1`).delete());
});

test("SavedPrompt, QuestionSet, TestResult, and NcertProgress obey ownership and schema bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // SavedPrompt
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/prompts/prompt_1`).set({
      userId: ALICE_UID,
      title: "Concise Derivation Sheet",
      subject: "Physics",
      promptText: "Generate concise step-by-step formulas and derivations for NEET.",
      usageCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/prompts/prompt_1`).update({
      usageCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/prompts/prompt_1`).get());

  // QuestionSet with native bounded list of maps
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/questionSets/set_1`).set({
      userId: ALICE_UID,
      title: "Electrostatics Practice",
      subject: "Physics",
      chapter: "Electric Charges and Fields",
      difficulty: "NEET",
      format: "MCQ",
      questionCount: 1,
      questions: [
        {
          stem: "SI unit of electric flux is?",
          options: ["N m^2 C^-1", "N C^-1", "V m^-1", "J C^-1"],
          correctAnswer: "A",
          explanation: "Flux = E * A = (N/C) * m^2.",
          derivation: "Phi = E.dA",
          topic: "Gauss Law",
          format: "MCQ",
        },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );

  // TestResult (immutable once created)
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/testResults/res_1`).set({
      userId: ALICE_UID,
      title: "Biology Mock Test",
      subject: "Biology",
      chapters: ["Cell Cycle"],
      totalQuestions: 5,
      attempted: 5,
      correct: 4,
      incorrect: 1,
      score: 15,
      maxScore: 20,
      accuracyPercent: 80,
      durationSeconds: 240,
      weakTopics: ["Meiosis I"],
      createdAt: now,
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/testResults/res_1`).update({ score: 20 })
  );

  // NcertProgress
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/ncertProgress/phy_11_1`).set({
      userId: ALICE_UID,
      subject: "Physics",
      classLevel: "11",
      chapter: "Units and Measurements",
      status: "reading",
      bookmarked: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/ncertProgress/phy_11_1`).update({
      status: "mastered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/ncertProgress/phy_11_1`).update({
      status: "invalid_status",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("AI Tutor chatSessions, studyPlans, and whiteboardLessons enforce ownership and schema validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);

  // Unauthenticated denied
  await assertFails(unauth.collection(`users/${ALICE_UID}/chatSessions`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/studyPlans`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/whiteboardLessons`).get());

  // ChatSession create, update, cross-user denied
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/chatSessions/chat_1`).set({
      userId: ALICE_UID,
      title: "Electrostatics Doubt",
      language: "Hinglish",
      messageCount: 2,
      lastMessagePreview: "Gauss law ka formula simple hai...",
      messages: [
        { role: "user", text: "Gauss law samjhao", timestampMs: Date.now() - 6000, hasImage: false },
        { role: "model", text: "Gauss law ke according total electric flux...", timestampMs: Date.now() - 5000, hasImage: false },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/chatSessions/chat_1`).update({
      messageCount: 3,
      lastMessagePreview: "Aur example?",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/chatSessions/chat_1`).get());
  await assertFails(
    alice.doc(`users/${ALICE_UID}/chatSessions/chat_bad`).set({
      userId: ALICE_UID,
      title: "Invalid Lang",
      language: "French",
      messageCount: 0,
      messages: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // StudyPlan create, update items, cross-user denied
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/studyPlans/plan_1`).set({
      userId: ALICE_UID,
      title: "7-Day Biology Sprint",
      subject: "Biology",
      scheduleType: "weekly",
      examGoal: "NEET 2026",
      hoursPerDay: 6,
      revisionAdvice: "Revise NCERT diagrams every evening.",
      practiceAdvice: "Solve 40 MCQs daily.",
      items: [
        {
          id: "t1",
          dayLabel: "Day 1",
          subject: "Biology",
          chapter: "Cell Cycle",
          topic: "Mitosis phases",
          durationMinutes: 60,
          taskType: "learn",
          completed: false,
          notes: "Focus on prophase events",
        },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/studyPlans/plan_1`).update({
      items: [
        {
          id: "t1",
          dayLabel: "Day 1",
          subject: "Biology",
          chapter: "Cell Cycle",
          topic: "Mitosis phases",
          durationMinutes: 60,
          taskType: "learn",
          completed: true,
          notes: "Done!",
        },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection(`users/${ALICE_UID}/studyPlans`).get());
  await assertFails(
    alice.doc(`users/${ALICE_UID}/studyPlans/plan_bad`).set({
      userId: ALICE_UID,
      title: "Bad Hours",
      subject: "Physics",
      scheduleType: "daily",
      hoursPerDay: 24,
      items: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // WhiteboardLesson create, delete, cross-user denied
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/whiteboardLessons/wb_1`).set({
      userId: ALICE_UID,
      title: "Projectile Motion Derivation",
      subject: "Physics",
      language: "English",
      problemPrompt: "Derive range of a projectile launched at angle theta",
      stepCount: 3,
      stepsJson: "[{\"title\":\"Step 1\"}]",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/whiteboardLessons/wb_1`).delete());
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/whiteboardLessons/wb_1`).delete());
});
