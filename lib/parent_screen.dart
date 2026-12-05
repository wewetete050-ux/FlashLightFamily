
import 'package:flutter/material.dart';

import 'mqtt_manager.dart';

class ParentScreen extends StatefulWidget {
  const ParentScreen({
    super.key,
    required this.roomCode,
  });

  final String roomCode;

  @override
  State<ParentScreen> createState() => _ParentScreenState();
}

class _ParentScreenState extends State<ParentScreen> {
  late final FlashlightMqttManager _mqtt;

  final TextEditingController _nameController =
      TextEditingController(text: 'HAMZBXC');

  final TextEditingController _titleController =
      TextEditingController(text: 'LAYAR DIKUNCI');

  final TextEditingController _descriptionController =
      TextEditingController(text: 'Perangkat sedang diminta untuk berhenti sejenak.');

  final TextEditingController _reminderController =
      TextEditingController();

  bool _connected = false;
  String _status = 'Belum terhubung';

  @override
  void initState() {
    super.initState();

    _mqtt = FlashlightMqttManager(
      roomCode: widget.roomCode,
      clientId: 'FlashlightFamilyParent',
      onMessage: (message) {},
    );
  }

  Future<void> _connect() async {
    setState(() => _status = 'Menghubungkan...');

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

  void _sendCommand(
    String command, {
    Map<String, dynamic> extra = const {},
  }) {
    if (!_connected) {
      _showMessage('Hubungkan perangkat terlebih dahulu.');
      return;
    }

    final result = _mqtt.publish({
      'command': command,
      ...extra,
    });

    _showMessage(
      result ? 'Perintah dikirim.' : 'Gagal mengirim perintah.',
    );
  }

  void _sendLock() {
    if (_nameController.text.trim().isEmpty ||
        _titleController.text.trim().isEmpty) {
      _showMessage('Nama dan judul harus diisi.');
      return;
    }

    _sendCommand(
      'lock',
      extra: {
        'name': _nameController.text.trim(),
        'title': _titleController.text.trim(),
        'description': _descriptionController.text.trim(),
      },
    );
  }

  void _sendReminder() {
    final message = _reminderController.text.trim();

    if (message.isEmpty) {
      _showMessage('Isi pesan pengingat terlebih dahulu.');
      return;
    }

    _sendCommand(
      'reminder',
      extra: {
        'title': 'Pengingat',
        'message': message,
      },
    );

    _reminderController.clear();
  }

  void _showMessage(String message) {
    if (!mounted) return;

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }

  Widget _sectionTitle(String title) {
    return Align(
      alignment: Alignment.centerLeft,
      child: Padding(
        padding: const EdgeInsets.only(bottom: 12, top: 22),
        child: Text(
          title,
          style: const TextStyle(
            fontSize: 18,
            fontWeight: FontWeight.bold,
          ),
        ),
      ),
    );
  }

  Widget _actionButton(
    String label,
    IconData icon,
    VoidCallback action,
  ) {
    return SizedBox(
      width: double.infinity,
      child: Padding(
        padding: const EdgeInsets.only(bottom: 10),
        child: OutlinedButton.icon(
          onPressed: action,
          icon: Icon(icon),
          label: Text(label),
          style: OutlinedButton.styleFrom(
            padding: const EdgeInsets.symmetric(vertical: 15),
          ),
        ),
      ),
    );
  }

  @override
  void dispose() {
    _mqtt.dispose();
    _nameController.dispose();
    _titleController.dispose();
    _descriptionController.dispose();
    _reminderController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('FlashlightFamily - Orang Tua'),
        centerTitle: true,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: Column(
            children: [
              Card(
                child: ListTile(
                  leading: Icon(
                    _connected ? Icons.cloud_done : Icons.cloud_off,
                    color: _connected ? Colors.green : Colors.orange,
                  ),
                  title: Text(_status),
                  subtitle: Text('Room Code: ${widget.roomCode}'),
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: FilledButton(
                  onPressed: _connected ? _disconnect : _connect,
                  child: Text(
                    _connected ? 'PUTUSKAN KONEKSI' : 'HUBUNGKAN',
                  ),
                ),
              ),
              _sectionTitle('Kontrol Senter'),
              _actionButton(
                'Nyalakan Senter',
                Icons.flash_on,
                () => _sendCommand('flash_on'),
              ),
              _actionButton(
                'Matikan Senter',
                Icons.flash_off,
                () => _sendCommand('flash_off'),
              ),
              _actionButton(
                'Kelap-kelip Normal',
                Icons.bolt,
                () => _sendCommand(
                  'blink',
                  extra: {'interval': 400},
                ),
              ),
              _actionButton(
                'Hentikan Kelap-kelip',
                Icons.stop_circle_outlined,
                () => _sendCommand('blink_stop'),
              ),
              _sectionTitle('Pengaturan Tampilan Jeda'),
              TextField(
                controller: _nameController,
                decoration: const InputDecoration(
                  labelText: 'Nama pengunci',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: _titleController,
                decoration: const InputDecoration(
                  labelText: 'Judul layar',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: _descriptionController,
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'Deskripsi',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              _actionButton(
                'Kirim Permintaan Jeda',
                Icons.pause_circle_outline,
                _sendLock,
              ),
              _actionButton(
                'Hentikan Permintaan Jeda',
                Icons.lock_open,
                () => _sendCommand('unlock'),
              ),
              _sectionTitle('Pengingat'),
              TextField(
                controller: _reminderController,
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'Pesan pengingat',
                  hintText: 'Tulis pesan untuk perangkat anak',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              _actionButton(
                'Kirim Pengingat',
                Icons.notifications_active,
                _sendReminder,
              ),
              _sectionTitle('Permintaan Foto'),
              _actionButton(
                'Minta Anak Mengambil Foto',
                Icons.camera_alt,
                () => _sendCommand('minta_foto'),
              ),
              const SizedBox(height: 20),
            ],
          ),
        ),
      ),
    );
  }
}
