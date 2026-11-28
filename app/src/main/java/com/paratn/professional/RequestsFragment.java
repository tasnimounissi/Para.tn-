package com.paratn.professional;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.adapters.RequestAdapter;
import com.paratn.professional.data.RealtimeListener;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.AppNotification;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.Professional;
import com.paratn.professional.models.RequestStatus;
import com.paratn.professional.data.ConversationRepository;
import com.paratn.professional.data.NotificationRepository;
import com.paratn.professional.data.RequestRepository;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Onglet "Demandes" : liste temps réel des demandes du cabinet, avec puces de filtre par statut,
 * recherche locale, compteurs et états (chargement / vide / erreur).
 */
public class RequestsFragment extends Fragment implements RequestAdapter.Listener {

    private final RequestRepository requestRepository = new RequestRepository();
    private final NotificationRepository notificationRepository = new NotificationRepository();
    private final ConversationRepository conversationRepository = new ConversationRepository();

    private RequestAdapter adapter;
    private ListenerRegistration requestsRegistration;
    private ListenerRegistration notificationsRegistration;

    private RecyclerView rvRequests;
    private ProgressBar progress;
    private View layoutEmpty, layoutError, notificationDot;
    private TextView tvEmptyTitle, tvEmptyMessage, tvErrorMessage, tvSyncStatus;
    private TextView tvStatNew, tvStatConfirmed, tvStatPending;
    private ChipGroup chipGroup;
    private Chip chipAll, chipNew, chipViewed, chipContacted, chipAccepted, chipRefused, chipClosed;

    /** Toutes les demandes reçues du serveur (non filtrées). */
    private List<AppointmentRequest> allRequests = new ArrayList<>();
    /** Statut sélectionné ; null = "Toutes". */
    private RequestStatus activeFilter = null;
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_requests, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvRequests = view.findViewById(R.id.rvRequests);
        progress = view.findViewById(R.id.progressRequests);
        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        layoutError = view.findViewById(R.id.layoutError);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        tvErrorMessage = view.findViewById(R.id.tvErrorMessage);
        tvSyncStatus = view.findViewById(R.id.tvSyncStatus);
        tvStatNew = view.findViewById(R.id.tvStatNew);
        tvStatConfirmed = view.findViewById(R.id.tvStatConfirmed);
        tvStatPending = view.findViewById(R.id.tvStatPending);
        notificationDot = view.findViewById(R.id.notificationDot);
        chipGroup = view.findViewById(R.id.chipGroupFilters);
        chipAll = view.findViewById(R.id.chipAll);
        chipNew = view.findViewById(R.id.chipNew);
        chipViewed = view.findViewById(R.id.chipViewed);
        chipContacted = view.findViewById(R.id.chipContacted);
        chipAccepted = view.findViewById(R.id.chipAccepted);
        chipRefused = view.findViewById(R.id.chipRefused);
        chipClosed = view.findViewById(R.id.chipClosed);

        bindHeader(view);

