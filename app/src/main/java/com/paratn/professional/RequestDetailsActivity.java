package com.paratn.professional;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.data.RealtimeListener;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.AppointmentType;
import com.paratn.professional.models.InternalNote;
import com.paratn.professional.models.RequestStatus;
import com.paratn.professional.data.AppointmentRepository;
import com.paratn.professional.data.ConversationRepository;
import com.paratn.professional.data.RequestRepository;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FrenchDates;
import com.paratn.professional.utils.RequestTexts;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

import java.util.Calendar;
import java.util.Date;

/**
 * Détails d'une demande : informations, message, notes internes et décisions.
 * La demande est écoutée en temps réel : tout changement de statut (par vous, un collègue ou le
 * patient) met l'écran à jour sans action de votre part.
 */
public class RequestDetailsActivity extends AppCompatActivity {

    private final RequestRepository requestRepository = new RequestRepository();
    private final ConversationRepository conversationRepository = new ConversationRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();

    private String requestId;
    private AppointmentRequest current;
    private ListenerRegistration registration;
    private boolean viewedMarked = false;
    private boolean noteLoaded = false;
    private String savedNote = "";

    private View scrollDetails, layoutActionBar, layoutOtherActions, layoutAddress;
    private ProgressBar progress;
    private TextView tvError, tvStatusBadge, tvRequestId, tvReceivedAt, tvProposalBanner, tvPatientInitials,
            tvPatientName, tvPatientPhone, tvPatientEmail, tvService, tvDate, tvPeriod, tvType, tvAddress,
            tvPatientMessage, tvNoteMeta;
    private TextInputLayout tilNote;
    private TextInputEditText etNote;
    private MaterialButton btnCall, btnMessagePatient, btnSaveNote, btnMarkContacted, btnCloseRequest,
            btnAccept, btnPropose, btnRefuse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestId = getIntent().getStringExtra(Constants.EXTRA_REQUEST_ID);
        if (requestId == null || !SessionManager.get().isReady()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_request_details);
        UiUtils.setupTopBar(this, R.string.details_title);
        findViews();
        setupActions();
    }

    private void findViews() {
        scrollDetails = findViewById(R.id.scrollDetails);
        layoutActionBar = findViewById(R.id.layoutActionBar);
        layoutOtherActions = findViewById(R.id.layoutOtherActions);
        layoutAddress = findViewById(R.id.layoutAddress);
        progress = findViewById(R.id.progressDetails);
        tvError = findViewById(R.id.tvDetailsError);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvRequestId = findViewById(R.id.tvRequestId);
        tvReceivedAt = findViewById(R.id.tvReceivedAt);
        tvProposalBanner = findViewById(R.id.tvProposalBanner);
        tvPatientInitials = findViewById(R.id.tvPatientInitials);
        tvPatientName = findViewById(R.id.tvPatientName);
        tvPatientPhone = findViewById(R.id.tvPatientPhone);
        tvPatientEmail = findViewById(R.id.tvPatientEmail);
        tvService = findViewById(R.id.tvService);
        tvDate = findViewById(R.id.tvDate);
        tvPeriod = findViewById(R.id.tvPeriod);
        tvType = findViewById(R.id.tvType);
        tvAddress = findViewById(R.id.tvAddress);
        tvPatientMessage = findViewById(R.id.tvPatientMessage);
        tvNoteMeta = findViewById(R.id.tvNoteMeta);
        tilNote = findViewById(R.id.tilNote);
        etNote = findViewById(R.id.etNote);
        btnCall = findViewById(R.id.btnCall);
        btnMessagePatient = findViewById(R.id.btnMessagePatient);
        btnSaveNote = findViewById(R.id.btnSaveNote);
        btnMarkContacted = findViewById(R.id.btnMarkContacted);
        btnCloseRequest = findViewById(R.id.btnCloseRequest);
        btnAccept = findViewById(R.id.btnAccept);
        btnPropose = findViewById(R.id.btnPropose);
        btnRefuse = findViewById(R.id.btnRefuse);
    }

    private void setupActions() {
        btnCall.setOnClickListener(v -> {
            if (current != null) UiUtils.dial(this, current.getPatientPhone());
        });
        btnMessagePatient.setOnClickListener(v -> openChat());
        btnSaveNote.setOnClickListener(v -> saveNote(null));
        btnAccept.setOnClickListener(v -> confirmAccept());
        btnRefuse.setOnClickListener(v -> confirmRefuse());
        btnPropose.setOnClickListener(v -> pickProposedDate());
        btnMarkContacted.setOnClickListener(v -> changeStatus(RequestStatus.CONTACTED));
        btnCloseRequest.setOnClickListener(v -> confirmClose());
    }

    // ------------------------------------------------------------------ cycle de vie / données

    @Override
    protected void onStart() {
        super.onStart();
        registration = requestRepository.listenById(requestId, new RealtimeListener<AppointmentRequest>() {
            @Override
            public void onChanged(AppointmentRequest request, boolean fromCache) {
                current = request;
                progress.setVisibility(View.GONE);
                tvError.setVisibility(View.GONE);
                scrollDetails.setVisibility(View.VISIBLE);
                bind(request);

                // Première ouverture d'une demande NOUVELLE : elle devient VUE automatiquement.
                if (!viewedMarked && request.getStatus() == RequestStatus.NEW) {
                    viewedMarked = true;
                    requestRepository.changeStatus(request, RequestStatus.VIEWED, new RepositoryCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                        }

                        @Override
                        public void onError(String message) {
                            // Non bloquant : on consulte quand même la demande.
                        }
                    });
                }
                if (!noteLoaded) loadNote();
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                scrollDetails.setVisibility(View.GONE);
                layoutActionBar.setVisibility(View.GONE);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onStop() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        super.onStop();
    }

    private void loadNote() {
        noteLoaded = true;
        requestRepository.getInternalNote(requestId, new RepositoryCallback<InternalNote>() {
            @Override
            public void onSuccess(InternalNote note) {
                savedNote = note.getNote() == null ? "" : note.getNote();
                etNote.setText(savedNote);
                showNoteMeta(note.getUpdatedByName(), note.getUpdatedByRole(), note.getUpdatedAt());
            }

            @Override
            public void onError(String message) {
                noteLoaded = false;
                tilNote.setError(message);
            }
        });
    }

    private void showNoteMeta(String name, String role, Date when) {
        if (!Validators.isNotBlank(name)) {
            tvNoteMeta.setVisibility(View.GONE);
            return;
        }
        String roleLabel = "SECRETARIAT".equals(role) ? getString(R.string.role_secretariat_short)
                : getString(R.string.role_professional_short);
        tvNoteMeta.setText(getString(R.string.details_note_meta, name, roleLabel, FrenchDates.ago(when)));
        tvNoteMeta.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ affichage

    private static String dash(String s) {
        return Validators.isNotBlank(s) ? s : "—";
    }

    private void bind(AppointmentRequest r) {
        UiUtils.styleStatusBadge(tvStatusBadge, r.getStatus());
        tvRequestId.setText(r.getShortId());
        tvReceivedAt.setText(getString(R.string.details_received_at,
                FrenchDates.dateTime(r.getCreatedAt()), FrenchDates.ago(r.getCreatedAt())));

        tvPatientInitials.setText(UiUtils.initials(r.getPatientName()));
        tvPatientName.setText(r.getPatientName());
        tvPatientPhone.setText(dash(r.getPatientPhone()));
        tvPatientEmail.setText(dash(r.getPatientEmail()));

        tvService.setText(dash(r.getRequestedService()));
        tvDate.setText(FrenchDates.fullDate(r.getRequestedDate()));
        tvPeriod.setText(FrenchDates.period(r.getPreferredPeriod()));
        tvType.setText(r.getAppointmentType().getLabel());
        boolean home = r.getAppointmentType() == AppointmentType.HOME && Validators.isNotBlank(r.getPatientAddress());
        layoutAddress.setVisibility(home ? View.VISIBLE : View.GONE);
        tvAddress.setText(r.getPatientAddress());
        tvPatientMessage.setText(Validators.isNotBlank(r.getMessage()) ? "« " + r.getMessage().trim() + " »" : "—");

        String proposal = RequestTexts.proposalSummary(r);
        tvProposalBanner.setVisibility(proposal != null ? View.VISIBLE : View.GONE);
        tvProposalBanner.setText(proposal);

        boolean open = r.getStatus().isOpen();
        layoutActionBar.setVisibility(open ? View.VISIBLE : View.GONE);
        boolean patientAcceptedProposal = AppointmentRequest.PROPOSAL_ACCEPTED.equals(r.getProposalStatus());
        btnAccept.setText(patientAcceptedProposal ? R.string.action_confirm_proposed : R.string.action_accept);

        boolean canMarkContacted = r.getStatus() == RequestStatus.NEW || r.getStatus() == RequestStatus.VIEWED;
        boolean canClose = r.getStatus() != RequestStatus.CLOSED;
        btnMarkContacted.setVisibility(canMarkContacted ? View.VISIBLE : View.GONE);
        btnCloseRequest.setVisibility(canClose ? View.VISIBLE : View.GONE);
        layoutOtherActions.setVisibility(canMarkContacted || canClose ? View.VISIBLE : View.GONE);
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        MaterialButton[] buttons = {btnAccept, btnPropose, btnRefuse, btnSaveNote, btnMarkContacted, btnCloseRequest};
        for (MaterialButton b : buttons) b.setEnabled(!busy);
    }

    // ------------------------------------------------------------------ notes internes

    private boolean isNoteDirty() {
        String now = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        return !now.equals(savedNote.trim());
    }

    /** Enregistre la note si elle a changé, puis exécute "after" (peut être null). */
    private void saveNote(final Runnable after) {
        tilNote.setError(null);
        if (!isNoteDirty()) {
            if (after != null) after.run();
            else UiUtils.snack(scrollDetails, getString(R.string.details_note_unchanged));
            return;
        }
        final String text = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        if (text.length() > Constants.MAX_NOTE_LENGTH) {
            tilNote.setError(getString(R.string.error_note_too_long));
            return;
        }
        SessionManager s = SessionManager.get();
        setBusy(true);
        requestRepository.saveInternalNote(requestId, current.getProfessionalId(), text,
                s.getUid(), s.getDisplayName(), s.getSenderRole(), new RepositoryCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        setBusy(false);
                        savedNote = text;
                        showNoteMeta(SessionManager.get().getDisplayName(),
                                SessionManager.get().getSenderRole(), new Date());
                        if (after != null) after.run();
                        else UiUtils.snack(scrollDetails, getString(R.string.details_note_saved));
                    }

                    @Override
                    public void onError(String message) {
                        setBusy(false);
                        tilNote.setError(message);
                    }
                });
    }

    // ------------------------------------------------------------------ décisions

    private RepositoryCallback<Void> actionCallback(final int successMessage) {
        return new RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                setBusy(false);
                UiUtils.snack(scrollDetails, getString(successMessage));
                // Pas de rafraîchissement manuel : le listener temps réel met l'écran à jour.
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                UiUtils.snack(scrollDetails, message);
            }
        };
    }

    private void confirmAccept() {
        if (current == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_accept_title)
                .setMessage(R.string.confirm_accept_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_accept, (d, w) -> saveNote(() -> {
                    setBusy(true);
                    appointmentRepository.acceptRequest(requestId, SessionManager.get().getUid(),
                            actionCallback(R.string.msg_accepted));
                }))
                .show();
    }

    private void confirmRefuse() {
        if (current == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_refuse_title)
                .setMessage(R.string.confirm_refuse_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_refuse, (d, w) -> saveNote(() -> {
                    setBusy(true);
                    requestRepository.changeStatus(current, RequestStatus.REFUSED, actionCallback(R.string.msg_refused));
                }))
                .show();
    }

    private void confirmClose() {
        if (current == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_close_title)
                .setMessage(R.string.confirm_close_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.details_close_request, (d, w) -> changeStatus(RequestStatus.CLOSED))
                .show();
    }

    private void changeStatus(RequestStatus target) {
        if (current == null) return;
        setBusy(true);
        requestRepository.changeStatus(current, target, actionCallback(R.string.msg_status_updated));
    }

    /** Sélecteur date puis heure (boîtes de dialogue standard Android). */
    private void pickProposedDate() {
        if (current == null) return;
        Calendar now = Calendar.getInstance();
        DatePickerDialog dateDialog = new DatePickerDialog(this, (view, year, month, day) -> {
            TimePickerDialog timeDialog = new TimePickerDialog(this, (tp, hour, minute) -> {
                Calendar chosen = Calendar.getInstance();
                chosen.set(year, month, day, hour, minute, 0);
                chosen.set(Calendar.MILLISECOND, 0);
                confirmProposal(chosen.getTime());
            }, 9, 0, true);
            timeDialog.show();
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        dateDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dateDialog.show();
    }

    private void confirmProposal(final Date date) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_propose_title)
                .setMessage(getString(R.string.confirm_propose_message, FrenchDates.dateTime(date)))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_propose_send, (d, w) -> saveNote(() -> {
                    setBusy(true);
                    requestRepository.proposeNewDate(current, date, actionCallback(R.string.msg_proposed));
                }))
                .show();
    }

    private void openChat() {
        if (current == null) return;
        final AppointmentRequest r = current;
        conversationRepository.getOrCreateForRequest(r, new RepositoryCallback<String>() {
            @Override
            public void onSuccess(String conversationId) {
                Intent intent = new Intent(RequestDetailsActivity.this, ChatActivity.class);
                intent.putExtra(Constants.EXTRA_CONVERSATION_ID, conversationId);
                intent.putExtra(Constants.EXTRA_PATIENT_NAME, r.getPatientName());
                intent.putExtra(Constants.EXTRA_SUBTITLE, r.getRequestedService());
                startActivity(intent);
            }

            @Override
            public void onError(String message) {
                UiUtils.snack(scrollDetails, message);
            }
        });
    }
}
