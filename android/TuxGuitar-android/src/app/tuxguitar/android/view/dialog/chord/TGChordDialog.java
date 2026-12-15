package app.tuxguitar.android.view.dialog.chord;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import app.tuxguitar.android.R;
import app.tuxguitar.android.view.dialog.fragment.TGModalFragment;
import app.tuxguitar.android.view.tablature.TGCaret;
import app.tuxguitar.android.view.tablature.TGSongViewController;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.document.TGDocumentManager;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.note.TGInsertChordAction;
import app.tuxguitar.editor.action.note.TGRemoveChordAction;
import app.tuxguitar.graphics.control.TGLayout;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGChord;
import app.tuxguitar.song.models.TGTrack;

public class TGChordDialog extends TGModalFragment {

	private Spinner rootSpinner;
	private Spinner qualitySpinner;
	private EditText nameEdit;
	private TextView firstFretText;
	private Button firstFretMinus;
	private Button firstFretPlus;
	private TGChordDiagramView diagramView;
	private CheckBox diagramOnlyCheck;

	private int stringCount = 6;
	private int firstFret = 1;
	private int[] frets = new int[6];
	private boolean initializingSpinners = true;

	public TGChordDialog() {
		super(R.layout.view_chord_dialog);
	}

	@Override
	public void onPostCreate(Bundle savedInstanceState) {
		this.createActionBar(true, false, R.string.chord_dlg_title);
	}

	@Override
	public void onResume() {
		super.onResume();
		this.createActionBar(true, false, R.string.chord_dlg_title);
	}

