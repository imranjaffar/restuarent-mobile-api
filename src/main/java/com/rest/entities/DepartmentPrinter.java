package com.rest.entities;

import jakarta.persistence.*;

@Entity
@Table(
        name = "department_printers",
        uniqueConstraints = @UniqueConstraint(columnNames = "department")
)
public class DepartmentPrinter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String department;

    @Column(nullable = false)
    private String printerName;

    @Column(nullable = false)
    private String ipAddress;

    @Column(nullable = false)
    private int port = 9100;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean autoPrint = true;

    public Long getId() {
        return id;
    }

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

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isAutoPrint() {
        return autoPrint;
    }

    public void setAutoPrint(boolean autoPrint) {
        this.autoPrint = autoPrint;
    }
}
