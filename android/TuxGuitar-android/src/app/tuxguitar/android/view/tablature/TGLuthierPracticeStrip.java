package app.tuxguitar.android.view.tablature;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.impl.layout.TGToggleDarkCanvasAction;
import app.tuxguitar.android.action.impl.transport.TGTransportClearLoopAction;
import app.tuxguitar.android.action.impl.transport.TGTransportQuickSpeedAction;
import app.tuxguitar.android.action.impl.transport.TGTransportSetLoopEHeaderAction;
import app.tuxguitar.android.action.impl.transport.TGTransportSetLoopSHeaderAction;
import app.tuxguitar.android.action.impl.view.TGToggleImmersiveModeAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.application.TGApplicationUtil;
import app.tuxguitar.android.menu.controller.impl.fragment.TGMainMenu;
import app.tuxguitar.android.view.dialog.transport.TGMetronomeVolumeDialogController;
import app.tuxguitar.android.view.util.TGLuthierMotion;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.transport.TGTransportMetronomeAction;
import app.tuxguitar.editor.event.TGRedrawEvent;
import app.tuxguitar.editor.event.TGUpdateEvent;
import app.tuxguitar.event.TGEvent;
import app.tuxguitar.event.TGEventListener;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.player.base.MidiPlayerMode;
import app.tuxguitar.song.models.TGSong;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.util.TGContext;

/**
 * Style D (Acoustic Luthier Craft) warm sand practice control strip directly below the top bar:
 * - Row 1: 50% / 75% / 90% / 100% quick speed pills
 * - Row 2: A:x / B:y loop markers (long-press clears), Metronome % pill + brass dot (long-press adjusts volume),
 *   Dark Score Canvas toggle, and Immersive Reading Mode toggle.
 * Also keeps the two-line ActionBar title/subtitle (Song Name + Track # · Track Name) and top play/tempo synced.
 */
public class TGLuthierPracticeStrip extends LinearLayout implements TGEventListener {

	private static final int[] SPEED_PRESETS = new int[] { 50, 75, 90, 100 };

	private TextView[] speedButtons;
	private TextView loopAButton;
	private TextView loopBButton;
	private View metronomePill;
	private TextView metronomeLabel;
	private View metronomeDot;
	private ImageButton darkCanvasButton;
	private ImageButton immersiveButton;
	private boolean listenersAttached;

