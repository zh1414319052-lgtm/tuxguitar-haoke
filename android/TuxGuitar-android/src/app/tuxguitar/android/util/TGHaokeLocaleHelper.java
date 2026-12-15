package app.tuxguitar.android.util;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;

import java.util.Locale;

import app.tuxguitar.util.TGHaokeLocaleResolver;

/**
 * Resolves and applies the system primary UI language strictly from the first entry
 * of the OS preferred language list (Android N+ LocaleList index 0).
 *
 * - zh* (including zh-CN, zh-SG, zh-Hans, zh-Hant, zh-TW, zh-HK, zh-MO) -> Simplified Chinese
 * - en* or any other primary language -> English (never scanning secondary Chinese entries)
 */
public final class TGHaokeLocaleHelper {

	private TGHaokeLocaleHelper() {
	}

	public static String getSystemPrimaryLanguageTag() {
		try {
			Resources sysRes = Resources.getSystem();
			if (sysRes != null) {
				Configuration sysConfig = sysRes.getConfiguration();
				if (sysConfig != null) {
					LocaleList locales = sysConfig.getLocales();
					if (locales != null && !locales.isEmpty()) {
						Locale first = locales.get(0);
						if (first != null) {
							return first.toLanguageTag();
						}
					}
				}
			}
		} catch (Throwable ignored) {
			// Fall back to JVM default display locale below.
		}
		Locale def = Locale.getDefault(Locale.Category.DISPLAY);
		return def != null ? def.toLanguageTag() : "en";
	}

	public static Locale resolveDisplayLocale() {
		return TGHaokeLocaleResolver.resolveDisplayLocaleFromPrimaryTag(getSystemPrimaryLanguageTag());
	}

	public static Locale resolveBundleLocale() {
		return TGHaokeLocaleResolver.resolveBundleLocaleFromPrimaryTag(getSystemPrimaryLanguageTag());
	}

	public static Context wrapContext(Context base) {
		if (base == null) {
			return null;
		}
		Locale target = resolveDisplayLocale();
		Locale.setDefault(target);
		android.util.DisplayMetrics dm = base.getResources().getDisplayMetrics();
		Configuration config = new Configuration(base.getResources().getConfiguration());
		LocaleList singleList = new LocaleList(target);
		config.setLocales(singleList);
		config.setLocale(target);

		// Guard against abnormally low-DPI high-resolution handheld screens shrinking UI proportions (>430dp phone width).
		if (dm != null && dm.densityDpi > 0) {
			int shortSidePx = Math.min(dm.widthPixels, dm.heightPixels);
			float logicalShortDp = shortSidePx / (dm.densityDpi / 160.0f);
			boolean isLargeTablet = (dm.xdpi > 0 && dm.ydpi > 0)
					&& (Math.hypot(dm.widthPixels / dm.xdpi, dm.heightPixels / dm.ydpi) >= 6.8);
			if (!isLargeTablet && logicalShortDp > 430.0f && shortSidePx >= 720) {
				int calibratedDpi = Math.round(shortSidePx * 160.0f / 390.0f);
				if (calibratedDpi > dm.densityDpi) {
					config.densityDpi = calibratedDpi;
				}
			}
		}
		return base.createConfigurationContext(config);
	}
}
