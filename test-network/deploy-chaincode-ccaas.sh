#!/usr/bin/env bash
#
# Deploy WatchContract chaincode as CCAAS (Chaincode-as-a-Service).
# Builds the Docker image on the HOST to avoid "broken pipe" errors on Mac.
#

set -euo pipefail

ROOTDIR=$(cd "$(dirname "$0")" && pwd)
cd "${ROOTDIR}"

CHANNEL_NAME="${CHANNEL_NAME:-mychannel}"
CC_NAME="${CC_NAME:-watchauth}"
CC_SRC_PATH="${CC_SRC_PATH:-../watchauth-chaincode-java}"
CC_VERSION="${CC_VERSION:-1.0}"
CC_SEQUENCE="${CC_SEQUENCE:-1}"
CC_INIT_FCN="${CC_INIT_FCN:-NA}"
CC_END_POLICY="${CC_END_POLICY:-OR('Org1MSP.member','Org2MSP.member')}"
CC_COLL_CONFIG="${CC_COLL_CONFIG:-NA}"
CCAAS_DOCKER_RUN="${CCAAS_DOCKER_RUN:-true}"

echo "Deploying chaincode (CCAAS):"
echo "  CHANNEL_NAME=${CHANNEL_NAME}"
echo "  CC_NAME=${CC_NAME}"
echo "  CC_SRC_PATH=${CC_SRC_PATH}"
echo "  CC_VERSION=${CC_VERSION}"
echo "  CC_SEQUENCE=${CC_SEQUENCE}"
echo "  CC_END_POLICY=${CC_END_POLICY}"
echo "  CCAAS_DOCKER_RUN=${CCAAS_DOCKER_RUN}"

./network.sh deployCCAAS \
  -c "${CHANNEL_NAME}" \
  -ccn "${CC_NAME}" \
  -ccp "${CC_SRC_PATH}" \
  -ccv "${CC_VERSION}" \
  -ccs "${CC_SEQUENCE}" \
  -cci "${CC_INIT_FCN}" \
  -ccep "${CC_END_POLICY}" \
  -cccg "${CC_COLL_CONFIG}" \
  -ccaasdocker "${CCAAS_DOCKER_RUN}"
