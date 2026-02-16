## WatchAuth Backend (Spring Boot + Fabric Gateway)

### Prerequisites

- Java 17
- Maven 3.9+
- Existing Fabric test network from `fabric-samples/test-network` with:
  - channel `mychannel`
  - Org1 crypto under `organizations/peerOrganizations/org1.example.com`

### 1. Start / Restart Fabric Test Network

From `fabric-samples/test-network`:

```bash
./network.sh down
./network.sh up createChannel
```

### 2. Deploy Java Chaincode (WatchContract)

The Java chaincode project is in `../watchauth-chaincode-java`.

From `fabric-samples/test-network`:

```bash
chmod +x deploy-chaincode.sh
./deploy-chaincode.sh
```

This deploys chaincode named `watchauth` to channel `mychannel` with endorsement policy:

`OR('Org1MSP.member','Org2MSP.member')`

### 3. Build and Run Spring Boot Backend

From `fabric-samples/watchauth-backend`:

```bash
mvn -DskipTests package
java -jar target/watchauth-backend-1.0.0.jar
```

Backend defaults (see `src/main/resources/application.yml`):

- Port: `8080`
- Fabric channel: `mychannel`
- Chaincode: `watchauth`
- Org MSP: `Org1MSP`

### 4. Authentication

All `/api/**` endpoints require a JWT `Authorization` header:

```text
Authorization: Bearer <your-jwt>
```

For demo purposes, tokens must be signed with HS256 using the secret in `security.jwt.secret` in `application.yml`.

### 5. REST Endpoints

Base URL: `http://localhost:8080`

All responses are JSON.

- `POST /api/watches/mint`
  - Body:
    ```json
    { "serialNo": "SN123", "model": "Rolex Submariner", "nfcHash": "<64-char SHA256 hex>" }
    ```
- `POST /api/watches/transfer/{watchId}`
  - Body:
    ```json
    { "newOwner": "customer-123" }
    ```
- `GET /api/watches/{watchId}`
- `GET /api/watches`
- `POST /api/verify`
  - Body:
    ```json
    { "watchId": "<id>", "nonce": "<nonce>", "nfcResponse": "<sha256(nonce+signedResponse)>", "phoneId": "<device-id>" }
    ```

Rate limit: max 30 `/api/verify` calls per IP per minute (HTTP 429 if exceeded).

