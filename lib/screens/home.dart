import 'dart:async';
import 'dart:convert';
import 'dart:ui' show FontFeature;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:flutter_svg/flutter_svg.dart';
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
// Countdown follows the five daily fardhu prayer times. Imsak, Terbit and Dhuha
// remain visible in the timetable but are not treated as fardhu prayer targets.
const _fardhuKeys = ['subuh','dzuhur','ashar','maghrib','isya'];
const _fardhuNames = ['Subuh','Dzuhur','Ashar','Maghrib','Isya'];

class HomePage extends StatefulWidget { const HomePage({super.key}); @override State<HomePage> createState() => _HomePageState(); }
class _HomePageState extends State<HomePage> {
  late DateTime now;
  Timer? ticker;
  Map<String, dynamic> prayer = {'imsak':'03:30','subuh':'03:40','terbit':'04:58','dhuha':'05:26','dzuhur':'11:20','ashar':'14:43','maghrib':'17:35','isya':'18:48'};
  String city = 'UDANAWU • KAB. BLITAR';
  String deviceName = 'Memindai perangkat...';
  String deviceOs = 'Mendeteksi Android';
  String networkType = 'Memindai jaringan...';
  int batteryLevel = -1;
  bool charging = false;
  bool prayerLoading = true;
  bool weatherLoading = true;
  String weatherTemp = '--°C';
  String weatherDesc = 'Memuat cuaca...';
  String? weatherImageUrl;
  DateTime? weatherForecastTime;
  String? _hijriDateFromApi;
  String? _hijriYearFromApi;
  int stayOn = 0;
  static const String _weatherEndpoint = 'https://api.bmkg.go.id/publik/prakiraan-cuaca?adm4=35.05.02.2006';
  static final DateTime _ramadanStart = DateTime(2027, 2, 8);
  static final DateTime _ramadanEnd = DateTime(2027, 3, 9);

  @override
  void initState() {
    super.initState();
    now = DateTime.now();
    ticker = Timer.periodic(const Duration(seconds: 1), (_) {
      if (!mounted) return;
      final current = DateTime.now();
      setState(() => now = current);
      if (current.second == 0) _loadDeviceStatus();
      if (current.minute == 0 && current.second == 0 && current.hour % 3 == 0) _loadWeather();
      if (current.hour == 0 && current.minute == 5 && current.second == 0) {
        _loadHijriDate();
        _loadPrayer();
      }
    });
    _loadPrayer();
    _loadWeather();
    _loadHijriDate();
    _loadDeviceStatus();
  }

  @override void dispose() { ticker?.cancel(); super.dispose(); }

  Future<void> _toggleStayOn() async {
    try {
      if (stayOn == 0) { await WakelockPlus.enable(); } else { await WakelockPlus.disable(); }
      if (mounted) setState(() => stayOn = 1 - stayOn);
    } catch (_) { if (mounted) showInfo(context, 'Fitur Stay On tidak tersedia pada perangkat ini.'); }
  }

  Future<void> _loadDeviceStatus() async {
    try {
      final data = await const MethodChannel('smartx/downloads').invokeMapMethod<String, dynamic>('getDeviceStatus');
      if (!mounted || data == null) return;
      setState(() {
        deviceName = (data['model'] ?? 'Android Device').toString();
        deviceOs = (data['os'] ?? 'Android').toString();
        networkType = (data['network'] ?? 'Tidak diketahui').toString();
        batteryLevel = (data['battery'] as num?)?.toInt() ?? -1;
        charging = data['charging'] == true;
      });
    } catch (_) {
      if (mounted) setState(() { deviceName = 'Android Device'; deviceOs = 'Android'; networkType = 'Status tidak tersedia'; });
    }
  }

  Future<void> _loadPrayer() async {
    for (final locationQuery in ['udanawu', 'blitar']) {
      try {
        final response = await http.post(
          Uri.parse('https://api.jerexd.my.id/api/search/jadwalsholat?apikey=CghqAXvAYLEh_T-E'),
          headers: {'Content-Type':'application/json'},
          body: jsonEncode({'kota':locationQuery}),
        ).timeout(const Duration(seconds: 18));
        final decoded = jsonDecode(response.body);
        final result = decoded is Map ? decoded['result'] : null;
        if (response.statusCode == 200 && decoded is Map && decoded['status'] == true && result is Map && result['jadwal'] is Map) {
          final incoming = Map<String,dynamic>.from(result['jadwal']);
          if (!mounted) return;
          setState(() {
            prayer = {...prayer, ...incoming};
            city = 'UDANAWU • KAB. BLITAR';
            prayerLoading = false;
          });
          return;
        }
      } catch (_) {}
    }
    if (mounted) setState(() => prayerLoading = false);
  }

