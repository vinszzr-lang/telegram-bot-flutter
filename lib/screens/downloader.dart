import 'dart:io';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:gal/gal.dart';
import 'package:path_provider/path_provider.dart';
import 'package:video_player/video_player.dart';
import '../core/theme.dart';
import '../widgets/common.dart';

class DownloaderMenu extends StatelessWidget {
  const DownloaderMenu({super.key});
  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Downloader Menu')),
    body: ListView(padding: const EdgeInsets.fromLTRB(18, 8, 18, 24), children: [
      const BrandHeader(subtitle: 'DOWNLOADER CENTER', badge: 'READY'),
      const SizedBox(height: 18),
      Container(padding: const EdgeInsets.all(19), decoration: glass(radius: 22), child: const Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text('Downloader Menu', style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
        SizedBox(height: 6),
        Text('Pilih platform untuk menganalisis dan mengunduh media.', style: TextStyle(color: Colors.white60, fontSize: 11, height: 1.5)),
      ])),
      const SizedBox(height: 18),
      const SectionTitle('SUPPORTED PLATFORMS'),
      const SizedBox(height: 12),
      PlatformTile(icon: Icons.music_note_rounded, color: Colors.white, title: 'TikTok', subtitle: 'Video tanpa watermark • Photo slide • Audio MP3', onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const DownloadPage(platform: 'TikTok')))),
      PlatformTile(icon: Icons.camera_alt_outlined, color: const Color(0xFFE879B9), title: 'Instagram', subtitle: 'Reels • Video • Foto carousel', onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const DownloadPage(platform: 'Instagram')))),
      PlatformTile(icon: Icons.play_circle_outline_rounded, color: Colors.redAccent, title: 'YouTube', subtitle: 'Belum tersedia — API tidak ada di HTML sumber', onTap: () => showInfo(context, 'Downloader YouTube belum disediakan karena file HTML yang kamu kirim tidak memiliki API atau implementasi YouTube.')),
      const SizedBox(height: 8),
      const Text('POWERED BY SMART X • DESIGNED FOR THE NEXT GENERATION', textAlign: TextAlign.center, style: TextStyle(color: Colors.white24, fontSize: 8, letterSpacing: .8)),
    ]),
  );
}

class DownloadPage extends StatefulWidget {
  final String platform;
  const DownloadPage({super.key, required this.platform});
  @override
  State<DownloadPage> createState() => _DownloadPageState();
}

class MediaItem {
  final String url, name;
  final bool audio, video;
  final String quality;
  const MediaItem(this.url, this.name, {this.audio = false, this.video = false, this.quality = ''});
}

class _DownloadPageState extends State<DownloadPage> {
  final ctrl = TextEditingController();
  bool loading = false;
  String status = '', title = '';
  List<MediaItem> items = [];
  String? previewUrl;
  VideoPlayerController? videoController;
  bool videoReady = false;

  Map<String, String> get _headers => widget.platform == 'TikTok'
      ? {'User-Agent': 'Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36', 'Referer': 'https://www.tikwm.com/', 'Accept': '*/*'}
      : {'User-Agent': 'Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36', 'Referer': 'https://www.instagram.com/', 'Accept': '*/*'};

  @override
  void dispose() {
    ctrl.dispose();
    videoController?.dispose();
    super.dispose();
  }

  void _setStatus(String value) { if (mounted) setState(() => status = value); }

  Future<void> _setPreview(String? url) async {
    await videoController?.dispose();
    videoController = null;
    videoReady = false;
    previewUrl = url;
    if (url == null || url.isEmpty || !mounted) { if (mounted) setState(() {}); return; }
    try {
      final controller = VideoPlayerController.networkUrl(Uri.parse(url), httpHeaders: _headers);
      videoController = controller;
      await controller.initialize().timeout(const Duration(seconds: 25));
      await controller.setLooping(false);
      if (mounted && videoController == controller) setState(() => videoReady = true);
    } catch (_) {
      if (mounted) setState(() { videoReady = false; status = 'Preview tidak bisa diputar oleh server, tetapi file masih bisa dicoba diunduh.'; });
    }
  }

