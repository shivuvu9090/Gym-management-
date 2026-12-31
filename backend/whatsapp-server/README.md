# GymChief Automated WhatsApp & Backend Server

This server enables **true 24/7 automatic WhatsApp reminders** (without tapping!) and keeps all Meta API tokens securely on the server.

## Included Architecture
- **Automatic daily WhatsApp cron scheduler** (sends due & expiry reminders automatically via Meta WhatsApp Business Cloud API)
- **Server-side API keys** (`.env` only — never bundled in APK or web app)
- **Redis cache** (`REDIS_URL`, with automatic in-memory fallback)
- **Rate limiting** (sliding window per IP)
- **Circuit breaker** (opens for 60s after 3 consecutive Meta API failures)
- **Background job queue** (paced async sender with retry)
- **Argon2id / scrypt password hashing** (`argon2` optional, Node `scrypt` built-in default)
- **Role-Based Access Control (RBAC)** (`owner` and `staff` signed tokens)
- **Automatic rolling backups & rollback** (`POST /api/backup/rollback`)
- **Load-balancer ready `/health` endpoint**

## Quick Deploy (Render / Railway / Cloud Run / VPS)
1. Copy `.env.example` to `.env` and fill in:
   - `META_PHONE_NUMBER_ID`
   - `META_ACCESS_TOKEN`
   - `META_DEFAULT_TEMPLATE` (approved WhatsApp reminder template)
   - `JWT_SECRET`, `OWNER_PASSWORD`, `STAFF_PASSWORD`
   - Optional: `REDIS_URL`
2. Install & start:
   ```bash
   npm install
   npm install argon2 node-cron redis   # optional recommended upgrades
   npm start
   ```
3. Paste the deployed HTTPS server URL into **GymChief Web → More → Auto WhatsApp reminders → API Settings → Backend Server URL**.
4. Put a Load Balancer / Cloudflare / Nginx proxy in front pointing health checks to `GET /health`.
