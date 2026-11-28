package com.paratn.professional.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.paratn.professional.R;
import com.paratn.professional.models.Message;
import com.paratn.professional.utils.FrenchDates;

import java.util.Objects;

/**
 * Bulles de chat. Deux types de vues :
 *  - TYPE_INCOMING : message du patient (gauche, fond blanc)
 *  - TYPE_OUTGOING : message du cabinet (droite, fond bleu, texte blanc)
 */
public class MessageAdapter extends ListAdapter<Message, RecyclerView.ViewHolder> {

    private static final int TYPE_INCOMING = 0;
    private static final int TYPE_OUTGOING = 1;

    public MessageAdapter() {
        super(DIFF);
    }

    private static final DiffUtil.ItemCallback<Message> DIFF = new DiffUtil.ItemCallback<Message>() {
        @Override
        public boolean areItemsTheSame(@NonNull Message a, @NonNull Message b) {
            return Objects.equals(a.getId(), b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Message a, @NonNull Message b) {
            return Objects.equals(a.getContent(), b.getContent())
                    && Objects.equals(a.getTimestamp(), b.getTimestamp())
                    && a.isRead() == b.isRead()
                    && a.isPending() == b.isPending();
        }
    };

    @Override
    public int getItemViewType(int position) {
        return getItem(position).isFromPatient() ? TYPE_INCOMING : TYPE_OUTGOING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_INCOMING) {
            return new MessageViewHolder(inflater.inflate(R.layout.item_message_incoming, parent, false));
        }
        return new MessageViewHolder(inflater.inflate(R.layout.item_message_outgoing, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message m = getItem(position);
        MessageViewHolder h = (MessageViewHolder) holder;
        h.tvText.setText(m.getContent());
        h.tvTime.setText(m.isPending() ? h.itemView.getContext().getString(R.string.chat_sending)
                : FrenchDates.chatTime(m.getTimestamp()));
        if (h.ivRead != null) {
            h.ivRead.setVisibility(m.isRead() && !m.isPending() ? View.VISIBLE : View.GONE);
        }
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final TextView tvText, tvTime;
        final ImageView ivRead; // null pour les messages entrants

        MessageViewHolder(@NonNull View v) {
            super(v);
            tvText = v.findViewById(R.id.tvMessageText);
            tvTime = v.findViewById(R.id.tvMessageTime);
            ivRead = v.findViewById(R.id.ivReadState);
        }
    }
}
