package app.tuxguitar.android.view.dialog.transport;

import android.app.AlertDialog;
import android.content.DialogInterface;

import app.tuxguitar.android.R;
import app.tuxguitar.android.action.impl.transport.TGTransportQuickSpeedAction;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.view.dialog.TGDialogContext;
import app.tuxguitar.android.view.dialog.TGDialogController;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.player.base.MidiPlayerMode;
import app.tuxguitar.util.TGContext;

public class TGQuickSpeedDialogController implements TGDialogController {

	public static final int[] PRESETS = new int[] { 50, 75, 90, 100 };

	@Override
	public void showDialog(final TGActivity activity, TGDialogContext dialogContext) {
		if (activity == null || activity.isFinishing()) {
			return;
		}
		final TGContext context = activity.findContext();
		MidiPlayerMode pm = MidiPlayer.getInstance(context).getMode();
		int current = pm.getCurrentPercent();
		CharSequence[] labels = new CharSequence[PRESETS.length];
		int checked = -1;
		for (int i = 0; i < PRESETS.length; i++) {
			labels[i] = PRESETS[i] + "%";
			if (pm.getType() == MidiPlayerMode.TYPE_SIMPLE && PRESETS[i] == current) {
				checked = i;
			}
		}

		AlertDialog.Builder builder = new AlertDialog.Builder(activity);
		builder.setTitle(R.string.transport_quick_speed_title);
		builder.setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				if (which >= 0 && which < PRESETS.length) {
					TGActionProcessor processor = new TGActionProcessor(context, TGTransportQuickSpeedAction.NAME);
					processor.setAttribute(TGTransportQuickSpeedAction.ATTRIBUTE_PERCENT, Integer.valueOf(PRESETS[which]));
					processor.process();
				}
				dialog.dismiss();
			}
		});
		builder.setNegativeButton(R.string.global_button_cancel, null);
		builder.show();
	}
}
