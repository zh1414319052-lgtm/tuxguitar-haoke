package app.tuxguitar.android.view.tablature;

import app.tuxguitar.graphics.control.TGLayoutStyles;
import app.tuxguitar.ui.resource.UIColorModel;
import app.tuxguitar.ui.resource.UIFontModel;

public class TGSongViewStyles extends TGLayoutStyles {

	private boolean darkCanvas;

	public TGSongViewStyles() {
		this.setBufferEnabled(false);

		this.setTrackSpacing(5);
		this.setFirstTrackSpacing(15);
		this.setFirstMeasureSpacing(5);

		this.setStringSpacing( 10 );
		this.setScoreLineSpacing( 8 );

		this.setMinBufferSeparator(20);
		this.setMinTopSpacing(10);
		this.setMinScoreTabSpacing( 5 );

		this.setFirstNoteSpacing(10f);
		this.setMeasureLeftSpacing(15f);
		this.setMeasureRightSpacing(15f);
		this.setClefSpacing(30f);
		this.setKeySignatureSpacing(15f);
		this.setTimeSignatureSpacing(15f);

		this.setChordFretIndexSpacing(8);
		this.setChordStringSpacing(5);
		this.setChordFretSpacing(6);
		this.setChordNoteSize(4);
		this.setChordLineWidth(0);
		this.setRepeatEndingSpacing(20);
		this.setTextSpacing(15);
		this.setMarkerSpacing(15);
		this.setLoopMarkerSpacing(5);
		this.setDivisionTypeSpacing(10);
		this.setPickStrokeSpacing(8);
		this.setBendSpacing(8);
		this.setEffectSpacing(8);

		this.setLineWidths(new float[] {0, 1, 2, 3, 4, 5});
		this.setDurationWidths(new float[] {30f, 25f, 21f, 20f,19f,18f});

		this.setDefaultFont( new UIFontModel("sans-serif", 8, false , false ) );
		this.setNoteFont( new UIFontModel("sans-serif", 9 , true ,false )  );
		this.setLyricFont( new UIFontModel("sans-serif", 8 , false , false )  );
		this.setTextFont( new UIFontModel("sans-serif", 8 , false , false )  );
		this.setMarkerFont( new UIFontModel("sans-serif", 8 , false , false )  );
		this.setGraceFont( new UIFontModel("sans-serif", 6 , false , false )  );
		this.setChordFont( new UIFontModel("sans-serif", 8 , false , false )  );
		this.setChordFretFont( new UIFontModel("sans-serif", 8 , false , false )  );
		this.applyPalette(false);
	}

	public boolean isDarkCanvas() {
		return this.darkCanvas;
	}

	public void applyPalette(boolean darkCanvas) {
		this.darkCanvas = darkCanvas;
		if (darkCanvas) {
			// Night Eye-Care Dark Score Canvas
			this.setForegroundColor(new UIColorModel(232, 228, 220));
			this.setBackgroundColor(new UIColorModel(30, 33, 39));
			this.setBackgroundColorPlaying(new UIColorModel(52, 46, 36));
			this.setLineColor(new UIColorModel(88, 96, 108));
			this.setLineColorInvalid(new UIColorModel(240, 113, 103));
			this.setScoreNoteColor(new UIColorModel(225, 220, 210));
			this.setTabNoteColor(new UIColorModel(245, 239, 228));
			this.setPlayNoteColor(new UIColorModel(212, 158, 68));
			this.setSelectionColor(new UIColorModel(45, 106, 79));
			this.setLoopSMarkerColor(new UIColorModel(52, 211, 153));
			this.setLoopEMarkerColor(new UIColorModel(240, 113, 103));
			this.setMeasureNumberColor(new UIColorModel(212, 158, 68));
		} else {
			// Style D: Acoustic Luthier Craft Warm Spruce Paper (#F4F0E8)
			this.setForegroundColor(new UIColorModel(31, 27, 24));
			this.setBackgroundColor(new UIColorModel(244, 240, 232));
			this.setBackgroundColorPlaying(new UIColorModel(241, 227, 198));
			this.setLineColor(new UIColorModel(154, 145, 132));
			this.setLineColorInvalid(new UIColorModel(194, 65, 53));
			this.setScoreNoteColor(new UIColorModel(31, 27, 24));
			this.setTabNoteColor(new UIColorModel(31, 27, 24));
			this.setPlayNoteColor(new UIColorModel(184, 126, 36));
			this.setSelectionColor(new UIColorModel(45, 106, 79));
			this.setLoopSMarkerColor(new UIColorModel(45, 106, 79));
			this.setLoopEMarkerColor(new UIColorModel(194, 65, 53));
			this.setMeasureNumberColor(new UIColorModel(166, 61, 47));
		}
	}
}
