package com.example.pantryexpirytracker2;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "PantryExpiryTracker.db";
    private static final int DATABASE_VERSION = 1;

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    //activeate the foreign key constraints
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        //table for categories
        db.execSQL("CREATE TABLE categories (" +
                "category_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL UNIQUE" +
                ");");

        //table for items
        db.execSQL("CREATE TABLE items (" +
                "item_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "quantity INTEGER NOT NULL DEFAULT 1 CHECK (quantity >= 0), " +
                "unit TEXT, " +
                "storage TEXT NOT NULL DEFAULT 'Pantry' CHECK (storage IN ('Fridge', 'Freezer', 'Pantry')), " +
                "expiry_date TEXT NOT NULL, " +
                "status TEXT NOT NULL DEFAULT 'IN_STOCK' CHECK (status IN ('IN_STOCK', 'USED', 'DISCARDED')), " +
                "added_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')), " +
                "FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE RESTRICT" +
                ");");

        //table for shopping_list
        db.execSQL("CREATE TABLE shopping_list (" +
                "list_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_id INTEGER, " +
                "item_name TEXT NOT NULL, " +
                "quantity INTEGER NOT NULL DEFAULT 1, " +
                "is_bought INTEGER NOT NULL DEFAULT 0 CHECK (is_bought IN (0, 1)), " +
                "FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE SET NULL" +
                ");");

        //enter default category
        insertDefaultCategories(db);
    }

    //default category
    private void insertDefaultCategories(SQLiteDatabase db) {
        String[] defaultCategories = {
                "Dairy", "Meat", "Seafood", "Vegetable", "Fruit",
                "Bakery", "Frozen", "Snack", "Drinks", "Others"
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

    //8 function system

    //1. view pantry
    public Cursor getAllInStockItems() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT i.*, c.name AS category_name " +
                "FROM items i " +
                "INNER JOIN categories c ON i.category_id = c.category_id " +
                "WHERE i.status = ? " +
                "ORDER BY i.expiry_date ASC";
        return db.rawQuery(query, new String[]{"IN_STOCK"});
    }

    //2. add item
    public long insertItem(int categoryId, String name, int quantity, String unit, String storage, String expiryDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("category_id", categoryId);
        values.put("name", name);
        values.put("quantity", quantity);
        values.put("unit", unit);
        values.put("storage", storage);
        values.put("expiry_date", expiryDate);
        return db.insert("items", null, values);
    }

    //3. update item
    public int updateItem(int itemId, int categoryId, String name, int quantity, String unit, String storage, String expiryDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("category_id", categoryId);
        values.put("name", name);
        values.put("quantity", quantity);
        values.put("unit", unit);
        values.put("storage", storage);
        values.put("expiry_date", expiryDate);
        return db.update("items", values, "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    //4. delete item
    public int deleteItem(int itemId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("items", "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    //5. mark as used (finished) /discarded (thrown away)
    public int updateItemStatus(int itemId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("status", newStatus);
        return db.update("items", values, "item_id = ?", new String[]{String.valueOf(itemId)});
    }

    //6. view expired soon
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

    //7. manage categories
    public Cursor getAllCategories() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM categories ORDER BY category_id ASC", null);
    }

    //insert new category
    public long insertCategory(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        return db.insert("categories", null, values);
    }

    //update catoegory name
    public int updateCategory(int categoryId, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", newName);
        return db.update("categories", values, "category_id = ?", new String[]{String.valueOf(categoryId)});
    }

    //delete category
    public boolean deleteCategory(int categoryId) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            int rows = db.delete("categories", "category_id = ?", new String[]{String.valueOf(categoryId)});
            return rows > 0;
        } catch (Exception e) {
            return false;
        }
    }

    //8. manage shopping list
    public Cursor getAllShoppingList() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM shopping_list ORDER BY is_bought ASC, list_id DESC", null);
    }

    //insert new shopping item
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

    //update shopping item
    public int updateShoppingItemBought(int listId, boolean isBought) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_bought", isBought ? 1 : 0);
        return db.update("shopping_list", values, "list_id = ?", new String[]{String.valueOf(listId)});
    }

    //delete shopping item
    public int deleteShoppingItem(int listId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("shopping_list", "list_id = ?", new String[]{String.valueOf(listId)});
    }

    //clear all bought shopping items
    public int clearBoughtShoppingItems() {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete("shopping_list", "is_bought = ?", new String[]{"1"});
    }

    public List<Item> getActiveItemsByStorage(String storage) {
        return java.util.Collections.emptyList();
    }
}