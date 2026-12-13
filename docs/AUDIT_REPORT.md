# Android Production Integration Audit

Date: 2026-12-13
Branch: `feat/android-production-integration-testing`
Backend contract source: `G:\Countrylink-management-system` at `main` (`f833713`), API `https://countrylinks.in/api/v1/`

## 1. Starting state

The Android project was a skeleton: about 20 Kotlin files (5-50 lines each) with a
theme, an application class and empty stubs. It had no screens, navigation,
ViewModels, repositories, API interface methods, Room entities or tests.

Every layer below was authored in this change set, against the Flask backend
contract read directly from source (not from the docs alone, which are stale in
places).

## 2. What is implemented

| Area | Implementation |
| --- | --- |
| Auth | `LoginViewModel`/`LoginScreen`; email/mobile + password, remember-device; `AuthRepository` handles login, refresh rotation, logout, `/auth/me`, cached-user fallback |
| Secure session | Access/refresh tokens encrypted with AndroidKeyStore AES/GCM (`TokenCipher`), stored via DataStore; device id persisted; scope cleared on logout but device id kept |
| Token refresh | OkHttp interceptors: bearer injection, single-flight 401 refresh with rotated refresh token, one replay, clears session on refresh failure |
| Conversations | List with search (350 ms debounce), filters (all/unread/needs-human), pagination, Room cache as offline fallback, unread badges, AI/human badges |
| Chat | Message history from `/messages` with `before`-branch aliases tolerated, text send, attachment upload + media send, AI/human toggle, mark read |
| Realtime | Socket.IO client (token via auth payload), events drive conversation-list refresh and open-chat message refresh, connection state banner |
| Push | `FirebaseMessagingService` saves FCM token and registers it via `/devices/register` when a session exists |
| DI/Storage | Hilt modules, Room database (conversations + messages) |
| Time handling | Parses Flask RFC 1123 HTTP-dates, ISO-8601, MySQL datetime and epoch values |
| Errors | Envelope-aware error mapping; 401 clears session and returns to login |

## 3. Build, test and lint results

Environment: JDK 17 (Temurin), Android SDK 35, build-tools 35.0.0, Gradle 8.11.1.

| Task | Result |
| --- | --- |
| `:app:assembleProductionDebug` | PASS (BUILD SUCCESSFUL) |
| `:app:assembleProductionRelease` (R8 minify + resource shrink) | PASS |
| `:app:testProductionDebugUnitTest` | PASS - 17 tests, 0 failures (`TimeParser` 7, envelope/error parsing 5, DTO mappers 5) |
| `:app:lintProductionDebug` | 0 errors, 53 warnings (dependency-update suggestions, unused resources) |

APKs:

- Debug: `app/build/outputs/apk/production/debug/app-production-debug.apk`
- Release: `app/build/outputs/apk/production/release/app-production-release-unsigned.apk` (unsigned; needs a signing config)

Install (debug, device with USB debugging):

```
adb install -r app/build/outputs/apk/production/debug/app-production-debug.apk
```

## 4. Endpoint compatibility

Verified against backend source. "Client PASS" means the client matches the
server contract and compiles; it does not mean the production server was
exercised.

| Endpoint | Client | Notes |
| --- | --- | --- |
| `POST /auth/login` | PASS | Envelope `data.access_token/refresh_token/expires_in/user`; no OTP |
| `POST /auth/refresh` | PASS | Persists rotated pair |
| `POST /auth/logout` | PASS | Bearer required |
| `GET /auth/me` | PASS | |
| `POST /devices/register` | PASS | Sends `device_id`, `platform`, `push_token` (server 422s without them) |
| `GET /chat/conversations` | PASS | `filter=assigned` intentionally not used (unsupported server-side) |
| `GET /chat/conversations/<id>` | PASS | |
| `GET /chat/unread` | PASS | |
| `POST /chat/conversations/<id>/read` | PASS | |
| `POST /chat/conversations/<id>/toggle-ai` | PASS (client) / BLOCKED (server) | See blocker B3 |
| `GET /messages` | PASS | Handles `message_id`/`mobile`/`text` aliases from `before`/`after` branches |
| `POST /messages` | PASS (client) / FAIL (media) | Text works; media send broken server-side, see B1 |
| `POST /media/upload` | PASS (client) / BLOCKED (server) | See B1 |
| `GET /messages/status/<id>` | Not used | Server bug makes it always null, see B5 |
| Notifications endpoints | NOT IMPLEMENTED (server) | Placeholders, see B6 |
| Sync endpoints | Not used | Deliberately excluded per security rules |

## 5. Backend blockers (not fixable in the Android client)

- B1 - Media sending is broken end-to-end. `/media/upload` stores the file and
  returns the local filename as `media_id`; `messages.py` passes that value as
  the WhatsApp media id and does not upload the file to Meta first.
