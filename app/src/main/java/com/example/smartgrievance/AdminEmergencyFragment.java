package com.example.smartgrievance;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminEmergencyFragment extends Fragment {

    private LinearLayout emergencyContainer;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        
        View view = inflater.inflate(R.layout.fragment_track_complaint, container, false);
        emergencyContainer = view.findViewById(R.id.complaintContainer);
        db = FirebaseFirestore.getInstance();

        fetchSOSAlerts();

        return view;
    }

    private void fetchSOSAlerts() {
        db.collection("SOSAlerts")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!isAdded() || emergencyContainer == null) return;
                    emergencyContainer.removeAllViews();
                    
                    if (queryDocumentSnapshots.isEmpty()) {
                        showEmptyMessage();
                        return;
                    }

                    List<DocumentSnapshot> docs = new ArrayList<>(queryDocumentSnapshots.getDocuments());
                    Collections.sort(docs, (d1, d2) -> {
                        com.google.firebase.Timestamp t1 = d1.getTimestamp("timestamp");
                        com.google.firebase.Timestamp t2 = d2.getTimestamp("timestamp");
                        if (t1 == null || t2 == null) return 0;
                        return t2.compareTo(t1);
                    });

                    for (DocumentSnapshot doc : docs) {
                        addSOSCard(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addSOSCard(DocumentSnapshot doc) {
        View card = getLayoutInflater().inflate(R.layout.item_complaint_card, emergencyContainer, false);
        
        TextView tvTitle = card.findViewById(R.id.cardTitle);
        TextView tvStatus = card.findViewById(R.id.cardStatus);
        TextView tvUser = card.findViewById(R.id.cardUser);
        TextView tvCategory = card.findViewById(R.id.cardCategory);
        View controls = card.findViewById(R.id.cardControls);
        View btnDelete = card.findViewById(R.id.btnDeleteComplaint);
        card.findViewById(R.id.btnEditComplaint).setVisibility(View.GONE);

        tvTitle.setText("🚨 SOS ALERT");
        tvStatus.setText("ACTIVE");
        tvStatus.setTextColor(0xFFEF4444);
        tvCategory.setText("Emergency Help Needed");
        
        String userName = doc.getString("userName");
        tvUser.setText("From: " + (userName != null ? userName : "Student"));

        controls.setVisibility(View.VISIBLE);
        
        card.setOnClickListener(v -> showSOSDetails(doc));
        
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete SOS Alert")
                    .setMessage("Clear this emergency record?")
                    .setPositiveButton("Clear", (dialog, which) -> {
                        db.collection("SOSAlerts").document(doc.getId()).delete()
                                .addOnSuccessListener(aVoid -> fetchSOSAlerts());
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        emergencyContainer.addView(card);
    }

    private void showSOSDetails(DocumentSnapshot doc) {
        StringBuilder details = new StringBuilder();
        details.append("Student Name: ").append(doc.getString("userName")).append("\n");
        details.append("Battery: ").append(doc.getString("batteryLevel")).append("\n");
        details.append("Charging: ").append(doc.getBoolean("isCharging") ? "Yes" : "No").append("\n");
        details.append("IP Address: ").append(doc.getString("ipAddress")).append("\n\n");
        details.append("[Advanced Capture Active: Camera/Mic recording in progress...]\n\n");
        
        Double lat = doc.getDouble("latitude");
        Double lon = doc.getDouble("longitude");
        
        if (lat != null && lon != null) {
            details.append("Location: ").append(lat).append(", ").append(lon);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("🚨 SOS Details")
                .setMessage(details.toString())
                .setPositiveButton("Open Map", (dialog, which) -> {
                    if (lat != null && lon != null) {
                        String uri = "geo:" + lat + "," + lon + "?q=" + lat + "," + lon + "(SOS Location)";
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                        startActivity(intent);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showEmptyMessage() {
        if (getContext() == null) return;
        TextView tv = new TextView(getContext());
        tv.setText("No active SOS alerts.");
        tv.setTextColor(0xFF94A3B8);
        tv.setPadding(20, 50, 20, 0);
        tv.setGravity(android.view.Gravity.CENTER);
        emergencyContainer.addView(tv);
    }
}