  Future<void> _loadWeather() async {
    if (mounted) setState(() => weatherLoading = true);
    try {
      final response = await http.get(Uri.parse(_weatherEndpoint), headers: {'Accept':'application/json'}).timeout(const Duration(seconds: 18));
      if (response.statusCode != 200) throw Exception('HTTP ${response.statusCode}');
      final decoded = jsonDecode(response.body);
      final root = decoded is Map ? decoded['data'] : null;
      final groups = root is Map ? root['weather'] : null;
      if (groups is! List || groups.isEmpty) throw Exception('Format BMKG tidak dikenali');
      final first = groups.first;
      final nested = first is Map ? first['cuaca'] : null;
      if (nested is! List) throw Exception('Prakiraan kosong');
      final forecasts = <Map<String,dynamic>>[];
      for (final group in nested) {
        if (group is List) {
          for (final item in group) { if (item is Map) forecasts.add(Map<String,dynamic>.from(item)); }
        } else if (group is Map) { forecasts.add(Map<String,dynamic>.from(group)); }
      }
      if (forecasts.isEmpty) throw Exception('Prakiraan kosong');
      forecasts.sort((a,b) => (DateTime.tryParse('${a['local_datetime'] ?? ''}') ?? DateTime(2100)).compareTo(DateTime.tryParse('${b['local_datetime'] ?? ''}') ?? DateTime(2100)));
      final chosen = forecasts.firstWhere((item) {
        final dt = DateTime.tryParse('${item['local_datetime'] ?? ''}');
        return dt != null && !dt.isBefore(DateTime.now());
      }, orElse: () => forecasts.last);
      final temp = chosen['t'];
      final descRaw = (chosen['weather_desc'] ?? 'Cuaca tidak diketahui').toString();
      final desc = _simpleWeather(descRaw);
      final image = (chosen['image'] ?? '').toString().trim();
      final forecastTime = DateTime.tryParse('${chosen['local_datetime'] ?? ''}');
      if (!mounted) return;
      setState(() {
        weatherTemp = temp == null ? '--°C' : '${temp}°C';
        weatherDesc = desc;
        weatherImageUrl = image.isEmpty ? null : image.replaceAll(' ', '%20');
        weatherForecastTime = forecastTime;
        weatherLoading = false;
      });
    } catch (_) {
      if (mounted) setState(() {
        weatherLoading = false;
        if (weatherDesc == 'Memuat cuaca...') weatherDesc = 'Cuaca belum tersedia';
      });
    }
  }

  String _simpleWeather(String value) {
    final v = value.toLowerCase();
    if (v.contains('hujan')) return 'Hujan';
    if (v.contains('mendung') || v.contains('berawan tebal')) return 'Mendung';
    if (v.contains('cerah')) return 'Cerah';
    if (v.contains('berawan')) return 'Berawan';
    return value;
  }

  Future<void> _loadHijriDate() async {
    try {
      final date = '${now.year.toString().padLeft(4,'0')}-${now.month.toString().padLeft(2,'0')}-${now.day.toString().padLeft(2,'0')}';
      final uri = Uri.https('api.mabims.dev','/api/v1/convert',{'date':date,'calendar':'gregorian'});
      final response = await http.get(uri).timeout(const Duration(seconds: 12));
      if (response.statusCode != 200) return;
      final decoded = jsonDecode(response.body);
      final output = decoded is Map ? decoded['output'] : null;
      if (output is! Map) return;
      final day = output['day']?.toString();
      final month = output['month_name']?.toString();
      final year = output['year']?.toString();
      if (day == null || month == null || year == null) return;
      if (mounted) setState(() { _hijriDateFromApi = '$day $month'; _hijriYearFromApi = year; });
    } catch (_) {}
  }

