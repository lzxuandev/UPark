package com.assignment.upark;

import java.util.Date;
import java.util.UUID;

//  to create a permit object
public class PermitObjectActivity {
//  Permit's attributes, declared as variables
    public static final String TYPE_SHORT="SHORT-TERM";
    public static final String TYPE_LONG="LONG-TERM";
    public static final String STATUS_ACTIVE="ACTIVE";
    public static final String STATUS_PENDING="PENDING";
    public static final String STATUS_EXPIRED="EXPIRED";
    public static final String STATUS_UNPAID="UNPAID";
    public static final String STATUS_REVOKED="REVOKED";

//  generate random numbers and letters as permit Id
    private String permitId = UUID.randomUUID().toString().substring(0,8).toUpperCase();
    private String permitType="";
    private String permitStatus=STATUS_PENDING;
    private String paymentStatus=STATUS_UNPAID;
    private String userId="";
    private String vehicleId="";
    private String vehiclePlate="";
    private Date startDate=new Date();
    private Date expiryDate=new Date();
    private long priceCents;

//  Constructor to create object
    public PermitObjectActivity(){
    }

// this function will determine which status should be classified as "ACTIVE","PENDING" or "EXPIRED"
// in the tabs filter layouts
    public String getDisplayStatus(){
        Date currentDate=new Date();
        if (STATUS_REVOKED.equals(permitStatus)) return "EXPIRED";
        if (expiryDate!=null && currentDate.after(expiryDate)) return "EXPIRED";
        if (STATUS_PENDING.equals(permitStatus)|| STATUS_UNPAID.equals(paymentStatus)){
            return "PENDING";
        }
        if (startDate!=null && currentDate.before(startDate)) return "PENDING";
        return STATUS_ACTIVE.equals(permitStatus)?"ACTIVE":"PENDING";
    }

//  To get and set all permit object's variables
    public void setPermitId(String permitId){
        this.permitId=permitId;
    }
    public String getPermitId(){
        return permitId;
    }

    public void setPermitType(String permitType){
        this.permitType=permitType;
    }
    public String getPermitType(){
        return permitType;
    }

    public void setPermitStatus(String permitStatus){
        this.permitStatus=permitStatus;
    }
    public String getPermitStatus(){
        return permitStatus;
    }

    public void setPaymentStatus(String paymentStatus){
        this.paymentStatus=paymentStatus;
    }
    public String getPaymentStatus(){
        return paymentStatus;
    }

    public void setUserId(String userId){
        this.userId=userId;
    }
    public String getUserId(){
        return userId;
    }

    public void setVehicleId(String vehicleId){
        this.vehicleId=vehicleId;
    }
    public String getVehicleId(){
        return vehicleId;
    }

    public void setVehiclePlate(String vehiclePlate){
        this.vehiclePlate=vehiclePlate;
    }
    public String getVehiclePlate(){
        return vehiclePlate;
    }

    public void setStartDate(Date startDate){
        this.startDate=startDate;
    }
    public Date getStartDate(){
        return startDate;
    }

    public void setExpiryDate(Date endDate){
        this.expiryDate=endDate;
    }
    public Date getExpiryDate(){
        return expiryDate;
    }

    public void setPriceCents(Long priceCents) {
        this.priceCents = priceCents;
    }
    public Long getPriceCents(){
        return priceCents;
    }

}
