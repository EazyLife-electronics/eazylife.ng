
const PROJECT_ID = "eazylife-ng";

const ALLOWED_ORIGINS = new Set([
  "https://eazylife.ng",
  "https://www.eazylife.ng",
  "https://raw.githack.com"
]);

const JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

let cachedKeys = null;
let keysFetchedAt = 0;

function corsHeaders(origin) {
  return {
    "Access-Control-Allow-Origin": ALLOWED_ORIGINS.has(origin) ? origin : "",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Authorization, Content-Type, X-Firebase-AppCheck",
    "Access-Control-Max-Age": "86400",
    "Vary": "Origin"
  };
}

function json(data, status, origin) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
      ...corsHeaders(origin)
    }
  });
}

function decodeBase64Url(value) {
  const base64 = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = base64 + "=".repeat((4 - base64.length % 4) % 4);

  return Uint8Array.from(
    atob(padded),
    c => c.charCodeAt(0)
  );
}

function decodeJsonPart(value) {
  return JSON.parse(
    new TextDecoder().decode(decodeBase64Url(value))
  );
}

async function getPublicKeys() {
  if (cachedKeys && Date.now() - keysFetchedAt < 3600000) {
    return cachedKeys;
  }

  const response = await fetch(JWKS_URL);

  if (!response.ok) {
    throw new Error("Could not retrieve Firebase verification keys.");
  }

  const data = await response.json();

  cachedKeys = data.keys || [];
  keysFetchedAt = Date.now();

  return cachedKeys;
}

// Cache successful admin approval briefly to avoid a Firestore read for every
// media request. Token signature and expiry are still checked on every request.
const ADMIN_APPROVAL_CACHE_TTL_MS = 60 * 1000;
const adminApprovalCache = new Map();
const adminApprovalLookups = new Map();

async function checkFirestoreAdminApproval(uid, idToken, appCheckToken) {
  const cached = adminApprovalCache.get(uid);
  if (cached && cached.expiresAt > Date.now()) return { ok: true };

  const pending = adminApprovalLookups.get(uid);
  if (pending) return pending;

  const lookup = (async () => {
    const firestoreUrl =
      `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}` +
      `/databases/(default)/documents/adminAccess/${encodeURIComponent(uid)}`;

    const response = await fetch(firestoreUrl, {
      method: "GET",
      headers: {
        "Authorization": `Bearer ${idToken}`,
        "X-Firebase-AppCheck": appCheckToken,
        "Content-Type": "application/json"
      },
      cache: "no-store"
    });

    if (!response.ok) {
      const errorBody = await response.json().catch(() => ({}));
      const firebaseMessage = String(errorBody.error?.message || "")
        .replace(/[\\r\\n\\t]+/g, " ")
        .slice(0, 180);
      console.warn("Admin approval lookup failed:", response.status, firebaseMessage);
      return {
        ok: false,
        reason: `firestore-lookup-http-${response.status}` +
          (firebaseMessage ? `: ${firebaseMessage}` : "")
      };
    }

    const document = await response.json();
    const fields = document.fields || {};
    const approved = fields.role?.stringValue === "admin" &&
      fields.status?.stringValue === "approved";

    if (!approved) return { ok: false, reason: "admin-record-not-approved" };

    adminApprovalCache.set(uid, { expiresAt: Date.now() + ADMIN_APPROVAL_CACHE_TTL_MS });
    return { ok: true };
  })();

  adminApprovalLookups.set(uid, lookup);
  try {
    return await lookup;
  } finally {
    if (adminApprovalLookups.get(uid) === lookup) adminApprovalLookups.delete(uid);
  }
}

