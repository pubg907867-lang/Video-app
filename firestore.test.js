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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("videos").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_clips",
      bio: "Bio",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create and partially update profile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Studio",
      handle: "alice_studio",
      bio: "Short clips creator",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated creator bio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, list, and delete video posts with strict parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_101").set({
      userId: ALICE_UID,
      creatorName: "Alice Studio",
      creatorHandle: "alice_studio",
      caption: "Sunset highway ride",
      hashtags: "#travel #sunset",
      soundName: "Original Sound - Alice",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
      thumbnailKey: "nature",
      category: "Travel",
      localOnly: false,
      durationSec: 15,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("videos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videos").get());

  // Reject invalid @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_102").set({
      id: "vid_102",
      userId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice",
      caption: "Should fail",
      hashtags: "",
      soundName: "Sound",
      videoUrl: "https://example.com/a.mp4",
      thumbnailKey: "neon",
      category: "Music",
      localOnly: false,
      durationSec: 12,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_103").set({
      userId: ALICE_UID,
      creatorName: "Alice",
      creatorHandle: "alice",
      caption: "Bad category",
      hashtags: "",
      soundName: "Sound",
      videoUrl: "https://example.com/a.mp4",
      thumbnailKey: "neon",
      category: "InvalidCat",
      localOnly: false,
      durationSec: 12,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_101").update({
      caption: "Golden hour highway ride",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_101").delete()
  );
});

test("Owner can manage likes, saves, follows, comments, and notifications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedVideos").doc("clip_1").set({
      videoId: "clip_1",
      caption: "Neon night drop",
      creatorHandle: "maya_beats",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      thumbnailKey: "neon",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").doc("clip_1").set({
      videoId: "clip_1",
      caption: "Neon night drop",
      creatorHandle: "maya_beats",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      thumbnailKey: "neon",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc("creator_maya").set({
      creatorId: "creator_maya",
      creatorHandle: "maya_beats",
      creatorName: "Maya Beats",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("cmt_1").set({
      userId: ALICE_UID,
      videoId: "clip_1",
      authorName: "Alice",
      authorHandle: "alice_studio",
      text: "Bahut zabardast video hai!",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_1").set({
      kind: "LIKE",
      title: "Video liked",
      detail: "You liked Neon night drop",
      targetVideoId: "clip_1",
      createdAt: past,
    })
  );

  // Notifications are append-only (no update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("ntf_1").update({
      title: "Tampered",
    })
  );

  // Cross-user isolation on subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("comments").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("following").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("likedVideos").doc("clip_1").get());
});
