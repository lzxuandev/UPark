package com.assignment.upark;

import java.util.Date;
import java.util.UUID;

public class PermitObjectActivity {
    public static final String TYPE_SHORT = "SHORT-TERM";
    public static final String TYPE_LONG = "LONG-TERM";
    public static final String TYPE_SHORT_SEM = "short_sem";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_EXPIRED = "EXPIRED";
    public static final String STATUS_UNPAID = "UNPAID";
    public static final String STATUS_REVOKED = "REVOKED";
    public static final String PAYMENT_DEMO_PAID = "PAID";

    private String permitId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    private String permitType = "";
    private String permitStatus = STATUS_PENDING;
    private String paymentStatus = STATUS_UNPAID;
    private String userId = "";
    private String vehicleId = "";
    private String vehiclePlate = "";
    private Date startDate = new Date();
    private Date expiryDate = new Date();
    private Date createdAt = new Date();
    private Long priceCents = 0L;

    public PermitObjectActivity() { }

    public String getDisplayStatus() {
        Date currentDate = new Date();
        if (STATUS_REVOKED.equals(permitStatus)) return "EXPIRED";
        if (expiryDate != null && currentDate.after(expiryDate)) return "EXPIRED";
        if (STATUS_PENDING.equals(permitStatus) || STATUS_UNPAID.equals(paymentStatus)) {
            return "PENDING";
        }
        if (startDate != null && currentDate.before(startDate)) return "PENDING";
        return STATUS_ACTIVE.equals(permitStatus) ? "ACTIVE" : "PENDING";
    }

    public void setPermitId(String permitId) { this.permitId = permitId; }
    public String getPermitId() { return permitId; }

    public void setPermitType(String permitType) { this.permitType = permitType; }
    public String getPermitType() { return permitType; }

    public void setPermitStatus(String permitStatus) { this.permitStatus = permitStatus; }
    public String getPermitStatus() { return permitStatus; }

    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getPaymentStatus() { return paymentStatus; }

    public void setUserId(String userId) { this.userId = userId; }
    public String getUserId() { return userId; }

    public void setVehicleId(String vehicleId) { this.vehicleId = vehicleId; }
    public String getVehicleId() { return vehicleId; }

    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }
    public String getVehiclePlate() { return vehiclePlate; }

    public void setStartDate(Date startDate) { this.startDate = startDate; }
    public Date getStartDate() { return startDate; }

    public void setExpiryDate(Date endDate) { this.expiryDate = endDate; }
    public Date getExpiryDate() { return expiryDate; }

    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public Date getCreatedAt() { return createdAt; }

    public void setPriceCents(Long priceCents) {
        this.priceCents = (priceCents != null) ? priceCents : 0L;
    }
    public Long getPriceCents() { return priceCents; }
}