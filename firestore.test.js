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
const CHARLIE_UID = "charlie_789";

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
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users_public").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("statuses").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauthDb.collection("chats").doc("chat_1").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      lastMessageText: "Hi",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Private user profile & call logs are strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      about: "Hey there! I am using VerdeChat.",
      readReceipts: true,
      themeMode: "SYSTEM",
      wallpaperId: "doodle",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read or write Alice's private PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ about: "Hacked" }));

  // Alice can log her own calls; Bob cannot read them
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      userId: ALICE_UID,
      peerUid: BOB_UID,
      peerName: "Bob",
      callType: "VIDEO",
      direction: "OUTGOING",
      durationSeconds: 42,
      createdAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("calls").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calls").get());
});

test("Public directory query requires discoverable filter and blocks cross-user edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Available",
      discoverable: true,
      online: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered ordered query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("users_public")
      .where("discoverable", "==", true)
      .orderBy("displayName", "asc")
      .get()
  );
  await assertFails(bobDb.collection("users_public").get());
  await assertFails(bobDb.collection("users_public").doc(ALICE_UID).update({ online: false }));
});

test("Chats and messages enforce membership, sender integrity, and action-based updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  // Alice checks & creates her deterministic self-chat (fresh onboarding path)
  const selfChatDoc = await assertSucceeds(
    aliceDb.collection("chats").doc(`self_${ALICE_UID}`).get()
  );
  if (selfChatDoc.exists) throw new Error("Expected self-chat to not exist yet");
  await assertFails(bobDb.collection("chats").doc(`self_${ALICE_UID}`).get());
  await assertSucceeds(
    aliceDb.collection("chats").doc(`self_${ALICE_UID}`).set({
      chatType: "DIRECT",
      title: "Alice",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      lastMessageText: "Message yourself — notes, reminders, media",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      archivedBy: [],
      pinnedBy: [ALICE_UID],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice creates a chat with Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Tap to start chatting",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      requestStatus: "PENDING",
      requestedBy: ALICE_UID,
      requestRecipientUid: BOB_UID,
      requestIntroSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").update({
      requestStatus: "ACCEPTED",
      updatedAt: now,
    })
  );

  // Also create an Alice-only chat so unfiltered list queries are strictly tested
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_alice_only").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      lastMessageText: "Private note",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered list query succeeds for Alice & Bob; unfiltered fails; Charlie denied
  await assertSucceeds(bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(bobDb.collection("chats").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());
  await assertFails(charlieDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get());
  const charlieSnap = await assertSucceeds(
    charlieDb.collection("chats").where("memberUids", "array-contains", CHARLIE_UID).get()
  );
  if (charlieSnap.size !== 0) throw new Error("Charlie should see 0 chats");

  // Alice sends a message
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Hello Bob!",
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost `id` field matching @DocumentId trap
  await assertFails(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_bad").set({
      id: "msg_bad",
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Bad payload",
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Charlie cannot send or read messages in chat_ab
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_c").set({
      chatId: "chat_ab",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      messageType: "TEXT",
      text: "Intruder",
      reactions: {},
      starredBy: [],
      readBy: [CHARLIE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can react and mark read, but CANNOT edit Alice's message text
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      reactions: { [BOB_UID]: "❤️" },
      readBy: [ALICE_UID, BOB_UID],
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      text: "Forged text",
      edited: true,
      updatedAt: now,
    })
  );

  // Alice can edit her own message text
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      text: "Hello Bob! (updated)",
      edited: true,
      updatedAt: now,
    })
  );

  // Bob CANNOT delete Alice's normal message for everyone
  await assertFails(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      text: "This message was deleted",
      deletedForEveryone: true,
      messageType: "TEXT",
      updatedAt: now,
    })
  );

  // Alice sends a burnAfterRead + effect message and split bill; Bob can trigger burn and mark split paid
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_burn").set({
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Secret code 9482",
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      burnAfterRead: true,
      effect: "CONFETTI",
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_burn").update({
      text: "This message was deleted",
      deletedForEveryone: true,
      messageType: "TEXT",
      updatedAt: now,
    })
  );
  // Already-burned message cannot be rewritten again via the burn branch
  await assertFails(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_burn").update({
      text: "This message was deleted",
      deletedForEveryone: true,
      burnAfterRead: false,
      messageType: "TEXT",
      updatedAt: new Date(now.getTime() + 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").update({
      pinnedMessageId: "msg_1",
      pinnedMessagePreview: "Hello Bob! (updated)",
      updatedAt: now,
    })
  );
});

