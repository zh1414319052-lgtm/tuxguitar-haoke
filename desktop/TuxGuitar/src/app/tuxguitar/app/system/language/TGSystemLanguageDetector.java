package app.tuxguitar.app.system.language;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import app.tuxguitar.util.TGHaokeLocaleResolver;

/**
 * Probes the real OS primary UI language (first item in the system preferred language list)
 * on Windows, macOS, and Linux, without relying on JVM-overridden or fallback-scanned locales.
 */
public final class TGSystemLanguageDetector {

	private static final long PROBE_TIMEOUT_MS = 1500L;

	private TGSystemLanguageDetector() {
	}

	public static String detectPrimaryLanguageTag() {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String detected = null;
		if (os.contains("win")) {
			detected = detectWindowsPrimaryTag();
		} else if (os.contains("mac") || os.contains("darwin")) {
			detected = detectMacPrimaryTag();
		} else {
			detected = detectPosixPrimaryTag();
		}
		if (detected != null && !detected.trim().isEmpty()) {
			return detected.trim();
		}
		Locale fallback = Locale.getDefault(Locale.Category.DISPLAY);
		if (fallback != null) {
			return fallback.toLanguageTag();
		}
		return "en";
	}

	public static Locale detectTargetBundleLocale() {
		return TGHaokeLocaleResolver.resolveBundleLocaleFromPrimaryTag(detectPrimaryLanguageTag());
	}

	private static String detectWindowsPrimaryTag() {
		// 1. User preferred UI languages (pending then active), then machine cached UI languages
		String[][] regTargets = new String[][] {
			{ "HKCU\\Control Panel\\Desktop", "PreferredUILanguagesPending" },
			{ "HKCU\\Control Panel\\Desktop", "PreferredUILanguages" },
			{ "HKCU\\Control Panel\\Desktop\\MuiCached", "MachinePreferredUILanguages" },
		};
		for (String[] target : regTargets) {
			String first = queryWindowsRegistryFirstMultiSz(target[0], target[1]);
			if (first != null && !first.isEmpty()) {
				return first;
			}
		}
		// 2. Fallback to user.language / user.country properties read by JVM at launch
		return getJvmDisplayTag();
	}

	private static String queryWindowsRegistryFirstMultiSz(String keyPath, String valueName) {
		List<String> lines = runCommand(new String[] { "reg", "query", keyPath, "/v", valueName });
		for (String line : lines) {
			String trimmed = line.trim();
			if (trimmed.isEmpty()) {
				continue;
			}
			int idx = trimmed.indexOf("REG_MULTI_SZ");
			if (idx < 0) {
				idx = trimmed.indexOf("REG_SZ");
				if (idx >= 0) {
					String val = trimmed.substring(idx + "REG_SZ".length()).trim();
					return extractFirstWindowsTag(val);
				}
				continue;
			}
			String val = trimmed.substring(idx + "REG_MULTI_SZ".length()).trim();
			String first = extractFirstWindowsTag(val);
			if (first != null && !first.isEmpty()) {
				return first;
			}
		}
		return null;
	}

	static String extractFirstWindowsTag(String rawRegValue) {
		if (rawRegValue == null) {
			return null;
		}
		String s = rawRegValue.trim();
		if (s.isEmpty()) {
			return null;
		}
		// reg.exe formats REG_MULTI_SZ entries separated by literal "\0"
		int sep = s.indexOf("\\0");
		if (sep >= 0) {
			s = s.substring(0, sep).trim();
		}
		int ws = s.indexOf(' ');
		if (ws >= 0) {
			s = s.substring(0, ws).trim();
		}
		return s.isEmpty() ? null : s;
	}

	private static String detectMacPrimaryTag() {
		List<String> lines = runCommand(new String[] { "defaults", "read", "-g", "AppleLanguages" });
		for (String line : lines) {
			String trimmed = line.trim();
			if (trimmed.isEmpty() || "(".equals(trimmed) || ")".equals(trimmed)) {
				continue;
			}
			if (trimmed.endsWith(",")) {
				trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
			}
			if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
				trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
			}
			if (!trimmed.isEmpty()) {
				return trimmed;
			}
		}
		return getJvmDisplayTag();
	}

	private static String detectPosixPrimaryTag() {
		String[] envKeys = new String[] { "LC_ALL", "LC_MESSAGES", "LANG" };
		for (String key : envKeys) {
			String val = System.getenv(key);
			if (val != null && !val.trim().isEmpty()) {
				String sub = TGHaokeLocaleResolver.extractLanguageSubtag(val);
				if (!sub.isEmpty()) {
					return val.trim();
				}
			}
		}
		return getJvmDisplayTag();
	}

	private static String getJvmDisplayTag() {
		Locale def = Locale.getDefault(Locale.Category.DISPLAY);
		return def != null ? def.toLanguageTag() : "en";
	}

	private static List<String> runCommand(String[] cmd) {
		List<String> output = new ArrayList<String>();
		Process process = null;
		try {
			ProcessBuilder pb = new ProcessBuilder(cmd);
			pb.redirectErrorStream(false);
			process = pb.start();
			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					output.add(line);
					if (output.size() >= 16) {
						break;
					}
				}
			}
			if (!process.waitFor(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
				process.destroyForcibly();
			}
		} catch (Throwable ignored) {
			if (process != null) {
				process.destroyForcibly();
			}
		}
		return output;
	}
}
