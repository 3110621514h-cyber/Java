package com.example.entity;

/** 商品、客户、供货商和售后供货商的联表查询结果。 */
public class ProductTrace {
    private Integer productId;
    private String productName;
    private String customerName;
    private String supplierName;
    private String serviceSupplierName;
    private Integer quantity;
    private String afterSalesStatus;

    public Integer getProductId() { return productId; }
    public void setProductId(Integer productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getServiceSupplierName() { return serviceSupplierName; }
    public void setServiceSupplierName(String serviceSupplierName) { this.serviceSupplierName = serviceSupplierName; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getAfterSalesStatus() { return afterSalesStatus; }
    public void setAfterSalesStatus(String afterSalesStatus) { this.afterSalesStatus = afterSalesStatus; }
}
