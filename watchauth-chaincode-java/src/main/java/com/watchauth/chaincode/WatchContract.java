package com.watchauth.chaincode;

import com.owlike.genson.Genson;
import org.hyperledger.fabric.contract.Context;
import org.hyperledger.fabric.contract.ContractInterface;
import org.hyperledger.fabric.contract.annotation.Contract;
import org.hyperledger.fabric.contract.annotation.Default;
import org.hyperledger.fabric.contract.annotation.Info;
import org.hyperledger.fabric.contract.annotation.License;
import org.hyperledger.fabric.contract.annotation.Transaction;
import org.hyperledger.fabric.shim.ChaincodeException;
import org.hyperledger.fabric.shim.ChaincodeStub;
import org.hyperledger.fabric.shim.ledger.KeyValue;
import org.hyperledger.fabric.shim.ledger.QueryResultsIterator;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Contract(
        name = "WatchContract",
        info = @Info(
                title = "Watch Authentication Contract",
                description = "Chaincode for minting and transferring luxury watch assets with NFC verification",
                version = "1.0.0",
                license = @License(
                        name = "Apache-2.0",
                        url = "http://www.apache.org/licenses/LICENSE-2.0.html"
                )
        )
)
@Default
public final class WatchContract implements ContractInterface {

    private enum WatchErrors {
        WATCH_NOT_FOUND,
        WATCH_ALREADY_EXISTS,
        UNAUTHORIZED_CLIENT,
        INVALID_ARGUMENT
    }

    private static final Genson genson = new Genson();

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public void initLedger(final Context ctx) {
        // Optional: seed with no-op or sample data if needed
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public Watch mintWatch(final Context ctx, final String serialNo, final String model, final String nfcHash) {
        if (isNullOrEmpty(serialNo) || isNullOrEmpty(model) || isNullOrEmpty(nfcHash)) {
            throw new ChaincodeException("serialNo, model, and nfcHash must be non-empty",
                    WatchErrors.INVALID_ARGUMENT.toString());
        }

        final ChaincodeStub stub = ctx.getStub();

        // Simple org-based restriction: only Org1MSP or Org2MSP are allowed as per endorsement policy
        final String mspId = ctx.getClientIdentity().getMSPID();
        if (!"Org1MSP".equals(mspId) && !"Org2MSP".equals(mspId)) {
            throw new ChaincodeException("Client not authorized to mint watch",
                    WatchErrors.UNAUTHORIZED_CLIENT.toString());
        }

        final String watchId = UUID.randomUUID().toString();

        if (watchExists(ctx, watchId)) {
            throw new ChaincodeException("Watch with generated id already exists: " + watchId,
                    WatchErrors.WATCH_ALREADY_EXISTS.toString());
        }

        final String txId = stub.getTxId();
        final String timestamp = getTxTimestampIso(stub);

        Watch.TransferEvent event = new Watch.TransferEvent(
                timestamp,
                "",
                ctx.getClientIdentity().getId(),
                txId
        );

        List<Watch.TransferEvent> history = new ArrayList<>();
        history.add(event);

        Watch watch = new Watch(
                watchId,
                serialNo,
                model,
                nfcHash,
                ctx.getClientIdentity().getId(),
                Watch.Status.AUTHENTIC,
                history
        );

        String assetJson = genson.serialize(watch);
        stub.putStringState(watchId, assetJson);

        return watch;
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public Watch transferWatch(final Context ctx, final String watchId, final String newOwner) {
        if (isNullOrEmpty(watchId) || isNullOrEmpty(newOwner)) {
            throw new ChaincodeException("watchId and newOwner must be non-empty",
                    WatchErrors.INVALID_ARGUMENT.toString());
        }

        final ChaincodeStub stub = ctx.getStub();

        Watch existing = getWatchInternal(ctx, watchId);

        final String currentClient = ctx.getClientIdentity().getId();
        if (!currentClient.equals(existing.getCurrentOwner())) {
            throw new ChaincodeException("Only current owner can transfer the watch",
                    WatchErrors.UNAUTHORIZED_CLIENT.toString());
        }

        final String txId = stub.getTxId();
        final String timestamp = getTxTimestampIso(stub);

        existing.addHistoryEvent(new Watch.TransferEvent(
                timestamp,
                existing.getCurrentOwner(),
                newOwner,
                txId
        ));
        existing.setCurrentOwner(newOwner);

        String updatedJson = genson.serialize(existing);
        stub.putStringState(watchId, updatedJson);

        return existing;
    }

    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public Watch getWatch(final Context ctx, final String watchId) {
        if (isNullOrEmpty(watchId)) {
            throw new ChaincodeException("watchId must be non-empty",
                    WatchErrors.INVALID_ARGUMENT.toString());
        }
        return getWatchInternal(ctx, watchId);
    }

    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public Watch[] getAllWatches(final Context ctx) {
        ChaincodeStub stub = ctx.getStub();
        List<Watch> result = new ArrayList<>();

        QueryResultsIterator<KeyValue> iter = stub.getStateByRange("", "");
        try {
            for (KeyValue kv : iter) {
                String json = kv.getStringValue();
                if (json == null || json.isEmpty()) {
                    continue;
                }
                Watch watch = genson.deserialize(json, Watch.class);
                result.add(watch);
            }
        } finally {
            try {
                iter.close();
            } catch (Exception e) {
                // Swallow close exception to avoid impacting chaincode execution
            }
        }

        return result.toArray(new Watch[0]);
    }

    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public boolean verifyNfcScan(final Context ctx, final String watchId, final String nfcResponseHash) {
        if (isNullOrEmpty(watchId) || isNullOrEmpty(nfcResponseHash)) {
            throw new ChaincodeException("watchId and nfcResponseHash must be non-empty",
                    WatchErrors.INVALID_ARGUMENT.toString());
        }

        final ChaincodeStub stub = ctx.getStub();
        Watch watch = getWatchInternal(ctx, watchId);

        boolean match = nfcResponseHash.equals(watch.getNfcHash());

        // For now we simply return true/false; status adjustments (e.g. SUSPICIOUS) can be done
        // at the application layer or by extending this contract.
        // You could optionally append a verification event to history or another log asset.

        // Example: mark as suspicious on mismatch but do not overwrite original status AUTHENTIC/STOLEN
        if (!match && watch.getStatus() == Watch.Status.AUTHENTIC) {
            watch.setStatus(Watch.Status.SUSPICIOUS);
            String updatedJson = genson.serialize(watch);
            stub.putStringState(watchId, updatedJson);
        }

        return match;
    }

    private boolean watchExists(final Context ctx, final String watchId) {
        ChaincodeStub stub = ctx.getStub();
        String json = stub.getStringState(watchId);
        return json != null && !json.isEmpty();
    }

    private Watch getWatchInternal(final Context ctx, final String watchId) {
        ChaincodeStub stub = ctx.getStub();
        String json = stub.getStringState(watchId);
        if (json == null || json.isEmpty()) {
            throw new ChaincodeException("Watch " + watchId + " does not exist",
                    WatchErrors.WATCH_NOT_FOUND.toString());
        }
        return genson.deserialize(json, Watch.class);
    }

    private static String getTxTimestampIso(final ChaincodeStub stub) {
        Instant ts = stub.getTxTimestamp();
        return DateTimeFormatter.ISO_INSTANT.format(ts);
        }

    private static boolean isNullOrEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}

