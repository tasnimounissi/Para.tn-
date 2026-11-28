package com.paratn.professional;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.adapters.ConversationAdapter;
import com.paratn.professional.data.RealtimeListener;
import com.paratn.professional.models.Conversation;
import com.paratn.professional.data.ConversationRepository;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.SessionManager;

import java.util.List;

/**
 * Onglet "Messagerie" : liste des conversations, triées de la plus récente à la plus ancienne.
 * Calcule aussi le total de messages non lus pour le badge de la barre de navigation.
 */
public class ConversationsFragment extends Fragment implements ConversationAdapter.OnConversationClick {

    private final ConversationRepository repository = new ConversationRepository();
    private ConversationAdapter adapter;
    private ListenerRegistration registration;

    private RecyclerView rv;
    private ProgressBar progress;
    private View layoutEmpty, layoutError;
    private TextView tvError;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_conversations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rv = view.findViewById(R.id.rvConversations);
        progress = view.findViewById(R.id.progressConversations);
        layoutEmpty = view.findViewById(R.id.layoutConvEmpty);
        layoutError = view.findViewById(R.id.layoutConvError);
        tvError = view.findViewById(R.id.tvConvErrorMessage);

        adapter = new ConversationAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        progress.setVisibility(View.VISIBLE);
        registration = repository.listenForProfessional(SessionManager.get().getActingProfessionalId(),
                new RealtimeListener<List<Conversation>>() {
                    @Override
                    public void onChanged(List<Conversation> data, boolean fromCache) {
                        if (!isAdded()) return;
                        progress.setVisibility(View.GONE);
                        layoutError.setVisibility(View.GONE);
                        adapter.submitList(data);
                        layoutEmpty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
                        rv.setVisibility(data.isEmpty() ? View.GONE : View.VISIBLE);

                        int unread = 0;
                        for (Conversation c : data) unread += c.getUnreadForProfessional();
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).setMessagesBadge(unread);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        progress.setVisibility(View.GONE);
                        layoutEmpty.setVisibility(View.GONE);
                        tvError.setText(message);
                        layoutError.setVisibility(View.VISIBLE);
                    }
                });
    }

    @Override
    public void onConversationClicked(Conversation c) {
        Intent intent = new Intent(requireContext(), ChatActivity.class);
        intent.putExtra(Constants.EXTRA_CONVERSATION_ID, c.getId());
        intent.putExtra(Constants.EXTRA_PATIENT_NAME, c.getPatientName());
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        super.onDestroyView();
    }
}
