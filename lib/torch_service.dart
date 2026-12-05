
import 'package:flutter/services.dart';

class TorchService {
  static const MethodChannel _channel =
      MethodChannel('com.flashlightfamily/torch');

  static Future<bool> turnOn() async {
    try {
      return await _channel.invokeMethod<bool>('turnOn') ?? false;
    } on PlatformException {
      return false;
    }
  }

  static Future<bool> turnOff() async {
    try {
      return await _channel.invokeMethod<bool>('turnOff') ?? false;
    } on PlatformException {
      return false;
    }
  }

  static Future<bool> startBlink({
    int interval = 400,
  }) async {
    try {
      return await _channel.invokeMethod<bool>(
            'startBlink',
            {'interval': interval},
          ) ??
          false;
    } on PlatformException {
      return false;
    }
  }

  static Future<bool> stopBlink() async {
    try {
      return await _channel.invokeMethod<bool>('stopBlink') ?? false;
    } on PlatformException {
      return false;
    }
  }
}
