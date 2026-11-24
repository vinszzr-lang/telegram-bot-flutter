import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:wakelock_plus/wakelock_plus.dart';
import '../core/theme.dart';
import '../widgets/common.dart';
import 'downloader.dart';
import 'sticker.dart';

const _days = ['Minggu','Senin','Selasa','Rabu','Kamis','Jumat','Sabtu'];
const _months = ['Januari','Februari','Maret','April','Mei','Juni','Juli','Agustus','September','Oktober','November','Desember'];
const _hijriMonths = ['Muharram','Safar','Rabiul Awal','Rabiul Akhir','Jumadil Awal','Jumadil Akhir','Rajab','Syaban','Ramadan','Syawal','Zulkaidah','Zulhijah'];
const _prayerKeys = ['imsak','subuh','terbit','dhuha','dzuhur','ashar','maghrib','isya'];
const _prayerNames = ['Imsak','Subuh','Terbit','Dhuha','Dzuhur','Ashar','Maghrib','Isya'];

class HomePage extends StatefulWidget { const HomePage({super.key}); @override State<HomePage> createState() => _HomePageState(); }
class _HomePageState extends State<HomePage> {
  late DateTime now;
  Timer? ticker;
  Map<String, dynamic> prayer = {'imsak':'03:30','subuh':'03:40','terbit':'04:58','dhuha':'05:26','dzuhur':'11:19','ashar':'14:42','maghrib':'17:34','isya':'18:48'};
  String city = 'KOTA SURABAYA';
  String deviceName = 'Memindai...';
  String deviceOs = 'Mendeteksi OS • ID-ID';
  String networkType = 'Memindai...';
  String batteryState = 'Membaca baterai...';
  int batteryLevel = -1;
  bool charging = false;
  bool prayerLoading = true;
  String? _hijriDateFromApi;
  String? _hijriYearFromApi;
  int stayOn = 0;
  Future<void> _toggleStayOn() async {
    try {
      if (stayOn == 0) { await WakelockPlus.enable(); } else { await WakelockPlus.disable(); }
      if (mounted) setState(() => stayOn = 1 - stayOn);
    } catch (_) { if (mounted) showInfo(context, 'Fitur Stay On tidak tersedia pada perangkat ini.'); }
  }
  String _lastPrayerCycle = '';
  @override
  void initState() {
    super.initState();
    now = DateTime.now();
    _lastPrayerCycle = _prayerCycle(now);
    ticker = Timer.periodic(const Duration(seconds: 1), (_) {
      if (!mounted) return;
      final current = DateTime.now();
      setState(() => now = current);
      if (current.second == 0) _loadDeviceStatus();
      if (current.hour == 0 && current.minute == 0 && current.second == 0) _loadHijriDate();
      if (current.hour == 1 && current.minute == 30 && current.second == 0 &&
          _lastPrayerCycle != _prayerCycle(current)) {
        _lastPrayerCycle = _prayerCycle(current);
        _loadPrayer();
      }
    });
    _loadPrayer();
    _loadHijriDate();
    _loadDeviceStatus();
  }
  Future<void> _loadDeviceStatus() async {
    try {
      final data = await const MethodChannel('smartx/downloads').invokeMapMethod<String, dynamic>('getDeviceStatus');
      if (!mounted || data == null) return;
      setState(() {
        deviceName = (data['model'] ?? 'Android Device').toString();
        deviceOs = '${data['os'] ?? 'Android OS'} • ID-ID';
        networkType = (data['network'] ?? 'Tidak diketahui').toString();
        batteryLevel = (data['battery'] as num?)?.toInt() ?? -1;
        charging = data['charging'] == true;
        batteryState = charging ? 'Mengisi daya' : batteryLevel >= 0 && batteryLevel <= 20 ? 'Daya rendah' : 'Daya optimal';
      });
    } catch (_) { if (mounted) setState(() { deviceName = 'Android Device'; deviceOs = 'Android OS • ID-ID'; networkType = 'Tidak diketahui'; batteryState = 'Data tidak tersedia'; }); }
  }
  String _prayerCycle(DateTime value) => value.hour < 1 || (value.hour == 1 && value.minute < 30) ? '${value.year}-${value.month}-${value.day}-prev' : '${value.year}-${value.month}-${value.day}';
  @override void dispose() { ticker?.cancel(); super.dispose(); }

