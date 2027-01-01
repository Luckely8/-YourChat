const { onValueCreated } = require("firebase-functions/v2/database");
const { setGlobalOptions } = require("firebase-functions/v2");
const admin = require("firebase-admin");
const logger = require("firebase-functions/logger");

admin.initializeApp();

setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

const DB_INSTANCE = "yourchatapp-6ea16-default-rtdb";

exports.notifyNewMessage = onValueCreated(
  {
    ref: "/messages/{chatRoomId}/{messageId}",
    instance: DB_INSTANCE,
  },
  async (event) => {
    const message = event.data.val();
    if (!message) return;

    const chatRoomId = event.params.chatRoomId;
    const senderId = message.senderId;
    if (!senderId) return;

    // chatRoomId looks like "uidA-uidB"
    const parts = chatRoomId.split("-");
    const otherUid = parts.find((id) => id !== senderId);
    if (!otherUid) return;

    try {
      const db = admin.database();

      const [senderSnap, otherSnap] = await Promise.all([
        db.ref(`/users/${senderId}`).once("value"),
        db.ref(`/users/${otherUid}`).once("value"),
      ]);

      const sender = senderSnap.val() || {};
      const other = otherSnap.val() || {};
      const token = other.fcmToken;

      if (!token) {
        logger.log("No FCM token for user", otherUid);
        return;
      }

      let body = "New message";
      if (message.text) body = message.text;
      else if (message.imageUrl) body = "📷 Photo";
      else if (message.videoUrl) body = "🎬 Video";
      else if (message.audioUrl) body = "🎤 Voice message";

      await admin.messaging().send({
        notification: {
          title: sender.name || "New message",
          body: body,
        },
        data: {
          chatId: chatRoomId,
          senderId: senderId,
          senderName: sender.name || "Someone",
          body: body,
        },
        token: token,
      });

      logger.log("Notification sent to", otherUid);
    } catch (err) {
      logger.error("Error sending notification:", err);
    }
  }
);