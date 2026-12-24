package com.example.majangrill;

/** One order as the manager sees it, with the customer and dish names already joined. */
public class OrderRow {

    private final long id;
    private final String customerName;
    private final String itemName;
    private final double unitPrice;
    private final int quantity;
    private final double total;

    public OrderRow(long id, String customerName, String itemName,
                    double unitPrice, int quantity, double total) {
        this.id = id;
        this.customerName = customerName;
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.total = total;
    }

    public long getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getItemName() {
        return itemName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getTotal() {
        return total;
    }
}