  Future<void> _loadHijriDate() async {
    // Use the Indonesian MABIMS calendar service instead of relying only on
    // a tabular arithmetic conversion, which can differ by one day.
    try {
      final date = '${now.year.toString().padLeft(4, '0')}-${now.month.toString().padLeft(2, '0')}-${now.day.toString().padLeft(2, '0')}';
      final uri = Uri.https('api.mabims.dev', '/api/v1/convert', {
        'date': date,
        'calendar': 'gregorian',
      });
      final response = await http.get(uri).timeout(const Duration(seconds: 12));
      if (response.statusCode != 200) return;
      final decoded = jsonDecode(response.body);
      final output = decoded is Map ? decoded['output'] : null;
      if (output is! Map) return;
      final day = output['day']?.toString();
      final month = output['month_name']?.toString();
      final year = output['year']?.toString();
      if (day == null || month == null || year == null) return;
      if (mounted) setState(() {
        _hijriDateFromApi = '$day $month';
        _hijriYearFromApi = year;
      });
    } catch (_) {
      // Keep the local fallback if the calendar service is unavailable.
    }
  }

  Future<void> _loadPrayer() async {
    try {
      final response = await http.post(Uri.parse('https://api.jerexd.my.id/api/search/jadwalsholat?apikey=CghqAXvAYLEh_T-E'), headers: {'Content-Type':'application/json'}, body: jsonEncode({'kota':'surabaya'})).timeout(const Duration(seconds: 18));
      final json = jsonDecode(response.body);
      final result = json['result'];
      if (response.statusCode == 200 && json['status'] == true && result is Map && result['jadwal'] is Map) {
        if (!mounted) return;
        setState(() { prayer = Map<String,dynamic>.from(result['jadwal']); city = (result['lokasi'] ?? city).toString(); prayerLoading = false; });
        return;
      }
    } catch (_) {}
    if (mounted) setState(() => prayerLoading = false);
  }

  String get greeting { final h=now.hour; if(h>=4&&h<11)return 'SELAMAT PAGI'; if(h>=11&&h<15)return 'SELAMAT SIANG'; if(h>=15&&h<18)return 'SELAMAT SORE'; return 'SELAMAT MALAM'; }
  String get tz { final o=now.timeZoneOffset.inHours; if(o==7)return 'WIB • UTC+7'; if(o==8)return 'WITA • UTC+8'; if(o==9)return 'WIT • UTC+9'; return 'UTC${o>=0?'+':''}$o'; }
  String get dateText => '${_days[now.weekday%7]}, ${now.day} ${_months[now.month-1]} ${now.year}';
  int get dayPercent => ((now.hour*3600+now.minute*60+now.second)/86400*100).round();
  String get midnight { final s=Duration(days:1)-Duration(hours:now.hour,minutes:now.minute,seconds:now.second); return '${s.inHours.toString().padLeft(2,'0')}:${(s.inMinutes%60).toString().padLeft(2,'0')}:${(s.inSeconds%60).toString().padLeft(2,'0')}'; }
  int get weekOfYear { final first=DateTime(now.year,1,1); return ((now.difference(first).inDays+first.weekday)/7).ceil(); }
  // Fallback is offset by one day to match the selected Indonesian reference
  // for 24 Nov 2026; the MABIMS API above takes precedence when online.
  ({String date,String year}) get hijri {
    final jd = _gregorianJd(now.year,now.month,now.day) + 1;
    final l=jd-1948440+10632; final n=((l-1)/10631).floor(); final ll=l-10631*n+354;
    final j=((10985-ll)/5316).floor()*((50*ll)/17719).floor()+((ll/5670).floor())*((43*ll)/15238).floor();
    final l2=ll-((30-j)/15).floor()*((17719*j)/50).floor()-((j/16).floor())*((15238*j)/43).floor()+29;
    final m=((24*l2)/709).floor(); final d=l2-((709*m)/24).floor(); final y=30*n+j-30;
    final fallbackDate = '$d ${_hijriMonths[(m-1).clamp(0,11).toInt()]}';
    return (date:_hijriDateFromApi ?? fallbackDate, year:'${_hijriYearFromApi ?? y.toString()} HIJRIAH');
  }
  int _gregorianJd(int y,int m,int d) { final a=((14-m)/12).floor(); final yy=y+4800-a; final mm=m+12*a-3; return d+((153*mm+2)/5).floor()+365*yy+(yy/4).floor()-(yy/100).floor()+(yy/400).floor()-32045; }
  int get nextPrayerIndex { final sec=now.hour*3600+now.minute*60+now.second; for(var i=0;i<_prayerKeys.length;i++){final p=(prayer[_prayerKeys[i]]??'00:00').toString().split(':'); if(p.length<2)continue; final t=(int.tryParse(p[0])??0)*3600+(int.tryParse(p[1])??0)*60; if(t>sec)return i;} return -1; }
  String get prayerBadge => prayerLoading ? 'MEMUAT...' : nextPrayerIndex<0 ? 'SIKLUS BERIKUTNYA' : 'BERIKUTNYA: ${_prayerNames[nextPrayerIndex].toUpperCase()}';