        adapter = new RequestAdapter(this);
        rvRequests.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRequests.setAdapter(adapter);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int id = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            activeFilter = statusForChip(id);
            applyFilters();
        });

        ((EditText) view.findViewById(R.id.etSearch)).addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s.toString().trim().toLowerCase(Locale.FRENCH);
                applyFilters();
            }
        });

        view.findViewById(R.id.btnRetry).setOnClickListener(v -> startListening());
        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        view.findViewById(R.id.avatarContainer).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).selectProfileTab();
        });

        startListening();
        listenNotifications();
    }

    private void bindHeader(View root) {
        SessionManager session = SessionManager.get();
        Professional pro = session.getActingProfessional();
        if (pro == null) return;

        String context = pro.getFullName();
        if (!pro.getSpecialty().isEmpty()) context += " — " + pro.getSpecialty();
        if (!pro.getCabinetName().isEmpty()) context += ", " + pro.getCabinetName();
        if (session.isSecretariat()) context = getString(R.string.context_secretariat) + " · " + context;
        ((TextView) root.findViewById(R.id.tvContext)).setText(context);

        ((TextView) root.findViewById(R.id.tvSubtitle)).setText(
                getString(R.string.requests_subtitle, pro.getCabinetName()));

        String avatarName = session.getDisplayName();
        String avatarUrl = session.isProfessional() ? pro.getProfileImageUrl() : null;
        UiUtils.bindAvatar((TextView) root.findViewById(R.id.tvAvatarInitials),
                (ShapeableImageView) root.findViewById(R.id.ivAvatar), avatarName, avatarUrl);
    }

    // ------------------------------------------------------------------ données

    private void startListening() {
        stopRequestsListener();
        showLoading();
        String proId = SessionManager.get().getActingProfessionalId();
        requestsRegistration = requestRepository.listenForProfessional(proId,
                new RealtimeListener<List<AppointmentRequest>>() {
                    @Override
                    public void onChanged(List<AppointmentRequest> data, boolean fromCache) {
                        if (!isAdded()) return;
                        allRequests = data;
                        updateSyncStatus(fromCache);
                        applyFilters();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        showError(message);
                    }
                });
    }

    private void listenNotifications() {
        String proId = SessionManager.get().getActingProfessionalId();
        notificationsRegistration = notificationRepository.listenForProfessional(proId,
                new RealtimeListener<List<AppNotification>>() {
                    @Override
                    public void onChanged(List<AppNotification> data, boolean fromCache) {
                        if (!isAdded()) return;
                        boolean unread = false;
                        for (AppNotification n : data) {
                            if (!n.isRead()) {
                                unread = true;
                                break;
                            }
                        }
                        UiUtils.setVisible(notificationDot, unread);
                    }

                    @Override
                    public void onError(String message) {
                        // La cloche est secondaire : on ignore silencieusement.
                    }
                });
    }

    private void stopRequestsListener() {
        if (requestsRegistration != null) {
            requestsRegistration.remove();
            requestsRegistration = null;
        }
    }

    // ------------------------------------------------------------------ filtrage

    private RequestStatus statusForChip(int chipId) {
        if (chipId == R.id.chipNew) return RequestStatus.NEW;
        if (chipId == R.id.chipViewed) return RequestStatus.VIEWED;
        if (chipId == R.id.chipContacted) return RequestStatus.CONTACTED;
        if (chipId == R.id.chipAccepted) return RequestStatus.ACCEPTED;
        if (chipId == R.id.chipRefused) return RequestStatus.REFUSED;
        if (chipId == R.id.chipClosed) return RequestStatus.CLOSED;
        return null;
    }

    private void applyFilters() {
        if (!isAdded()) return;
        updateCountsAndChips();

        List<AppointmentRequest> filtered = new ArrayList<>();
        for (AppointmentRequest r : allRequests) {
            boolean statusOk = activeFilter == null || r.getStatus() == activeFilter;
            if (statusOk && matchesQuery(r)) filtered.add(r);
        }
        adapter.submitList(filtered);

        if (allRequests.isEmpty()) {
            showEmpty(getString(R.string.requests_empty_message));
        } else if (filtered.isEmpty()) {
            showEmpty(getString(R.string.requests_empty_filter));
        } else {
            showList();
        }
    }

    private boolean matchesQuery(AppointmentRequest r) {
        if (searchQuery.isEmpty()) return true;
        String haystack = (r.getPatientName() + " " + r.getRequestedService() + " " + r.getPatientPhone())
                .toLowerCase(Locale.FRENCH);
        return haystack.contains(searchQuery);
    }

    private void updateCountsAndChips() {
        int nNew = 0, nViewed = 0, nContacted = 0, nAccepted = 0, nRefused = 0, nClosed = 0;
        for (AppointmentRequest r : allRequests) {
            switch (r.getStatus()) {
                case NEW:
                    nNew++;
                    break;
                case VIEWED:
                    nViewed++;
                    break;
                case CONTACTED:
                    nContacted++;
                    break;
                case ACCEPTED:
                    nAccepted++;
                    break;
                case REFUSED:
                    nRefused++;
                    break;
                case CLOSED:
                    nClosed++;
                    break;
            }
        }
        chipAll.setText(getString(R.string.filter_count_format, getString(R.string.filter_all), allRequests.size()));
        chipNew.setText(getString(R.string.filter_count_format, getString(R.string.filter_new), nNew));
        chipViewed.setText(getString(R.string.filter_count_format, getString(R.string.filter_viewed), nViewed));
        chipContacted.setText(getString(R.string.filter_count_format, getString(R.string.filter_contacted), nContacted));
        chipAccepted.setText(getString(R.string.filter_count_format, getString(R.string.filter_accepted), nAccepted));
        chipRefused.setText(getString(R.string.filter_count_format, getString(R.string.filter_refused), nRefused));
        chipClosed.setText(getString(R.string.filter_count_format, getString(R.string.filter_closed), nClosed));

        tvStatNew.setText(String.valueOf(nNew));
        tvStatConfirmed.setText(String.valueOf(nAccepted));
        tvStatPending.setText(String.valueOf(nViewed + nContacted));
    }

    // ------------------------------------------------------------------ états d'affichage

    private void showLoading() {
        progress.setVisibility(View.VISIBLE);
        rvRequests.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
    }

    private void showList() {
        progress.setVisibility(View.GONE);
        rvRequests.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
    }

    private void showEmpty(String message) {
        progress.setVisibility(View.GONE);
        rvRequests.setVisibility(View.GONE);
        layoutError.setVisibility(View.GONE);
        tvEmptyMessage.setText(message);
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    private void showError(String message) {
        progress.setVisibility(View.GONE);
        rvRequests.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        tvErrorMessage.setText(message);
        layoutError.setVisibility(View.VISIBLE);
    }

    private void updateSyncStatus(boolean fromCache) {
        tvSyncStatus.setText(fromCache ? R.string.sync_offline : R.string.sync_live);
    }

    // ------------------------------------------------------------------ actions des cartes

    @Override
    public void onDetailsClicked(AppointmentRequest request) {
        Intent intent = new Intent(requireContext(), RequestDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_REQUEST_ID, request.getId());
        startActivity(intent);
    }

    @Override
    public void onCallClicked(AppointmentRequest request) {
        UiUtils.dial(requireContext(), request.getPatientPhone());
    }

    @Override
    public void onMessageClicked(final AppointmentRequest request) {
        conversationRepository.getOrCreateForRequest(request, new RepositoryCallback<String>() {
            @Override
            public void onSuccess(String conversationId) {
                if (!isAdded()) return;
                Intent intent = new Intent(requireContext(), ChatActivity.class);
                intent.putExtra(Constants.EXTRA_CONVERSATION_ID, conversationId);
                intent.putExtra(Constants.EXTRA_PATIENT_NAME, request.getPatientName());
                intent.putExtra(Constants.EXTRA_SUBTITLE, request.getRequestedService());
                startActivity(intent);
            }

            @Override
            public void onError(String message) {
                if (isAdded()) UiUtils.toast(requireContext(), message);
            }
        });
    }

    @Override
    public void onDestroyView() {
        // Très important : sinon l'écouteur Firestore continue (consommation de données + fuite mémoire).
        stopRequestsListener();
        if (notificationsRegistration != null) {
            notificationsRegistration.remove();
            notificationsRegistration = null;
        }
        super.onDestroyView();
    }
}
