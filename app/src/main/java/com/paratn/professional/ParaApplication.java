package com.paratn.professional;

import android.app.Application;

import com.google.firebase.FirebaseApp;
import com.paratn.professional.utils.NotificationHelper;

/**
 * Point d'entrée de l'application (déclarée dans AndroidManifest.xml : android:name=".ParaApplication").
 * Exécutée UNE fois au démarrage du processus, avant toute activité.
 */
public class ParaApplication extends Application {

    private static boolean firebaseConfigured;

    @Override
    public void onCreate() {
        super.onCreate();
        // Firebase s'initialise tout seul si app/google-services.json est présent.
        firebaseConfigured = !FirebaseApp.getApps(this).isEmpty();
        NotificationHelper.createChannel(this);
    }

    /** Faux tant que google-services.json n'a pas été ajouté : l'écran de connexion l'explique. */
    public static boolean isFirebaseConfigured() {
        return firebaseConfigured;
    }
}
