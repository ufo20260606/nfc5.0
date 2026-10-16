package icu.xiaohelp.nfctoolbox;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import androidx.drawerlayout.widget.DrawerLayout;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.provider.Settings;
import android.text.InputType;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity implements NfcAdapter.ReaderCallback {
    private NfcAdapter adapter;
    private TextView status, latest, saved;
    private EditText urlInput, packageInput;
    private String lastRaw = "";
    private DrawerLayout drawer;
    private LinearLayout content;
    private int selectedPage = 0;
    private static final int BLUE = Color.rgb(28,100,235);
    private static final int BACK = Color.rgb(245,248,253);
    private static final int INK = Color.rgb(30,45,70);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private static final byte[] APP_TYPE = "android.com:pkg".getBytes(StandardCharsets.US_ASCII);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        adapter = NfcAdapter.getDefaultAdapter(this);
        drawer = new DrawerLayout(this);
        drawer.setBackgroundColor(BACK);
        setContentView(drawer);
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        drawer.addView(shell, new DrawerLayout.LayoutParams(-1,-1));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(12), dp(14), dp(12));
        bar.setBackgroundColor(BLUE);
        shell.addView(bar);
        TextView menuBtn = label(bar, "☰", 28, true);
        menuBtn.setTextColor(Color.WHITE);
        menuBtn.setPadding(dp(8), dp(4), dp(18), dp(4));
        menuBtn.setOnClickListener(v -> drawer.openDrawer(Gravity.LEFT));
        TextView title = label(bar, "可乐NFC工具箱", 22, true);
        title.setTextColor(Color.WHITE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16),dp(18),dp(16),dp(28));
        scroll.addView(content);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.VERTICAL);
        nav.setPadding(dp(15),dp(32),dp(15),dp(24));
        nav.setBackgroundColor(Color.WHITE);
        DrawerLayout.LayoutParams navParams = new DrawerLayout.LayoutParams(dp(270),-1, Gravity.LEFT);
        drawer.addView(nav,navParams);
        TextView brand = label(nav,"◉  可乐NFC工具箱",22,true);
        brand.setTextColor(BLUE);
        label(nav,"只保留 NFC 功能 · v1.2",13,false);
        String[] pages = {"⌂   首页","◉   NFC读取","▤   本地收藏","↗   页面唤起","▣   HCE测试","ⓘ   使用说明"};
        for(int i=0;i<pages.length;i++){
            final int page=i;
            TextView link=label(nav,pages[i],18,false);
            link.setPadding(dp(12),dp(14),dp(5),dp(14));
            link.setTextColor(INK);
            link.setOnClickListener(v->{selectedPage=page;showPage();drawer.closeDrawers();});
        }
        showPage();
    }

    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d = new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout card(String heading,String sub){
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18),dp(16),dp(18),dp(18));
        c.setBackground(shape(Color.WHITE,18));
        c.setElevation(dp(3));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,0,0,dp(16));content.addView(c,lp);
        TextView h=label(c,heading,20,true);h.setTextColor(INK);
        if(sub!=null&&!sub.isEmpty()){TextView st=label(c,sub,13,false);st.setTextColor(0xff64748b);}
        return c;
    }
    private TextView label(LinearLayout root, String value, int sp, boolean bold) {
        TextView view=new TextView(this);
        view.setText(value);view.setTextSize(sp);view.setTextIsSelectable(true);
        view.setTextColor(INK);view.setPadding(0,dp(7),0,dp(7));
        if(bold)view.setTypeface(null,android.graphics.Typeface.BOLD);
        root.addView(view);return view;
    }
    private EditText field(LinearLayout root,String hint){
        EditText edit=new EditText(this);edit.setHint(hint);edit.setSingleLine(true);
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        edit.setTextSize(15);root.addView(edit,new LinearLayout.LayoutParams(-1,dp(56)));return edit;
    }
    private void button(LinearLayout root,String text,View.OnClickListener click){
        TextView v=new TextView(this);v.setText(text);v.setTextColor(Color.WHITE);v.setTextSize(15);
        v.setGravity(Gravity.CENTER);v.setBackground(shape(BLUE,12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,dp(9),0,0);
        root.addView(v,lp);v.setOnClickListener(click);
    }
    private void showPage(){
        String previousUrl=urlInput==null?"":urlInput.getText().toString();
        String previousPkg=packageInput==null?"":packageInput.getText().toString();
        String previousRead=latest==null?"请将 NFC 标签贴近手机背部":latest.getText().toString();
        content.removeAllViews();
        TextView caption=label(content,new String[]{"功能总览","读取 NFC","我的收藏","页面唤起","HCE 测试","使用说明"}[selectedPage],25,true);
        caption.setPadding(dp(3),0,0,dp(16));
        if(selectedPage==0||selectedPage==1){
            LinearLayout box=card("◉  NFC 标签读取","开启 NFC 后贴近标签，读取 UID、技术类型与 NDEF 数据");
            status=label(box,"正在检测设备…",15,true);
            latest=label(box,previousRead,14,false);
            button(box,"打开 NFC 系统设置",v->startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)));
        }else{
            status=new TextView(this);latest=new TextView(this);latest.setText(previousRead);
        }
        if(selectedPage==0||selectedPage==3){
            LinearLayout box=card("↗  页面唤起","读取或填写 URL，使用系统允许的方式打开对应页面");
            urlInput=field(box,"标签 URL（http/https）");urlInput.setText(previousUrl);
            packageInput=field(box,"目标 Android 应用包名（可选）");packageInput.setText(previousPkg);
            button(box,"打开页面",v->launchUrl());
            button(box,"保存为收藏",v->saveRecord());
        }else{
            urlInput=new EditText(this);urlInput.setText(previousUrl);
            packageInput=new EditText(this);packageInput.setText(previousPkg);
        }
        if(selectedPage==0||selectedPage==2){
            LinearLayout box=card("▤  本地收藏","所有记录保存在当前设备");
            saved=label(box,"",16,true);
            button(box,"选择已保存记录",v->pickRecord());
            button(box,"清空全部记录",v->confirmClear());
        }else saved=new TextView(this);
        if(selectedPage==0||selectedPage==4){
            LinearLayout box=card("▣  HCE 测试","仅支持标准 ISO-DEP 测试协议，不是实体校园卡克隆");
            label(box,"测试 AID：F0123456789000",14,false);
            button(box,"检查手机 HCE 支持情况",v->dialog(getPackageManager().hasSystemFeature("android.hardware.nfc.hce")?"手机支持 Android HCE":"当前手机不支持 Android HCE"));
        }
        if(selectedPage==0||selectedPage==5){
            LinearLayout box=card("ⓘ  使用说明","可乐 NFC 工具箱");
            label(box,"1. 打开 NFC 并贴近已获授权的标签。\n2. 查看读取结果及 NDEF URL。\n3. 进入页面唤起模块打开兼容 URL。\n4. 收藏记录以后可重复选择。\n\n注意：页面唤起不是 NFC 实体卡模拟，不能保证第三方应用接受调用。",14,false);
        }
        refreshSaved();updateStatusSafe();
    }
    private void updateStatusSafe(){
        if(status==null)return;
        status.setText(adapter==null?"手机不支持 NFC":!adapter.isEnabled()?"NFC 未开启":"NFC 已开启，可以读取标签");
    }
    private void dialog(String msg){new AlertDialog.Builder(this).setMessage(msg).setPositiveButton("确定",null).show();}
    @Override protected void onResume() {
        super.onResume();
        if (adapter == null) { updateStatusSafe(); return; }
        if (!adapter.isEnabled()) { updateStatusSafe(); return; }
        updateStatusSafe();
        adapter.enableReaderMode(this, this, NfcAdapter.FLAG_READER_NFC_A |
                NfcAdapter.FLAG_READER_NFC_B | NfcAdapter.FLAG_READER_NFC_F |
                NfcAdapter.FLAG_READER_NFC_V | NfcAdapter.FLAG_READER_NFC_BARCODE, null);
    }
    @Override protected void onPause() {
        if (adapter != null) adapter.disableReaderMode(this);
        super.onPause();
    }
    @Override public void onTagDiscovered(Tag tag) {
        StringBuilder info = new StringBuilder();
        info.append("UID: ").append(hex(tag.getId())).append("\n技术类型:\n");
        for (String tech : tag.getTechList()) info.append(" • ").append(tech).append("\n");
        String foundUrl = "", foundPkg = "";
        Ndef ndef = Ndef.get(tag);
        if (ndef != null) {
            try {
                ndef.connect();
                NdefMessage msg = ndef.getNdefMessage();
                if (msg != null) for (NdefRecord r : msg.getRecords()) {
                    Uri uri = r.toUri();
                    if (uri != null && foundUrl.isEmpty()) foundUrl = uri.toString();
                    if (r.getTnf() == NdefRecord.TNF_EXTERNAL_TYPE
                            && Arrays.equals(r.getType(), APP_TYPE)
                            && foundPkg.isEmpty()) foundPkg = new String(r.getPayload(), StandardCharsets.UTF_8);
                    info.append("TNF: ").append(r.getTnf()).append("  Type: ").append(hex(r.getType()))
                        .append("\nPayload(hex): ").append(hex(r.getPayload())).append("\n");
                }
            } catch (Exception e) {
                info.append("NDEF 读取失败: ").append(e.getClass().getSimpleName()).append("\n");
            } finally { try { ndef.close(); } catch (Exception ignored) {} }
        } else info.append("非 NDEF 标签或不支持读取 NDEF\n");
        final String url = foundUrl, pkg = foundPkg, data = info.toString();
        ui.post(() -> {
            lastRaw = data;
            if(selectedPage!=0 && selectedPage!=1){selectedPage=1;showPage();}
            latest.setText("最后读取：" + DateFormat.getDateTimeInstance().format(new Date()) + "\n" + data);
            if (!url.isEmpty()) urlInput.setText(url);
            if (!pkg.isEmpty()) packageInput.setText(pkg);
            Toast.makeText(this, "已读取标签", Toast.LENGTH_SHORT).show();
        });
    }
    private static String hex(byte[] data) {
        if (data == null) return "";
        StringBuilder out = new StringBuilder();
        for (byte b : data) out.append(String.format(Locale.US, "%02X", b & 0xff));
        return out.toString();
    }
    private JSONArray records() {
        try { return new JSONArray(getPreferences(MODE_PRIVATE).getString("records", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    private void saveRecord() {
        String url = urlInput.getText().toString().trim(), pkg = packageInput.getText().toString().trim();
        if (url.isEmpty() && lastRaw.isEmpty()) { dialog("请先读取标签或输入 URL"); return; }
        EditText name = new EditText(this); name.setSingleLine(true); name.setHint("例如：实验 NFC 标签");
        new AlertDialog.Builder(this).setTitle("保存记录").setView(name)
                .setNegativeButton("取消", null).setPositiveButton("保存", (d, w) -> {
                    try {
                        JSONObject o = new JSONObject();
                        o.put("name", name.getText().toString().trim());
                        o.put("url", url); o.put("pkg", pkg);
                        o.put("raw", lastRaw); o.put("time", System.currentTimeMillis());
                        JSONArray a = records(); a.put(o);
                        getPreferences(MODE_PRIVATE).edit().putString("records", a.toString()).apply();
                        refreshSaved();
                    } catch (Exception e) { dialog("保存失败：" + e.getMessage()); }
                }).show();
    }
    private void refreshSaved() { saved.setText("已收藏 " + records().length() + " 条（仅存储于本机）"); }
    private void pickRecord() {
        JSONArray a = records();
        if (a.length() == 0) { dialog("还没有保存记录"); return; }
        String[] names = new String[a.length()];
        for (int i = 0; i < names.length; i++) {
            JSONObject o = a.optJSONObject(i);
            names[i] = (o == null ? "未命名" : o.optString("name", "未命名")) + " (" + (i + 1) + ")";
        }
        new AlertDialog.Builder(this).setTitle("选择本地 NFC 记录")
                .setItems(names, (d, which) -> {
                    JSONObject o = a.optJSONObject(which);
                    if (o != null) {
                        urlInput.setText(o.optString("url"));
                        packageInput.setText(o.optString("pkg"));
                        lastRaw = o.optString("raw");
                        latest.setText(lastRaw.isEmpty() ? "手动保存的 URL" : lastRaw);
                    }
                }).setNegativeButton("关闭", null).show();
    }
    private void confirmClear() {
        new AlertDialog.Builder(this).setMessage("删除全部收藏记录？")
                .setNegativeButton("取消", null).setPositiveButton("删除", (d, w) -> {
                    getPreferences(MODE_PRIVATE).edit().remove("records").apply(); refreshSaved();
                }).show();
    }
    private void launchUrl() {
        String urlText = urlInput.getText().toString().trim();
        String pkg = packageInput.getText().toString().trim();
        Uri uri;
        try {
            uri = Uri.parse(urlText);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"))) {
                dialog("为了安全，只允许测试 http 或 https URL。"); return;
            }
        } catch (Exception e) { dialog("URL 无效"); return; }
        if (!pkg.isEmpty() && !pkg.matches("[a-zA-Z_][\\w]*(\\.[a-zA-Z_][\\w]*)+")) {
            dialog("应用包名格式不正确"); return;
        }
        try {
            if (!pkg.isEmpty()) {
                NdefRecord record = NdefRecord.createUri(uri);
                NdefRecord app = NdefRecord.createApplicationRecord(pkg);
                Intent action = new Intent(NfcAdapter.ACTION_NDEF_DISCOVERED);
                action.setData(uri); action.setPackage(pkg);
                action.putExtra(NfcAdapter.EXTRA_NDEF_MESSAGES,
                        new Parcelable[]{new NdefMessage(new NdefRecord[]{record, app})});
                action.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(action); return; }
                catch (ActivityNotFoundException | SecurityException ignored) {}
            }
            Intent fallback = new Intent(Intent.ACTION_VIEW, uri);
            if (!pkg.isEmpty()) {
                fallback.setPackage(pkg);
                try { startActivity(fallback); return; }
                catch (ActivityNotFoundException | SecurityException ignored) { fallback.setPackage(null); }
            }
            startActivity(fallback);
        } catch (ActivityNotFoundException | SecurityException e) {
            dialog("没有可处理该 URL 的应用，或目标应用拒绝打开。");
        }
    }
}
