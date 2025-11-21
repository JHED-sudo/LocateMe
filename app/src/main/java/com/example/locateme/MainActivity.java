package com.example.locateme;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Toast;

import android.net.Uri;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    
    EditText editName, editSearch;
    Button btnUpload, btnDelete, btnSearch;

    FirebaseFirestore db;
    FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST = 100;

    private void checkPermissionAndUpload() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        } else {
            uploadLocation();
        }
    }

    private void uploadLocation() {
        String name = editName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter your name", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                Map<String, Object> data = new HashMap<>();
                data.put("name", name);
                data.put("latitude", location.getLatitude());
                data.put("longitude", location.getLongitude());

                db.collection("locations").document(name).set(data)
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Location uploaded!", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            } else {
                Toast.makeText(this, "Failed to get location", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void deleteLocation() {
        String name = editName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter your name to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("locations").document(name)
                .delete()
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Location deleted", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void searchAndShowOnMap() {
        String targetName = editSearch.getText().toString().trim();
        if (targetName.isEmpty()) {
            Toast.makeText(this, "Enter a name to search", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(myLocation -> {
            if (myLocation == null) {
                Toast.makeText(this, "Cannot get your location", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("locations").document(targetName).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            double targetLat = documentSnapshot.getDouble("latitude");
                            double targetLng = documentSnapshot.getDouble("longitude");

                            // Build a Google Maps URL to show both pins and a route
                            String uri = "https://www.google.com/maps/dir/?api=1"
                                    + "&origin=" + myLocation.getLatitude() + "," + myLocation.getLongitude()
                                    + "&destination=" + targetLat + "," + targetLng
                                    + "&travelmode=driving";

                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                            intent.setPackage("com.google.android.apps.maps");
                            startActivity(intent);
                        } else {
                            Toast.makeText(this, "Name not found in Firestore", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                uploadLocation();
            } else {
                Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editName = findViewById(R.id.editName);
        editSearch = findViewById(R.id.editSearch);
        btnUpload = findViewById(R.id.btnUpload);
        btnDelete = findViewById(R.id.btnDelete);
        btnSearch = findViewById(R.id.btnSearch);

        SwitchCompat toggled = findViewById(R.id.switch1);

        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        Animation fadeOut = AnimationUtils.loadAnimation(getApplicationContext(), R.anim.fade_out);
        Animation fadeIn = AnimationUtils.loadAnimation(getApplicationContext(), R.anim.fade_in);

        toggled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull CompoundButton buttonView, boolean isChecked) {

                if (isChecked) {
                    toggled.setText("Create Acc.");

                    // Fade out the first set of views
                    fadeOut.setAnimationListener(new Animation.AnimationListener() {
                        @Override
                        public void onAnimationStart(Animation animation) {}

                        @Override
                        public void onAnimationEnd(Animation animation) {
                            // Hide old views after fade-out completes
                            editName.setVisibility(View.GONE);
                            btnUpload.setVisibility(View.GONE);
                            btnDelete.setVisibility(View.GONE);

                            // Show new views and fade them in
                            editSearch.setVisibility(View.VISIBLE);
                            btnSearch.setVisibility(View.VISIBLE);

                            editSearch.startAnimation(fadeIn);
                            btnSearch.startAnimation(fadeIn);
                        }

                        @Override
                        public void onAnimationRepeat(Animation animation) {}
                    });

                    editName.startAnimation(fadeOut);
                    btnUpload.startAnimation(fadeOut);
                    btnDelete.startAnimation(fadeOut);

                } else {
                    toggled.setText("Find Friend");

                    // Fade out the second set of views
                    fadeOut.setAnimationListener(new Animation.AnimationListener() {
                        @Override
                        public void onAnimationStart(Animation animation) {}

                        @Override
                        public void onAnimationEnd(Animation animation) {
                            // Hide second view
                            editSearch.setVisibility(View.GONE);
                            btnSearch.setVisibility(View.GONE);

                            // Show first view and fade in
                            editName.setVisibility(View.VISIBLE);
                            btnUpload.setVisibility(View.VISIBLE);
                            btnDelete.setVisibility(View.VISIBLE);

                            editName.startAnimation(fadeIn);
                            btnUpload.startAnimation(fadeIn);
                            btnDelete.startAnimation(fadeIn);
                        }

                        @Override
                        public void onAnimationRepeat(Animation animation) {}
                    });

                    editSearch.startAnimation(fadeOut);
                    btnSearch.startAnimation(fadeOut);
                }
            }
        });

        btnUpload.setOnClickListener(v -> checkPermissionAndUpload());
        btnDelete.setOnClickListener(v -> deleteLocation());
        btnSearch.setOnClickListener(v -> searchAndShowOnMap());

        EdgeToEdge.enable(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}