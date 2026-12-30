package com.example.smartgrievance;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CampusImprovementFragment extends Fragment {

    private LinearLayout container;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseStorage storage;

    private Uri selectedImageUri;
    private ImageView imgPreview;
    private MaterialCardView cardPreview;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (imgPreview != null) {
                        imgPreview.setImageURI(selectedImageUri);
                        cardPreview.setVisibility(View.VISIBLE);
                    }
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_campus_improvement, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        this.container = view.findViewById(R.id.ideasContainer);

        view.findViewById(R.id.btnPostIdea).setOnClickListener(v -> showIdeaDialog());

        loadIdeas();

        return view;
    }

    private void loadIdeas() {
        db.collection("CampusIdeas")
                .orderBy("votes", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded() || error != null || value == null) return;
                    container.removeAllViews();
                    for (QueryDocumentSnapshot doc : value) {
                        addIdeaCard(doc);
                    }
                });
    }

    private void addIdeaCard(QueryDocumentSnapshot doc) {
        View card = getLayoutInflater().inflate(R.layout.item_idea_card, container, false);
        TextView tvTitle = card.findViewById(R.id.ideaTitle);
        TextView tvDesc = card.findViewById(R.id.ideaDesc);
        TextView tvVotes = card.findViewById(R.id.tvVotes);
        TextView tvUser = card.findViewById(R.id.ideaUser);
        ImageButton btnUpvote = card.findViewById(R.id.btnUpvote);
        
        ImageView imgIdea = card.findViewById(R.id.imgAttachment);
        MaterialCardView cardImg = card.findViewById(R.id.cardImageAttachment);

        tvTitle.setText(doc.getString("title"));
        tvDesc.setText(doc.getString("description"));
        tvVotes.setText(String.valueOf(doc.get("votes")));
        tvUser.setText("Proposed by: " + doc.getString("postedByEmail"));

        String imageUrl = doc.getString("imageUrl");
        if (imageUrl != null && !imageUrl.isEmpty()) {
            cardImg.setVisibility(View.VISIBLE);
            Glide.with(this).load(imageUrl).into(imgIdea);
        } else {
            cardImg.setVisibility(View.GONE);
        }

        List<String> voters = (List<String>) doc.get("voters");
        String uid = mAuth.getCurrentUser().getUid();

        if (voters != null && voters.contains(uid)) {
            btnUpvote.setAlpha(0.3f);
            btnUpvote.setEnabled(false);
        }

        btnUpvote.setOnClickListener(v -> {
            db.collection("CampusIdeas").document(doc.getId())
                    .update("votes", FieldValue.increment(1),
                            "voters", FieldValue.arrayUnion(uid));
        });

        container.addView(card);
    }

    private void showIdeaDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_post_item, null);
        TextInputLayout tilTitle = dialogView.findViewById(R.id.tilItemName);
        TextInputLayout tilDesc = dialogView.findViewById(R.id.tilItemDesc);
        TextInputEditText edtTitle = dialogView.findViewById(R.id.edtItemName);
        TextInputEditText edtDesc = dialogView.findViewById(R.id.edtItemDesc);
        
        MaterialButton btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        imgPreview = dialogView.findViewById(R.id.imgPreview);
        cardPreview = dialogView.findViewById(R.id.cardPreview);
        ImageButton btnRemoveImage = dialogView.findViewById(R.id.btnRemoveImage);
        
        dialogView.findViewById(R.id.typeSelectionContainer).setVisibility(View.GONE);

        // CORRECT: Set hint on the TextInputLayout, clear it on EditText to avoid overlap
        if (tilTitle != null) tilTitle.setHint("Idea Title (e.g. Better Lighting)");
        if (tilDesc != null) tilDesc.setHint("Describe your suggestion in detail");
        edtTitle.setHint(null);
        edtDesc.setHint(null);
        
        selectedImageUri = null;

        btnSelectImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        btnRemoveImage.setOnClickListener(v -> {
            selectedImageUri = null;
            cardPreview.setVisibility(View.GONE);
        });

        new AlertDialog.Builder(requireContext(), R.style.Theme_SmartGrievance)
                .setTitle("Suggest Campus Improvement")
                .setView(dialogView)
                .setPositiveButton("Submit Idea", (dialog, which) -> {
                    String title = edtTitle.getText().toString().trim();
                    String desc = edtDesc.getText().toString().trim();
                    if (!title.isEmpty()) {
                        if (selectedImageUri != null) {
                            uploadImageAndSave(title, desc);
                        } else {
                            saveIdea(title, desc, null);
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void uploadImageAndSave(String title, String desc) {
        String fileName = "campus_ideas/" + UUID.randomUUID().toString();
        StorageReference ref = storage.getReference().child(fileName);
        
        Toast.makeText(getContext(), "Publishing with image...", Toast.LENGTH_SHORT).show();
        
        ref.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                    saveIdea(title, desc, uri.toString());
                }))
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Image Upload Failed", Toast.LENGTH_SHORT).show();
                    saveIdea(title, desc, null);
                });
    }

    private void saveIdea(String title, String desc, String imageUrl) {
        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("description", desc);
        data.put("imageUrl", imageUrl);
        data.put("votes", 0);
        data.put("voters", new ArrayList<String>());
        data.put("postedByEmail", mAuth.getCurrentUser().getEmail());
        data.put("timestamp", FieldValue.serverTimestamp());

        db.collection("CampusIdeas").add(data)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Idea Published!", Toast.LENGTH_SHORT).show());
    }
}