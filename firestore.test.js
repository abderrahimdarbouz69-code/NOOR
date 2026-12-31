const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nour_123";
const BOB_UID = "bob_nour_456";
const ADMIN_UID = "admin_nour_999";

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("videos").get());
  await assertFails(unauthDb.collection("quran_rooms").get());
  await assertFails(unauthDb.collection("messages").get());
  await assertFails(unauthDb.collection("reports").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      cityName: "مكة المكرمة",
      latitude: 21.4225,
      longitude: 39.8262,
      preferredTafsir: "ibn_kathir",
      lastSurahNumber: 1,
      lastAyahNumber: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner: user profile rewards, streak cap, verifiedBadge anti-cheat, wellbeing & theme", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      cityName: "مكة المكرمة",
      latitude: 21.4225,
      longitude: 39.8262,
      preferredTafsir: "ibn_kathir",
      lastSurahNumber: 1,
      lastAyahNumber: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Legitimate wellbeing & theme update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cosmeticTheme: "emerald_sanctuary",
      parentalModeEnabled: true,
      dailyLimitMinutes: 45,
      darkModeEnabled: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Reject claiming verifiedBadge with < 100 points
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardPoints: 50,
      streakDays: 7,
      verifiedBadge: true,
      claimedMilestones: ["streak_7"],
      lastActiveDateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Reject jumping > 500 points in one update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardPoints: 900,
      streakDays: 180,
      verifiedBadge: true,
      claimedMilestones: ["streak_180"],
      lastActiveDateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Legitimate 7-day (+50 pts) then 30-day (+100 pts) keep verifiedBadge unchanged (owner-only!)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardPoints: 50,
      streakDays: 7,
      verifiedBadge: false,
      claimedMilestones: ["streak_7"],
      lastActiveDateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardPoints: 150,
      streakDays: 30,
      verifiedBadge: true,
      claimedMilestones: ["streak_7", "streak_30"],
      lastActiveDateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardPoints: 150,
      streakDays: 30,
      verifiedBadge: false,
      claimedMilestones: ["streak_7", "streak_30"],
      lastActiveDateKey: "2026-12-29",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Owner: bookmarks, watch_library, subscriptions, daily_logs, reminder_settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_library").doc("watch_later_v1").set({
      userId: ALICE_UID,
      videoId: "v1",
      listType: "watch_later",
      videoTitle: "تدبر سورة العصر",
      creatorName: "الشيخ أحمد",
      formatType: "long",
      mediaUrl: "https://example.com/lesson.mp4",
      sourceReference: "تفسير ابن كثير",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc(BOB_UID).set({
      userId: ALICE_UID,
      creatorId: BOB_UID,
      creatorName: "Bob",
      verifiedCreator: false,
      createdAt: now,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watch_library").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").get());
});

