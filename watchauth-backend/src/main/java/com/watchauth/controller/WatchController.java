package com.watchauth.controller;

import com.watchauth.model.Watch;
import com.watchauth.service.WatchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Validated
public class WatchController {

    private final WatchService watchService;

    public WatchController(WatchService watchService) {
        this.watchService = watchService;
    }

    public record MintWatchRequest(
            @NotBlank String serialNo,
            @NotBlank String model,
            @NotBlank String nfcHash
    ) {}

    public record TransferWatchRequest(
            @NotBlank String newOwner
    ) {}

    public record VerifyRequest(
            @NotBlank String watchId,
            @NotBlank String nonce,
            @NotBlank String nfcResponse,
            @NotBlank String phoneId
    ) {}

    @PostMapping("/watches/mint")
    public ResponseEntity<Watch> mintWatch(@Valid @RequestBody MintWatchRequest request) throws Exception {
        // Backend trusts JWT / API gateway to supply current user when needed; for demo we pass empty ownerId
        Watch watch = watchService.mintWatch(request.serialNo(), request.model(), request.nfcHash(), "");
        return ResponseEntity.status(HttpStatus.CREATED).body(watch);
    }

    @PostMapping("/watches/transfer/{watchId}")
    public ResponseEntity<Watch> transferWatch(@PathVariable String watchId,
                                               @Valid @RequestBody TransferWatchRequest request) throws Exception {
        Watch watch = watchService.transferWatch(watchId, request.newOwner());
        return ResponseEntity.ok(watch);
    }

    @GetMapping("/watches/{watchId}")
    public ResponseEntity<Watch> getWatch(@PathVariable String watchId) throws Exception {
        Watch watch = watchService.getWatch(watchId);
        return ResponseEntity.ok(watch);
    }

    @GetMapping("/watches")
    public ResponseEntity<List<Watch>> getAllWatches() throws Exception {
        List<Watch> watches = watchService.getAllWatches();
        return ResponseEntity.ok(watches);
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verify(@Valid @RequestBody VerifyRequest request) throws Exception {
        // In Flutter, you compute SHA256(nonce + signedResponse) -> nfcResponseHash
        String nfcResponseHash = request.nfcResponse();
        boolean authentic = watchService.verifyNfcScan(request.watchId(), nfcResponseHash);

        Map<String, Object> body = new HashMap<>();
        body.put("watchId", request.watchId());
        body.put("authentic", authentic);
        body.put("status", authentic ? "AUTHENTIC" : "FAKE_OR_SUSPICIOUS");
        body.put("phoneId", request.phoneId());

        return ResponseEntity.ok(body);
    }
}

