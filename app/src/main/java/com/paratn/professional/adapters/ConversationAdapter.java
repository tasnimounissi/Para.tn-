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
import com.paratn.professional.models.Conversation;
import com.paratn.professional.utils.FrenchDates;
import com.paratn.professional.utils.UiUtils;

import java.util.Objects;

/** Liste des conversations (onglet Messagerie). */
public class ConversationAdapter extends ListAdapter<Conversation, ConversationAdapter.ConvViewHolder> {

    /** Contrat : l'écran reçoit le clic sur une conversation. */
    public interface OnConversationClick {
        void onConversationClicked(Conversation conversation);
    }

    private final OnConversationClick listener;

    public ConversationAdapter(OnConversationClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Conversation> DIFF = new DiffUtil.ItemCallback<Conversation>() {
        @Override
        public boolean areItemsTheSame(@NonNull Conversation a, @NonNull Conversation b) {
            return Objects.equals(a.getId(), b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Conversation a, @NonNull Conversation b) {
            return Objects.equals(a.getLastMessage(), b.getLastMessage())
                    && Objects.equals(a.getLastMessageAt(), b.getLastMessageAt())
                    && a.getUnreadForProfessional() == b.getUnreadForProfessional()
                    && Objects.equals(a.getPatientName(), b.getPatientName());
        }
    };

    @NonNull
    @Override
    public ConvViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ConvViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ConvViewHolder h, int position) {
        final Conversation c = getItem(position);
        h.tvInitials.setText(UiUtils.initials(c.getPatientName()));
        h.tvName.setText(c.getPatientName());
        String last = c.getLastMessage();
        h.tvLast.setText(last == null || last.isEmpty() ? h.itemView.getContext().getString(R.string.conversation_no_message) : last);
        h.tvTime.setText(FrenchDates.ago(c.getLastMessageAt()));
        if (c.getUnreadForProfessional() > 0) {
            h.tvUnread.setText(String.valueOf(c.getUnreadForProfessional()));
            h.tvUnread.setVisibility(View.VISIBLE);
        } else {
            h.tvUnread.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> listener.onConversationClicked(c));
    }

    static class ConvViewHolder extends RecyclerView.ViewHolder {
        final TextView tvInitials, tvName, tvLast, tvTime, tvUnread;

        ConvViewHolder(@NonNull View v) {
            super(v);
            tvInitials = v.findViewById(R.id.tvConvInitials);
            tvName = v.findViewById(R.id.tvConvName);
            tvLast = v.findViewById(R.id.tvConvLastMessage);
            tvTime = v.findViewById(R.id.tvConvTime);
            tvUnread = v.findViewById(R.id.tvConvUnread);
        }
    }
}
