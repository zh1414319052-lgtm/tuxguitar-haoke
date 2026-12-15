package app.tuxguitar.android.view.dialog.chord;

import java.util.HashMap;
import java.util.Map;

public final class TGChordPresets {

	public static final String[] ROOTS = new String[] {
			"C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
	};

	public static final String[] QUALITIES = new String[] {
			"", "m", "7", "maj7", "m7", "5", "sus2", "sus4", "add9", "dim"
	};

	// Frets stored in low-to-high display order [6th(E), 5th(A), 4th(D), 3rd(G), 2nd(B), 1st(e)]
	// -1 means muted (X). Converted to TGChord index (0=1st high string .. 5=6th low string) when returned.
	private static final Map<String, int[]> OPEN_VOICINGS = new HashMap<String, int[]>();

	static {
		// C
		OPEN_VOICINGS.put("C",     new int[] { -1, 3, 2, 0, 1, 0 });
		OPEN_VOICINGS.put("C7",    new int[] { -1, 3, 2, 3, 1, 0 });
		OPEN_VOICINGS.put("Cmaj7", new int[] { -1, 3, 2, 0, 0, 0 });
		OPEN_VOICINGS.put("Cadd9", new int[] { -1, 3, 2, 0, 3, 0 });
		OPEN_VOICINGS.put("Csus2", new int[] { -1, 3, 0, 0, 1, 0 });
		OPEN_VOICINGS.put("Csus4", new int[] { -1, 3, 3, 0, 1, 1 });
		// D
		OPEN_VOICINGS.put("D",     new int[] { -1, -1, 0, 2, 3, 2 });
		OPEN_VOICINGS.put("Dm",    new int[] { -1, -1, 0, 2, 3, 1 });
		OPEN_VOICINGS.put("D7",    new int[] { -1, -1, 0, 2, 1, 2 });
		OPEN_VOICINGS.put("Dmaj7", new int[] { -1, -1, 0, 2, 2, 2 });
		OPEN_VOICINGS.put("Dm7",   new int[] { -1, -1, 0, 2, 1, 1 });
		OPEN_VOICINGS.put("Dsus2", new int[] { -1, -1, 0, 2, 3, 0 });
		OPEN_VOICINGS.put("Dsus4", new int[] { -1, -1, 0, 2, 3, 3 });
		OPEN_VOICINGS.put("Dadd9", new int[] { -1, -1, 0, 2, 3, 0 });
		OPEN_VOICINGS.put("Ddim",  new int[] { -1, -1, 0, 1, 3, 1 });
		// E
		OPEN_VOICINGS.put("E",     new int[] { 0, 2, 2, 1, 0, 0 });
		OPEN_VOICINGS.put("Em",    new int[] { 0, 2, 2, 0, 0, 0 });
		OPEN_VOICINGS.put("E7",    new int[] { 0, 2, 0, 1, 0, 0 });
		OPEN_VOICINGS.put("Emaj7", new int[] { 0, 2, 1, 1, 0, 0 });
		OPEN_VOICINGS.put("Em7",   new int[] { 0, 2, 0, 0, 0, 0 });
		OPEN_VOICINGS.put("E5",    new int[] { 0, 2, 2, -1, -1, -1 });
		OPEN_VOICINGS.put("Esus4", new int[] { 0, 2, 2, 2, 0, 0 });
		OPEN_VOICINGS.put("Eadd9", new int[] { 0, 2, 4, 1, 0, 0 });
		// F
		OPEN_VOICINGS.put("F",     new int[] { 1, 3, 3, 2, 1, 1 });
		OPEN_VOICINGS.put("Fmaj7", new int[] { -1, -1, 3, 2, 1, 0 });
		// G
		OPEN_VOICINGS.put("G",     new int[] { 3, 2, 0, 0, 0, 3 });
		OPEN_VOICINGS.put("G7",    new int[] { 3, 2, 0, 0, 0, 1 });
		OPEN_VOICINGS.put("Gmaj7", new int[] { 3, 2, 0, 0, 0, 2 });
		OPEN_VOICINGS.put("Gadd9", new int[] { 3, 2, 0, 2, 0, 3 });
		OPEN_VOICINGS.put("Gsus4", new int[] { 3, 3, 0, 0, 1, 3 });
		// A
		OPEN_VOICINGS.put("A",     new int[] { -1, 0, 2, 2, 2, 0 });
		OPEN_VOICINGS.put("Am",    new int[] { -1, 0, 2, 2, 1, 0 });
		OPEN_VOICINGS.put("A7",    new int[] { -1, 0, 2, 0, 2, 0 });
		OPEN_VOICINGS.put("Amaj7", new int[] { -1, 0, 2, 1, 2, 0 });
		OPEN_VOICINGS.put("Am7",   new int[] { -1, 0, 2, 0, 1, 0 });
		OPEN_VOICINGS.put("A5",    new int[] { -1, 0, 2, 2, -1, -1 });
		OPEN_VOICINGS.put("Asus2", new int[] { -1, 0, 2, 2, 0, 0 });
		OPEN_VOICINGS.put("Asus4", new int[] { -1, 0, 2, 2, 3, 0 });
		OPEN_VOICINGS.put("Aadd9", new int[] { -1, 0, 2, 4, 2, 0 });
		// B
		OPEN_VOICINGS.put("B7",    new int[] { -1, 2, 1, 2, 0, 2 });
	}

