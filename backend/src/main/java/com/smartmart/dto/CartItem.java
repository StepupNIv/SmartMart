package com.smartmart.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {
    private Long productId;
    private String productName;
    private int quantity;
    private double unitPrice;

    public double getSubtotal() {
        return unitPrice * quantity;
    }
}
