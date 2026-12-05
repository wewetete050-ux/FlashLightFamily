
import 'package:camera/camera.dart';
import 'package:flutter/material.dart';

import 'camera_request.dart';
import 'mqtt_manager.dart';
import 'reminder_screen.dart';
import 'torch_service.dart';

class KidScreen extends StatefulWidget {
  const KidScreen({
    super.key,
    required this.roomCode,
  });

  final String roomCode;

  @override
  State<KidScreen> createState() => _KidScreenState();
}

class _KidScreenState extends State<KidScreen> {
  late final FlashlightMqttManager _mqtt;

  bool _connected = false;
  bool _torchOn = false;
  bool _blinking = false;
  bool _parentNoticeVisible = false;

  String _status = 'Belum terhubung';
  String _lastMessage = 'Belum ada pesan';
  String _lockTitle = 'LAYAR DIKUNCI';
  String _lockDescription = 'Perangkat sedang diminta untuk berhenti sejenak.';
  String _lockName = 'Orang tua';

  @override
  void initState() {
    super.initState();

    _mqtt = FlashlightMqttManager(
      roomCode: widget.roomCode,
      clientId: 'FlashlightFamilyKid',
      onMessage: _handleMessage,
    );
  }

  void _handleMessage(Map<String, dynamic> message) {
    if (!mounted) return;

    final command = message['command']?.toString() ?? '';

    setState(() {
      _lastMessage = command.isEmpty ? 'Pesan diterima' : command;
    });

    switch (command) {
      case 'flash_on':
        _turnOn();
        break;
      case 'flash_off':
        _turnOff();
        break;
      case 'blink':
        _startBlink(
          (message['interval'] as num?)?.toInt() ?? 400,
        );
        break;
      case 'blink_stop':
        _stopBlink();
        break;
      case 'reminder':
        _showReminder(
          message['title']?.toString() ?? 'Pengingat',
          message['message']?.toString() ?? 'Ada pesan untuk kamu.',
        );
        break;
      case 'lock':
        setState(() {
          _parentNoticeVisible = true;
          _lockTitle =
              message['title']?.toString() ?? 'LAYAR DIKUNCI';
          _lockDescription =
              message['description']?.toString() ??
              message['message']?.toString() ??
              'Perangkat sedang diminta untuk berhenti sejenak.';
          _lockName = message['name']?.toString() ?? 'Orang tua';
          _status = 'Permintaan jeda diterima';
        });
        break;
      case 'unlock':
        setState(() {
          _parentNoticeVisible = false;
          _status = 'Permintaan jeda dihentikan';
        });
        break;
      case 'minta_foto':
        _openCameraRequest();
        break;
    }
  }

  Future<void> _connect() async {
    setState(() {
      _status = 'Menghubungkan...';
    });

    final result = await _mqtt.connect();

    if (!mounted) return;

    setState(() {
      _connected = result;
      _status = result ? 'Terhubung' : 'Gagal terhubung';
    });
  }

  Future<void> _disconnect() async {
    await _mqtt.disconnect();

    if (!mounted) return;

    setState(() {
      _connected = false;
      _status = 'Terputus';
    });
  }

  Future<void> _turnOn() async {
    await TorchService.stopBlink();
    final result = await TorchService.turnOn();

    if (!mounted) return;

    setState(() {
      _torchOn = result;
      _blinking = false;
      _status = result ? 'Senter menyala' : 'Senter gagal dinyalakan';
    });
  }

  Future<void> _turnOff() async {
    await TorchService.stopBlink();
    final result = await TorchService.turnOff();

    if (!mounted) return;

    setState(() {
      _torchOn = false;
      _blinking = false;
      _status = result ? 'Senter mati' : 'Senter gagal dimatikan';
    });
  }

  Future<void> _startBlink(int interval) async {
    final safeInterval = interval.clamp(200, 800).toInt();

    final result = await TorchService.startBlink(
      interval: safeInterval,
    );

    if (!mounted) return;

    setState(() {
      _blinking = result;
      _torchOn = false;
      _status = result
          ? 'Mode kelap-kelip aktif'
          : 'Gagal memulai kelap-kelip';
    });
  }

