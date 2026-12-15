package app.tuxguitar.android.menu.controller.impl.fragment;

import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.TGActionProcessorListener;
import app.tuxguitar.android.action.impl.gui.TGOpenDialogAction;
import app.tuxguitar.android.action.impl.gui.TGOpenFragmentAction;
import app.tuxguitar.android.action.impl.gui.TGOpenMenuAction;
import app.tuxguitar.android.action.impl.transport.TGTransportPlayAction;
import app.tuxguitar.android.action.impl.view.TGToggleTabKeyboardAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.activity.TGActivityController;
import app.tuxguitar.android.fragment.TGFragmentController;
import app.tuxguitar.android.fragment.impl.TGPreferencesFragmentController;
import app.tuxguitar.android.menu.controller.TGMenuController;
import app.tuxguitar.android.menu.controller.impl.contextual.TGBeatMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGCompositionMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGDurationMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGEditMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGEffectMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGMeasureMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGTrackMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGTransportMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGVelocityMenu;
import app.tuxguitar.android.menu.controller.impl.contextual.TGViewMenu;
import app.tuxguitar.android.view.dialog.tempo.TGTempoDialogController;
import app.tuxguitar.android.view.tablature.TGSongViewController;
import app.tuxguitar.android.view.util.TGLuthierMotion;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.song.models.TGTempo;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.singleton.TGSingletonFactory;
import app.tuxguitar.util.singleton.TGSingletonUtil;

public class TGMainMenu implements TGMenuController {

	private TGContext context;
	private TextView tempoDisplayItem;
	private ImageButton playButtonItem;

	private TGMainMenu(TGContext context) {
		this.context = context;
	}

	public void inflate(Menu menu, MenuInflater inflater) {
		inflater.inflate(R.menu.menu_main, menu);
		this.initializeItems(menu);
	}

