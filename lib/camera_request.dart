
import 'package:camera/camera.dart';
import 'package:flutter/material.dart';

class CameraRequestScreen extends StatefulWidget {
  const CameraRequestScreen({
    super.key,
    required this.onPhotoTaken,
  });

  final Future<void> Function(XFile photo) onPhotoTaken;

  @override
  State<CameraRequestScreen> createState() =>
      _CameraRequestScreenState();
}

class _CameraRequestScreenState extends State<CameraRequestScreen> {
  CameraController? _controller;
  bool _loading = true;
  bool _takingPhoto = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _initializeCamera();
  }

  Future<void> _initializeCamera() async {
    try {
      final cameras = await availableCameras();

      if (cameras.isEmpty) {
        throw Exception('Kamera tidak ditemukan');
      }

      final camera = cameras.firstWhere(
        (item) => item.lensDirection == CameraLensDirection.front,
        orElse: () => cameras.first,
      );

      final controller = CameraController(
        camera,
        ResolutionPreset.medium,
        enableAudio: false,
      );

      await controller.initialize();

      if (!mounted) {
        await controller.dispose();
        return;
      }

      setState(() {
        _controller = controller;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;

      setState(() {
        _error = 'Kamera tidak dapat dibuka. Periksa izin kamera.';
        _loading = false;
      });
    }
  }

  Future<void> _takePhoto() async {
    final controller = _controller;

    if (controller == null ||
        !controller.value.isInitialized ||
        _takingPhoto) {
      return;
    }

    setState(() => _takingPhoto = true);

    try {
      final photo = await controller.takePicture();
      await widget.onPhotoTaken(photo);
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Gagal mengambil foto'),
          ),
        );
      }
    } finally {
      if (mounted) {
        setState(() => _takingPhoto = false);
      }
    }
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final controller = _controller;

    return Scaffold(
      backgroundColor: const Color(0xFF10131A),
      appBar: AppBar(
        title: const Text('Permintaan Foto'),
        backgroundColor: const Color(0xFF10131A),
      ),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            children: [
              const Text(
                'Kamera hanya aktif setelah izin diberikan. '
                'Foto diambil saat tombol ditekan.',
                textAlign: TextAlign.center,
                style: TextStyle(color: Colors.white70),
              ),
              const SizedBox(height: 20),
              Expanded(
                child: Center(
                  child: _loading
                      ? const CircularProgressIndicator()
                      : _error != null
                          ? Text(
                              _error!,
                              textAlign: TextAlign.center,
                              style: const TextStyle(
                                color: Colors.white70,
                              ),
                            )
                          : controller != null &&
                                  controller.value.isInitialized
                              ? ClipRRect(
                                  borderRadius: BorderRadius.circular(20),
                                  child: CameraPreview(controller),
                                )
                              : const Text('Kamera belum tersedia'),
                ),
              ),
              const SizedBox(height: 20),
              SizedBox(
                width: double.infinity,
                height: 54,
                child: FilledButton.icon(
                  onPressed: _loading ||
                          _error != null ||
                          _takingPhoto ||
                          controller == null
                      ? null
                      : _takePhoto,
                  icon: const Icon(Icons.camera_alt),
                  label: Text(
                    _takingPhoto ? 'MEMPROSES...' : 'AMBIL FOTO',
                  ),
                  style: FilledButton.styleFrom(
                    backgroundColor: Colors.orange,
                    foregroundColor: Colors.black,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