	@Override
	public void onCreateOptionsMenu(Menu menu, MenuInflater menuInflater) {
		menuInflater.inflate(R.menu.menu_modal_fragment_ok_clean, menu);
		menu.findItem(R.id.action_ok).setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
			public boolean onMenuItemClick(MenuItem item) {
				TGChordDialog.this.doInsertChord();
				TGChordDialog.this.close();
				return true;
			}
		});
		menu.findItem(R.id.action_clean).setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
			public boolean onMenuItemClick(MenuItem item) {
				TGChordDialog.this.doRemoveChord();
				TGChordDialog.this.close();
				return true;
			}
		});
	}

	@SuppressLint("InflateParams")
	@Override
	public void onPostInflateView() {
		View root = this.getView();
		this.rootSpinner = (Spinner) root.findViewById(R.id.chord_dlg_root_spinner);
		this.qualitySpinner = (Spinner) root.findViewById(R.id.chord_dlg_quality_spinner);
		this.nameEdit = (EditText) root.findViewById(R.id.chord_dlg_name_value);
		this.firstFretText = (TextView) root.findViewById(R.id.chord_dlg_first_fret_value);
		this.firstFretMinus = (Button) root.findViewById(R.id.chord_dlg_first_fret_minus);
		this.firstFretPlus = (Button) root.findViewById(R.id.chord_dlg_first_fret_plus);
		this.diagramView = (TGChordDiagramView) root.findViewById(R.id.chord_dlg_diagram);
		this.diagramOnlyCheck = (CheckBox) root.findViewById(R.id.chord_dlg_diagram_only);

		TGTrack track = this.getTrack();
		this.stringCount = (track != null && track.stringCount() > 0) ? track.stringCount() : 6;
		this.frets = new int[this.stringCount];

		ArrayAdapter<String> rootAdapter = new ArrayAdapter<String>(
				getActivity(), R.layout.item_luthier_spinner, TGChordPresets.ROOTS);
		rootAdapter.setDropDownViewResource(R.layout.item_luthier_spinner_dropdown);
		this.rootSpinner.setAdapter(rootAdapter);

		String[] qualityLabels = new String[TGChordPresets.QUALITIES.length];
		for (int i = 0; i < TGChordPresets.QUALITIES.length; i++) {
			qualityLabels[i] = TGChordPresets.QUALITIES[i].isEmpty()
					? getString(R.string.chord_dlg_quality_major)
					: TGChordPresets.QUALITIES[i];
		}
		ArrayAdapter<String> qualityAdapter = new ArrayAdapter<String>(
				getActivity(), R.layout.item_luthier_spinner, qualityLabels);
		qualityAdapter.setDropDownViewResource(R.layout.item_luthier_spinner_dropdown);
		this.qualitySpinner.setAdapter(qualityAdapter);

		this.initializingSpinners = true;
		TGBeat beat = this.getBeat();
		TGChord existing = (beat != null) ? beat.getChord() : null;
		if (existing != null) {
			this.firstFret = Math.max(1, existing.getFirstFret());
			for (int i = 0; i < this.stringCount; i++) {
				this.frets[i] = (i < existing.countStrings()) ? existing.getFretValue(i) : -1;
			}
			this.nameEdit.setText(existing.getName() != null ? existing.getName() : "");
		} else {
			applyPreset(0, 0);
		}
		refreshDiagram();

		AdapterView.OnItemSelectedListener presetListener = new AdapterView.OnItemSelectedListener() {
			@Override
			public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
				if (initializingSpinners) {
					return;
				}
				applyPreset(rootSpinner.getSelectedItemPosition(), qualitySpinner.getSelectedItemPosition());
				refreshDiagram();
			}

			@Override
			public void onNothingSelected(AdapterView<?> parent) {
			}
		};
		this.rootSpinner.setOnItemSelectedListener(presetListener);
		this.qualitySpinner.setOnItemSelectedListener(presetListener);
		root.post(new Runnable() {
			@Override
			public void run() {
				initializingSpinners = false;
			}
		});

		this.firstFretMinus.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (firstFret > 1) {
					firstFret--;
					refreshDiagram();
				}
			}
		});
		this.firstFretPlus.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (firstFret < 20) {
					firstFret++;
					refreshDiagram();
				}
			}
		});

		this.diagramView.setOnFretChangedListener(new TGChordDiagramView.OnFretChangedListener() {
			@Override
			public void onFretChanged(int stringIndex, int newFret) {
				if (stringIndex >= 0 && stringIndex < frets.length) {
					frets[stringIndex] = newFret;
					refreshDiagram();
				}
			}
		});
	}

	private void applyPreset(int rootIndex, int qualityIndex) {
		this.frets = TGChordPresets.getVoicingForTrack(rootIndex, qualityIndex, this.stringCount);
		this.firstFret = TGChordPresets.computeFirstFret(this.frets);
		this.nameEdit.setText(TGChordPresets.buildChordName(rootIndex, qualityIndex));
	}

	private void refreshDiagram() {
		this.firstFretText.setText(String.valueOf(this.firstFret));
		this.diagramView.setChordData(this.stringCount, this.firstFret, this.frets);
	}

	public void doInsertChord() {
		TGBeat beat = this.getBeat();
		TGTrack track = this.getTrack();
		if (beat == null || track == null) {
			return;
		}
		TGChord chord = TGDocumentManager.getInstance(findContext()).getSongManager().getFactory().newChord(this.stringCount);
		String name = this.nameEdit.getText().toString().trim();
		chord.setName(name);
		chord.setFirstFret(this.firstFret);
		for (int i = 0; i < this.stringCount; i++) {
			chord.addFretValue(i, this.frets[i]);
		}

		TGSongViewController songViewController = TGSongViewController.getInstance(findContext());
		TGLayout layout = songViewController.getLayout();
		if (layout != null && (layout.getStyle() & (TGLayout.DISPLAY_CHORD_NAME | TGLayout.DISPLAY_CHORD_DIAGRAM)) == 0) {
			layout.setStyle(layout.getStyle() | TGLayout.DISPLAY_CHORD_NAME | TGLayout.DISPLAY_CHORD_DIAGRAM);
		}
		TGCaret caret = songViewController.getCaret();
		TGActionProcessor processor = new TGActionProcessor(findContext(), TGInsertChordAction.NAME);
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK, track);
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT, beat);
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_VOICE, caret.getSelectedVoice());
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_CHORD, chord);
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_VELOCITY, Integer.valueOf(caret.getVelocity()));
		processor.setAttribute(TGInsertChordAction.ATTRIBUTE_CHORD_INSERT_DIAGRAM_ONLY, Boolean.valueOf(this.diagramOnlyCheck.isChecked()));
		processor.process();
	}

	public void doRemoveChord() {
		TGBeat beat = this.getBeat();
		if (beat == null) {
			return;
		}
		TGActionProcessor processor = new TGActionProcessor(findContext(), TGRemoveChordAction.NAME);
		processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT, beat);
		processor.process();
	}

	private TGBeat getBeat() {
		TGBeat beat = getAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT);
		if (beat == null) {
			beat = TGSongViewController.getInstance(findContext()).getCaret().getSelectedBeat();
		}
		return beat;
	}

	private TGTrack getTrack() {
		TGTrack track = getAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK);
		if (track == null) {
			track = TGSongViewController.getInstance(findContext()).getCaret().getTrack();
		}
		return track;
	}
}