	public void initializeItems(Menu menu) {
		menu.findItem(R.id.action_tab_keyboard_toggle).setOnMenuItemClickListener(createActionProcessor(TGToggleTabKeyboardAction.NAME));
		menu.findItem(R.id.action_menu_edit).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGEditMenu(getActivity())));
		menu.findItem(R.id.action_menu_view).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGViewMenu(getActivity())));
		menu.findItem(R.id.action_menu_composition).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGCompositionMenu(getActivity())));
		menu.findItem(R.id.action_menu_track).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGTrackMenu(getActivity())));
		menu.findItem(R.id.action_menu_measure).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGMeasureMenu(getActivity())));
		menu.findItem(R.id.action_menu_beat).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGBeatMenu(getActivity())));
		menu.findItem(R.id.action_menu_duration).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGDurationMenu(getActivity())));
		menu.findItem(R.id.action_menu_dynamic).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGVelocityMenu(getActivity())));
		menu.findItem(R.id.action_menu_effects).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGEffectMenu(getActivity())));
		menu.findItem(R.id.action_menu_transport).setOnMenuItemClickListener(createContextMenuActionProcessor(new TGTransportMenu(getActivity())));
		menu.findItem(R.id.action_menu_settings).setOnMenuItemClickListener(createFragmentActionProcessor(new TGPreferencesFragmentController()));

		// Style D Circular Brass Play Button
		MenuItem playItem = menu.findItem(R.id.action_transport_play);
		if (playItem != null && playItem.getActionView() != null) {
			this.playButtonItem = (ImageButton) playItem.getActionView().findViewById(R.id.luthier_btn_play);
			if (this.playButtonItem != null) {
				TGLuthierMotion.attachPressScale(this.playButtonItem);
				this.playButtonItem.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						createActionProcessor(TGTransportPlayAction.NAME).process();
						v.post(new Runnable() {
							@Override
							public void run() {
								updatePlayStateAndTempo();
							}
						});
					}
				});
			}
		}

		// Style D Tempo Pill
		MenuItem tempoItem = menu.findItem(R.id.action_tempo_display);
		if (tempoItem != null && tempoItem.getActionView() != null) {
			this.tempoDisplayItem = (TextView) tempoItem.getActionView().findViewById(R.id.tempo_display_item);
			if (this.tempoDisplayItem != null) {
				TGLuthierMotion.attachPressScale(this.tempoDisplayItem);
				this.tempoDisplayItem.setOnClickListener(new View.OnClickListener() {
					@Override
					public void onClick(View v) {
						if (MidiPlayer.getInstance(getContext()).isRunning()) return;
						TGActionProcessorListener tgActionProcessor = new TGActionProcessorListener(getContext(), TGOpenDialogAction.NAME);
						tgActionProcessor.setAttribute(TGOpenDialogAction.ATTRIBUTE_DIALOG_ACTIVITY, getActivity());
						tgActionProcessor.setAttribute(TGOpenDialogAction.ATTRIBUTE_DIALOG_CONTROLLER, new TGTempoDialogController());
						tgActionProcessor.process();
					}
				});
			}
		}

		this.updatePlayStateAndTempo();
	}

	public void updatePlayStateAndTempo() {
		updatePlayButtonState();
		updateTempoDisplay();
	}

	public void updatePlayButtonState() {
		if (this.playButtonItem == null) {
			return;
		}
		try {
			boolean running = MidiPlayer.getInstance(this.context).isRunning();
			this.playButtonItem.setImageResource(running ? R.drawable.ic_luthier_pause_24 : R.drawable.ic_luthier_play_24);
		} catch (Throwable ignored) {
		}
	}

	public void updateTempoDisplay() {
		if (this.tempoDisplayItem == null || getActivity() == null) return;
		try {
			TGTempo tempo;
			int tempoPercent = 100;

			MidiPlayer midiPlayer = MidiPlayer.getInstance(this.context);
			if ((midiPlayer.isRunning() && (midiPlayer.getCurrentTempo() != null))) {
				tempo = midiPlayer.getCurrentTempo();
				tempoPercent = midiPlayer.getMode().getCurrentPercent();
			} else {
				tempo = TGSongViewController.getInstance(getContext()).getCaret().getMeasure().getTempo();
			}
			String iconName = "duration_" + tempo.getBase();
			if (tempo.isDotted()) iconName += "dotted";
			int iconId = getActivity().getResources().getIdentifier(iconName, "drawable", getActivity().getPackageName());
			if (iconId != 0) {
				android.graphics.drawable.Drawable d = getActivity().getResources().getDrawable(iconId);
				if (d != null) {
					d = d.mutate();
					int iconPx = Math.round(15f * getActivity().getResources().getDisplayMetrics().density);
					d.setBounds(0, 0, iconPx, iconPx);
					this.tempoDisplayItem.setCompoundDrawables(d, null, null, null);
				}
			}
			int tempoValue = tempo.getRawValue() * tempoPercent / 100;
			this.tempoDisplayItem.setText("=" + tempoValue);
		} catch (Throwable ignored) {
		}
	}

	public TGActionProcessorListener createActionProcessor(String actionId) {
		return new TGActionProcessorListener(getContext(), actionId);
	}

	public TGActionProcessorListener createFragmentActionProcessor(TGFragmentController<?> controller) {
		TGActionProcessorListener tgActionProcessor = new TGActionProcessorListener(getContext(), TGOpenFragmentAction.NAME);
		tgActionProcessor.setAttribute(TGOpenFragmentAction.ATTRIBUTE_CONTROLLER, controller);
		tgActionProcessor.setAttribute(TGOpenFragmentAction.ATTRIBUTE_ACTIVITY, getActivity());
		return tgActionProcessor;
	}

	public TGActionProcessorListener createContextMenuActionProcessor(TGMenuController controller) {
		TGActionProcessorListener tgActionProcessor = new TGActionProcessorListener(getContext(), TGOpenMenuAction.NAME);
		tgActionProcessor.setAttribute(TGOpenMenuAction.ATTRIBUTE_MENU_CONTROLLER, controller);
		tgActionProcessor.setAttribute(TGOpenMenuAction.ATTRIBUTE_MENU_ACTIVITY, getActivity());
		return tgActionProcessor;
	}

	public TGContext getContext() {
		return context;
	}

	public TGActivity getActivity() {
		return TGActivityController.getInstance(this.context).getActivity();
	}

	public static TGMainMenu getInstance(TGContext context) {
		return TGSingletonUtil.getInstance(context, TGMainMenu.class.getName(), new TGSingletonFactory<TGMainMenu>() {
			public TGMainMenu createInstance(TGContext context) {
				return new TGMainMenu(context);
			}
		});
	}
}
