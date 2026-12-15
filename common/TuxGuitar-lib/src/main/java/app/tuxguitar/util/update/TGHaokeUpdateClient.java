package app.tuxguitar.util.update;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/**
 * Signed client update verifier and fetcher for Haoke Tools (https://haoke.org).
 * Implements exact-byte Ed25519 verification, pinned public key trust, expiry & anti-rollback
 * checks, identity verification, and strict release page URL validation.
 * Never downloads or executes binaries directly; users open the signed release page in their browser.
 */
public final class TGHaokeUpdateClient {

	public static final String SOFTWARE_ID = "b2a9469761dae069";
	public static final String CHANNEL_STABLE = "stable";
	public static final String API_BASE_URL = "https://www.haoke.org";

	public static final String PLATFORM_ANDROID = "Android";
	public static final String PLATFORM_WINDOWS = "Windows";
	public static final String PLATFORM_MACOS = "macOS";

	public static final String APP_ID_ANDROID = "app.tuxguitar.android.application";
	public static final String APP_ID_WINDOWS = "app.tuxguitar.windows";
	public static final String APP_ID_MACOS = "app.tuxguitar";

	public static final String PINNED_KEY_ID = "haoke-updates-000ef7a45a5a58d5";
	public static final String PINNED_PUBLIC_KEY_B64 = "+8cSV1C+t+6GipgPi3a2zjZ4T3W/Z+tZDKzzO4tQXOY=";

	public static final String ANDROID_CERT_SHA256 = "343feffb518dd1a1ff4dbb6662f73cbf11dfd86335b8ac421df5223194744024";
	public static final String WINDOWS_CERT_SHA256 = "7b901b9abb66eb94a376de231ba1df28d421cbec23e7f129923de66826591620";

	public static final String CURRENT_RELEASE_VERSION = "2.1.1-haoke.1";
	public static final int CURRENT_RELEASE_CODE = 26121503;

	private static final int CONNECT_TIMEOUT_MS = 8000;
	private static final int READ_TIMEOUT_MS = 10000;
	private static final int MAX_RESPONSE_BYTES = 256 * 1024;

	public enum Status {
		UPDATE_AVAILABLE,
		UP_TO_DATE,
		UNAVAILABLE
	}

	public static final class UpdateResult {
		public final Status status;
		public final long revision;
		public final String releaseId;
		public final int versionCode;
		public final String versionName;
		public final String notesZh;
		public final String notesEn;
		public final String pageUrl;
		public final String detail;

		public UpdateResult(Status status, long revision, String releaseId, int versionCode,
				String versionName, String notesZh, String notesEn, String pageUrl, String detail) {
			this.status = status;
			this.revision = revision;
			this.releaseId = releaseId;
			this.versionCode = versionCode;
			this.versionName = versionName;
			this.notesZh = notesZh;
			this.notesEn = notesEn;
			this.pageUrl = pageUrl;
			this.detail = detail;
		}

		public String resolveLocalizedNotes(boolean preferChinese) {
			if (preferChinese) {
				if (notesZh != null && !notesZh.trim().isEmpty()) {
					return notesZh.trim();
				}
				return notesEn != null ? notesEn.trim() : "";
			}
			if (notesEn != null && !notesEn.trim().isEmpty()) {
				return notesEn.trim();
			}
			return notesZh != null ? notesZh.trim() : "";
		}
	}

	private TGHaokeUpdateClient() {
	}

	public static UpdateResult checkForUpdate(
			String platform,
			String applicationId,
			int currentVersionCode,
			String currentVersionName,
			long lastAcceptedRevision,
			int currentAndroidSdkInt) {
		String v2Url = API_BASE_URL + "/api/client-updates/v2/" + platform + "/" + applicationId + "/" + CHANNEL_STABLE;
		FetchResponse resp = httpGet(v2Url);
		if (resp.httpCode == 404 && PLATFORM_ANDROID.equals(platform)) {
			String v1Url = API_BASE_URL + "/api/client-updates/v1/" + applicationId + "/" + CHANNEL_STABLE;
			resp = httpGet(v1Url);
		}
		if (resp.httpCode != 200 || resp.body == null) {
			return new UpdateResult(Status.UNAVAILABLE, lastAcceptedRevision, null, 0, null, null, null, null,
					"HTTP " + resp.httpCode);
		}
		return verifyAndEvaluateEnvelope(
				resp.body,
				SOFTWARE_ID,
				platform,
				applicationId,
				CHANNEL_STABLE,
				currentVersionCode,
				currentVersionName,
				lastAcceptedRevision,
				currentAndroidSdkInt,
				System.currentTimeMillis());
	}

