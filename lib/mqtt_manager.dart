
import 'dart:async';
import 'dart:convert';

import 'package:mqtt_client/mqtt_client.dart';
import 'package:mqtt_client/mqtt_server_client.dart';

typedef MqttMessageCallback = void Function(
  Map<String, dynamic> message,
);

class FlashlightMqttManager {
  FlashlightMqttManager({
    required this.roomCode,
    required this.onMessage,
    this.clientId = 'FlashlightFamily',
  });

  final String roomCode;
  final String clientId;
  final MqttMessageCallback onMessage;

  static const String broker = 'broker.hivemq.com';
  static const int port = 8884;

  MqttServerClient? _client;
  StreamSubscription<List<MqttReceivedMessage<MqttMessage>>>? _subscription;

  bool get isConnected =>
      _client?.connectionStatus?.state ==
      MqttConnectionState.connected;

  String get topic => 'fl/$roomCode/msg';

  Future<bool> connect() async {
    if (roomCode.trim().isEmpty) return false;
    if (isConnected) return true;

    await disconnect();

    final client = MqttServerClient.withPort(
      broker,
      '${clientId}_${DateTime.now().millisecondsSinceEpoch}',
      port,
    );

    client.secure = true;
    client.keepAlivePeriod = 30;
    client.autoReconnect = true;
    client.resubscribeOnAutoReconnect = true;
    client.logging(on: false);

    client.onConnected = () {
      client.subscribe(topic, MqttQos.atLeastOnce);
    };

    client.onDisconnected = () {
      _subscription?.cancel();
      _subscription = null;
    };

    client.connectionMessage = MqttConnectMessage()
        .withClientIdentifier(client.clientIdentifier)
        .startClean()
        .withWillQos(MqttQos.atLeastOnce);

    try {
      await client.connect();

      if (client.connectionStatus?.state !=
          MqttConnectionState.connected) {
        client.disconnect();
        return false;
      }

      _client = client;

      _subscription = client.updates?.listen((events) {
        for (final event in events) {
          try {
            final received = event.payload as MqttPublishMessage;
            final text = MqttPublishPayload.bytesToStringAsString(
              received.payload.message,
            );

            final decoded = jsonDecode(text);

            if (decoded is Map<String, dynamic>) {
              onMessage(decoded);
            }
          } catch (_) {}
        }
      });

      client.subscribe(topic, MqttQos.atLeastOnce);
      return true;
    } catch (_) {
      client.disconnect();
      _client = null;
      return false;
    }
  }

  bool publish(Map<String, dynamic> message) {
    final client = _client;

    if (client == null || !isConnected) return false;

    try {
      final builder = MqttClientPayloadBuilder();
      builder.addString(jsonEncode(message));

      final payload = builder.payload;
      if (payload == null) return false;

      client.publishMessage(
        topic,
        MqttQos.atLeastOnce,
        payload,
      );

      return true;
    } catch (_) {
      return false;
    }
  }

  Future<void> disconnect() async {
    await _subscription?.cancel();
    _subscription = null;

    final client = _client;
    _client = null;

    client?.disconnect();
  }

  Future<void> dispose() async {
    await disconnect();
  }
}
