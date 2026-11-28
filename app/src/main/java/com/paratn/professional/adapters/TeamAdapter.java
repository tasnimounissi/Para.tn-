package com.paratn.professional.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.paratn.professional.R;
import com.paratn.professional.models.SecretaryMember;
import com.paratn.professional.utils.UiUtils;

import java.util.Objects;

/** Liste des secrétaires autorisés (écran "Gérer mon secrétariat"). */
public class TeamAdapter extends ListAdapter<SecretaryMember, TeamAdapter.TeamViewHolder> {

    /** Contrat : l'écran reçoit le clic sur « Retirer ». */
    public interface OnRemoveClick {
        void onRemoveClicked(SecretaryMember member);
    }

    private final OnRemoveClick listener;

    public TeamAdapter(OnRemoveClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<SecretaryMember> DIFF = new DiffUtil.ItemCallback<SecretaryMember>() {
        @Override
        public boolean areItemsTheSame(@NonNull SecretaryMember a, @NonNull SecretaryMember b) {
            return Objects.equals(a.getId(), b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull SecretaryMember a, @NonNull SecretaryMember b) {
            return Objects.equals(a.getFullName(), b.getFullName()) && Objects.equals(a.getEmail(), b.getEmail());
        }
    };

    @NonNull
    @Override
    public TeamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new TeamViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_team_member, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TeamViewHolder h, int position) {
        final SecretaryMember m = getItem(position);
        h.tvInitials.setText(UiUtils.initials(m.getFullName()));
        h.tvName.setText(m.getFullName());
        h.tvEmail.setText(m.getEmail());
        h.btnRemove.setOnClickListener(v -> listener.onRemoveClicked(m));
    }

    static class TeamViewHolder extends RecyclerView.ViewHolder {
        final TextView tvInitials, tvName, tvEmail;
        final ImageButton btnRemove;

        TeamViewHolder(@NonNull View v) {
            super(v);
            tvInitials = v.findViewById(R.id.tvMemberInitials);
            tvName = v.findViewById(R.id.tvMemberName);
            tvEmail = v.findViewById(R.id.tvMemberEmail);
            btnRemove = v.findViewById(R.id.btnRemove);
        }
    }
}
