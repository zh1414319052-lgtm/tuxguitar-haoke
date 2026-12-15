package app.tuxguitar.util;

import java.util.List;
import java.util.Locale;

/**
 * Shared primary-language resolver for Windows, macOS, and Android.
 *
 * Strictly uses ONLY the first entry in the OS preferred UI language list:
 * - primary language subtag == "zh" (including zh-CN, zh-SG, zh-Hans, zh-Hant, zh-TW, zh-HK, zh-MO)
 *   -> Simplified Chinese (zh_CN)
 * - "en" or any non-zh / unknown / empty primary language
 *   -> English (Locale.ROOT for TGResourceBundle, Locale.ENGLISH for Android)
 *
 * Secondary preferred languages are never scanned to override the primary choice.
 */
public final class TGHaokeLocaleResolver {

	public static final String APP_NAME_ZH = "\u5854\u514b\u65af\u5409\u4ed6\u8c31\u7f16\u8f91\u5668";
	public static final String APP_NAME_EN = "TuxGuitar";
	public static final String HAOKE_WEBSITE_URL = "https://haoke.org";
	public static final String UPSTREAM_WEBSITE_URL = "https://www.tuxguitar.app/";

	private TGHaokeLocaleResolver() {
	}

	/**
	 * Extract normalized primary language subtag from a BCP-47 / POSIX locale tag.
	 */
	public static String extractLanguageSubtag(String rawTag) {
		if (rawTag == null) {
			return "";
		}
		String tag = rawTag.trim();
		if (tag.isEmpty()) {
			return "";
		}
		// Strip POSIX encoding/modifier suffix such as ".UTF-8" or "@euro"
		int dot = tag.indexOf('.');
		if (dot >= 0) {
			tag = tag.substring(0, dot);
		}
		int at = tag.indexOf('@');
		if (at >= 0) {
			tag = tag.substring(0, at);
		}
		tag = tag.replace('_', '-').trim().toLowerCase(Locale.ROOT);
		if (tag.isEmpty() || "c".equals(tag) || "posix".equals(tag)) {
			return "";
		}
		int dash = tag.indexOf('-');
		return dash > 0 ? tag.substring(0, dash) : tag;
	}

	/**
	 * Resolve whether a single primary language tag maps to Simplified Chinese.
	 */
	public static boolean isChinesePrimaryTag(String primaryTag) {
		return "zh".equals(extractLanguageSubtag(primaryTag));
	}

	/**
	 * Resolve target TGResourceBundle Locale from a single primary OS language tag.
	 * Returns Locale.SIMPLIFIED_CHINESE for any zh* primary tag, or Locale.ROOT (English) otherwise.
	 */
	public static Locale resolveBundleLocaleFromPrimaryTag(String primaryTag) {
		return isChinesePrimaryTag(primaryTag) ? Locale.SIMPLIFIED_CHINESE : Locale.ROOT;
	}

	/**
	 * Resolve target TGResourceBundle Locale strictly from the first non-empty entry
	 * of the OS preferred language list (never scanning subsequent fallback entries).
	 */
	public static Locale resolveBundleLocaleFromPreferredList(List<String> preferredTags) {
		if (preferredTags != null) {
			for (String tag : preferredTags) {
				if (tag != null && !tag.trim().isEmpty()) {
					return resolveBundleLocaleFromPrimaryTag(tag);
				}
			}
		}
		return Locale.ROOT;
	}

	/**
	 * Resolve target UI Locale (for Android/platform APIs that expect en instead of ROOT).
	 */
	public static Locale resolveDisplayLocaleFromPrimaryTag(String primaryTag) {
		return isChinesePrimaryTag(primaryTag) ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH;
	}

	public static boolean isChineseLocale(Locale locale) {
		return locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
	}

	public static String getDisplayAppName(Locale locale) {
		return isChineseLocale(locale) ? APP_NAME_ZH : APP_NAME_EN;
	}

	public static String getCurrentDisplayAppName() {
		return getDisplayAppName(TGMessagesManager.getInstance().getLocale());
	}
}
