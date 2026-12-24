package com.t6recomp;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.opengl.*;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.database.Cursor;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.*;

public class MainActivity extends Activity {
    private TextView report, gameStatus;
    private EditText packageInput;
    private String device = "", game = "No game folder selected";

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int stroke, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView label(String value, float size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(color); return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private void gap(LinearLayout parent, int height) { parent.addView(new View(this), lp(1,height)); }
    private TextView button(String text, boolean primary) {
        TextView b = label(text, 14, primary ? 0xFF07120C : 0xFFE8F4EE);
        b.setGravity(Gravity.CENTER); b.setTypeface(null, 1); b.setPadding(dp(18), dp(13), dp(18), dp(13));
        b.setBackground(shape(primary ? 0xFF9BFFB6 : 0x22FFFFFF, primary ? 0xFFB7FFCA : 0x44FFFFFF, 15));
        b.setClickable(true); b.setFocusable(true); return b;
    }
    private LinearLayout glassCard() {
        LinearLayout c = column(); c.setPadding(dp(20),dp(18),dp(20),dp(18));
        c.setBackground(shape(0xCC17231F,0x44D8FFE8,22)); return c;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF07110E);
        getWindow().setNavigationBarColor(0xFF07110E);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        FrameLayout frame = new FrameLayout(this);
        frame.addView(new Backdrop());
        LinearLayout root = column(); root.setPadding(dp(30),dp(18),dp(30),dp(18));
        frame.addView(root, new FrameLayout.LayoutParams(-1,-1));

        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = label("T6",22,0xFF9BFFB6); mark.setTypeface(null,1);
        mark.setGravity(Gravity.CENTER); mark.setBackground(shape(0x332EFF82,0x669BFFB6,12));
        top.addView(mark,lp(48,42));
        LinearLayout title = column(); title.setPadding(dp(12),0,0,0);
        title.addView(label("T6RECOMP",18,0xFFF2FFF7));
        TextView sub=label("BLACK OPS II  /  ZOMBIES",10,0xFF9BB8A8); sub.setLetterSpacing(0.14f); title.addView(sub);
        top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView badge=label("ANDROID EDITION  •  PREVIEW",10,0xFF9BFFB6);
        badge.setPadding(dp(12),dp(8),dp(12),dp(8)); badge.setBackground(shape(0x222EFF82,0x445BFF9B,30));
        top.addView(badge); root.addView(top); gap(root,dp(18));

        LinearLayout body = new LinearLayout(this); body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = glassCard(); LinearLayout.LayoutParams leftP = new LinearLayout.LayoutParams(0,-1,1.12f);
        leftP.setMargins(0,0,dp(12),0); body.addView(left,leftP);
        LinearLayout right = glassCard(); body.addView(right,new LinearLayout.LayoutParams(0,-1,0.88f));

        TextView eyebrow=label("YOUR NEXT DEPLOYMENT",10,0xFF9BFFB6); eyebrow.setLetterSpacing(0.16f); left.addView(eyebrow);
        gap(left,dp(12));
        TextView headline=label("READY FOR\nTHE FIGHT?",30,0xFFF2FFF7); headline.setTypeface(null,1); headline.setLineSpacing(0,0.95f); left.addView(headline);
        gap(left,dp(8));
        TextView desc=label("Choose your local game files and check the device before launching the runtime.",13,0xFFA8BDB2);
        desc.setLineSpacing(dp(3),1f); left.addView(desc); gap(left,dp(18));

        TextView choose=button("＋   SELECT GAME FOLDER",true);
        choose.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),1));
        left.addView(choose); gap(left,dp(10));
        gameStatus=label(game,11,0xFFB8CEC2); gameStatus.setPadding(dp(12),dp(10),dp(12),dp(10));
        gameStatus.setBackground(shape(0x22101816,0x334D7561,12)); left.addView(gameStatus);
        gap(left,dp(12));
        packageInput=new EditText(this); packageInput.setSingleLine(true); packageInput.setTextSize(12);
        packageInput.setTextColor(0xFFE8F4EE); packageInput.setHintTextColor(0xFF789487);
        packageInput.setHint("External runtime package ID");
        packageInput.setText(getPreferences(0).getString("runtimePackage",""));
        packageInput.setPadding(dp(12),dp(8),dp(12),dp(8)); packageInput.setBackground(shape(0x22101816,0x334D7561,12));
        left.addView(packageInput); gap(left,dp(9));
        TextView launch=button("OPEN RUNTIME  ↗",false);
        launch.setOnClickListener(v -> openRuntime()); left.addView(launch);

        TextView statTitle=label("SYSTEM STATUS",10,0xFF9BFFB6); statTitle.setLetterSpacing(0.16f); right.addView(statTitle);
        gap(right,dp(12));
        TextView status=label("DEVICE DIAGNOSTICS",18,0xFFF2FFF7); status.setTypeface(null,1); right.addView(status);
        gap(right,dp(8));
        report=label("Checking hardware…",11,0xFFB8CEC2); report.setLineSpacing(dp(4),1f); report.setTextIsSelectable(true);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(false); scroll.addView(report);
        right.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        gap(right,dp(10));
        TextView share=button("SHARE DIAGNOSTIC REPORT",false);
        share.setOnClickListener(v -> {
            Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,report.getText().toString()+"\n"+game);
            startActivity(Intent.createChooser(i,"Share report"));
        }); right.addView(share);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        TextView footer=label("T6RECOMP  •  COMMUNITY PROJECT  •  GAME FILES NOT INCLUDED",9,0xFF668274);
        footer.setGravity(Gravity.CENTER); footer.setPadding(0,dp(12),0,0); root.addView(footer);
        setContentView(frame);

        device=probe(); report.setText(device);
        String saved=getPreferences(0).getString("tree",null);
        if(saved!=null) scan(Uri.parse(saved));
    }

    private void openRuntime() {
        String pkg=packageInput.getText().toString().trim();
        if(!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) {
            Toast.makeText(this,"Enter the exact installed runtime package ID",Toast.LENGTH_LONG).show(); return;
        }
        getPreferences(0).edit().putString("runtimePackage",pkg).apply();
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
        try { startActivity(i); }
        catch(ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this,"Runtime unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void showGame(String value) {
        game=value;
        if(gameStatus!=null) gameStatus.setText(value);
    }
    @Override protected void onActivityResult(int req,int res,Intent data) {
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK || data==null) return;
        Uri tree=data.getData();
        try { getContentResolver().takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION); }
        catch(Exception ignored) {}
        getPreferences(0).edit().putString("tree",tree.toString()).apply();
        scan(tree);
    }

    private String probe() {
        StringBuilder s=new StringBuilder();
        try {
            ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();
            getSystemService(ActivityManager.class).getMemoryInfo(m);
            s.append("MODEL      ").append(Build.MODEL)
             .append("\nANDROID    ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")")
             .append("\nABIs       ").append(String.join(", ",Build.SUPPORTED_ABIS))
             .append("\nHARDWARE   ").append(Build.HARDWARE)
             .append("\nRAM        ").append(m.totalMem>>20).append(" MB total / ").append(m.availMem>>20).append(" MB free")
             .append("\nSTORAGE    ").append(getFilesDir().getUsableSpace()>>30).append(" GB free");
        } catch(Exception e) { s.append("Device info unavailable: ").append(e.getMessage()); }
        String vk="not reported";
        for(android.content.pm.FeatureInfo f:getPackageManager().getSystemAvailableFeatures())
            if("android.hardware.vulkan.version".equals(f.name)) vk=(f.version>>22)+"."+((f.version>>12)&0x3ff);
        s.append("\nVULKAN     ").append(vk).append(gl());
        return s.toString();
    }

    private String gl() {
        EGLDisplay d=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] v=new int[2],n=new int[1];
        if(d==EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(d,v,0,v,1)) return "\nOPENGL     EGL init failed";
        EGLConfig[] c=new EGLConfig[1];
        EGL14.eglChooseConfig(d,new int[]{EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_PBUFFER_BIT,EGL14.EGL_NONE},0,c,0,1,n,0);
        if(n[0]==0) { EGL14.eglTerminate(d); return "\nOPENGL     no EGL config"; }
        EGLContext ctx=EGL14.eglCreateContext(d,c[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);
        EGLSurface sf=EGL14.eglCreatePbufferSurface(d,c[0],new int[]{EGL14.EGL_WIDTH,1,EGL14.EGL_HEIGHT,1,EGL14.EGL_NONE},0);
        String r="\nOPENGL     context failed";
        if(ctx!=EGL14.EGL_NO_CONTEXT && sf!=EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(d,sf,sf,ctx))
            r="\nGL VENDOR  "+GLES20.glGetString(GLES20.GL_VENDOR)+"\nGL RENDER  "+GLES20.glGetString(GLES20.GL_RENDERER)+"\nGL VERSION "+GLES20.glGetString(GLES20.GL_VERSION);
        EGL14.eglMakeCurrent(d,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);
        if(sf!=EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(d,sf);
        if(ctx!=EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(d,ctx);
        EGL14.eglTerminate(d); return r;
    }

    private void scan(Uri tree) {
        StringBuilder s=new StringBuilder("GAME FOLDER");
        Uri kids=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
        String[] cols={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME};
        try(Cursor c=getContentResolver().query(kids,cols,null,null,null)) {
            int exes=0;
            if(c!=null) while(c.moveToNext()) {
                String name=c.getString(1);
                if(name.toLowerCase(java.util.Locale.ROOT).endsWith(".exe")) {
                    exes++; s.append("\n").append(name).append(" — ").append(arch(DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0))));
                }
            }
            if(exes==0) s.append("\nNo .exe found in this folder's top level.");
        } catch(Exception e) { s.append("\nFolder read error: ").append(e.getMessage()); }
        showGame(s.toString());
    }

    private String arch(Uri u) {
        try(InputStream in=getContentResolver().openInputStream(u)) {
            byte[] h=new byte[4096]; new DataInputStream(in).readFully(h);
            ByteBuffer b=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
            int pe=b.getInt(0x3c);
            if(h[0]!='M'||h[1]!='Z'||pe<0||pe>4090||b.getInt(pe)!=0x4550) return "not PE";
            int machine=b.getShort(pe+4)&0xffff;
            return machine==0x14c?"x86":machine==0x8664?"x86-64":"machine "+machine;
        } catch(Exception e) { return "unreadable"; }
    }

    private class Backdrop extends View {
        private final Paint p=new Paint(3);
        Backdrop() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas c) {
            float w=getWidth(),h=getHeight();
            p.setShader(new LinearGradient(0,0,w,h,0xFF07110E,0xFF101D25,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null);
            p.setShader(new RadialGradient(w*.18f,h*.12f,Math.max(w,h)*.65f,
                new int[]{0x5534FF91,0x002EFF82},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null);
            p.setColor(0x12C9FFE1); p.setStrokeWidth(1);
            for(int x=0;x<w;x+=dp(34)) c.drawLine(x,0,x,h,p);
            for(int y=0;y<h;y+=dp(34)) c.drawLine(0,y,w,y,p);
        }
    }
}
