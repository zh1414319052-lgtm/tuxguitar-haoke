package app.tuxguitar.android.view.keyboard;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.TGActionProcessorListener;
import app.tuxguitar.android.action.impl.caret.TGGoDownAction;
import app.tuxguitar.android.action.impl.caret.TGGoLeftAction;
import app.tuxguitar.android.action.impl.caret.TGGoRightAction;
import app.tuxguitar.android.action.impl.caret.TGGoUpAction;
import app.tuxguitar.android.action.impl.gui.TGOpenDialogAction;
import app.tuxguitar.android.action.impl.gui.TGOpenMenuAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.application.TGApplicationUtil;
import app.tuxguitar.android.menu.controller.TGMenuController;
import app.tuxguitar.android.menu.controller.impl.contextual.TGEffectMenu;
import app.tuxguitar.android.view.dialog.chord.TGChordDialogController;
import app.tuxguitar.android.view.tablature.TGSongViewController;
import app.tuxguitar.android.view.util.TGLuthierMotion;
import app.tuxguitar.editor.TGEditorManager;
import app.tuxguitar.editor.action.duration.TGChangeDottedDurationAction;
import app.tuxguitar.editor.action.duration.TGSetEighthDurationAction;
import app.tuxguitar.editor.action.duration.TGSetHalfDurationAction;
import app.tuxguitar.editor.action.duration.TGSetQuarterDurationAction;
import app.tuxguitar.editor.action.duration.TGSetSixteenthDurationAction;
import app.tuxguitar.editor.action.duration.TGSetWholeDurationAction;
import app.tuxguitar.editor.action.edit.TGRedoAction;
import app.tuxguitar.editor.action.edit.TGUndoAction;
import app.tuxguitar.editor.action.note.TGDeleteNoteOrRestAction;
import app.tuxguitar.editor.action.note.TGInsertRestBeatAction;
import app.tuxguitar.editor.action.note.TGSetNoteFretNumberAction;
import app.tuxguitar.editor.event.TGRedrawEvent;
import app.tuxguitar.editor.event.TGUpdateEvent;
import app.tuxguitar.event.TGEvent;
import app.tuxguitar.event.TGEventListener;
import app.tuxguitar.song.models.TGDuration;
import app.tuxguitar.util.TGContext;

/**
 * Style D (Acoustic Luthier Craft) Rosewood Fretboard Keyboard:
 * - Row 1: Undo / Redo / Chord / Technique / Rest / Delete
 * - Row 2: Whole / Half / Quarter / Eighth / Sixteenth / Dotted (real-time brass highlight)
 * - Row 3-4: 0-9 rosewood fretboard grid with brass fret wires & pearl inlays + String Up/Down
 */
public class TGTabKeyboard extends FrameLayout implements TGEventListener {

	private boolean listenersAttached;

	public TGTabKeyboard(Context context, AttributeSet attrs) {
		super(context, attrs);
	}

	@Override
	public void onFinishInflate() {
		this.attachView();
		this.addListeners();
		super.onFinishInflate();
		post(new Runnable() {
			@Override
			public void run() {
				refreshDurationSelection();
			}
		});
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		if (!listenersAttached) {
			TGContext ctx = this.findContext();
			if (ctx != null) {
				TGEditorManager editor = TGEditorManager.getInstance(ctx);
				editor.addUpdateListener(this);
				editor.addRedrawListener(this);
				listenersAttached = true;
			}
		}
		refreshDurationSelection();
	}

	@Override
	protected void onDetachedFromWindow() {
		if (listenersAttached) {
			TGContext ctx = this.findContext();
			if (ctx != null) {
				TGEditorManager editor = TGEditorManager.getInstance(ctx);
				editor.removeUpdateListener(this);
				editor.removeRedrawListener(this);
			}
			listenersAttached = false;
		}
		super.onDetachedFromWindow();
	}

	public void attachView() {
		TGTabKeyboardController.getInstance(TGApplicationUtil.findContext(this)).setView(this);
	}

