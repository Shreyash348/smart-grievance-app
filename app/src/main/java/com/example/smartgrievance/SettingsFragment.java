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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class SettingsFragment extends Fragment {

    private LinearLayout btnEditProfile, btnChangePassword, btnAbout;
    private MaterialButton btnLogout;
    private ImageView imgProfile;
    private View btnChangePic;
    private TextView tvName, tvEmail;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private Uri imageUri;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    processAndSaveImage();
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        imgProfile = view.findViewById(R.id.imgSettingsProfile);
        btnChangePic = view.findViewById(R.id.btnChangeProfilePic);
        tvName = view.findViewById(R.id.tvSettingsName);
        tvEmail = view.findViewById(R.id.tvSettingsEmail);

        btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);
        btnAbout = view.findViewById(R.id.btnAbout);
        btnLogout = view.findViewById(R.id.btnLogout);

        loadUserData();
        setupClickListeners();

        return view;
    }

    private void loadUserData() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("Users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && isAdded()) {
                        tvName.setText(documentSnapshot.getString("name"));
                        tvEmail.setText(documentSnapshot.getString("email"));
                        
                        String base64Image = documentSnapshot.getString("profilePicBase64");
                        if (base64Image != null && !base64Image.isEmpty()) {
                            byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            Glide.with(this).load(decodedByte).circleCrop().into(imgProfile);
                        } else {
                            imgProfile.setImageResource(android.R.drawable.ic_menu_myplaces);
                            imgProfile.setColorFilter(getResources().getColor(R.color.primaryColor));
                        }
                    }
                });
    }

    private void setupClickListeners() {
        btnChangePic.setOnClickListener(v -> showProfilePicOptions());

        btnLogout.setOnClickListener(v -> showLogoutDialog());
        
        btnChangePassword.setOnClickListener(v -> {
            String email = mAuth.getCurrentUser().getEmail();
            if (email != null) {
                mAuth.sendPasswordResetEmail(email)
                        .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Reset link sent!", Toast.LENGTH_SHORT).show());
            }
        });

        if (btnEditProfile != null) {
            btnEditProfile.setOnClickListener(v -> {
                Toast.makeText(getContext(), "Profile update feature coming soon!", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnAbout != null) {
            btnAbout.setOnClickListener(v -> {
                new AlertDialog.Builder(requireContext())
                        .setTitle("About SmartGrievance")
                        .setMessage("A professional campus safety and community hub.")
                        .setPositiveButton("OK", null)
                        .show();
            });
        }
    }

    private void showProfilePicOptions() {
        String[] options = {"Choose from Gallery", "Remove Profile Picture"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Profile Picture")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.setType("image/*");
                        imagePickerLauncher.launch(intent);
                    } else {
                        removeProfilePicture();
                    }
                })
                .show();
    }

    private void removeProfilePicture() {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("Users").document(uid).update("profilePicBase64", null)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        imgProfile.setImageResource(android.R.drawable.ic_menu_myplaces);
                        imgProfile.setColorFilter(getResources().getColor(R.color.primaryColor));
                        Toast.makeText(getContext(), "Profile Picture Removed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void processAndSaveImage() {
        if (imageUri == null || getActivity() == null) return;

        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(getActivity().getContentResolver(), imageUri);
            Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, 400, 400, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            byte[] imageBytes = baos.toByteArray();
            String base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT);

            String uid = mAuth.getCurrentUser().getUid();
            db.collection("Users").document(uid).update("profilePicBase64", base64Image)
                    .addOnSuccessListener(aVoid -> {
                        if (isAdded()) {
                            imgProfile.clearColorFilter();
                            Glide.with(this).load(imageBytes).circleCrop().into(imgProfile);
                            Toast.makeText(getContext(), "Profile Updated Instantly!", Toast.LENGTH_SHORT).show();
                        }
                    });

        } catch (IOException e) {
            Toast.makeText(getContext(), "Error processing image", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    startActivity(new Intent(getActivity(), LoginActivity.class));
                    getActivity().finish();
                })
                .setNegativeButton("No", null)
                .show();
    }
}