  String get greeting { final h=now.hour; if(h>=4&&h<11)return 'SELAMAT PAGI'; if(h>=11&&h<15)return 'SELAMAT SIANG'; if(h>=15&&h<18)return 'SELAMAT SORE'; return 'SELAMAT MALAM'; }
  String get tz { final o=now.timeZoneOffset.inHours; if(o==7)return 'WIB • UTC+7'; if(o==8)return 'WITA • UTC+8'; if(o==9)return 'WIT • UTC+9'; return 'UTC${o>=0?'+':''}$o'; }
  String get dateText => '${_days[now.weekday%7]}, ${now.day} ${_months[now.month-1]} ${now.year}';
  int get dayPercent => ((now.hour*3600+now.minute*60+now.second)/86400*100).round();
  String get midnight { final s=DateTime(now.year,now.month,now.day+1).difference(now); return '${s.inHours.toString().padLeft(2,'0')}:${(s.inMinutes%60).toString().padLeft(2,'0')}:${(s.inSeconds%60).toString().padLeft(2,'0')}'; }
  int get weekOfYear { final first=DateTime(now.year,1,1); return ((now.difference(first).inDays+first.weekday)/7).ceil(); }

  ({String date,String year}) get hijri {
    if (_hijriDateFromApi != null && _hijriYearFromApi != null) return (date:_hijriDateFromApi!,year:'${_hijriYearFromApi!} H');
    final jd=_gregorianJd(now.year,now.month,now.day)+1; final l=jd-1948440+10632; final n=((l-1)/10631).floor(); final ll=l-10631*n+354;
    final j=((10985-ll)/5316).floor()*((50*ll)/17719).floor()+((ll/5670).floor())*((43*ll)/15238).floor();
    final l2=ll-((30-j)/15).floor()*((17719*j)/50).floor()-((j/16).floor())*((15238*j)/43).floor()+29;
    final m=((24*l2)/709).floor(); final d=l2-((709*m)/24).floor(); final y=30*n+j-30;
    return (date:'$d ${_hijriMonths[(m-1).clamp(0,11).toInt()]}',year:'$y H');
  }
  int _gregorianJd(int y,int m,int d) { final a=((14-m)/12).floor(); final yy=y+4800-a; final mm=m+12*a-3; return d+((153*mm+2)/5).floor()+365*yy+(yy/4).floor()-(yy/100).floor()+(yy/400).floor()-32045; }

  DateTime _prayerDate(String key, DateTime day) {
    final raw = (prayer[key] ?? '00:00').toString();
    final match = RegExp(r'(\d{1,2}):(\d{2})').firstMatch(raw);
    final h = int.tryParse(match?.group(1) ?? '') ?? 0;
    final m = int.tryParse(match?.group(2) ?? '') ?? 0;
    return DateTime(day.year,day.month,day.day,h,m);
  }
  ({String key,String name,DateTime at}) get nextPrayer {
    for (var i=0;i<_fardhuKeys.length;i++) {
      final at = _prayerDate(_fardhuKeys[i],now);
      if (at.isAfter(now)) return (key:_fardhuKeys[i],name:_fardhuNames[i],at:at);
    }
    final tomorrow = DateTime(now.year,now.month,now.day+1);
    return (key:'subuh',name:'Subuh',at:_prayerDate('subuh',tomorrow));
  }
  Duration get prayerRemaining => nextPrayer.at.difference(now);
  String _two(int value) => value.toString().padLeft(2,'0');
  String get prayerCountdown => '${_two(prayerRemaining.inHours)} : ${_two(prayerRemaining.inMinutes%60)} : ${_two(prayerRemaining.inSeconds%60)}';
  String get prayerBadge => prayerLoading ? 'MEMUAT JADWAL' : 'BERIKUTNYA: ${nextPrayer.name.toUpperCase()} ${_two(nextPrayer.at.hour)}:${_two(nextPrayer.at.minute)}';
  int get nextPrayerIndex => _prayerKeys.indexOf(nextPrayer.key);
  int get ramadanDays => _ramadanStart.difference(DateTime(now.year,now.month,now.day)).inDays;
  String get ramadanCountdown => ramadanDays > 0 ? '$ramadanDays Hari Lagi' : ramadanDays == 0 ? 'Mulai Hari Ini' : 'Ramadan Berlangsung';

  @override Widget build(BuildContext context) => ListView(padding: const EdgeInsets.fromLTRB(16,14,16,112), children: [
    _homeHeader(), const SizedBox(height:14),
    _hero(), const SizedBox(height:12), _calendar(), const SizedBox(height:12), _ramadanCard(), const SizedBox(height:12), _prayerCard(), const SizedBox(height:12), _deviceCard(),
    const SizedBox(height:16), const Center(child: Text('SMART X • DESIGNED FOR THE NEXT GENERATION', style: TextStyle(color: Colors.white24,fontSize:8,letterSpacing:1.1))),
  ]);