async function verifyAdmin(request) {
  const deny = reason => ({ ok: false, reason });
  const authorization = request.headers.get("Authorization") || "";
  const match = authorization.match(/^Bearer (.+)$/i);

  if (!match) return deny("missing-bearer-token");

  const parts = match[1].split(".");
  if (parts.length !== 3) return deny("malformed-firebase-token");

  try {
    const header = decodeJsonPart(parts[0]);
    const claims = decodeJsonPart(parts[1]);

    // Validate Firebase token structure.
    if (header.alg !== "RS256" || !header.kid) {
      return deny("invalid-firebase-token-header");
    }

    const now = Math.floor(Date.now() / 1000);

    // Validate Firebase token claims.
    if (
      claims.aud !== PROJECT_ID ||
      claims.iss !== `https://securetoken.google.com/${PROJECT_ID}` ||
      !claims.sub ||
      claims.sub.length > 128 ||
      claims.uid && claims.uid !== claims.sub ||
      claims.email_verified !== true ||
      !claims.exp ||
      claims.exp <= now ||
      !claims.iat ||
      claims.iat > now + 60 ||
      (claims.auth_time && claims.auth_time > now + 60)
    ) {
      return deny("firebase-token-claims-rejected");
    }

    // Retrieve Google's public keys.
    const keys = await getPublicKeys();
    const jwk = keys.find(key => key.kid === header.kid);

    if (!jwk) return deny("firebase-signing-key-not-found");

    // Verify the Firebase token signature.
    const publicKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      {
        name: "RSASSA-PKCS1-v1_5",
        hash: "SHA-256"
      },
      false,
      ["verify"]
    );

    const signatureValid = await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5",
      publicKey,
      decodeBase64Url(parts[2]),
      new TextEncoder().encode(`${parts[0]}.${parts[1]}`)
    );

    if (!signatureValid) return deny("firebase-token-signature-invalid");

    // Check the user's UID-based admin approval in Firestore. Successful
    // approvals are cached briefly and simultaneous requests share one lookup.
    const appCheckToken = request.headers.get("X-Firebase-AppCheck") || "";
    if (!appCheckToken) return deny("missing-app-check-token");

    return await checkFirestoreAdminApproval(claims.sub, match[1], appCheckToken);

  } catch (error) {
    console.error("Firebase admin verification error:", error);
    return deny("verification-error");
  }
}

async function makeUploadAuth(env) {
  const token = crypto.randomUUID();
  const expire = Math.floor(Date.now() / 1000) + 600;

  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(env.IMAGEKIT_PRIVATE_KEY),
    {
      name: "HMAC",
      hash: "SHA-1"
    },
    false,
    ["sign"]
  );

  const signatureBytes = await crypto.subtle.sign(
    "HMAC",
    key,
    new TextEncoder().encode(token + expire)
  );

  const signature = Array.from(new Uint8Array(signatureBytes))
    .map(byte => byte.toString(16).padStart(2, "0"))
    .join("");

  return {
    token,
    expire,
    signature,
    publicKey: env.IMAGEKIT_PUBLIC_KEY
  };
}

function validMediaPath(path) {
  return (
    typeof path === "string" &&
    path.startsWith("/eazylife/") &&
    !path.includes("..") &&
    !path.includes("\\") &&
    path.length <= 200
  );
}

function imageKitHeaders(env) {
  return {
    "Authorization": `Basic ${btoa(env.IMAGEKIT_PRIVATE_KEY + ":")}`,
    "Content-Type": "application/json"
  };
}

async function listImages(request, env) {
  const url = new URL(request.url);

  const path =
    url.searchParams.get("path") || "/eazylife/projects";

  if (!validMediaPath(path)) {
    return {
      error: "Invalid media folder.",
      status: 400
    };
  }

  const limit = Math.min(
    Math.max(Number(url.searchParams.get("limit")) || 50, 1),
    100
  );

  const skip = Math.max(
    Number(url.searchParams.get("skip")) || 0,
    0
  );

  const apiUrl = new URL("https://api.imagekit.io/v1/files");

  apiUrl.searchParams.set("path", path);
  apiUrl.searchParams.set("type", "file");
  apiUrl.searchParams.set("limit", String(limit));
  apiUrl.searchParams.set("skip", String(skip));

  const response = await fetch(apiUrl, {
    headers: imageKitHeaders(env)
  });

  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    return {
      error: data.message || "ImageKit could not return the media list.",
      status: response.status
    };
  }

  return {
    images: data,
    status: 200
  };
}