test("Statuses, Channels, and Communities enforce ownership and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);
  const now = new Date(Date.now() - 1000);

  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      statusType: "TEXT",
      text: "Shipping VerdeChat!",
      backgroundColorHex: 0xff00a884,
      visibility: "PRIVATE",
      audienceMode: "ALL",
      allowedUids: [ALICE_UID, BOB_UID],
      viewedBy: [ALICE_UID],
      likedBy: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    bobDb.collection("statuses").where("allowedUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("statuses").get());
  await assertFails(charlieDb.collection("statuses").doc("st_1").get());
  // Owner cannot reopen a private status to PUBLIC
  await assertFails(
    aliceDb.collection("statuses").doc("st_1").update({
      visibility: "PUBLIC",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("statuses").doc("st_1").update({
      viewedBy: [ALICE_UID, BOB_UID],
      likedBy: [BOB_UID],
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("statuses").doc("st_1").update({
      text: "Tampered",
      updatedAt: now,
    })
  );

  // Channels
  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_1").set({
      ownerId: ALICE_UID,
      name: "Android Builders",
      description: "Updates and tips",
      visibility: "PUBLIC",
      followerUids: [ALICE_UID],
      followerCount: 1,
      lastPostText: "Welcome!",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(bobDb.collection("channels").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(
    bobDb.collection("channels").doc("ch_1").update({
      followerUids: [ALICE_UID, BOB_UID],
      followerCount: 2,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("channels").doc("ch_1").collection("posts").doc("p_1").set({
      channelId: "ch_1",
      ownerId: BOB_UID,
      text: "Unauthorized post",
      visibility: "PUBLIC",
      reactions: {},
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Chat lastMessageReadBy, high-res media limits, and WebRTC call signaling rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  // Alice creates a chat with Bob and sends a 400k image message
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_media").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Photo",
      lastMessageType: "IMAGE",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageReadBy: [ALICE_UID],
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      requestStatus: "PENDING",
      requestedBy: ALICE_UID,
      requestRecipientUid: BOB_UID,
      requestIntroSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_media").update({
      requestStatus: "ACCEPTED",
      updatedAt: now,
    })
  );

  // Bob marks the chat thread read via lastMessageReadBy without needing to bump updatedAt
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_media").update({
      lastMessageReadBy: [ALICE_UID, BOB_UID],
    })
  );

  // 400k base64 payload succeeds; >900k fails
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_media").collection("messages").doc("img_hd").set({
      chatId: "chat_media",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "IMAGE",
      text: "Crisp photo",
      mediaData: "a".repeat(400000),
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("chats").doc("chat_media").collection("messages").doc("img_too_big").set({
      chatId: "chat_media",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "IMAGE",
      text: "",
      mediaData: "a".repeat(900005),
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // WebRTC call session: Alice rings Bob
  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("sess_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "RINGING",
      offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can query his call sessions, answer, and post ICE candidates
  await assertSucceeds(
    bobDb.collection("call_sessions").where("memberUids", "array-contains", BOB_UID).get()
  );
  // Callee cannot overwrite caller's offerSdp, and caller cannot overwrite callee's answerSdp
  await assertFails(
    bobDb.collection("call_sessions").doc("sess_1").update({
      offerSdp: "v=0\r\nspoofed\r\n",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("sess_1").update({
      status: "CONNECTED",
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("call_sessions").doc("sess_1").update({
      answerSdp: "v=0\r\nspoofed\r\n",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("sess_1").collection("candidates").doc("cand_1").set({
      sessionId: "sess_1",
      senderId: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 50000 typ host",
      createdAt: now,
    })
  );

  // Charlie (non-member) is strictly denied
  await assertFails(charlieDb.collection("call_sessions").doc("sess_1").get());
  await assertFails(
    charlieDb.collection("call_sessions").doc("sess_1").update({ status: "ENDED", updatedAt: now })
  );
  await assertFails(
    charlieDb.collection("call_sessions").doc("sess_1").collection("candidates").doc("cand_bad").set({
      sessionId: "sess_1",
      senderId: CHARLIE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:bad",
      createdAt: now,
    })
  );
});

test("Custom PFP base64 updates, theme accentColorId, and VIDEO messages pass rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Hey there!",
      readReceipts: true,
      themeMode: "DARK",
      wallpaperId: "doodle",
      accentColorId: "emerald",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Hey there!",
      discoverable: true,
      online: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  const customPfp = "data:image/jpeg;base64," + "x".repeat(45000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoUrl: customPfp,
      wallpaperId: "color:FF123456",
      accentColorId: "ocean",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).update({
      photoUrl: customPfp,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users_public").doc(ALICE_UID).update({
      photoUrl: "x".repeat(260000),
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_vid").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Video",
      lastMessageType: "VIDEO",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageReadBy: [ALICE_UID],
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      requestStatus: "PENDING",
      requestedBy: ALICE_UID,
      requestRecipientUid: BOB_UID,
      requestIntroSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    testEnv.authenticatedContext(BOB_UID).firestore().collection("chats").doc("chat_vid").update({
      requestStatus: "ACCEPTED",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_vid").collection("messages").doc("vid_1").set({
      chatId: "chat_vid",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "VIDEO",
      text: "Check this clip!",
      mediaData: "data:video/mp4;base64," + "v".repeat(120000),
      mediaDurationSec: 6,
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Hardened rules block cross-user list/map overwrites, follower spoofing, preview spoofing, and non-admin sends", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  // Admin-only group chat blocks non-admin message creation
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_admin_only").set({
      chatType: "GROUP",
      title: "Announcements",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      lastMessageText: "Welcome",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageReadBy: [ALICE_UID],
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      sendMessagesAdminsOnly: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("grp_admin_only").collection("messages").doc("m_bob").set({
      chatId: "grp_admin_only",
      senderId: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Not allowed",
      reactions: {},
      starredBy: [],
      readBy: [BOB_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot spoof Alice's message preview on a chat
  await assertFails(
    bobDb.collection("chats").doc("grp_admin_only").update({
      lastMessageText: "Spoofed message",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageReadBy: [BOB_UID],
      updatedAt: now,
    })
  );

  // Bob cannot remove Alice's reaction or star on a message
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_admin_only").collection("messages").doc("m_alice").set({
      chatId: "grp_admin_only",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Official update",
      reactions: { [ALICE_UID]: "👍" },
      starredBy: [ALICE_UID],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("grp_admin_only").collection("messages").doc("m_alice").update({
      reactions: { [BOB_UID]: "😂" },
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_admin_only").collection("messages").doc("m_alice").update({
      [`reactions.${BOB_UID}`]: "❤️",
      updatedAt: now,
    })
  );

  // Bob cannot wipe Alice's status view, like, or reaction
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_guard").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      statusType: "TEXT",
      text: "Hello!",
      backgroundColorHex: 0xff00a884,
      visibility: "PRIVATE",
      audienceMode: "ALL",
      allowedUids: [ALICE_UID, BOB_UID],
      viewedBy: [ALICE_UID],
      likedBy: [ALICE_UID],
      reactions: { [ALICE_UID]: "🔥" },
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("statuses").doc("st_guard").update({
      viewedBy: [BOB_UID],
      reactions: { [BOB_UID]: "❤️" },
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("statuses").doc("st_guard").update({
      likedBy: [BOB_UID],
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("statuses").doc("st_guard").update({
      viewedBy: [ALICE_UID, BOB_UID],
      likedBy: [ALICE_UID, BOB_UID],
      [`reactions.${BOB_UID}`]: "❤️",
      updatedAt: now,
    })
  );

  // Bob cannot inflate channel followerCount without matching self follow
  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_guard").set({
      ownerId: ALICE_UID,
      name: "News",
      description: "Updates",
      visibility: "PUBLIC",
      followerUids: [ALICE_UID],
      followerCount: 1,
      lastPostText: "Init",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    bobDb.collection("channels").doc("ch_guard").update({
      followerUids: [ALICE_UID, BOB_UID],
      followerCount: 999,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("channels").doc("ch_guard").update({
      followerUids: [BOB_UID],
      followerCount: 1,
      updatedAt: now,
    })
  );
});

test("Message Requests enforce single intro TEXT, hidden read receipts, and recipient-only Accept/Decline", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const now = new Date(Date.now() - 1000);

  // Alice creates a new 2-member direct chat as PENDING
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_req_ab").set({
      chatType: "DIRECT",
      title: "Bob",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Send a message to start a chat request",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      lastMessageReadBy: [ALICE_UID],
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      requestStatus: "PENDING",
      requestedBy: ALICE_UID,
      requestRecipientUid: BOB_UID,
      requestIntroSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot send a media message while PENDING
  await assertFails(
    aliceDb.collection("chats").doc("dm_req_ab").collection("messages").doc("m_img").set({
      chatId: "dm_req_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "IMAGE",
      text: "Photo",
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends her single intro TEXT message and flips requestIntroSent -> true
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("chats").doc("dm_req_ab").collection("messages").doc("m_intro"), {
    chatId: "dm_req_ab",
    senderId: ALICE_UID,
    senderName: "Alice",
    memberUids: [ALICE_UID, BOB_UID],
    messageType: "TEXT",
    text: "Hey Bob! Can we chat?",
    reactions: {},
    starredBy: [],
    readBy: [ALICE_UID],
    forwarded: false,
    edited: false,
    deletedForEveryone: false,
    deletedForUids: [],
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("chats").doc("dm_req_ab"), {
    lastMessageText: "Hey Bob! Can we chat?",
    lastMessageType: "TEXT",
    lastMessageSenderId: ALICE_UID,
    lastMessageSenderName: "Alice",
    lastMessageReadBy: [ALICE_UID],
    requestIntroSent: true,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Alice cannot send a second message before Bob accepts
  await assertFails(
    aliceDb.collection("chats").doc("dm_req_ab").collection("messages").doc("m_second").set({
      chatId: "dm_req_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Ping again!",
      reactions: {},
      starredBy: [],
      readBy: [ALICE_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot accept her own request
  await assertFails(
    aliceDb.collection("chats").doc("dm_req_ab").update({
      requestStatus: "ACCEPTED",
      updatedAt: now,
    })
  );

  // Bob cannot leak read receipt while PENDING
  await assertFails(
    bobDb.collection("chats").doc("dm_req_ab").update({
      lastMessageReadBy: [ALICE_UID, BOB_UID],
      updatedAt: now,
    })
  );

  // Bob declines the request; further messages are denied
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_req_ab").update({
      requestStatus: "DECLINED",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("dm_req_ab").collection("messages").doc("m_after_decline").set({
      chatId: "dm_req_ab",
      senderId: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Nope",
      reactions: {},
      starredBy: [],
      readBy: [BOB_UID],
      forwarded: false,
      edited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("FCM tokens subcollection is strictly isolated to owning user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const tokenDocId = "a1b2c3d4e5f60718293a4b5c6d7e8f9012345678";

  // Owner can register and refresh a device FCM token
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc(tokenDocId).set({
      token: "fcm_sample_token_value_1234567890",
      platform: "android",
      deviceName: "Pixel 8",
      appVersion: "1.0",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").get()
  );

  // Other users and unauthenticated clients cannot read, create, update, or delete Alice's tokens
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc(tokenDocId).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc(tokenDocId).delete()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc(tokenDocId).get()
  );

  // Reject unexpected extra fields and invalid platforms
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("bad_token_doc").set({
      token: "fcm_sample_token_value_1234567890",
      platform: "symbian",
      updatedAt: now,
    })
  );

  // Owner can remove token on sign-out / toggle off
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc(tokenDocId).delete()
  );
});

test("VerdeAI ai_messages allow compact imageDataUrl and block invalid or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_img_1").set({
      role: "user",
      content: "Describe this screenshot",
      model: "verde-1.3",
      imageDataUrl: "data:image/jpeg;base64," + "a".repeat(2000),
      createdAt: now,
    })
  );
  // Reject non-image URL or oversized payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_img_bad").set({
      role: "user",
      content: "Bad attachment",
      imageDataUrl: "https://example.com/evil.png",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_img_huge").set({
      role: "user",
      content: "Too huge",
      imageDataUrl: "data:image/jpeg;base64," + "a".repeat(260000),
      createdAt: now,
    })
  );
  // Bob cannot read Alice's AI messages
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_img_1").get()
  );
});

test("Admin Center config rules, public channel moderation, and strict privacy isolation", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "romendraroy4@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedAdminDb = testEnv.authenticatedContext("admin_unverified", {
    email: "romendraroy4@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);
  const now = new Date(Date.now() - 1000);

  const systemPayload = {
    announcementEnabled: true,
    announcementId: "ann_1",
    announcementTitle: "Scheduled update",
    announcementBody: "VerdeChat 2.0 rolls out tonight.",
    announcementSeverity: "UPDATE",
    maintenanceEnabled: false,
    maintenanceTitle: "Back soon",
    maintenanceMessage: "Quick maintenance in progress.",
    updatedAt: now,
  };
  const flagsPayload = {
    verdeAiEnabled: true,
    callsEnabled: true,
    statusesEnabled: true,
    channelsEnabled: true,
    gifsEnabled: false,
    stickersEnabled: true,
    updatedAt: now,
  };

  // Non-admin and unverified admin cannot write system_status or feature_flags
  await assertFails(aliceDb.collection("app_config").doc("system_status").set(systemPayload));
  await assertFails(unverifiedAdminDb.collection("app_config").doc("system_status").set(systemPayload));
  await assertFails(bobDb.collection("app_config").doc("feature_flags").set(flagsPayload));

  // Verified admin can write valid payloads; invalid severity fails
  await assertSucceeds(adminDb.collection("app_config").doc("system_status").set(systemPayload));
  await assertFails(
    adminDb.collection("app_config").doc("system_status").set({
      ...systemPayload,
      announcementSeverity: "CRITICAL",
    })
  );
  await assertSucceeds(adminDb.collection("app_config").doc("feature_flags").set(flagsPayload));

  // Signed-in users can get (not list) config docs
  await assertSucceeds(aliceDb.collection("app_config").doc("system_status").get());
  await assertSucceeds(bobDb.collection("app_config").doc("feature_flags").get());
  await assertFails(aliceDb.collection("app_config").get());

  // Public channel moderation: admin can delete public posts/channels; Bob cannot
  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_mod").set({
      ownerId: ALICE_UID,
      name: "Moderation Test",
      description: "Public feed",
      visibility: "PUBLIC",
      followerUids: [ALICE_UID],
      followerCount: 1,
      lastPostText: "Hello",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_mod").collection("posts").doc("p_mod").set({
      channelId: "ch_mod",
      ownerId: ALICE_UID,
      text: "Sample post",
      visibility: "PUBLIC",
      reactions: {},
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("channels").doc("ch_mod").collection("posts").doc("p_mod").delete());
  await assertFails(bobDb.collection("channels").doc("ch_mod").delete());
  await assertSucceeds(adminDb.collection("channels").doc("ch_mod").collection("posts").doc("p_mod").delete());
  await assertSucceeds(adminDb.collection("channels").doc("ch_mod").delete());

  // Strict privacy invariant: admin CANNOT read private user data, chats, statuses, calls, or AI messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Private",
      readReceipts: true,
      themeMode: "DARK",
      wallpaperId: "doodle",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_priv").set({
      role: "user",
      content: "Private AI prompt",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_priv").set({
      chatType: "DIRECT",
      title: "",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Secret",
      lastMessageType: "TEXT",
      lastMessageSenderId: ALICE_UID,
      lastMessageSenderName: "Alice",
      archivedBy: [],
      pinnedBy: [],
      mutedBy: [],
      favoritedBy: [],
      typingUids: [],
      disappearingSeconds: 0,
      requestStatus: "PENDING",
      requestedBy: ALICE_UID,
      requestRecipientUid: BOB_UID,
      requestIntroSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_priv").update({
      requestStatus: "ACCEPTED",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_priv").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      statusType: "TEXT",
      text: "Private status",
      backgroundColorHex: 0xff00a884,
      visibility: "PRIVATE",
      audienceMode: "ALL",
      allowedUids: [ALICE_UID, BOB_UID],
      viewedBy: [ALICE_UID],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(adminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(adminDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_priv").get());
  await assertFails(adminDb.collection("chats").doc("chat_priv").get());
  await assertFails(adminDb.collection("statuses").doc("st_priv").get());
  await assertFails(adminDb.collection("chats").get());
});

test("VerdeAI daily image quota enforces 3/day for users and exempts admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminUid = "admin_quota_uid";
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "romendraroy4@gmail.com",
    email_verified: true,
  }).firestore();
  const day = "2026-12-29";
  const past = new Date(Date.now() - 1000);

  const aliceRef = aliceDb.collection("users").doc(ALICE_UID).collection("ai_usage").doc(day);
  // Cannot create starting at 0 or 4
  await assertFails(aliceRef.set({ dateKey: day, imageGenCount: 0, updatedAt: past }));
  await assertFails(aliceRef.set({ dateKey: day, imageGenCount: 4, updatedAt: past }));
  // Valid increments: 1 -> 2 -> 3
  await assertSucceeds(aliceRef.set({ dateKey: day, imageGenCount: 1, updatedAt: past }));
  await assertFails(aliceRef.update({ dateKey: day, imageGenCount: 3, updatedAt: past })); // cannot skip +1
  await assertSucceeds(aliceRef.update({ dateKey: day, imageGenCount: 2, updatedAt: past }));
  await assertSucceeds(aliceRef.update({ dateKey: day, imageGenCount: 3, updatedAt: past }));
  // 4th blocked for regular user
  await assertFails(aliceRef.update({ dateKey: day, imageGenCount: 4, updatedAt: past }));
  // Cannot reset or delete
  await assertFails(aliceRef.update({ dateKey: day, imageGenCount: 0, updatedAt: past }));
  await assertFails(aliceRef.delete());
  // Bob cannot read or modify Alice's quota
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_usage").doc(day).get());

  // Admin can exceed 3/day
  const adminRef = adminDb.collection("users").doc(adminUid).collection("ai_usage").doc(day);
  await assertSucceeds(adminRef.set({ dateKey: day, imageGenCount: 1, updatedAt: past }));
  await assertSucceeds(adminRef.update({ dateKey: day, imageGenCount: 2, updatedAt: past }));
  await assertSucceeds(adminRef.update({ dateKey: day, imageGenCount: 3, updatedAt: past }));
  await assertSucceeds(adminRef.update({ dateKey: day, imageGenCount: 4, updatedAt: past }));

  // Unverified tester@verdechat.test cannot claim admin privileges
  const unverifiedTestUid = "unverified_tester_uid";
  const unverifiedTestDb = testEnv.authenticatedContext(unverifiedTestUid, {
    email: "tester@verdechat.test",
    email_verified: false,
  }).firestore();
  const uRef = unverifiedTestDb.collection("users").doc(unverifiedTestUid).collection("ai_usage").doc(day);
  await assertSucceeds(uRef.set({ dateKey: day, imageGenCount: 1, updatedAt: past }));
  await assertSucceeds(uRef.update({ dateKey: day, imageGenCount: 2, updatedAt: past }));
  await assertSucceeds(uRef.update({ dateKey: day, imageGenCount: 3, updatedAt: past }));
  await assertFails(uRef.update({ dateKey: day, imageGenCount: 4, updatedAt: past }));

  // Verified tester@verdechat.test IS admin and can exceed 3/day
  const verifiedTestUid = "verified_tester_uid";
  const verifiedTestDb = testEnv.authenticatedContext(verifiedTestUid, {
    email: "tester@verdechat.test",
    email_verified: true,
  }).firestore();
  const vRef = verifiedTestDb.collection("users").doc(verifiedTestUid).collection("ai_usage").doc(day);
  await assertSucceeds(vRef.set({ dateKey: day, imageGenCount: 1, updatedAt: past }));
  await assertSucceeds(vRef.update({ dateKey: day, imageGenCount: 2, updatedAt: past }));
  await assertSucceeds(vRef.update({ dateKey: day, imageGenCount: 3, updatedAt: past }));
  await assertSucceeds(vRef.update({ dateKey: day, imageGenCount: 4, updatedAt: past }));
});

