package com.nexvary.smartcleaner;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import java.util.Locale;

public final class UiPolish {
    private UiPolish() {}

    public static void decorate(final Activity activity) {
        activity.getWindow().setStatusBarColor(activity.getColor(R.color.bg));
        activity.getWindow().setNavigationBarColor(activity.getColor(R.color.bg));

        final View rootView = activity.findViewById(android.R.id.content);
        if (!(rootView instanceof ViewGroup)) return;
        final ViewGroup content = (ViewGroup) rootView;

        final boolean arabic = "ar".equals(Locale.getDefault().getLanguage());
        content.setLayoutDirection(arabic ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        styleTree(content, arabic);

        if (!(activity instanceof LockActivity)) {
            installSafeBackButton(activity, content, arabic);
        }
    }

    private static void styleTree(View view, boolean arabic) {
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            text.setTextDirection(arabic ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
            if (arabic) {
                text.setGravity((text.getGravity() & Gravity.VERTICAL_GRAVITY_MASK) | Gravity.RIGHT);
            }
        }

        if (view instanceof Button) {
            Button button = (Button) view;
            button.setAllCaps(false);
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            button.setTextColor(button.getResources().getColor(R.color.white, null));
            button.setTextSize(14);
            button.setMinHeight(dp(view, 50));
            button.setGravity((arabic ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
            button.setPadding(dp(view, 16), dp(view, 7), dp(view, 16), dp(view, 7));
            button.setCompoundDrawablePadding(dp(view, 14));
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleTree(group.getChildAt(i), arabic);
            }
        }
    }

    private static void installSafeBackButton(final Activity activity, final ViewGroup content, boolean arabic) {
        final int buttonSize = dp(content, 46);
        final FrameLayout holder = new FrameLayout(activity);
        final FrameLayout.LayoutParams holderParams = new FrameLayout.LayoutParams(
                buttonSize, buttonSize,
                (arabic ? Gravity.END : Gravity.START) | Gravity.TOP
        );
        holderParams.setMargins(dp(content, 14), dp(content, 36), dp(content, 14), 0);

        ImageButton back = new ImageButton(activity);
        back.setImageResource(R.drawable.ic_back_silver);
        back.setBackgroundResource(R.drawable.bg_back_button);
        back.setContentDescription(activity.getString(R.string.back));
        back.setPadding(dp(content, 11), dp(content, 11), dp(content, 11), dp(content, 11));
        back.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { activity.onBackPressed(); }
        });
        holder.addView(back, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content.addView(holder, holderParams);

        final View page = content.getChildCount() > 1 ? content.getChildAt(0) : null;
        final int originalLeft = page != null ? page.getPaddingLeft() : 0;
        final int originalTop = page != null ? page.getPaddingTop() : 0;
        final int originalRight = page != null ? page.getPaddingRight() : 0;
        final int originalBottom = page != null ? page.getPaddingBottom() : 0;

        if (page != null && page != holder) {
            page.setPadding(originalLeft, originalTop + dp(page, 84),
                    originalRight, originalBottom + dp(page, 36));
        }

        content.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int safeTop = Math.max(dp(content, 28), insets.getSystemWindowInsetTop());
                int safeBottom = Math.max(dp(content, 16), insets.getSystemWindowInsetBottom());

                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) holder.getLayoutParams();
                lp.topMargin = safeTop + dp(content, 8);
                holder.setLayoutParams(lp);

                if (page != null && page != holder) {
                    page.setPadding(
                            originalLeft,
                            originalTop + safeTop + dp(page, 60),
                            originalRight,
                            originalBottom + safeBottom + dp(page, 28)
                    );
                }
                return insets;
            }
        });
        content.requestApplyInsets();
    }

    private static int dp(View view, int value) {
        return (int) (value * view.getResources().getDisplayMetrics().density + 0.5f);
    }
}