  Widget _homeHeader() => Row(children:[
    Container(width:48,height:48,decoration:BoxDecoration(borderRadius:BorderRadius.circular(13),color:const Color(0xFF102B37),border:Border.all(color:cyan.withOpacity(.55)),boxShadow:[BoxShadow(color:cyan.withOpacity(.13),blurRadius:15)]),alignment:Alignment.center,child:const Text('X',style:TextStyle(fontSize:29,fontWeight:FontWeight.w900,color:cyan))),
    const SizedBox(width:12),
    const Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('Smart X',style:TextStyle(fontSize:21,fontWeight:FontWeight.w800,letterSpacing:-.3)),Text('HOME DASHBOARD',style:TextStyle(color:Color(0xFF9FB3C1),fontSize:9,fontWeight:FontWeight.w700,letterSpacing:1.2))])),
    IconButton(onPressed:()=>showInfo(context,'Notifikasi Smart X'),icon:const Icon(Icons.notifications_none_rounded,color:Colors.white,size:25)),
    Container(width:1,height:30,color:Colors.white.withOpacity(.12),margin:const EdgeInsets.symmetric(horizontal:7)),
    Container(width:42,height:42,decoration:BoxDecoration(shape:BoxShape.circle,color:const Color(0xFF12303B),border:Border.all(color:cyan.withOpacity(.25))),alignment:Alignment.center,child:const Text('V',style:TextStyle(color:cyan,fontSize:21,fontWeight:FontWeight.w800))),
  ]);

  BoxDecoration _panel({double radius=22, Color border=const Color(0xFF334657)}) => BoxDecoration(
    color: const Color(0xE9121D27), borderRadius: BorderRadius.circular(radius),
    border: Border.all(color:border.withOpacity(.72)),
    boxShadow:[BoxShadow(color:Colors.black.withOpacity(.24),blurRadius:18,offset:const Offset(0,8))],
  );
  Widget _hero() => Container(decoration:_panel(radius:25,border:cyan),padding:const EdgeInsets.fromLTRB(18,16,16,15),child:Row(children:[
    Expanded(flex:6,child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
      Text('$greeting 👋',style:const TextStyle(color:Color(0xFFB6C8D7),fontSize:11,fontWeight:FontWeight.w700)),
      const SizedBox(height:7),
      FittedBox(alignment:Alignment.centerLeft,fit:BoxFit.scaleDown,child:RichText(text:TextSpan(children:[
        TextSpan(text:'${_two(now.hour)}.${_two(now.minute)}.',style:const TextStyle(color:Colors.white,fontSize:43,fontWeight:FontWeight.w800,letterSpacing:1)),
        TextSpan(text:_two(now.second),style:const TextStyle(color:cyan,fontSize:43,fontWeight:FontWeight.w800,letterSpacing:1)),
      ]))),
      const SizedBox(height:6),Text(dateText,style:const TextStyle(color:Color(0xFFB8C7D5),fontSize:10,fontWeight:FontWeight.w600)),
      const SizedBox(height:15),Row(children:[const Text('HARI INI',style:TextStyle(color:Colors.white54,fontSize:8,fontWeight:FontWeight.w800)),const SizedBox(width:8),Expanded(child:ClipRRect(borderRadius:BorderRadius.circular(9),child:LinearProgressIndicator(value:dayPercent/100,minHeight:5,backgroundColor:Colors.white.withOpacity(.09),valueColor:const AlwaysStoppedAnimation(cyan)))),const SizedBox(width:8),Text('$dayPercent%',style:const TextStyle(color:cyan,fontSize:9,fontWeight:FontWeight.w800))]),
    ])),
    Container(width:1,height:130,margin:const EdgeInsets.symmetric(horizontal:12),color:Colors.white.withOpacity(.12)),
    Expanded(flex:4,child:Column(children:[
      SizedBox(height:70,width:82,child:weatherImageUrl==null?Icon(Icons.cloud_outlined,size:52,color:cyan.withOpacity(.8)):SvgPicture.network(weatherImageUrl!,fit:BoxFit.contain,placeholderBuilder:(_)=>Icon(Icons.cloud_outlined,size:48,color:cyan.withOpacity(.8)),)),
      Text(weatherTemp,style:const TextStyle(color:Colors.white,fontSize:25,fontWeight:FontWeight.w800)),
      const SizedBox(height:2),Text(weatherLoading?'Memuat...':weatherDesc,style:const TextStyle(color:Color(0xFFB8C7D5),fontSize:9,fontWeight:FontWeight.w600),textAlign:TextAlign.center),
      const SizedBox(height:6),const Text('Mangunan, Udanawu',style:TextStyle(color:Color(0xFF8FA5B7),fontSize:8),textAlign:TextAlign.center),
      if(weatherForecastTime!=null)Text('BMKG • ${_two(weatherForecastTime!.hour)}:${_two(weatherForecastTime!.minute)}',style:const TextStyle(color:Colors.white38,fontSize:7)),
    ])),
  ]));

  Widget _calendar() => Container(decoration:_panel(),padding:const EdgeInsets.all(15),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
    Row(children:[const Icon(Icons.calendar_month_rounded,color:cyan,size:18),const SizedBox(width:9),const Expanded(child:Text('Kalender Hijriah & Masehi',style:TextStyle(fontSize:14,fontWeight:FontWeight.w700))),Container(padding:const EdgeInsets.symmetric(horizontal:11,vertical:7),decoration:BoxDecoration(color:const Color(0xFF172532),borderRadius:BorderRadius.circular(22),border:Border.all(color:Colors.white.withOpacity(.10))),child:const Row(children:[Text('Lihat Semua',style:TextStyle(color:Colors.white70,fontSize:9)),SizedBox(width:5),Icon(Icons.arrow_forward_rounded,size:12,color:Colors.white70)]))]),
    const SizedBox(height:13),Row(children:[
      Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[const Text('KALENDER MASEHI',style:TextStyle(color:Color(0xFF8FA8B9),fontSize:8,fontWeight:FontWeight.w700)),const SizedBox(height:8),Text('${_days[now.weekday%7]}, ${now.day} ${_months[now.month-1]} ${now.year}',style:const TextStyle(fontSize:15,fontWeight:FontWeight.w800)),const SizedBox(height:4),Text(dateText,style:const TextStyle(color:Color(0xFF8FA8B9),fontSize:10))])),
      Container(width:1,height:64,color:Colors.white.withOpacity(.10),margin:const EdgeInsets.symmetric(horizontal:12)),
      Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[const Text('KALENDER HIJRIAH',style:TextStyle(color:Color(0xFF8FA8B9),fontSize:8,fontWeight:FontWeight.w700)),const SizedBox(height:8),Text(hijri.date,style:const TextStyle(fontSize:15,fontWeight:FontWeight.w800)),const SizedBox(height:4),Text(hijri.year,style:const TextStyle(color:Color(0xFF8FA8B9),fontSize:10))])),
    ]),
  ]));

  Widget _ramadanCard() => Container(decoration:_panel(radius:22,border:const Color(0xFF477184)),padding:const EdgeInsets.all(15),child:Row(children:[
    Expanded(flex:4,child:Column(children:[const Icon(Icons.nightlight_round,size:52,color:Color(0xFFE0E9F0)),const SizedBox(height:3),const Icon(Icons.account_balance_rounded,size:43,color:Color(0xFF7E9AAE))])),
    Container(width:1,height:90,color:Colors.white.withOpacity(.13),margin:const EdgeInsets.symmetric(horizontal:12)),
    Expanded(flex:7,child:Column(crossAxisAlignment:CrossAxisAlignment.center,children:[
      const Text('MENUJU RAMADHAN',style:TextStyle(color:Color(0xFFB7C8D5),fontSize:10,fontWeight:FontWeight.w700,letterSpacing:1.2)),
      const SizedBox(height:4),FittedBox(fit:BoxFit.scaleDown,child:Text(ramadanCountdown,style:const TextStyle(color:Colors.white,fontSize:30,fontWeight:FontWeight.w800))),
      const SizedBox(height:8),Container(padding:const EdgeInsets.symmetric(horizontal:10,vertical:7),decoration:BoxDecoration(color:Colors.black.withOpacity(.20),borderRadius:BorderRadius.circular(22),border:Border.all(color:cyan.withOpacity(.35))),child:Row(mainAxisAlignment:MainAxisAlignment.center,children:[const Icon(Icons.calendar_month,size:13,color:cyan),const SizedBox(width:6),Flexible(child:Text('8 Februari – 9 Maret 2027*',style:const TextStyle(color:Colors.white,fontSize:9,fontWeight:FontWeight.w700),overflow:TextOverflow.ellipsis))])),
      const SizedBox(height:4),const Text('1448 H • *Perkiraan',style:TextStyle(color:Color(0xFF91A5B5),fontSize:8)),
    ])),
  ]));

  Widget _prayerItem(int i) {
    final key=_prayerKeys[i]; final time=(prayer[key]??'--:--').toString();
    final active=key==nextPrayer.key;
    final fardhu=_fardhuKeys.contains(key);
    final passed=fardhu && _prayerDate(key,now).isBefore(now) && key!=nextPrayer.key;
    final color=active?cyan:passed?Colors.white38:Colors.white70;
    return Container(width:73,margin:EdgeInsets.only(right:i==7?0:7),padding:const EdgeInsets.symmetric(vertical:11,horizontal:5),decoration:BoxDecoration(color:active?cyan.withOpacity(.10):const Color(0xFF17232E),borderRadius:BorderRadius.circular(14),border:Border.all(color:active?cyan.withOpacity(.8):Colors.white.withOpacity(.09))),child:Column(children:[
      Text(_prayerNames[i],style:TextStyle(color:color,fontSize:9,fontWeight:FontWeight.w700)),const SizedBox(height:7),Text(time,style:TextStyle(color:active?cyan:Colors.white,fontSize:13,fontWeight:FontWeight.w800)),const SizedBox(height:6),Text(active?'BERIKUTNYA':fardhu?(passed?'LEWAT':'NANTI'):'INFO',style:TextStyle(color:active?cyan:Colors.white30,fontSize:6.5,fontWeight:FontWeight.w800,letterSpacing:.25)),
    ]));
  }

  Widget _prayerCard() => Container(decoration:_panel(radius:22,border:const Color(0xFF4A6272)),padding:const EdgeInsets.all(15),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
    Row(children:[const Icon(Icons.nightlight_round,color:cyan,size:19),const SizedBox(width:9),const Expanded(child:Text('Jadwal Sholat',style:TextStyle(fontSize:15,fontWeight:FontWeight.w800))),Container(padding:const EdgeInsets.symmetric(horizontal:10,vertical:7),decoration:BoxDecoration(color:green.withOpacity(.10),borderRadius:BorderRadius.circular(24),border:Border.all(color:green.withOpacity(.35))),child:Row(mainAxisSize:MainAxisSize.min,children:[const Icon(Icons.timer_outlined,color:green,size:13),const SizedBox(width:5),Text(prayerLoading?'Memuat jadwal':'Berikutnya: ${nextPrayer.name} ${_two(nextPrayer.at.hour)}:${_two(nextPrayer.at.minute)}',style:const TextStyle(color:Color(0xFF8BE2C0),fontSize:8,fontWeight:FontWeight.w700))]))]),
    const SizedBox(height:12),
    SingleChildScrollView(scrollDirection:Axis.horizontal,child:Row(children:List.generate(_prayerKeys.length,_prayerItem))),
    const SizedBox(height:10),
    Row(crossAxisAlignment:CrossAxisAlignment.end,children:[
      Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[const SizedBox(height:18),Row(children:[const Icon(Icons.location_on_rounded,color:Color(0xFF91A8B9),size:14),const SizedBox(width:5),Flexible(child:Text('MANGUNAN • UDANAWU',style:const TextStyle(color:Color(0xFFB4C2CE),fontSize:8,fontWeight:FontWeight.w700),overflow:TextOverflow.ellipsis))]),const SizedBox(height:4),Text(dateText,style:const TextStyle(color:Colors.white38,fontSize:8))])),
      Container(width:150,padding:const EdgeInsets.fromLTRB(10,9,10,8),decoration:BoxDecoration(color:const Color(0xFF0D1D29),borderRadius:BorderRadius.circular(15),border:Border.all(color:cyan.withOpacity(.38)),boxShadow:[BoxShadow(color:cyan.withOpacity(.08),blurRadius:14)]),child:Column(children:[
        Text('MENUJU ${nextPrayer.name.toUpperCase()}',style:const TextStyle(color:Color(0xFF83B8C7),fontSize:7,fontWeight:FontWeight.w800,letterSpacing:.5)),
        const SizedBox(height:3),FittedBox(fit:BoxFit.scaleDown,child:Text(prayerLoading?'-- : -- : --':prayerCountdown,style:const TextStyle(color:Colors.white,fontSize:22,fontWeight:FontWeight.w800,letterSpacing:1,fontFeatures:[FontFeature.tabularFigures()]))),
        const Row(mainAxisAlignment:MainAxisAlignment.spaceEvenly,children:[Text('JAM',style:TextStyle(color:Colors.white38,fontSize:6)),Text('MENIT',style:TextStyle(color:Colors.white38,fontSize:6)),Text('DETIK',style:TextStyle(color:Colors.white38,fontSize:6))]),
        const SizedBox(height:5),ClipRRect(borderRadius:BorderRadius.circular(5),child:LinearProgressIndicator(value:1-(prayerRemaining.inSeconds%3600)/3600,minHeight:3,backgroundColor:Colors.white.withOpacity(.07),valueColor:const AlwaysStoppedAnimation(cyan))),
      ])),
    ]),
  ]));

  Future<void> _copyStatus() async {
    final batteryText = batteryLevel < 0 ? 'N/A' : '$batteryLevel%';
    final text = [
      'Smart X', 'Perangkat: $deviceName', 'OS: $deviceOs',
      'Baterai: $batteryText', 'Jaringan: $networkType',
      'Cuaca: $weatherTemp $weatherDesc', 'Lokasi: Mangunan, Udanawu, Blitar',
      'Waktu: $dateText ${_two(now.hour)}:${_two(now.minute)}:${_two(now.second)}',
    ].join('\n');
    await Clipboard.setData(ClipboardData(text: text));
    if (mounted) showInfo(context, 'Status Smart X berhasil disalin.');
  }

  Widget _deviceCard() => Column(children:[
    Container(decoration:_panel(),padding:const EdgeInsets.all(15),child:Column(children:[
      Row(children:[const Icon(Icons.phone_android_rounded,color:cyan,size:18),const SizedBox(width:9),const Expanded(child:Text('Perangkat & Koneksi',style:TextStyle(fontSize:14,fontWeight:FontWeight.w800))),const TinyBadge('LIVE STATUS',color:green)]),
      const SizedBox(height:12),Container(padding:const EdgeInsets.all(12),decoration:BoxDecoration(color:const Color(0xFF17232E),borderRadius:BorderRadius.circular(15),border:Border.all(color:Colors.white.withOpacity(.08))),child:Row(children:[Container(width:42,height:42,decoration:BoxDecoration(color:cyan.withOpacity(.10),borderRadius:BorderRadius.circular(12)),child:const Icon(Icons.devices_rounded,color:cyan)),const SizedBox(width:10),Expanded(child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text(deviceName,style:const TextStyle(fontSize:12,fontWeight:FontWeight.w800)),const SizedBox(height:3),Text(deviceOs,style:const TextStyle(color:Colors.white54,fontSize:9))])),Text(networkType,style:const TextStyle(color:Color(0xFFB5C4D0),fontSize:9))])),
    ])),
    const SizedBox(height:10),Row(children:[
      Expanded(child:_metricCard('DAYA BATERAI',batteryLevel<0?'--%':'$batteryLevel%',charging?'Mengisi daya':'Daya optimal',Icons.battery_charging_full_rounded,green,batteryLevel<0?null:batteryLevel/100)),
      const SizedBox(width:10),Expanded(child:_metricCard('JARINGAN',networkType,'Status koneksi perangkat',Icons.wifi_rounded,cyan,null)),
    ]),
    const SizedBox(height:10),Row(children:[
      Expanded(child:OutlinedButton.icon(onPressed:_copyStatus,icon:const Icon(Icons.copy_rounded,size:14),label:const Text('COPY STATUS',style:TextStyle(fontSize:8)),style:OutlinedButton.styleFrom(foregroundColor:cyan,side:BorderSide(color:cyan.withOpacity(.25))))),
      const SizedBox(width:9),Expanded(child:OutlinedButton.icon(onPressed:_toggleStayOn,icon:Icon(stayOn==1?Icons.screen_lock_portrait:Icons.bedtime_outlined,size:14),label:Text('STAY ON: ${stayOn==1?'ON':'OFF'}',style:const TextStyle(fontSize:8)),style:OutlinedButton.styleFrom(foregroundColor:Colors.white70,side:BorderSide(color:Colors.white.withOpacity(.12))))),
    ]),
  ]);

  Widget _metricCard(String title,String value,String subtitle,IconData icon,Color color,double? progress)=>Container(padding:const EdgeInsets.all(12),decoration:_panel(radius:18),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Row(children:[Icon(icon,color:color,size:16),const SizedBox(width:7),Expanded(child:Text(title,style:const TextStyle(color:Color(0xFFB9C7D1),fontSize:8,fontWeight:FontWeight.w800)))]),const SizedBox(height:9),Text(value,style:const TextStyle(color:Colors.white,fontSize:19,fontWeight:FontWeight.w800),maxLines:1,overflow:TextOverflow.ellipsis),const SizedBox(height:3),Text(subtitle,style:TextStyle(color:color.withOpacity(.9),fontSize:8),maxLines:1,overflow:TextOverflow.ellipsis),if(progress!=null)...[const SizedBox(height:9),ClipRRect(borderRadius:BorderRadius.circular(5),child:LinearProgressIndicator(value:progress,minHeight:4,backgroundColor:Colors.white.withOpacity(.08),valueColor:AlwaysStoppedAnimation(color)))]]));
}