async function manageMedia(request, env) {
  let body;

  try {
    body = await request.json();
  } catch {
    return {
      error: "Invalid JSON request.",
      status: 400
    };
  }

  const action = body.action;

  let endpoint;
  let method = "POST";

  /** @type {Record<string, any>} */
  let payload;

  if (action === "copy" || action === "move") {

    if (!validMediaPath(body.destinationPath)) {
      return {
        error: "Invalid destination folder.",
        status: 400
      };
    }

    if (
      typeof body.sourceFilePath !== "string" ||
      !body.sourceFilePath.startsWith("/eazylife/") ||
      body.sourceFilePath.includes("..") ||
      body.sourceFilePath.length > 300
    ) {
      return {
        error: "Invalid source file path.",
        status: 400
      };
    }

    endpoint = action === "copy"
      ? "/v1/files/copy"
      : "/v1/files/move";

    payload = {
      sourceFilePath: body.sourceFilePath,
      destinationPath: body.destinationPath,
      ...(action === "copy"
        ? { includeFileVersions: false }
        : {})
    };

  } else if (action === "rename") {

    if (
      typeof body.filePath !== "string" ||
      !body.filePath.startsWith("/eazylife/") ||
      body.filePath.includes("..") ||
      body.filePath.length > 300
    ) {
      return {
        error: "Invalid file path.",
        status: 400
      };
    }

    if (
      typeof body.newFileName !== "string" ||
      body.newFileName.length > 150 ||
      !/^[\p{L}\p{M}\p{N}._-]+$/u.test(body.newFileName)
    ) {
      return {
        error: "Invalid filename. Use letters, numbers, dots, underscores or hyphens.",
        status: 400
      };
    }

    endpoint = "/v1/files/rename";
    method = "PUT";

    payload = {
      filePath: body.filePath,
      newFileName: body.newFileName,
      purgeCache: true
    };

  } else if (action === "delete") {

    if (
      typeof body.fileId !== "string" ||
      !/^[a-zA-Z0-9_-]+$/.test(body.fileId)
    ) {
      return {
        error: "Invalid file ID.",
        status: 400
      };
    }

    endpoint = `/v1/files/${encodeURIComponent(body.fileId)}`;
    method = "DELETE";

  } else {
    return {
      error: "Unsupported media action.",
      status: 400
    };
  }

  const response = await fetch(
    `https://api.imagekit.io${endpoint}`,
    {
      method,
      headers: imageKitHeaders(env),
      ...(method === "DELETE"
        ? {}
        : { body: JSON.stringify(payload) })
    }
  );

  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    return {
      error:
        data.message ||
        data.help ||
        `ImageKit operation failed (${response.status}).`,
      status: response.status
    };
  }

  return {
    success: true,
    action,
    result: data,
    status: 200
  };
}

export default {
  async fetch(request, env) {
    const origin = request.headers.get("Origin") || "";

    if (origin && !ALLOWED_ORIGINS.has(origin)) {
      return new Response("Origin not allowed", {
        status: 403
      });
    }

    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: corsHeaders(origin)
      });
    }

    const url = new URL(request.url);

    if (
      request.method === "GET" &&
      url.pathname === "/health"
    ) {
      return json(
        {
          status: "ok",
          service: "EazyLife Media"
        },
        200,
        origin
      );
    }

    if (!["GET", "POST"].includes(request.method)) {
      return json(
        { error: "Method not allowed." },
        405,
        origin
      );
    }

    if (!["/auth", "/files", "/manage"].includes(url.pathname)) {
      return json(
        { error: "Not found." },
        404,
        origin
      );
    }

    if (
      !env.IMAGEKIT_PRIVATE_KEY ||
      !env.IMAGEKIT_PUBLIC_KEY ||
      !env.IMAGEKIT_URL_ENDPOINT
    ) {
      return json(
        { error: "Media service is not configured." },
        500,
        origin
      );
    }

    const adminCheck = await verifyAdmin(request);
    if (!adminCheck.ok) {
      return json(
        {
          error: "Unauthorized admin access.",
          diagnostic: adminCheck.reason
        },
        401,
        origin
      );
    }

    try {

      if (
        request.method === "GET" &&
        url.pathname === "/auth"
      ) {
        return json(
          await makeUploadAuth(env),
          200,
          origin
        );
      }

      if (
        request.method === "GET" &&
        url.pathname === "/files"
      ) {
        const result = await listImages(request, env);
        const status = result.status;

        delete result.status;

        return json(result, status, origin);
      }

      if (
        request.method === "POST" &&
        url.pathname === "/manage"
      ) {
        const result = await manageMedia(request, env);
        const status = result.status;

        delete result.status;

        return json(result, status, origin);
      }

      return json(
        { error: "Method not allowed." },
        405,
        origin
      );

    } catch (error) {
      console.error("EazyLife Media error:", error);

      return json(
        { error: "The media service encountered an error." },
        500,
        origin
      );
    }
  }
};
