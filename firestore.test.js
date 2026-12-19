const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-gorillat-0bbc9c4c-ccdf-492d-b3e4-81c7a011e475";
const ALICE_UID = "alice_gorilla_123";
const BOB_UID = "bob_gorilla_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCloudPlaylistPayload(ownerUid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerUid,
    name: "TV Principal México",
    sourceType: "XTREAM",
    sourceUri: "http://tv.example.com:8080",
    epgUrl: "http://tv.example.com:8080/xmltv.php?username=demo&password=123",
    xtreamServer: "http://tv.example.com:8080",
    xtreamUser: "demo_user",
    xtreamPass: "demo_pass",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validShareCodePayload(ownerUid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerUid,
    title: "Mis listas GorillaTV (2)",
    itemCount: 2,
    entries: [
      {
        name: "TV Principal México",
        sourceType: "XTREAM",
        sourceUri: "http://tv.example.com:8080",
        epgUrl: "",
        xtreamServer: "http://tv.example.com:8080",
        xtreamUser: "demo_user",
        xtreamPass: "demo_pass",
      },
      {
        name: "Canales Abiertos M3U",
        sourceType: "URL",
        sourceUri: "https://example.com/lista.m3u",
        epgUrl: "https://example.com/epg.xml",
        xtreamServer: "",
        xtreamUser: "",
        xtreamPass: "",
      },
    ],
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

function dbFor(uid) {
  return testEnv.authenticatedContext(uid).firestore({ databaseId: DATABASE_ID });
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore({ databaseId: DATABASE_ID });
}

test("Unauthenticated users cannot read or write user profiles, cloudPlaylists, or shareCodes", async () => {
  const db = unauthDb();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("cloudPlaylists").get()
  );
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_1")
      .set(validCloudPlaylistPayload(ALICE_UID))
  );
  await assertFails(db.collection("shareCodes").doc("GT-ABCD-1234").get());
  await assertFails(
    db
      .collection("shareCodes")
      .doc("GT-ABCD-1234")
      .set(validShareCodePayload(ALICE_UID))
  );
});

test("Owner can create, read, update, and delete UserAccount and CloudPlaylist", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Emmanuel",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Emmanuel TV",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const playlistRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloudPlaylists")
    .doc("pl_xtream_1");

  await assertSucceeds(playlistRef.set(validCloudPlaylistPayload(ALICE_UID, { createdAt: created, updatedAt: created })));

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .orderBy("updatedAt", "desc")
      .get()
  );

  await assertSucceeds(
    playlistRef.update({
      name: "TV Sala Principal",
      epgUrl: "https://epg.example.com/guide.xml",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject changing immutable ownerUid or createdAt
  await assertFails(
    playlistRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    playlistRef.update({
      ownerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra unknown field or @DocumentId 'id' leakage
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_extra_id")
      .set(validCloudPlaylistPayload(ALICE_UID, { id: "pl_extra_id" }))
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_future")
      .set(validCloudPlaylistPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) }))
  );

  await assertSucceeds(playlistRef.delete());
});

test("Cross-user isolation: Bob cannot read or modify Alice's profile or cloudPlaylists", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_secret")
      .set(validCloudPlaylistPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cloudPlaylists").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_secret")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_hijack")
      .set(validCloudPlaylistPayload(BOB_UID))
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloudPlaylists")
      .doc("pl_secret")
      .delete()
  );
});

test("ShareCodes: owner creates & lists own codes; another signed-in user can get by exact code but cannot list, modify, or delete", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const codeId = "GT-9K4M-7P2X";

  await assertSucceeds(
    aliceDb.collection("shareCodes").doc(codeId).set(validShareCodePayload(ALICE_UID))
  );

  // Owner's filtered query matches CloudSyncRepository.observeMyShareCodes(uid)
  const myCodes = await assertSucceeds(
    aliceDb.collection("shareCodes").where("ownerUid", "==", ALICE_UID).get()
  );
  assert.equal(myCodes.size, 1);

  // Unfiltered collection list must be rejected
  await assertFails(bobDb.collection("shareCodes").get());

  // Bob querying Alice's ownerUid must be rejected
  await assertFails(
    bobDb.collection("shareCodes").where("ownerUid", "==", ALICE_UID).get()
  );

  // Bob can fetch exact share code by ID (redeem on second device)
  const redeemed = await assertSucceeds(
    bobDb.collection("shareCodes").doc(codeId).get()
  );
  assert.equal(redeemed.exists, true);
  assert.equal(redeemed.data().itemCount, 2);

  // Bob cannot overwrite, update, or delete Alice's share code
  await assertFails(
    bobDb.collection("shareCodes").doc(codeId).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("shareCodes").doc(codeId).delete());

  // Reject short guessable codeId
  await assertFails(
    aliceDb.collection("shareCodes").doc("1234").set(validShareCodePayload(ALICE_UID))
  );

  // Reject mismatched itemCount vs entries.length
  await assertFails(
    aliceDb
      .collection("shareCodes")
      .doc("GT-BAD1-9999")
      .set(validShareCodePayload(ALICE_UID, { itemCount: 5 }))
  );

  // Owner can delete own share code
  await assertSucceeds(aliceDb.collection("shareCodes").doc(codeId).delete());
});

test("CloudFavorites and CloudProgress: owner CRUD succeeds, cross-user and invalid payloads fail", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const unauth = unauthDb();
  const created = new Date(Date.now() - 8000);

  const favRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloudFavorites")
    .doc("fav_abc123");

  const validFav = {
    ownerUid: ALICE_UID,
    streamUrl: "https://example.com/live/espn.m3u8",
    name: "ESPN Deportes",
    groupTitle: "Eventos en Vivo",
    kind: "LIVE",
    logoUrl: "https://example.com/espn.png",
    createdAt: created,
    updatedAt: created,
  };

  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("cloudFavorites").doc("fav_abc123").set(validFav));
  await assertSucceeds(favRef.set(validFav));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cloudFavorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloudFavorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloudFavorites").doc("fav_abc123").delete());
  await assertSucceeds(favRef.delete());

  const progRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloudProgress")
    .doc("pg_xyz789");

  const validProg = {
    ownerUid: ALICE_UID,
    streamUrl: "https://example.com/vod/movie.mp4",
    title: "Película Demo",
    groupTitle: "Cine",
    kind: "MOVIE",
    logoUrl: "",
    positionMs: 125000,
    durationMs: 5400000,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(progRef.set(validProg));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProgress").orderBy("updatedAt", "desc").get()
  );
  await assertFails(progRef.update({ positionMs: -10, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloudProgress").get());
  await assertSucceeds(progRef.delete());
});

