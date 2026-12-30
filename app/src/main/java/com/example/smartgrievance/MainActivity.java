package com.example.smartgrievance;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

	private FirebaseAuth mAuth;
	private Handler refreshHandler = new Handler(Looper.getMainLooper());
	private Runnable refreshRunnable;
	private long lastInteractionTime;
	private static final long REFRESH_INTERVAL = 10000;
	
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		
		mAuth = FirebaseAuth.getInstance();
		FirebaseUser currentUser = mAuth.getCurrentUser();
		
		if (currentUser == null || !currentUser.isEmailVerified()) {
			redirectToLogin();
			return;
		}
		
		setContentView(R.layout.activity_main);
		
		BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
		if (bottomNav == null) return;
		
		// Initial fragment
		if (savedInstanceState == null) {
			loadFragment(new HomeFragment());
		}
		
		bottomNav.setOnItemSelectedListener(item -> {
			Fragment selectedFragment = null;
			int id = item.getItemId();
			
			if (id == R.id.nav_home) selectedFragment = new HomeFragment();
			else if (id == R.id.nav_submit) selectedFragment = new SubmitComplaintFragment();
			else if (id == R.id.nav_track) selectedFragment = new TrackComplaintFragment();
			else if (id == R.id.nav_sos) selectedFragment = new SOSFragment();
			else if (id == R.id.nav_settings) selectedFragment = new SettingsFragment();
		
			return loadFragment(selectedFragment);
		});

		setupAutoRefresh();
	}

	private boolean loadFragment(Fragment fragment) {
		if (fragment != null && !isFinishing()) {
			getSupportFragmentManager().beginTransaction()
					.setCustomAnimations(R.anim.fade_in, R.anim.fade_out, R.anim.fade_in, R.anim.fade_out)
					.replace(R.id.fragment_container, fragment)
					.commitAllowingStateLoss();
			return true;
		}
		return false;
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
		Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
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

	private void redirectToLogin() {
		Intent intent = new Intent(MainActivity.this, LoginActivity.class);
		startActivity(intent);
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