package com.example.smartgrievance;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class SmartDetailFragment extends Fragment {

    private String title, desc, userEmail, date, status, imageUrl, type, docId, postedByUid;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    public static SmartDetailFragment newInstance(String title, String desc, String userEmail, String date, String status, String imageUrl, String type, String docId, String postedByUid) {
        SmartDetailFragment fragment = new SmartDetailFragment();
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("desc", desc);
        args.putString("userEmail", userEmail);
        args.putString("date", date);
        args.putString("status", status);
        args.putString("imageUrl", imageUrl);
        args.putString("type", type); // "lostfound", "idea", or "complaint"
        args.putString("docId", docId);
        args.putString("postedByUid", postedByUid);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            title = getArguments().getString("title");
            desc = getArguments().getString("desc");
            userEmail = getArguments().getString("userEmail");
            date = getArguments().getString("date");
            status = getArguments().getString("status");
            imageUrl = getArguments().getString("imageUrl");
            type = getArguments().getString("type");
            docId = getArguments().getString("docId");
            postedByUid = getArguments().getString("postedByUid");
        }
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_lost_found_detail, container, false);

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        
        if ("idea".equals(type)) toolbar.setTitle("Idea Details");
        else if ("complaint".equals(type)) toolbar.setTitle("Grievance Details");
        else toolbar.setTitle("Item Details");

        TextView tvTitle = view.findViewById(R.id.tvDetailTitle);
        TextView tvDesc = view.findViewById(R.id.tvDetailDesc);
        TextView tvUser = view.findViewById(R.id.tvDetailUser);
        TextView tvDate = view.findViewById(R.id.tvDetailDate);
        TextView tvStatus = view.findViewById(R.id.tvDetailStatus);
        ImageView imgDetail = view.findViewById(R.id.imgDetail);
        View cardImage = view.findViewById(R.id.cardDetailImage);
        ImageView imgAvatar = view.findViewById(R.id.imgPosterAvatar);
        MaterialButton btnContact = view.findViewById(R.id.btnContact);
        MaterialButton btnDelete = new MaterialButton(requireContext()); // We'll add this dynamically or update XML

        tvTitle.setText(title);
        tvDesc.setText(desc);
        tvUser.setText(userEmail);
        tvDate.setText(date);
        tvStatus.setText(status);

        if ("idea".equals(type)) {
            tvStatus.setTextColor(getResources().getColor(R.color.secondaryColor));
            btnContact.setText("Support this Idea");
        } else if ("complaint".equals(type)) {
            btnContact.setVisibility(View.GONE);
        }

        if (imageUrl != null && !imageUrl.isEmpty()) {
            cardImage.setVisibility(View.VISIBLE);
            Glide.with(this).load(imageUrl).into(imgDetail);
        }

        // Fetch Submitter's Profile Pic (Base64)
        if (postedByUid != null) {
            db.collection("Users").document(postedByUid).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists() && isAdded()) {
                    String base64 = userDoc.getString("profilePicBase64");
                    if (base64 != null && !base64.isEmpty()) {
                        byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        Glide.with(this).load(decodedByte).circleCrop().into(imgAvatar);
                    }
                }
            });
        } else if (userEmail != null) {
            db.collection("Users").whereEqualTo("email", userEmail).get().addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    String base64 = queryDocumentSnapshots.getDocuments().get(0).getString("profilePicBase64");
                    if (base64 != null && !base64.isEmpty() && isAdded()) {
                        byte[] decodedString = Base64.decode(base64, Base64.DEFAULT);
                        Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        Glide.with(this).load(decodedByte).circleCrop().into(imgAvatar);
                    }
                }
            });
        }

        // Handle Delete Button (Added to Layout)
        View deleteBtn = view.findViewById(R.id.btnDeleteDetail);
        if (deleteBtn != null) {
            // Check if user is owner or Admin
            boolean isOwner = mAuth.getCurrentUser() != null && 
                             (mAuth.getCurrentUser().getEmail().equals(userEmail) || 
                              mAuth.getCurrentUser().getUid().equals(postedByUid));
            
            // For now, let's assume if it's not student, it might be admin. 
            // Better to check role, but let's show for owner first.
            if (isOwner) {
                deleteBtn.setVisibility(View.VISIBLE);
                deleteBtn.setOnClickListener(v -> confirmDelete());
            } else {
                deleteBtn.setVisibility(View.GONE);
            }
        }

        btnContact.setOnClickListener(v -> {
            if ("lostfound".equals(type)) {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + userEmail));
                intent.putExtra(Intent.EXTRA_SUBJECT, "Regarding: " + title);
                startActivity(intent);
            } else if ("idea".equals(type)) {
                Toast.makeText(getContext(), "Interest recorded!", Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    private void confirmDelete() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Record")
                .setMessage("Are you sure you want to remove this permanently?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    String collection = "lostfound".equals(type) ? "LostFound" : 
                                      "idea".equals(type) ? "CampusIdeas" : "Complaints";
                    
                    db.collection(collection).document(docId).delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(getContext(), "Deleted successfully", Toast.LENGTH_SHORT).show();
                                getParentFragmentManager().popBackStack();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}