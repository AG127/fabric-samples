package com.watchauth.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watchauth.model.TransferEvent;
import com.watchauth.model.Watch;
import org.hyperledger.fabric.client.Contract;
import org.hyperledger.fabric.client.GatewayException;
import org.hyperledger.fabric.client.SubmitException;
import org.hyperledger.fabric.client.EndorseException;
import org.hyperledger.fabric.client.CommitException;
import org.hyperledger.fabric.client.CommitStatusException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class WatchService {

    private final Contract contract;
    private final ObjectMapper objectMapper;

    public WatchService(Contract contract, ObjectMapper objectMapper) {
        this.contract = contract;
        this.objectMapper = objectMapper;
    }

    public Watch mintWatch(String serialNo, String model, String nfcHash, String ownerId)
            throws EndorseException, SubmitException, CommitStatusException, CommitException, IOException {

        byte[] response = contract.submitTransaction("mintWatch", serialNo, model, nfcHash);
        return deserializeWatch(response);
    }

    public Watch transferWatch(String watchId, String newOwner)
            throws EndorseException, SubmitException, CommitStatusException, CommitException, IOException {

        byte[] response = contract.submitTransaction("transferWatch", watchId, newOwner);
        return deserializeWatch(response);
    }

    public Watch getWatch(String watchId) throws GatewayException, IOException {
        byte[] response = contract.evaluateTransaction("getWatch", watchId);
        return deserializeWatch(response);
    }

    public List<Watch> getAllWatches() throws GatewayException, IOException {
        byte[] response = contract.evaluateTransaction("getAllWatches");
        return objectMapper.readValue(new String(response, StandardCharsets.UTF_8),
                new TypeReference<List<Watch>>() {});
    }

    public boolean verifyNfcScan(String watchId, String nfcResponseHash)
            throws EndorseException, SubmitException, CommitStatusException, CommitException {

        byte[] response = contract.submitTransaction("verifyNfcScan", watchId, nfcResponseHash);
        String result = new String(response, StandardCharsets.UTF_8);
        return Boolean.parseBoolean(result);
    }

    private Watch deserializeWatch(byte[] data) throws IOException {
        return objectMapper.readValue(new String(data, StandardCharsets.UTF_8), Watch.class);
    }
}

