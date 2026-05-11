package com.example.applicationrftggth;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SimpleAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class LocationsActivity extends AppCompatActivity implements ListefilmsTask.Listener {

    private Spinner spinnerClients;
    private EditText editRechercheClient;
    private ListView listViewLocations;
    private ProgressBar progressBar;
    private TextView txtMessage;

    private String serveur;
    private ArrayList<HashMap<String, Object>> tousLesClients = new ArrayList<>();
    private ArrayList<HashMap<String, Object>> clientsFiltres = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;
    private ArrayList<String> nomsAffichés = new ArrayList<>();

    private boolean chargementClients = true; // true = on charge clients, false = on charge locations

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_locations);

        serveur = AppConfig.getBaseUrl();

        spinnerClients = findViewById(R.id.spinnerClients);
        editRechercheClient = findViewById(R.id.editRechercheClient);
        listViewLocations = findViewById(R.id.listViewLocations);
        progressBar = findViewById(R.id.progressBarLocations);
        txtMessage = findViewById(R.id.txtMessageLocations);

        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, nomsAffichés);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClients.setAdapter(spinnerAdapter);

        // Charger la liste des clients
        chargerClients();

        // Filtre au fil de la saisie
        editRechercheClient.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrerClients(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Sélection d'un client → charger ses locations
        spinnerClients.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (clientsFiltres.isEmpty()) return;
                HashMap<String, Object> client = clientsFiltres.get(position);
                Integer customerId = ((Double) client.get("customerId")).intValue();
                chargerLocations(customerId);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void chargerClients() {
        chargementClients = true;
        progressBar.setVisibility(View.VISIBLE);
        txtMessage.setText("");
        try {
            URL url = new URL(serveur + "/customers");
            new ListefilmsTask(null, this).execute(url);
        } catch (Exception e) {
            Log.d("mydebug", ">>> LocationsActivity - Erreur URL clients: " + e.getMessage());
            progressBar.setVisibility(View.GONE);
            txtMessage.setText("Erreur de connexion");
        }
    }

    private void chargerLocations(Integer customerId) {
        chargementClients = false;
        progressBar.setVisibility(View.VISIBLE);
        listViewLocations.setAdapter(null);
        txtMessage.setText("");
        try {
            URL url = new URL(serveur + "/rentals/history/" + customerId);
            new ListefilmsTask(null, this).execute(url);
        } catch (Exception e) {
            Log.d("mydebug", ">>> LocationsActivity - Erreur URL locations: " + e.getMessage());
            progressBar.setVisibility(View.GONE);
            txtMessage.setText("Erreur de connexion");
        }
    }

    private void filtrerClients(String recherche) {
        clientsFiltres.clear();
        nomsAffichés.clear();

        for (HashMap<String, Object> client : tousLesClients) {
            String nom = client.get("firstName") + " " + client.get("lastName");
            if (recherche.isEmpty() || nom.toLowerCase().contains(recherche.toLowerCase())) {
                clientsFiltres.add(client);
                nomsAffichés.add(nom);
            }
        }
        spinnerAdapter.notifyDataSetChanged();
    }

    @Override
    public void onTaskCompleted(String resultatJson) {
        progressBar.setVisibility(View.GONE);

        if (resultatJson == null || resultatJson.isEmpty()) {
            txtMessage.setText("Aucune donnée reçue");
            return;
        }

        if (chargementClients) {
            traiterClients(resultatJson);
        } else {
            traiterLocations(resultatJson);
        }
    }

    private void traiterClients(String json) {
        try {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType();
            tousLesClients = gson.fromJson(json, type);
            filtrerClients("");
        } catch (Exception e) {
            Log.d("mydebug", ">>> Erreur parsing clients: " + e.getMessage());
            txtMessage.setText("Erreur de lecture des clients");
        }
    }

    private void traiterLocations(String json) {
        try {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<HashMap<String, Object>>>(){}.getType();
            ArrayList<HashMap<String, Object>> locations = gson.fromJson(json, type);

            if (locations == null || locations.isEmpty()) {
                txtMessage.setText("Aucune location pour ce client");
                return;
            }

            ArrayList<HashMap<String, String>> listeData = new ArrayList<>();
            for (HashMap<String, Object> location : locations) {
                HashMap<String, String> map = new HashMap<>();
                map.put("ligne1", "Location #" + location.get("rentalId"));
                String date = location.get("rentalDate") != null ? String.valueOf(location.get("rentalDate")) : "N/A";
                map.put("ligne2", "Date : " + date.substring(0, Math.min(10, date.length())));
                listeData.add(map);
            }

            SimpleAdapter adapter = new SimpleAdapter(
                this,
                listeData,
                android.R.layout.simple_list_item_2,
                new String[]{"ligne1", "ligne2"},
                new int[]{android.R.id.text1, android.R.id.text2}
            ) {
                @Override
                public View getView(int position, View convertView, ViewGroup parent) {
                    View view = super.getView(position, convertView, parent);
                    TextView t1 = view.findViewById(android.R.id.text1);
                    TextView t2 = view.findViewById(android.R.id.text2);
                    if (t1 != null) t1.setTextColor(0xFF333333);
                    if (t2 != null) t2.setTextColor(0xFF7C4DFF);
                    return view;
                }
            };

            listViewLocations.setAdapter(adapter);

        } catch (Exception e) {
            Log.d("mydebug", ">>> Erreur parsing locations: " + e.getMessage());
            txtMessage.setText("Erreur de lecture des locations");
        }
    }
}
