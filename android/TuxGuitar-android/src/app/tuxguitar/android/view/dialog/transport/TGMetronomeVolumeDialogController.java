package app.tuxguitar.android.view.dialog.transport;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import app.tuxguitar.android.R;
import app.tuxguitar.android.activity.TGActivity;
import app.tuxguitar.android.util.TGHaokePreferences;
import app.tuxguitar.android.view.dialog.TGDialogContext;
import app.tuxguitar.android.view.dialog.TGDialogController;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.util.TGContext;

public class TGMetronomeVolumeDialogController implements TGDialogController {

	@Override
	public void showDialog(final TGActivity activity, TGDialogContext dialogContext) {
		if (activity == null || activity.isFinishing()) {
			return;
		}
		final TGContext context = activity.findContext();
		final MidiPlayer player = MidiPlayer.getInstance(context);
		final int initialVolume = player.getMetronomeVolume();

		float density = activity.getResources().getDisplayMetrics().density;
		int pad = Math.round(20 * density);

		LinearLayout container = new LinearLayout(activity);
		container.setOrientation(LinearLayout.VERTICAL);
		container.setPadding(pad, pad, pad, Math.round(8 * density));

		final TextView valueView = new TextView(activity);
		valueView.setGravity(Gravity.CENTER_HORIZONTAL);
		valueView.setTextSize(18f);
		valueView.setText(initialVolume + "%");
		container.addView(valueView);

		final SeekBar seekBar = new SeekBar(activity);
		seekBar.setMax(MidiPlayer.MAX_METRONOME_VOLUME);
		seekBar.setProgress(initialVolume);
		LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.WRAP_CONTENT);
		barParams.topMargin = Math.round(12 * density);
		seekBar.setLayoutParams(barParams);
		seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
			@Override
			public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
				valueView.setText(progress + "%");
			}

			@Override
			public void onStartTrackingTouch(SeekBar bar) {
			}

			@Override
			public void onStopTrackingTouch(SeekBar bar) {
			}
		});
		container.addView(seekBar);

		AlertDialog.Builder builder = new AlertDialog.Builder(activity);
		builder.setTitle(R.string.transport_metronome_volume_title);
		builder.setView(container);
		builder.setPositiveButton(R.string.global_button_ok, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				int volume = seekBar.getProgress();
				player.setMetronomeVolume(volume);
				TGHaokePreferences.setMetronomeVolume(activity, volume);
				app.tuxguitar.editor.TGEditorManager.getInstance(context).updateSelection();
			}
		});
		builder.setNegativeButton(R.string.global_button_cancel, null);
		builder.show();
	}
}
