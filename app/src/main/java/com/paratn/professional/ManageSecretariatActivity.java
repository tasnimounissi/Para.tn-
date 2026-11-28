package com.paratn.professional;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.paratn.professional.adapters.TeamAdapter;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.SecretaryMember;
import com.paratn.professional.data.SecretariatRepository;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

import java.util.List;

/**
 * "Gérer mon secrétariat" : le professionnel autorise ou retire des secrétaires.
 * Réservé au rôle PROFESSIONAL (vérifié ici ET par les règles Firestore).
 */
public class ManageSecretariatActivity extends AppCompatActivity implements TeamAdapter.OnRemoveClick {

    private final SecretariatRepository repository = new SecretariatRepository();
    private TeamAdapter adapter;
    private ProgressBar progress;
    private View tvEmpty, rootView;
    private String professionalId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.get();
        if (!session.isReady() || !session.canManageSecretariat()) {
            finish();
            return;
        }
        professionalId = session.getActingProfessionalId();
        setContentView(R.layout.activity_manage_secretariat);
        UiUtils.setupTopBar(this, R.string.profile_manage_team);

        rootView = findViewById(R.id.rvTeam);
        progress = findViewById(R.id.progressTeam);
        tvEmpty = findViewById(R.id.tvTeamEmpty);
        RecyclerView rv = findViewById(R.id.rvTeam);
        adapter = new TeamAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnAddSecretary).setOnClickListener(v -> showAddDialog());
        loadTeam();
    }

    private void loadTeam() {
        progress.setVisibility(View.VISIBLE);
        repository.listTeam(professionalId, new RepositoryCallback<List<SecretaryMember>>() {
            @Override
            public void onSuccess(List<SecretaryMember> members) {
                progress.setVisibility(View.GONE);
                adapter.submitList(members);
                tvEmpty.setVisibility(members.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                UiUtils.snack(rootView, message);
            }
        });
    }

    private void showAddDialog() {
        final View content = getLayoutInflater().inflate(R.layout.dialog_email_input, null);
        final TextInputEditText input = content.findViewById(R.id.etDialogEmail);
        final TextInputLayout til = content.findViewById(R.id.tilDialogEmail);

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.team_add)
                .setMessage(R.string.team_add_message)
                .setView(content)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.team_authorize, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = input.getText() == null ? "" : input.getText().toString().trim();
            if (!Validators.isValidEmail(email)) {
                til.setError(getString(R.string.error_invalid_email));
                return;
            }
            dialog.dismiss();
            authorizeByEmail(email);
        });
    }

    private void authorizeByEmail(String email) {
        progress.setVisibility(View.VISIBLE);
        repository.findByEmail(email, new RepositoryCallback<SecretaryMember>() {
            @Override
            public void onSuccess(SecretaryMember secretary) {
                repository.authorize(SessionManager.get().getActingProfessional(), secretary,
                        new RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                UiUtils.snack(rootView, getString(R.string.team_added));
                                loadTeam();
                            }

                            @Override
                            public void onError(String message) {
                                progress.setVisibility(View.GONE);
                                UiUtils.snack(rootView, message);
                            }
                        });
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                UiUtils.snack(rootView, message);
            }
        });
    }

    @Override
    public void onRemoveClicked(final SecretaryMember member) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.team_remove)
                .setMessage(getString(R.string.team_remove_message, member.getFullName()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.team_remove, (d, w) -> {
                    progress.setVisibility(View.VISIBLE);
                    repository.revoke(professionalId, member.getId(), new RepositoryCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            loadTeam();
                        }

                        @Override
                        public void onError(String message) {
                            progress.setVisibility(View.GONE);
                            UiUtils.snack(rootView, message);
                        }
                    });
                })
                .show();
    }
}
