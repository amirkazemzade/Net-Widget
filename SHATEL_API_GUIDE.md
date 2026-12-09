# ShatelMobile API Integration Guide (Direct Login)

This guide documents the ShatelMobile API endpoints, headers, token lifecycle, and response schemas used by this project, tailored for a separate client/app that implements its own **direct login** flow instead of pasting cURL commands.

> **Note:** This repository only implements token refresh and profile fetching (from user-supplied cURLs). The initial login endpoint(s) on `https://my.shatelmobile.ir/` / `https://app.shatelmobile.ir/` are not implemented in this codebase—inspect the Network tab on `my.shatelmobile.ir` during login to confirm the exact login route and payload, and map its outputs to the session fields below.

---

## 1. Base URLs & Common Headers

- **API Base URL:** `https://app.shatelmobile.ir`
- **Web Origin / Referer:** `https://my.shatelmobile.ir`

Include these headers on API requests:

```http
Accept: application/json, text/plain, */*
Origin: https://my.shatelmobile.ir
Referer: https://my.shatelmobile.ir/
```

---

## 2. Session State Required After Direct Login

After your direct login flow completes, persist the following values per account:

| Field | Example / Format | Purpose |
| :--- | :--- | :--- |
| `accessToken` | JWT (`eyJ...`) | Sent as `Authorization: Bearer <accessToken>` on profile requests. |
| `refreshToken` | JWT (`eyJ...`) | Sent to `/api/token/refresh/` to renew `accessToken`. |
| `sid` | `SID123_TS456_0` | Subscription ID path segment for `getSubscriptionProfileFiltered/<SID>/`. |
| `fiscalId` | `"09120000000"` *(optional)* | Included as `fiscal_id` in `/api/token/refresh/` if provided by login/account. |
| `channelType` | `"pwa"` | Included as `channel_type` in `/api/token/refresh/` (defaults to `"pwa"`). |

---

## 3. Refreshing the Access Token

When `accessToken` expires (or is about to expire), renew it without prompting the user to log in again.

### Request

```http
POST https://app.shatelmobile.ir/api/token/refresh/
Content-Type: application/json
Accept: application/json, text/plain, */*
Origin: https://my.shatelmobile.ir
Referer: https://my.shatelmobile.ir/
```

**JSON Body:**

```json
{
  "refresh": "<refreshToken>",
  "channel_type": "pwa",
  "fiscal_id": "09120000000"
}
```

- `fiscal_id` is optional—omit it if you don't have it.

### Response (`200 OK`)

```json
{
  "access": "<newAccessJwt>",
  "refresh": "<optionalRotatedRefreshJwt>"
}
```

- **Always** update `accessToken` with `json.access`.
- **Token rotation:** If `json.refresh` is present and non-empty, replace your stored `refreshToken` with `json.refresh`.

### Error Handling

| HTTP Status | Meaning | Action |
| :--- | :--- | :--- |
| `400`, `401`, `403` | Refresh token expired or revoked | Force re-login (`RELOGIN`). |
| `429`, `5xx` | Rate limit or server error | Retry with backoff (`TRANSIENT`). |
| Other non-`200` / non-JSON / missing `access` | Unexpected API change | Surface error (`API_CHANGED`). |

---

## 4. Fetching Remaining Traffic & Expiration

### Request

```http
POST https://app.shatelmobile.ir/getSubscriptionProfileFiltered/<SID>/
Authorization: Bearer <accessToken>
Accept: application/json, text/plain, */*
Origin: https://my.shatelmobile.ir
Referer: https://my.shatelmobile.ir/
```

**Body (`multipart/form-data`):**

Send form field `pack=true` (equivalent to `curl -F 'pack=true'`).

### Response (`200 OK`)

Relevant fields in the JSON response:

```json
{
  "error": false,
  "data": {
    "internet_packages": {
      "total_internet_value": 12345.6,
      "internet_value": 12345.6,
      "child": [
        {
          "expire": "..."
        }
      ]
    },
    "all_internet_packages": [
      {
        "expire": "..."
      }
    ]
  }
}
```

**Extraction logic (in order of precedence):**

1. Check `json.error === true` -> treat as error.
2. **Remaining traffic (MB):**
   ```js
   const pkgs = json.data?.internet_packages;
   const remainedMb = pkgs.total_internet_value ?? pkgs.internet_value;
   ```
   - Format as GB when `remainedMb >= 1024`: `(remainedMb / 1024).toFixed(2) + " GB"`, otherwise `Math.round(remainedMb) + " MB"`.
3. **Expiration date string:**
   ```js
   const expireDate =
     pkgs.child?.[0]?.expire ??
     json.data?.all_internet_packages?.[0]?.expire ??
     "";
   ```

### Error Handling

| HTTP Status | Meaning | Action |
| :--- | :--- | :--- |
| `401` | Access token expired | Call `/api/token/refresh/` and retry profile request **once**. |
| `403` | Session rejected | Force re-login (`RELOGIN`). |
| `429`, `5xx` | Rate limit or server error | Retry with backoff (`TRANSIENT`). |
| Other non-`200` / invalid schema | Unexpected API change | Surface error (`API_CHANGED`). |

---

## 5. Recommended Token Lifecycle Flow

1. **Proactive JWT expiry check (before calling profile):**
   - Decode the middle base64url segment of `accessToken` and read the numeric `exp` claim.
   - If `exp <= nowSeconds + 60` (60-second clock-skew buffer), refresh first.
   - Also check `refreshToken`'s `exp` claim: if expired, skip the refresh call and prompt the user to re-login directly.
2. **Reactive `401` fallback:**
   - Even if the local `exp` check passes, if `getSubscriptionProfileFiltered` returns `401`, call `/api/token/refresh/` once and retry the profile request with the new `accessToken`.
   - If it still fails with `401`/`403` after refreshing, clear tokens and redirect to your login page.