	public void addListeners() {
		final TGContext context = this.findContext();

		// Fretboard 0-9 keys
		int[] fretIds = new int[] {
				R.id.tab_kb_button_number_0, R.id.tab_kb_button_number_1,
				R.id.tab_kb_button_number_2, R.id.tab_kb_button_number_3,
				R.id.tab_kb_button_number_4, R.id.tab_kb_button_number_5,
				R.id.tab_kb_button_number_6, R.id.tab_kb_button_number_7,
				R.id.tab_kb_button_number_8, R.id.tab_kb_button_number_9,
		};
		for (int i = 0; i < fretIds.length; i++) {
			View fretKey = findViewById(fretIds[i]);
			if (fretKey != null) {
				TGLuthierMotion.attachPressScale(fretKey);
				fretKey.setOnClickListener(new TGActionProcessorListener(context, TGSetNoteFretNumberAction.getActionName(i)));
			}
		}

		// Top quick actions: Undo, Redo, Chord, Technique, Rest, Delete
		bindActionKey(R.id.tab_kb_action_undo, new TGActionProcessorListener(context, TGUndoAction.NAME));
		bindActionKey(R.id.tab_kb_action_redo, new TGActionProcessorListener(context, TGRedoAction.NAME));

		TGActionProcessorListener chordListener = new TGActionProcessorListener(context, TGOpenDialogAction.NAME);
		chordListener.setAttribute(TGOpenDialogAction.ATTRIBUTE_DIALOG_ACTIVITY, this.findActivity());
		chordListener.setAttribute(TGOpenDialogAction.ATTRIBUTE_DIALOG_CONTROLLER, new TGChordDialogController());
		bindActionKey(R.id.tab_kb_action_chord, chordListener);

		bindActionKey(R.id.tab_kb_action_technique, createContextMenuActionListener(new TGEffectMenu(this.findActivity())));
		bindActionKey(R.id.tab_kb_button_insert, new TGActionProcessorListener(context, TGInsertRestBeatAction.NAME));
		bindActionKey(R.id.tab_kb_button_delete, new TGActionProcessorListener(context, TGDeleteNoteOrRestAction.NAME));

		// Duration buttons: Whole, Half, Quarter, Eighth, Sixteenth, Dotted
		bindActionKey(R.id.tab_kb_dur_whole, new TGActionProcessorListener(context, TGSetWholeDurationAction.NAME));
		bindActionKey(R.id.tab_kb_dur_half, new TGActionProcessorListener(context, TGSetHalfDurationAction.NAME));
		bindActionKey(R.id.tab_kb_dur_quarter, new TGActionProcessorListener(context, TGSetQuarterDurationAction.NAME));
		bindActionKey(R.id.tab_kb_dur_eighth, new TGActionProcessorListener(context, TGSetEighthDurationAction.NAME));
		bindActionKey(R.id.tab_kb_dur_sixteenth, new TGActionProcessorListener(context, TGSetSixteenthDurationAction.NAME));
		bindActionKey(R.id.tab_kb_dur_dotted, new TGActionProcessorListener(context, TGChangeDottedDurationAction.NAME));

		// String Up / Down (long-press moves caret left / right for full keyboard navigation)
		View upBtn = findViewById(R.id.tab_kb_button_up);
		if (upBtn != null) {
			TGLuthierMotion.attachPressScale(upBtn);
			upBtn.setOnClickListener(new TGActionProcessorListener(context, TGGoUpAction.NAME));
			upBtn.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					new TGActionProcessorListener(context, TGGoLeftAction.NAME).process();
					return true;
				}
			});
		}

		View downBtn = findViewById(R.id.tab_kb_button_down);
		if (downBtn != null) {
			TGLuthierMotion.attachPressScale(downBtn);
			downBtn.setOnClickListener(new TGActionProcessorListener(context, TGGoDownAction.NAME));
			downBtn.setOnLongClickListener(new OnLongClickListener() {
				@Override
				public boolean onLongClick(View v) {
					new TGActionProcessorListener(context, TGGoRightAction.NAME).process();
					return true;
				}
			});
		}
	}

	private void bindActionKey(int viewId, OnClickListener listener) {
		View v = findViewById(viewId);
		if (v != null) {
			TGLuthierMotion.attachPressScale(v);
			v.setOnClickListener(listener);
		}
	}

	public void refreshDurationSelection() {
		TGContext ctx = this.findContext();
		if (ctx == null) {
			return;
		}
		try {
			TGSongViewController svc = TGSongViewController.getInstance(ctx);
			if (svc == null || svc.getCaret() == null || svc.getCaret().getDuration() == null) {
				return;
			}
			TGDuration dur = svc.getCaret().getDuration();
			int value = dur.getValue();
			boolean dotted = dur.isDotted();

			applyDurStyle(R.id.tab_kb_dur_whole, R.id.tab_kb_dur_whole_ico, R.id.tab_kb_dur_whole_txt, value == TGDuration.WHOLE);
			applyDurStyle(R.id.tab_kb_dur_half, R.id.tab_kb_dur_half_ico, R.id.tab_kb_dur_half_txt, value == TGDuration.HALF);
			applyDurStyle(R.id.tab_kb_dur_quarter, R.id.tab_kb_dur_quarter_ico, R.id.tab_kb_dur_quarter_txt, value == TGDuration.QUARTER);
			applyDurStyle(R.id.tab_kb_dur_eighth, R.id.tab_kb_dur_eighth_ico, R.id.tab_kb_dur_eighth_txt, value == TGDuration.EIGHTH);
			applyDurStyle(R.id.tab_kb_dur_sixteenth, R.id.tab_kb_dur_sixteenth_ico, R.id.tab_kb_dur_sixteenth_txt, value == TGDuration.SIXTEENTH);
			applyDurStyle(R.id.tab_kb_dur_dotted, R.id.tab_kb_dur_dotted_ico, R.id.tab_kb_dur_dotted_txt, dotted);
		} catch (Throwable ignored) {
		}
	}

	private void applyDurStyle(int containerId, int iconId, int textId, boolean selected) {
		View container = findViewById(containerId);
		ImageView icon = (ImageView) findViewById(iconId);
		TextView txt = (TextView) findViewById(textId);
		if (container == null) {
			return;
		}
		container.setBackgroundResource(selected ? R.drawable.bg_luthier_dur_selected : R.drawable.bg_luthier_dur_normal);
		int iconColor = ContextCompat.getColor(getContext(), selected ? R.color.luthier_ink_primary : R.color.luthier_ivory_text);
		int textColor = ContextCompat.getColor(getContext(), selected ? R.color.luthier_ink_primary : R.color.luthier_ivory_muted);
		if (icon != null) {
			icon.setColorFilter(iconColor);
		}
		if (txt != null) {
			txt.setTextColor(textColor);
		}
	}

	public TGActionProcessorListener createContextMenuActionListener(TGMenuController controller) {
		TGActionProcessorListener tgActionProcessor = new TGActionProcessorListener(this.findContext(), TGOpenMenuAction.NAME);
		tgActionProcessor.setAttribute(TGOpenMenuAction.ATTRIBUTE_MENU_CONTROLLER, controller);
		tgActionProcessor.setAttribute(TGOpenMenuAction.ATTRIBUTE_MENU_ACTIVITY, this.findActivity());
		return tgActionProcessor;
	}

	public void toggleVisibility() {
		boolean show = (this.getVisibility() != VISIBLE);
		TGLuthierMotion.animateSlideFromBottom(this, show);
		TGActivity act = findActivity();
		if (act != null) {
			if (show) {
				act.updateSystemBarsForSurface(ContextCompat.getColor(act, R.color.luthier_rosewood_bottom), false);
			} else {
				boolean dark = TGSongViewController.getInstance(findContext()).isDarkCanvas();
				int bg = dark ? android.graphics.Color.rgb(30, 33, 39) : ContextCompat.getColor(act, R.color.luthier_spruce_canvas);
				act.updateSystemBarsForSurface(bg, !dark);
			}
		}
	}

	@Override
	public void processEvent(TGEvent event) {
		if (TGUpdateEvent.EVENT_TYPE.equals(event.getEventType())
				|| TGRedrawEvent.EVENT_TYPE.equals(event.getEventType())) {
			post(new Runnable() {
				@Override
				public void run() {
					refreshDurationSelection();
				}
			});
		}
	}

	private TGActivity findActivity() {
		return (TGActivity) getContext();
	}

	private TGContext findContext() {
		return TGApplicationUtil.findContext(this);
	}
}
