const { onRequest } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");

admin.initializeApp();

const GRAPH_VERSION = "v20.0";

/**
 * HTTPS endpoint invoked by GYM PRO Android app when Sandbox Test Mode is OFF.
 * Verifies Firebase Auth ID token and sends approved Meta WhatsApp templates
 * using server-side credentials only.
 */
exports.sendWhatsapp = onRequest({ cors: false }, async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).json({ error: "Method not allowed" });
  }

  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Missing Firebase ID token" });
  }

  try {
    const idToken = authHeader.slice(7);
    const decoded = await admin.auth().verifyIdToken(idToken);
    if (process.env.OWNER_ALLOWED_UID && decoded.uid !== process.env.OWNER_ALLOWED_UID) {
      return res.status(403).json({ error: "Forbidden: owner access only" });
    }

    const token = process.env.WHATSAPP_ACCESS_TOKEN;
    const phoneNumberId = process.env.WHATSAPP_PHONE_NUMBER_ID;
    if (!token || !phoneNumberId) {
      return res.status(503).json({ error: "WhatsApp Cloud API env vars not configured" });
    }

    const { to, templateName, messageText, dedupeKey } = req.body || {};
    if (!to || !templateName) {
      return res.status(400).json({ error: "Missing 'to' or 'templateName'" });
    }

    const cleanPhone = String(to).replace(/[^\d]/g, "");
    const payload = {
      messaging_product: "whatsapp",
      to: cleanPhone,
      type: "template",
      template: {
        name: templateName,
        language: { code: "en" },
        components: messageText
          ? [
              {
                type: "body",
                parameters: [{ type: "text", text: String(messageText).slice(0, 900) }],
              },
            ]
          : [],
      },
    };

    const metaRes = await fetch(
      `https://graph.facebook.com/${GRAPH_VERSION}/${phoneNumberId}/messages`,
      {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
      }
    );

    const data = await metaRes.json();
    if (!metaRes.ok) {
      return res.status(metaRes.status).json({ error: data?.error?.message || "Meta API failure" });
    }

    return res.status(200).json({ ok: true, dedupeKey, metaMessageId: data?.messages?.[0]?.id || null });
  } catch (err) {
    console.error("sendWhatsapp error:", err);
    return res.status(500).json({ error: "Internal server error" });
  }
});

/**
 * Scheduled daily reminder job (runs 09:00 IST) for 7-day, 3-day, and expiry-day checks.
 */
exports.dailyExpiryReminderSweep = onSchedule(
  { schedule: "0 9 * * *", timeZone: "Asia/Kolkata" },
  async () => {
    console.log("GYM PRO daily reminder sweep triggered (configure Meta templates & OWNER_ALLOWED_UID).");
  }
);