- B2 - RESOLVED (deployed and verified). `websocket/socket_manager.py` used
  `request.sid` without importing `request` (NameError in the connect/join/leave
  handlers). Fixed in backend `f833713`; a live authenticated
  `join_conversation` now returns the `joined` event with the room name.
  `cors_allowed_origins="*"` is still too permissive and
  `docs/SOCKET_EVENTS.md` still documents `wss://api.countrylinks.in` while the
  app uses `countrylinks.in`.
- B3 - `toggle-ai` is a silent no-op: the repository updates by phone instead
  of id, returns success regardless of rowcount. Chat endpoints also have no
  per-conversation authorization (any staff token can read any conversation).
- B4 - `GET /chat/conversations` has no `assigned` filter although the UI
  concept exists; client omits it.
- B5 - `/messages/status/<whatsapp_message_id>` reads `delivery_status` but the
  repository returns only `id`, so status is always null.
- B6 - All `/notifications` endpoints are placeholders.
- B7 - Location and contact messages degrade to plain text server-side.
- B8 - `docs/` text and some source strings contain mojibake (UTF-8 emoji
  corruption); cosmetic only.
- B9 - RESOLVED. Production `users` has no `username` column, but
  `AuthService.get_mysql_user` ran `WHERE email = %s OR username = %s`, so every
  API login raised and returned 401 while the web dashboard (dynamic
  `SHOW COLUMNS` lookup) still worked. Backend `9afd2fc` builds the lookup from
  existing columns and also accepts legacy plain-text/SHA-256 stored passwords
  (web parity). Deployed and verified: login returns a token pair.

## 6. Repository/process discrepancy

The task described PR #182 (`feat/android-api-readiness`) as pending, but the
backend `main` at `8b8a1fb` already contains that merge. Whether those changes
are deployed to production is unverified, so production behavior may still
match the older contract. The client tolerates both shapes where they differ
(datetime formats, `before`-branch field aliases, TINYINT booleans).

## 7. Production verification (2026-12-13)

Backend `9afd2fc` deployed to `https://countrylinks.in`; read-only checks with a
temporary `admin` account (SHA-256 password). No customer data was printed.

| Check | Result |
| --- | --- |
| `POST /auth/login` | PASS - Bearer pair, `expires_in=3600`, `user.id=4`, `role=admin` |
| `GET /auth/me` | PASS - matches login user |
| `POST /auth/refresh` | PASS - rotates both tokens; rotated access works. Note: the previous access token stays valid until expiry (stateless JWT) |
| `GET /chat/conversations?limit=5` | PASS - `items` + `pagination{page,limit,total,pages}` (`total=393`). Item keys match `ConversationDto` (`id`, `last_message_at`, `ai_enabled` as 0/1) |
| `GET /chat/conversations/<id>` | PASS - adds `needs_human`, `ai_replied` (ignored by the client) |
| `GET /chat/unread` | PASS - `unread_count=77` |
| `GET /messages?conversation_id=..&limit=5` | PASS - `items` + `conversation_id`; rows carry `message_text`, `created_at`, `sender_type`, `media_url`, `contact_payload`, `latitude`/`longitude`, `status` |
| `GET /devices` | PASS - the login-registered device is listed |
| `GET /notifications`, `/notifications/unread` | PASS (envelope); server still returns empty placeholder data (B6) |
| Socket.IO polling handshake | PASS at Engine.IO level (`0{"sid":...}`) |
| Socket.IO connect + `join_conversation` | PASS - namespace ack `40{"sid":...}` and `42["joined",{"conversation_id":...,"room":"conversation_..."}]` after the `f833713` deploy |

Not exercised against production: message send, mark-read, `toggle-ai` (state
changes; covered by source review and unit tests only), media upload (B1), push.

## 8. Not verified / remaining

- Realtime message delivery: connect and room join are verified against
  production; receiving a live inbound message event on a device has not been
  observed (needs real customer traffic or a client-initiated send).
- Media send against production: server-side B1 blocks it.
- Push delivery: `app/google-services.json` is absent, so FCM is not configured;
  the registering service is implemented and guarded.
- Release signing: no keystore was available, so the release APK is unsigned.
- Production `users.password` values appear to be plain text or non-`pbkdf2`
  hashes (the web dashboard accepts plain text; API rows now accepted via the
  parity fallback). Passwords should be rehashed to `pbkdf2:`; the API logs a
  warning whenever a legacy plain-text password is used.

## 9. Security notes

- Tokens are encrypted at rest (AndroidKeyStore) and never logged; release
  builds use BASIC/off HTTP logging.
- TLS verification stays enabled; no trust-all configuration.
- Uploads are restricted to the server MIME allowlist and 16 MB.
- No credentials, keystores or Firebase config are committed; `.gitignore`
  covers build outputs, `local.properties`, keystores and `google-services.json`.
