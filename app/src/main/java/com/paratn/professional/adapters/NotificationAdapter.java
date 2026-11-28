package com.paratn.professional.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.paratn.professional.R;
import com.paratn.professional.models.AppNotification;
import com.paratn.professional.utils.FrenchDates;

import java.util.Objects;

/** Liste des notifications internes (cloche). */
public class NotificationAdapter extends ListAdapter<AppNotification, NotificationAdapter.NotifViewHolder> {

    public NotificationAdapter() {
        super(DIFF);
    }

    private static final DiffUtil.ItemCallback<AppNotification> DIFF = new DiffUtil.ItemCallback<AppNotification>() {
        @Override
        public boolean areItemsTheSame(@NonNull AppNotification a, @NonNull AppNotification b) {
            return Objects.equals(a.getId(), b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull AppNotification a, @NonNull AppNotification b) {
            return a.isRead() == b.isRead() && Objects.equals(a.getTitle(), b.getTitle())
                    && Objects.equals(a.getBody(), b.getBody());
        }
    };

    @NonNull
    @Override
    public NotifViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new NotifViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull NotifViewHolder h, int position) {
        AppNotification n = getItem(position);
        h.tvTitle.setText(n.getTitle());
        h.tvBody.setText(n.getBody());
        h.tvTime.setText(FrenchDates.ago(n.getCreatedAt()));
        h.viewUnread.setVisibility(n.isRead() ? View.INVISIBLE : View.VISIBLE);
    }

    static class NotifViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvBody, tvTime;
        final View viewUnread;

        NotifViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvNotifTitle);
            tvBody = v.findViewById(R.id.tvNotifBody);
            tvTime = v.findViewById(R.id.tvNotifTime);
            viewUnread = v.findViewById(R.id.viewNotifUnread);
        }
    }
}
