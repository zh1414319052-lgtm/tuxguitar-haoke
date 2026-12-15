package app.tuxguitar.android.view.dialog.chord;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class TGChordDiagramView extends View {

	public interface OnFretChangedListener {
		void onFretChanged(int stringIndex, int newFret);
	}

	private static final int VISIBLE_FRETS = 5;

	private int stringCount = 6;
	private int firstFret = 1;
	// Indexed by TGChord convention: 0 = 1st (highest) string .. stringCount-1 = lowest string
	private int[] frets = new int[] { 0, 1, 0, 2, 3, -1 };
	private OnFretChangedListener listener;

	private Paint linePaint;
	private Paint nutPaint;
	private Paint dotPaint;
	private Paint textPaint;
	private Paint markerPaint;

	private float gridLeft;
	private float gridTop;
	private float gridWidth;
	private float gridHeight;
	private float stringSpacing;
	private float fretSpacing;

	public TGChordDiagramView(Context context) {
		super(context);
		init();
	}

	public TGChordDiagramView(Context context, AttributeSet attrs) {
		super(context, attrs);
		init();
	}

	public TGChordDiagramView(Context context, AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		init();
	}

	private void init() {
		float density = getResources().getDisplayMetrics().density;

		linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		linePaint.setColor(Color.parseColor("#6B7280"));
		linePaint.setStrokeWidth(Math.max(1.5f, 1.5f * density));

		nutPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		nutPaint.setColor(Color.parseColor("#1F2937"));
		nutPaint.setStrokeWidth(Math.max(4f, 4f * density));

		dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		dotPaint.setColor(Color.parseColor("#2563EB"));
		dotPaint.setStyle(Paint.Style.FILL);

		textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		textPaint.setColor(Color.parseColor("#374151"));
		textPaint.setTextSize(13f * density);
		textPaint.setTextAlign(Paint.Align.CENTER);

		markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
		markerPaint.setColor(Color.parseColor("#1F2937"));
		markerPaint.setTextSize(14f * density);
		markerPaint.setFakeBoldText(true);
		markerPaint.setTextAlign(Paint.Align.CENTER);
	}

	public void setOnFretChangedListener(OnFretChangedListener listener) {
		this.listener = listener;
	}

	public void setChordData(int stringCount, int firstFret, int[] frets) {
		this.stringCount = Math.max(1, stringCount);
		this.firstFret = Math.max(1, firstFret);
		this.frets = new int[this.stringCount];
		for (int i = 0; i < this.stringCount; i++) {
			this.frets[i] = (frets != null && i < frets.length) ? frets[i] : -1;
		}
		invalidate();
	}

	@Override
	protected void onDraw(Canvas canvas) {
		super.onDraw(canvas);

		float density = getResources().getDisplayMetrics().density;
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			return;
		}

		float leftPad = 36f * density;
		float rightPad = 24f * density;
		float topPad = 30f * density;
		float bottomPad = 26f * density;

		gridWidth = Math.max(40f, w - leftPad - rightPad);
		gridHeight = Math.max(60f, h - topPad - bottomPad);
		gridLeft = leftPad;
		gridTop = topPad;
		stringSpacing = (stringCount > 1) ? (gridWidth / (stringCount - 1)) : gridWidth;
		fretSpacing = gridHeight / VISIBLE_FRETS;

		// Horizontal fret lines
		for (int f = 0; f <= VISIBLE_FRETS; f++) {
			float y = gridTop + f * fretSpacing;
			if (f == 0 && firstFret == 1) {
				canvas.drawLine(gridLeft, y, gridLeft + gridWidth, y, nutPaint);
			} else {
				canvas.drawLine(gridLeft, y, gridLeft + gridWidth, y, linePaint);
			}
		}

		// Vertical string lines (left = lowest string stringCount-1, right = 1st highest string index 0)
		for (int col = 0; col < stringCount; col++) {
			float x = gridLeft + col * stringSpacing;
			canvas.drawLine(x, gridTop, x, gridTop + gridHeight, linePaint);
		}

		// First fret indicator on left when > 1
		if (firstFret > 1) {
			textPaint.setTextAlign(Paint.Align.RIGHT);
			canvas.drawText(firstFret + "fr", gridLeft - 8f * density, gridTop + fretSpacing * 0.65f, textPaint);
			textPaint.setTextAlign(Paint.Align.CENTER);
		}

		// Draw markers (X / O), dots, and bottom string fret labels
		float dotRadius = Math.min(stringSpacing, fretSpacing) * 0.30f;
		for (int col = 0; col < stringCount; col++) {
			int stringIndex = stringCount - 1 - col; // col 0 -> lowest string
			int fret = frets[stringIndex];
			float x = gridLeft + col * stringSpacing;

			if (fret < 0) {
				canvas.drawText("X", x, gridTop - 9f * density, markerPaint);
			} else if (fret == 0) {
				canvas.drawText("O", x, gridTop - 9f * density, markerPaint);
			} else {
				int rel = fret - firstFret + 1;
				if (rel >= 1 && rel <= VISIBLE_FRETS) {
					float cy = gridTop + (rel - 0.5f) * fretSpacing;
					canvas.drawCircle(x, cy, dotRadius, dotPaint);
				}
			}

			String fretLabel = (fret < 0) ? "x" : String.valueOf(fret);
			canvas.drawText(fretLabel, x, gridTop + gridHeight + 18f * density, textPaint);
		}
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		if (event.getAction() == MotionEvent.ACTION_UP && listener != null && stringCount > 0 && gridHeight > 0) {
			float x = event.getX();
			float y = event.getY();
			int col = Math.round((x - gridLeft) / Math.max(1f, stringSpacing));
			col = Math.max(0, Math.min(stringCount - 1, col));
			int stringIndex = stringCount - 1 - col;

			if (y < gridTop) {
				// Tap top header toggles between Open (0) and Muted (-1)
				int current = frets[stringIndex];
				int next = (current == 0) ? -1 : 0;
				listener.onFretChanged(stringIndex, next);
				return true;
			} else if (y >= gridTop && y <= gridTop + gridHeight) {
				int rel = (int) Math.floor((y - gridTop) / Math.max(1f, fretSpacing)) + 1;
				rel = Math.max(1, Math.min(VISIBLE_FRETS, rel));
				int tappedFret = firstFret + rel - 1;
				int next = (frets[stringIndex] == tappedFret) ? 0 : tappedFret;
				listener.onFretChanged(stringIndex, next);
				return true;
			}
		}
		return true;
	}
}
