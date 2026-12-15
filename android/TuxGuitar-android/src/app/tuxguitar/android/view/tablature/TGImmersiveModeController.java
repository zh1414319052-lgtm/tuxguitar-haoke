package app.tuxguitar.android.view.tablature;

import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.impl.transport.TGTransportClearLoopAction;
import app.tuxguitar.android.action.impl.transport.TGTransportPlayAction;
import app.tuxguitar.android.action.impl.transport.TGTransportQuickSpeedAction;
import app.tuxguitar.android.action.impl.transport.TGTransportSetLoopEHeaderAction;
import app.tuxguitar.android.action.impl.transport.TGTransportSetLoopSHeaderAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.activity.TGActivityController;
import app.tuxguitar.android.fragment.impl.TGMainFragment;
import app.tuxguitar.android.fragment.impl.TGMainFragmentController;
import app.tuxguitar.android.view.dialog.transport.TGMetronomeVolumeDialogController;
import app.tuxguitar.android.view.dialog.transport.TGQuickSpeedDialogController;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.transport.TGTransportMetronomeAction;
import app.tuxguitar.editor.event.TGRedrawEvent;
import app.tuxguitar.editor.event.TGUpdateEvent;
import app.tuxguitar.event.TGEvent;
import app.tuxguitar.event.TGEventListener;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.player.base.MidiPlayerMode;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.singleton.TGSingletonFactory;
import app.tuxguitar.util.singleton.TGSingletonUtil;

public class TGImmersiveModeController implements TGEventListener {

	private final TGContext context;
	private boolean immersiveMode;
	private int savedBottomVisibility = View.VISIBLE;
	private boolean listenersRegistered;

	private TGImmersiveModeController(TGContext context) {
		this.context = context;
		this.immersiveMode = false;
	}

	public boolean isImmersiveMode() {
		return this.immersiveMode;
	}

	public void toggle() {
		this.setImmersiveMode(!this.immersiveMode);
	}

