package vn.chausonhai.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private GeolocationPermissions.Callback geoCb;
    private String geoOrigin;
    private Uri camUri;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new Saver(), "AndroidSaver");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    cb.invoke(origin, true, false);
                } else {
                    geoCb = cb; geoOrigin = origin;
                    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
                }
            }
            @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                String[] acc = p.getAcceptTypes();
                boolean img = acc != null && acc.length > 0 && acc[0] != null && acc[0].startsWith("image");
                if (img && p.isCaptureEnabled() && android.os.Build.VERSION.SDK_INT >= 29) {
                    try {
                        android.content.ContentValues v = new android.content.ContentValues();
                        v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "goc_" + System.currentTimeMillis() + ".jpg");
                        v.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                        v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CHAUSONHAI/Goc");
                        camUri = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                        Intent c = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                        c.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, camUri);
                        startActivityForResult(c, 3);
                        return true;
                    } catch (Exception e) { camUri = null; }
                }
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(img ? "image/*" : "*/*");
                startActivityForResult(Intent.createChooser(i, "Chọn file KML/KMZ"), 2);
                return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == 1 && geoCb != null) {
            boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
            geoCb.invoke(geoOrigin, ok, false);
            geoCb = null;
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code == 2 && fileCb != null) {
            Uri[] r = (result == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
            fileCb.onReceiveValue(r);
            fileCb = null;
        }
        if (code == 3 && fileCb != null) {
            fileCb.onReceiveValue(result == RESULT_OK && camUri != null ? new Uri[]{camUri} : null);
            fileCb = null;
        }
    }

    public class Saver {
        @JavascriptInterface
        public String saveImage(String name, String b64) {
            try {
                byte[] data = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name);
                    v.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CHAUSONHAI");
                    Uri u = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                    java.io.OutputStream o = getContentResolver().openOutputStream(u);
                    o.write(data); o.close();
                    return "Đã lưu ảnh vào Thư viện: Pictures/CHAUSONHAI/" + name;
                }
                java.io.File d = new java.io.File(getExternalFilesDir(null), "Anh");
                d.mkdirs();
                java.io.File f = new java.io.File(d, name);
                java.io.FileOutputStream o = new java.io.FileOutputStream(f);
                o.write(data); o.close();
                return "Đã lưu ảnh: " + f.getAbsolutePath();
            } catch (Exception e) { return "Lỗi lưu ảnh: " + e.getMessage(); }
        }

        @JavascriptInterface
        public String save(String name, String content) {
            try {
                byte[] data = content.getBytes("UTF-8");
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name);
                    v.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
                    v.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/CHAUSONHAI");
                    Uri u = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    java.io.OutputStream o = getContentResolver().openOutputStream(u);
                    o.write(data); o.close();
                    return "Đã lưu: Download/CHAUSONHAI/" + name;
                } else {
                    java.io.File d = new java.io.File(getExternalFilesDir(null), "CHAUSONHAI");
                    d.mkdirs();
                    java.io.File f = new java.io.File(d, name);
                    java.io.FileOutputStream o = new java.io.FileOutputStream(f);
                    o.write(data); o.close();
                    return "Đã lưu: " + f.getAbsolutePath();
                }
            } catch (Exception e) {
                return "Lỗi lưu file: " + e.getMessage();
            }
        }
    }

    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
