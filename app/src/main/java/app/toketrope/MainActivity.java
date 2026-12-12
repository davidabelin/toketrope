package app.toketrope;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

/** One screen: the wordmark, the button, and a line saying what happened last. */
public final class MainActivity extends Activity {

    private TapStore store;
    private View button;
    private View ring;
    private TextView state;
    private TextView detail;

    private long shownConfirmationAt;
    private final Runnable onStoreChanged = this::render;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        store = new TapStore(this);
        button = findViewById(R.id.toke);
        ring = findViewById(R.id.ring);
        state = findViewById(R.id.state);
        detail = findViewById(R.id.detail);

        TapStore.Confirmed last = store.last();
        shownConfirmationAt = last == null ? 0 : last.at;

        button.setOnClickListener(v -> toke());
    }

    @Override
    protected void onResume() {
        super.onResume();
        TapStore.addListener(onStoreChanged);
        if (store.pending() > 0) SyncWorker.enqueue(this);
        render();
    }

    @Override
    protected void onPause() {
        TapStore.removeListener(onStoreChanged);
        super.onPause();
    }

    private void toke() {
        button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        Toketrope.record(this);
        sweep(0.35f, 1.12f, 450);
        render();
    }

    private void render() {
        int pending = store.pending();
        String error = store.error();
        TapStore.Confirmed last = store.last();

        if (pending > 0) {
            state.setText(error == null ? R.string.state_saving : R.string.state_retrying);
            detail.setText(error == null
                    ? (pending == 1 ? getString(R.string.detail_one_queued) : getString(R.string.detail_queued, pending))
                    : error);
        } else if (last != null) {
            state.setText(R.string.state_recorded);
            detail.setText(Labels.confirmed(last));
            if (last.at != shownConfirmationAt) {
                shownConfirmationAt = last.at;
                confirmed();
            }
        } else {
            state.setText(R.string.state_ready);
            detail.setText(R.string.detail_none);
        }
    }

    private void confirmed() {
        button.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        sweep(0.9f, 1.28f, 700);
    }

    /** A thin ring expands out from the button edge and fades: the only motion on the screen. */
    private void sweep(float peakAlpha, float scale, long durationMs) {
        ring.animate().cancel();
        ring.setAlpha(peakAlpha);
        ring.setScaleX(1f);
        ring.setScaleY(1f);
        ring.setVisibility(View.VISIBLE);
        ObjectAnimator sx = ObjectAnimator.ofFloat(ring, View.SCALE_X, 1f, scale);
        ObjectAnimator sy = ObjectAnimator.ofFloat(ring, View.SCALE_Y, 1f, scale);
        ObjectAnimator fade = ObjectAnimator.ofFloat(ring, View.ALPHA, peakAlpha, 0f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy, fade);
        set.setDuration(durationMs);
        set.setInterpolator(new DecelerateInterpolator(1.6f));
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                ring.setVisibility(View.INVISIBLE);
            }
        });
        set.start();
    }
}