  Future<void> analyze() async {
    final link = ctrl.text.trim();
    if (link.isEmpty) { _setStatus('Masukkan link terlebih dahulu.'); return; }
    if (widget.platform == 'Instagram' && !RegExp(r'(instagram\.com|instagr\.am)', caseSensitive: false).hasMatch(link)) { _setStatus('Link Instagram tidak valid.'); return; }
    setState(() { loading = true; status = 'Menghubungkan ke ${widget.platform} Engine...'; items = []; title = ''; });
    await _setPreview(null);
    try {
      if (widget.platform == 'TikTok') {
        var target = link;
        if (!RegExp(r'(tiktok\.com)', caseSensitive: false).hasMatch(link)) {
          _setStatus('Mencari video TikTok...');
          final found = await searchTikTok(link);
          if (found == null) throw Exception('Video tidak ditemukan.');
          final author = (found['author'] is Map ? found['author']['unique_id'] : null) ?? 'tiktok';
          final id = found['video_id'] ?? found['id'];
          if (id == null) throw Exception('ID video hasil pencarian tidak tersedia.');
          target = 'https://www.tiktok.com/@$author/video/$id';
        }
        await getTikTok(target);
      } else {
        await getInstagram(link);
      }
      MediaItem? firstVideo;
      for (final media in items) { if (media.video) { firstVideo = media; break; } }
      if (firstVideo != null) await _setPreview(firstVideo.url);
      if (mounted) setState(() => status = items.isEmpty ? 'Media tidak ditemukan.' : 'Analisis selesai. Pilih file untuk menyimpan.');
    } catch (e) {
      _setStatus('Gagal: ${e.toString().replaceFirst('Exception: ', '')}');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<Map<String, dynamic>?> searchTikTok(String keyword) async {
    final uri = Uri.parse('https://www.tikwm.com/api/feed/search').replace(queryParameters: {'keywords': keyword, 'count': '1', 'cursor': '0', 'web': '1', 'hd': '1'});
    final r = await http.get(uri, headers: _headers).timeout(const Duration(seconds: 40));
    if (r.statusCode != 200) throw Exception('Pencarian TikTok gagal (HTTP ${r.statusCode}).');
    final body = jsonDecode(r.body);
    final videos = body is Map && body['data'] is Map ? body['data']['videos'] : null;
    if (videos is List && videos.isNotEmpty && videos.first is Map) return Map<String, dynamic>.from(videos.first);
    return null;
  }

  Future<void> getTikTok(String link) async {
    final uri = Uri.parse('https://www.tikwm.com/api/').replace(queryParameters: {'url': link, 'hd': '1'});
    final r = await http.get(uri, headers: _headers).timeout(const Duration(seconds: 40));
    if (r.statusCode != 200) throw Exception('Server TikWM tidak merespons (HTTP ${r.statusCode}).');
    final j = jsonDecode(r.body);
    if (j is! Map || j['code'] != 0 || j['data'] is! Map) throw Exception(j is Map ? (j['msg'] ?? 'TikWM gagal mengambil media.').toString() : 'Respons TikWM tidak valid.');
    final d = Map<String, dynamic>.from(j['data']);
    title = (d['title'] ?? 'TikTok Content').toString();
    final images = d['images'] ?? d['image'] ?? d['photo'] ?? d['images_url'];
    if (images is List && images.isNotEmpty) {
      var i = 0;
      for (final image in images) {
        final url = image is String ? image : image is Map ? (image['url'] ?? image['src'] ?? image['image'] ?? '').toString() : '';
        if (url.isNotEmpty) items.add(MediaItem(url, 'SmartX_TikTok_Photo_${++i}.jpg'));
      }
    } else {
      for (final entry in [('hdplay', 'HD Quality'), ('play', 'Normal Quality'), ('wmplay', 'With Watermark')]) {
        final url = (d[entry.$1] ?? '').toString();
        if (url.isNotEmpty && !items.any((item) => item.url == url)) items.add(MediaItem(url, 'SmartX_TikTok_${entry.$1}.mp4', video: true, quality: entry.$2));
      }
    }
    final musicInfo = d['music_info'];
    final music = ((musicInfo is Map ? musicInfo['play'] : null) ?? d['music'] ?? d['audio'] ?? d['music_url'] ?? '').toString();
    if (music.isNotEmpty) items.add(MediaItem(music, 'SmartX_TikTok_Audio.mp3', audio: true));
  }

  Future<void> getInstagram(String link) async {
    final normalized = link.startsWith('http') ? link : 'https://$link';
    final uri = Uri.parse('https://api.siputzx.my.id/api/d/igram').replace(queryParameters: {'url': normalized});
    final r = await http.get(uri, headers: _headers).timeout(const Duration(seconds: 40));
    if (r.statusCode != 200) throw Exception('Server Instagram tidak merespons (HTTP ${r.statusCode}).');
    final j = jsonDecode(r.body);
    if (j is! Map || j['status'] != true || j['data'] is! Map) throw Exception(j is Map ? (j['message'] ?? j['msg'] ?? 'API Instagram gagal mengambil media.').toString() : 'Respons API Instagram tidak valid.');
    final d = Map<String, dynamic>.from(j['data']);
    title = (d['title'] ?? 'Instagram Media').toString();
    final media = d['media'];
    if (media is List) {
      var v = 0, p = 0;
      for (final entry in media) {
        if (entry is! Map) continue;
        final url = (entry['url'] ?? entry['src'] ?? '').toString();
        if (url.isEmpty) continue;
        final type = (entry['type'] ?? '').toString().toLowerCase();
        final isVideo = type == 'mp4' || type == 'video' || url.toLowerCase().contains('.mp4');
        items.add(MediaItem(url, isVideo ? 'SmartX_IG_Video_${++v}.mp4' : 'SmartX_IG_Photo_${++p}.jpg', video: isVideo));
      }
    }
  }

  Future<void> save(MediaItem item) async {
    try {
      _setStatus('Mengunduh ${item.name}...');
      final response = await http.get(Uri.parse(item.url), headers: _headers).timeout(const Duration(seconds: 120));
      if (response.statusCode != 200) throw Exception('Server file menolak unduhan (HTTP ${response.statusCode}).');
      final bytes = response.bodyBytes;
      if (bytes.isEmpty) throw Exception('File yang diterima kosong.');
      final contentType = response.headers['content-type'] ?? '';
      if (contentType.contains('text/html') || contentType.contains('application/json')) throw Exception('Server mengirim halaman error, bukan file media.');
      if (item.audio) {
        await const MethodChannel('smartx/downloads').invokeMethod<String>('saveAudio', {'bytes': bytes, 'fileName': item.name, 'mimeType': 'audio/mpeg'});
        _setStatus('Audio tersimpan di Download/Smart X.');
      } else {
        var allowed = await Gal.hasAccess(toAlbum: true);
        if (!allowed) {
          await Gal.requestAccess(toAlbum: true);
          allowed = await Gal.hasAccess(toAlbum: true);
        }
        if (!allowed) throw Exception('Izin Galeri ditolak. Izinkan akses foto dan video untuk Smart X.');
        final temp = await getTemporaryDirectory();
        final file = File('${temp.path}/${item.name}');
        await file.writeAsBytes(bytes, flush: true);
        if (item.video) {
          await Gal.putVideo(file.path, album: 'Smart X');
        } else {
          await Gal.putImage(file.path, album: 'Smart X');
        }
        _setStatus('Berhasil disimpan ke Galeri • album Smart X');
      }
    } catch (e) {
      _setStatus('Download gagal: ${e.toString().replaceFirst('Exception: ', '')}');
    }
  }

  Widget _preview() {
    final controller = videoController;
    if (previewUrl == null) return const SizedBox.shrink();
    return Container(
      margin: const EdgeInsets.only(top: 20), padding: const EdgeInsets.all(14),
      decoration: glass(radius: 20),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        const Row(children: [Icon(Icons.play_circle_fill, color: cyan, size: 18), SizedBox(width: 8), Text('VIDEO PREVIEW', style: TextStyle(fontSize: 12, fontWeight: FontWeight.w800, letterSpacing: 1)), Spacer(), Text('LIVE PREVIEW', style: TextStyle(color: cyan, fontSize: 9, fontWeight: FontWeight.bold))]),
        const SizedBox(height: 12),
        ClipRRect(borderRadius: BorderRadius.circular(14), child: AspectRatio(
          aspectRatio: controller != null && controller.value.isInitialized ? controller.value.aspectRatio : 9 / 16,
          child: controller != null && videoReady
              ? Stack(alignment: Alignment.center, children: [VideoPlayer(controller), IconButton.filledTonal(onPressed: () => setState(() { controller.value.isPlaying ? controller.pause() : controller.play(); }), iconSize: 30, icon: Icon(controller.value.isPlaying ? Icons.pause : Icons.play_arrow))])
              : Container(color: Colors.black, child: const Center(child: Column(mainAxisSize: MainAxisSize.min, children: [Icon(Icons.video_library_outlined, color: Colors.white54, size: 34), SizedBox(height: 8), Text('Preview tidak tersedia', style: TextStyle(color: Colors.white60, fontSize: 11))]))),
        )),
      ]),
    );
  }

