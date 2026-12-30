package com.example.smartgrievance;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SubmitComplaintFragment extends Fragment {
	
	private EditText edtTitle, edtDescription;
	private Spinner spinnerCategory;
	private CheckBox chkAnonymous;
	private Button btnSubmit;
	
	private FirebaseFirestore db;
	private FirebaseAuth mAuth;
	private String userName = "Anonymous";
	
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
	                         Bundle savedInstanceState) {
		
		View view = inflater.inflate(R.layout.fragment_submit_complaint, container, false);
		
		edtTitle = view.findViewById(R.id.edtTitle);
		edtDescription = view.findViewById(R.id.edtDescription);
		spinnerCategory = view.findViewById(R.id.spinnerCategory);
		chkAnonymous = view.findViewById(R.id.chkAnonymous);
		btnSubmit = view.findViewById(R.id.btnSubmit);
		
		db = FirebaseFirestore.getInstance();
		mAuth = FirebaseAuth.getInstance();

		fetchUserName();
		setupSpinner();
		
		btnSubmit.setOnClickListener(v -> submitComplaint());
		
		return view;
	}

	private void fetchUserName() {
		FirebaseUser user = mAuth.getCurrentUser();
		if (user != null) {
			db.collection("Users").document(user.getUid())
					.get()
					.addOnSuccessListener(documentSnapshot -> {
						if (documentSnapshot.exists()) {
							userName = documentSnapshot.getString("name");
						}
					});
		}
	}

	private void setupSpinner() {
		ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(requireContext(),
				R.array.complaint_categories, android.R.layout.simple_spinner_item);
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		spinnerCategory.setAdapter(adapter);
	}
	
	private void submitComplaint() {
		String title = edtTitle.getText().toString().trim();
		String description = edtDescription.getText().toString().trim();
		String category = spinnerCategory.getSelectedItem().toString();
		boolean anonymous = chkAnonymous.isChecked();
		
		if (title.isEmpty() || description.isEmpty()) {
			Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
			return;
		}

		btnSubmit.setEnabled(false);
		btnSubmit.setText("Submitting...");
		
		Map<String, Object> complaint = new HashMap<>();
		complaint.put("title", title);
		complaint.put("description", description);
		complaint.put("category", category);
		complaint.put("anonymous", anonymous);
		// If anonymous is false, store the real name, else store "Anonymous"
		complaint.put("submittedBy", anonymous ? "Anonymous" : userName);
		complaint.put("userId", mAuth.getCurrentUser().getUid());
		complaint.put("status", "Pending");
		complaint.put("createdAt", FieldValue.serverTimestamp());
		
		db.collection("Complaints")
				.add(complaint)
				.addOnSuccessListener(documentReference -> {
					Toast.makeText(getContext(), "Complaint submitted successfully!", Toast.LENGTH_SHORT).show();
					clearFields();
				})
				.addOnFailureListener(e -> {
					Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
					btnSubmit.setEnabled(true);
					btnSubmit.setText("Submit Complaint");
				});
	}

	private void clearFields() {
		edtTitle.setText("");
		edtDescription.setText("");
		chkAnonymous.setChecked(false);
		btnSubmit.setEnabled(true);
		btnSubmit.setText("Submit Complaint");
	}
}