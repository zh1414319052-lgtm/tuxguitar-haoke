package app.tuxguitar.android.view.util;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Interruptible, reduced-motion-aware micro-interactions for Style D (Acoustic Luthier Craft).
 */
public final class TGLuthierMotion {

	private static final long PRESS_DOWN_MS = 80L;
	private static final long PRESS_UP_MS = 130L;
	private static final long PANEL_DURATION_MS = 210L;
	private static final float PRESS_SCALE = 0.95f;

	private TGLuthierMotion() {
	}

	public static boolean areAnimationsEnabled() {
		try {
			return ValueAnimator.areAnimatorsEnabled();
		} catch (Throwable ignored) {
			return true;
		}
	}

	public static void attachPressScale(final View view) {
		if (view == null) {
			return;
		}
		view.setOnTouchListener(new View.OnTouchListener() {
			@Override
			public boolean onTouch(View v, MotionEvent event) {
				if (!areAnimationsEnabled()) {
					return false;
				}
				int action = event.getActionMasked();
				if (action == MotionEvent.ACTION_DOWN) {
					v.animate().cancel();
					v.animate()
							.scaleX(PRESS_SCALE)
							.scaleY(PRESS_SCALE)
							.setDuration(PRESS_DOWN_MS)
							.setInterpolator(new DecelerateInterpolator())
							.start();
				} else if (action == MotionEvent.ACTION_UP
						|| action == MotionEvent.ACTION_CANCEL
						|| action == MotionEvent.ACTION_OUTSIDE) {
					v.animate().cancel();
					v.animate()
							.scaleX(1f)
							.scaleY(1f)
							.setDuration(PRESS_UP_MS)
							.setInterpolator(new DecelerateInterpolator())
							.start();
				}
				return false;
			}
		});
	}

	public static void animateSlideFromBottom(final View view, final boolean show) {
		if (view == null) {
			return;
		}
		view.animate().cancel();
		if (!areAnimationsEnabled()) {
			view.setTranslationY(0f);
			view.setAlpha(1f);
			view.setVisibility(show ? View.VISIBLE : View.GONE);
			return;
		}
		float fallbackShift = 180f * view.getResources().getDisplayMetrics().density;
		float shift = view.getHeight() > 0 ? view.getHeight() : fallbackShift;
		if (show) {
			if (view.getVisibility() != View.VISIBLE) {
				view.setTranslationY(shift);
				view.setAlpha(0f);
				view.setVisibility(View.VISIBLE);
			}
			view.animate()
					.translationY(0f)
					.alpha(1f)
					.setDuration(PANEL_DURATION_MS)
					.setInterpolator(new DecelerateInterpolator())
					.setListener(null)
					.start();
		} else {
			if (view.getVisibility() != View.VISIBLE) {
				return;
			}
			view.animate()
					.translationY(shift)
					.alpha(0f)
					.setDuration(PANEL_DURATION_MS)
					.setInterpolator(new DecelerateInterpolator())
					.setListener(new AnimatorListenerAdapter() {
						private boolean cancelled;

						@Override
						public void onAnimationCancel(Animator animation) {
							cancelled = true;
						}

						@Override
						public void onAnimationEnd(Animator animation) {
							if (!cancelled) {
								view.setVisibility(View.GONE);
								view.setTranslationY(0f);
								view.setAlpha(1f);
							}
						}
					})
					.start();
		}
	}

	public static void animateTopBarVisibility(final View view, final boolean show) {
		if (view == null) {
			return;
		}
		view.animate().cancel();
		if (!areAnimationsEnabled()) {
			view.setTranslationY(0f);
			view.setAlpha(1f);
			view.setVisibility(show ? View.VISIBLE : View.GONE);
			return;
		}
		float shift = view.getHeight() > 0 ? -view.getHeight() : (-72f * view.getResources().getDisplayMetrics().density);
		if (show) {
			if (view.getVisibility() != View.VISIBLE) {
				view.setTranslationY(shift * 0.4f);
				view.setAlpha(0f);
				view.setVisibility(View.VISIBLE);
			}
			view.animate()
					.translationY(0f)
					.alpha(1f)
					.setDuration(PANEL_DURATION_MS)
					.setInterpolator(new DecelerateInterpolator())
					.setListener(null)
					.start();
		} else {
			if (view.getVisibility() != View.VISIBLE) {
				return;
			}
			view.animate()
					.translationY(shift * 0.4f)
					.alpha(0f)
					.setDuration(180L)
					.setInterpolator(new DecelerateInterpolator())
					.setListener(new AnimatorListenerAdapter() {
						private boolean cancelled;

						@Override
						public void onAnimationCancel(Animator animation) {
							cancelled = true;
						}

						@Override
						public void onAnimationEnd(Animator animation) {
							if (!cancelled) {
								view.setVisibility(View.GONE);
								view.setTranslationY(0f);
								view.setAlpha(1f);
							}
						}
					})
					.start();
		}
	}
}
