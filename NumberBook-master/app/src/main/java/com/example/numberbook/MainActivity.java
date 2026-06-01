package com.example.numberbook;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private Button btnLoadContacts, btnSyncContacts, btnSearch;
    private EditText etKeyword;
    private TextView tvStatus;
    private RecyclerView recyclerViewContacts;

    private ContactAdapter contactAdapter;
    private final List<Contact> localContacts = new ArrayList<>();
    private ContactApi contactApi;

    private final ActivityResultLauncher<String> contactPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    loadPhoneContacts();
                } else {
                    showMessage("Permission contacts refusée");
                    updateStatus("Autorisation nécessaire pour lire les contacts");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        setupList();
        setupApi();
        setupActions();
    }

    private void bindViews() {
        btnLoadContacts = findViewById(R.id.btnLoadContacts);
        btnSyncContacts = findViewById(R.id.btnSyncContacts);
        btnSearch = findViewById(R.id.btnSearch);
        etKeyword = findViewById(R.id.etKeyword);
        tvStatus = findViewById(R.id.tvStatus);
        recyclerViewContacts = findViewById(R.id.recyclerViewContacts);
    }

    private void setupList() {
        contactAdapter = new ContactAdapter(localContacts);
        recyclerViewContacts.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewContacts.setAdapter(contactAdapter);
    }

    private void setupApi() {
        contactApi = RetrofitClient.getClient().create(ContactApi.class);
    }

    private void setupActions() {
        btnLoadContacts.setOnClickListener(v -> requestContactsThenLoad());
        btnSyncContacts.setOnClickListener(v -> uploadContacts());
        btnSearch.setOnClickListener(v -> searchOnServer());
    }

    private void requestContactsThenLoad() {
        boolean alreadyGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED;

        if (alreadyGranted) {
            loadPhoneContacts();
        } else {
            contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void loadPhoneContacts() {
        localContacts.clear();

        String[] projection = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        try (Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )) {
            if (cursor == null) {
                updateContacts(new ArrayList<>());
                updateStatus("Aucun contact trouvé");
                return;
            }

            int nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            int phoneIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER);

            while (cursor.moveToNext()) {
                String name = cursor.getString(nameIndex);
                String phone = cursor.getString(phoneIndex);
                localContacts.add(new Contact(name, phone));
            }
        }

        updateContacts(localContacts);
        updateStatus(localContacts.size() + " contact(s) chargés depuis le téléphone");
    }

    private void uploadContacts() {
        if (localContacts.isEmpty()) {
            showMessage("Charge d'abord les contacts");
            return;
        }

        updateStatus("Synchronisation en cours...");
        final int[] successCount = {0};
        final int total = localContacts.size();

        for (Contact contact : localContacts) {
            contactApi.insertContact(contact).enqueue(new Callback<ApiResponse>() {
                @Override
                public void onResponse(@NonNull Call<ApiResponse> call, @NonNull Response<ApiResponse> response) {
                    successCount[0]++;
                    if (successCount[0] == total) {
                        updateStatus("Synchronisation terminée : " + total + " contact(s)");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse> call, @NonNull Throwable t) {
                    updateStatus("Erreur de synchronisation : " + t.getMessage());
                }
            });
        }
    }

    private void searchOnServer() {
        String keyword = etKeyword.getText().toString().trim();

        if (keyword.isEmpty()) {
            showMessage("Saisis un nom ou un numéro");
            return;
        }

        updateStatus("Recherche de : " + keyword);

        contactApi.searchContacts(keyword).enqueue(new Callback<List<Contact>>() {
            @Override
            public void onResponse(@NonNull Call<List<Contact>> call, @NonNull Response<List<Contact>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateContacts(response.body());
                    updateStatus(response.body().size() + " résultat(s) trouvé(s)");
                } else {
                    updateStatus("Aucun résultat disponible");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Contact>> call, @NonNull Throwable t) {
                updateStatus("Erreur recherche : " + t.getMessage());
            }
        });
    }

    private void updateContacts(List<Contact> contacts) {
        contactAdapter.updateData(contacts);
    }

    private void updateStatus(String message) {
        tvStatus.setText(message);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
