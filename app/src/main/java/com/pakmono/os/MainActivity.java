package com.pakmono.os;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.pakmono.os.core.GuestSession;
import com.pakmono.os.core.RuntimeBackend;
import com.pakmono.os.core.UnavailableBackend;
import com.pakmono.os.overlay.FloatingService;
import com.pakmono.os.store.ImageStore;
import com.pakmono.os.store.ImageDownloader;
import com.pakmono.os.core.HostCapabilities;
import com.pakmono.os.core.OsSourceRegistry;
import com.pakmono.os.core.SourcePolicy;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Compact host management UI. Real guest execution is deliberately unavailable. */
public final class MainActivity extends Activity {
    private static final int PICK_IMAGE = 70;
    private static final int PICK_HOST=71, EXPORT_HOST=72;
    private String exportId="";
    private static final String EXPORT_KEY="export_id";
    private static final int BG=0xff0c1325, CARD=0xff18223b, CYAN=0xff60d7ed, MUTED=0xffb6c5dc;
    private final GuestSession session = new GuestSession();
    private final RuntimeBackend backend = new UnavailableBackend();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout page;
    private EditText expectedHash;
    private EditText sourceUrl;
    private String imageHash="";
    private String imagePath="";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if(state!=null) exportId=state.getString(EXPORT_KEY,"");
        imageHash=getPreferences(MODE_PRIVATE).getString("image_sha","");
        imagePath=getPreferences(MODE_PRIVATE).getString("image_path","");
        String choice=getPreferences(MODE_PRIVATE).getString("mode","STANDARD");
        if ("ROOTED_LAB".equals(choice)) session.selectMode(GuestSession.GuestMode.ROOTED_LAB);
        draw("Home");
    }
    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int fill) {
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(18));return d;
    }
    private TextView text(String value,int size,int color) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);
        t.setTextColor(color);t.setPadding(0,dp(8),0,dp(8));return t;
    }
    private void heading(String value) { page.addView(text(value,19,Color.WHITE)); }
    private LinearLayout card() {
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16),dp(14),dp(16),dp(14));
        c.setBackground(shape(CARD));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,0,0,dp(12));page.addView(c,lp);return c;
    }
    private void info(LinearLayout c,String title,String content) {
        c.addView(text(title,14,CYAN));c.addView(text(content,14,MUTED));
    }
    private void button(LinearLayout c,String title,Runnable action) {
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextSize(14);
        b.setTextColor(Color.WHITE);b.setBackground(shape(0xff254a88));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));
        p.setMargins(0,dp(5),0,dp(5));c.addView(b,p);b.setOnClickListener(v->action.run());
    }
    private void draw(String tab) {
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setPadding(dp(16),dp(38),dp(16),dp(8));setContentView(root);
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);
        top.addView(text("◆",26,CYAN));TextView title=text("  PAKMONO OS",22,Color.WHITE);
        title.setTypeface(null,android.graphics.Typeface.BOLD);top.addView(title);root.addView(top);
        TextView subtitle=text("Independent VM research host  •  v0.3",13,MUTED);root.addView(subtitle);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0,dp(10),0,dp(10));scroll.addView(page);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        switch(tab) {
            case "Images": renderImages();break;
            case "Files": renderFiles();break;
            case "Settings": renderSettings();break;
            default: renderHome();break;
        }
        LinearLayout nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);
        for (String item:new String[]{"Home","Images","Files","Settings"}) {
            TextView n=text(item,15,item.equals(tab)?CYAN:MUTED);
            n.setGravity(Gravity.CENTER);nav.addView(n,new LinearLayout.LayoutParams(0,dp(54),1));
            n.setOnClickListener(v->draw(item));
        }
        root.addView(nav);
    }
    private void renderHome() {
        LinearLayout status=card();
        info(status,"Runtime","Guest: NOT RUNNING  •  Backend: "+backend.name());
        info(status,"Host","Android "+Build.VERSION.RELEASE+"  |  "+String.join(", ",Build.SUPPORTED_ABIS));
        ActivityManager am=getSystemService(ActivityManager.class);
        ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();am.getMemoryInfo(mem);
        info(status,"Free resources",String.format(Locale.ROOT,"%d MiB RAM  •  %d MiB storage",
            mem.availMem/1048576,new StatFs(getFilesDir().getPath()).getAvailableBytes()/1048576));
        com.pakmono.os.core.ResourcePolicy.Budget budget =
            com.pakmono.os.core.HostTelemetry.sample(this,com.pakmono.os.core.ResourcePolicy.Profile.BALANCED,true);
        info(status,"Adaptive boot budget",budget.cpu+" vCPU / "+budget.ramMiB+" MiB / "+budget.fps+" FPS"
            +" | "+(budget.bootAllowed?"Resource gate passed":"Resource gate blocked")+" (not allocated)");
        heading("Guest profile");
        LinearLayout guest=card();
        info(guest,"Selected mode",session.mode()==GuestSession.GuestMode.STANDARD?"Unrooted standard guest":"Rooted lab guest (requires compatible debug image)");
        button(guest,"Select Unrooted",()->pickMode(GuestSession.GuestMode.STANDARD));
        button(guest,"Select Rooted Lab",()->pickMode(GuestSession.GuestMode.ROOTED_LAB));
        button(guest,"Check guest readiness",()->{
            try { session.prepare(verifiedImagePresent(),backend.available() && com.pakmono.os.core.HostTelemetry.sample(this,com.pakmono.os.core.ResourcePolicy.Profile.BALANCED,true).bootAllowed);
                message("READY"); }
            catch (IllegalStateException e) { message("Not ready: "+e.getMessage()); }
        });
        heading("Quick access");
        LinearLayout quick=card();
        button(quick,"Import verified ROM",()->draw("Images"));
        button(quick,"Enable floating control",this::enableOverlay);
        info(quick,"Safety","Guest root is separate from host root. No root access is requested from your device.");
    }
    private void renderImages() {
        heading("Guest image manager");
        LinearLayout c=card();
        info(c,"Stored verified asset",verifiedImagePresent() ? imageHash.substring(0,16)+"…  •  checksum verified on import" : "None imported");
        info(c,"Accepted imports","Local .img / ROM packages are stored without flashing or execution. A trusted SHA-256 is mandatory.");
        expectedHash=new EditText(this);
        expectedHash.setSingleLine(true);expectedHash.setTextSize(13);
        expectedHash.setTextColor(Color.WHITE);expectedHash.setHintTextColor(MUTED);
        expectedHash.setHint("Official SHA-256 checksum (64 hex characters)");
        expectedHash.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        c.addView(expectedHash);
        sourceUrl=new EditText(this);
        sourceUrl.setSingleLine(true); sourceUrl.setTextSize(13);
        sourceUrl.setTextColor(Color.WHITE); sourceUrl.setHintTextColor(MUTED);
        sourceUrl.setHint("Direct official HTTPS download URL (optional)");
        sourceUrl.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        c.addView(sourceUrl);
        button(c,"Choose ROM file",()->{
            if (!expectedHash.getText().toString().trim().matches("(?i)[a-f0-9]{64}")) {
                message("Enter the trusted SHA-256 before importing");return;
            }
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent,PICK_IMAGE);
        });
        button(c,"Download verified image (Wi-Fi only)",()->{
            String checksum=expectedHash.getText().toString().trim();
            String link=sourceUrl.getText().toString().trim();
            if (!checksum.matches("(?i)[a-f0-9]{64}")) {
                message("Paste the trusted SHA-256 from the official release");return;
            }
            try {SourcePolicy.requireOfficialHttps(link);}
            catch (IllegalArgumentException e) {message(e.getMessage());return;}
            message("Downloading from official host; data may be charged by network provider");
            executor.execute(()->{
                try {
                    ImageStore.Imported result=ImageDownloader.downloadVerified(getApplicationContext(),link,checksum);
                    imageHash=result.sha256;imagePath=result.path.getAbsolutePath();
                    getPreferences(MODE_PRIVATE).edit().putString("image_sha",imageHash)
                        .putString("image_path",imagePath).apply();
                    runOnUiThread(()->{if (!isFinishing()){draw("Images");message("SHA-256 verified: "+result.bytes+" bytes");}});
                } catch (Exception ex) {
                    runOnUiThread(()->{if (!isFinishing())message("Download rejected: "+ex.getMessage());});
                }
            });
        });
        button(c,"Open official Android GSI reference",()->open(OsSourceRegistry.AOSP_GSI.url));
        button(c,"Open official LineageOS downloads",()->open(OsSourceRegistry.LINEAGE.url));
        info(c,"Compatibility","A standalone GSI system.img is not a complete, bootable VM. Kernel, init, storage and virtual devices require an independently tested backend.");
    }
    private void renderFiles() {
        heading("Host file bridge");
        LinearLayout c=card();
        info(c,"Private staging","Import files from your phone. Guest transfer is disabled until a VM backend exists.");
        button(c,"Import host file",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_HOST);
        });
        try {
            for(File file:com.pakmono.os.store.HostBridge.list(this)){
                info(c,file.getName(),file.length()+" bytes");
                button(c,"Export staged file",()->{
                    exportId=file.getName();
                    Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/octet-stream");
                    i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,exportId);
                    startActivityForResult(i,EXPORT_HOST);
                });
            }
        } catch(java.io.IOException e){info(c,"Error",e.getMessage());}
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putString(EXPORT_KEY,exportId);super.onSaveInstanceState(state);
    }
    private void renderSettings() {
        heading("Floating controller");
        LinearLayout overlay=card();
        info(overlay,"Floating mode","Draggable bubble works with Android 'Display over other apps' permission; it opens the app, not a guest display.");
        button(overlay,"Start floating bubble",this::enableOverlay);
        button(overlay,"Stop floating bubble",()->{
            stopService(new Intent(this,FloatingService.class));message("Floating control stopped");
        });
        heading("Engineering diagnostics");
        LinearLayout diag=card();
        info(diag,"VM backend",backend.name()+" (boot unavailable)");
        button(diag,"Check native runtime process",this::probeRuntimeProcess);
        info(diag,"Pending","Guest kernel, QEMU engine, Android boot, root isolation, guest display and file transport");
        info(diag,"Host capability hints",new HostCapabilities(this).summary());
        info(diag,"AVF advertised by host",getPackageManager().hasSystemFeature("android.software.virtualization_framework")?"Yes; APIs still restricted":"Not reported");
        info(diag,"Permissions","No host root, filesystem flashing or secret ROM endpoint use.");
        button(diag,"Check runtime gate",()->{
            try {session.prepare(verifiedImagePresent(),backend.available() && com.pakmono.os.core.HostTelemetry.sample(this,com.pakmono.os.core.ResourcePolicy.Profile.BALANCED,true).bootAllowed);message("Guest ready");}
            catch (IllegalStateException e) {message(e.getMessage());}
        });
    }
    private boolean verifiedImagePresent() {
        return imageHash.matches("[a-f0-9]{64}") && new File(imagePath).isFile()
            && new File(imagePath).getName().equals(imageHash+".asset");
    }
    private void pickMode(GuestSession.GuestMode mode) {
        session.selectMode(mode);
        getPreferences(MODE_PRIVATE).edit().putString("mode",mode.name()).apply();draw("Home");
    }
    private void open(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
    }
    private void enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent permission=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));
            startActivity(permission);
            message("Grant overlay permission, then tap Start again");return;
        }
        if (Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},2);
            message("Grant notification permission, then tap Start again");return;
        }
        try { startForegroundService(new Intent(this,FloatingService.class));message("Floating control requested"); }
        catch (RuntimeException e) { message("Floating control unavailable: "+e.getClass().getSimpleName()); }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if ((requestCode==PICK_HOST||requestCode==EXPORT_HOST)&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri uri=data.getData();String id=exportId;
            executor.execute(()->{
                try {
                    if(requestCode==PICK_HOST)com.pakmono.os.store.HostBridge.stage(getApplicationContext(),uri);
                    else com.pakmono.os.store.HostBridge.export(getApplicationContext(),id,uri);
                    runOnUiThread(()->{if(!isFinishing()){draw("Files");message("Host file operation completed");}});
                }catch(Exception e){runOnUiThread(()->{if(!isFinishing())message("File operation failed: "+e.getMessage());});}
            });return;
        }
        if (requestCode!=PICK_IMAGE || resultCode!=RESULT_OK || data==null || data.getData()==null) return;
        String checksum=expectedHash==null?"":expectedHash.getText().toString().trim();
        Uri source=data.getData();
        message("Importing and verifying SHA-256…");
        executor.execute(()->{
            try {
                ImageStore.Imported result=ImageStore.importFromDocument(getApplicationContext(),source,checksum);
                imageHash=result.sha256;imagePath=result.path.getAbsolutePath();
                getPreferences(MODE_PRIVATE).edit().putString("image_sha",imageHash).putString("image_path",imagePath).apply();
                runOnUiThread(()->{if (!isFinishing()) {draw("Images");message("Verified "+result.bytes+" bytes");}});
            } catch (Exception ex) {
                runOnUiThread(()->{if (!isFinishing()) message("Import rejected: "+ex.getMessage());});
            }
        });
    }
    private android.content.ServiceConnection runtimeConnection;
    private final android.os.Handler runtimeHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable runtimeTimeout = () -> finishRuntimeProbe("Runtime diagnostics timed out");
    private void finishRuntimeProbe(String result) {
        runtimeHandler.removeCallbacks(runtimeTimeout);
        if (runtimeConnection != null) {
            unbindService(runtimeConnection);
            runtimeConnection = null;
        }
        if (!isFinishing() && !isDestroyed()) message(result);
    }
    private void probeRuntimeProcess() {
        if (runtimeConnection != null) return;
        android.os.Messenger reply = new android.os.Messenger(new android.os.Handler(android.os.Looper.getMainLooper(), msg -> {
            if (runtimeConnection == null || msg.what != com.pakmono.os.runtime.NativeRuntimeService.STATUS) return true;
            Bundle data = msg.getData();
            finishRuntimeProbe("Runtime PID: " + data.getInt("pid") + "; UI PID: " + android.os.Process.myPid()
                + "\n" + data.getString("diagnostics", "No diagnostics"));
            return true;
        }));
        runtimeConnection = new android.content.ServiceConnection() {
            @Override public void onServiceConnected(android.content.ComponentName name, android.os.IBinder binder) {
                if (runtimeConnection != this) return;
                android.os.Message request = android.os.Message.obtain(null, com.pakmono.os.runtime.NativeRuntimeService.STATUS);
                request.replyTo = reply;
                try { new android.os.Messenger(binder).send(request); }
                catch (android.os.RemoteException e) { finishRuntimeProbe("Runtime IPC failed"); }
            }
            @Override public void onServiceDisconnected(android.content.ComponentName name) {
                if (runtimeConnection == this) finishRuntimeProbe("Runtime process disconnected");
            }
        };
        try {
            if (!bindService(new Intent(this, com.pakmono.os.runtime.NativeRuntimeService.class), runtimeConnection, BIND_AUTO_CREATE)) {
                runtimeConnection = null; message("Runtime service unavailable"); return;
            }
            runtimeHandler.postDelayed(runtimeTimeout, 5000);
        } catch (SecurityException e) { runtimeConnection = null; message("Runtime binding denied"); }
    }
    private void message(String value) {Toast.makeText(this,value,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy() {runtimeHandler.removeCallbacks(runtimeTimeout);if(runtimeConnection!=null){unbindService(runtimeConnection);runtimeConnection=null;}executor.shutdownNow();super.onDestroy();}
}
