package com.paratn.professional;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.messaging.FirebaseMessaging;
import com.paratn.professional.data.NotificationRepository;
import com.paratn.professional.utils.SessionManager;

/**
 * Coquille de l'application : héberge la barre de navigation du bas et les 3 fragments.
 * La barre est déclarée UNE seule fois ici (activity_main.xml) : aucun écran principal ne la duplique.
 * Les fragments sont ajoutés une fois puis seulement affichés/masqués : ils gardent leur état
 * (position de défilement, filtre actif...) quand on change d'onglet.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG_REQUESTS = "tab_requests";
    private static final String TAG_MESSAGES = "tab_messages";
    private static final String TAG_PROFILE = "tab_profile";

    private BottomNavigationView bottomNav;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Rien à faire : sans permission, l'appli fonctionne, seules les notifications push sont masquées.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Si Android a tué le processus, SessionManager est vide. On passe alors null à super.onCreate()
        // pour ne PAS restaurer les fragments (ils lisent la session) et on retourne se connecter.
        boolean ready = SessionManager.get().isReady();
        super.onCreate(ready ? savedInstanceState : null);

        if (!ready) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        bottomNav = findViewById(R.id.bottomNav);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragmentContainer, new RequestsFragment(), TAG_REQUESTS)
                    .add(R.id.fragmentContainer, new ConversationsFragment(), TAG_MESSAGES)
                    .add(R.id.fragmentContainer, new ProfileFragment(), TAG_PROFILE)
                    .commitNow();   // commitNow : les fragments existent immédiatement pour la ligne suivante
            getSupportFragmentManager().beginTransaction()
                    .hide(getSupportFragmentManager().findFragmentByTag(TAG_MESSAGES))
                    .hide(getSupportFragmentManager().findFragmentByTag(TAG_PROFILE))
                    .commitNow();
            bottomNav.setSelectedItemId(R.id.nav_requests);
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_requests) {
                showTab(TAG_REQUESTS);
            } else if (id == R.id.nav_messages) {
                showTab(TAG_MESSAGES);
            } else {
                showTab(TAG_PROFILE);
            }
            return true;
        });

        askNotificationPermission();
        registerFcmToken();
    }

    private void showTab(String tag) {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        for (String t : new String[]{TAG_REQUESTS, TAG_MESSAGES, TAG_PROFILE}) {
            Fragment f = getSupportFragmentManager().findFragmentByTag(t);
            if (f == null) continue;
            if (t.equals(tag)) tx.show(f);
            else tx.hide(f);
        }
        tx.commit();
    }

    /** Appelée par les fragments (ex. clic sur l'avatar -> onglet Profil). */
    public void selectProfileTab() {
        bottomNav.setSelectedItemId(R.id.nav_profile);
    }

    /** Appelée par ConversationsFragment pour afficher le nombre de messages non lus. */
    public void setMessagesBadge(int unreadCount) {
        if (bottomNav == null) return;
        if (unreadCount > 0) {
            BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_messages);
            badge.setBackgroundColor(ContextCompat.getColor(this, R.color.para_urgent));
            badge.setBadgeTextColor(ContextCompat.getColor(this, R.color.white));
            badge.setNumber(unreadCount);
            badge.setVisible(true);
        } else {
            bottomNav.removeBadge(R.id.nav_messages);
        }
    }

    private void askNotificationPermission() {
        // POST_NOTIFICATIONS n'existe que depuis Android 13 (API 33).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void registerFcmToken() {
        final SessionManager session = SessionManager.get();
        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token ->
                    new NotificationRepository().saveFcmToken(
                            session.getUid(), session.getActingProfessionalId(), token));
        } catch (Exception ignored) {
            // FCM non configuré : l'application reste utilisable sans notifications push.
        }
    }
}
