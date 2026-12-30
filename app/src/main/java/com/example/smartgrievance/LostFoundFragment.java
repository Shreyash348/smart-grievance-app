package com.example.smartgrievance;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class LostFoundFragment extends Fragment {

    private LinearLayout container;
    private MaterialButton btnPost;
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
        View view = inflater.inflate(R.layout.fragment_lost_found, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        this.container = view.findViewById(R.id.lostFoundContainer);
        btnPost = view.findViewById(R.id.btnPostLostFound);

        btnPost.setOnClickListener(v -> showPostDialog());

        loadItems();

        return view;
    }

    private void loadItems() {
        db.collection("LostFound")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded() || error != null || value == null) return;
                    container.removeAllViews();
                    for (QueryDocumentSnapshot doc : value) {
                        addItemCard(doc);
                    }
                });
    }

    private void addItemCard(QueryDocumentSnapshot doc) {
        View card = getLayoutInflater().inflate(R.layout.item_complaint_card, container, false);
        TextView tvTitle = card.findViewById(R.id.cardTitle);
        TextView tvDesc = card.findViewById(R.id.cardDescription);
        TextView tvStatus = card.findViewById(R.id.cardStatus);
        TextView tvUser = card.findViewById(R.id.cardUser);
        TextView tvDate = card.findViewById(R.id.cardDate);
        ImageView imgAvatar = card.findViewById(R.id.imgStudentAvatar);
        
        card.findViewById(R.id.cardCategory).setVisibility(View.GONE);

        String itemTitle = doc.getString("item");
        String itemDesc = doc.getString("description");
        String itemType = doc.getString("type");
        String postedBy = doc.getString("postedBy");
        String imageUrl = doc.getString("imageUrl");

        tvTitle.setText(itemTitle);
        tvDesc.setText(itemDesc);
        tvStatus.setText(itemType != null ? itemType.toUpperCase() : "");
        tvUser.setText("By: " + postedBy);

        if ("LOST".equalsIgnoreCase(itemType)) {
            tvStatus.setTextColor(0xFFFF1744);
        } else {
            tvStatus.setTextColor(0xFF00E676);
        }

        com.google.firebase.Timestamp ts = doc.getTimestamp("timestamp");
        String dateStr = "";
        if (ts != null) {
            Date date = ts.toDate();
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            dateStr = sdf.format(date);
            tvDate.setText(dateStr);
        }

        // Load small avatar of the poster
        if (postedBy != null) {
            db.collection("Users").whereEqualTo("email", postedBy).get().addOnSuccessListener(userDocs -> {
                if (!userDocs.isEmpty() && isAdded()) {
                    String base64 = userDocs.getDocuments().get(0).getString("profilePicBase64");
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
                            itemTitle, itemDesc, postedBy, finalDate, itemType.toUpperCase(), imageUrl, "lostfound", doc.getId(), null
                    ))
                    .addToBackStack(null)
                    .commit();
        });

        container.addView(card);
    }

    private void showPostDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_post_item, null);
        TextInputLayout tilItem = dialogView.findViewById(R.id.tilItemName);
        TextInputLayout tilDesc = dialogView.findViewById(R.id.tilItemDesc);
        TextInputEditText edtItem = dialogView.findViewById(R.id.edtItemName);
        TextInputEditText edtDesc = dialogView.findViewById(R.id.edtItemDesc);
        
        MaterialButton btnSelectImage = dialogView.findViewById(R.id.btnSelectImage);
        imgPreview = dialogView.findViewById(R.id.imgPreview);
        cardPreview = dialogView.findViewById(R.id.cardPreview);
        ImageButton btnRemoveImage = dialogView.findViewById(R.id.btnRemoveImage);
        MaterialButton btnLost = dialogView.findViewById(R.id.btnSelectLost);
        MaterialButton btnFound = dialogView.findViewById(R.id.btnSelectFound);

        if (tilItem != null) tilItem.setHint("Item Name");
        if (tilDesc != null) tilDesc.setHint("Where was it lost/found?");
        edtItem.setHint(null);
        edtDesc.setHint(null);

        final String[] type = {"LOST"};
        selectedImageUri = null;

        btnSelectImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        btnRemoveImage.setOnClickListener(v -> {
            selectedImageUri = null;
            cardPreview.setVisibility(View.GONE);
        });

        btnLost.setOnClickListener(v -> {
            type[0] = "LOST";
            btnLost.setAlpha(1.0f);
            btnFound.setAlpha(0.5f);
        });

        btnFound.setOnClickListener(v -> {
            type[0] = "FOUND";
            btnFound.setAlpha(1.0f);
            btnLost.setAlpha(0.5f);
        });

        new AlertDialog.Builder(requireContext(), R.style.Theme_SmartGrievance)
                .setTitle("Post New Item")
                .setView(dialogView)
                .setPositiveButton("Post", (dialog, which) -> {
                    String item = edtItem.getText().toString().trim();
                    String desc = edtDesc.getText().toString().trim();
                    if (!item.isEmpty()) {
                        if (selectedImageUri != null) {
                            uploadImageAndSave(item, desc, type[0]);
                        } else {
                            saveToFirebase(item, desc, type[0], null);
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void uploadImageAndSave(String item, String desc, String type) {
        String fileName = "lost_found/" + UUID.randomUUID().toString();
        StorageReference ref = storage.getReference().child(fileName);
        Toast.makeText(getContext(), "Uploading...", Toast.LENGTH_SHORT).show();
        ref.putFile(selectedImageUri).addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
            saveToFirebase(item, desc, type, uri.toString());
        }));
    }

    private void saveToFirebase(String item, String desc, String type, String imageUrl) {
        Map<String, Object> data = new HashMap<>();
        data.put("item", item);
        data.put("description", desc);
        data.put("type", type);
        data.put("imageUrl", imageUrl);
        data.put("postedBy", mAuth.getCurrentUser().getEmail());
        data.put("timestamp", com.google.firebase.Timestamp.now());

        db.collection("LostFound").add(data)
                .addOnSuccessListener(documentReference -> Toast.makeText(getContext(), "Posted Successfully", Toast.LENGTH_SHORT).show());
    }
}