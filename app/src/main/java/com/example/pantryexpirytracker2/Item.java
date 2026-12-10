package com.example.pantryexpirytracker2;

public class Item {
    private int itemId;
    private int categoryId;
    private String categoryName; //table categories (join)
    private String name;
    private int quantity;
    private String unit;
    private String storage;
    private String expiryDate;
    private String status;

    public Item(int itemId, int categoryId, String categoryName, String name,
                int quantity, String unit, String storage, String expiryDate, String status, String string) {
        this.itemId = itemId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.quantity = quantity;
        this.unit = unit;
        this.storage = storage;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    //getters for each attribute in item table
    public int getItemId() { return itemId; }
    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public String getName() { return name; }
    public int getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public String getStorage() { return storage; }
    public String getExpiryDate() { return expiryDate; }
    public String getStatus() { return status; }
}