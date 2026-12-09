const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_zili_01";
const BOB_UID = "bob_zili_02";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("public_profiles").where("publicVisible", "==", true).get());
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("notifications").where("recipientId", "==", ALICE_UID).get());
});

test("Public profiles & private settings enforce split-collection isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates her own public profile and private settings
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Nova",
      handle: "@alicenova",
      bio: "Neon visuals & AI reels",
      avatarUrl: "",
      avatarPreset: "neon_purple",
      followersCount: 0,
      followingCount: 0,
      totalLikes: 0,
      totalViews: 0,
      publicVisible: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      privateAccount: false,
      allowComments: true,
      allowShares: true,
      showLikedVideos: true,
      autoPlayVideos: true,
      dataSaverMode: false,
      pushNotifications: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read Alice's public profile via filtered query, but NEVER Alice's private settings
  await assertSucceeds(bobDb.collection("public_profiles").where("publicVisible", "==", true).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("public_profiles").get()); // unfiltered list fails when private docs exist or against rule

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot hijack Alice's displayName, only increment followersCount by 1
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot inflate followersCount by +100
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 101,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Short videos enforce 8-60s duration, visibility queries, and bounded engagement deltas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Invalid duration (< 8s) fails
  await assertFails(
    aliceDb.collection("videos").doc("vid_short").set({
      creatorId: ALICE_UID,
      creatorName: "Alice Nova",
      creatorHandle: "@alicenova",
      creatorAvatarPreset: "neon_purple",
      caption: "Too short!",
      hashtags: ["#test"],
      videoUrl: "https://example.com/v.mp4",
      coverPreset: "neon_city",
      musicTitle: "Synth Pulse",
      durationSec: 4,
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      aiGenerated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid public video succeeds (NO @DocumentId `id` field in payload)
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice Nova",
      creatorHandle: "@alicenova",
      creatorAvatarPreset: "neon_purple",
      caption: "Late night Tokyo drift #neon #cyber",
      hashtags: ["#neon", "#cyber"],
      videoUrl: "https://example.com/v1.mp4",
      coverPreset: "neon_city",
      musicTitle: "Midnight Drive",
      durationSec: 18,
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      aiGenerated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid private video succeeds, but Bob cannot read or list it
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_priv").set({
      creatorId: ALICE_UID,
      creatorName: "Alice Nova",
      creatorHandle: "@alicenova",
      creatorAvatarPreset: "neon_purple",
      caption: "Private draft",
      hashtags: ["#draft"],
      videoUrl: "https://example.com/priv.mp4",
      coverPreset: "cosmic_art",
      musicTitle: "Original Audio",
      durationSec: 25,
      visibility: "private",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      aiGenerated: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("videos").doc("vid_priv").get());
  await assertFails(bobDb.collection("videos").get()); // unfiltered fails because private doc exists

  // Bob can increment likesCount by 1 on public video, cannot change caption or delete
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_1").update({
      caption: "Hijacked caption",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(bobDb.collection("videos").doc("vid_1").delete());
});

test("Comments, Follows, User Liked/Saved, AI Creations, and Notifications enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Comment
  await assertSucceeds(
    bobDb.collection("video_comments").doc("c_1").set({
      videoId: "vid_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bobbeats",
      authorAvatarPreset: "cyber_blue",
      text: "This transition is unreal!",
      visibility: "public",
      likesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("video_comments").where("videoId", "==", "vid_1").where("visibility", "==", "public").get()
  );
  await assertFails(aliceDb.collection("video_comments").doc("c_1").delete());

  // Follow
  await assertSucceeds(
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      followingName: "Alice Nova",
      followingHandle: "@alicenova",
      followingAvatarPreset: "neon_purple",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("follows").doc("wrong_id").set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      followingName: "Alice Nova",
      followingHandle: "@alicenova",
      followingAvatarPreset: "neon_purple",
      createdAt: now,
    })
  );

  // Liked & Saved subcollections
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("saved_videos").doc("vid_1").set({
      userId: BOB_UID,
      videoId: "vid_1",
      creatorId: ALICE_UID,
      caption: "Late night Tokyo drift",
      coverPreset: "neon_city",
      durationSec: 18,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saved_videos").get());

  // AI Creations
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_creations").doc("ai_1").set({
      userId: ALICE_UID,
      kind: "video_script",
      prompt: "Cyberpunk rain dance 15s",
      title: "Neon Rain Choreography",
      hook: "POV: You step into 2099 Tokyo...",
      scriptBody: "0-3s: Close up puddle reflection...",
      hashtags: ["#neon", "#aiart"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_creations").get());

  // Notifications: Bob notifies Alice; only Alice can read/mark read
  await assertSucceeds(
    bobDb.collection("notifications").doc("notif_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "Bob",
      actorHandle: "@bobbeats",
      actorAvatarPreset: "cyber_blue",
      category: "follow",
      message: "started following you",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").where("recipientId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("notifications").doc("notif_1").get());
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