  @override Widget build(BuildContext context) => ListView(padding: const EdgeInsets.fromLTRB(18,18,18,112), children: [
    const BrandHeader(), const SizedBox(height:18),
    _hero(), const SizedBox(height:15), _calendar(), const SizedBox(height:15), _prayerCard(), const SizedBox(height:15), _deviceCard(),
    const SizedBox(height:17), Center(child: Text('SMART X • DESIGNED FOR THE NEXT GENERATION', style: TextStyle(color: Colors.white24,fontSize:8,letterSpacing:1.2))),
  ]);

  Widget _hero() => Container(padding: const EdgeInsets.fromLTRB(20,17,20,18), decoration: BoxDecoration(gradient: const LinearGradient(begin:Alignment.topCenter,end:Alignment.bottomCenter,colors:[Color(0xD91C1334),Color(0xF20D0919)]), borderRadius: BorderRadius.circular(26), border: Border.all(color: purple.withOpacity(.36)), boxShadow: [BoxShadow(color: Colors.black.withOpacity(.42),blurRadius:25,offset:const Offset(0,12)),BoxShadow(color:purple.withOpacity(.07),blurRadius:25)]), child: Column(children: [
    Row(mainAxisAlignment:MainAxisAlignment.spaceBetween,children:[Text(greeting,style:const TextStyle(color:glowPurple,fontSize:10,fontWeight:FontWeight.w800,letterSpacing:1.1)),Text(tz,style:const TextStyle(color:Colors.white54,fontSize:10,fontWeight:FontWeight.w700,letterSpacing:.6))]),
    const SizedBox(height:9), RichText(text:TextSpan(children:[TextSpan(text:'${now.hour.toString().padLeft(2,'0')}.${now.minute.toString().padLeft(2,'0')}.',style:const TextStyle(color:Colors.white,fontSize:48,fontWeight:FontWeight.w800,letterSpacing:1.0)),TextSpan(text:now.second.toString().padLeft(2,'0'),style:const TextStyle(color:glowPurple,fontSize:48,fontWeight:FontWeight.w800,letterSpacing:1.0))])),
    Container(margin:const EdgeInsets.only(top:4),padding:const EdgeInsets.symmetric(horizontal:13,vertical:7),decoration:BoxDecoration(color:cyan.withOpacity(.08),borderRadius:BorderRadius.circular(30),border:Border.all(color:cyan.withOpacity(.18))),child:Text(dateText,style:const TextStyle(color:Colors.white70,fontSize:10,fontWeight:FontWeight.w600))),
    const SizedBox(height:18), Row(children:[const Text('HARI INI',style:TextStyle(color:Colors.white54,fontSize:8,fontWeight:FontWeight.w800,letterSpacing:1)),const SizedBox(width:10),Expanded(child:ClipRRect(borderRadius:BorderRadius.circular(10),child:LinearProgressIndicator(value:dayPercent/100,minHeight:5,backgroundColor:Colors.white.withOpacity(.08),valueColor:const AlwaysStoppedAnimation(glowPurple)))),const SizedBox(width:9),Text('$dayPercent%',style:const TextStyle(color:glowPurple,fontSize:9,fontWeight:FontWeight.w800))])
  ]));

