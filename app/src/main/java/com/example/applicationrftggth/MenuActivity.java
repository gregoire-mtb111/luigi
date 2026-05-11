package com.example.applicationrftggth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import android.widget.Button;

public class MenuActivity extends AppCompatActivity {

    private Button btnVoirFilms, btnVoirPanier, btnVoirLocations, btnDeconnexion;
    private int customerId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d("mydebug", ">>> MenuActivity.onCreate - DEBUT");

        setContentView(R.layout.activity_menu);

        // Récupérer le customerId, le serveur et le token depuis l'intent
        customerId = getIntent().getIntExtra("customerId", -1);
        String serveur = getIntent().getStringExtra("serveur");
        String token = getIntent().getStringExtra("token");
        if (token == null) token = "";
        Log.d("mydebug", ">>> MenuActivity - CustomerId reçu: " + customerId);

        btnVoirFilms = findViewById(R.id.btnVoirFilms);
        btnVoirPanier = findViewById(R.id.btnVoirPanier);
        btnVoirLocations = findViewById(R.id.btnVoirLocations);
        btnDeconnexion = findViewById(R.id.btnDeconnexion);

        final String finalToken = token;
        btnVoirFilms.setOnClickListener(v -> {
            Log.d("mydebug", ">>> MenuActivity - Clic sur btnVoirFilms");
            Intent intent = new Intent(MenuActivity.this, ListefilmsActivity.class);
            intent.putExtra("customerId", customerId);
            intent.putExtra("serveur", serveur);
            intent.putExtra("token", finalToken);
            startActivity(intent);
        });

        btnVoirPanier.setOnClickListener(v -> {
            Log.d("mydebug", ">>> MenuActivity - Clic sur btnVoirPanier");
            Intent intent = new Intent(MenuActivity.this, PanierActivity.class);
            startActivity(intent);
        });

        btnVoirLocations.setOnClickListener(v -> {
            Log.d("mydebug", ">>> MenuActivity - Clic sur btnVoirLocations");
            Intent intent = new Intent(MenuActivity.this, LocationsActivity.class);
            intent.putExtra("serveur", serveur);
            intent.putExtra("token", finalToken);
            startActivity(intent);
        });

        btnDeconnexion.setOnClickListener(v -> {
            Log.d("mydebug", ">>> MenuActivity - Déconnexion");
            // Le panier reste sauvegardé dans SQLite lors de la déconnexion
            // On vide juste la mémoire
            PanierActivity.panier.clear();
            // Retourner à l'écran de connexion
            Intent intent = new Intent(MenuActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        Log.d("mydebug", ">>> MenuActivity.onCreate - FIN");
    }

    @Override
    protected void onResume() {
        super.onResume();
    }
}
