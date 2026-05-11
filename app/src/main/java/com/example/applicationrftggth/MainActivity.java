package com.example.applicationrftggth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements LoginTask.LoginTaskListener {

    private EditText editEmail, editPassword;
    private Button btnConnexion;
    private ProgressBar progressBar;
    private TextView txtMessage;
    private Spinner spinnerServeur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d("mydebug", ">>> MainActivity (Login) - DEBUT");

        setContentView(R.layout.activity_main);

        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        btnConnexion = findViewById(R.id.btnConnexion);
        progressBar = findViewById(R.id.progressBarLogin);
        txtMessage = findViewById(R.id.txtMessageLogin);
        spinnerServeur = findViewById(R.id.spinnerServeur);

        String[] serveurs = {"http://10.0.2.2:8180", "http://rftg.mtb111.com"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, serveurs);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerServeur.setAdapter(adapter);

        btnConnexion.setOnClickListener(v -> {
            String email = editEmail.getText().toString().trim();
            String password = editPassword.getText().toString().trim();
            String serveur = spinnerServeur.getSelectedItem().toString();

            if (email.isEmpty() || password.isEmpty()) {
                txtMessage.setText("Veuillez remplir tous les champs");
                return;
            }

            // Afficher le loader
            progressBar.setVisibility(View.VISIBLE);
            txtMessage.setText("");
            btnConnexion.setEnabled(false);

            Log.d("mydebug", ">>> MainActivity - Tentative de connexion avec: " + email);

            // Lancer la tâche de connexion
            LoginTask loginTask = new LoginTask(MainActivity.this, this);
            loginTask.execute(email, password, serveur);
        });

        Log.d("mydebug", ">>> MainActivity (Login) - FIN");
    }

    @Override
    public void onLoginSuccess(int customerId, String token) {
        Log.d("mydebug", ">>> MainActivity - Login réussi ! CustomerId: " + customerId);

        progressBar.setVisibility(View.GONE);
        btnConnexion.setEnabled(true);

        String serveur = spinnerServeur.getSelectedItem().toString();
        String apiToken = getString(R.string.api_token);

        // Initialiser AppConfig globalement
        AppConfig.setBaseUrl(serveur);
        AppConfig.setToken(apiToken);
        AppConfig.setCustomerId(customerId);
        Log.d("mydebug", ">>> AppConfig token set: " + (apiToken.isEmpty() ? "VIDE" : apiToken.substring(0, 20) + "..."));
        Log.d("mydebug", ">>> AppConfig baseUrl set: " + serveur);

        Intent intent = new Intent(MainActivity.this, MenuActivity.class);
        intent.putExtra("customerId", customerId);
        intent.putExtra("serveur", serveur);
        intent.putExtra("token", apiToken);
        startActivity(intent);
        finish();
    }

    @Override
    public void onLoginError(String error) {
        Log.d("mydebug", ">>> MainActivity - Login échoué: " + error);

        progressBar.setVisibility(View.GONE);
        btnConnexion.setEnabled(true);
        txtMessage.setText(error);
    }
}




