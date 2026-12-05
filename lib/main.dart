

import 'package:flutter/material.dart';
import 'kid_screen.dart';
import 'parent_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const FlashlightFamilyApp());
}

class FlashlightFamilyApp extends StatelessWidget {
  const FlashlightFamilyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'FlashlightFamily',
      theme: ThemeData(
        brightness: Brightness.dark,
        scaffoldBackgroundColor: const Color(0xFF10131A),
        colorScheme: ColorScheme.fromSeed(
          seedColor: Colors.orange,
          brightness: Brightness.dark,
        ),
        useMaterial3: true,
      ),
      home: const EntryScreen(),
    );
  }
}

class EntryScreen extends StatefulWidget {
  const EntryScreen({super.key});

  @override
  State<EntryScreen> createState() => _EntryScreenState();
}

class _EntryScreenState extends State<EntryScreen> {
  final TextEditingController _roomController =
      TextEditingController();

  void _openScreen(bool isParent) {
    final roomCode = _roomController.text.trim();

    if (roomCode.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Masukkan Room Code terlebih dahulu.'),
        ),
      );
      return;
    }

    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => isParent
            ? ParentScreen(roomCode: roomCode)
            : KidScreen(roomCode: roomCode),
      ),
    );
  }

  @override
  void dispose() {
    _roomController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(26),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                const Icon(
                  Icons.flashlight_on_rounded,
                  size: 100,
                  color: Colors.orange,
                ),
                const SizedBox(height: 22),
                const Text(
                  'FlashlightFamily',
                  style: TextStyle(
                    fontSize: 30,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 10),
                const Text(
                  'Kontrol senter keluarga',
                  style: TextStyle(color: Colors.white70),
                ),
                const SizedBox(height: 38),
                TextField(
                  controller: _roomController,
                  textCapitalization: TextCapitalization.characters,
                  decoration: InputDecoration(
                    labelText: 'Room Code',
                    hintText: 'Masukkan kode yang sama',
                    prefixIcon: const Icon(Icons.meeting_room),
                    filled: true,
                    fillColor: Colors.white.withOpacity(0.06),
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(16),
                    ),
                  ),
                ),
                const SizedBox(height: 24),
                SizedBox(
                  width: double.infinity,
                  height: 55,
                  child: FilledButton.icon(
                    onPressed: () => _openScreen(true),
                    icon: const Icon(Icons.admin_panel_settings),
                    label: const Text('MASUK SEBAGAI ORANG TUA'),
                    style: FilledButton.styleFrom(
                      backgroundColor: Colors.orange,
                      foregroundColor: Colors.black,
                    ),
                  ),
                ),
                const SizedBox(height: 14),
                SizedBox(
                  width: double.infinity,
                  height: 55,
                  child: OutlinedButton.icon(
                    onPressed: () => _openScreen(false),
                    icon: const Icon(Icons.phone_android),
                    label: const Text('MASUK SEBAGAI ANAK'),
                  ),
                ),
                const SizedBox(height: 28),
                const Text(
                  'Gunakan Room Code yang sama pada kedua perangkat.',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color: Colors.white54,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
