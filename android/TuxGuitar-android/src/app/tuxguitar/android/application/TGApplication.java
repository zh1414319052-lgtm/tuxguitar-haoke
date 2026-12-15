package app.tuxguitar.android.application;

import android.content.Context;
import android.content.res.Configuration;

import androidx.multidex.MultiDex;
import androidx.multidex.MultiDexApplication;

import app.tuxguitar.android.util.TGHaokeLocaleHelper;

public class TGApplication extends MultiDexApplication {

	public TGApplication() {
		super();
	}

	@Override
	protected void attachBaseContext(Context base) {
		super.attachBaseContext(TGHaokeLocaleHelper.wrapContext(base));

		MultiDex.install(this);
	}

	@Override
	public void onConfigurationChanged(Configuration newConfig) {
		super.onConfigurationChanged(newConfig);
		TGHaokeLocaleHelper.resolveDisplayLocale();
	}
}
