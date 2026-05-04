class WatchSummary {
  WatchSummary({
    required this.watchId,
    required this.serialNo,
    required this.model,
    required this.currentOwner,
    required this.supplyChainStatus,
  });

  final String watchId;
  final String serialNo;
  final String model;
  final String currentOwner;
  final String supplyChainStatus;

  static WatchSummary fromJson(Map<String, dynamic> json) {
    return WatchSummary(
      watchId: (json['watchId'] ?? '').toString(),
      serialNo: (json['serialNo'] ?? '').toString(),
      model: (json['model'] ?? '').toString(),
      currentOwner: (json['currentOwner'] ?? '').toString(),
      supplyChainStatus: (json['supplyChainStatus'] ?? '').toString(),
    );
  }
}

