package com.vinzzxiters;

import android.app.*;
import android.os.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
 private static final int REQ=100;
 private LinearLayout list;
 private TextView shizukuStatus;
 private JSONArray profiles;
 private final Map<String,Boolean> states=new HashMap<>();
 private final Map<String,Switch> switches=new HashMap<>();
 private final Shizuku.OnRequestPermissionResultListener permissionListener=(code,result)->{
   if(code==REQ && result==PackageManager.PERMISSION_GRANTED) { Toast.makeText(this,"VinzzXiters berhasil di-authorize Shizuku.",Toast.LENGTH_LONG).show(); refreshShizukuStatus(); }
   else Toast.makeText(this,"Izin Shizuku belum diberikan.",Toast.LENGTH_LONG).show();
 };
 private final Shizuku.OnBinderReceivedListener binderReceivedListener=this::refreshShizukuStatus;
 private final Shizuku.OnBinderDeadListener binderDeadListener=this::refreshShizukuStatus;
 @Override public void onCreate(Bundle b){super.onCreate(b); Shizuku.addRequestPermissionResultListener(permissionListener); Shizuku.addBinderReceivedListenerSticky(binderReceivedListener); Shizuku.addBinderDeadListener(binderDeadListener); buildUi(); loadConfig(); refreshShizukuStatus();}
 @Override protected void onResume(){super.onResume();refreshShizukuStatus();}
 @Override protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(permissionListener); Shizuku.removeBinderReceivedListener(binderReceivedListener); Shizuku.removeBinderDeadListener(binderDeadListener); super.onDestroy();}
 private void buildUi(){
  ScrollView sc=new ScrollView(this); LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(22,30,22,24);page.setBackgroundColor(0xff101116);sc.addView(page);
  TextView title=new TextView(this);title.setText("VinzzXiters");title.setTextSize(28);title.setTypeface(null,Typeface.BOLD);title.setTextColor(-1);page.addView(title);
  TextView hint=new TextView(this);hint.setText("CONFIG-BASED FILE PROFILES");hint.setTextColor(0xffaeb3c2);hint.setPadding(0,5,0,20);page.addView(hint);
  LinearLayout statusCard=new LinearLayout(this); statusCard.setOrientation(1); statusCard.setPadding(14,12,14,12); statusCard.setBackgroundColor(0xff222630); page.addView(statusCard);
  shizukuStatus=new TextView(this); shizukuStatus.setTextColor(-1); shizukuStatus.setTextSize(14); statusCard.addView(shizukuStatus);
  Button connect=new Button(this); connect.setText("CONNECT / AUTHORIZE SHIZUKU"); statusCard.addView(connect); connect.setOnClickListener(v->connectShizuku());
  list=new LinearLayout(this);list.setOrientation(1);page.addView(list);
  TextView foot=new TextView(this);foot.setText("\nIsi destination di config.json dengan path folder lengkap, misalnya /sdcard/Android/data/NAMA.PAKET/xxxxx. Tidak ada package contoh yang dipasang otomatis. Backup dibuat per profil sebelum file yang bentrok diganti.");foot.setTextColor(0xffb7bac4);foot.setTextSize(12);page.addView(foot);
  setContentView(sc);
 }
 private void stageAssets() throws Exception {
  File base=new File(getExternalFilesDir(null),"lib");
  for(String d:new String[]{"1","2","3"}) copyAssetTree("lib/"+d,new File(base,d));
 }
 private void copyAssetTree(String asset,File target)throws Exception{
  String[] children=getAssets().list(asset);
  if(children==null || children.length==0){target.getParentFile().mkdirs();try(InputStream in=getAssets().open(asset);FileOutputStream out=new FileOutputStream(target)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}return;}
  target.mkdirs();
  for(String child:children) copyAssetTree(asset+"/"+child,new File(target,child));
 }
 private void refreshShizukuStatus(){
  runOnUiThread(()->{ if(shizukuStatus==null)return;
   try { if(!Shizuku.pingBinder()) shizukuStatus.setText("STATUS: SHIZUKU BELUM AKTIF");
    else if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) shizukuStatus.setText("STATUS: TERHUBUNG • AUTHORIZED");
    else shizukuStatus.setText("STATUS: SHIZUKU AKTIF • BELUM AUTHORIZED");
   } catch(Throwable e){shizukuStatus.setText("STATUS: SHIZUKU TIDAK TERSEDIA");}
  });
 }
 private void connectShizuku(){
  try {
   if(!Shizuku.pingBinder()){showError("Service Shizuku belum aktif. Jalankan service Shizuku terlebih dahulu.");refreshShizukuStatus();return;}
   if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"VinzzXiters sudah authorized Shizuku.",Toast.LENGTH_SHORT).show();refreshShizukuStatus();return;}
   if(Shizuku.isPreV11()){showError("Versi Shizuku terlalu lama. Perbarui Shizuku.");return;}
   Shizuku.requestPermission(REQ);
  }catch(Throwable e){showError("Gagal meminta izin Shizuku: "+e.getMessage());}
 }
 private void loadConfig(){
  try { stageAssets(); } catch(Exception e) { showError("Gagal menyiapkan folder sumber: "+e.getMessage()); }

  try(InputStream in=getAssets().open("config.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);
   profiles=new JSONObject(out.toString("UTF-8")).getJSONArray("profiles");
   for(int i=0;i<profiles.length();i++) addProfile(profiles.getJSONObject(i));
  }catch(Exception e){showError("Config tidak valid: "+e.getMessage());}
 }
 private void addProfile(JSONObject p)throws Exception{
  String id=p.getString("id"),name=p.getString("name"),src=p.getString("source"),dest=p.getString("destination");
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(16,14,16,14);card.setBackgroundColor(0xff222630);
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=14;list.addView(card,cp);
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);card.addView(row);
  TextView label=new TextView(this);label.setText(name+"\nFolder sumber: lib/"+src);label.setTextColor(-1);label.setTextSize(14);label.setTypeface(null,Typeface.BOLD);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
  Switch sw=new Switch(this);sw.setText("OFF");row.addView(sw);switches.put(id,sw);
  TextView path=new TextView(this);path.setText("Tujuan: "+dest);path.setTextColor(0xffb7bac4);path.setTextSize(11);path.setPadding(0,10,0,0);card.addView(path);
  sw.setOnCheckedChangeListener((v,on)->{
   sw.setText(on?"ON":"OFF");
   new Thread(()->{
    try{
     if(on) apply(id,src,dest); else restore(id,dest);
     runOnUiThread(()->Toast.makeText(this,on?"Profil diterapkan":"Backup dipulihkan",Toast.LENGTH_LONG).show());
    }catch(Exception ex){runOnUiThread(()->{sw.setOnCheckedChangeListener(null);sw.setChecked(!on);sw.setText(!on?"ON":"OFF");sw.setOnCheckedChangeListener((vv,checked)->toggle(sw,id,src,dest,checked));showError(ex.getMessage());});}
   }).start();
  });
 }
 private void toggle(Switch sw,String id,String src,String dest,boolean on){
  sw.setText(on?"ON":"OFF");
  new Thread(()->{try{if(on)apply(id,src,dest);else restore(id,dest);runOnUiThread(()->Toast.makeText(this,on?"Profil diterapkan":"Backup dipulihkan",Toast.LENGTH_LONG).show());}
   catch(Exception e){runOnUiThread(()->{sw.setOnCheckedChangeListener(null);sw.setChecked(!on);sw.setText(!on?"ON":"OFF");sw.setOnCheckedChangeListener((v,c)->toggle(sw,id,src,dest,c));showError(e.getMessage());});}}).start();
 }
 private void apply(String id,String src,String dest)throws Exception{
  validateDestination(dest);
  if(!Shizuku.pingBinder())throw new Exception("Service Shizuku belum aktif.");
  if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
   runOnUiThread(this::connectShizuku);
   throw new Exception("VinzzXiters belum authorized Shizuku. Setujui izin lalu coba lagi.");
  }
  File source=new File(getExternalFilesDir(null),"lib/"+src);
  if(!source.isDirectory())throw new Exception("Folder sumber lib/"+src+" tidak ditemukan.");
  String base=getExternalFilesDir(null).getAbsolutePath()+"/vinzz-backup/"+id;
  String script="set -eu; SRC="+q(source.getAbsolutePath())+"; DST="+q(dest)+"; BK="+q(base)+"; " +
   "mkdir -p \"$DST\" \"$BK\"; " +
   "if [ ! -f \"$BK/.snapshot_done\" ]; then mkdir -p \"$BK/snapshot\"; cp -a \"$DST/.\" \"$BK/snapshot/\"; : > \"$BK/.snapshot_done\"; fi; " +
   "find \"$SRC\" -type f -print > \"$BK/touched.list\"; " +
   "while IFS= read -r f; do rel=${f#\"$SRC\"/}; target=\"$DST/$rel\"; mkdir -p \"$(dirname \"$target\")\"; cp -p \"$f\" \"$target\"; done < \"$BK/touched.list\"; " +
   "echo VINZZ_SCAN_BACKUP_APPLY_OK";
  runShizuku(script);
 }
 private void restore(String id,String dest)throws Exception{
  validateDestination(dest);
  if(!Shizuku.pingBinder())throw new Exception("Service Shizuku belum aktif.");
  if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
   runOnUiThread(this::connectShizuku);
   throw new Exception("VinzzXiters belum authorized Shizuku.");
  }
  String base=getExternalFilesDir(null).getAbsolutePath()+"/vinzz-backup/"+id;
  String script="set -eu; DST="+q(dest)+"; BK="+q(base)+"; " +
   "[ -f \"$BK/.snapshot_done\" ] || { echo BACKUP_NOT_FOUND; exit 7; }; " +
   "[ -f \"$BK/touched.list\" ] || { echo NO_TOUCHED_FILES; exit 8; }; " +
   "while IFS= read -r rel; do [ -n \"$rel\" ] || continue; saved=\"$BK/snapshot/$rel\"; target=\"$DST/$rel\"; " +
   "if [ -f \"$saved\" ]; then mkdir -p \"$(dirname \"$target\")\"; cp -p \"$saved\" \"$target\"; else rm -f \"$target\"; fi; " +
   "done < \"$BK/touched.list\"; " +
   "while IFS= read -r rel; do d=\"$DST/$(dirname \"$rel\")\"; while [ \"$d\" != \"$DST\" ] && [ \"$d\" != \".\" ]; do rmdir \"$d\" 2>/dev/null || break; d=$(dirname \"$d\"); done; done < \"$BK/touched.list\"; " +
   "rm -rf \"$BK\"; echo VINZZ_RESTORED_CHANGED_FILES_ONLY";
  runShizuku(script);
 }
 private void validateDestination(String dest)throws Exception{
  if(dest==null || dest.trim().isEmpty())throw new Exception("Destination kosong. Isi path package lengkap di config.json.");
  dest=dest.trim();
  if(!(dest.startsWith("/sdcard/Android/data/") || dest.startsWith("/storage/emulated/0/Android/data/") ||
       dest.startsWith("/sdcard/Android/obb/") || dest.startsWith("/storage/emulated/0/Android/obb/")))
   throw new Exception("Destination harus berada di Android/data atau Android/obb.");
  if(dest.contains("..") || dest.endsWith("/") || dest.contains("\n"))
   throw new Exception("Destination config tidak valid. Jangan akhiri path dengan garis miring.");
 }
 private String q(String s){return "'"+s.replace("'","'\\''")+"'";}
 private void runShizuku(String command)throws Exception{
  if(!Shizuku.pingBinder())throw new Exception("Service Shizuku belum aktif.");
  if(Shizuku.isPreV11())throw new Exception("Shizuku versi lama tidak didukung.");
  if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
   if(Shizuku.shouldShowRequestPermissionRationale())throw new Exception("Buka Shizuku lalu izinkan VinzzXiters.");
   runOnUiThread(this::connectShizuku);throw new Exception("VinzzXiters belum authorized. Setujui permintaan izin Shizuku, lalu aktifkan profil lagi.");
  }
  if(!Shizuku.pingBinder())throw new Exception("Service Shizuku belum aktif.");
  java.lang.Process p=Shizuku.newProcess(new String[]{"sh","-c",command},null,null);
  ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=p.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))>0)out.write(b,0,n);}
  int code=p.waitFor();String result=out.toString("UTF-8");
  if(code!=0)throw new Exception("Operasi gagal ("+code+"): "+result);
 }
 private void showError(String s){new AlertDialog.Builder(this).setTitle("VinzzXiters").setMessage(s==null?"Terjadi kesalahan":s).setPositiveButton("OK",null).show();}
}
