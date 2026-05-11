package com.example.applicationrftggth;

import android.content.Context;
import android.os.AsyncTask;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

public class LoginTask extends AsyncTask<String, Void, String> {

    private LoginTaskListener listener;
    private Context context;

    public interface LoginTaskListener {
        void onLoginSuccess(int customerId, String token);
        void onLoginError(String error);
    }

    public LoginTask(Context context, LoginTaskListener listener) {
        this.context = context;
        this.listener = listener;
    }

    @Override
    protected String doInBackground(String... params) {
        String email = params[0];
        String password = params[1];
        String baseUrl = params.length > 2 ? params[2] : "http://10.0.2.2:8180";

        try {
            URL url = new URL(baseUrl + "/customers/verify");
            Log.d("mydebug", ">>> LoginTask - URL: " + url.toString());

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "application/json");
            connection.setDoOutput(true);
            connection.setConnectTimeout(15000); // 15 secondes
            connection.setReadTimeout(15000);

            // Créer le JSON avec email et password crypté en MD5
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("email", email);
            String passwordCrypte = encrypterChaineMD5(password);
            jsonBody.put("password", passwordCrypte);

            // Envoyer le JSON
            OutputStream os = connection.getOutputStream();
            os.write(jsonBody.toString().getBytes("UTF-8"));
            os.close();

            int responseCode = connection.getResponseCode();
            Log.d("mydebug", ">>> LoginTask - Response Code: " + responseCode);

            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                    new java.io.InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String ligne;
                while ((ligne = reader.readLine()) != null) {
                    response.append(ligne);
                }
                reader.close();

                Log.d("mydebug", ">>> LoginTask - Response: " + response.toString());

                // Parser la réponse JSON pour extraire le customerId
                JSONObject jsonResponse = new JSONObject(response.toString());
                int customerId = jsonResponse.getInt("customerId");

                // Si customerId == -1, c'est un échec de connexion
                if (customerId == -1) {
                    return "ERROR:Email ou mot de passe incorrect";
                }

                return "SUCCESS:" + customerId;

            } else {
                return "ERROR:Erreur serveur (code " + responseCode + ")";
            }

        } catch (Exception e) {
            Log.d("mydebug", ">>> LoginTask - Exception: " + e.toString());
            return "ERROR:Erreur de connexion : " + e.getMessage();
        }
    }

    // Encryptage en MD5
    private String encrypterChaineMD5(String chaine) {
        byte[] chaineBytes = chaine.getBytes();
        byte[] hash = null;
        try {
            hash = MessageDigest.getInstance("MD5").digest(chaineBytes);
        } catch (Exception e) {
            e.printStackTrace();
        }
        StringBuffer hashString = new StringBuffer();
        for (int i = 0; i < hash.length; ++i) {
            String hex = Integer.toHexString(hash[i]);
            if (hex.length() == 1) {
                hashString.append('0');
                hashString.append(hex.charAt(hex.length() - 1));
            } else {
                hashString.append(hex.substring(hex.length() - 2));
            }
        }
        return hashString.toString();
    }

    @Override
    protected void onPostExecute(String result) {
        if (result.startsWith("SUCCESS:")) {
            int customerId = Integer.parseInt(result.substring(8));
            listener.onLoginSuccess(customerId, "");
        } else if (result.startsWith("ERROR:")) {
            String error = result.substring(6);
            listener.onLoginError(error);
        }
    }
}
