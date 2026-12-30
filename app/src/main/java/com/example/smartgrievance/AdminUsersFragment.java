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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class AdminUsersFragment extends Fragment {

    private LinearLayout usersContainer;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        
        View view = inflater.inflate(R.layout.fragment_track_complaint, container, false);
        usersContainer = view.findViewById(R.id.complaintContainer);
        db = FirebaseFirestore.getInstance();

        fetchAllUsers();

        return view;
    }

    private void fetchAllUsers() {
        db.collection("Users")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!isAdded()) return;
                    usersContainer.removeAllViews();
                    
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        addUserCard(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void addUserCard(QueryDocumentSnapshot doc) {
        View card = getLayoutInflater().inflate(R.layout.item_complaint_card, usersContainer, false);
        
        TextView tvName = card.findViewById(R.id.cardTitle);
        TextView tvEmail = card.findViewById(R.id.cardCategory);
        TextView tvRole = card.findViewById(R.id.cardStatus);
        TextView tvUid = card.findViewById(R.id.cardUser);
        ImageView imgAvatar = card.findViewById(R.id.imgStudentAvatar);
        
        // Hide unused elements in User card
        card.findViewById(R.id.cardDescription).setVisibility(View.GONE);
        card.findViewById(R.id.cardImageAttachment).setVisibility(View.GONE);

        tvName.setText(doc.getString("name"));
        tvEmail.setText(doc.getString("email"));
        tvRole.setText(doc.getString("role") != null ? doc.getString("role").toUpperCase() : "STUDENT");
        tvUid.setText("UID: " + doc.getId());

        // Load Profile Pic (Base64 Support)
        String base64Image = doc.getString("profilePicBase64");
        if (base64Image != null && !base64Image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                Glide.with(this).load(decodedByte).circleCrop().into(imgAvatar);
            } catch (Exception e) {
                imgAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
            }
        } else {
            imgAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
        }

        usersContainer.addView(card);
    }
}