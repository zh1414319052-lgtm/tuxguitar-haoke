package app.tuxguitar.android.view.tablature;

import app.tuxguitar.ui.resource.UIImage;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.resource.UIPosition;
import app.tuxguitar.ui.resource.UIRectangle;

public class TGSongViewLayoutPainter {

	private TGSongViewController controller;
	private UIImage buffer;
	private UIPosition point;
	private boolean refreshBuffer;

	public TGSongViewLayoutPainter(TGSongViewController controller) {
		this.controller = controller;
	}

	public void dispose() {
		if( this.buffer != null && !this.buffer.isDisposed() ) {
			this.buffer.dispose();
			this.buffer = null;
		}
	}

	public void refreshBuffer() {
		this.refreshBuffer = true;
	}

	public void paint(UIPainter target, UIRectangle clientArea, float fromX, float fromY) {
		this.resizeBuffer(clientArea);
		this.updatePoint(fromX, fromY);

		if( this.refreshBuffer ) {
			this.refreshBuffer = false;

			UIPainter tgPainter = this.buffer.createPainter();
			this.paintArea(tgPainter, clientArea);
			this.paintLayout(tgPainter, clientArea);
			tgPainter.dispose();
		}
		target.drawImage(this.buffer, 0, 0);
	}

	private void paintLayout(UIPainter painter, UIRectangle area) {
		this.controller.getLayout().paint(painter, area, this.point.getX(), this.point.getY());
	}

	private void paintArea(UIPainter painter, UIRectangle area) {
		app.tuxguitar.ui.resource.UIColor bgColor = this.controller.getLayout().getResources().getBackgroundColor();
		if (bgColor != null && !bgColor.isDisposed()) {
			painter.setBackground(bgColor);
			painter.initPath(UIPainter.PATH_FILL);
			painter.addRectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight());
			painter.closePath();
		} else {
			app.tuxguitar.ui.resource.UIColorModel model = this.controller.getStyles().getBackgroundColor();
			app.tuxguitar.ui.resource.UIColor fallback = this.controller.getResourceFactory().createColor(
					model != null ? model : new app.tuxguitar.ui.resource.UIColorModel(244, 240, 232));
			try {
				painter.setBackground(fallback);
				painter.initPath(UIPainter.PATH_FILL);
				painter.addRectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight());
				painter.closePath();
			} finally {
				fallback.dispose();
			}
		}
	}

	private void updatePoint(float x, float y) {
		if( this.point == null || this.point.getX() != x || this.point.getY() != y ) {
			this.point = new UIPosition(x, y);
			this.refreshBuffer();
		}
	}

	private void resizeBuffer(UIRectangle area) {
		if( this.buffer == null || this.buffer.isDisposed() || this.buffer.getWidth() != area.getWidth() || this.buffer.getHeight() != area.getHeight() ) {
			this.dispose();
			this.buffer = this.controller.getResourceFactory().createImage(area.getWidth(), area.getHeight());
			this.refreshBuffer();
		}
	}
}
