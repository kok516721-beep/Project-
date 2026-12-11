const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const EVE_UID = "eve_uid_3";
const INITIAL_BOARD = ".b.b.b.bb.b.b.b..b.b.b.b................w.w.w.w..w.w.w.ww.w.w.w.";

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

function validPlayerPayload(uid, name, online = true, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: name,
    avatarIndex: 2,
    rating: 1200,
    wins: 0,
    losses: 0,
    draws: 0,
    online,
    lastSeenAt: now,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("players").where("online", "==", true).get());
  await assertFails(unauthDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, "Alice")));
  await assertFails(unauthDb.collection("challenges").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("matches").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Player profile: owner can create & update; unfiltered list fails; filtered online query succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, "AliceDama", true, past))
  );
  await assertSucceeds(
    bobDb.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, "BobOffline", false, past))
  );

  // Filtered online query succeeds
  await assertSucceeds(aliceDb.collection("players").where("online", "==", true).get());
  // Unfiltered list fails
  await assertFails(aliceDb.collection("players").get());
  // Alice cannot update Bob's profile
  await assertFails(aliceDb.collection("players").doc(BOB_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));
  // Reject ghost field
  await assertFails(
    aliceDb.collection("players").doc("fake_uid").set({
      ...validPlayerPayload("fake_uid", "Fake"),
      isAdmin: true,
    })
  );
  // Reject @DocumentId "id" field
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      id: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      wins: 1,
      rating: 1216,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserPreferences: strict owner-only read/write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      preferredTimeMinutes: 5,
      preferredCpuLevel: 3,
      cpuWins: 1,
      cpuGamesPlayed: 2,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Challenges & Matches: atomic accept with batch, turn enforcement, terminal state locking, and non-participant denial", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, "Alice", true, past));
    await db.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, "Bob", true, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  // Alice challenges Bob
  await assertSucceeds(
    aliceDb.collection("challenges").doc("chal_1").set({
      challengerId: ALICE_UID,
      challengerName: "Alice",
      challengerRating: 1200,
      opponentId: BOB_UID,
      opponentName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      timeMinutes: 5,
      challengerColor: "white",
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Eve cannot list or read Alice/Bob challenges
  await assertFails(eveDb.collection("challenges").doc("chal_1").get());
  await assertFails(eveDb.collection("challenges").get());
  // Alice & Bob filtered queries succeed
  await assertSucceeds(aliceDb.collection("challenges").where("participantUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("challenges").where("participantUids", "array-contains", BOB_UID).get());

  // Bob cannot accept without creating the match atomically
  await assertFails(
    bobDb.collection("challenges").doc("chal_1").update({
      status: "accepted",
      matchId: "match_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob accepts challenge & creates match in an atomic batch
  const now = new Date(Date.now() - 1000);
  const batch = bobDb.batch();
  batch.set(bobDb.collection("matches").doc("match_1"), {
    challengeId: "chal_1",
    whitePlayerId: ALICE_UID,
    whitePlayerName: "Alice",
    blackPlayerId: BOB_UID,
    blackPlayerName: "Bob",
    participantUids: [ALICE_UID, BOB_UID],
    board: INITIAL_BOARD,
    turn: "white",
    moveCount: 0,
    lastMoveText: "Match started",
    timeMinutes: 5,
    whiteRemainingMs: 300000,
    blackRemainingMs: 300000,
    status: "active",
    turnStartedAt: now,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(bobDb.collection("challenges").doc("chal_1"), {
    status: "accepted",
    matchId: "match_1",
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Terminal state lock: challenge cannot be mutated once accepted
  await assertFails(
    aliceDb.collection("challenges").doc("chal_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot move when it is White's (Alice's) turn
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      board: INITIAL_BOARD,
      turn: "black",
      moveCount: 1,
      lastMoveText: "Illegal out of turn",
      whiteRemainingMs: 299000,
      blackRemainingMs: 300000,
      turnStartedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice makes valid White move
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      board: INITIAL_BOARD,
      turn: "black",
      moveCount: 1,
      lastMoveText: "a3-b4",
      whiteRemainingMs: 295000,
      blackRemainingMs: 300000,
      turnStartedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Eve cannot read or update the match
  await assertFails(eveDb.collection("matches").doc("match_1").get());

  // Bob resigns -> match finishes
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      status: "finished",
      winnerId: ALICE_UID,
      finishReason: "resigned",
      whiteRemainingMs: 295000,
      blackRemainingMs: 290000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: finished match cannot be modified further
  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      status: "active",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