	/**
	 * Verifies an Ed25519 signed update envelope and evaluates whether a newer compatible update exists.
	 * Public so automated verification tests can exercise real envelopes directly.
	 */
	@SuppressWarnings("unchecked")
	public static UpdateResult verifyAndEvaluateEnvelope(
			String envelopeJson,
			String expectedSoftwareId,
			String expectedPlatform,
			String expectedApplicationId,
			String expectedChannel,
			int currentVersionCode,
			String currentVersionName,
			long lastAcceptedRevision,
			int currentAndroidSdkInt,
			long nowEpochMs) {
		try {
			Object parsedEnv = new MiniJsonParser(envelopeJson).parse();
			if (!(parsedEnv instanceof Map)) {
				return unavailable(lastAcceptedRevision, "invalid_envelope");
			}
			Map<String, Object> env = (Map<String, Object>) parsedEnv;
			String alg = asString(env.get("algorithm"));
			String keyId = asString(env.get("keyId"));
			String payloadB64 = asString(env.get("payload"));
			String signatureB64 = asString(env.get("signature"));

			if (!"Ed25519".equals(alg) || !PINNED_KEY_ID.equals(keyId)
					|| payloadB64 == null || signatureB64 == null) {
				return unavailable(lastAcceptedRevision, "untrusted_key_or_alg");
			}

			byte[] pubKey = decodeBase64(PINNED_PUBLIC_KEY_B64);
			byte[] payloadBytes = decodeBase64(payloadB64);
			byte[] sigBytes = decodeBase64(signatureB64);
			if (pubKey == null || payloadBytes == null || sigBytes == null) {
				return unavailable(lastAcceptedRevision, "invalid_base64");
			}
			if (!TGEd25519Verifier.verify(pubKey, payloadBytes, sigBytes)) {
				return unavailable(lastAcceptedRevision, "signature_invalid");
			}

			String payloadJson = new String(payloadBytes, StandardCharsets.UTF_8);
			Object parsedPayload = new MiniJsonParser(payloadJson).parse();
			if (!(parsedPayload instanceof Map)) {
				return unavailable(lastAcceptedRevision, "invalid_payload_json");
			}
			Map<String, Object> pl = (Map<String, Object>) parsedPayload;

			String softwareId = asString(pl.get("softwareId"));
			String appId = asString(pl.get("applicationId"));
			String channel = asString(pl.get("channel"));
			String platform = asString(pl.get("platform"));
			if (!expectedSoftwareId.equals(softwareId)
					|| !expectedApplicationId.equals(appId)
					|| !expectedChannel.equals(channel)) {
				return unavailable(lastAcceptedRevision, "identity_mismatch");
			}
			if (platform != null && !expectedPlatform.equals(platform)) {
				return unavailable(lastAcceptedRevision, "platform_mismatch");
			}

			// Verify signing certificate identity when present
			if (pl.get("identity") instanceof Map) {
				Map<String, Object> ident = (Map<String, Object>) pl.get("identity");
				String certSha = asString(ident.get("certificateSha256"));
				if (certSha != null && !certSha.isEmpty()) {
					if (PLATFORM_ANDROID.equals(expectedPlatform)
							&& expectedSoftwareId.equals(SOFTWARE_ID)
							&& !ANDROID_CERT_SHA256.equalsIgnoreCase(certSha)) {
						return unavailable(lastAcceptedRevision, "android_cert_mismatch");
					}
					if (PLATFORM_WINDOWS.equals(expectedPlatform)
							&& expectedSoftwareId.equals(SOFTWARE_ID)
							&& !WINDOWS_CERT_SHA256.equalsIgnoreCase(certSha)) {
						return unavailable(lastAcceptedRevision, "windows_cert_mismatch");
					}
				}
			}

			// Expiry check
			String expiresAt = asString(pl.get("expiresAt"));
			if (expiresAt != null && !expiresAt.isEmpty()) {
				long expMs = parseIso8601Utc(expiresAt);
				if (expMs <= 0L || nowEpochMs > expMs) {
					return unavailable(lastAcceptedRevision, "envelope_expired");
				}
			}

			// Anti-rollback revision check
			long revision = asLong(pl.get("revision"), -1L);
			if (revision < 0L || revision < lastAcceptedRevision) {
				return unavailable(lastAcceptedRevision, "rollback_rejected");
			}

			String status = asString(pl.get("status"));
			if ("none".equals(status) || "withdrawn".equals(status)) {
				return new UpdateResult(Status.UP_TO_DATE, revision, null, 0, null, null, null, null, status);
			}
			if (!"published".equals(status) || !(pl.get("release") instanceof Map)) {
				return unavailable(revision, "unexpected_status");
			}

			Map<String, Object> rel = (Map<String, Object>) pl.get("release");
			String relSoftId = asString(rel.get("softwareId"));
			if (relSoftId != null && !expectedSoftwareId.equals(relSoftId)) {
				return unavailable(revision, "release_software_mismatch");
			}

			String releaseId = asString(rel.get("releaseId"));
			int remoteCode = (int) asLong(rel.get("versionCode"), 0L);
			String remoteName = asString(rel.get("versionName"));
			String pageUrl = asString(rel.get("pageUrl"));
			if (pageUrl == null) {
				pageUrl = asString(rel.get("releasePageUrl"));
			}
			if (!isAllowedHaokeHttpsUrl(pageUrl)) {
				return unavailable(revision, "disallowed_page_url");
			}

			// OS compatibility check
			if (rel.get("artifact") instanceof Map) {
				Map<String, Object> art = (Map<String, Object>) rel.get("artifact");
				String minOs = asString(art.get("minOS"));
				if (minOs != null && PLATFORM_ANDROID.equals(expectedPlatform) && currentAndroidSdkInt > 0) {
					try {
						int reqSdk = Integer.parseInt(minOs.trim());
						if (currentAndroidSdkInt < reqSdk) {
							return new UpdateResult(Status.UP_TO_DATE, revision, releaseId, remoteCode,
									remoteName, null, null, pageUrl, "min_sdk_not_met");
						}
					} catch (NumberFormatException ignored) {
					}
				}
			}

			boolean isNewer = (remoteCode > 0 && currentVersionCode > 0 && remoteCode > currentVersionCode)
					|| (remoteName != null && currentVersionName != null
							&& compareVersionNames(remoteName, currentVersionName) > 0);
			if (!isNewer) {
				return new UpdateResult(Status.UP_TO_DATE, revision, releaseId, remoteCode,
						remoteName, null, null, pageUrl, "already_latest");
			}

			String notesZh = null;
			String notesEn = null;
			if (rel.get("notes") instanceof Map) {
				Map<String, Object> notes = (Map<String, Object>) rel.get("notes");
				notesZh = asString(notes.get("zh"));
				notesEn = asString(notes.get("en"));
			} else if (rel.get("notes") instanceof String) {
				notesZh = (String) rel.get("notes");
				notesEn = notesZh;
			}

			return new UpdateResult(Status.UPDATE_AVAILABLE, revision, releaseId, remoteCode,
					remoteName, notesZh, notesEn, pageUrl, "update_available");
		} catch (Throwable t) {
			return unavailable(lastAcceptedRevision, "exception:" + t.getClass().getSimpleName());
		}
	}

