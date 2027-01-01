package com.frost.launcher;

import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.hardware.camera2.*;
import android.media.MediaMetadata;
import android.media.session.*;
import android.media.session.MediaController;
import android.os.*;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final List<ResolveInfo> apps = new ArrayList<>();
    private final List<ResolveInfo> shown = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout home, drawer, panel;
    private HorizontalScrollView pager;
    private LinearLayout pages;
    private TextView dots;
    private View clockCard;
    private String loaded = "";
    private int page, startX;
    private BaseAdapter drawerAdapter;
    private EditText search;
    private TextView pill, song;
    private Icons playIcon;
    private ImageButton torch;
    private View island, scrim;
    private AudioManager audio;
    private boolean expanded;
    private SeekBar level;
    private CameraManager camera;
    private String torchId;
    private boolean torchOn;
    private int maxLevel = 1;
    private MediaController player;

    private final CameraManager.TorchCallback torchWatch = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String id, boolean on) {
            if (id.equals(torchId)) { torchOn = on; refresh(); }
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() { refresh(); handler.postDelayed(this, 1000); }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        findTorch();

        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF6FC3DF, 0xFF3B4C9B, 0xFF8E5BB5, 0xFFF08A7A}));

        home = column();
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm\nEEEE, MMMM d");
        clock.setFormat24Hour("HH:mm\nEEEE, MMMM d");
        clock.setTextSize(30);
        clock.setTextColor(Color.WHITE);
        clock.setGravity(Gravity.CENTER);
        clock.setBackground(glass(30));
        clock.setPadding(0, dp(18), 0, dp(18));
        clockCard = clock;

        pager = new HorizontalScrollView(this) {
            @Override public boolean onInterceptTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) startX = getScrollX();
                return super.onInterceptTouchEvent(e);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                boolean used = super.onTouchEvent(e);
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    int moved = getScrollX() - startX;
                    if (moved > getWidth() / 8) page++;
                    else if (moved < -getWidth() / 8) page--;
                    goTo(page);
                }
                return used;
            }
            @Override public void fling(int speed) { }
            @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) {
                if (getWidth() > 0) showDots(Math.round(x / (float) getWidth()));
            }
        };
        pager.setHorizontalScrollBarEnabled(false);
        pages = row();
        pager.addView(pages);
        home.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
        dots = text(12);
        dots.setGravity(Gravity.CENTER);
        home.addView(dots);
        Button find = button("Search", v -> showDrawer(true));
        LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(dp(110), dp(40));
        small.gravity = Gravity.CENTER_HORIZONTAL;
        small.setMargins(0, dp(6), 0, dp(12));
        home.addView(find, small);

        LinearLayout dock = row();
        dock.setBackground(glass(34));
        dock.setPadding(dp(6), dp(12), dp(6), dp(12));
        addDock(dock, iconButton("phone", v -> open(new Intent(Intent.ACTION_DIAL))));
        addDock(dock, iconButton("message", v -> open(Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING))));
        addDock(dock, iconButton("web", v -> open(Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER))));
        addDock(dock, iconButton("camera", v -> open(
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))));
        home.addView(dock);
        root.addView(home);

        drawer = column();
        search = new EditText(this);
        search.setHint("Search apps");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0xCCFFFFFF);
        search.setBackground(glass(26));
        search.setPadding(dp(18), dp(14), dp(18), dp(14));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { filter(); }
            public void afterTextChanged(Editable e) { }
        });
        drawer.addView(search);
        GridView all = grid();
        drawerAdapter = adapter(shown);
        all.setAdapter(drawerAdapter);
        drawer.addView(all, new LinearLayout.LayoutParams(-1, 0, 1));
        drawer.setVisibility(View.GONE);
        root.addView(drawer);

        buildIsland(root);
        setContentView(root);
    }

    private void buildIsland(FrameLayout root) {
        // Tap the top of the screen to open the island. Tap outside to close it.
        View zone = new View(this);
        zone.setContentDescription("Open island");
        zone.setOnClickListener(v -> setExpanded(true));
        root.addView(zone, new FrameLayout.LayoutParams(dp(200), dp(56), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        scrim = new View(this);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> setExpanded(false));
        root.addView(scrim);

        LinearLayout island = new LinearLayout(this);
        this.island = island;
        island.setClickable(true);
        island.setVisibility(View.GONE);
        island.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable black = new GradientDrawable();
        black.setColor(Color.BLACK);
        black.setCornerRadius(dp(28));
        island.setBackground(black);
        island.setPadding(dp(16), dp(6), dp(16), dp(6));

        pill = text(14);
        pill.setSingleLine(true);
        pill.setEllipsize(TextUtils.TruncateAt.END);
        pill.setMinHeight(dp(36));
        pill.setGravity(Gravity.CENTER);
        pill.setMinWidth(dp(150));
        pill.setMaxWidth(dp(220));
        island.addView(pill);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setVisibility(View.GONE);
        song = text(15);
        song.setGravity(Gravity.CENTER);
        song.setOnClickListener(v -> {
            if (!hasMusicAccess())
                open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        });
        panel.addView(song);

        LinearLayout controls = row();
        addWeighted(controls, iconButton("prev", v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)));
        ImageButton play = iconButton("play", v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        playIcon = (Icons) play.getDrawable();
        addWeighted(controls, play);
        addWeighted(controls, iconButton("next", v -> media(KeyEvent.KEYCODE_MEDIA_NEXT)));
        panel.addView(controls);

        torch = iconButton("torch", v -> setTorch(!torchOn));
        panel.addView(torch, new LinearLayout.LayoutParams(-1, dp(52)));

        level = new SeekBar(this);
        level.setMax(Math.max(0, maxLevel - 1));
        level.setProgress(level.getMax());
        level.setVisibility(maxLevel > 1 ? View.VISIBLE : View.GONE);
        level.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) setTorch(true);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        panel.addView(level);
        island.addView(panel);

        pill.setOnClickListener(v -> setExpanded(!expanded));

        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        at.setMargins(dp(24), dp(8), dp(24), 0);
        root.addView(island, at);
    }

    private void setExpanded(boolean open) {
        expanded = open;
        panel.setVisibility(open ? View.VISIBLE : View.GONE);
        scrim.setVisibility(open ? View.VISIBLE : View.GONE);
        island.getLayoutParams().width = open ? -1 : -2;
        island.requestLayout();
        refresh();
        if (open) {
            island.setScaleX(0.7f);
            island.setScaleY(0.7f);
            island.setPivotY(0);
            island.animate().scaleX(1).scaleY(1).setDuration(220);
        }
    }

    // Media keys work with most music apps without any permission.
    private void media(int key) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        handler.postDelayed(this::refresh, 300);
    }

    private void findTorch() {
        camera = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            for (String id : camera.getCameraIdList()) {
                CameraCharacteristics c = camera.getCameraCharacteristics(id);
                if (Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    torchId = id;
                    if (Build.VERSION.SDK_INT >= 33) {
                        Integer max = c.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                        if (max != null) maxLevel = max;
                    }
                    break;
                }
            }
        } catch (CameraAccessException e) {
            torchId = null;
        }
    }

    private void setTorch(boolean on) {
        if (torchId == null) return;
        try {
            if (on && maxLevel > 1 && Build.VERSION.SDK_INT >= 33)
                camera.turnOnTorchWithStrengthLevel(torchId, level.getProgress() + 1);
            else
                camera.setTorchMode(torchId, on);
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Flashlight is busy", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean hasMusicAccess() {
        String list = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return list != null && list.contains(getPackageName() + "/");
    }

    private boolean isPlaying() {
        PlaybackState s = player == null ? null : player.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private void refresh() {
        if (pill == null) return;
        player = null;
        if (hasMusicAccess()) {
            try {
                MediaSessionManager m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
                List<MediaController> list = m.getActiveSessions(new ComponentName(this, MusicListener.class));
                if (!list.isEmpty()) player = list.get(0);
            } catch (SecurityException e) {
                player = null;
            }
        }
        MediaMetadata data = player == null ? null : player.getMetadata();
        String title = data == null ? null : data.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = data == null ? null : data.getString(MediaMetadata.METADATA_KEY_ARTIST);
        boolean playing = audio.isMusicActive() || isPlaying();
        String now = title == null ? (playing ? "Music playing" : "Nothing playing")
                : artist == null ? title : title + "\n" + artist;
        song.setText(hasMusicAccess() ? now : now + "\nTap here to show song names");
        playIcon.set(playing ? "pause" : "play");
        torch.setBackground(torchOn ? amber() : glass(22));
        torch.setContentDescription(torchOn ? "Turn flashlight off" : "Turn flashlight on");
        level.setVisibility(torchOn && maxLevel > 1 ? View.VISIBLE : View.GONE);
        pill.setText(playing ? "\u266A " + (title == null ? "Music" : title)
                : torchOn ? "Flashlight on" : "\u25CF \u25CF \u25CF");
        island.setVisibility(expanded || playing || torchOn ? View.VISIBLE : View.GONE);
    }

    private GradientDrawable amber() {
        GradientDrawable g = glass(22);
        g.setColors(new int[]{0xFFB98300, 0xFF8A6100});
        return g;
    }

    private ImageButton iconButton(String name, View.OnClickListener click) {
        ImageButton b = new ImageButton(this);
        b.setImageDrawable(new Icons(name));
        b.setContentDescription(name);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        b.setPadding(dp(8), dp(12), dp(8), dp(12));
        b.setMinimumHeight(dp(52));
        b.setBackground(glass(22));
        b.setOnClickListener(click);
        return b;
    }

    // Common apps get a Frost icon; themed (Android 13+) icons turn white; others stay as they are.
    private void setIcon(ImageView view, ResolveInfo a) {
        String n = label(a).toLowerCase();
        String glyph = n.equals("phone") ? "phone" : n.equals("messages") || n.equals("messaging") ? "message"
                : n.equals("chrome") || n.equals("browser") ? "web" : n.equals("camera") ? "camera"
                : n.equals("gallery") || n.equals("photos") || n.equals("ai gallery") ? "photos"
                : n.equals("music") ? "music" : n.equals("clock") ? "clock" : n.equals("maps") ? "map"
                : n.equals("calendar") ? "calendar" : n.equals("gmail") || n.equals("email") ? "mail"
                : n.equals("notes") ? "notes" : n.equals("settings") ? "settings" : null;
        int pad = dp(10);
        Drawable icon = a.loadIcon(getPackageManager());
        if (glyph != null) {
            icon = new Icons(glyph);
            pad = dp(16);
        } else if (Build.VERSION.SDK_INT >= 33 && icon instanceof AdaptiveIconDrawable
                && ((AdaptiveIconDrawable) icon).getMonochrome() != null) {
            Drawable mono = ((AdaptiveIconDrawable) icon).getMonochrome().mutate();
            mono.setTint(Color.WHITE);
            icon = new InsetDrawable(mono, -0.25f);
            pad = dp(12);
        }
        view.setImageDrawable(icon);
        view.setPadding(pad, pad, pad, pad);
        view.setClipToOutline(true);
    }

    private void loadApps() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps.clear();
        apps.addAll(getPackageManager().queryIntentActivities(i, 0));
        apps.removeIf(a -> a.activityInfo.packageName.equals(getPackageName()));
        apps.sort(Comparator.comparing(a -> label(a).toLowerCase()));
        filter();
        StringBuilder names = new StringBuilder();
        for (ResolveInfo a : apps) names.append(a.activityInfo.name).append(label(a));
        if (!names.toString().equals(loaded)) {
            loaded = names.toString();
            pager.post(this::buildPages);
        }
    }

    private void buildPages() {
        int width = pager.getWidth(), height = pager.getHeight();
        if (width == 0) return;
        pages.removeAllViews();
        ViewGroup parent = (ViewGroup) clockCard.getParent();
        if (parent != null) parent.removeView(clockCard);
        BaseAdapter cells = adapter(apps);
        int rows = Math.max(1, height / dp(96));
        int next = 0;
        do {
            LinearLayout sheet = new LinearLayout(this);
            sheet.setOrientation(LinearLayout.VERTICAL);
            int count = rows;
            if (next == 0) {
                sheet.addView(clockCard, new LinearLayout.LayoutParams(-1, dp(140)));
                count = Math.max(1, (height - dp(140)) / dp(96));
            }
            for (int r = 0; r < count; r++) {
                LinearLayout line = row();
                for (int c = 0; c < 4; c++) {
                    View cell = next < apps.size() ? cells.getView(next++, null, line) : new View(this);
                    line.addView(cell, new LinearLayout.LayoutParams(0, dp(96), 1));
                }
                sheet.addView(line);
            }
            pages.addView(sheet, new LinearLayout.LayoutParams(width, -1));
        } while (next < apps.size());
        pager.post(() -> goTo(page));
    }

    private void goTo(int target) {
        page = Math.max(0, Math.min(target, pages.getChildCount() - 1));
        pager.smoothScrollTo(page * pager.getWidth(), 0);
        showDots(page);
    }

    private void showDots(int current) {
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < pages.getChildCount(); i++) d.append(i == current ? "\u25CF  " : "\u25CB  ");
        dots.setText(d.toString().trim());
    }

    private void addDock(LinearLayout dock, ImageButton b) {
        b.setPadding(dp(16), dp(16), dp(16), dp(16));
        b.setBackground(glass(20));
        LinearLayout slot = row();
        slot.setGravity(Gravity.CENTER);
        slot.addView(b, new LinearLayout.LayoutParams(dp(64), dp(64)));
        addWeighted(dock, slot);
    }

    private void filter() {
        String q = search.getText().toString().toLowerCase();
        shown.clear();
        for (ResolveInfo a : apps)
            if (label(a).toLowerCase().contains(q)) shown.add(a);
        drawerAdapter.notifyDataSetChanged();
    }

    private String label(ResolveInfo a) {
        return a.loadLabel(getPackageManager()).toString();
    }

    private BaseAdapter adapter(List<ResolveInfo> list) {
        return new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int p) { return list.get(p); }
            public long getItemId(int p) { return p; }
            public View getView(int p, View old, ViewGroup parent) {
                ResolveInfo a = list.get(p);
                LinearLayout cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                ImageView icon = new ImageView(MainActivity.this);
                setIcon(icon, a);
                icon.setBackground(glass(20));
                cell.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));
                TextView name = text(12);
                name.setText(label(a));
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                name.setGravity(Gravity.CENTER);
                cell.addView(name);
                cell.setOnClickListener(v -> open(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(a.activityInfo.packageName, a.activityInfo.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
                return cell;
            }
        };
    }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "Can't open that", Toast.LENGTH_SHORT).show(); }
    }

    private void showDrawer(boolean on) {
        drawer.setVisibility(on ? View.VISIBLE : View.GONE);
        home.setVisibility(on ? View.GONE : View.VISIBLE);
        if (!on) search.setText("");
    }

    private GradientDrawable glass(int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x55FFFFFF, 0x22FFFFFF});
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), 0x66FFFFFF);
        return g;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(64), dp(16), dp(16));
        return l;
    }

    private LinearLayout row() { return new LinearLayout(this); }

    private void addWeighted(LinearLayout parent, View child) {
        parent.addView(child, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private GridView grid() {
        GridView g = new GridView(this);
        g.setNumColumns(4);
        g.setVerticalSpacing(dp(18));
        g.setPadding(0, dp(24), 0, dp(8));
        g.setClipToPadding(false);
        return g;
    }

    private TextView text(int size) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    private Button button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(Color.WHITE);
        b.setBackground(glass(22));
        b.setOnClickListener(click);
        return b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
        camera.registerTorchCallback(torchWatch, handler);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        camera.unregisterTorchCallback(torchWatch);
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        showDrawer(false);
        setExpanded(false);
        goTo(0);
    }

    @Override
    public void onBackPressed() {
        showDrawer(false);
        setExpanded(false);
    }
}
