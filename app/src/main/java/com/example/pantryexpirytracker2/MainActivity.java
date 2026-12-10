package com.example.pantryexpirytracker2;

import android.app.AlertDialog;
import android.content.Intent;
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
    private String currentStorage = "FRIDGE"; //default tab when app run

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DBHelper(this);

        //connect the UI component
        btnTabFridge = findViewById(R.id.btnTabFridge);
        btnTabFreezer = findViewById(R.id.btnTabFreezer);
        btnTabPantry = findViewById(R.id.btnTabPantry);
        rvGroceries = findViewById(R.id.rvGroceries);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        navGroceries = findViewById(R.id.navGroceries);
        navExpiring = findViewById(R.id.navExpiring);
        navAddEdit = findViewById(R.id.navAddEdit);
        navShopping = findViewById(R.id.navShopping);

        //RecyclerView & Adapter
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

        // Click tab for Fridge, Freezer and Pantry
        btnTabFridge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectStorageTab("Fridge");
            }
        });

        btnTabFreezer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectStorageTab("Freezer");
            }
        });

        btnTabPantry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectStorageTab("Pantry");
            }
        });

        // Footer navigation bar
        navExpiring.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Expiring Soon screen (Akan disambung)", Toast.LENGTH_SHORT).show();
            }
        });

        navAddEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, AddEditActivity.class);
                startActivity(intent);
            }
        });

        navShopping.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Shopping List screen (Akan disambung)", Toast.LENGTH_SHORT).show();
            }
        });

        // Load initial data for Fridge
        selectStorageTab("Fridge");
    }

    @Override
    protected void onResume() {
        super.onResume();
        //Refresh data every time the user returns to the home screen
        loadItemsByStorage(currentStorage);
    }

    private void selectStorageTab(String storage) {
        currentStorage = storage;

        // Pastikan guna "Fridge", "Freezer", "Pantry" (bukan huruf besar semua)
        setTabStyle(btnTabFridge, storage.equals("Fridge"));
        setTabStyle(btnTabFreezer, storage.equals("Freezer"));
        setTabStyle(btnTabPantry, storage.equals("Pantry"));

        loadItemsByStorage(storage);
    }

    private void setTabStyle(AppCompatButton button, boolean isActive) {
        if (isActive) {
            button.setBackgroundResource(R.drawable.bg_tab_active);
            //set text color
            button.setTextColor(ContextCompat.getColor(this, R.color.warm_brown));
        } else {
            //set text color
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