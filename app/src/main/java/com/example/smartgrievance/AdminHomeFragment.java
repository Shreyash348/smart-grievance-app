package com.example.smartgrievance;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class AdminHomeFragment extends Fragment {

    private TextView tvTotal, tvUsers, tvSOS;
    private View cardComplaints, cardUsers, cardSOS, cardLostFound, cardIdeas;
    private FirebaseFirestore db;
    private ListenerRegistration complaintsListener, usersListener, sosListener;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_home, container, false);

        tvTotal = view.findViewById(R.id.tvAdminTotal);
        tvUsers = view.findViewById(R.id.tvAdminUsers);
        tvSOS = view.findViewById(R.id.tvAdminSOS);

        cardComplaints = view.findViewById(R.id.cardComplaints);
        cardUsers = view.findViewById(R.id.cardUsers);
        cardSOS = view.findViewById(R.id.cardSOS);
        cardLostFound = view.findViewById(R.id.cardLostFound);
        cardIdeas = view.findViewById(R.id.cardIdeas);

        db = FirebaseFirestore.getInstance();

        setupRealTimeStats();
        setupClickListeners();

        return view;
    }

    private void setupRealTimeStats() {
        // Real-time Complaint count
        complaintsListener = db.collection("Complaints").addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            if (isAdded() && snapshots != null) tvTotal.setText(String.valueOf(snapshots.size()));
        });

        // Real-time User count
        usersListener = db.collection("Users").addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            if (isAdded() && snapshots != null) tvUsers.setText(String.valueOf(snapshots.size()));
        });

        // Real-time SOS count
        sosListener = db.collection("SOSAlerts").addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            if (isAdded() && snapshots != null) tvSOS.setText(String.valueOf(snapshots.size()));
        });
    }

    private void setupClickListeners() {
        if (cardComplaints != null) cardComplaints.setOnClickListener(v -> navigateTo(R.id.admin_nav_complaints));
        if (cardUsers != null) cardUsers.setOnClickListener(v -> navigateTo(R.id.admin_nav_users));
        if (cardSOS != null) cardSOS.setOnClickListener(v -> navigateTo(R.id.admin_nav_sos));
        
        if (cardLostFound != null) cardLostFound.setOnClickListener(v -> openFragment(new LostFoundFragment()));
        if (cardIdeas != null) cardIdeas.setOnClickListener(v -> openFragment(new CampusImprovementFragment()));
    }

    private void navigateTo(int navId) {
        if (getActivity() != null) {
            BottomNavigationView nav = getActivity().findViewById(R.id.admin_bottom_navigation);
            if (nav != null) nav.setSelectedItemId(navId);
        }
    }

    private void openFragment(Fragment fragment) {
        if (isAdded() && getActivity() != null) {
            getActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.admin_fragment_container, fragment)
                    .addToBackStack(null)
                    .commitAllowingStateLoss();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (complaintsListener != null) complaintsListener.remove();
        if (usersListener != null) usersListener.remove();
        if (sosListener != null) sosListener.remove();
    }
}