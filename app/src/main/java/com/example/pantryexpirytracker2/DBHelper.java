package com.example.pantryexpirytracker2;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "PantryExpiryTracker.db";
    private static final int DATABASE_VERSION = 1;

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Activate foreign key constraints
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Table for categories
        db.execSQL("CREATE TABLE categories (" +
                "category_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE" +
                ");");

        // Table for items
        db.execSQL("CREATE TABLE items (" +
                "item_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "quantity INTEGER NOT NULL DEFAULT 1 CHECK (quantity >= 0), " +
                "unit TEXT, " +
                "storage TEXT NOT NULL DEFAULT 'Pantry' CHECK (storage IN ('Fridge', 'Freezer', 'Pantry')), " +
                "expiry_date TEXT NOT NULL, " +
                "status TEXT NOT NULL DEFAULT 'IN_STOCK' CHECK (status IN ('IN_STOCK', 'USED', 'DISCARDED')), " +
                "image_path TEXT, " +
                "added_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')), " +
                "FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE RESTRICT" +
                ");");

        // Table for shopping_list
        db.execSQL("CREATE TABLE shopping_list (" +
                "list_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_id INTEGER, " +
                "item_name TEXT NOT NULL, " +
                "quantity INTEGER NOT NULL DEFAULT 1, " +
                "is_bought INTEGER NOT NULL DEFAULT 0 CHECK (is_bought IN (0, 1)), " +
                "FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE SET NULL" +
                ");");

        // Enter default categories
        insertDefaultCategories(db);
    }

    private void insertDefaultCategories(SQLiteDatabase db) {
        String[] defaultCategories = {
                "Dairy & Eggs", "Meat, Poultry & Seafood", "Vegetables & Herbs",
                "Fruits", "Grains, Noodles & Bread", "Condiments, Sauces & Pastes",
                "Frozen", "Snacks", "Drinks", "Others"
        };
        for (String category : defaultCategories) {
            ContentValues values = new ContentValues();
            values.put("name", category);
            db.insert("categories", null, values);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS shopping_list");
        db.execSQL("DROP TABLE IF EXISTS items");
        db.execSQL("DROP TABLE IF EXISTS categories");
        onCreate(db);
    }

    // 1. View pantry (all IN_STOCK items)
    public Cursor getAllInStockItems() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT i.*, c.name AS category_name " +
                "FROM items i " +
                "INNER JOIN categories c ON i.category_id = c.category_id " +
                "WHERE i.status = ? " +
                "ORDER BY i.expiry_date ASC";
        return db.rawQuery(query, new String[]{"IN_STOCK"});
    }

    // View IN_STOCK items filtered by storage ('Fridge', 'Freezer', 'Pantry')
    public List<Item> getActiveItemsByStorage(String storage) {
        List<Item> itemList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT i.item_id, i.category_id, c.name AS category_name, " +
                "i.name, i.quantity, i.unit, i.storage, i.expiry_date, i.status, i.image_path " +
                "FROM items i " +
                "INNER JOIN categories c ON i.category_id = c.category_id " +
                "WHERE i.status = 'IN_STOCK' AND i.storage = ? " +
                "ORDER BY i.expiry_date ASC";
        Cursor cursor = db.rawQuery(query, new String[]{storage});
        if (cursor.moveToFirst()) {
            do {
                Item item = new Item(
                        cursor.getInt(0),    // item_id
                        cursor.getInt(1),    // category_id
                        cursor.getString(2), // category_name
                        cursor.getString(3), // name
                        cursor.getInt(4),    // quantity
                        cursor.getString(5), // unit
                        cursor.getString(6), // storage
                        cursor.getString(7), // expiry_date
                        cursor.getString(8), // status
                        cursor.getString(9)  // image_path
                );
                itemList.add(item);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return itemList;
    }

    // 2. Add item
    public long insertItem(int categoryId, String name, int quantity, String unit, String storage, String expiryDate, String imagePath) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("category_id", categoryId);
        values.put("name", name);
        values.put("quantity", quantity);
        values.put("unit", unit);
        values.put("storage", storage);
        values.put("expiry_date", expiryDate);
        values.put("image_path", imagePath);
        return db.insert("items", null, values);
    }

    // 3. Update item
    public int updateItem(int itemId, int categoryId, String name, int quantity, String unit, String storage, String expiryDate, String imagePath) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("category_id", categoryId);
        values.put("name", name);
        values.put("quantity", quantity);
        values.put("unit", unit);
        values.put("storage", storage);
        values.put("expiry_date", expiryDate);
        values.put("image_path", imagePath);
        return db.update("items", values, "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    // 4. Delete item
    public int deleteItem(int itemId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("items", "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    // 5. Mark as used / discarded
    public int updateItemStatus(int itemId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("status", newStatus);
        return db.update("items", values, "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    // 6. View expired soon
    public Cursor getExpiringSoonItems(int daysThreshold) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT i.*, c.name AS category_name, " +
                "CAST((julianday(i.expiry_date) - julianday('now', 'localtime', 'start of day')) AS INTEGER) AS days_left " +
                "FROM items i " +
                "INNER JOIN categories c ON i.category_id = c.category_id " +
                "WHERE i.status = ? " +
                "AND date(i.expiry_date) <= date('now', 'localtime', '+' || ? || ' days') " +
                "ORDER BY i.expiry_date ASC";
        return db.rawQuery(query, new String[]{"IN_STOCK", String.valueOf(daysThreshold)});
    }

    // 7. Manage categories (Cursor untuk rakan sepasukan + List untuk AddEditActivity)
    public Cursor getAllCategories() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM categories ORDER BY category_id ASC", null);
    }

    public List<String[]> getAllCategoriesList() {
        List<String[]> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT category_id, name FROM categories ORDER BY name ASC", null);
        if (cursor.moveToFirst()) {
            do {
                list.add(new String[]{String.valueOf(cursor.getInt(0)), cursor.getString(1)});
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public long insertCategory(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        return db.insert("categories", null, values);
    }

    public int updateCategory(int categoryId, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", newName.trim());
        return db.update("categories", values, "category_id = ?", new String[]{String.valueOf(categoryId)});
    }

    public boolean deleteCategory(int categoryId) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            int rows = db.delete("categories", "category_id = ?", new String[]{String.valueOf(categoryId)});
            return rows > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // 8. Manage shopping list
    public Cursor getAllShoppingList() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM shopping_list ORDER BY is_bought ASC, list_id DESC", null);
    }

    public long insertShoppingItem(Integer itemId, String itemName, int quantity) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (itemId != null) {
            values.put("item_id", itemId);
        } else {
            values.putNull("item_id");
        }
        values.put("item_name", itemName);
        values.put("quantity", quantity);
        values.put("is_bought", 0);
        return db.insert("shopping_list", null, values);
    }

    public int updateShoppingItemBought(int listId, boolean isBought) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_bought", isBought ? 1 : 0);
        return db.update("shopping_list", values, "list_id = ?", new String[]{String.valueOf(listId)});
    }

    public int deleteShoppingItem(int listId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("shopping_list", "list_id = ?", new String[]{String.valueOf(listId)});
    }

    public int clearBoughtShoppingItems() {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("shopping_list", "is_bought = ?", new String[]{"1"});
    }
}