class ToolsPage extends StatelessWidget { const ToolsPage({super.key}); @override Widget build(BuildContext context) => ListView(padding:const EdgeInsets.fromLTRB(18,18,18,112),children:[const BrandHeader(subtitle:'PUSAT FITUR',badge:'2 / 3'),const SizedBox(height:20),Container(padding:const EdgeInsets.all(19),decoration:glass(radius:22),child:const Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('Pusat Fitur',style:TextStyle(fontSize:23,fontWeight:FontWeight.w800)),SizedBox(height:6),Text('Pilih modul utilitas Smart X yang ingin digunakan.',style:TextStyle(color:Colors.white60,fontSize:11,height:1.5))])),const SizedBox(height:18),GridView.count(shrinkWrap:true,physics:const NeverScrollableScrollPhysics(),crossAxisCount:2,crossAxisSpacing:12,mainAxisSpacing:12,childAspectRatio:.96,children:[
  FeatureTile(icon:Icons.download_rounded,title:'Downloader',desc:'TikTok, YouTube, Instagram & lainnya',onTap:()=>Navigator.push(context,MaterialPageRoute(builder:(_)=>const DownloaderMenu()))),
  FeatureTile(icon:Icons.sticky_note_2_outlined,title:'Sticker Maker',desc:'Ubah foto & gambar jadi stiker instan',onTap:()=>Navigator.push(context,MaterialPageRoute(builder:(_)=>const StickerPage()))),
  const FeatureTile(icon:Icons.add_rounded,title:'Segera Hadir',desc:'Slot modul utilitas berikutnya',muted:true),const FeatureTile(icon:Icons.add_rounded,title:'Segera Hadir',desc:'Slot modul utilitas berikutnya',muted:true),
])]); }