	public TGLuthierPracticeStrip(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	@Override
	protected void onFinishInflate() {
		super.onFinishInflate();
		bindViews();
		bindListeners();
		post(new Runnable() {
			@Override
			public void run() {
				refreshState();
			}
		});
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		if (!listenersAttached) {
			TGContext ctx = findContext();
			if (ctx != null) {
				TGEditorManager editor = TGEditorManager.getInstance(ctx);
				editor.addUpdateListener(this);
				editor.addRedrawListener(this);
				listenersAttached = true;
			}
		}
		refreshState();
	}

	@Override
	protected void onDetachedFromWindow() {
		if (listenersAttached) {
			TGContext ctx = findContext();
			if (ctx != null) {
				TGEditorManager editor = TGEditorManager.getInstance(ctx);
				editor.removeUpdateListener(this);
				editor.removeRedrawListener(this);
			}
			listenersAttached = false;
		}
		super.onDetachedFromWindow();
	}

	private void bindViews() {
		speedButtons = new TextView[] {
				(TextView) findViewById(R.id.practice_speed_50),
				(TextView) findViewById(R.id.practice_speed_75),
				(TextView) findViewById(R.id.practice_speed_90),
				(TextView) findViewById(R.id.practice_speed_100),
		};
		loopAButton = (TextView) findViewById(R.id.practice_loop_a);
		loopBButton = (TextView) findViewById(R.id.practice_loop_b);
		metronomePill = findViewById(R.id.practice_metronome_pill);
		metronomeLabel = (TextView) findViewById(R.id.practice_metronome_label);
		metronomeDot = findViewById(R.id.practice_metronome_dot);
		darkCanvasButton = (ImageButton) findViewById(R.id.practice_btn_dark_canvas);
		immersiveButton = (ImageButton) findViewById(R.id.practice_btn_immersive);
	}

	private void bindListeners() {
		for (int i = 0; i < speedButtons.length; i++) {
			final int percent = SPEED_PRESETS[i];
			final TextView btn = speedButtons[i];
			if (btn == null) {
				continue;
			}
			TGLuthierMotion.attachPressScale(btn);
			btn.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx == null) {
						return;
					}
					TGActionProcessor processor = new TGActionProcessor(ctx, TGTransportQuickSpeedAction.NAME);
					processor.setAttribute(TGTransportQuickSpeedAction.ATTRIBUTE_PERCENT, Integer.valueOf(percent));
					processor.process();
					post(new Runnable() {
						@Override
						public void run() {
							refreshState();
						}
					});
				}
			});
		}

		if (loopAButton != null) {
			TGLuthierMotion.attachPressScale(loopAButton);
			loopAButton.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGTransportSetLoopSHeaderAction.NAME).process();
						postDelayedRefresh();
					}
				}
			});
			loopAButton.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGTransportClearLoopAction.NAME).process();
						postDelayedRefresh();
					}
					return true;
				}
			});
		}

		if (loopBButton != null) {
			TGLuthierMotion.attachPressScale(loopBButton);
			loopBButton.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGTransportSetLoopEHeaderAction.NAME).process();
						postDelayedRefresh();
					}
				}
			});
			loopBButton.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGTransportClearLoopAction.NAME).process();
						postDelayedRefresh();
					}
					return true;
				}
			});
		}

		if (metronomePill != null) {
			TGLuthierMotion.attachPressScale(metronomePill);
			metronomePill.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGTransportMetronomeAction.NAME).process();
						postDelayedRefresh();
					}
				}
			});
			metronomePill.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					TGActivity activity = findActivity();
					if (activity != null) {
						new TGMetronomeVolumeDialogController().showDialog(activity, null);
					}
					return true;
				}
			});
		}

		if (darkCanvasButton != null) {
			TGLuthierMotion.attachPressScale(darkCanvasButton);
			darkCanvasButton.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGToggleDarkCanvasAction.NAME).process();
						postDelayedRefresh();
					}
				}
			});
		}

		if (immersiveButton != null) {
			TGLuthierMotion.attachPressScale(immersiveButton);
			immersiveButton.setOnClickListener(new OnClickListener() {
				@Override
				public void onClick(View v) {
					TGContext ctx = findContext();
					if (ctx != null) {
						new TGActionProcessor(ctx, TGToggleImmersiveModeAction.NAME).process();
					}
				}
			});
		}
	}

	private void postDelayedRefresh() {
		post(new Runnable() {
			@Override
			public void run() {
				refreshState();
			}
		});
	}

	public void refreshState() {
		TGContext ctx = findContext();
		if (ctx == null) {
			return;
		}
		try {
			MidiPlayer player = MidiPlayer.getInstance(ctx);
			MidiPlayerMode mode = player.getMode();
			int currentPercent = (mode != null ? mode.getCurrentPercent() : 100);

			int inkPrimary = ContextCompat.getColor(getContext(), R.color.luthier_ink_primary);
			int ivory = ContextCompat.getColor(getContext(), R.color.luthier_ivory_text);
			int pineSelected = ContextCompat.getColor(getContext(), R.color.luthier_pine_selected);
			int measureRed = ContextCompat.getColor(getContext(), R.color.luthier_measure_red);

			if (speedButtons != null) {
				for (int i = 0; i < speedButtons.length; i++) {
					TextView btn = speedButtons[i];
					if (btn == null) {
						continue;
					}
					boolean active = (currentPercent == SPEED_PRESETS[i]);
					btn.setBackgroundResource(active ? R.drawable.bg_luthier_pill_selected : R.drawable.bg_luthier_pill_normal);
					btn.setTextColor(active ? ivory : inkPrimary);
				}
			}

			int loopS = (mode != null ? mode.getLoopSHeader() : -1);
			int loopE = (mode != null ? mode.getLoopEHeader() : -1);
			boolean looping = (mode != null && mode.isLoop());

			if (loopAButton != null) {
				loopAButton.setText(loopS > 0 ? ("A:" + loopS) : "A");
				boolean aActive = loopS > 0;
				loopAButton.setBackgroundResource(aActive ? R.drawable.bg_luthier_pill_active_loop_a : R.drawable.bg_luthier_pill_normal);
				loopAButton.setTextColor(aActive ? pineSelected : inkPrimary);
			}
			if (loopBButton != null) {
				loopBButton.setText(loopE > 0 ? ("B:" + loopE) : "B");
				boolean bActive = loopE > 0 || (looping && loopS > 0);
				loopBButton.setBackgroundResource(bActive ? R.drawable.bg_luthier_pill_active_loop_b : R.drawable.bg_luthier_pill_normal);
				loopBButton.setTextColor(bActive ? measureRed : inkPrimary);
			}

			int metroVol = player.getMetronomeVolume();
			boolean metroOn = player.isMetronomeEnabled();
			if (metronomeLabel != null) {
				metronomeLabel.setText(getContext().getString(R.string.practice_metronome_label, metroVol));
			}
			if (metronomeDot != null) {
				metronomeDot.setBackgroundResource(metroOn ? R.drawable.bg_luthier_metro_dot_on : R.drawable.bg_luthier_metro_dot_off);
			}

			TGSongViewController svc = TGSongViewController.getInstance(ctx);
			if (darkCanvasButton != null && svc != null) {
				darkCanvasButton.setImageResource(svc.isDarkCanvas() ? R.drawable.ic_luthier_sun_24 : R.drawable.ic_luthier_moon_24);
			}

			syncActionBarHeader(ctx, svc);
			TGMainMenu.getInstance(ctx).updatePlayStateAndTempo();
		} catch (Throwable ignored) {
		}
	}

	private void syncActionBarHeader(TGContext ctx, TGSongViewController svc) {
		if (!isAttachedToWindow() || !isShown()) {
			return;
		}
		TGActivity activity = findActivity();
		if (activity == null) {
			return;
		}
		ActionBar actionBar = activity.getSupportActionBar();
		if (actionBar == null) {
			return;
		}
		boolean isZh = app.tuxguitar.util.TGHaokeLocaleResolver.isChineseLocale(
				app.tuxguitar.android.util.TGHaokeLocaleHelper.resolveDisplayLocale());
		TGSong song = TGDocumentManager.getInstance(ctx).getSong();
		String rawTitle = (song != null && song.getName() != null) ? song.getName().trim() : "";
		String title = !rawTitle.isEmpty() ? rawTitle : (isZh ? "\u65b0\u5efa\u5409\u4ed6\u8c31" : "Untitled Score");
		actionBar.setTitle(title);

		String subtitle = null;
		if (svc != null && svc.getCaret() != null && svc.getCaret().getTrack() != null) {
			TGTrack track = svc.getCaret().getTrack();
			String trackName = (track.getName() != null) ? track.getName().trim() : "";
			if (trackName.isEmpty() || (isZh && trackName.equalsIgnoreCase("track " + track.getNumber()))) {
				trackName = isZh ? "\u94a2\u5f26\u6728\u5409\u4ed6" : ("Track " + track.getNumber());
			}
			subtitle = activity.getString(R.string.practice_track_subtitle, track.getNumber(), trackName);
		}
		actionBar.setSubtitle(subtitle);

		// Seamless Edge-to-Edge bottom navigation bar matching active dock or canvas surface
		boolean immersive = TGImmersiveModeController.getInstance(ctx).isImmersiveMode();
		app.tuxguitar.android.view.keyboard.TGTabKeyboard kb =
				app.tuxguitar.android.view.keyboard.TGTabKeyboardController.getInstance(ctx).getView();
		boolean dockVisible = !immersive && kb != null && kb.getVisibility() == View.VISIBLE;
		if (dockVisible) {
			int rosewood = ContextCompat.getColor(activity, R.color.luthier_rosewood_bottom);
			activity.updateSystemBarsForSurface(rosewood, false);
		} else if (svc != null && svc.isDarkCanvas()) {
			activity.updateSystemBarsForSurface(android.graphics.Color.rgb(30, 33, 39), false);
		} else {
			int spruce = ContextCompat.getColor(activity, R.color.luthier_spruce_canvas);
			activity.updateSystemBarsForSurface(spruce, true);
		}
	}

	@Override
	public void processEvent(TGEvent event) {
		if (TGUpdateEvent.EVENT_TYPE.equals(event.getEventType())
				|| TGRedrawEvent.EVENT_TYPE.equals(event.getEventType())) {
			post(new Runnable() {
				@Override
				public void run() {
					refreshState();
				}
			});
		}
	}

	private TGActivity findActivity() {
		if (getContext() instanceof TGActivity) {
			return (TGActivity) getContext();
		}
		return null;
	}

	private TGContext findContext() {
		try {
			return TGApplicationUtil.findContext(this);
		} catch (Throwable ignored) {
			return null;
		}
	}
}