  Widget _feature(IconData icon, String label, String sub) => Container(padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 6), decoration: glass(radius: 14), child: Column(children: [Icon(icon, color: glowPurple, size: 19), const SizedBox(height: 7), Text(label, style: const TextStyle(fontSize: 8, fontWeight: FontWeight.w800)), const SizedBox(height: 3), Text(sub, textAlign: TextAlign.center, style: const TextStyle(color: Colors.white38, fontSize: 7))]));

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: Text('${widget.platform} Downloader')),
    body: ListView(padding: const EdgeInsets.fromLTRB(18, 8, 18, 28), children: [
      BrandHeader(subtitle: '${widget.platform.toUpperCase()} DOWNLOADER', badge: 'ULTRA'),
      const SizedBox(height: 16),
      Container(padding: const EdgeInsets.all(20), decoration: glass(radius: 24), child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text('${widget.platform.toUpperCase()} • SMART X ENGINE', style: const TextStyle(color: purple, fontSize: 10, fontWeight: FontWeight.bold, letterSpacing: 1.3)),
        const SizedBox(height: 12), const Text('Paste link media', style: TextStyle(fontSize: 21, fontWeight: FontWeight.w800)),
        const SizedBox(height: 14),
        TextField(controller: ctrl, style: const TextStyle(fontSize: 13), decoration: InputDecoration(hintText: widget.platform == 'TikTok' ? 'Paste TikTok URL atau search keyword...' : 'Paste Instagram URL...', filled: true, fillColor: bg, prefixIcon: const Icon(Icons.link, color: purple), suffixIcon: IconButton(icon: const Icon(Icons.content_paste), onPressed: () async { final data = await Clipboard.getData('text/plain'); if (data?.text != null) ctrl.text = data!.text!; }), border: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: BorderSide(color: Colors.white.withOpacity(.1))), enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: BorderSide(color: Colors.white.withOpacity(.1))))),
        const SizedBox(height: 13),
        SizedBox(width: double.infinity, height: 50, child: FilledButton.icon(onPressed: loading ? null : analyze, icon: loading ? const SizedBox(width: 16, height: 16, child: CircularProgressIndicator(strokeWidth: 2)) : const Icon(Icons.bolt), label: Text(loading ? 'ANALYZING...' : 'ANALYZE & GET MEDIA'), style: FilledButton.styleFrom(backgroundColor: purple))),
        if (status.isNotEmpty) ...[const SizedBox(height: 14), Text(status, style: TextStyle(color: status.startsWith('Gagal') || status.startsWith('Download gagal') ? Colors.redAccent : Colors.white70, fontSize: 12, height: 1.5))],
      ])),
      _preview(),
      if (items.isNotEmpty) ...[
        const SizedBox(height: 22), const SectionTitle('AVAILABLE DOWNLOADS'),
        if (title.isNotEmpty) Padding(padding: const EdgeInsets.symmetric(vertical: 10), child: Text(title, style: const TextStyle(color: Colors.white70, fontWeight: FontWeight.w600))),
        ...items.map((item) => Container(margin: const EdgeInsets.only(bottom: 10), padding: const EdgeInsets.all(14), decoration: glass(radius: 16), child: Row(children: [
          Icon(item.audio ? Icons.audiotrack : item.video ? Icons.movie_outlined : Icons.image_outlined, color: cyan),
          const SizedBox(width: 12), Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [Text(item.quality.isEmpty ? item.name : item.quality, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 12)), if (item.quality.isNotEmpty) Text('MP4 • ${item.name}', style: const TextStyle(color: Colors.white38, fontSize: 9))])),
          const SizedBox(width: 8), FilledButton(onPressed: () => save(item), style: FilledButton.styleFrom(backgroundColor: purple, padding: const EdgeInsets.symmetric(horizontal: 13)), child: const Text('DOWNLOAD', style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold))),
        ]))),
      ],
      const SizedBox(height: 14),
      Row(children: [Expanded(child: _feature(Icons.bolt_rounded, 'ULTRA FAST', 'Instant API fetch')), const SizedBox(width: 8), Expanded(child: _feature(Icons.high_quality_rounded, 'HD QUALITY', 'Original source')), const SizedBox(width: 8), Expanded(child: _feature(Icons.collections_outlined, 'MEDIA', 'Video & photos'))]),
      const SizedBox(height: 14),
      const Text('POWERED BY SMART X • © 2026 SMART X\nGunakan media dengan menghormati hak cipta pemilik konten.', textAlign: TextAlign.center, style: TextStyle(color: Colors.white38, fontSize: 9, height: 1.6)),
    ]),
  );
}
