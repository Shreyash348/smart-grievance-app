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
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TrackComplaintFragment extends Fragment {
	
	private LinearLayout complaintContainer;
	private FirebaseFirestore db;
	private FirebaseAuth mAuth;
	
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup containerFrag, Bundle savedInstanceState) {
		View view = inflater.inflate(R.layout.fragment_track_complaint, containerFrag, false);
		complaintContainer = view.findViewById(R.id.complaintContainer);
		db = FirebaseFirestore.getInstance();
		mAuth = FirebaseAuth.getInstance();
		fetchComplaints();
		return view;
	}
	
	private void fetchComplaints() {
		db.collection("Complaints")
				.get()
				.addOnSuccessListener(queryDocumentSnapshots -> {
					if (complaintContainer == null || !isAdded()) return;
					complaintContainer.removeAllViews();
					
					if (queryDocumentSnapshots.isEmpty()) {
						showEmptyMessage();
						return;
					}

					List<DocumentSnapshot> docs = new ArrayList<>(queryDocumentSnapshots.getDocuments());
					Collections.sort(docs, (d1, d2) -> {
						com.google.firebase.Timestamp t1 = d1.getTimestamp("createdAt");
						com.google.firebase.Timestamp t2 = d2.getTimestamp("createdAt");
						if (t1 == null || t2 == null) return 0;
						return t2.compareTo(t1);
					});
					
					for (DocumentSnapshot doc : docs) {
						addComplaintCard(doc);
					}
				});
	}

	private void addComplaintCard(DocumentSnapshot doc) {
		View card = getLayoutInflater().inflate(R.layout.item_complaint_card, complaintContainer, false);
		
		TextView tvTitle = card.findViewById(R.id.cardTitle);
		TextView tvCategory = card.findViewById(R.id.cardCategory);
		TextView tvStatus = card.findViewById(R.id.cardStatus);
		TextView tvUser = card.findViewById(R.id.cardUser);
		TextView tvDate = card.findViewById(R.id.cardDate);
        TextView tvDescPlaceholder = card.findViewById(R.id.cardDescription);
        ImageView imgAvatar = card.findViewById(R.id.imgStudentAvatar);

		String title = doc.getString("title");
		String category = doc.getString("category");
		String status = doc.getString("status");
		String submittedBy = doc.getString("submittedBy");
		String userId = doc.getString("userId");
		com.google.firebase.Timestamp ts = doc.getTimestamp("createdAt");

		tvTitle.setText(title);
		tvCategory.setText("📁 " + category);
		tvStatus.setText(status != null ? status.toUpperCase() : "PENDING");
		tvUser.setText("From: " + (submittedBy != null ? submittedBy : "Anonymous"));
        
        // UPDATE: Changed placeholder text to be more intuitive
        if (tvDescPlaceholder != null) {
            tvDescPlaceholder.setText("Tap here to see detailed information...");
            tvDescPlaceholder.setTextColor(getResources().getColor(R.color.primaryLight));
        }

        String dateStr = "";
		if (ts != null) {
			Date date = ts.toDate();
			SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            dateStr = sdf.format(date);
			tvDate.setText(dateStr);
		}

		if ("Resolved".equalsIgnoreCase(status)) tvStatus.setTextColor(0xFF10B981);
		else if ("Working".equalsIgnoreCase(status)) tvStatus.setTextColor(0xFF3B82F6);
		else tvStatus.setTextColor(0xFFF59E0B);

        // Load Avatar
        if (userId != null) {
            db.collection("Users").document(userId).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists() && isAdded()) {
                    String base64 = userDoc.getString("profilePicBase64");
                    if (base64 != null && !base64.isEmpty()) {
                        byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        Glide.with(this).load(decodedByte).circleCrop().into(imgAvatar);
                    }
                }
            });
        }

		final String finalDate = dateStr;
		card.setOnClickListener(v -> {
			getParentFragmentManager().beginTransaction()
					.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left, R.anim.slide_in_right, R.anim.slide_out_left)
					.replace(R.id.fragment_container, SmartDetailFragment.newInstance(
							title, doc.getString("description"), submittedBy, finalDate, status.toUpperCase(), doc.getString("imageUrl"), "complaint", doc.getId(), userId
					))
					.addToBackStack(null)
					.commit();
		});

		complaintContainer.addView(card);
	}

	private void showEmptyMessage() {
		if (getContext() == null) return;
		TextView empty = new TextView(getContext());
		empty.setText("No complaints recorded.");
		empty.setTextColor(0xFF94A3B8);
		empty.setPadding(0, 50, 0, 0);
		empty.setGravity(android.view.Gravity.CENTER);
		complaintContainer.addView(empty);
	}
}