test("Videos & comments: enforce MP4/WebM, >360p, <=10GB, noMusic, license, and admin moderation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const past = new Date(Date.now() - 4000);

  const baseVideo = {
    creatorId: ALICE_UID,
    creatorName: "أحمد",
    title: "شرح سورة الفاتحة",
    description: "درس ميسر من تفسير ابن كثير",
    category: "تفسير وتدبر",
    formatType: "long",
    orientation: "landscape",
    mimeType: "video/mp4",
    resolutionHeight: 720,
    fileSizeBytes: 50000000,
    mediaUrl: "https://example.com/fatiha.mp4",
    thumbnailLabel: "تفسير وتدبر",
    sourceReference: "تفسير ابن كثير",
    contentLabel: "verified_source",
    noMusicAttested: true,
    licenseAttested: true,
    moderationStatus: "approved",
    moderationReason: "",
    verifiedIslamicContent: false,
    likesCount: 0,
    commentsCount: 0,
    viewsCount: 0,
    offlineSupported: false,
    createdAt: past,
    updatedAt: past,
  };

  // Valid upload succeeds
  await assertSucceeds(aliceDb.collection("videos").doc("vid_ok").set(baseVideo));

  // Reject <= 360p
  await assertFails(aliceDb.collection("videos").doc("vid_lowres").set({ ...baseVideo, resolutionHeight: 360 }));
  // Reject invalid mime type
  await assertFails(aliceDb.collection("videos").doc("vid_avi").set({ ...baseVideo, mimeType: "video/avi" }));
  // Reject > 10GB
  await assertFails(aliceDb.collection("videos").doc("vid_huge").set({ ...baseVideo, fileSizeBytes: 10737418241 }));
  // Reject missing no-music attestation
  await assertFails(aliceDb.collection("videos").doc("vid_music").set({ ...baseVideo, noMusicAttested: false }));
  // Reject creator self-verifying Islamic content
  await assertFails(aliceDb.collection("videos").doc("vid_selfverify").set({ ...baseVideo, verifiedIslamicContent: true }));

  // Bob can like (+1) and comment, but cannot remove/verify Alice's video
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_ok").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_ok").update({
      verifiedIslamicContent: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_ok").collection("comments").doc("cmt_1").set({
      userId: BOB_UID,
      authorName: "سالم",
      authorVerified: false,
      text: "جزاكم الله خيراً على هذا التوضيح",
      moderationStatus: "approved",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin CAN verify or moderate video
  await assertSucceeds(
    adminDb.collection("videos").doc("vid_ok").update({
      verifiedIslamicContent: true,
      moderationReason: "تم التحقق من المصدر",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Quran reading rooms: OR precedence enforces host/timestamp guards properly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("quran_rooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "أحمد",
      title: "حلقة سورة الكهف",
      targetSurahNumber: 18,
      targetSurahName: "الكهف",
      scheduledLabel: "الجمعة عصراً",
      participantCount: 1,
      roomStatus: "active",
      verifiedHost: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can increment participantCount by +1
  await assertSucceeds(
    bobDb.collection("quran_rooms").doc("room_1").update({
      participantCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot close Alice's room
  await assertFails(
    bobDb.collection("quran_rooms").doc("room_1").update({
      roomStatus: "completed",
      scheduledLabel: "مغلق",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Host cannot tamper with createdAt on roomStatus update (verifies fixed parenthesization!)
  await assertFails(
    aliceDb.collection("quran_rooms").doc("room_1").update({
      roomStatus: "completed",
      scheduledLabel: "مغلق",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Messages: participant-scoped privacy strictly enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_outsider_789").firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "أحمد",
      recipientId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      threadId: `${ALICE_UID}_${BOB_UID}`,
      body: "السلام عليكم، تذكرة بقراءة سورة الملك",
      messageType: "direct",
      createdAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("messages").where("participantIds", "array-contains", BOB_UID).get());
  await assertFails(eveDb.collection("messages").doc("msg_1").get());
  await assertFails(eveDb.collection("messages").where("participantIds", "array-contains", ALICE_UID).get());
});

test("Reports & Appeals: non-admins scoped to own reports, admins manage queue, /admins read-only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      reporterName: "أحمد",
      targetType: "video",
      targetId: "vid_1",
      targetTitle: "مقطع تجريبي",
      reportKind: "inaccurate_ref",
      reason: "المرجع المذكور في الحديث يحتاج تصحيحاً",
      evidenceReference: "صحيح مسلم (804)",
      status: "pending",
      resolutionNote: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice can list her own reports with whereEqualTo("reporterId", ALICE_UID)
  await assertSucceeds(aliceDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  // Bob cannot read Alice's report or list all reports
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());
  // Non-admin cannot promote self into /admins
  await assertFails(bobDb.collection("admins").doc(BOB_UID).set({ role: "admin" }));

  // Admin can list all reports and resolve them
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "resolved",
      resolutionNote: "تمت المراجعة وتصحيح المرجع.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Pass 2: policy/lang prefs, blocks, posts/polls, message readAt, support_tickets", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_outsider_789").firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const past = new Date(Date.now() - 3000);

  // User policy/language/privacy update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      cityName: "الرباط",
      latitude: 34.0209,
      longitude: -6.8416,
      preferredTafsir: "ibn_kathir",
      lastSurahNumber: 1,
      lastAyahNumber: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      acceptedPolicyVersion: "2.0.0",
      acceptedPolicyAt: Date.now() - 1000,
      appLanguage: "fr",
      fontScale: 1.15,
      allowDirectMessages: false,
      profileVisibility: "private",
      autoplayVideos: false,
      dataSaverEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Blocks: owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocks").doc(BOB_UID).set({
      userId: ALICE_UID,
      blockedUserId: BOB_UID,
      blockedUserName: "Bob",
      createdAt: past,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocks").get());

  // Posts & Polls
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "أحمد",
      authorVerified: false,
      postType: "poll",
      body: "ما هو وردكم اليوم؟ #القرآن",
      hashtags: ["#القرآن"],
      pollQuestion: "كم آية تقرأ يومياً؟",
      pollOptions: ["10 آيات", "20 آية", "صفحة"],
      pollVotes: { "0": 0, "1": 0, "2": 0 },
      votedUserIds: [],
      pinned: false,
      likesCount: 0,
      likedUserIds: [],
      sourceReference: "",
      moderationStatus: "approved",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      pollVotes: { "0": 0, "1": 1, "2": 0 },
      votedUserIds: [BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Message readAt allowed only for participant
  await assertSucceeds(
    aliceDb.collection("messages").doc("msg_2").set({
      senderId: ALICE_UID,
      senderName: "أحمد",
      recipientId: BOB_UID,
      participantIds: [ALICE_UID, BOB_UID],
      threadId: `${ALICE_UID}_${BOB_UID}`,
      body: "تذكرة بسورة الكهف",
      messageType: "direct",
      replyToBody: "",
      voiceNotePath: "",
      createdAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("messages").doc("msg_2").update({ readAt: new Date(Date.now() - 400) })
  );
  await assertFails(
    eveDb.collection("messages").doc("msg_2").update({ readAt: new Date(Date.now() - 300) })
  );

  // Support tickets: owner creates & reads own, admin reads/updates all
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "أحمد",
      ticketType: "suggestion",
      subject: "اقتراح تحسين",
      message: "إضافة مزيد من القراء المغاربة للاستماع دون اتصال.",
      status: "open",
      responseNote: "",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "resolved",
      responseNote: "شكراً لاقتراحك، تمت إضافته لخارطة الطريق.",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Pass 3: unique @username index, social profile bio/website/media paths & anti-spoof", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      cityName: "المدينة المنورة",
      latitude: 24.4672,
      longitude: 39.6111,
      preferredTafsir: "ibn_kathir",
      lastSurahNumber: 2,
      lastAyahNumber: 50,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice reserves unique @noor_ahmed
  await assertSucceeds(
    aliceDb.collection("usernames").doc("noor_ahmed").set({
      userId: ALICE_UID,
      username: "noor_ahmed",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Invalid username format rejected (uppercase / special chars)
  await assertFails(
    bobDb.collection("usernames").doc("Bad!Name").set({
      userId: BOB_UID,
      username: "Bad!Name",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Bob CANNOT hijack or delete Alice's username
  await assertFails(
    bobDb.collection("usernames").doc("noor_ahmed").set({
      userId: BOB_UID,
      username: "noor_ahmed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("usernames").doc("noor_ahmed").delete());
  await assertFails(bobDb.collection("usernames").get());

  // Alice updates social profile details cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "أحمد المنصور",
      username: "noor_ahmed",
      bio: "طالب علم محب للقرآن وتفسير ابن كثير.",
      websiteUrl: "https://example.org",
      profileVisibility: "public",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Alice updates avatar and cover local paths
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarLocalPath: "/data/user/0/app/files/profile_media/avatar_alice.jpg",
      coverLocalPath: "/data/user/0/app/files/profile_media/cover_alice.jpg",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Alice cannot spoof followersCount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      followersCount: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Pass 4: public_profiles directory discovery, privacy & anti-spoof locks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  const validPublicProfile = {
    userId: ALICE_UID,
    displayName: "أحمد المنصور",
    username: "noor_ahmed",
    bio: "طالب علم محب للقرآن والتفسير",
    cityName: "المدينة المنورة",
    websiteUrl: "https://example.org",
    avatarUrl: "",
    verifiedBadge: false,
    profileVisibility: "public",
    allowDirectMessages: true,
    followersCount: 0,
    followingCount: 0,
    searchKeywords: "احمد المنصور noor_ahmed المدينة المنورة طالب علم",
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("public_profiles").get());

  // Reject self-verification or spoofed follower counts on create
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      ...validPublicProfile,
      verifiedBadge: true,
    })
  );
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      ...validPublicProfile,
      followersCount: 500,
    })
  );

  // Alice creates valid public profile card
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfile)
  );

  // Signed-in Bob can read and list directory for friend search
  await assertSucceeds(bobDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("public_profiles").get());

  // Alice can update her searchable fields
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "قارئ ومهتم بتدبر القرآن",
      cityName: "مكة المكرمة",
      searchKeywords: "احمد المنصور noor_ahmed مكة المكرمة تدبر",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot self-verify or alter follower counts on update
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      verifiedBadge: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot modify or delete Alice's public profile
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("public_profiles").doc(ALICE_UID).delete());

  // Alice can delete her own public profile card
  await assertSucceeds(aliceDb.collection("public_profiles").doc(ALICE_UID).delete());
});

test("Pass 5: Verified Owner email full control, spoofed unverified rejected, and ban enforcement", async () => {
  const OWNER_EMAIL = "darbouzabderrahim812@gmail.com";
  const ownerDb = testEnv.authenticatedContext("owner_uid_1", {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid_1", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice initializes her user doc and public profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      cityName: "الرباط",
      latitude: 34.0209,
      longitude: -6.8416,
      preferredTafsir: "ibn_kathir",
      lastSurahNumber: 1,
      lastAyahNumber: 1,
      rewardPoints: 0,
      streakDays: 1,
      verifiedBadge: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      username: "ahmed_user",
      bio: "طالب علم",
      cityName: "الرباط",
      websiteUrl: "",
      avatarUrl: "",
      verifiedBadge: false,
      profileVisibility: "public",
      allowDirectMessages: true,
      followersCount: 0,
      followingCount: 0,
      searchKeywords: "أحمد ahmed_user الرباط",
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("usernames").doc("ahmed_user").set({
      userId: ALICE_UID,
      username: "ahmed_user",
      updatedAt: past,
    })
  );

  // Unverified spoof email MUST be denied admin listing, banning, verifying, and deleting
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("users").doc(ALICE_UID).update({
    accountStatus: "banned",
    banReason: "spoof",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(spoofDb.collection("users").doc(ALICE_UID).delete());

  // Verified owner email can list all users, grant verifiedBadge, and ban Alice
  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).update({
    verifiedBadge: true,
    updatedAt: new Date(Date.now() - 3000),
  }));
  await assertSucceeds(ownerDb.collection("public_profiles").doc(ALICE_UID).update({
    verifiedBadge: true,
    updatedAt: new Date(Date.now() - 3000),
  }));
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).update({
    accountStatus: "banned",
    banReason: "مخالفة ضوابط النشر",
    updatedAt: new Date(Date.now() - 2000),
  }));
  await assertSucceeds(ownerDb.collection("public_profiles").doc(ALICE_UID).update({
    accountStatus: "banned",
    banReason: "مخالفة ضوابط النشر",
    updatedAt: new Date(Date.now() - 2000),
  }));

  // Banned Alice CANNOT create posts, videos, comments, messages, or rooms
  await assertFails(aliceDb.collection("posts").doc("post_banned").set({
    authorId: ALICE_UID,
    authorName: "أحمد",
    authorVerified: false,
    postType: "text",
    body: "محاولة نشر بعد الحظر",
    hashtags: [],
    pollQuestion: "",
    pollOptions: [],
    pollVotes: {},
    votedUserIds: [],
    pinned: false,
    likesCount: 0,
    likedUserIds: [],
    sourceReference: "",
    moderationStatus: "approved",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("messages").doc("msg_banned").set({
    senderId: ALICE_UID,
    senderName: "أحمد",
    recipientId: BOB_UID,
    participantIds: [ALICE_UID, BOB_UID],
    threadId: "t_banned",
    body: "رسالة بعد الحظر",
    messageType: "direct",
    createdAt: new Date(Date.now() - 1000),
  }));
  // Banned Alice CANNOT unban herself
  await assertFails(aliceDb.collection("public_profiles").doc(ALICE_UID).update({
    accountStatus: "active",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Verified Owner can publish official pinned announcement
  await assertSucceeds(ownerDb.collection("posts").doc("ann_official").set({
    authorId: "owner_uid_1",
    authorName: "إدارة نور",
    authorVerified: true,
    postType: "text",
    body: "إعلان رسمي لجميع أعضاء منصة نور المباركة",
    hashtags: ["#إعلان_رسمي"],
    pollQuestion: "",
    pollOptions: [],
    pollVotes: {},
    votedUserIds: [],
    pinned: true,
    likesCount: 0,
    likedUserIds: [],
    sourceReference: "إدارة نور",
    moderationStatus: "approved",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Verified Owner can unban, then delete Alice's username, public profile, and user doc
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).update({
    accountStatus: "active",
    banReason: "",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(ownerDb.collection("usernames").doc("ahmed_user").delete());
  await assertSucceeds(ownerDb.collection("public_profiles").doc(ALICE_UID).delete());
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).delete());
});