class CreditsPage extends StatelessWidget { const CreditsPage({super.key}); @override Widget build(BuildContext context)=>ListView(padding:const EdgeInsets.fromLTRB(18,18,18,112),children:[const BrandHeader(subtitle:'HALL OF CREDITS',badge:'3 / 3'),const SizedBox(height:25),Container(padding:const EdgeInsets.symmetric(vertical:28),decoration:glass(radius:24),child:Column(children:[Container(width:86,height:86,decoration:BoxDecoration(shape:BoxShape.circle,gradient:const LinearGradient(colors:[Color(0xFF9333EA),Color(0xFF6D28D9)]),boxShadow:[BoxShadow(color:purple.withOpacity(.35),blurRadius:28)]),alignment:Alignment.center,child:const Text('X',style:TextStyle(fontSize:48,fontWeight:FontWeight.w900))),const SizedBox(height:13),const Text('Smart X',style:TextStyle(fontSize:25,fontWeight:FontWeight.w800)),const SizedBox(height:8),const TinyBadge('DEVELOPED BY VINZZ') ])),const SizedBox(height:16),Container(padding:const EdgeInsets.all(18),decoration:glass(),child:const Column(crossAxisAlignment:CrossAxisAlignment.start,children:[Text('Tentang Smart X',style:TextStyle(fontSize:14,fontWeight:FontWeight.w800)),SizedBox(height:9),Text('Smart X adalah pusat asisten utilitas serba guna berdesain Obsidian Dark Glassmorphism yang modern dan presisi. Dirancang untuk kemudahan akses pengunduhan media lintas platform, pembuatan stiker instan, pemantauan waktu Masehi, Hijriah, jadwal sholat otomatis, serta status perangkat secara real-time.',style:TextStyle(color:Colors.white60,fontSize:11,height:1.65))])),const SizedBox(height:14),Container(padding:const EdgeInsets.all(18),decoration:glass(),child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[const Text('Spesifikasi & Credits',style:TextStyle(fontSize:14,fontWeight:FontWeight.w800)),const SizedBox(height:12),_row('Creator & Developer','Vinzz'),_row('Edisi Build','v1.6 Obsidian'),_row('Kalender & Sholat','Masehi, Hijriah & Auto 01:30'),_row('Status Sistem','Aktif & Optimal',green)]))]);
  Widget _row(String a,String b,[Color c=Colors.white70])=>Padding(padding:const EdgeInsets.symmetric(vertical:8),child:Row(children:[Expanded(child:Text(a,style:const TextStyle(color:Colors.white54,fontSize:10))),Text(b,style:TextStyle(color:c,fontSize:10,fontWeight:FontWeight.w700))])); }
