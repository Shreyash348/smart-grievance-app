package com.example.smartgrievance;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminMainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private Handler refreshHandler = new Handler(Looper.getMainLooper());
    private Runnable refreshRunnable;
    private long lastInteractionTime;
    private static final long REFRESH_INTERVAL = 10000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        setContentView(R.layout.activity_admin_main);
        
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        setupAdminUI();
        verifyAdminAccess();
    }

    private void verifyAdminAccess() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            redirectToLogin();
            return;
        }

        db.collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isFinishing()) return;
                    if (documentSnapshot.exists()) {
                        String role = documentSnapshot.getString("role");
                        if (!"admin".equalsIgnoreCase(role)) {
                            Toast.makeText(this, "⚠️ Access Restricted.", Toast.LENGTH_LONG).show();
                            mAuth.signOut();
                            redirectToLogin();
                        }
                    } else {
                        redirectToLogin();
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isFinishing()) redirectToLogin();
                });
    }

    private void setupAdminUI() {
        BottomNavigationView adminNav = findViewById(R.id.admin_bottom_navigation);
        if (adminNav == null) return;
        
        // Start with new Admin Home Dashboard
        if (getSupportFragmentManager().findFragmentById(R.id.admin_fragment_container) == null) {
            loadFragment(new AdminHomeFragment());
        }

        adminNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();

            if (id == R.id.admin_nav_home) selected = new AdminHomeFragment();
            else if (id == R.id.admin_nav_complaints) selected = new AdminComplaintsFragment();
            else if (id == R.id.admin_nav_users) selected = new AdminUsersFragment();
            else if (id == R.id.admin_nav_sos) selected = new AdminEmergencyFragment();
            else if (id == R.id.admin_nav_settings) selected = new SettingsFragment();

            return loadFragment(selected);
        });

        setupAutoRefresh();
    }

    private void setupAutoRefresh() {
        lastInteractionTime = System.currentTimeMillis();
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || isDestroyed()) return;
                
                long timeSinceLastInteraction = System.currentTimeMillis() - lastInteractionTime;
                if (timeSinceLastInteraction >= REFRESH_INTERVAL) {
                    refreshCurrentFragment();
                }
                refreshHandler.postDelayed(this, REFRESH_INTERVAL);
            }
        };
        refreshHandler.postDelayed(refreshRunnable, REFRESH_INTERVAL);
    }

    private void refreshCurrentFragment() {
        if (isFinishing()) return;
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.admin_fragment_container);
        if (currentFragment != null && currentFragment.isAdded()) {
            getSupportFragmentManager().beginTransaction()
                    .detach(currentFragment)
                    .attach(currentFragment)
                    .commitAllowingStateLoss();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        lastInteractionTime = System.currentTimeMillis();
        return super.dispatchTouchEvent(ev);
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null && !isFinishing()) {
            getSupportFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.fade_in, R.anim.fade_out, R.anim.fade_in, R.anim.fade_out)
                    .replace(R.id.admin_fragment_container, fragment)
                    .commitAllowingStateLoss();
            return true;
        }
        return false;
    }

    private void redirectToLogin() {
        startActivity(new Intent(AdminMainActivity.this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (refreshHandler != null && refreshRunnable != null) {
            refreshHandler.removeCallbacks(refreshRunnable);
        }
    }
}