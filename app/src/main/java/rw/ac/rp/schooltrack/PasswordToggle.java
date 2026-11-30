package rw.ac.rp.schooltrack;

import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;

/** Adds a tappable eye icon to a password field. */
public final class PasswordToggle {
    private PasswordToggle() {}

    public static void attach(EditText field) {
        if (!(field.getParent() instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) field.getParent();
        int index = parent.indexOfChild(field);
        ViewGroup.LayoutParams originalParams = field.getLayoutParams();
        int left = field.getPaddingLeft(), top = field.getPaddingTop(), bottom = field.getPaddingBottom();
        parent.removeView(field);

        FrameLayout frame = new FrameLayout(field.getContext());
        parent.addView(frame, index, originalParams);
        FrameLayout.LayoutParams inputParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        field.setPadding(left, top, dp(field, 54), bottom);
        frame.addView(field, inputParams);

        ImageButton eye = new ImageButton(field.getContext());
        eye.setBackgroundResource(android.R.color.transparent);
        eye.setScaleType(ImageButton.ScaleType.CENTER_INSIDE);
        eye.setPadding(dp(field, 12), dp(field, 12), dp(field, 12), dp(field, 12));
        FrameLayout.LayoutParams eyeParams = new FrameLayout.LayoutParams(dp(field, 48),
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END | Gravity.CENTER_VERTICAL);
        frame.addView(eye, eyeParams);
        final boolean[] visible = {false};
        setIcon(eye, false);
        eye.setOnClickListener(v -> {
            int cursor = field.getSelectionStart();
            visible[0] = !visible[0];
            field.setTransformationMethod(visible[0]
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            setIcon(eye, visible[0]);
            if (cursor >= 0) field.setSelection(Math.min(cursor, field.length()));
        });
    }

    private static void setIcon(ImageButton button, boolean visible) {
        int id = visible ? R.drawable.ic_visibility_off : R.drawable.ic_visibility;
        android.graphics.drawable.Drawable icon = AppCompatResources.getDrawable(button.getContext(), id);
        if (icon != null) button.setImageDrawable(DrawableCompat.wrap(icon.mutate()));
        button.setContentDescription(visible ? "Hide password" : "Show password");
    }

    private static int dp(EditText field, int value) {
        return (int) (value * field.getResources().getDisplayMetrics().density + 0.5f);
    }
}
