import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Backend base URL (no trailing slash, no `/api` path).
///
/// **Compile-time:** `flutter run --dart-define=API_BASE_URL=...`
///
/// **Runtime (saved on device):** set on the login screen — overrides compile-time
/// default until cleared (persists across app restarts). Use for ngrok URLs.
abstract final class AppApiConfig {
  AppApiConfig._();

  static const String _prefsKey = 'api_server_base_url';

  static const String baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://localhost:8080',
  );

  /// In-memory copy of persisted override (loaded in [initialize]).
  static String? _persistedOverride;

  /// Call once at startup (see [main]).
  static Future<void> initialize() async {
    final prefs = await SharedPreferences.getInstance();
    final stored = prefs.getString(_prefsKey)?.trim();
    _persistedOverride = (stored != null && stored.isNotEmpty) ? stored : null;
  }

  /// Text to show in the login "API URL" field (saved value or empty = use default).
  static String get serverUrlFieldText => _persistedOverride ?? '';

  /// Human-readable default from `--dart-define` (for hint text).
  static String get compiledDefaultLabel => baseUrl.trim().isEmpty ? 'http://localhost:8080' : baseUrl.trim();

  /// Apply URL from the login field before calling the API. Empty string clears override.
  /// Returns `false` if the text is non-empty but not a valid `http`/`https` origin.
  static Future<bool> applyServerUrlOverride(String text) async {
    final trimmed = text.trim();
    if (trimmed.isEmpty) {
      _persistedOverride = null;
      final prefs = await SharedPreferences.getInstance();
      await prefs.remove(_prefsKey);
      return true;
    }
    final normalized = _normalizeUserServerBase(trimmed);
    if (normalized == null) {
      return false;
    }
    _persistedOverride = normalized;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_prefsKey, normalized);
    return true;
  }

  /// Raw URL before Android localhost rewriting: persisted override wins over compile-time.
  static String get _effectiveRawUrl {
    if (_persistedOverride != null && _persistedOverride!.isNotEmpty) {
      return _persistedOverride!;
    }
    final raw = baseUrl.trim();
    if (raw.isEmpty) return 'http://localhost:8080';
    return raw;
  }

  /// Normalize user input to `scheme://host:port` (no path).
  static String? _normalizeUserServerBase(String input) {
    var s = input.trim();
    if (s.endsWith('/')) {
      s = s.substring(0, s.length - 1);
    }
    if (!s.contains('://')) {
      final lower = s.toLowerCase();
      if (lower.startsWith('localhost') ||
          lower.startsWith('127.0.0.1') ||
          lower.startsWith('10.0.2.2')) {
        s = 'http://$s';
      } else {
        s = 'https://$s';
      }
    }
    final u = Uri.tryParse(s);
    if (u == null || !u.hasScheme) return null;
    if (u.scheme != 'http' && u.scheme != 'https') return null;
    if (u.host.isEmpty) return null;
    // Only origin — avoid accidental /api/... in base.
    final origin = u.hasPort ? '${u.scheme}://${u.host}:${u.port}' : '${u.scheme}://${u.host}';
    return origin;
  }

  static String get _platformAwareBaseUrl {
    final raw = _effectiveRawUrl;

    // Android emulator cannot reach host machine via localhost.
    // 10.0.2.2 is a special alias to the host loopback.
    //
    // Important: if the user typed a runtime override on the login screen,
    // preserve it exactly. Physical devices commonly use adb reverse with
    // 127.0.0.1/localhost, and rewriting that to 10.0.2.2 breaks connectivity.
    if (_persistedOverride != null && _persistedOverride!.isNotEmpty) {
      return raw;
    }

    final isAndroid = !kIsWeb && defaultTargetPlatform == TargetPlatform.android;
    if (!isAndroid) return raw;

    final u = Uri.tryParse(raw);
    if (u == null) return raw;
    final host = u.host.toLowerCase();
    if (host == 'localhost' || host == '127.0.0.1') {
      return u.replace(host: '10.0.2.2').toString();
    }
    return raw;
  }

  static String get origin {
    final b = _platformAwareBaseUrl;
    final u = Uri.tryParse(b);
    if (u == null) {
      final trimmed = b.trim();
      if (trimmed.endsWith('/')) return trimmed.substring(0, trimmed.length - 1);
      return trimmed;
    }
    return u.origin;
  }

  static Uri uri(String pathAndQuery) {
    final p = pathAndQuery.startsWith('/') ? pathAndQuery : '/$pathAndQuery';
    return Uri.parse('$origin$p');
  }
}
