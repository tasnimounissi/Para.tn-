package com.paratn.professional;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.paratn.professional.ParaApplication;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.AccountRole;
import com.paratn.professional.data.AuthRepository;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

/**
 * Écran de connexion (premier écran de l'application).
 * Flux : saisie -> validation -> Firebase Auth -> résolution du rôle (Firestore) -> MainActivity.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin;
    private ProgressBar progress;
    private TextView tvError;

    private AuthRepository authRepository;
    private boolean resolving;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progressLogin);
        tvError = findViewById(R.id.tvLoginError);
        TextView tvForgot = findViewById(R.id.tvForgotPassword);

        if (!ParaApplication.isFirebaseConfigured()) {
            // google-services.json absent : on explique au lieu de planter.
            findViewById(R.id.tvConfigWarning).setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);
            tvForgot.setEnabled(false);
            return;
        }

        authRepository = new AuthRepository();

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvForgot.setOnClickListener(v -> showForgotPasswordDialog());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Déjà connecté (session Firebase conservée) : on saute directement à l'application.
        if (authRepository != null && authRepository.isSignedIn() && !resolving) {
            resolveAccountAndOpen();
        }
    }

    private void attemptLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);
        tvError.setVisibility(View.GONE);

        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        boolean valid = true;
        if (!Validators.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_empty_password));
            valid = false;
        }
        if (!valid) return;

        setLoading(true);
        authRepository.signIn(email, password, new RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                resolveAccountAndOpen();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void resolveAccountAndOpen() {
        resolving = true;
        setLoading(true);
        authRepository.resolveAccount(new RepositoryCallback<AccountRole>() {
            @Override
            public void onSuccess(AccountRole role) {
                resolving = false;
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                resolving = false;
                setLoading(false);
                showError(message);
            }
        });
    }

    private void showForgotPasswordDialog() {
        final View content = getLayoutInflater().inflate(R.layout.dialog_email_input, null);
        final TextInputEditText input = content.findViewById(R.id.etDialogEmail);
        final TextInputLayout til = content.findViewById(R.id.tilDialogEmail);
        if (etEmail.getText() != null) input.setText(etEmail.getText());

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.forgot_title)
                .setMessage(R.string.forgot_message)
                .setView(content)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.forgot_send, null);
        final androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.show();
        // Listener posé après show() pour que la boîte ne se ferme pas si l'e-mail est invalide.
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = input.getText() == null ? "" : input.getText().toString().trim();
            if (!Validators.isValidEmail(email)) {
                til.setError(getString(R.string.error_invalid_email));
                return;
            }
            dialog.dismiss();
            authRepository.sendPasswordReset(email, new RepositoryCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    UiUtils.toast(LoginActivity.this, getString(R.string.forgot_sent));
                }

                @Override
                public void onError(String message) {
                    showError(message);
                }
            });
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
