package com.paratn.professional;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.adapters.MessageAdapter;
import com.paratn.professional.data.RealtimeListener;
import com.paratn.professional.data.RepositoryCallback;
import com.paratn.professional.models.Message;
import com.paratn.professional.data.MessageRepository;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;
import com.paratn.professional.utils.Validators;

import java.util.List;

/**
 * Discussion avec un patient. Les messages sont lus avec un écouteur Firestore temps réel :
 * un message envoyé (par vous ou par le patient) apparaît immédiatement, sans rafraîchir.
 */
public class ChatActivity extends AppCompatActivity {

    private final MessageRepository messageRepository = new MessageRepository();

    private String conversationId;
    private String subtitle;
    private ListenerRegistration registration;
    private MessageAdapter adapter;
    private RecyclerView rvMessages;
    private ProgressBar progress;
    private TextView tvEmpty, tvError, tvConnection;
    private View connectionDot;
    private EditText etMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        conversationId = getIntent().getStringExtra(Constants.EXTRA_CONVERSATION_ID);
        if (conversationId == null || !SessionManager.get().isReady()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat);

        String patientName = getIntent().getStringExtra(Constants.EXTRA_PATIENT_NAME);
        subtitle = getIntent().getStringExtra(Constants.EXTRA_SUBTITLE);

        ((TextView) findViewById(R.id.tvChatPatientName)).setText(patientName);
        ((TextView) findViewById(R.id.tvChatInitials)).setText(UiUtils.initials(patientName));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvMessages = findViewById(R.id.rvMessages);
        progress = findViewById(R.id.progressChat);
        tvEmpty = findViewById(R.id.tvChatEmpty);
        tvError = findViewById(R.id.tvChatError);
        tvConnection = findViewById(R.id.tvConnectionStatus);
        connectionDot = findViewById(R.id.viewConnectionDot);
        etMessage = findViewById(R.id.etMessage);

        adapter = new MessageAdapter();
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true); // les messages s'empilent depuis le bas, comme une messagerie
        rvMessages.setLayoutManager(lm);
        rvMessages.setAdapter(adapter);

        findViewById(R.id.btnSend).setOnClickListener(v -> send());
        setConnection(false, true);
    }

    @Override
    protected void onStart() {
        super.onStart();
        progress.setVisibility(View.VISIBLE);
        registration = messageRepository.listenMessages(conversationId, new RealtimeListener<List<Message>>() {
            @Override
            public void onChanged(List<Message> messages, boolean fromCache) {
                progress.setVisibility(View.GONE);
                tvError.setVisibility(View.GONE);
                setConnection(!fromCache, false);
                tvEmpty.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);

                boolean hasUnreadIncoming = false;
                for (Message m : messages) {
                    if (m.isFromPatient() && !m.isRead()) {
                        hasUnreadIncoming = true;
                        break;
                    }
                }
                adapter.submitList(messages, () -> {
                    if (!messages.isEmpty()) rvMessages.scrollToPosition(messages.size() - 1);
                });
                if (hasUnreadIncoming && !fromCache) {
                    messageRepository.markIncomingAsRead(conversationId);
                }
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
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

    private void setConnection(boolean online, boolean connecting) {
        String base = connecting ? getString(R.string.chat_connecting)
                : getString(online ? R.string.chat_connected : R.string.chat_offline);
        if (Validators.isNotBlank(subtitle)) base = base + " · " + subtitle;
        tvConnection.setText(base);
        connectionDot.setBackgroundResource(online
                ? R.drawable.bg_connection_dot_online : R.drawable.bg_connection_dot_offline);
    }

    private void send() {
        final String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        etMessage.setText("");   // on vide tout de suite : le message apparaît déjà via le cache local
        SessionManager s = SessionManager.get();
        messageRepository.sendMessage(conversationId, text, s.getUid(), s.getSenderRole(),
                new RepositoryCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        // Rien : le listener affiche déjà le message.
                    }

                    @Override
                    public void onError(String message) {
                        if (etMessage.getText().toString().isEmpty()) etMessage.setText(text);
                        tvError.setText(message);
                        tvError.setVisibility(View.VISIBLE);
                    }
                });
    }
}
