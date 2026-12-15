package app.tuxguitar.android.fragment.impl;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.impl.storage.TGStorageLoadSettingsAction;
import app.tuxguitar.android.action.impl.transport.TGTransportLoadSettingsAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.properties.TGSharedPreferencesUtil;
import app.tuxguitar.android.storage.TGStorageProperties;
import app.tuxguitar.android.transport.TGTransportProperties;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.player.base.MidiOutputPort;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.TGHaokeLocaleResolver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import androidx.preference.CheckBoxPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

public class TGPreferencesFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {

	public static final String MODULE = "tuxguitar";
	public static final String RESOURCE = "settings";

	private static final String PREF_ABOUT_APP_INFO = "about.app.info";
	private static final String PREF_ABOUT_CHECK_UPDATES = "about.check.updates";
	private static final String PREF_ABOUT_HAOKE_TOOLS = "about.haoke.tools";
	private static final String PREF_ABOUT_UPSTREAM = "about.upstream.project";

	private Map<String, String> updateActionsMap;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
	}

	@Override
	public void onResume() {
		super.onResume();
		final Runnable applyHeader = new Runnable() {
			@Override
			public void run() {
				if (getActivity() instanceof TGActivity) {
					TGActivity act = (TGActivity) getActivity();
					androidx.appcompat.app.ActionBar ab = act.getSupportActionBar();
					if (ab != null) {
						ab.setTitle(R.string.action_menu_settings);
						ab.setSubtitle(null);
					}
					int spruce = androidx.core.content.ContextCompat.getColor(act, R.color.luthier_spruce_canvas);
					act.updateSystemBarsForSurface(spruce, true);
				}
			}
		};
		applyHeader.run();
		if (getView() != null) {
			getView().post(applyHeader);
		}
	}

	@Override
	public void onDestroy() {
		this.getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);

		super.onDestroy();
	}

	@Override
	public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
		this.getPreferenceManager().setSharedPreferencesName(TGSharedPreferencesUtil.getSharedPreferencesName(this.getActivity(), MODULE, RESOURCE));
		this.addPreferencesFromResource(R.xml.preferences_main);
		this.getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
		this.createUpdateActionsMap();
		this.createSafPreferences();
		this.createOutputPortPreferences();
		this.createAboutPreferences();
	}

	@Override
	public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
		if( this.updateActionsMap != null && this.updateActionsMap.containsKey(key) ) {
			TGActionProcessor tgActionProcessor = new TGActionProcessor(this.findContext(), this.updateActionsMap.get(key));
			tgActionProcessor.process();
		}
	}

	public void createUpdateActionsMap() {
		this.updateActionsMap = new HashMap<String, String>();
		this.updateActionsMap.put(TGTransportProperties.PROPERTY_MIDI_OUTPUT_PORT, TGTransportLoadSettingsAction.NAME);
		this.updateActionsMap.put(TGStorageProperties.PROPERTY_COLLECTION_BROWSER, TGStorageLoadSettingsAction.NAME);
	}

	public void createSafPreferences() {
		CheckBoxPreference checkBoxPreference = (CheckBoxPreference) this.findPreference(TGStorageProperties.PROPERTY_COLLECTION_BROWSER);
		checkBoxPreference.setChecked(new TGStorageProperties(this.findContext()).isUseCollectionBrowser());
	}

	public void createOutputPortPreferences() {
		String currentValue = null;
		String currentLabel = null;
		final List<String> entryNames = new ArrayList<String>();
		final List<String> entryValues = new ArrayList<String>();

		MidiPlayer midiPlayer = MidiPlayer.getInstance(this.findContext());
		List<MidiOutputPort> outputPorts = midiPlayer.listOutputPorts();
		for(MidiOutputPort outputPort : outputPorts) {
			entryNames.add(outputPort.getName());
			entryValues.add(outputPort.getKey());
			if( midiPlayer.isOutputPortOpen(outputPort.getKey()) ) {
				currentValue = outputPort.getKey();
				currentLabel = outputPort.getName();
			}
		}

		final ListPreference listPreference = (ListPreference) this.findPreference(TGTransportProperties.PROPERTY_MIDI_OUTPUT_PORT);
		listPreference.setEntries(entryNames.toArray(new CharSequence[entryNames.size()]));
		listPreference.setEntryValues(entryValues.toArray(new CharSequence[entryValues.size()]));
		if( currentValue != null ) {
			listPreference.setValue(currentValue);
		}
		listPreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
			public boolean onPreferenceChange(Preference preference, Object o) {
				int index = ( o != null ? entryValues.indexOf(o.toString()) : -1);
				String selectedLabel = ( index >= 0 ? entryNames.get(index) : null);

				updatePreferenceSummary(preference, selectedLabel, R.string.preferences_midi_output_port_summary, R.string.preferences_midi_output_port_summary_empty);

				return true;
			}
		});
		updatePreferenceSummary(listPreference, currentLabel, R.string.preferences_midi_output_port_summary, R.string.preferences_midi_output_port_summary_empty);
	}

	public void createAboutPreferences() {
		Preference appInfoPref = this.findPreference(PREF_ABOUT_APP_INFO);
		if (appInfoPref != null) {
			String versionName = resolveVersionName();
			appInfoPref.setSummary(getString(R.string.preferences_about_app_summary, versionName));
		}

		Preference checkUpdatesPref = this.findPreference(PREF_ABOUT_CHECK_UPDATES);
		if (checkUpdatesPref != null) {
			checkUpdatesPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(Preference preference) {
					if (getActivity() instanceof TGActivity) {
						app.tuxguitar.android.update.TGHaokeUpdateManager.checkManually((TGActivity) getActivity());
					}
					return true;
				}
			});
		}

		Preference haokePref = this.findPreference(PREF_ABOUT_HAOKE_TOOLS);
		if (haokePref != null) {
			haokePref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(Preference preference) {
					openExternalUrl(TGHaokeLocaleResolver.HAOKE_WEBSITE_URL);
					return true;
				}
			});
		}

		Preference upstreamPref = this.findPreference(PREF_ABOUT_UPSTREAM);
		if (upstreamPref != null) {
			upstreamPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
				@Override
				public boolean onPreferenceClick(Preference preference) {
					openExternalUrl(TGHaokeLocaleResolver.UPSTREAM_WEBSITE_URL);
					return true;
				}
			});
		}
	}

	private String resolveVersionName() {
		Context ctx = getContext();
		if (ctx != null) {
			try {
				PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
				if (info != null && info.versionName != null && !info.versionName.isEmpty()) {
					return info.versionName;
				}
			} catch (Throwable ignored) {
			}
		}
		return "2.1.1-haoke.1";
	}

	private void openExternalUrl(String url) {
		Context ctx = getContext();
		if (ctx == null) {
			return;
		}
		try {
			Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
			intent.addCategory(Intent.CATEGORY_BROWSABLE);
			startActivity(intent);
		} catch (Throwable ignored) {
			Toast.makeText(ctx, getString(R.string.preferences_about_browser_error, url), Toast.LENGTH_LONG).show();
		}
	}

	public void updatePreferenceSummary(Preference preference, String label, Integer summaryId, Integer emptySummaryId) {
		if( label != null && !label.isEmpty() ) {
			preference.setSummary(this.getActivity().getString(summaryId, label));
		} else if (emptySummaryId != null) {
			preference.setSummary(this.getActivity().getString(emptySummaryId));
		}
	}

	public TGContext findContext() {
		return ((TGActivity) getActivity()).findContext();
	}
}