  Widget _calendar() {
    return SectionPanel(
      title: 'Kalender Hijriah & Waktu',
      icon: Icons.calendar_month_rounded,
      trailing: TinyBadge('MINGGU KE-$weekOfYear'),
      child: Row(children: [
        Expanded(child: Container(
          padding: const EdgeInsets.all(13),
          decoration: BoxDecoration(
            gradient: LinearGradient(colors: [gold.withOpacity(.10), gold.withOpacity(.025)]),
            borderRadius: BorderRadius.circular(15),
            border: Border.all(color: gold.withOpacity(.25)),
          ),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('KALENDER HIJRIAH', style: TextStyle(color: gold, fontSize: 8, fontWeight: FontWeight.w800, letterSpacing: .8)),
            const SizedBox(height: 12),
            Text(hijri.date, style: const TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.w800)),
            const SizedBox(height: 8),
            Row(children: [const Icon(Icons.nightlight_round, size: 12, color: gold), const SizedBox(width: 5), Text(hijri.year, style: const TextStyle(color: gold, fontSize: 8, fontWeight: FontWeight.w800))]),
          ]),
        )),
        const SizedBox(width: 10),
        Expanded(child: Container(
          padding: const EdgeInsets.all(13), decoration: subGlass(radius: 15),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('PERGANTIAN HARI', style: TextStyle(color: Colors.white54, fontSize: 8, fontWeight: FontWeight.w800, letterSpacing: .7)),
            const SizedBox(height: 15),
            FittedBox(fit: BoxFit.scaleDown, child: Text(midnight, style: const TextStyle(color: glowPurple, fontSize: 23, fontWeight: FontWeight.w800))),
            const SizedBox(height: 8),
            const Text('Menuju 00:00', style: TextStyle(color: Colors.white38, fontSize: 9)),
          ]),
        )),
      ]),
    );
  }

  Widget _prayerItem(int i) {
    final time = (prayer[_prayerKeys[i]] ?? '--:--').toString();
    final active = i == nextPrayerIndex;
    final passed = nextPrayerIndex < 0 || i < nextPrayerIndex;
    final state = active ? 'BERIKUTNYA' : passed ? 'LEWAT' : 'MENUNGGU';
    final color = active ? green : passed ? Colors.white38 : Colors.white70;
    return Container(
      width: 76,
      margin: EdgeInsets.only(right: i == 7 ? 0 : 7),
      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 7),
      decoration: BoxDecoration(
        color: active ? green.withOpacity(.12) : passed ? Colors.white.withOpacity(.025) : const Color(0xFF0B0816),
        borderRadius: BorderRadius.circular(13),
        border: Border.all(color: active ? green.withOpacity(.55) : Colors.white.withOpacity(.06)),
      ),
      child: Column(children: [
        Text(_prayerNames[i], style: TextStyle(color: color, fontSize: 9, fontWeight: FontWeight.w700)),
        const SizedBox(height: 8),
        Text(time, style: TextStyle(color: active ? green : Colors.white, fontSize: 14, fontWeight: FontWeight.w800)),
        const SizedBox(height: 6),
        Text(state, style: TextStyle(color: active ? green : Colors.white30, fontSize: 6.5, fontWeight: FontWeight.w800, letterSpacing: .3)),
      ]),
    );
  }

  Widget _prayerCard() {
    return SectionPanel(
      title: 'Jadwal Sholat', icon: Icons.nightlight_round,
      trailing: TinyBadge(prayerBadge, color: green),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(children: [
          const Icon(Icons.location_on_outlined, size: 13, color: glowPurple), const SizedBox(width: 5),
          Expanded(child: Text(city, style: const TextStyle(color: Colors.white70, fontSize: 9, fontWeight: FontWeight.w700, letterSpacing: .5))),
          Text(dateText, style: const TextStyle(color: Colors.white38, fontSize: 8)),
        ]),
        const SizedBox(height: 13),
        SingleChildScrollView(scrollDirection: Axis.horizontal, child: Row(children: List.generate(8, _prayerItem))),
      ]),
    );
  }

  Widget _deviceCard() {
    return SectionPanel(
      title: 'Perangkat & Koneksi', icon: Icons.phone_android_rounded,
      trailing: const TinyBadge('LIVE STATUS', color: green),
      child: Column(children: [
        Container(
          padding: const EdgeInsets.all(13),
          decoration: BoxDecoration(color: purple.withOpacity(.10), borderRadius: BorderRadius.circular(15), border: Border.all(color: purple.withOpacity(.17))),
          child: Row(children: [
            Container(width: 38, height: 38, decoration: BoxDecoration(color: purple.withOpacity(.17), borderRadius: BorderRadius.circular(12)), child: const Icon(Icons.shield_outlined, color: glowPurple)),
            const SizedBox(width: 11),
            Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [Text(deviceName, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w800)), const SizedBox(height: 3), Text(deviceOs, style: const TextStyle(color: Colors.white54, fontSize: 9))])),
            const Icon(Icons.verified_user_outlined, color: green, size: 19),
          ]),
        ),
        const SizedBox(height: 10),
        Row(children: [
          Expanded(child: _statBox('DAYA BATERAI', batteryLevel < 0 ? '--%' : '$batteryLevel%', batteryState, Icons.battery_charging_full_rounded, charging ? cyan : glowPurple)),
          const SizedBox(width: 10),
          Expanded(child: _statBox('JARINGAN', networkType, 'Status koneksi', Icons.wifi_rounded, cyan)),
        ]),
        const SizedBox(height: 12),
        Row(children: [
          Expanded(child: OutlinedButton.icon(
            onPressed: () => showInfo(context, 'Status perangkat: $deviceName\nSistem: $deviceOs\nBaterai: ${batteryLevel < 0 ? 'N/A' : '$batteryLevel%'} ($batteryState)\nJaringan: $networkType\nWaktu: $dateText ${now.hour}:${now.minute.toString().padLeft(2, '0')}\nZona waktu: $tz'),
            icon: const Icon(Icons.copy_rounded, size: 14), label: const Text('COPY STATUS', style: TextStyle(fontSize: 8, letterSpacing: .5)),
            style: OutlinedButton.styleFrom(foregroundColor: glowPurple, side: BorderSide(color: purple.withOpacity(.35))),
          )),
          const SizedBox(width: 9),
          Expanded(child: OutlinedButton.icon(
            onPressed: _toggleStayOn,
            icon: Icon(stayOn == 1 ? Icons.screen_lock_portrait : Icons.bedtime_outlined, size: 14),
            label: Text('STAY ON: ${stayOn == 1 ? 'ON' : 'OFF'}', style: const TextStyle(fontSize: 8, letterSpacing: .5)),
            style: OutlinedButton.styleFrom(foregroundColor: Colors.white70, side: BorderSide(color: Colors.white.withOpacity(.12))),
          )),
        ]),
      ]),
    );
  }

  Widget _statBox(String label,String value,String sub,IconData icon,Color color)=>Container(padding:const EdgeInsets.all(12),decoration:subGlass(radius:15),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Row(mainAxisAlignment:MainAxisAlignment.spaceBetween,children:[Text(label,style:const TextStyle(color:Colors.white54,fontSize:8,fontWeight:FontWeight.w800,letterSpacing:.5)),Icon(icon,color:color,size:15)]),const SizedBox(height:12),Text(value,style:const TextStyle(fontSize:20,fontWeight:FontWeight.w800)),const SizedBox(height:4),Text(sub,style:TextStyle(color:color,fontSize:8)),if(label=='DAYA BATERAI')... [const SizedBox(height:10),ClipRRect(borderRadius:BorderRadius.circular(10),child:LinearProgressIndicator(value:batteryLevel<0?null:batteryLevel/100,minHeight:4,backgroundColor:Colors.white.withOpacity(.08),valueColor:AlwaysStoppedAnimation(color)))]]));
}

