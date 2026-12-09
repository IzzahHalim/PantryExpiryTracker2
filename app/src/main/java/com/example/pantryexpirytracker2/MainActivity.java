package com.example.pantryexpirytracker2;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private AppCompatButton btnTabFridge, btnTabFreezer, btnTabPantry;
    private RecyclerView rvGroceries;
    private TextView tvEmptyState;
    private ImageButton navGroceries, navExpiring, navAddEdit, navShopping;

    private DBHelper dbHelper;
    private ItemAdapter itemAdapter;
    private String currentStorage = "FRIDGE"; // Tab lalai semasa aplikasi dibuka

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DBHelper(this);

        // Sambung komponen UI
        btnTabFridge = findViewById(R.id.btnTabFridge);
        btnTabFreezer = findViewById(R.id.btnTabFreezer);
        btnTabPantry = findViewById(R.id.btnTabPantry);
        rvGroceries = findViewById(R.id.rvGroceries);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        navGroceries = findViewById(R.id.navGroceries);
        navExpiring = findViewById(R.id.navExpiring);
        navAddEdit = findViewById(R.id.navAddEdit);
        navShopping = findViewById(R.id.navShopping);

        // Sediakan RecyclerView & Adapter
        rvGroceries.setLayoutManager(new LinearLayoutManager(this));
        itemAdapter = new ItemAdapter(this, new ArrayList<>(), new ItemAdapter.OnItemActionListener() {
            @Override
            public void onUpdateItem(Item item) {
                // Akan disambung ke AddEditActivity oleh ahli kumpulan yang membuat skrin Edit List
                Toast.makeText(MainActivity.this, "Update: " + item.getName(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onMarkAsUsed(Item item) {
                dbHelper.updateItemStatus(item.getItemId(), "USED");
                Toast.makeText(MainActivity.this, item.getName() + " marked as Used", Toast.LENGTH_SHORT).show();
                loadItemsByStorage(currentStorage);
            }

            @Override
            public void onMarkAsDiscarded(Item item) {
                dbHelper.updateItemStatus(item.getItemId(), "DISCARDED");
                Toast.makeText(MainActivity.this, item.getName() + " marked as Discarded", Toast.LENGTH_SHORT).show();
                loadItemsByStorage(currentStorage);
            }

            @Override
            public void onDeleteItem(Item item) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Delete Item")
                        .setMessage("Are you sure you want to delete " + item.getName() + "?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            dbHelper.deleteItem(item.getItemId());
                            Toast.makeText(MainActivity.this, "Item deleted", Toast.LENGTH_SHORT).show();
                            loadItemsByStorage(currentStorage);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        rvGroceries.setAdapter(itemAdapter);

        // Klik Tab Fridge / Freezer / Pantry
        btnTabFridge.setOnClickListener(v -> selectStorageTab("FRIDGE"));
        btnTabFreezer.setOnClickListener(v -> selectStorageTab("FREEZER"));
        btnTabPantry.setOnClickListener(v -> selectStorageTab("PANTRY"));

        // Navigasi Bawah (Akan disambung ke Activity rakan sepasukan bila fail mereka siap)
        navExpiring.setOnClickListener(v ->
                Toast.makeText(this, "Expiring Soon screen (Akan disambung)", Toast.LENGTH_SHORT).show());
        navAddEdit.setOnClickListener(v ->
                Toast.makeText(this, "Add/Edit screen (Akan disambung)", Toast.LENGTH_SHORT).show());
        navShopping.setOnClickListener(v ->
                Toast.makeText(this, "Shopping List screen (Akan disambung)", Toast.LENGTH_SHORT).show());

        // Muat data awal untuk Fridge
        selectStorageTab("FRIDGE");
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Muat semula data setiap kali pengguna kembali ke skrin utama
        loadItemsByStorage(currentStorage);
    }

    private void selectStorageTab(String storage) {
        currentStorage = storage;

        // Tetapkan semula semua butang tab kepada tidak aktif
        setTabStyle(btnTabFridge, storage.equals("FRIDGE"));
        setTabStyle(btnTabFreezer, storage.equals("FREEZER"));
        setTabStyle(btnTabPantry, storage.equals("PANTRY"));

        loadItemsByStorage(storage);
    }

    private void setTabStyle(AppCompatButton button, boolean isActive) {
        if (isActive) {
            button.setBackgroundResource(R.drawable.bg_tab_active);
            button.setTextColor(ContextCompat.getColor(this, R.color.warm_brown));
        } else {
            button.setBackgroundResource(R.drawable.bg_tab_inactive);
            button.setTextColor(ContextCompat.getColor(this, R.color.pastel_yellow));
        }
    }

    private void loadItemsByStorage(String storage) {
        List<Item> items = dbHelper.getActiveItemsByStorage(storage);
        itemAdapter.updateList(items);

        if (items.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvGroceries.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvGroceries.setVisibility(View.VISIBLE);
        }
    }
}