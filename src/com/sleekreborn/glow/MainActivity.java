package com.sleekreborn.glow;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.BlurMaskFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.webkit.WebView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    static final int[] ACCENTS = {0xFFA78BFA, 0xFF2DD4BF, 0xFFFBBF24, 0xFFFB7185, 0xFF60A5FA, 0xFFFFFFFF};
    static final String[] ACCENT_NAMES = {"Violet", "Teal", "Amber", "Rose", "Blue", "Mono"};
    static final int REQ_WALLPAPER = 41;

    SharedPreferences prefs;
    FrameLayout root;
    LinearLayout homeView, drawerView, settingsView;
    GridView homeGrid, drawerGrid;
    TextView clockView, dateView, emptyHint;
    EditText searchBox;
    List<AppItem> allApps = new ArrayList<>();
    List<AppItem> shownApps = new ArrayList<>();
    AppAdapter drawerAdapter, homeAdapter;
    Handler handler = new Handler(Looper.getMainLooper());
    Runnable ticker;

    static class AppItem {
        String label, pkg, cls;
        Drawable icon;
        AppItem(String l, String p, String c, Drawable i) { label=l; pkg=p; cls=c; icon=i; }
        String key() { return pkg + "/" + cls; }
    }

    int accent() { return ACCENTS[prefs.getInt("accent", 0) % ACCENTS.length]; }
    int cols() { return prefs.getInt("cols", 4); }
    int iconDp() { return prefs.getInt("icon_dp", 56); }
    boolean labels() { return prefs.getBoolean("labels", true); }
    boolean anims() { return prefs.getBoolean("anims", true); }
    boolean rootEnabled() { return prefs.getBoolean("root_enabled", false); }
    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp));
        return g;
    }
    GradientDrawable roundedStroke(int color, int strokeColor, int radiusDp) {
        GradientDrawable g = rounded(color, radiusDp);
        g.setStroke(dp(1), strokeColor);
        return g;
    }
    GradientDrawable gradientCard(int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF7C3AED, 0xFF4C1D95, 0xFF1E0A45});
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(2), 0xFFC4B5FD);
        return g;
    }
    GradientDrawable bannerGradient() {
        int a = accent();
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFFD946EF, 0xFF7C3AED, 0xFF2E1065});
        g.setCornerRadius(dp(28));
        g.setStroke(dp(1), a);
        return g;
    }
    GradientDrawable glowPill() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xFF6D28D9, 0xFFDB2777});
        g.setCornerRadius(dp(999));
        g.setStroke(dp(2), 0xFFF0ABFC);
        return g;
    }

    GradientDrawable glassCard(int radiusDp) {
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0x661E103F,0x33120A2E,0x551A0B3D});
        g.setCornerRadius(dp(radiusDp)); g.setStroke(Math.max(1,dp(1)),0x66C4B5FD); return g;
    }
    GradientDrawable glassPill(boolean filled){
        GradientDrawable g=filled?new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFA78BFA,0xFF8B5CF6}):new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0x553B2066,0x331A0B3D});
        g.setCornerRadius(dp(999)); g.setStroke(Math.max(1,dp(1)),0x88C4B5FD); return g;
    }
    GradientDrawable deepVioletBg(){
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF3B1470,0xFF1D0A42,0xFF070312,0xFF2A0E55});
    }
    boolean orbEnabled(){return prefs.getBoolean("orb",true);}
    class OrbView extends View{
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); float phase=0f; boolean running=true;
        OrbView(){super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE,null);
            if(anims()){ ValueAnimator a=ValueAnimator.ofFloat(0f,(float)(Math.PI*2)); a.setDuration(6000); a.setRepeatCount(ValueAnimator.INFINITE);
            a.addUpdateListener(v->{phase=(float)v.getAnimatedValue(); invalidate();}); a.start(); }}
        protected void onDraw(Canvas c){ super.onDraw(c); int w=getWidth(),h=getHeight(); float cx=w/2f,cy=h/2f,r=Math.min(w,h)*0.36f;
            paint.setMaskFilter(new BlurMaskFilter(dp(28),BlurMaskFilter.Blur.NORMAL));
            paint.setShader(new RadialGradient(cx,cy,r*1.5f,new int[]{0x88A78BFA,0x00A78BFA},null,Shader.TileMode.CLAMP));
            c.drawCircle(cx,cy,r*1.45f,paint); paint.setMaskFilter(null);
            paint.setShader(new RadialGradient(cx-r*0.35f,cy-r*0.4f,r*1.25f,new int[]{0xFFF5F0FF,0xFFC4B5FD,0xFF7C3AED,0xFF2E1065},new float[]{0f,0.35f,0.75f,1f},Shader.TileMode.CLAMP));
            c.drawCircle(cx,cy,r,paint); paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
            for(int i=0;i<3;i++){ float rr=r*(0.72f+0.13f*i); paint.setColor(i==1?0x99F0ABFC:0x66EDE9FF);
              c.save(); c.rotate((float)Math.toDegrees(phase)*(i%2==0?1:-1)+i*35,cx,cy); c.scale(1f,0.62f+0.1f*i,cx,cy);
              c.drawCircle(cx,cy,rr,paint); c.restore(); }
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xCCFFFFFF);
            c.drawCircle(cx+ (float)Math.cos(phase)*r*0.85f, cy+(float)Math.sin(phase)*r*0.45f, dp(4), paint);
        }
    }
    void animateBanner(View v) {
        if (!anims() || v == null) return;
        v.setAlpha(0f); v.setTranslationY(dp(18)); v.setScaleX(0.97f); v.setScaleY(0.97f);
        v.animate().alpha(1f).translationY(0).scaleX(1f).scaleY(1f)
            .setDuration(520).setInterpolator(new DecelerateInterpolator()).start();
        ObjectAnimator glow = ObjectAnimator.ofFloat(v, "alpha", 1f, 0.94f, 1f);
        glow.setDuration(2600); glow.setRepeatCount(2); glow.start();
    }
    TextView pill(String label) {
        TextView t = text(label, 12, 0xFFEDE9FF, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(7), dp(12), dp(7));
        t.setBackground(glassPill(false));
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("reborn", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        loadApps();
        showHome();
        ticker = new Runnable() {
            public void run() { updateClock(); handler.postDelayed(this, 20000); }
        };
        handler.post(ticker);
    }

    @Override protected void onDestroy() {
        if (ticker != null) handler.removeCallbacks(ticker);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (settingsView != null && settingsView.getParent() != null) { showHome(); return; }
        if (drawerView != null && drawerView.getParent() != null) { showHome(); return; }
        // Home: stay (launcher behavior)
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        showHome();
    }

    void loadApps() {
        allApps.clear();
        try {
            PackageManager pm = getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(q, 0);
            Set<String> seen = new HashSet<>();
            for (ResolveInfo ri : list) {
                String pkg = ri.activityInfo.packageName;
                String cls = ri.activityInfo.name;
                if (pkg.equals(getPackageName())) continue;
                if (!seen.add(pkg + "/" + cls)) continue;
                String label = String.valueOf(ri.loadLabel(pm));
                Drawable icon;
                try { icon = ri.loadIcon(pm); } catch (Exception e) { icon = getDrawable(android.R.drawable.sym_def_app_icon); }
                allApps.add(new AppItem(label, pkg, cls, icon));
            }
            Collections.sort(allApps, (a, c) -> a.label.compareToIgnoreCase(c.label));
        } catch (Exception e) {
            Toast.makeText(this, "Could not load apps: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        shownApps = new ArrayList<>(allApps);
    }

    List<AppItem> favorites() {
        Set<String> fav = prefs.getStringSet("favorites", new HashSet<>());
        List<AppItem> out = new ArrayList<>();
        for (AppItem a : allApps) if (fav.contains(a.key())) out.add(a);
        return out;
    }

    void toggleFavorite(AppItem a) {
        Set<String> fav = new HashSet<>(prefs.getStringSet("favorites", new HashSet<>()));
        if (fav.contains(a.key())) { fav.remove(a.key()); toast(a.label + " unpinned"); }
        else { fav.add(a.key()); toast(a.label + " pinned to home"); }
        prefs.edit().putStringSet("favorites", fav).apply();
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    void launch(AppItem a) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(a.pkg, a.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Exception e) { toast("Could not open " + a.label); }
    }

    void fadeIn(View v, int delayMs) {
        if (!anims() || v == null) return;
        AlphaAnimation a = new AlphaAnimation(0f, 1f);
        a.setDuration(280); a.setStartOffset(delayMs);
        v.startAnimation(a);
    }
    void riseIn(View v) {
        if (!anims() || v == null) return;
        TranslateAnimation t = new TranslateAnimation(0, 0, dp(28), 0);
        t.setDuration(260);
        AlphaAnimation a = new AlphaAnimation(0f, 1f); a.setDuration(260);
        v.startAnimation(t);
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    // ---------- HOME ----------
    void showHome() {
        root.removeAllViews();
        homeView = new LinearLayout(this);
        homeView.setOrientation(LinearLayout.VERTICAL);
        homeView.setPadding(dp(18), dp(48), dp(18), dp(16));
        homeView.setBackground(deepVioletBg());
        homeView.setOnLongClickListener(v -> { showEditor(); return true; });

        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setPadding(dp(20), dp(18), dp(20), dp(18));
        banner.setBackground(glassCard(32));
        banner.setElevation(dp(12));
        TextView eyebrow = text("✦ SLEEK REBORN  •  v0.5.0 GLOW", 11, accent(), true);
        banner.addView(eyebrow);
        dateView = text("", 14, 0xFFC4B5FD, false);
        clockView = text("", 64, Color.WHITE, true);
        updateClock();
        TextView greeting=text(greetingText()+"  👋",30,Color.WHITE,true); greeting.setPadding(0,dp(8),0,0); banner.addView(greeting);
        banner.addView(text("Make anything yours.",22,0xFFEDE9FF,false));
        banner.addView(clockView);
        banner.addView(dateView);
        if(orbEnabled()){ OrbView orb=new OrbView(); LinearLayout.LayoutParams olp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(150)); olp.topMargin=dp(6); orb.setLayoutParams(olp); orb.setOnClickListener(v->showDrawer(true)); banner.addView(orb); TextView listen=text("I'm listening…  tap orb to search",13,0xFFC4B5FD,false); listen.setGravity(Gravity.CENTER); banner.addView(listen); }
        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.topMargin = dp(14); pillLp.rightMargin = dp(8);
        TextView weather = pill("▶  Start");
        weather.setOnClickListener(v -> showDrawer(true));
        pills.addView(weather, pillLp);
        TextView appsPill = pill("▦  " + allApps.size() + " apps");
        appsPill.setOnClickListener(v -> showDrawer(false));
        pills.addView(appsPill, pillLp);
        TextView tunePill=pill("⚙  Tune"); tunePill.setOnClickListener(v->showSettings()); pills.addView(tunePill,pillLp);
        banner.addView(pills);
        homeView.addView(banner);
        animateBanner(banner);


        // v0.5.0 obvious dashboard tiles
        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        String[][] tileData = {{"◉","GLOW","v0.5.0"},{"▦",String.valueOf(allApps.size()),"apps"},{"⚙","TUNE","settings"}};
        for (int ti=0; ti<tileData.length; ti++) {
            final int tIdx=ti;
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(8),dp(14),dp(8),dp(14));
            tile.setBackground(glassCard(26)); tile.setElevation(dp(14));
            tile.setRotation(ti==0?-2f:(ti==2?2f:0f));
            tile.addView(text(tileData[ti][0],22,0xFFF0ABFC,true));
            TextView tv=text(tileData[ti][1],18,Color.WHITE,true); tv.setGravity(Gravity.CENTER); tile.addView(tv);
            TextView ts=text(tileData[ti][2],11,0xFFEDE9FF,false); ts.setGravity(Gravity.CENTER); tile.addView(ts);
            LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);
            tlp.topMargin=dp(16); if(ti<2) tlp.rightMargin=dp(10);
            tile.setLayoutParams(tlp);
            tile.setOnClickListener(v->{ if(tIdx==1) showDrawer(false); else if(tIdx==2) showSettings(); else toast("Sleek Reborn v0.5.0 Glow"); });
            tiles.addView(tile);
            animateBanner(tile);
        }
        homeView.addView(tiles);

        TextView search = text("＋   Ask / search apps…                         🎙   ➤", 15, 0xFFD8D0F5, false);
        search.setPadding(dp(16), dp(13), dp(16), dp(13));
        search.setBackground(glassPill(false));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(22); slp.bottomMargin = dp(18);
        search.setLayoutParams(slp);
        search.setOnClickListener(v -> showDrawer(true));
        homeView.addView(search);

        emptyHint = text("Long-press empty space to edit.\nSwipe up or tap search for all apps.\nLong-press an app in the drawer to pin it here.",
            14, 0xFF8B84A3, false);
        emptyHint.setGravity(Gravity.CENTER);
        emptyHint.setPadding(dp(12), dp(28), dp(12), dp(12));

        homeGrid = new GridView(this);
        homeGrid.setNumColumns(cols());
        homeGrid.setHorizontalSpacing(dp(8)); homeGrid.setVerticalSpacing(dp(14));
        homeGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        homeAdapter = new AppAdapter(favorites(), true);
        homeGrid.setAdapter(homeAdapter);
        homeGrid.setOnItemClickListener((p, v, pos, id) -> launch(favorites().get(pos)));
        homeGrid.setOnItemLongClickListener((p, v, pos, id) -> {
            AppItem a = favorites().get(pos);
            new AlertDialog.Builder(this).setTitle(a.label)
                .setItems(new String[]{"Unpin from home", "App info"}, (d, w) -> {
                    if (w == 0) { toggleFavorite(a); showHome(); }
                    else appInfo(a);
                }).show();
            return true;
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        homeView.addView(favorites().isEmpty() ? emptyHint : homeGrid, glp);

        // Dock: up to 4 pinned, else first 4 apps alphabetically is noisy -> use common intents
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(10), dp(10), dp(10), dp(10));
        dock.setBackground(glassCard(32)); dock.setElevation(dp(10));
        List<AppItem> dockApps = dockApps();
        for (AppItem a : dockApps) {
            View cell = appCell(a, false);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cell.setLayoutParams(clp);
            cell.setOnClickListener(v -> launch(a));
            dock.addView(cell);
        }
        if (dockApps.isEmpty()) dock.addView(text("No apps found", 14, 0xFF8B84A3, false));
        homeView.addView(dock);

        TextView swipeHint = text("⌃  All apps", 13, accent(), true);
        swipeHint.setGravity(Gravity.CENTER);
        swipeHint.setPadding(0, dp(12), 0, 0);
        swipeHint.setOnClickListener(v -> showDrawer(false));
        homeView.addView(swipeHint);

        // Swipe up anywhere on home background opens drawer
        homeView.setOnTouchListener(new SwipeUpListener() {
            void onSwipeUp() { showDrawer(false); }
        });

        root.addView(homeView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fadeIn(clockView, 0); fadeIn(search, 60); fadeIn(dock, 120);
    }

    abstract class SwipeUpListener implements View.OnTouchListener {
        float startY;
        abstract void onSwipeUp();
        public boolean onTouch(View v, android.view.MotionEvent e) {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) startY = e.getY();
            if (e.getAction() == android.view.MotionEvent.ACTION_UP
                    && startY - e.getY() > dp(70)) { onSwipeUp(); return true; }
            return false;
        }
    }

    List<AppItem> dockApps() {
        List<AppItem> fav = favorites();
        if (!fav.isEmpty()) return fav.subList(0, Math.min(4, fav.size()));
        String[][] wanted = {
            {"com.google.android.dialer", "com.android.dialer"},
            {"com.google.android.apps.messaging", "com.android.mms"},
            {"com.android.chrome", "org.mozilla.firefox"},
            {"com.google.android.GoogleCamera", "com.android.camera2", "com.android.camera"}
        };
        List<AppItem> out = new ArrayList<>();
        for (String[] group : wanted) {
            for (String pkg : group) {
                AppItem found = null;
                for (AppItem a : allApps) if (a.pkg.equals(pkg)) { found = a; break; }
                if (found != null) { out.add(found); break; }
            }
        }
        if (out.isEmpty() && !allApps.isEmpty())
            out.addAll(allApps.subList(0, Math.min(4, allApps.size())));
        return out;
    }

    String greetingText(){ int h=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return h<12?"Good morning, Cali":(h<18?"Hello, Cali":"Good evening, Cali"); }
    void updateClock() {
        if (clockView == null) return;
        Date now = new Date();
        clockView.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(now));
        dateView.setText(new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now));
    }

    void appInfo(AppItem a) {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + a.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) { toast("App info unavailable"); }
    }

    View appCell(AppItem a, boolean withLabelSetting) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(6), dp(10), dp(6), dp(10));
        cell.setBackground(glassCard(24));
        cell.setElevation(dp(6));
        ImageView iv = new ImageView(this);
        iv.setImageDrawable(a.icon);
        int s = dp(iconDp());
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        cell.addView(iv);
        if (!withLabelSetting || labels()) {
            TextView t = text(a.label, 12, Color.WHITE, false);
            t.setGravity(Gravity.CENTER);
            t.setMaxLines(1);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = dp(5);
            t.setLayoutParams(tlp);
            cell.addView(t);
        }
        return cell;
    }

    class AppAdapter extends BaseAdapter {
        List<AppItem> items; boolean home;
        AppAdapter(List<AppItem> items, boolean home) { this.items = items; this.home = home; }
        public int getCount() { return items.size(); }
        public Object getItem(int p) { return items.get(p); }
        public long getItemId(int p) { return p; }
        public View getView(int p, View convert, ViewGroup parent) {
            View cell = appCell(items.get(p), true);
            if (anims()) {
                AlphaAnimation a = new AlphaAnimation(0f, 1f);
                a.setDuration(220);
                a.setStartOffset(Math.min(p, 24) * 18L);
                cell.startAnimation(a);
            }
            return cell;
        }
    }

    // ---------- DRAWER ----------
    void showDrawer(boolean focusSearch) {
        root.removeAllViews();
        drawerView = new LinearLayout(this);
        drawerView.setOrientation(LinearLayout.VERTICAL);
        drawerView.setPadding(dp(18), dp(52), dp(18), dp(16));
        drawerView.setBackground(deepVioletBg());

        TextView title = text("All apps  ·  v0.5.0", 24, Color.WHITE, true);
        drawerView.addView(title);
        TextView sub = text(allApps.size() + " apps  ·  long-press to pin", 13, 0xFF9D92B8, false);
        sub.setPadding(0, dp(2), 0, dp(14));
        drawerView.addView(sub);

        searchBox = new EditText(this);
        searchBox.setHint("Ask / search apps…");
        searchBox.setHintTextColor(0xFF6E6785);
        searchBox.setTextColor(Color.WHITE);
        searchBox.setSingleLine(true);
        searchBox.setPadding(dp(16), dp(12), dp(16), dp(12));
        searchBox.setBackground(glassPill(false));
        drawerView.addView(searchBox);

        drawerGrid = new GridView(this);
        drawerGrid.setNumColumns(cols());
        drawerGrid.setHorizontalSpacing(dp(8)); drawerGrid.setVerticalSpacing(dp(14));
        drawerGrid.setPadding(0, dp(16), 0, dp(8));
        shownApps = new ArrayList<>(allApps);
        drawerAdapter = new AppAdapter(shownApps, false);
        drawerGrid.setAdapter(drawerAdapter);
        drawerGrid.setOnItemClickListener((p, v, pos, id) -> launch(shownApps.get(pos)));
        drawerGrid.setOnItemLongClickListener((p, v, pos, id) -> {
            AppItem a = shownApps.get(pos);
            boolean pinned = prefs.getStringSet("favorites", new HashSet<>()).contains(a.key());
            new AlertDialog.Builder(this).setTitle(a.label)
                .setItems(new String[]{pinned ? "Unpin from home" : "Pin to home", "App info"}, (d, w) -> {
                    if (w == 0) toggleFavorite(a); else appInfo(a);
                }).show();
            return true;
        });
        drawerView.addView(drawerGrid, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().trim().toLowerCase(Locale.ROOT);
                shownApps.clear();
                for (AppItem app : allApps)
                    if (q.isEmpty() || app.label.toLowerCase(Locale.ROOT).contains(q)) shownApps.add(app);
                drawerAdapter.notifyDataSetChanged();
            }
            public void afterTextChanged(Editable s) {}
        });

        root.addView(drawerView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        riseIn(drawerView);
        if (focusSearch) searchBox.requestFocus();
    }

    // ---------- EDITOR (long-press home) ----------
    void showEditor() {
        // Custom violet overlay sheet — no stock grey AlertDialog
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xCC120826);
        overlay.setOnClickListener(v -> root.removeView(overlay));
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(20), dp(20), dp(20), dp(20));
        sheet.setBackground(glassCard(32));
        sheet.setElevation(dp(24));
        sheet.setOnClickListener(v -> {});
        sheet.addView(text("✦ HOME SETTINGS  •  v0.5.0", 11, 0xFFF0ABFC, true));
        sheet.addView(text("Customize", 30, Color.WHITE, true));
        sheet.addView(text("Sleek Reborn Glow", 14, 0xFFEDE9FF, false));
        String[][] items = {{"◐","Wallpaper"},{"⚙","Launcher settings"},{"↻","Refresh apps"},{"⌂","Default home app"},{"✕","Close"}};
        for (int i=0;i<items.length;i++) {
            final int idx=i;
            TextView row = text(items[i][0]+"   "+items[i][1], 17, Color.WHITE, true);
            row.setPadding(dp(18), dp(16), dp(18), dp(16));
            row.setBackground(glassCard(24));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin=dp(12); row.setLayoutParams(lp);
            row.setOnClickListener(v->{ root.removeView(overlay);
                if(idx==0) pickWallpaper(); else if(idx==1) showSettings();
                else if(idx==2){loadApps();showHome();toast("Apps refreshed: "+allApps.size());}
                else if(idx==3){ try{startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));}
                    catch(Exception e){toast("Open Settings → Apps → Default apps → Home app");} }
            });
            sheet.addView(row);
        }
        FrameLayout.LayoutParams slp=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT,Gravity.BOTTOM);
        slp.leftMargin=dp(14); slp.rightMargin=dp(14); slp.bottomMargin=dp(18);
        overlay.addView(sheet, slp);
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        animateBanner(sheet);
    }

    void pickWallpaper() {
        try {
            Intent i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            i.setType("image/*");
            startActivityForResult(i, REQ_WALLPAPER);
        } catch (Exception e) {
            try { startActivity(new Intent(Intent.ACTION_SET_WALLPAPER)); }
            catch (Exception e2) { toast("No wallpaper picker found"); }
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_WALLPAPER && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            Executors.newSingleThreadExecutor().execute(() -> {
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    WallpaperManager.getInstance(this).setStream(in);
                    handler.post(() -> toast("Wallpaper set"));
                } catch (Exception e) {
                    handler.post(() -> toast("Could not set wallpaper"));
                }
            });
        }
    }

    // ---------- SETTINGS ----------
    Button actionButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.BLACK);
        b.setAllCaps(false);
        b.setBackground(rounded(accent(), 18));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        return b;
    }
    Button ghostButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(roundedStroke(0xFF141118, 0xFF2A2438, 18));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        return b;
    }

    LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(glassCard(28)); c.setElevation(dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        c.setLayoutParams(lp);
        c.addView(text(title, 15, accent(), true));
        return c;
    }

    void showSettings() {
        root.removeAllViews();
        settingsView = new LinearLayout(this);
        settingsView.setOrientation(LinearLayout.VERTICAL);
        settingsView.setBackground(deepVioletBg());
        settingsView.setPadding(dp(18), dp(52), dp(18), 0);

        // Animated banner header
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setPadding(dp(18), dp(16), dp(18), dp(16));
        banner.setBackground(glassCard(32));
        banner.setElevation(dp(12));
        banner.addView(text("✦ HOME SETTINGS  •  v0.5.0", 11, accent(), true));
        banner.addView(text("Sleek Reborn Glow", 26, Color.WHITE, true));
        banner.addView(text("v0.5.0  ·  minimal by default, powerful by choice", 13, 0xFFC4B5FD, false));
        settingsView.addView(banner);
        animateBanner(banner);

        // Sticky live preview
        LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setGravity(Gravity.CENTER_HORIZONTAL);
        preview.setPadding(dp(14), dp(12), dp(14), dp(12));
        preview.setBackground(glassCard(28)); preview.setElevation(dp(8));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(12); plp.bottomMargin = dp(12);
        preview.setLayoutParams(plp);
        settingsView.addView(preview);
        Runnable refreshPreview = () -> {
            preview.removeAllViews();
            preview.addView(text("LIVE PREVIEW", 11, accent(), true));
            GridView pg = new GridView(this);
            pg.setNumColumns(cols());
            pg.setHorizontalSpacing(dp(6)); pg.setVerticalSpacing(dp(8));
            List<AppItem> sample = allApps.subList(0, Math.min(cols() * 2, allApps.size()));
            pg.setAdapter(new AppAdapter(new ArrayList<>(sample), true));
            pg.setEnabled(false);
            int rows = sample.isEmpty() ? 1 : (int) Math.ceil(sample.size() / (double) cols());
            int h = rows * (dp(iconDp()) + dp(28) + (labels() ? dp(32) : 0)) + dp(24);
            preview.addView(pg, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, h));
            preview.addView(text(cols() + " columns · " + iconDp() + "dp icons · labels "
                + (labels() ? "on" : "off") + " · " + ACCENT_NAMES[prefs.getInt("accent",0)]
                + " · animations " + (anims() ? "on" : "off"), 12, 0xFF9D92B8, false));
        };
        refreshPreview.run();

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, 0, 0, dp(28));
        scroll.addView(body);
        settingsView.addView(scroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Layout card
        LinearLayout layout = card("Layout");
        TextView colsLabel = text("Grid columns: " + cols(), 14, Color.WHITE, false);
        layout.addView(colsLabel);
        SeekBar colsBar = new SeekBar(this);
        colsBar.setMax(3); colsBar.setProgress(cols() - 3);
        colsBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                prefs.edit().putInt("cols", p + 3).apply();
                colsLabel.setText("Grid columns: " + (p + 3));
                refreshPreview.run();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        layout.addView(colsBar);

        TextView iconLabel = text("Icon size: " + iconDp() + "dp", 14, Color.WHITE, false);
        layout.addView(iconLabel);
        SeekBar iconBar = new SeekBar(this);
        iconBar.setMax(32); iconBar.setProgress(iconDp() - 40);
        iconBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                prefs.edit().putInt("icon_dp", p + 40).apply();
                iconLabel.setText("Icon size: " + (p + 40) + "dp");
                refreshPreview.run();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        layout.addView(iconBar);

        Switch labelSwitch = new Switch(this);
        labelSwitch.setText("Show app labels");
        labelSwitch.setTextColor(Color.WHITE);
        labelSwitch.setChecked(labels());
        labelSwitch.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("labels", checked).apply();
            refreshPreview.run();
        });
        layout.addView(labelSwitch);

        Switch animSwitch = new Switch(this);
        animSwitch.setText("Animations (icon fade-in, drawer rise, banner)");
        animSwitch.setTextColor(Color.WHITE);
        animSwitch.setChecked(anims());
        animSwitch.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("anims", checked).apply();
            refreshPreview.run();
            if (checked) fadeIn(banner, 0);
        });
        layout.addView(animSwitch);
        Switch orbSwitch=new Switch(this); orbSwitch.setText("Orb glow centerpiece"); orbSwitch.setTextColor(Color.WHITE); orbSwitch.setChecked(orbEnabled());
        orbSwitch.setOnCheckedChangeListener((v,checked)->{prefs.edit().putBoolean("orb",checked).apply(); toast("Orb "+(checked?"on":"off")+" — back to home to see it");});
        layout.addView(orbSwitch);
        body.addView(layout);

        // Theme card
        LinearLayout theme = card("Accent");
        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < ACCENTS.length; i++) {
            final int idx = i;
            TextView sw = text(prefs.getInt("accent", 0) == i ? "✓" : "", 16, Color.BLACK, true);
            sw.setGravity(Gravity.CENTER);
            sw.setBackground(rounded(ACCENTS[i], 22));
            LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(dp(44), dp(44));
            swlp.rightMargin = dp(10); swlp.topMargin = dp(8);
            sw.setLayoutParams(swlp);
            sw.setContentDescription(ACCENT_NAMES[i]);
            sw.setOnClickListener(v -> {
                prefs.edit().putInt("accent", idx).apply();
                showSettings();
                toast("Accent: " + ACCENT_NAMES[idx]);
            });
            swatches.addView(sw);
        }
        theme.addView(swatches);
        theme.addView(text("Current: " + ACCENT_NAMES[prefs.getInt("accent", 0)], 13, 0xFF9D92B8, false));
        body.addView(theme);

        // Wallpaper card
        LinearLayout wall = card("Wallpaper");
        wall.addView(text("Pick any image as wallpaper. Dynamic wallpaper APIs (daily sources with attribution) are planned for beta — not faked in this test build.",
            13, 0xFFB8B0CC, false));
        Button wallBtn = actionButton("Choose wallpaper image");
        wallBtn.setOnClickListener(v -> pickWallpaper());
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = dp(10);
        wall.addView(wallBtn, wlp);
        body.addView(wall);

        // Root card
        LinearLayout rootCard = card("Root / KSUWebUI");
        Switch rootSwitch = new Switch(this);
        rootSwitch.setText("Show root tools (off by default)");
        rootSwitch.setTextColor(Color.WHITE);
        rootSwitch.setChecked(rootEnabled());
        rootCard.addView(rootSwitch);
        LinearLayout rootBody = new LinearLayout(this);
        rootBody.setOrientation(LinearLayout.VERTICAL);
        rootCard.addView(rootBody);
        Runnable buildRootBody = () -> {
            rootBody.removeAllViews();
            if (!rootEnabled()) {
                rootBody.addView(text("Hidden. Nothing root-related runs while this is off.",
                    13, 0xFF9D92B8, false));
                return;
            }
            TextView info = text("KSUWebUI host (test): module WebUIs need a compatible root manager. "
                + "This build can check root only when you tap below — never in the background, never on launch. "
                + "Full module WebUI hosting lands after on-device testing with Magisk/KernelSU setups.",
                13, 0xFFB8B0CC, false);
            info.setPadding(0, dp(8), 0, dp(10));
            rootBody.addView(info);
            TextView result = text("", 13, accent(), false);
            Button check = actionButton("Check root now (explicit tap)");
            check.setOnClickListener(v -> {
                result.setText("Requesting… approve in your root manager if prompted.");
                Executors.newSingleThreadExecutor().execute(() -> {
                    String out = runSuId();
                    handler.post(() -> result.setText(out));
                });
            });
            rootBody.addView(check);
            result.setPadding(0, dp(10), 0, 0);
            rootBody.addView(result);
            Button web = ghostButton("Open KSUWebUI host preview");
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(10);
            web.setOnClickListener(v -> showWebUiPreview());
            rootBody.addView(web, blp);
        };
        buildRootBody.run();
        rootSwitch.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean("root_enabled", checked).apply();
            buildRootBody.run();
        });
        body.addView(rootCard);

        // About / actions
        LinearLayout about = card("About this test");
        about.addView(text("Sleek Reborn Glow v0.5.0 · " + allApps.size() + " launchable apps found.\n"
            + "Beta goal: feedback from 50 testers before calling anything finished.",
            13, 0xFFB8B0CC, false));
        Button home = actionButton("Back to home");
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(10);
        home.setOnClickListener(v -> showHome());
        about.addView(home, hlp);
        Button reset = ghostButton("Reset all launcher settings");
        reset.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Reset settings?")
            .setMessage("Grid, icons, labels, accent, animations, root toggle and pins return to defaults.")
            .setPositiveButton("Reset", (d, w) -> {
                prefs.edit().clear().apply();
                showSettings();
                toast("Settings reset");
            })
            .setNegativeButton("Cancel", null).show());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(10);
        about.addView(reset, rlp);
        body.addView(about);

        root.addView(settingsView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    String runSuId() {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"su", "-c", "id"});
            boolean done = p.waitFor(15, java.util.concurrent.TimeUnit.SECONDS);
            if (!done) { p.destroyForcibly(); return "Root check timed out (no grant?)."; }
            BufferedReader r = new BufferedReader(new InputStreamReader(
                p.exitValue() == 0 ? p.getInputStream() : p.getErrorStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            String out = sb.toString().trim();
            if (p.exitValue() == 0 && out.contains("uid=0")) return "Root granted: " + out;
            return "Root not granted. " + (out.isEmpty() ? "exit " + p.exitValue() : out);
        } catch (Exception e) {
            return "Root unavailable: " + e.getMessage();
        } finally {
            if (p != null) p.destroy();
        }
    }

    void showWebUiPreview() {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(Color.BLACK);
        String html = "<html><body style='background:#000;color:#eee;font-family:sans-serif;padding:24px'>"
            + "<h2 style='color:#A78BFA'>KSUWebUI host</h2>"
            + "<p>This is the in-launcher WebView surface where compatible module WebUIs will render.</p>"
            + "<p>No module is loaded in v0.5.0, and no root command ran to open this preview.</p>"
            + "</body></html>";
        wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
        new AlertDialog.Builder(this)
            .setTitle("KSUWebUI host preview")
            .setView(wv)
            .setPositiveButton("Close", null)
            .show();
    }
}