class ToolsPage extends StatelessWidget { const ToolsPage({super.key}); @override Widget build(BuildContext context) => ListView(padding:const EdgeInsets.fromLTRB(18,18,18,112),children:[const BrandHeader(subtitle:'PUSAT FITUR',badge:'2 / 3'),const SizedBox(height:20),Container(padding:const EdgeInsets.all(19),decoration:glass(radius:22),child:const Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('Pusat Fitur',style:TextStyle(fontSize:23,fontWeight:FontWeight.w800)),SizedBox(height:6),Text('Pilih modul utilitas Smart X yang ingin digunakan.',style:TextStyle(color:Colors.white60,fontSize:11,height:1.5))])),const SizedBox(height:18),GridView.count(shrinkWrap:true,physics:const NeverScrollableScrollPhysics(),crossAxisCount:2,crossAxisSpacing:12,mainAxisSpacing:12,childAspectRatio:.96,children:[
  FeatureTile(icon:Icons.download_rounded,title:'Downloader',desc:'TikTok, YouTube, Instagram & lainnya',onTap:()=>Navigator.push(context,MaterialPageRoute(builder:(_)=>const DownloaderMenu()))),
  FeatureTile(icon:Icons.sticky_note_2_outlined,title:'Sticker Maker',desc:'Ubah foto & gambar jadi stiker instan',onTap:()=>Navigator.push(context,MaterialPageRoute(builder:(_)=>const StickerPage()))),
  const FeatureTile(icon:Icons.add_rounded,title:'Segera Hadir',desc:'Slot modul utilitas berikutnya',muted:true),const FeatureTile(icon:Icons.add_rounded,title:'Segera Hadir',desc:'Slot modul utilitas berikutnya',muted:true),
])]); }

