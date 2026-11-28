package com.paratn.professional.utils;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.snackbar.Snackbar;
import com.paratn.professional.R;
import com.paratn.professional.models.RequestStatus;

import java.util.Locale;

/** Petites fonctions d'interface réutilisées par plusieurs écrans. */
public final class UiUtils {

    private UiUtils() {
    }

    public static int dp(Context c, int dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    /** "Mohamed Ali Ben Salem" -> "MB" (première lettre du prénom + première lettre du dernier mot). */
    public static String initials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase(Locale.FRENCH);
    }

    public static int statusFillColor(Context c, RequestStatus s) {
        switch (s) {
            case NEW:
                return ContextCompat.getColor(c, R.color.status_new_fill);
            case VIEWED:
                return ContextCompat.getColor(c, R.color.status_viewed_fill);
            case CONTACTED:
                return ContextCompat.getColor(c, R.color.status_contacted_fill);
            case ACCEPTED:
                return ContextCompat.getColor(c, R.color.status_accepted_fill);
            default:
                return ContextCompat.getColor(c, R.color.status_declined_fill);
        }
    }

    public static int statusTextColor(Context c, RequestStatus s) {
        switch (s) {
            case NEW:
                return ContextCompat.getColor(c, R.color.status_new_text);
            case VIEWED:
                return ContextCompat.getColor(c, R.color.status_viewed_text);
            case CONTACTED:
                return ContextCompat.getColor(c, R.color.status_contacted_text);
            case ACCEPTED:
                return ContextCompat.getColor(c, R.color.status_accepted_text);
            default:
                return ContextCompat.getColor(c, R.color.status_declined_text);
        }
    }

    public static int statusAccentColor(Context c, RequestStatus s) {
        switch (s) {
            case NEW:
                return ContextCompat.getColor(c, R.color.status_new_accent);
            case VIEWED:
                return ContextCompat.getColor(c, R.color.status_viewed_accent);
            case CONTACTED:
                return ContextCompat.getColor(c, R.color.status_contacted_accent);
            case ACCEPTED:
                return ContextCompat.getColor(c, R.color.status_accepted_accent);
            default:
                return ContextCompat.getColor(c, R.color.status_declined_accent);
        }
    }

    /** Badge "pilule" avec point coloré, comme dans DESIGN.md (Badges de statut). */
    public static void styleStatusBadge(TextView badge, RequestStatus status) {
        Context c = badge.getContext();
        int fill = statusFillColor(c, status);
        int text = statusTextColor(c, status);

        GradientDrawable pill = new GradientDrawable();
        pill.setColor(fill);
        pill.setCornerRadius(dp(c, 20));
        pill.setStroke(dp(c, 1), text);
        badge.setBackground(pill);

        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(text);
        dot.setSize(dp(c, 8), dp(c, 8));
        badge.setCompoundDrawablesWithIntrinsicBounds(dot, null, null, null);
        badge.setCompoundDrawablePadding(dp(c, 6));

        badge.setText(status.getLabel().toUpperCase(Locale.FRENCH));
        badge.setTextColor(text);
    }

    /**
     * Avatar = initiales (toujours) + photo par-dessus si l'URL est valide et se charge.
     */
    public static void bindAvatar(TextView initialsView, ShapeableImageView image, String name, String url) {
        initialsView.setText(initials(name));
        initialsView.setVisibility(View.VISIBLE);
        image.setVisibility(View.GONE);
        if (Validators.isHttpsUrl(url)) {
            final ShapeableImageView target = image;
            final TextView initialsTarget = initialsView;
            ImageLoader.load(url, target, new ImageLoader.Result() {
                @Override
                public void onLoaded() {
                    target.setVisibility(View.VISIBLE);
                    initialsTarget.setVisibility(View.GONE);
                }

                @Override
                public void onFailed() {
                    target.setVisibility(View.GONE);
                    initialsTarget.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    public static void snack(View anchor, String message) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).show();
    }

    public static void toast(Context c, String message) {
        Toast.makeText(c, message, Toast.LENGTH_LONG).show();
    }

    /** Ouvre le composeur téléphonique (ACTION_DIAL ne demande aucune permission). */
    public static void dial(Context context, String phone) {
        if (!Validators.isNotBlank(phone)) {
            toast(context, context.getString(R.string.error_no_phone));
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone.trim())));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast(context, context.getString(R.string.error_no_dialer));
        }
    }

    public static void setVisible(View v, boolean visible) {
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** Évite un import inutile de ImageView dans les appelants. */
    public static void clearImage(ImageView v) {
        v.setImageDrawable(null);
    }

    /** Configure la barre incluse (view_top_bar.xml) : titre + flèche retour qui ferme l'écran. */
    public static void setupTopBar(final Activity activity, int titleRes) {
        TextView title = activity.findViewById(R.id.tvTopBarTitle);
        title.setText(titleRes);
        activity.findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activity.finish();
            }
        });
    }
}
