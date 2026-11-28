package com.paratn.professional.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.paratn.professional.R;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.utils.FrenchDates;
import com.paratn.professional.utils.RequestTexts;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

import java.util.Objects;

/**
 * Affiche la liste des demandes. ListAdapter + DiffUtil compare l'ancienne et la nouvelle liste
 * et ne redessine que les cartes qui ont réellement changé (animations incluses).
 */
public class RequestAdapter extends ListAdapter<AppointmentRequest, RequestAdapter.RequestViewHolder> {

    /** Contrat : l'écran qui utilise cet adaptateur reçoit les clics des cartes. */
    public interface Listener {
        void onDetailsClicked(AppointmentRequest request);

        void onCallClicked(AppointmentRequest request);

        void onMessageClicked(AppointmentRequest request);
    }

    private final Listener listener;

    public RequestAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<AppointmentRequest> DIFF = new DiffUtil.ItemCallback<AppointmentRequest>() {
        @Override
        public boolean areItemsTheSame(@NonNull AppointmentRequest a, @NonNull AppointmentRequest b) {
            return Objects.equals(a.getId(), b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull AppointmentRequest a, @NonNull AppointmentRequest b) {
            return a.getStatus() == b.getStatus()
                    && Objects.equals(a.getPatientName(), b.getPatientName())
                    && Objects.equals(a.getRequestedService(), b.getRequestedService())
                    && Objects.equals(a.getRequestedDate(), b.getRequestedDate())
                    && Objects.equals(a.getMessage(), b.getMessage())
                    && Objects.equals(a.getProposalStatus(), b.getProposalStatus())
                    && Objects.equals(a.getProposedDate(), b.getProposedDate())
                    && Objects.equals(a.getCreatedAt(), b.getCreatedAt());
        }
    };

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false);
        return new RequestViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder h, int position) {
        final AppointmentRequest r = getItem(position);
        Context c = h.itemView.getContext();

        h.tvInitials.setText(UiUtils.initials(r.getPatientName()));
        h.tvPatientName.setText(r.getPatientName());
        h.tvTimeAgo.setText(FrenchDates.ago(r.getCreatedAt()));
        UiUtils.styleStatusBadge(h.tvStatus, r.getStatus());
        h.viewStripe.setBackgroundColor(UiUtils.statusAccentColor(c, r.getStatus()));

        h.tvService.setText(r.getRequestedService());
        h.tvType.setText(RequestTexts.location(r));
        h.tvDateTime.setText(RequestTexts.dateAndPeriod(r));

        if (Validators.isNotBlank(r.getMessage())) {
            h.tvMessage.setText("« " + r.getMessage().trim() + " »");
            h.tvMessage.setVisibility(View.VISIBLE);
        } else {
            h.tvMessage.setVisibility(View.GONE);
        }

        String proposal = RequestTexts.proposalSummary(r);
        if (proposal != null && r.getStatus().isOpen()) {
            h.tvProposalHint.setText(proposal);
            h.tvProposalHint.setVisibility(View.VISIBLE);
        } else {
            h.tvProposalHint.setVisibility(View.GONE);
        }

        h.btnDetails.setOnClickListener(v -> listener.onDetailsClicked(r));
        h.itemView.setOnClickListener(v -> listener.onDetailsClicked(r));
        h.btnCall.setOnClickListener(v -> listener.onCallClicked(r));
        h.btnMessage.setOnClickListener(v -> listener.onMessageClicked(r));
    }

    /** ViewHolder : garde les références des vues d'une carte pour éviter de rappeler findViewById. */
    static class RequestViewHolder extends RecyclerView.ViewHolder {
        final View viewStripe;
        final TextView tvInitials, tvPatientName, tvTimeAgo, tvStatus, tvService, tvType, tvDateTime,
                tvMessage, tvProposalHint;
        final ImageButton btnCall, btnMessage;
        final MaterialButton btnDetails;

        RequestViewHolder(@NonNull View v) {
            super(v);
            viewStripe = v.findViewById(R.id.viewStatusStripe);
            tvInitials = v.findViewById(R.id.tvInitials);
            tvPatientName = v.findViewById(R.id.tvPatientName);
            tvTimeAgo = v.findViewById(R.id.tvTimeAgo);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvService = v.findViewById(R.id.tvService);
            tvType = v.findViewById(R.id.tvAppointmentType);
            tvDateTime = v.findViewById(R.id.tvDateTime);
            tvMessage = v.findViewById(R.id.tvMessage);
            tvProposalHint = v.findViewById(R.id.tvProposalHint);
            btnCall = v.findViewById(R.id.btnCall);
            btnMessage = v.findViewById(R.id.btnMessage);
            btnDetails = v.findViewById(R.id.btnDetails);
        }
    }
}