	private TGChordPresets() {
	}

	public static String buildChordName(int rootIndex, int qualityIndex) {
		String root = ROOTS[Math.max(0, Math.min(ROOTS.length - 1, rootIndex))];
		String quality = QUALITIES[Math.max(0, Math.min(QUALITIES.length - 1, qualityIndex))];
		return root + quality;
	}

	/**
	 * Returns fret values indexed by TGChord string index (0 = 1st highest string, stringCount-1 = lowest string).
	 */
	public static int[] getVoicingForTrack(int rootIndex, int qualityIndex, int stringCount) {
		int[] lowToHigh = resolveSixStringLowToHigh(rootIndex, qualityIndex);
		int[] result = new int[stringCount];
		for (int i = 0; i < stringCount; i++) {
			result[i] = -1;
		}
		int copyCount = Math.min(stringCount, lowToHigh.length);
		for (int i = 0; i < copyCount; i++) {
			// i=0 is 1st string (highest) -> lowToHigh[5]
			result[i] = lowToHigh[lowToHigh.length - 1 - i];
		}
		return result;
	}

	private static int[] resolveSixStringLowToHigh(int rootIndex, int qualityIndex) {
		String name = buildChordName(rootIndex, qualityIndex);
		int[] open = OPEN_VOICINGS.get(name);
		if (open != null) {
			return open.clone();
		}
		String quality = QUALITIES[Math.max(0, Math.min(QUALITIES.length - 1, qualityIndex))];
		// Semitone offset from E (index 4 in ROOTS: C=0, C#=1, D=2, Eb=3, E=4, F=5, F#=6, G=7, Ab=8, A=9, Bb=10, B=11)
		int eOffset = (rootIndex - 4 + 12) % 12;
		int aOffset = (rootIndex - 9 + 12) % 12;

		boolean preferAShape = (aOffset >= 1 && aOffset <= 6);
		if ("sus2".equals(quality) || "add9".equals(quality)) {
			preferAShape = true;
		}

		int[] shape;
		int shift;
		if (preferAShape) {
			shift = (aOffset == 0 ? 12 : aOffset);
			if ("m".equals(quality)) {
				shape = new int[] { -1, 0, 2, 2, 1, 0 };
			} else if ("7".equals(quality)) {
				shape = new int[] { -1, 0, 2, 0, 2, 0 };
			} else if ("maj7".equals(quality)) {
				shape = new int[] { -1, 0, 2, 1, 2, 0 };
			} else if ("m7".equals(quality)) {
				shape = new int[] { -1, 0, 2, 0, 1, 0 };
			} else if ("5".equals(quality)) {
				shape = new int[] { -1, 0, 2, 2, -1, -1 };
			} else if ("sus2".equals(quality)) {
				shape = new int[] { -1, 0, 2, 2, 0, 0 };
			} else if ("sus4".equals(quality)) {
				shape = new int[] { -1, 0, 2, 2, 3, 0 };
			} else if ("add9".equals(quality)) {
				shape = new int[] { -1, 0, 2, 4, 2, 0 };
			} else if ("dim".equals(quality)) {
				shape = new int[] { -1, 0, 1, 2, 1, -1 };
			} else {
				shape = new int[] { -1, 0, 2, 2, 2, 0 };
			}
		} else {
			shift = (eOffset == 0 ? 12 : eOffset);
			if ("m".equals(quality)) {
				shape = new int[] { 0, 2, 2, 0, 0, 0 };
			} else if ("7".equals(quality)) {
				shape = new int[] { 0, 2, 0, 1, 0, 0 };
			} else if ("maj7".equals(quality)) {
				shape = new int[] { 0, 2, 1, 1, 0, 0 };
			} else if ("m7".equals(quality)) {
				shape = new int[] { 0, 2, 0, 0, 0, 0 };
			} else if ("5".equals(quality)) {
				shape = new int[] { 0, 2, 2, -1, -1, -1 };
			} else if ("sus4".equals(quality)) {
				shape = new int[] { 0, 2, 2, 2, 0, 0 };
			} else if ("dim".equals(quality)) {
				shape = new int[] { 0, 1, 2, 0, -1, -1 };
			} else {
				shape = new int[] { 0, 2, 2, 1, 0, 0 };
			}
		}

		int[] shifted = new int[6];
		for (int i = 0; i < 6; i++) {
			shifted[i] = (shape[i] < 0) ? -1 : (shape[i] + shift);
		}
		return shifted;
	}

	public static int computeFirstFret(int[] frets) {
		int minPositive = Integer.MAX_VALUE;
		int maxFret = 0;
		for (int fret : frets) {
			if (fret > 0) {
				if (fret < minPositive) {
					minPositive = fret;
				}
				if (fret > maxFret) {
					maxFret = fret;
				}
			}
		}
		if (minPositive == Integer.MAX_VALUE || maxFret <= 5) {
			return 1;
		}
		return minPositive;
	}
}
