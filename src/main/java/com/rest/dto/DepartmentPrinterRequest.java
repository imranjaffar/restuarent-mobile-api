package com.rest.dto;

public class DepartmentPrinterRequest {

    private String department;
    private String printerName;
    private String ipAddress;
    private Integer port;
    private Boolean active;
    private Boolean autoPrint;

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPrinterName() {
        return printerName;
    }

    public void setPrinterName(String printerName) {
        this.printerName = printerName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Boolean getAutoPrint() {
        return autoPrint;
    }

    public void setAutoPrint(Boolean autoPrint) {
        this.autoPrint = autoPrint;
    }
}