	private static UpdateResult unavailable(long revision, String detail) {
		return new UpdateResult(Status.UNAVAILABLE, revision, null, 0, null, null, null, null, detail);
	}

	public static boolean isAllowedHaokeHttpsUrl(String urlStr) {
		if (urlStr == null || urlStr.trim().isEmpty()) {
			return false;
		}
		try {
			URI uri = new URI(urlStr.trim());
			if (!"https".equalsIgnoreCase(uri.getScheme())) {
				return false;
			}
			String host = uri.getHost();
			if (host == null) {
				return false;
			}
			String lower = host.toLowerCase(Locale.ROOT);
			return "haoke.org".equals(lower) || "www.haoke.org".equals(lower);
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static int compareVersionNames(String a, String b) {
		if (a == null && b == null) return 0;
		if (a == null) return -1;
		if (b == null) return 1;
		String[] pa = a.split("[^0-9]+");
		String[] pb = b.split("[^0-9]+");
		int n = Math.max(pa.length, pb.length);
		for (int i = 0; i < n; i++) {
			int va = (i < pa.length && !pa[i].isEmpty()) ? parseIntSafe(pa[i]) : 0;
			int vb = (i < pb.length && !pb[i].isEmpty()) ? parseIntSafe(pb[i]) : 0;
			if (va != vb) {
				return Integer.compare(va, vb);
			}
		}
		return 0;
	}

	private static int parseIntSafe(String s) {
		try {
			return Integer.parseInt(s);
		} catch (Throwable ignored) {
			return 0;
		}
	}

	private static long parseIso8601Utc(String s) {
		String[] patterns = new String[] {
				"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
				"yyyy-MM-dd'T'HH:mm:ss'Z'"
		};
		for (String pat : patterns) {
			try {
				SimpleDateFormat fmt = new SimpleDateFormat(pat, Locale.US);
				fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
				return fmt.parse(s.trim()).getTime();
			} catch (Throwable ignored) {
			}
		}
		return -1L;
	}

	private static final class FetchResponse {
		final int httpCode;
		final String body;
		FetchResponse(int httpCode, String body) {
			this.httpCode = httpCode;
			this.body = body;
		}
	}

	private static FetchResponse httpGet(String urlStr) {
		HttpURLConnection conn = null;
		try {
			URL url = new URL(urlStr);
			conn = (HttpURLConnection) url.openConnection();
			conn.setRequestMethod("GET");
			conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
			conn.setReadTimeout(READ_TIMEOUT_MS);
			conn.setInstanceFollowRedirects(true);
			conn.setRequestProperty("Accept", "application/json");
			conn.setRequestProperty("User-Agent", "TuxGuitar-Haoke/" + CURRENT_RELEASE_VERSION);

			int code = conn.getResponseCode();
			if (code != 200) {
				return new FetchResponse(code, null);
			}
			InputStream in = conn.getInputStream();
			try {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				int total = 0;
				int read;
				while ((read = in.read(buf)) != -1) {
					total += read;
					if (total > MAX_RESPONSE_BYTES) {
						return new FetchResponse(413, null);
					}
					out.write(buf, 0, read);
				}
				return new FetchResponse(code, new String(out.toByteArray(), StandardCharsets.UTF_8));
			} finally {
				in.close();
			}
		} catch (Throwable ignored) {
			return new FetchResponse(-1, null);
		} finally {
			if (conn != null) {
				conn.disconnect();
			}
		}
	}

	private static String asString(Object o) {
		return (o instanceof String) ? (String) o : null;
	}

	private static long asLong(Object o, long def) {
		if (o instanceof Number) {
			return ((Number) o).longValue();
		}
		return def;
	}

	// Self-contained RFC 4648 Base64 decoder (works identically on Android API 24+ and Desktop JVM)
	private static byte[] decodeBase64(String input) {
		if (input == null) {
			return null;
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		int val = 0;
		int valb = -8;
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			if (c == ' ' || c == '\r' || c == '\n' || c == '\t') {
				continue;
			}
			if (c == '=') {
				break;
			}
			int d;
			if (c >= 'A' && c <= 'Z') d = c - 'A';
			else if (c >= 'a' && c <= 'z') d = c - 'a' + 26;
			else if (c >= '0' && c <= '9') d = c - '0' + 52;
			else if (c == '+' || c == '-') d = 62;
			else if (c == '/' || c == '_') d = 63;
			else return null;

			val = (val << 6) | d;
			valb += 6;
			if (valb >= 0) {
				out.write((val >>> valb) & 0xFF);
				valb -= 8;
			}
		}
		return out.toByteArray();
	}

	// Minimal strict JSON parser (zero dependencies)
	private static final class MiniJsonParser {
		private final String src;
		private int pos;

		MiniJsonParser(String src) {
			this.src = src != null ? src : "";
			this.pos = 0;
		}

		Object parse() {
			skipWs();
			Object v = readValue();
			skipWs();
			return v;
		}

		private Object readValue() {
			skipWs();
			if (pos >= src.length()) throw new IllegalArgumentException("EOF");
			char c = src.charAt(pos);
			if (c == '{') return readObject();
			if (c == '[') return readArray();
			if (c == '"') return readString();
			if (c == 't' && src.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
			if (c == 'f' && src.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
			if (c == 'n' && src.startsWith("null", pos)) { pos += 4; return null; }
			if (c == '-' || (c >= '0' && c <= '9')) return readNumber();
			throw new IllegalArgumentException("Unexpected char: " + c);
		}

		private Map<String, Object> readObject() {
			pos++; // '{'
			Map<String, Object> map = new LinkedHashMap<String, Object>();
			skipWs();
			if (pos < src.length() && src.charAt(pos) == '}') {
				pos++;
				return map;
			}
			while (pos < src.length()) {
				skipWs();
				String key = readString();
				skipWs();
				if (pos >= src.length() || src.charAt(pos) != ':') throw new IllegalArgumentException("Expected :");
				pos++;
				Object val = readValue();
				map.put(key, val);
				skipWs();
				if (pos < src.length() && src.charAt(pos) == ',') {
					pos++;
					continue;
				}
				if (pos < src.length() && src.charAt(pos) == '}') {
					pos++;
					return map;
				}
				throw new IllegalArgumentException("Expected , or }");
			}
			throw new IllegalArgumentException("Unterminated object");
		}

		private List<Object> readArray() {
			pos++; // '['
			List<Object> list = new ArrayList<Object>();
			skipWs();
			if (pos < src.length() && src.charAt(pos) == ']') {
				pos++;
				return list;
			}
			while (pos < src.length()) {
				list.add(readValue());
				skipWs();
				if (pos < src.length() && src.charAt(pos) == ',') {
					pos++;
					continue;
				}
				if (pos < src.length() && src.charAt(pos) == ']') {
					pos++;
					return list;
				}
				throw new IllegalArgumentException("Expected , or ]");
			}
			throw new IllegalArgumentException("Unterminated array");
		}

		private String readString() {
			if (src.charAt(pos) != '"') throw new IllegalArgumentException("Expected string");
			pos++;
			StringBuilder sb = new StringBuilder();
			while (pos < src.length()) {
				char c = src.charAt(pos++);
				if (c == '"') return sb.toString();
				if (c == '\\') {
					if (pos >= src.length()) throw new IllegalArgumentException("Bad escape");
					char e = src.charAt(pos++);
					switch (e) {
						case '"': sb.append('"'); break;
						case '\\': sb.append('\\'); break;
						case '/': sb.append('/'); break;
						case 'b': sb.append('\b'); break;
						case 'f': sb.append('\f'); break;
						case 'n': sb.append('\n'); break;
						case 'r': sb.append('\r'); break;
						case 't': sb.append('\t'); break;
						case 'u':
							String hex = src.substring(pos, pos + 4);
							sb.append((char) Integer.parseInt(hex, 16));
							pos += 4;
							break;
						default: sb.append(e); break;
					}
				} else {
					sb.append(c);
				}
			}
			throw new IllegalArgumentException("Unterminated string");
		}

		private Number readNumber() {
			int start = pos;
			if (src.charAt(pos) == '-') pos++;
			while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
			boolean isDouble = false;
			if (pos < src.length() && src.charAt(pos) == '.') {
				isDouble = true;
				pos++;
				while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
			}
			if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
				isDouble = true;
				pos++;
				if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) pos++;
				while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
			}
			String num = src.substring(start, pos);
			return isDouble ? (Number) Double.valueOf(num) : (Number) Long.valueOf(num);
		}

		private void skipWs() {
			while (pos < src.length()) {
				char c = src.charAt(pos);
				if (c == ' ' || c == '\t' || c == '\r' || c == '\n') pos++;
				else break;
			}
		}
	}
}
