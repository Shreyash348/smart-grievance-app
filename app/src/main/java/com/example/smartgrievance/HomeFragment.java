package com.example.smartgrievance;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class HomeFragment extends Fragment {
	
	private TextView tvTotal, tvPending, tvResolved, tvWelcomeName;
	private View btnSubmit, btnTrack, btnSOS, btnLostFound, btnIdeas, btnAI;
    private ImageView imgProfile;
	
	private FirebaseFirestore db;
	private FirebaseAuth mAuth;
    private ListenerRegistration userListener, statsListener;
	
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater,
	                         ViewGroup container,
	                         Bundle savedInstanceState) {
		
		View view = inflater.inflate(R.layout.fragment_home, container, false);
		
		tvTotal = view.findViewById(R.id.tvTotal);
		tvPending = view.findViewById(R.id.tvPending);
		tvResolved = view.findViewById(R.id.tvResolved);
		tvWelcomeName = view.findViewById(R.id.tvWelcomeName);
        imgProfile = view.findViewById(R.id.imgProfile);
		
		btnSubmit = view.findViewById(R.id.btnSubmit);
		btnTrack = view.findViewById(R.id.btnTrack);
		btnSOS = view.findViewById(R.id.btnSOS);
		btnLostFound = view.findViewById(R.id.btnLostFound);
		btnIdeas = view.findViewById(R.id.btnIdeas);
		btnAI = view.findViewById(R.id.btnAI);
		
		db = FirebaseFirestore.getInstance();
		mAuth = FirebaseAuth.getInstance();

		setupRealTimeListeners();
		setupClickListeners();
		
		return view;
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		startEntranceAnimations();
	}

	private void startEntranceAnimations() {
		Animation slideUp = AnimationUtils.loadAnimation(getContext(), R.anim.slide_up);
		Animation fadeIn = AnimationUtils.loadAnimation(getContext(), R.anim.fade_in);
		
		if (tvWelcomeName != null) tvWelcomeName.startAnimation(fadeIn);
		if (imgProfile != null) imgProfile.startAnimation(fadeIn);
		
		if (btnSubmit != null) btnSubmit.startAnimation(slideUp);
		if (btnTrack != null) btnTrack.startAnimation(slideUp);
		if (btnLostFound != null) btnLostFound.setAnimation(slideUp);
		if (btnIdeas != null) btnIdeas.startAnimation(slideUp);
		if (btnSOS != null) btnSOS.startAnimation(slideUp);
		if (btnAI != null) btnAI.startAnimation(fadeIn);
	}

	private void setupRealTimeListeners() {
		FirebaseUser user = mAuth.getCurrentUser();
		if (user != null) {
            // Real-time User Data (Profile Pic & Name)
			userListener = db.collection("Users").document(user.getUid())
					.addSnapshotListener((documentSnapshot, e) -> {
						if (e != null || documentSnapshot == null || !documentSnapshot.exists() || !isAdded()) return;
                        
                        String name = documentSnapshot.getString("name");
                        if (name != null) {
                            String firstName = name.split(" ")[0];
                            if (tvWelcomeName != null) tvWelcomeName.setText("Welcome, " + firstName + "!");
                        }

                        // Load Profile Pic (Base64 Support)
                        String base64Image = documentSnapshot.getString("profilePicBase64");
                        if (base64Image != null && !base64Image.isEmpty()) {
                            try {
                                byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                                imgProfile.clearColorFilter();
                                Glide.with(this).load(decodedByte).circleCrop().into(imgProfile);
                            } catch (Exception ex) {
                                setDefaultAvatar();
                            }
                        } else {
                            setDefaultAvatar();
                        }
					});

            // Real-time Stats
            statsListener = db.collection("Complaints")
                    .addSnapshotListener((queryDocumentSnapshots, err) -> {
                        if (err != null || queryDocumentSnapshots == null || !isAdded()) return;
                        
                        int total = queryDocumentSnapshots.size();
                        int pending = 0;
                        int resolved = 0;
                        
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            String status = doc.getString("status");
                            if (status != null) {
                                if (status.equalsIgnoreCase("Pending")) pending++;
                                else if (status.equalsIgnoreCase("Resolved")) resolved++;
                            }
                        }
                        
                        tvTotal.setText(String.valueOf(total));
                        tvPending.setText(String.valueOf(pending));
                        tvResolved.setText(String.valueOf(resolved));
                    });
		}
	}

    private void setDefaultAvatar() {
        if (isAdded()) {
            imgProfile.setImageResource(android.R.drawable.ic_menu_myplaces);
            imgProfile.setColorFilter(ContextCompat.getColor(requireContext(), R.color.primaryColor));
            imgProfile.setPadding(12, 12, 12, 12);
        }
    }
	
	private void setupClickListeners() {
		if (btnSubmit != null) btnSubmit.setOnClickListener(v -> navigateTo(R.id.nav_submit));
		if (btnTrack != null) btnTrack.setOnClickListener(v -> navigateTo(R.id.nav_track));
		if (btnSOS != null) btnSOS.setOnClickListener(v -> navigateTo(R.id.nav_sos));
		if (btnLostFound != null) btnLostFound.setOnClickListener(v -> openFragment(new LostFoundFragment()));
		if (btnIdeas != null) btnIdeas.setOnClickListener(v -> openFragment(new CampusImprovementFragment()));
		if (btnAI != null) btnAI.setOnClickListener(v -> openFragment(new AiAssistantFragment()));
	}
	
	private void navigateTo(int navId) {
		if (getActivity() != null) {
			BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_navigation);
			if (bottomNav != null) {
				bottomNav.setSelectedItemId(navId);
			}
		}
	}
	
	private void openFragment(Fragment fragment) {
		if (isAdded() && getActivity() != null) {
			getParentFragmentManager()
					.beginTransaction()
					.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left, R.anim.slide_in_right, R.anim.slide_out_left)
					.replace(R.id.fragment_container, fragment)
					.addToBackStack(fragment.getClass().getSimpleName())
					.commitAllowingStateLoss();
		}
	}

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (userListener != null) userListener.remove();
        if (statsListener != null) statsListener.remove();
    }
}