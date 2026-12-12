package com.example.pantryexpirytracker2;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddEditActivity extends AppCompatActivity {

    private AppCompatButton btnTabItemForm, btnTabCategories;
    private ScrollView layoutItemForm;
    private LinearLayout layoutCategories;

    // Item Form component
    private EditText etItemName, etQuantity, etUnit, etExpiryDate;
    private ImageView ivItemPreview;
    private ImageButton btnUploadPhoto;
    private Spinner spinnerCategory, spinnerStorage;
    private AppCompatButton btnQtyMinus, btnQtyPlus, btnAddItem, btnUpdateItem, btnClearForm;

    // Categories component
    private EditText etCategoryName;
    private AppCompatButton btnAddCategory, btnClearCategory;
    private ListView lvCategories;

    private DBHelper dbHelper;
    private List<String[]> categoryData = new ArrayList<>(); // [0]=id, [1]=name
    private int editingItemId = -1; // -1 : add, >0 : update
    private String selectedImagePath = "";

    // 1. Launcher untuk ambil gambar dari Galeri
    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), new ActivityResultCallback<Uri>() {
                @Override
                public void onActivityResult(Uri uri) {
                    if (uri != null) {
                        String savedPath = saveUriToInternalStorage(uri);
                        if (savedPath != null) {
                            selectedImagePath = savedPath;
                            ivItemPreview.setImageURI(Uri.fromFile(new File(savedPath)));
                        }
                    }
                }
            });

    // 2. Launcher untuk tangkap gambar terus dari Kamera
    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), new ActivityResultCallback<Bitmap>() {
                @SuppressLint("ThreadConstraint")
                @Override
                public void onActivityResult(Bitmap bitmap) {
                    if (bitmap != null) {
                        String savedPath = saveBitmapToInternalStorage(bitmap);
                        if (savedPath != null) {
                            selectedImagePath = savedPath;
                            ivItemPreview.setImageBitmap(bitmap);
                        }
                    }
                }
            });

    // 3. Launcher untuk minta izin guna Kamera daripada pengguna
    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), new ActivityResultCallback<Boolean>() {
                @Override
                public void onActivityResult(Boolean isGranted) {
                    if (isGranted) {
                        takePhotoLauncher.launch(null);
                    } else {
                        Toast.makeText(AddEditActivity.this, "Camera permission is required to take photo", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit);

        dbHelper = new DBHelper(this);

        // Connect tab
        btnTabItemForm = findViewById(R.id.btnTabItemForm);
        btnTabCategories = findViewById(R.id.btnTabCategories);
        layoutItemForm = findViewById(R.id.layoutItemForm);
        layoutCategories = findViewById(R.id.layoutCategories);

        // Connect Form Items
        etItemName = findViewById(R.id.etItemName);
        ivItemPreview = findViewById(R.id.ivItemPreview);
        btnUploadPhoto = findViewById(R.id.btnUploadPhoto);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnQtyMinus = findViewById(R.id.btnQtyMinus);
        etQuantity = findViewById(R.id.etQuantity);
        btnQtyPlus = findViewById(R.id.btnQtyPlus);
        etUnit = findViewById(R.id.etUnit);
        spinnerStorage = findViewById(R.id.spinnerStorage);
        etExpiryDate = findViewById(R.id.etExpiryDate);
        btnAddItem = findViewById(R.id.btnAddItem);
        btnUpdateItem = findViewById(R.id.btnUpdateItem);
        btnClearForm = findViewById(R.id.btnClearForm);

        // Connect categories
        etCategoryName = findViewById(R.id.etCategoryName);
        btnAddCategory = findViewById(R.id.btnAddCategory);
        btnClearCategory = findViewById(R.id.btnClearCategory);
        lvCategories = findViewById(R.id.lvCategories);

        // Footer
        ImageButton navGroceries = findViewById(R.id.navGroceries);
        navGroceries.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Spinner for storage : Fridge, Freezer, Pantry
        String[] storages = {"Fridge", "Freezer", "Pantry"};
        ArrayAdapter<String> storageAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, storages);
        spinnerStorage.setAdapter(storageAdapter);

        // Load Category list from SQLite
        loadCategories();

        // Upload Photo Button (Camera or Gallery)
        btnUploadPhoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String[] options = {"Take Photo (Camera)", "Choose from Gallery"};
                new AlertDialog.Builder(AddEditActivity.this)
                        .setTitle("Upload Item Photo")
                        .setItems(options, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (which == 0) {
                                    if (ContextCompat.checkSelfPermission(AddEditActivity.this, Manifest.permission.CAMERA)
                                            == PackageManager.PERMISSION_GRANTED) {
                                        takePhotoLauncher.launch(null);
                                    } else {
                                        requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
                                    }
                                } else {
                                    pickImageLauncher.launch("image/*");
                                }
                            }
                        })
                        .show();
            }
        });

        // Quantity Buttons ( + - )
        btnQtyPlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int qty = parseQty();
                etQuantity.setText(String.valueOf(qty + 1));
            }
        });

        btnQtyMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int qty = parseQty();
                if (qty > 1) {
                    etQuantity.setText(String.valueOf(qty - 1));
                }
            }
        });

        // Calendar Date Picker (SQLite required format: YYYY-MM-DD)
        etExpiryDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = Calendar.getInstance();
                new DatePickerDialog(AddEditActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        String formattedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        etExpiryDate.setText(formattedDate);
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        // Check if it is opened from the "Update Item" menu in MainActivity
        if (getIntent().hasExtra("ITEM_ID")) {
            editingItemId = getIntent().getIntExtra("ITEM_ID", -1);
            etItemName.setText(getIntent().getStringExtra("NAME"));
            etQuantity.setText(String.valueOf(getIntent().getIntExtra("QUANTITY", 1)));
            etUnit.setText(getIntent().getStringExtra("UNIT"));
            etExpiryDate.setText(getIntent().getStringExtra("EXPIRY_DATE"));

            String existingImagePath = getIntent().getStringExtra("IMAGE_PATH");
            if (existingImagePath != null && !existingImagePath.isEmpty()) {
                selectedImagePath = existingImagePath;
                File imgFile = new File(existingImagePath);
                if (imgFile.exists()) {
                    ivItemPreview.setImageURI(Uri.fromFile(imgFile));
                }
            }

            String storage = getIntent().getStringExtra("STORAGE");
            for (int i = 0; i < storages.length; i++) {
                if (storages[i].equalsIgnoreCase(storage)) {
                    spinnerStorage.setSelection(i);
                    break;
                }
            }
            int catId = getIntent().getIntExtra("CATEGORY_ID", -1);
            for (int i = 0; i < categoryData.size(); i++) {
                if (Integer.parseInt(categoryData.get(i)[0]) == catId) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }
        }

        // Button : Add Item
        btnAddItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveItem(false);
            }
        });

        // Button : Update Item
        btnUpdateItem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (editingItemId == -1) {
                    Toast.makeText(AddEditActivity.this, "Select an item from Groceries (⋮ > Update) first, or press Add", Toast.LENGTH_SHORT).show();
                } else {
                    saveItem(true);
                }
            }
        });

        // Button : Clear Form
        btnClearForm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearItemForm();
            }
        });

        // Change Tab Item Form / Categories
        btnTabItemForm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTopTab(true);
            }
        });

        btnTabCategories.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTopTab(false);
            }
        });

        // Button : Add Category
        btnAddCategory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String catName = etCategoryName.getText().toString().trim();
                if (catName.isEmpty()) {
                    etCategoryName.setError("Enter category name");
                    return;
                }
                long res = dbHelper.insertCategory(catName);
                if (res != -1) {
                    Toast.makeText(AddEditActivity.this, "Category added", Toast.LENGTH_SHORT).show();
                    etCategoryName.setText("");
                    loadCategories();
                } else {
                    Toast.makeText(AddEditActivity.this, "Category already exists", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnClearCategory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etCategoryName.setText("");
            }
        });

        // Click a category in the list to Edit, Long Press to Delete
        lvCategories.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final int catId = Integer.parseInt(categoryData.get(position)[0]);
                String oldName = categoryData.get(position)[1];

                final EditText input = new EditText(AddEditActivity.this);
                input.setText(oldName);
                new AlertDialog.Builder(AddEditActivity.this)
                        .setTitle("Edit Category")
                        .setView(input)
                        .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                String newName = input.getText().toString().trim();
                                if (!newName.isEmpty()) {
                                    dbHelper.updateCategory(catId, newName);
                                    loadCategories();
                                    Toast.makeText(AddEditActivity.this, "Category updated", Toast.LENGTH_SHORT).show();
                                }
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });

        lvCategories.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                final int catId = Integer.parseInt(categoryData.get(position)[0]);
                String catName = categoryData.get(position)[1];

                new AlertDialog.Builder(AddEditActivity.this)
                        .setTitle("Delete Category")
                        .setMessage("Delete '" + catName + "'?")
                        .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                boolean deleted = dbHelper.deleteCategory(catId);
                                if (deleted) {
                                    loadCategories();
                                    Toast.makeText(AddEditActivity.this, "Category deleted", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(AddEditActivity.this, "Cannot delete: Category is used by existing items!", Toast.LENGTH_LONG).show();
                                }
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            }
        });
    }

    private void switchTopTab(boolean isItemForm) {
        layoutItemForm.setVisibility(isItemForm ? View.VISIBLE : View.GONE);
        layoutCategories.setVisibility(isItemForm ? View.GONE : View.VISIBLE);

        // Refresh the latest list every time the tab is changed
        loadCategories();

        btnTabItemForm.setBackgroundResource(isItemForm ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        btnTabItemForm.setTextColor(ContextCompat.getColor(this, isItemForm ? R.color.warm_brown : R.color.pastel_yellow));

        btnTabCategories.setBackgroundResource(!isItemForm ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        btnTabCategories.setTextColor(ContextCompat.getColor(this, !isItemForm ? R.color.warm_brown : R.color.pastel_yellow));
    }

    private void loadCategories() {
        categoryData = dbHelper.getAllCategoriesList();
        List<String> names = new ArrayList<>();
        for (String[] row : categoryData) {
            names.add(row[1]);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        spinnerCategory.setAdapter(adapter);

        ArrayAdapter<String> listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names);
        lvCategories.setAdapter(listAdapter);
    }

    private int parseQty() {
        try {
            return Integer.parseInt(etQuantity.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private void saveItem(boolean isUpdate) {
        String name = etItemName.getText().toString().trim();
        String unit = etUnit.getText().toString().trim();
        String expiryDate = etExpiryDate.getText().toString().trim();
        int quantity = parseQty();

        if (name.isEmpty()) {
            etItemName.setError("Item name is required");
            return;
        }
        if (expiryDate.isEmpty()) {
            Toast.makeText(this, "Please select an expiry date", Toast.LENGTH_SHORT).show();
            return;
        }
        if (categoryData.isEmpty()) {
            Toast.makeText(this, "Please add a category first", Toast.LENGTH_SHORT).show();
            return;
        }

        int categoryId = Integer.parseInt(categoryData.get(spinnerCategory.getSelectedItemPosition())[0]);
        String storage = spinnerStorage.getSelectedItem().toString();

        if (isUpdate) {
            dbHelper.updateItem(editingItemId, categoryId, name, quantity, unit, storage, expiryDate, selectedImagePath);
            Toast.makeText(this, "Item updated!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            dbHelper.insertItem(categoryId, name, quantity, unit, storage, expiryDate, selectedImagePath);
            Toast.makeText(this, "Item added to " + storage + "!", Toast.LENGTH_SHORT).show();
            clearItemForm();
        }
    }

    private void clearItemForm() {
        editingItemId = -1;
        selectedImagePath = "";
        etItemName.setText("");
        ivItemPreview.setImageDrawable(null);
        etQuantity.setText("1");
        etUnit.setText("");
        etExpiryDate.setText("");
    }

    //store the picture from camera (bitmap)
    private String saveBitmapToInternalStorage(Bitmap bitmap) {
        try {
            File file = new File(getFilesDir(), "item_cam_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream outputStream = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream);
            outputStream.flush();
            outputStream.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    //store the picture from galeri (uri)
    private String saveUriToInternalStorage(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            if (inputStream == null) {
                return null;
            }
            File file = new File(getFilesDir(), "item_gal_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream outputStream = new FileOutputStream(file);

            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            outputStream.close();
            inputStream.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}