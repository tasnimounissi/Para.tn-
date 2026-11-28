package com.paratn.professional;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.adapters.NotificationAdapter;
import com.paratn.professional.data.RealtimeListener;
import com.paratn.professional.models.AppNotification;
import com.paratn.professional.data.NotificationRepository;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;

import java.util.List;

/** Liste des notifications internes du cabinet (cloche de l'écran Demandes). */
public class NotificationsActivity extends AppCompatActivity {

    private final NotificationRepository repository = new NotificationRepository();
    private NotificationAdapter adapter;
    private ListenerRegistration registration;
    private ProgressBar progress;
    private View tvEmpty;
    private View rootView;
    private boolean markedRead = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.get().isReady()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_notifications);
        UiUtils.setupTopBar(this, R.string.notifications_title);
        progress = findViewById(R.id.progressNotifications);
        tvEmpty = findViewById(R.id.tvNotificationsEmpty);
        RecyclerView rv = findViewById(R.id.rvNotifications);
        rootView = rv;
        adapter = new NotificationAdapter();
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        progress.setVisibility(View.VISIBLE);
        registration = repository.listenForProfessional(SessionManager.get().getActingProfessionalId(),
                new RealtimeListener<List<AppNotification>>() {
                    @Override
                    public void onChanged(List<AppNotification> data, boolean fromCache) {
                        progress.setVisibility(View.GONE);
                        adapter.submitList(data);
                        tvEmpty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
                        if (!markedRead && !fromCache) {
                            markedRead = true;
                            repository.markAllAsRead(data);   // le point rouge de la cloche disparaît
                        }
                    }

                    @Override
                    public void onError(String message) {
                        progress.setVisibility(View.GONE);
                        UiUtils.snack(rootView, message);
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
}
