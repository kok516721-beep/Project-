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

function validPlayerPayload(uid, name, online = true, rating = 1200, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: name,
    avatarIndex: 2,
    rating,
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
  await assertFails(unauthDb.collection("matches").where("status", "==", "active").get());
});

test("Player profile: owner writes, photoBase64 limit, online list, and bounded leaderboard query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set({
      ...validPlayerPayload(ALICE_UID, "AliceDama", true, 1280, past),
      photoBase64: "YWJjZA==",
    })
  );
  await assertSucceeds(
    bobDb.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, "BobOffline", false, 1200, past))
  );

  // Oversized photoBase64 rejected (> 60,000 chars)
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      photoBase64: "A".repeat(60001),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered online query succeeds
  await assertSucceeds(aliceDb.collection("players").where("online", "==", true).get());
  // Bounded leaderboard query succeeds
  await assertSucceeds(aliceDb.collection("players").orderBy("rating", "desc").limit(10).get());
  // Unfiltered unbounded list fails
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
  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      wins: 1,
      rating: 1296,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserPreferences: strict owner-only read/write with valid language", async () => {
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
      language: "en",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Invalid language rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "fr",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Open Challenges: any signed-in non-challenger can read and atomically join once", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, "Alice", true, 1200, past));
    await db.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, "Bob", true, 1210, past));
    await db.collection("players").doc(EVE_UID).set(validPlayerPayload(EVE_UID, "Eve", true, 1190, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  // Alice creates an OPEN challenge
  await assertSucceeds(
    aliceDb.collection("challenges").doc("open_1").set({
      challengerId: ALICE_UID,
      challengerName: "Alice",
      challengerRating: 1200,
      opponentId: "OPEN",
      opponentName: "",
      isOpen: true,
      participantUids: [ALICE_UID],
      timeMinutes: 5,
      challengerColor: "random",
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob and Eve can list pending open challenges
  await assertSucceeds(
    bobDb.collection("challenges").where("status", "==", "pending").where("isOpen", "==", true).get()
  );
  await assertSucceeds(
    eveDb.collection("challenges").where("status", "==", "pending").where("isOpen", "==", true).get()
  );

  // Bob cannot join without creating the match doc atomically
  await assertFails(
    bobDb.collection("challenges").doc("open_1").update({
      opponentId: BOB_UID,
      opponentName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "accepted",
      matchId: "open_match_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob atomically joins open challenge & creates match
  const now = new Date(Date.now() - 1000);
  const batch = bobDb.batch();
  batch.set(bobDb.collection("matches").doc("open_match_1"), {
    challengeId: "open_1",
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
  batch.update(bobDb.collection("challenges").doc("open_1"), {
    opponentId: BOB_UID,
    opponentName: "Bob",
    participantUids: [ALICE_UID, BOB_UID],
    status: "accepted",
    matchId: "open_match_1",
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Eve cannot join after Bob already accepted
  await assertFails(
    eveDb.collection("challenges").doc("open_1").update({
      opponentId: EVE_UID,
      opponentName: "Eve",
      participantUids: [ALICE_UID, EVE_UID],
      status: "accepted",
      matchId: "open_match_2",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Direct Challenges, Live Spectating, Draw Offer, Chat, and Terminal State Locking", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, "Alice", true, 1200, past));
    await db.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, "Bob", true, 1200, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  // Alice sends direct challenge to Bob
  await assertSucceeds(
    aliceDb.collection("challenges").doc("chal_1").set({
      challengerId: ALICE_UID,
      challengerName: "Alice",
      challengerRating: 1200,
      opponentId: BOB_UID,
      opponentName: "Bob",
      isOpen: false,
      participantUids: [ALICE_UID, BOB_UID],
      timeMinutes: 5,
      challengerColor: "white",
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Eve cannot read private direct challenge
  await assertFails(eveDb.collection("challenges").doc("chal_1").get());

  // Bob accepts challenge & creates match in atomic batch
  const now = new Date(Date.now() - 2000);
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

  // Eve CAN list active matches and spectate via get, but CANNOT mutate match
  await assertSucceeds(eveDb.collection("matches").where("status", "==", "active").get());
  await assertSucceeds(eveDb.collection("matches").doc("match_1").get());
  await assertFails(
    eveDb.collection("matches").doc("match_1").update({
      drawOfferBy: EVE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Chat: Alice & Eve can post messages; spoofing senderId fails; update/delete fail
  const msgTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Good luck!",
      isSpectator: false,
      createdAt: msgTime,
    })
  );
  await assertSucceeds(
    eveDb.collection("matches").doc("match_1").collection("messages").doc("msg_2").set({
      senderId: EVE_UID,
      senderName: "Eve",
      text: "Exciting match!",
      isSpectator: true,
      createdAt: msgTime,
    })
  );
  await assertFails(
    eveDb.collection("matches").doc("match_1").collection("messages").doc("msg_bad").set({
      senderId: ALICE_UID,
      senderName: "FakeAlice",
      text: "Spoof",
      isSpectator: false,
      createdAt: msgTime,
    })
  );
  await assertSucceeds(
    eveDb.collection("matches").doc("match_1").collection("messages").orderBy("createdAt", "asc").limit(50).get()
  );
  await assertFails(
    aliceDb.collection("matches").doc("match_1").collection("messages").doc("msg_1").update({ text: "Edited" })
  );
  await assertFails(
    aliceDb.collection("matches").doc("match_1").collection("messages").doc("msg_1").delete()
  );

  // Bob cannot move out of turn
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      board: INITIAL_BOARD,
      turn: "black",
      moveCount: 1,
      lastMoveText: "Illegal",
      whiteRemainingMs: 299000,
      blackRemainingMs: 300000,
      turnStartedAt: new Date(Date.now() - 800),
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Alice offers a draw
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      drawOfferBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  const compatApp = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/app");
  require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/firestore");
  const FieldValue = compatApp.default ? compatApp.default.firestore.FieldValue : compatApp.firestore.FieldValue;

  // Alice cannot accept her own draw offer
  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      status: "finished",
      winnerId: "draw",
      finishReason: "draw_agreement",
      drawOfferBy: FieldValue.delete(),
      whiteRemainingMs: 295000,
      blackRemainingMs: 300000,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Bob accepts Alice's draw offer -> match finishes as draw_agreement and clears drawOfferBy
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      status: "finished",
      winnerId: "draw",
      finishReason: "draw_agreement",
      drawOfferBy: FieldValue.delete(),
      whiteRemainingMs: 295000,
      blackRemainingMs: 300000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: finished match cannot be reopened
  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      status: "active",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