class CreditsPage extends StatelessWidget { const CreditsPage({super.key}); @override Widget build(BuildContext context)=>ListView(padding:const EdgeInsets.fromLTRB(18,18,18,112),children:[const BrandHeader(subtitle:'HALL OF CREDITS',badge:'3 / 3'),const SizedBox(height:25),Container(padding:const EdgeInsets.symmetric(vertical:28),decoration:glass(radius:24),child:Column(children:[Container(width:86,height:86,decoration:BoxDecoration(shape:BoxShape.circle,gradient:const LinearGradient(colors:[Color(0xFF9333EA),Color(0xFF6D28D9)]),boxShadow:[BoxShadow(color:purple.withOpacity(.35),blurRadius:28)]),alignment:Alignment.center,child:const Text('X',style:TextStyle(fontSize:48,fontWeight:FontWeight.w900))),const SizedBox(height:13),const Text('Smart X',style:TextStyle(fontSize:25,fontWeight:FontWeight.w800)),const SizedBox(height:8),const TinyBadge('DEVELOPED BY VINZZ') ])),const SizedBox(height:16),Container(padding:const EdgeInsets.all(18),decoration:glass(),child:const Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('Tentang Smart X',style:TextStyle(fontSize:14,fontWeight:FontWeight.w800)),SizedBox(height:9),Text('Smart X adalah pusat asisten utilitas serba guna berdesain Obsidian Dark Glassmorphism yang modern dan presisi. Dirancang untuk kemudahan akses pengunduhan media lintas platform, pembuatan stiker instan, pemantauan waktu Masehi, Hijriah, jadwal sholat otomatis, serta status perangkat secara real-time.',style:TextStyle(color:Colors.white60,fontSize:11,height:1.65))])),const SizedBox(height:14),Container(padding:const EdgeInsets.all(18),decoration:glass(),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[const Text('Spesifikasi & Credits',style:TextStyle(fontSize:14,fontWeight:FontWeight.w800)),const SizedBox(height:12),_row('Creator & Developer','Vinzz'),_row('Edisi Build','v1.6 Obsidian'),_row('Kalender & Sholat','Masehi, Hijriah & Auto 01:30'),_row('Status Sistem','Aktif & Optimal',green)]))]);
  Widget _row(String a,String b,[Color c=Colors.white70])=>Padding(padding:const EdgeInsets.symmetric(vertical:8),child:Row(children:[Expanded(child:Text(a,style:const TextStyle(color:Colors.white54,fontSize:10))),Text(b,style:TextStyle(color:c,fontSize:10,fontWeight:FontWeight.w700))])); }
