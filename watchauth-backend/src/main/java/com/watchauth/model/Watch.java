package com.watchauth.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.ArrayList;
import java.util.List;

public class Watch {

    public enum Status {
        AUTHENTIC,
        STOLEN,
        FAKE,
        SUSPICIOUS
    }

    private String watchId;

    @NotBlank
    private String serialNo;

    @NotBlank
    private String model;

    @NotBlank
    @Pattern(regexp = "^[A-Fa-f0-9]{64}$", message = "nfcHash must be a 64-character hex SHA-256 string")
    private String nfcHash;

    private String currentOwner;

    private Status status;

    private List<TransferEvent> history = new ArrayList<>();

    public String getWatchId() {
        return watchId;
    }

    public void setWatchId(String watchId) {
        this.watchId = watchId;
    }

    public String getSerialNo() {
        return serialNo;
    }

    public void setSerialNo(String serialNo) {
        this.serialNo = serialNo;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getNfcHash() {
        return nfcHash;
    }

    public void setNfcHash(String nfcHash) {
        this.nfcHash = nfcHash;
    }

    public String getCurrentOwner() {
        return currentOwner;
    }

    public void setCurrentOwner(String currentOwner) {
        this.currentOwner = currentOwner;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public List<TransferEvent> getHistory() {
        return history;
    }

    public void setHistory(List<TransferEvent> history) {
        this.history = history;
    }
}

