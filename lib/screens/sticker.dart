import 'dart:io';

import 'package:flutter/material.dart';
import 'package:gal/gal.dart';
import 'package:image_picker/image_picker.dart';

import '../core/theme.dart';
import '../widgets/common.dart';

class StickerPage extends StatefulWidget {
  const StickerPage({super.key});

  @override
  State<StickerPage> createState() => _StickerPageState();
}

class _StickerPageState extends State<StickerPage> {
  final ImagePicker _picker = ImagePicker();
  XFile? _selectedImage;
  bool _saving = false;
  String _message = 'Pilih foto dari galeri untuk mulai membuat stiker.';

  Future<void> _pickImage() async {
    try {
      final image = await _picker.pickImage(
        source: ImageSource.gallery,
        imageQuality: 100,
      );
      if (!mounted || image == null) return;
      setState(() {
        _selectedImage = image;
        _message = 'Gambar siap disimpan sebagai stiker Smart X.';
      });
    } catch (error) {
      if (!mounted) return;
      setState(() => _message = 'Tidak dapat membuka galeri: $error');
    }
  }

  Future<void> _saveSticker() async {
    final image = _selectedImage;
    if (image == null || _saving) return;
    setState(() {
      _saving = true;
      _message = 'Menyimpan stiker ke galeri...';
    });
    try {
      if (!await Gal.hasAccess(toAlbum: true)) {
        await Gal.requestAccess(toAlbum: true);
      }
      await Gal.putImage(image.path, album: 'Smart X Stickers');
      if (!mounted) return;
      setState(() => _message = 'Berhasil disimpan ke album Smart X Stickers.');
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Stiker berhasil disimpan ke Galeri')),
      );
    } catch (error) {
      if (!mounted) return;
      setState(() => _message = 'Gagal menyimpan gambar: $error');
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Sticker Maker')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(18, 8, 18, 28),
        children: [
          const BrandHeader(subtitle: 'STICKER STUDIO', badge: 'TOOLS'),
          const SizedBox(height: 18),
          Container(
            padding: const EdgeInsets.all(20),
            decoration: glass(radius: 24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Buat Stiker Kamu',
                  style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800),
                ),
                const SizedBox(height: 7),
                const Text(
                  'Pilih gambar dari galeri, lihat pratinjau, lalu simpan ke album khusus Smart X.',
                  style: TextStyle(color: Colors.white60, fontSize: 11, height: 1.55),
                ),
                const SizedBox(height: 18),
                AspectRatio(
                  aspectRatio: 1,
                  child: Container(
                    decoration: BoxDecoration(
                      color: const Color(0xFF0B0816),
                      borderRadius: BorderRadius.circular(20),
                      border: Border.all(color: purple.withOpacity(.28)),
                    ),
                    clipBehavior: Clip.antiAlias,
                    child: _selectedImage == null
                        ? const Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              Icon(Icons.add_photo_alternate_outlined, size: 58, color: glowPurple),
                              SizedBox(height: 12),
                              Text('Belum ada gambar', style: TextStyle(color: Colors.white54)),
                            ],
                          )
                        : Image.file(File(_selectedImage!.path), fit: BoxFit.contain),
                  ),
                ),
                const SizedBox(height: 14),
                SizedBox(
                  width: double.infinity,
                  height: 48,
                  child: OutlinedButton.icon(
                    onPressed: _saving ? null : _pickImage,
                    icon: const Icon(Icons.photo_library_outlined),
                    label: const Text('PILIH DARI GALERI'),
                    style: OutlinedButton.styleFrom(
                      foregroundColor: glowPurple,
                      side: BorderSide(color: purple.withOpacity(.45)),
                    ),
                  ),
                ),
                const SizedBox(height: 9),
                SizedBox(
                  width: double.infinity,
                  height: 48,
                  child: FilledButton.icon(
                    onPressed: _selectedImage == null || _saving ? null : _saveSticker,
                    icon: _saving
                        ? const SizedBox(
                            width: 16,
                            height: 16,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.save_alt_rounded),
                    label: Text(_saving ? 'MENYIMPAN...' : 'SIMPAN STIKER'),
                    style: FilledButton.styleFrom(backgroundColor: purple),
                  ),
                ),
                const SizedBox(height: 13),
                Text(
                  _message,
                  style: const TextStyle(color: Colors.white70, fontSize: 11, height: 1.5),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          Container(
            padding: const EdgeInsets.all(15),
            decoration: glass(radius: 18),
            child: const Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Icon(Icons.info_outline, color: cyan, size: 18),
                SizedBox(width: 10),
                Expanded(
                  child: Text(
                    'Versi ini menyimpan gambar pilihan ke album Smart X Stickers. Pemotongan otomatis, penghapus background, dan ekspor paket WhatsApp belum termasuk dalam HTML sumber yang diberikan.',
                    style: TextStyle(color: Colors.white54, fontSize: 10, height: 1.55),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
