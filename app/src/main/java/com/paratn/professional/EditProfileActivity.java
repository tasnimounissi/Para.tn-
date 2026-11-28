package com.paratn.professional;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.Professional;
import com.paratn.professional.data.ProfessionalRepository;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

/** Modification du profil professionnel (écrit dans professionals/{uid}). */
public class EditProfileActivity extends AppCompatActivity {

    private final ProfessionalRepository repository = new ProfessionalRepository();

    private TextInputLayout tilFirstName, tilLastName, tilPhone, tilPhotoUrl;
    private TextInputEditText etFirstName, etLastName, etSpecialty, etCabinet, etPhone, etAddress, etPhotoUrl, etEmail;
    private MaterialButton btnSave;
    private ProgressBar progress;
    private TextView tvError;
    private Professional original;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.get();
        if (!session.isReady() || !session.isProfessional()) {
            finish();   // seul le professionnel modifie son profil
            return;
        }
        setContentView(R.layout.activity_edit_profile);
        UiUtils.setupTopBar(this, R.string.profile_edit);

        tilFirstName = findViewById(R.id.tilFirstName);
        tilLastName = findViewById(R.id.tilLastName);
        tilPhone = findViewById(R.id.tilPhone);
        tilPhotoUrl = findViewById(R.id.tilPhotoUrl);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etSpecialty = findViewById(R.id.etSpecialty);
        etCabinet = findViewById(R.id.etCabinetName);
        etPhone = findViewById(R.id.etPhone);
        etAddress = findViewById(R.id.etAddress);
        etPhotoUrl = findViewById(R.id.etPhotoUrl);
        etEmail = findViewById(R.id.etEmail);
        btnSave = findViewById(R.id.btnSaveProfile);
        progress = findViewById(R.id.progressEdit);
        tvError = findViewById(R.id.tvEditError);

        original = session.getActingProfessional();
        etFirstName.setText(original.getFirstName());
        etLastName.setText(original.getLastName());
        etSpecialty.setText(original.getSpecialty());
        etCabinet.setText(original.getCabinetName());
        etPhone.setText(original.getPhone());
        etAddress.setText(original.getAddress());
        etPhotoUrl.setText(original.getProfileImageUrl());
        etEmail.setText(original.getEmail());

        btnSave.setOnClickListener(v -> save());
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void save() {
        tilFirstName.setError(null);
        tilLastName.setError(null);
        tilPhone.setError(null);
        tilPhotoUrl.setError(null);
        tvError.setVisibility(View.GONE);

        boolean valid = true;
        if (text(etFirstName).isEmpty()) {
            tilFirstName.setError(getString(R.string.error_required));
            valid = false;
        }
        if (text(etLastName).isEmpty()) {
            tilLastName.setError(getString(R.string.error_required));
            valid = false;
        }
        if (!text(etPhone).isEmpty() && !Validators.isValidPhone(text(etPhone))) {
            tilPhone.setError(getString(R.string.error_invalid_phone));
            valid = false;
        }
        if (!text(etPhotoUrl).isEmpty() && !Validators.isHttpsUrl(text(etPhotoUrl))) {
            tilPhotoUrl.setError(getString(R.string.error_invalid_url));
            valid = false;
        }
        if (!valid) return;

        // On copie le profil existant puis on remplace seulement les champs modifiables.
        final Professional updated = new Professional();
        updated.setId(original.getId());
        updated.setEmail(original.getEmail());
        updated.setAccountRole(original.getAccountRole());
        updated.setVerified(original.isVerified());
        updated.setFirstName(text(etFirstName));
        updated.setLastName(text(etLastName));
        updated.setSpecialty(text(etSpecialty));
        updated.setCabinetName(text(etCabinet));
        updated.setPhone(text(etPhone));
        updated.setAddress(text(etAddress));
        updated.setProfileImageUrl(text(etPhotoUrl));

        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);
        repository.updateProfile(updated, new RepositoryCallback<Professional>() {
            @Override
            public void onSuccess(Professional result) {
                SessionManager.get().setActingProfessional(result);
                UiUtils.toast(EditProfileActivity.this, getString(R.string.profile_saved));
                finish();
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }
}
