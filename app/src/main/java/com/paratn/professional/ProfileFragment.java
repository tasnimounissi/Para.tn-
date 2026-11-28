package com.paratn.professional;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.paratn.professional.models.Professional;
import com.paratn.professional.data.AuthRepository;
import com.paratn.professional.data.NotificationRepository;
import com.paratn.professional.utils.SessionManager;
import com.paratn.professional.utils.UiUtils;

/** Onglet "Profil" : identité du compte, du cabinet, et actions (modifier, secrétariat, paramètres, déconnexion). */
public class ProfileFragment extends Fragment {

    private TextView tvInitials, tvName, tvSpecialty, tvRoleBadge, tvCabinet, tvPhone, tvEmail,
            tvAddress, tvRole, tvActingFor;
    private ShapeableImageView ivImage;
    private MaterialButton btnEdit, btnManage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        tvInitials = v.findViewById(R.id.tvProfileInitials);
        ivImage = v.findViewById(R.id.ivProfileImage);
        tvName = v.findViewById(R.id.tvProfileName);
        tvSpecialty = v.findViewById(R.id.tvProfileSpecialty);
        tvRoleBadge = v.findViewById(R.id.tvProfileRoleBadge);
        tvCabinet = v.findViewById(R.id.tvProfileCabinet);
        tvPhone = v.findViewById(R.id.tvProfilePhone);
        tvEmail = v.findViewById(R.id.tvProfileEmail);
        tvAddress = v.findViewById(R.id.tvProfileAddress);
        tvRole = v.findViewById(R.id.tvProfileRole);
        tvActingFor = v.findViewById(R.id.tvActingFor);
        btnEdit = v.findViewById(R.id.btnEditProfile);
        btnManage = v.findViewById(R.id.btnManageSecretariat);

        btnEdit.setOnClickListener(x -> startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        btnManage.setOnClickListener(x -> startActivity(new Intent(requireContext(), ManageSecretariatActivity.class)));
        v.findViewById(R.id.btnSettings).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
        v.findViewById(R.id.btnLogout).setOnClickListener(x -> confirmLogout());
    }

    @Override
    public void onResume() {
        super.onResume();
        bind(); // au retour de "Modifier mon profil", les nouvelles valeurs s'affichent
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) bind();
    }

    private static String orDash(String s) {
        return s == null || s.trim().isEmpty() ? "—" : s;
    }

    private void bind() {
        if (!isAdded() || tvName == null) return;
        SessionManager session = SessionManager.get();
        Professional pro = session.getActingProfessional();
        if (pro == null) return;

        boolean isPro = session.isProfessional();
        String name = session.getDisplayName();
        tvName.setText(name);
        UiUtils.bindAvatar(tvInitials, ivImage, name, isPro ? pro.getProfileImageUrl() : null);

        tvRoleBadge.setText(session.getRole().getLabel());
        tvRole.setText(session.getRole().getLabel());

        if (isPro) {
            tvSpecialty.setText(orDash(pro.getSpecialty()));
            tvPhone.setText(orDash(pro.getPhone()));
            tvEmail.setText(orDash(pro.getEmail()));
            tvActingFor.setVisibility(View.GONE);
        } else {
            tvSpecialty.setText(getString(R.string.profile_secretary_of, pro.getFullName()));
            tvPhone.setText(orDash(session.getSecretary().getPhone()));
            tvEmail.setText(orDash(session.getSecretary().getEmail()));
            tvActingFor.setText(getString(R.string.profile_acting_for, pro.getFullName(), pro.getCabinetName()));
            tvActingFor.setVisibility(View.VISIBLE);
        }
        tvCabinet.setText(orDash(pro.getCabinetName()));
        tvAddress.setText(orDash(pro.getAddress()));

        // Boutons réservés : l'interface les masque, et les règles Firestore refusent de toute façon
        // une écriture faite par un secrétaire sur le profil ou l'équipe du professionnel.
        UiUtils.setVisible(btnEdit, isPro);
        UiUtils.setVisible(btnManage, session.canManageSecretariat());
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.profile_logout, (d, w) -> logout())
                .show();
    }

    private void logout() {
        final String uid = SessionManager.get().getUid();
        final AuthRepository auth = new AuthRepository();
        // 1) supprimer le jeton push (encore authentifié)  2) se déconnecter  3) retour à la connexion
        new NotificationRepository().deleteFcmToken(uid, () -> {
            auth.signOut();
            if (getActivity() == null) return;
            Intent intent = new Intent(requireActivity(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
    }
}
