package com.example.smartgrievance;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminComplaintsFragment extends Fragment {

    private LinearLayout complaintsContainer;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        
        View view = inflater.inflate(R.layout.fragment_track_complaint, container, false);
        complaintsContainer = view.findViewById(R.id.complaintContainer);
        db = FirebaseFirestore.getInstance();

        fetchAllComplaints();

        return view;
    }

    private void fetchAllComplaints() {
        db.collection("Complaints")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!isAdded() || complaintsContainer == null) return;
                    complaintsContainer.removeAllViews();
                    
                    List<DocumentSnapshot> docs = new ArrayList<>(queryDocumentSnapshots.getDocuments());
                    
                    Collections.sort(docs, (d1, d2) -> {
                        com.google.firebase.Timestamp t1 = d1.getTimestamp("createdAt");
                        com.google.firebase.Timestamp t2 = d2.getTimestamp("createdAt");
                        if (t1 == null || t2 == null) return 0;
                        return t2.compareTo(t1);
                    });

                    for (DocumentSnapshot doc : docs) {
                        addAdminComplaintCard(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addAdminComplaintCard(DocumentSnapshot doc) {
        View card = getLayoutInflater().inflate(R.layout.item_complaint_card, complaintsContainer, false);
        
        TextView tvTitle = card.findViewById(R.id.cardTitle);
        TextView tvStatus = card.findViewById(R.id.cardStatus);
        TextView tvCategory = card.findViewById(R.id.cardCategory);
        TextView tvDesc = card.findViewById(R.id.cardDescription);
        TextView tvUser = card.findViewById(R.id.cardUser);
        TextView tvDate = card.findViewById(R.id.cardDate);
        
        // Small Avatar in header
        ImageView imgStudentAvatar = card.findViewById(R.id.imgStudentAvatar);
        
        // Large Evidence Image (if any)
        ImageView imgEvidence = card.findViewById(R.id.imgAttachment);
        View cardEvidence = card.findViewById(R.id.cardImageAttachment);
        
        View controls = card.findViewById(R.id.cardControls);
        View btnDelete = card.findViewById(R.id.btnDeleteComplaint);
        
        card.findViewById(R.id.btnEditComplaint).setVisibility(View.GONE);

        tvTitle.setText(doc.getString("title"));
        tvCategory.setText("📁 Category: " + doc.getString("category"));
        tvDesc.setText(doc.getString("description"));
        
        String status = doc.getString("status");
        tvStatus.setText(status != null ? status.toUpperCase() : "PENDING");
        
        if ("Resolved".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(0xFF10B981);
        } else if ("Working".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(0xFF3B82F6);
        } else {
            tvStatus.setTextColor(0xFFF59E0B);
        }
        
        String studentUid = doc.getString("userId");
        String studentName = doc.getString("submittedBy");
        tvUser.setText("From: " + (studentName != null ? studentName : "Anonymous"));

        // Format Date
        com.google.firebase.Timestamp ts = doc.getTimestamp("createdAt");
        if (ts != null) {
            Date date = ts.toDate();
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            tvDate.setText(sdf.format(date));
        }

        // 1. FETCH STUDENT PROFILE PIC (Small Circle)
        if (studentUid != null) {
            db.collection("Users").document(studentUid).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists() && isAdded()) {
                    String base64 = userDoc.getString("profilePicBase64");
                    if (base64 != null && !base64.isEmpty()) {
                        byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        Glide.with(this).load(decodedByte).circleCrop().into(imgStudentAvatar);
                    }
                }
            });
        }

        // 2. SHOW GRIEVANCE EVIDENCE (Large Card)
        String evidenceUrl = doc.getString("imageUrl");
        if (evidenceUrl != null && !evidenceUrl.isEmpty()) {
            cardEvidence.setVisibility(View.VISIBLE);
            Glide.with(this).load(evidenceUrl).into(imgEvidence);
        } else {
            cardEvidence.setVisibility(View.GONE);
        }

        controls.setVisibility(View.VISIBLE);
        card.setOnClickListener(v -> showStatusDialog(doc.getId()));
        btnDelete.setOnClickListener(v -> showAdminDeleteConfirm(doc.getId()));

        complaintsContainer.addView(card);
    }

    private void showStatusDialog(String docId) {
        String[] options = {"Pending", "Working", "Resolved"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Update Status")
                .setItems(options, (dialog, which) -> updateStatus(docId, options[which]))
                .show();
    }

    private void showAdminDeleteConfirm(String docId) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Admin: Delete Complaint")
                .setMessage("Permanently delete this record?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("Complaints").document(docId).delete()
                            .addOnSuccessListener(aVoid -> fetchAllComplaints());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateStatus(String docId, String newStatus) {
        db.collection("Complaints").document(docId)
                .update("status", newStatus)
                .addOnSuccessListener(aVoid -> fetchAllComplaints());
    }
}