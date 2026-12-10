package com.example.entity;

import java.time.LocalDate;

/** Read model for the customer detail query. */
public class FlowerCatalogEntry extends Flower {
    private String status;
    private String occasion;
    private String merchantName;
    private LocalDate earliestDeliveryDate;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public LocalDate getEarliestDeliveryDate() {
        return earliestDeliveryDate;
    }

    public void setEarliestDeliveryDate(LocalDate earliestDeliveryDate) {
        this.earliestDeliveryDate = earliestDeliveryDate;
    }
}