  Future<void> _stopBlink() async {
    await TorchService.stopBlink();

    if (!mounted) return;

    setState(() {
      _blinking = false;
      _status = 'Kelap-kelip dihentikan';
    });
  }

  void _showReminder(String title, String message) {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => ReminderScreen(
          title: title,
          message: message,
          onDismiss: () {
            Navigator.of(context).pop();
          },
        ),
      ),
    );
  }

  void _openCameraRequest() {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => CameraRequestScreen(
          onPhotoTaken: (XFile photo) async {
            if (!mounted) return;

            Navigator.of(context).pop();

            ScaffoldMessenger.of(context).showSnackBar(
              const SnackBar(
                content: Text(
                  'Foto berhasil diambil. Foto belum dikirim.',
                ),
              ),
            );
          },
        ),
      ),
    );
  }

  @override
  void dispose() {
    TorchService.turnOff();
    _mqtt.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('FlashlightFamily - Adik'),
        centerTitle: true,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(22),
          child: Column(
            children: [
              if (_parentNoticeVisible)
                Card(
                  color: Colors.orange.withOpacity(0.15),
                  child: Padding(
                    padding: const EdgeInsets.all(18),
                    child: Column(
                      children: [
                        const Icon(
                          Icons.pause_circle_outline,
                          size: 55,
                          color: Colors.orange,
                        ),
                        const SizedBox(height: 12),
                        Text(
                          _lockTitle,
                          textAlign: TextAlign.center,
                          style: const TextStyle(
                            fontSize: 22,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'Oleh $_lockName',
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 8),
                        Text(
                          _lockDescription,
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 12),
                        const Text(
                          'Ini adalah pemberitahuan jeda. '
                          'Kamu tetap dapat menggunakan tombol navigasi perangkat.',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            color: Colors.white70,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              const Icon(
                Icons.flashlight_on_rounded,
                size: 90,
                color: Colors.orange,
              ),
              const SizedBox(height: 18),
              const Text(
                'Perangkat Anak',
                style: TextStyle(
                  fontSize: 25,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 8),
              Text('Room Code: ${widget.roomCode}'),
              const SizedBox(height: 22),
              Card(
                child: ListTile(
                  leading: Icon(
                    _connected ? Icons.cloud_done : Icons.cloud_off,
                    color: _connected ? Colors.green : Colors.orange,
                  ),
                  title: Text(_status),
                  subtitle: Text('Pesan terakhir: $_lastMessage'),
                ),
              ),
              const SizedBox(height: 18),
              SizedBox(
                width: double.infinity,
                child: FilledButton(
                  onPressed: _connected ? _disconnect : _connect,
                  child: Text(
                    _connected ? 'PUTUSKAN KONEKSI' : 'HUBUNGKAN',
                  ),
                ),
              ),
              const SizedBox(height: 28),
              Row(
                children: [
                  Expanded(
                    child: FilledButton.icon(
                      onPressed: _turnOn,
                      icon: const Icon(Icons.flash_on),
                      label: const Text('NYALAKAN'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: FilledButton.icon(
                      onPressed: _turnOff,
                      icon: const Icon(Icons.flash_off),
                      label: const Text('MATIKAN'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              SizedBox(
                width: double.infinity,
                child: OutlinedButton.icon(
                  onPressed: _blinking
                      ? _stopBlink
                      : () => _startBlink(400),
                  icon: Icon(
                    _blinking ? Icons.stop : Icons.bolt,
                  ),
                  label: Text(
                    _blinking
                        ? 'HENTIKAN KELAP-KELIP'
                        : 'MODE KELAP-KELIP',
                  ),
                ),
              ),
              const SizedBox(height: 12),
              Text(
                _torchOn ? 'Status senter: ON' : 'Status senter: OFF',
                style: const TextStyle(color: Colors.white70),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
