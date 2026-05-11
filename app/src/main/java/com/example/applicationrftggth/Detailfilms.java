package com.example.applicationrftggth;

import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Locale;

public class Detailfilms extends AppCompatActivity {

    private static final String TAG = "Detailfilms";
    private String BASE_URL;

    TextView titre, description, annee, note, txtNoteMoyenne, txtNombreNotes;
    Button btnAjouterPanier;
    ImageView star1, star2, star3, star4, star5;
    ImageView[] stars;

    private int userRating = 0;
    private int filmId;
    private int customerId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detailfilm);

        // Initialisation des vues
        titre = findViewById(R.id.txtTitre);
        description = findViewById(R.id.txtDescription);
        annee = findViewById(R.id.txtAnnee);
        note = findViewById(R.id.txtNote);
        txtNoteMoyenne = findViewById(R.id.txtNoteMoyenne);
        txtNombreNotes = findViewById(R.id.txtNombreNotes);
        btnAjouterPanier = findViewById(R.id.btnAjouterPanier);

        // Initialisation des étoiles
        star1 = findViewById(R.id.star1);
        star2 = findViewById(R.id.star2);
        star3 = findViewById(R.id.star3);
        star4 = findViewById(R.id.star4);
        star5 = findViewById(R.id.star5);
        stars = new ImageView[]{star1, star2, star3, star4, star5};

        BASE_URL = AppConfig.getBaseUrl();

        // Récupération des données du film
        final String filmIdStr = getIntent().getStringExtra("id");
        final String filmTitle = getIntent().getStringExtra("title");

        // Parser filmId en gérant le cas où il peut être "1.0" au lieu de "1"
        try {
            if (filmIdStr != null && !filmIdStr.isEmpty()) {
                double d = Double.parseDouble(filmIdStr);
                filmId = (int) d;
            } else {
                filmId = 0;
            }
        } catch (NumberFormatException e) {
            filmId = 0;
            Log.e(TAG, "Erreur parsing filmId: " + e.getMessage());
        }
        customerId = getIntent().getIntExtra("customerId", 0);

        Log.d(TAG, "filmId=" + filmId + ", customerId=" + customerId);

        // Affichage des informations du film
        titre.setText(filmTitle);
        description.setText(getIntent().getStringExtra("description"));
        annee.setText(getIntent().getStringExtra("releaseYear"));
        note.setText(getIntent().getStringExtra("rating"));

        // Configurer les clics sur les étoiles
        setupStarClickListeners();

        // Charger les informations de notation
        loadRatingInfo();

        // Gestion du clic sur le bouton Ajouter au panier
        btnAjouterPanier.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HashMap<String, String> filmPanier = new HashMap<>();
                filmPanier.put("filmId", filmIdStr);
                filmPanier.put("title", filmTitle);

                PanierActivity.ajouterAuPanier(Detailfilms.this, filmPanier);

                Toast.makeText(Detailfilms.this,
                    "Film ajouté au panier !",
                    Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupStarClickListeners() {
        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setUserRating(rating);
                    submitRating(rating);
                }
            });
        }
    }

    private void setUserRating(int rating) {
        userRating = rating;
        updateStarsDisplay(rating);
    }

    private void updateStarsDisplay(int rating) {
        for (int i = 0; i < stars.length; i++) {
            if (i < rating) {
                stars[i].setImageResource(android.R.drawable.btn_star_big_on);
            } else {
                stars[i].setImageResource(android.R.drawable.btn_star_big_off);
            }
        }
    }

    private void loadRatingInfo() {
        new LoadRatingTask().execute();
    }

    private void submitRating(int rating) {
        if (customerId <= 0) {
            Toast.makeText(this, "Vous devez être connecté pour noter", Toast.LENGTH_SHORT).show();
            return;
        }
        new SubmitRatingTask().execute(rating);
    }

    // AsyncTask pour charger les informations de notation
    private class LoadRatingTask extends AsyncTask<Void, Void, JSONObject> {
        @Override
        protected JSONObject doInBackground(Void... voids) {
            try {
                String urlString = BASE_URL + "/ratings/film/" + filmId + "?customerId=" + customerId;
                URL url = new URL(urlString);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Authorization", "Bearer " + AppConfig.getToken());

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();
                    return new JSONObject(response.toString());
                }
            } catch (Exception e) {
                Log.e(TAG, "Erreur chargement rating: " + e.getMessage());
            }
            return null;
        }

        @Override
        protected void onPostExecute(JSONObject result) {
            if (result != null) {
                try {
                    double averageRating = result.optDouble("averageRating", 0.0);
                    long totalRatings = result.optLong("totalRatings", 0);
                    int userRatingValue = result.optInt("userRating", 0);

                    txtNoteMoyenne.setText(String.format(Locale.US, "%.1f", averageRating));
                    txtNombreNotes.setText("(" + totalRatings + " avis)");

                    if (userRatingValue > 0) {
                        setUserRating(userRatingValue);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Erreur parsing rating: " + e.getMessage());
                }
            }
        }
    }

    // AsyncTask pour soumettre une note
    private class SubmitRatingTask extends AsyncTask<Integer, Void, Boolean> {
        @Override
        protected Boolean doInBackground(Integer... params) {
            int rating = params[0];
            try {
                URL url = new URL(BASE_URL + "/ratings");
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Authorization", "Bearer " + AppConfig.getToken());

                JSONObject json = new JSONObject();
                json.put("filmId", filmId);
                json.put("customerId", customerId);
                json.put("score", rating);

                OutputStream os = connection.getOutputStream();
                os.write(json.toString().getBytes("UTF-8"));
                os.close();

                int responseCode = connection.getResponseCode();
                return responseCode == HttpURLConnection.HTTP_OK;
            } catch (Exception e) {
                Log.e(TAG, "Erreur envoi rating: " + e.getMessage());
            }
            return false;
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Toast.makeText(Detailfilms.this, "Note enregistrée !", Toast.LENGTH_SHORT).show();
                loadRatingInfo();
            } else {
                Toast.makeText(Detailfilms.this, "Erreur lors de l'enregistrement", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
