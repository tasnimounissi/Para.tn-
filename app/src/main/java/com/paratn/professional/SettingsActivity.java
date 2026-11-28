package com.paratn.professional;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.paratn.professional.data.SampleDataSeeder;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.data.AuthRepository;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

/** Paramètres : notifications système, réinitialisation du mot de passe, version, outils de développement (debug). */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.get().isReady()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_settings);
        UiUtils.setupTopBar(this, R.string.profile_settings);

        ((TextView) findViewById(R.id.tvVersion)).setText(getString(R.string.settings_version, BuildConfig.VERSION_NAME));

        findViewById(R.id.rowNotifications).setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
        });

        findViewById(R.id.rowResetPassword).setOnClickListener(v -> {
            final AuthRepository auth = new AuthRepository();
            String email = auth.getCurrentEmail();
            if (!Validators.isNotBlank(email)) return;
            auth.sendPasswordReset(email, new RepositoryCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    UiUtils.toast(SettingsActivity.this, getString(R.string.forgot_sent));
                }

                @Override
                public void onError(String message) {
                    UiUtils.toast(SettingsActivity.this, message);
                }
            });
        });

        // Outils de développement : uniquement dans un build debug.
        View cardDev = findViewById(R.id.cardDev);
        if (BuildConfig.DEBUG) {
            cardDev.setVisibility(View.VISIBLE);
            findViewById(R.id.btnSeedSample).setOnClickListener(v ->
                    new SampleDataSeeder().seed(SessionManager.get().getActingProfessionalId(),
                            new RepositoryCallback<Integer>() {
                                @Override
                                public void onSuccess(Integer count) {
                                    UiUtils.toast(SettingsActivity.this,
                                            getString(R.string.settings_dev_done, count));
                                }

                                @Override
                                public void onError(String message) {
                                    UiUtils.toast(SettingsActivity.this, message);
                                }
                            }));
        }
    }
}