	public void setImmersiveMode(final boolean enable) {
		final TGActivity activity = TGActivityController.getInstance(this.context).getActivity();
		if (activity == null) {
			this.immersiveMode = enable;
			return;
		}
		if (!this.listenersRegistered) {
			TGEditorManager editor = TGEditorManager.getInstance(this.context);
			editor.addUpdateListener(this);
			editor.addRedrawListener(this);
			this.listenersRegistered = true;
		}
		this.immersiveMode = enable;
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				applyUiState(activity, enable);
			}
		});
	}

	private void applyUiState(final TGActivity activity, boolean enable) {
		ActionBar actionBar = activity.getSupportActionBar();
		if (actionBar != null) {
			if (enable) {
				actionBar.hide();
			} else {
				actionBar.show();
			}
		}

		TGMainFragment mainFragment = TGMainFragmentController.getInstance(this.context).getFragment();
		if (mainFragment != null) {
			View topView = mainFragment.getTopView();
			if (topView != null) {
				app.tuxguitar.android.view.util.TGLuthierMotion.animateTopBarVisibility(topView, !enable);
			}

			View bottomView = mainFragment.getBottomView();
			if (bottomView != null) {
				if (enable) {
					this.savedBottomVisibility = bottomView.getVisibility();
					app.tuxguitar.android.view.util.TGLuthierMotion.animateSlideFromBottom(bottomView, false);
				} else if (this.savedBottomVisibility == View.VISIBLE) {
					app.tuxguitar.android.view.util.TGLuthierMotion.animateSlideFromBottom(bottomView, true);
				} else {
					bottomView.setVisibility(this.savedBottomVisibility);
				}
			}

			View bar = mainFragment.findChildViewById(R.id.immersive_practice_bar);
			if (bar != null) {
				if (enable) {
					bindBarControls(activity, bar);
					updateBarViews(bar);
				}
				app.tuxguitar.android.view.util.TGLuthierMotion.animateSlideFromBottom(bar, enable);
			}
		}

		if (enable) {
			activity.setDisplayOn(true);
			boolean dark = TGSongViewController.getInstance(this.context).isDarkCanvas();
			int bg = dark ? Color.rgb(30, 33, 39) : androidx.core.content.ContextCompat.getColor(activity, R.color.luthier_spruce_canvas);
			activity.updateSystemBarsForSurface(bg, !dark);
		} else {
			if (!MidiPlayer.getInstance(this.context).isRunning()) {
				activity.setDisplayOn(false);
			}
			boolean dockShown = (this.savedBottomVisibility == View.VISIBLE);
			if (dockShown) {
				int rosewood = androidx.core.content.ContextCompat.getColor(activity, R.color.luthier_rosewood_bottom);
				activity.updateSystemBarsForSurface(rosewood, false);
			}
		}
	}

	private void bindBarControls(final TGActivity activity, final View bar) {
		View playBtn = bar.findViewById(R.id.immersive_btn_play);
		View speedBtn = bar.findViewById(R.id.immersive_btn_speed);
		View loopABtn = bar.findViewById(R.id.immersive_btn_loop_a);
		View loopBBtn = bar.findViewById(R.id.immersive_btn_loop_b);
		View loopClearBtn = bar.findViewById(R.id.immersive_btn_loop_clear);
		View metronomeBtn = bar.findViewById(R.id.immersive_btn_metronome);
		View exitBtn = bar.findViewById(R.id.immersive_btn_exit);

		playBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new TGActionProcessor(context, TGTransportPlayAction.NAME).process();
			}
		});

		speedBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				int current = MidiPlayer.getInstance(context).getMode().getCurrentPercent();
				int[] presets = TGQuickSpeedDialogController.PRESETS;
				int nextPercent = presets[0];
				for (int i = 0; i < presets.length; i++) {
					if (current < presets[i]) {
						nextPercent = presets[i];
						break;
					}
					if (current == presets[i]) {
						nextPercent = presets[(i + 1) % presets.length];
						break;
					}
				}
				TGActionProcessor processor = new TGActionProcessor(context, TGTransportQuickSpeedAction.NAME);
				processor.setAttribute(TGTransportQuickSpeedAction.ATTRIBUTE_PERCENT, Integer.valueOf(nextPercent));
				processor.process();
				refreshBar();
			}
		});

		loopABtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new TGActionProcessor(context, TGTransportSetLoopSHeaderAction.NAME).process();
				refreshBar();
			}
		});

		loopBBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new TGActionProcessor(context, TGTransportSetLoopEHeaderAction.NAME).process();
				refreshBar();
			}
		});

		loopClearBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new TGActionProcessor(context, TGTransportClearLoopAction.NAME).process();
				refreshBar();
			}
		});

		metronomeBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new TGActionProcessor(context, TGTransportMetronomeAction.NAME).process();
				refreshBar();
			}
		});
		metronomeBtn.setOnLongClickListener(new View.OnLongClickListener() {
			@Override
			public boolean onLongClick(View v) {
				new TGMetronomeVolumeDialogController().showDialog(activity, null);
				return true;
			}
		});

		exitBtn.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				setImmersiveMode(false);
			}
		});
	}

	public void refreshBar() {
		if (!this.immersiveMode) {
			return;
		}
		final TGActivity activity = TGActivityController.getInstance(this.context).getActivity();
		if (activity == null) {
			return;
		}
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				TGMainFragment mainFragment = TGMainFragmentController.getInstance(context).getFragment();
				if (mainFragment != null) {
					View bar = mainFragment.findChildViewById(R.id.immersive_practice_bar);
					if (bar != null && bar.getVisibility() == View.VISIBLE) {
						updateBarViews(bar);
					}
				}
			}
		});
	}

	private void updateBarViews(View bar) {
		MidiPlayer player = MidiPlayer.getInstance(this.context);
		MidiPlayerMode pm = player.getMode();

		TextView playBtn = (TextView) bar.findViewById(R.id.immersive_btn_play);
		TextView speedBtn = (TextView) bar.findViewById(R.id.immersive_btn_speed);
		TextView loopABtn = (TextView) bar.findViewById(R.id.immersive_btn_loop_a);
		TextView loopBBtn = (TextView) bar.findViewById(R.id.immersive_btn_loop_b);
		TextView loopClearBtn = (TextView) bar.findViewById(R.id.immersive_btn_loop_clear);
		TextView metronomeBtn = (TextView) bar.findViewById(R.id.immersive_btn_metronome);

		playBtn.setText(player.isRunning() ? "⏸" : "▶");
		speedBtn.setText(pm.getCurrentPercent() + "%");

		int start = pm.getLoopSHeader();
		int end = pm.getLoopEHeader();
		loopABtn.setText(start > 0 ? ("A:" + start) : "A");
		loopABtn.setTextColor(start > 0 && pm.isLoop() ? Color.parseColor("#34D399") : Color.parseColor("#D1D5DB"));
		loopBBtn.setText(end > 0 ? ("B:" + end) : "B");
		loopBBtn.setTextColor(end > 0 && pm.isLoop() ? Color.parseColor("#F87171") : Color.parseColor("#D1D5DB"));
		loopClearBtn.setVisibility((pm.isLoop() || start > 0 || end > 0) ? View.VISIBLE : View.GONE);

		metronomeBtn.setTextColor(player.isMetronomeEnabled() ? Color.parseColor("#34D399") : Color.parseColor("#9CA3AF"));
	}

	@Override
	public void processEvent(TGEvent event) {
		if (!this.immersiveMode) {
			return;
		}
		if (TGUpdateEvent.EVENT_TYPE.equals(event.getEventType()) || TGRedrawEvent.EVENT_TYPE.equals(event.getEventType())) {
			refreshBar();
		}
	}

	public static TGImmersiveModeController getInstance(TGContext context) {
		return TGSingletonUtil.getInstance(context, TGImmersiveModeController.class.getName(),
				new TGSingletonFactory<TGImmersiveModeController>() {
					public TGImmersiveModeController createInstance(TGContext context) {
						return new TGImmersiveModeController(context);
					}
				});
	}
}
