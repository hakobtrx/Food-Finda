package com.foodfinda.models;

import java.time.LocalDateTime;

public class FoodOrder {
    private final int id;
    private final String customerName;
    private final Restaurant restaurant;
    private Location deliveryLocation;
    private final String item;
    private final boolean urgent;
    private final LocalDateTime placedAt;
    private Rider rider;
    private OrderStatus status = OrderStatus.PLACED;
    private double total;
    private String paymentMethod = "Cash on delivery";
    private String deliveryAddress = "Demo address";
    private String customerPhone = "";
    private String deliveryNote = "";

    public FoodOrder(int id, String customerName, Restaurant restaurant, Location deliveryLocation,
                     String item, boolean urgent, LocalDateTime placedAt) {
        this.id = id;
        this.customerName = customerName;
        this.restaurant = restaurant;
        this.deliveryLocation = deliveryLocation;
        this.item = item;
        this.urgent = urgent;
        this.placedAt = placedAt;
    }

    public int getId() { return id; }
    public String getCustomerName() { return customerName; }
    public Restaurant getRestaurant() { return restaurant; }
    public Location getDeliveryLocation() { return deliveryLocation; }
    public void setDeliveryLocation(Location deliveryLocation) { this.deliveryLocation = deliveryLocation; }
    public String getItem() { return item; }
    public boolean isUrgent() { return urgent; }
    public LocalDateTime getPlacedAt() { return placedAt; }
    public Rider getRider() { return rider; }
    public void setRider(Rider rider) { this.rider = rider; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone == null ? "" : customerPhone.trim(); }
    public String getDeliveryNote() { return deliveryNote; }
    public void setDeliveryNote(String deliveryNote) { this.deliveryNote = deliveryNote == null ? "" : deliveryNote.trim(); }
}
