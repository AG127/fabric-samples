#!/bin/bash
# Quick API test script
# Usage: ./test-api.sh <JWT_TOKEN>

JWT_TOKEN=${1:-"YOUR_JWT_TOKEN_HERE"}

if [ "$JWT_TOKEN" == "YOUR_JWT_TOKEN_HERE" ]; then
    echo "Usage: ./test-api.sh <JWT_TOKEN>"
    echo "Get JWT from: https://jwt.io"
    echo "Secret: super-secret-demo-key-please-change-and-keep-64-bytes-long----------"
    exit 1
fi

BASE_URL="http://localhost:8080/api"
AUTH_HEADER="Authorization: Bearer $JWT_TOKEN"

echo "=== 1. Mint Watch ==="
MINT_RESPONSE=$(curl -s -X POST "$BASE_URL/watches/mint" \
  -H "Content-Type: application/json" \
  -H "$AUTH_HEADER" \
  -d '{
    "serialNo": "SN-DEMO-001",
    "model": "Rolex Submariner",
    "nfcHash": "a1b2c3d4e5f6789012345678901234567890abcdef1234567890abcdef123456"
  }')

echo "$MINT_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$MINT_RESPONSE"
WATCH_ID=$(echo "$MINT_RESPONSE" | grep -o '"watchId":"[^"]*' | cut -d'"' -f4)

if [ -z "$WATCH_ID" ]; then
    echo "ERROR: Failed to mint watch. Check backend is running and JWT is valid."
    exit 1
fi

echo ""
echo "Watch ID: $WATCH_ID"
echo ""

echo "=== 2. Get All Watches ==="
curl -s -X GET "$BASE_URL/watches" \
  -H "$AUTH_HEADER" | python3 -m json.tool 2>/dev/null || curl -s -X GET "$BASE_URL/watches" -H "$AUTH_HEADER"

echo ""
echo ""

echo "=== 3. Get Single Watch ==="
curl -s -X GET "$BASE_URL/watches/$WATCH_ID" \
  -H "$AUTH_HEADER" | python3 -m json.tool 2>/dev/null || curl -s -X GET "$BASE_URL/watches/$WATCH_ID" -H "$AUTH_HEADER"

echo ""
echo ""

echo "=== 4. Transfer Watch ==="
curl -s -X POST "$BASE_URL/watches/transfer/$WATCH_ID" \
  -H "Content-Type: application/json" \
  -H "$AUTH_HEADER" \
  -d '{
    "newOwner": "customer-john"
  }' | python3 -m json.tool 2>/dev/null || curl -s -X POST "$BASE_URL/watches/transfer/$WATCH_ID" -H "Content-Type: application/json" -H "$AUTH_HEADER" -d '{"newOwner":"customer-john"}'

echo ""
echo ""

echo "=== 5. Verify NFC (Authentic) ==="
curl -s -X POST "$BASE_URL/verify" \
  -H "Content-Type: application/json" \
  -H "$AUTH_HEADER" \
  -d "{
    \"watchId\": \"$WATCH_ID\",
    \"nonce\": \"demo-nonce\",
    \"nfcResponse\": \"a1b2c3d4e5f6789012345678901234567890abcdef1234567890abcdef123456\",
    \"phoneId\": \"demo-phone\"
  }" | python3 -m json.tool 2>/dev/null || curl -s -X POST "$BASE_URL/verify" -H "Content-Type: application/json" -H "$AUTH_HEADER" -d "{\"watchId\":\"$WATCH_ID\",\"nonce\":\"demo\",\"nfcResponse\":\"a1b2c3d4e5f6789012345678901234567890abcdef1234567890abcdef123456\",\"phoneId\":\"demo\"}"

echo ""
echo ""

echo "=== 6. Verify NFC (Fake - different hash) ==="
curl -s -X POST "$BASE_URL/verify" \
  -H "Content-Type: application/json" \
  -H "$AUTH_HEADER" \
  -d "{
    \"watchId\": \"$WATCH_ID\",
    \"nonce\": \"demo-nonce\",
    \"nfcResponse\": \"0000000000000000000000000000000000000000000000000000000000000000\",
    \"phoneId\": \"demo-phone\"
  }" | python3 -m json.tool 2>/dev/null || curl -s -X POST "$BASE_URL/verify" -H "Content-Type: application/json" -H "$AUTH_HEADER" -d "{\"watchId\":\"$WATCH_ID\",\"nonce\":\"demo\",\"nfcResponse\":\"0000000000000000000000000000000000000000000000000000000000000000\",\"phoneId\":\"demo\"}"

echo ""
echo ""
echo "Done! Check responses above."
