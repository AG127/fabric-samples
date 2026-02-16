package com.watchauth.chaincode;

import com.owlike.genson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

public class Watch {

    public enum Status {
        AUTHENTIC,
        STOLEN,
        FAKE,
        SUSPICIOUS
    }

    public static class TransferEvent {
        private final String timestamp;
        private final String from;
        private final String to;
        private final String txId;

        public TransferEvent(
                @JsonProperty("timestamp") String timestamp,
                @JsonProperty("from") String from,
                @JsonProperty("to") String to,
                @JsonProperty("txId") String txId
        ) {
            this.timestamp = timestamp;
            this.from = from;
            this.to = to;
            this.txId = txId;
        }

        public String getTimestamp() {
            return timestamp;
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        public String getTxId() {
            return txId;
        }
    }

    private String watchId;
    private String serialNo;
    private String model;
    private String nfcHash;
    private String currentOwner;
    private Status status;
    private List<TransferEvent> history;

    public Watch(
            @JsonProperty("watchId") String watchId,
            @JsonProperty("serialNo") String serialNo,
            @JsonProperty("model") String model,
            @JsonProperty("nfcHash") String nfcHash,
            @JsonProperty("currentOwner") String currentOwner,
            @JsonProperty("status") Status status,
            @JsonProperty("history") List<TransferEvent> history
    ) {
        this.watchId = watchId;
        this.serialNo = serialNo;
        this.model = model;
        this.nfcHash = nfcHash;
        this.currentOwner = currentOwner;
        this.status = status;
        this.history = history != null ? history : new ArrayList<>();
    }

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

    public void addHistoryEvent(TransferEvent event) {
        if (this.history == null) {
            this.history = new ArrayList<>();
        }
        this.history.add(event);
    }
}

