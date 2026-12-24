package com.t6recomp;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.opengl.*;
import android.os.*;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.database.Cursor;
import android.widget.*;
import java.io.*;
import java.nio.*;

public class MainActivity extends Activity {
    private TextView out;
    private String device = "", game = "Game folder: not checked";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 16, 32, 16);
        root.setBackgroundColor(0xFF0B0B0B);
        Button pick = new Button(this), share = new Button(this), runtime = new Button(this), download = new Button(this);
        EditText runtimePackage = new EditText(this);
        runtimePackage.setSingleLine(true);
        runtimePackage.setHint("Installed Winlator package (exact ID)");
        runtimePackage.setText(getPreferences(0).getString("runtimePackage", ""));
        runtime.setText("Open installed Winlator (external)");
        download.setText("Get official Winlator installer");
        download.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/brunodev85/winlator/releases"));
            try { startActivity(i); } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "No browser available", Toast.LENGTH_LONG).show();
            }
        });
        runtime.setOnClickListener(v -> {
            String pkg = runtimePackage.getText().toString().trim();
            if (!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) {
                Toast.makeText(this, "Enter the exact installed package ID", Toast.LENGTH_LONG).show(); return;
            }
            getPreferences(0).edit().putString("runtimePackage", pkg).apply();
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
            try { startActivity(i); }
            catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, "Runtime unavailable: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        pick.setText("Select game folder");
        share.setText("Share report");
        pick.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 1));
        share.setOnClickListener(v -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                .setType("text/plain").putExtra(Intent.EXTRA_TEXT, out.getText().toString()), "Share")));
        out = new TextView(this);
        out.setTextColor(0xFF39FF14);
        out.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(out);
        root.addView(pick); root.addView(share); root.addView(runtimePackage); root.addView(download); root.addView(runtime); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        device = probe();
        String saved = getPreferences(0).getString("tree", null);
        if (saved != null) scan(Uri.parse(saved)); else show();
    }

    private void show() { out.setText(device + "\n" + game); }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null) return;
        Uri tree = data.getData();
        getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        getPreferences(0).edit().putString("tree", tree.toString()).apply();
        scan(tree);
    }

    private String probe() {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(m);
        StringBuilder s = new StringBuilder("Model: " + Build.MODEL + "\nAndroid API: " + Build.VERSION.SDK_INT
                + "\nABIs: " + String.join(", ", Build.SUPPORTED_ABIS)
                + "\nHardware: " + Build.HARDWARE
                + "\nRAM total/free MB: " + (m.totalMem >> 20) + "/" + (m.availMem >> 20)
                + "\nFree app storage GB: " + (getFilesDir().getUsableSpace() >> 30));
        String vk = "not reported";
        for (android.content.pm.FeatureInfo f : getPackageManager().getSystemAvailableFeatures())
            if ("android.hardware.vulkan.version".equals(f.name))
                vk = (f.version >> 22) + "." + ((f.version >> 12) & 0x3ff);
        s.append("\nVulkan (system feature): ").append(vk);
        return s.append(gl()).toString();
    }

    private String gl() {
        EGLDisplay d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] v = new int[2], n = new int[1];
        if (!EGL14.eglInitialize(d, v, 0, v, 1)) return "\nEGL: init failed";
        EGLConfig[] c = new EGLConfig[1];
        EGL14.eglChooseConfig(d, new int[]{EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE}, 0, c, 0, 1, n, 0);
        if (n[0] == 0) return "\nEGL: no config";
        EGLContext ctx = EGL14.eglCreateContext(d, c[0], EGL14.EGL_NO_CONTEXT,
                new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
        EGLSurface sf = EGL14.eglCreatePbufferSurface(d, c[0],
                new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
        String r = "\nGL: context failed";
        if (EGL14.eglMakeCurrent(d, sf, sf, ctx))
            r = "\nGL_VENDOR: " + GLES20.glGetString(GLES20.GL_VENDOR)
              + "\nGL_RENDERER: " + GLES20.glGetString(GLES20.GL_RENDERER)
              + "\nGL_VERSION: " + GLES20.glGetString(GLES20.GL_VERSION)
              + "\nGL_EXTENSIONS: " + GLES20.glGetString(GLES20.GL_EXTENSIONS)
              + "\nEGL_EXTENSIONS: " + EGL14.eglQueryString(d, EGL14.EGL_EXTENSIONS);
        EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
        EGL14.eglDestroySurface(d, sf);
        EGL14.eglDestroyContext(d, ctx);
        EGL14.eglTerminate(d);
        return r;
    }

    // Top level of the chosen folder only.
    private void scan(Uri tree) {
        StringBuilder s = new StringBuilder("Game folder (top level):");
        Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        String[] cols = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME};
        try (Cursor c = getContentResolver().query(kids, cols, null, null, null)) {
            int exes = 0;
            while (c.moveToNext()) {
                String name = c.getString(1);
                s.append("\n  ").append(name);
                if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".exe")) {
                    exes++;
                    s.append(" -> ").append(arch(DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))));
                }
            }
            if (exes == 0) s.append("\nBLOCKER: no .exe found here.");
        } catch (Exception e) {
            s.append("\nCannot read folder (moved or permission revoked): ").append(e);
        }
        game = s.toString();
        show();
    }

    private String arch(Uri u) {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            byte[] h = new byte[4096];
            new DataInputStream(in).readFully(h);
            ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
            int pe = b.getInt(0x3c);
            if (h[0] != 'M' || h[1] != 'Z' || pe < 0 || pe > 4090 || b.getInt(pe) != 0x4550) return "not a PE file";
            int machine = b.getShort(pe + 4) & 0xffff;
            return machine == 0x14c ? "32-bit x86" : machine == 0x8664 ? "x86-64" : "machine " + machine;
        } catch (IOException e) {
            return "unreadable: " + e.getMessage();
        }
    }
}
