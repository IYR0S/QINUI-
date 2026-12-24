package com.qins.uistudio;

import android.app.Notification;
import android.app.PendingIntent;
import android.media.AudioManager;
import android.net.Uri;
import android.view.KeyEvent;
import android.graphics.Bitmap;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Context;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.provider.MediaStore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Read-only notification bridge for the QINS Quick Settings notification page.
 * Requires the user to grant Notification Access explicitly in Android Settings.
 */
public final class NotificationBridgeService extends NotificationListenerService {
    public static final String ACTION_CHANGED = "com.qins.uistudio.NOTIFICATIONS_CHANGED";
    public static final String ACTION_SETTINGS_CHANGED = "com.qins.uistudio.MUSIC_WIDGET_SETTINGS_CHANGED";
    private static final Object LOCK = new Object();
    private static final ArrayList<NotificationItem> CACHE = new ArrayList<NotificationItem>();

    /** Cached track info captured from standard Android 4.4 music broadcasts (works even without Notification Access). */
    public static final class BroadcastTrack {
        public final String title;
        public final String artist;
        public final String album;
        public final String packageName;
        public final boolean playing;
        public final long updatedAt;

        BroadcastTrack(String title, String artist, String album, String packageName, boolean playing, long updatedAt) {
            this.title = title == null ? "" : title;
            this.artist = artist == null ? "" : artist;
            this.album = album == null ? "" : album;
            this.packageName = packageName == null ? "" : packageName;
            this.playing = playing;
            this.updatedAt = updatedAt;
        }
    }

    private static BroadcastTrack lastBroadcastTrack = null;

    public static IntentFilter buildMediaBroadcastFilter() {
        IntentFilter f = new IntentFilter();
        f.addAction("com.android.music.metachanged");
        f.addAction("com.android.music.playstatechanged");
        f.addAction("com.android.music.playbackcomplete");
        f.addAction("com.android.music.queuechanged");
        f.addAction("com.miui.player.metachanged");
        f.addAction("com.miui.player.playstatechanged");
        f.addAction("com.miui.player.playbackcomplete");
        f.addAction("com.spotify.music.metadatachanged");
        f.addAction("com.spotify.music.playbackstatechanged");
        f.addAction("com.htc.music.metachanged");
        f.addAction("com.htc.music.playstatechanged");
        f.addAction("com.sec.android.app.music.metachanged");
        f.addAction("com.sec.android.app.music.playstatechanged");
        f.addAction("com.amazon.mp3.metachanged");
        f.addAction("com.amazon.mp3.playstatechanged");
        f.addAction("com.maxmpz.audioplayer.TRACK_CHANGED");
        f.addAction("com.maxmpz.audioplayer.STATUS_CHANGED");
        f.addAction("fm.last.android.metachanged");
        f.addAction("com.jrtstudio.AnotherMusicPlayer.metachanged");
        f.addAction("com.jrtstudio.AnotherMusicPlayer.playstatechanged");
        return f;
    }

    public static void updateFromMediaBroadcast(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;
        Bundle extras = intent.getExtras();
        synchronized (LOCK) {
            String prevTitle = lastBroadcastTrack != null ? lastBroadcastTrack.title : "";
            String prevArtist = lastBroadcastTrack != null ? lastBroadcastTrack.artist : "";
            String prevAlbum = lastBroadcastTrack != null ? lastBroadcastTrack.album : "";
            String prevPkg = lastBroadcastTrack != null ? lastBroadcastTrack.packageName : "";
            boolean prevPlaying = lastBroadcastTrack != null && lastBroadcastTrack.playing;

            String title = firstNonEmpty(extras, "track", "title", "track_name", "song");
            String artist = firstNonEmpty(extras, "artist", "artist_name", "author");
            String album = firstNonEmpty(extras, "album", "album_name");
            String pkg = intent.getPackage();
            if (pkg == null || pkg.length() == 0) {
                if (action.startsWith("com.spotify")) pkg = "com.spotify.music";
                else if (action.startsWith("com.miui.player")) pkg = "com.miui.player";
                else if (action.startsWith("com.android.music")) pkg = "com.android.music";
                else pkg = prevPkg;
            }
            boolean playing = prevPlaying;
            if (action.endsWith("playbackcomplete")) {
                playing = false;
            } else if (extras != null) {
                if (extras.containsKey("playing")) playing = extras.getBoolean("playing", playing);
                else if (extras.containsKey("isplaying")) playing = extras.getBoolean("isplaying", playing);
                else if (extras.containsKey("paused")) playing = !extras.getBoolean("paused", !playing);
                else if (action.contains("metachanged") || action.contains("metadatachanged") || action.contains("TRACK_CHANGED")) {
                    playing = true;
                }
            }
            if (title.length() == 0) title = prevTitle;
            if (artist.length() == 0) artist = prevArtist;
            if (album.length() == 0) album = prevAlbum;
            if (title.length() > 0 || artist.length() > 0 || playing) {
                lastBroadcastTrack = new BroadcastTrack(title, artist, album, pkg, playing, System.currentTimeMillis());
            }
        }
    }

    private static String firstNonEmpty(Bundle extras, String... keys) {
        if (extras == null) return "";
        for (String k : keys) {
            try {
                Object v = extras.get(k);
                if (v != null) {
                    String s = v.toString().trim();
                    if (s.length() > 0) return s;
                }
            } catch (RuntimeException ignored) { }
        }
        return "";
    }

    public static BroadcastTrack getBroadcastTrack() {
        synchronized (LOCK) {
            return lastBroadcastTrack;
        }
    }

    public static boolean isBroadcastPlaying() {
        synchronized (LOCK) {
            return lastBroadcastTrack != null && lastBroadcastTrack.playing;
        }
    }

    public static final class NotificationItem {
        public final String key;
        public final String packageName;
        public final String title;
        public final String text;
        public final long postedAt;
        public final boolean missedCall, media;
        public final Bitmap artwork;
        public final String[] actionTitles;
        public final PendingIntent[] actions;
        NotificationItem(String key, String packageName, String title, String text, long postedAt,
                         boolean missedCall, boolean media, Bitmap artwork, String[] actionTitles, PendingIntent[] actions) {
            this.key = key; this.packageName = packageName; this.title = title; this.text = text;
            this.postedAt = postedAt; this.missedCall = missedCall; this.media = media;
            this.artwork = artwork; this.actionTitles = actionTitles; this.actions = actions;
        }
    }

    private final BroadcastReceiver settingsReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (ACTION_SETTINGS_CHANGED.equals(intent.getAction())) refreshActiveNotifications();
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        try { registerReceiver(settingsReceiver, new IntentFilter(ACTION_SETTINGS_CHANGED)); }
        catch (RuntimeException ignored) { }
    }

    @Override public void onDestroy() {
        try { unregisterReceiver(settingsReceiver); } catch (RuntimeException ignored) { }
        super.onDestroy();
    }

    public static List<NotificationItem> snapshot() {
        synchronized (LOCK) {
            return new ArrayList<NotificationItem>(CACHE);
        }
    }

    public static boolean isAccessEnabled(Context context) {
        try {
            String enabled = Settings.Secure.getString(context.getContentResolver(),
                    "enabled_notification_listeners");
            if (enabled == null) return false;
            return enabled.contains(context.getPackageName() + "/") &&
                    enabled.contains("NotificationBridgeService");
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    @Override public IBinder onBind(Intent intent) {
        IBinder binder = super.onBind(intent);
        // API 19 does not expose onListenerConnected(); wait briefly after bind
        // before requesting the initial active-notification snapshot.
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() { refreshActiveNotifications(); }
        }, 800L);
        return binder;
    }

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        refreshActiveNotifications();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        NotificationItem item = toItem(sbn);
        synchronized (LOCK) {
            addOrReplace(item);
            sortCache();
        }
        notifyChanged();
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn == null) return;
        synchronized (LOCK) {
            removeByKey(makeKey(sbn));
        }
        notifyChanged();
    }

    private void refreshActiveNotifications() {
        try {
            StatusBarNotification[] active = getActiveNotifications();
            synchronized (LOCK) {
                CACHE.clear();
                if (active != null) {
                    for (StatusBarNotification sbn : active) {
                        if (sbn != null) addOrReplace(toItem(sbn));
                    }
                }
                sortCache();
            }
        } catch (RuntimeException ignored) { }
        notifyChanged();
    }

    /**
     * Prefer an actual media filename when the player includes a file path or URI
     * in its notification extras. Android 4.4 does not expose a universal
     * currently-playing file-path API, so callers may not provide one.
     */
    private static String fileNameFromExtras(Bundle extras) {
        if (extras == null) return null;
        String[] keys = new String[] {
                "filename", "file_name", "fileName", "file_path", "filePath",
                "path", "file_uri", "fileUri", "media_uri", "mediaUri",
                "android.media.metadata.MEDIA_URI", "android.media.metadata.DATA",
                Notification.EXTRA_TITLE, Notification.EXTRA_TEXT
        };
        for (String key : keys) {
            try {
                Object value = extras.get(key);
                if (value == null) continue;
                String raw = value instanceof Uri ? value.toString() : value.toString();
                if (raw == null) continue;
                raw = raw.trim();
                if (raw.length() == 0) continue;

                boolean explicitName = "filename".equals(key) || "file_name".equals(key) ||
                        "fileName".equals(key);
                String candidate = raw;
                if (raw.startsWith("file:") || raw.startsWith("content:")) {
                    String segment = Uri.parse(raw).getLastPathSegment();
                    if (segment != null) candidate = segment;
                } else {
                    int slash = candidate.lastIndexOf('/');
                    if (slash >= 0) candidate = candidate.substring(slash + 1);
                }
                int query = candidate.indexOf('?');
                if (query >= 0) candidate = candidate.substring(0, query);
                candidate = Uri.decode(candidate).trim();
                if (candidate.length() == 0) continue;

                boolean audioFile = candidate.matches("(?i).+\\.(mp3|flac|wav|m4a|aac|ogg|opus|wma|aiff|alac|mp4)$");
                if (explicitName || audioFile) return candidate;
            } catch (RuntimeException ignored) { }
        }
        return null;
    }

    /**
     * On Android 4.4, many local music players publish title/artist metadata
     * but omit the playing file URI. Resolve that exact track in MediaStore and
     * use DISPLAY_NAME, which is the real filename including its extension.
     */
    private static String fileNameFromMediaStore(Context context, Bundle extras) {
        if (context == null || extras == null) return null;
        CharSequence titleValue = extras.getCharSequence("android.media.metadata.TITLE");
        if (titleValue == null) titleValue = extras.getCharSequence("android.media.metadata.DISPLAY_TITLE");
        if (titleValue == null) titleValue = extras.getCharSequence(Notification.EXTRA_TITLE);
        if (titleValue == null || titleValue.toString().trim().length() == 0) return null;
        CharSequence artistValue = extras.getCharSequence("android.media.metadata.ARTIST");
        if (artistValue == null) artistValue = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
        String trackTitle = titleValue.toString().trim();
        String artist = artistValue == null ? "" : artistValue.toString().trim();
        Cursor cursor = null;
        try {
            String[] projection = new String[] {MediaStore.Audio.Media.DISPLAY_NAME};
            String selection = MediaStore.Audio.Media.TITLE + "=?";
            String[] args;
            if (artist.length() > 0) {
                selection += " AND " + MediaStore.Audio.Media.ARTIST + "=?";
                args = new String[] {trackTitle, artist};
            } else {
                args = new String[] {trackTitle};
            }
            cursor = context.getContentResolver().query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection, selection, args, MediaStore.Audio.Media._ID + " DESC");
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && name.trim().length() > 0) return name.trim();
            }
        } catch (RuntimeException ignored) {
        } finally {
            if (cursor != null) try { cursor.close(); } catch (RuntimeException ignored) { }
        }
        return null;
    }

    private NotificationItem toItem(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        Bundle extras = notification == null ? null : notification.extras;
        CharSequence title = extras == null ? null : extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras == null ? null : extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (text == null && extras != null) text = extras.getCharSequence(Notification.EXTRA_TEXT);
        String packageName = sbn.getPackageName() == null ? "" : sbn.getPackageName();
        String titleValue = title == null ? "" : title.toString().trim();
        String textValue = text == null ? "" : text.toString().trim();
        if (extras != null) {
            CharSequence artist = extras.getCharSequence("android.media.metadata.ARTIST");
            if (artist == null) artist = extras.getCharSequence("android.media.metadata.ALBUM_ARTIST");
            if (artist != null && artist.toString().trim().length() > 0) {
                textValue = artist.toString().trim();
            }
        }
        if (titleValue.length() == 0 && extras != null) {
            CharSequence alternate = extras.getCharSequence("android.title.big");
            if (alternate == null) alternate = extras.getCharSequence("android.media.metadata.TITLE");
            if (alternate == null) alternate = extras.getCharSequence("android.media.metadata.DISPLAY_TITLE");
            if (alternate == null) alternate = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
            if (alternate != null) titleValue = alternate.toString().trim();
        }
        if (titleValue.length() == 0 && notification != null && notification.tickerText != null)
            titleValue = notification.tickerText.toString().trim();
        if (titleValue.length() == 0 && textValue.length() > 0) titleValue = textValue;
        if (titleValue.length() == 0) titleValue = packageName;
        String searchable = (titleValue + " " + textValue).toLowerCase(java.util.Locale.US);
        String pkg = packageName.toLowerCase(java.util.Locale.US);
        boolean missed = searchable.contains("missed call") || searchable.contains("שיחה שלא נענתה") || searchable.contains("שיחות שלא נענו");
        // Read notification transport actions reflectively: QINS targets API 19,
        // where newer Notification.Action types are not guaranteed to exist.
        Object[] raw = null;
        try { raw = (Object[]) Notification.class.getField("actions").get(notification); }
        catch (Exception ignored) { }
        int count = raw == null ? 0 : Math.min(3, raw.length);
        String[] actionTitles = new String[count];
        PendingIntent[] actions = new PendingIntent[count];
        boolean transportAction = false;
        for (int i = 0; i < count; i++) {
            Object action = raw[i];
            try {
                Object titleObject = action == null ? null : action.getClass().getField("title").get(action);
                actionTitles[i] = titleObject == null ? "" : titleObject.toString();
                Object intentObject = action == null ? null : action.getClass().getField("actionIntent").get(action);
                actions[i] = intentObject instanceof PendingIntent ? (PendingIntent) intentObject : null;
            } catch (Exception ignored) {
                actionTitles[i] = "";
                actions[i] = null;
            }
            String actionLabel = actionTitles[i].toLowerCase(java.util.Locale.US);
            if (actionLabel.contains("play") || actionLabel.contains("pause") ||
                    actionLabel.contains("next") || actionLabel.contains("previous") ||
                    actionLabel.contains("skip") || actionLabel.contains("הפעל") ||
                    actionLabel.contains("השהה") || actionLabel.contains("הבא") ||
                    actionLabel.contains("הקודם")) transportAction = true;
        }
        boolean mediaPackage = pkg.contains("music") || pkg.contains("spotify") ||
                pkg.contains("media") || pkg.contains("youtube") || pkg.contains("vlc") ||
                pkg.contains("audio") || pkg.contains("podcast") || pkg.contains("deezer") ||
                pkg.contains("soundcloud") || pkg.contains("poweramp") || pkg.contains("foobar") ||
                pkg.contains("player") || pkg.contains("mp3") || pkg.contains("radio") ||
                pkg.contains("fmradio") || pkg.contains("musicolet") || pkg.contains("aimp") ||
                pkg.contains("blackplayer") || pkg.contains("pulsar") || pkg.contains("retro") ||
                pkg.contains("audible") || pkg.contains("sound");
        String selectedPlayer = getSharedPreferences("qins_music_widget", MODE_PRIVATE)
                .getString("player_package", "");
        boolean selectedPlayerNotification = selectedPlayer.length() > 0 && selectedPlayer.equals(packageName);
        boolean mediaSession = extras != null && extras.containsKey("android.mediaSession");
        Bitmap artwork = notification == null ? null : notification.largeIcon;
        if (artwork == null && extras != null) {
            try { artwork = (Bitmap) extras.getParcelable("android.picture"); } catch (RuntimeException ignored) { }
            if (artwork == null) try { artwork = (Bitmap) extras.getParcelable("android.largeIcon"); } catch (RuntimeException ignored) { }
        }
        boolean ongoing = notification != null &&
                (notification.flags & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR)) != 0;
        boolean media = !missed && (transportAction || mediaSession ||
                ((mediaPackage || selectedPlayerNotification) && (count > 0 || ongoing)));
        if (media) {
            // If the media player exposes a path/URI, show its basename rather than
            // attempting to infer or identify the song from its audio content.
            String fileName = fileNameFromExtras(extras);
            if (fileName == null) fileName = fileNameFromMediaStore(this, extras);
            if (fileName != null) {
                titleValue = fileName;
            } else if (extras != null) {
                CharSequence trackTitle = extras.getCharSequence("android.media.metadata.TITLE");
                if (trackTitle == null) trackTitle = extras.getCharSequence("android.media.metadata.DISPLAY_TITLE");
                if (trackTitle != null && trackTitle.toString().trim().length() > 0)
                    titleValue = trackTitle.toString().trim();
                else if ((titleValue.equals(packageName) || titleValue.length() == 0) && textValue.length() > 0)
                    titleValue = textValue;
            }
            if (titleValue.equals(packageName) || titleValue.length() == 0) {
                titleValue = applicationLabel(packageName);
            }
        }
        return new NotificationItem(makeKey(sbn), packageName, titleValue, textValue, sbn.getPostTime(), missed, media, artwork, actionTitles, actions);
    }

    public static void sendAction(NotificationItem item, int index) {
        if (item == null || item.actions == null || index < 0 || index >= item.actions.length) return;
        PendingIntent action = item.actions[index];
        if (action != null) try { action.send(); } catch (PendingIntent.CanceledException ignored) { }
    }

    /** API 19 reliable media control: timestamped dispatchMediaKeyEvent + ACTION_MEDIA_BUTTON fallback. */
    public static void sendMediaKey(Context context, int keyCode) {
        sendMediaKey(context, keyCode, null);
    }

    public static void sendMediaKey(Context context, int keyCode, String preferredPackage) {
        if (context == null) return;
        long now = android.os.SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0);
        KeyEvent up = new KeyEvent(now, now + 10, KeyEvent.ACTION_UP, keyCode, 0);
        boolean dispatched = false;
        try {
            AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (audio != null) {
                audio.dispatchMediaKeyEvent(down);
                audio.dispatchMediaKeyEvent(up);
                dispatched = true;
            }
        } catch (RuntimeException ignored) { }
        // On Android 4.4 KitKat, stock/legacy players often require ACTION_MEDIA_BUTTON broadcast when paused.
        try {
            String targetPkg = preferredPackage;
            if (targetPkg == null || targetPkg.length() == 0) {
                targetPkg = context.getSharedPreferences("qins_music_widget", MODE_PRIVATE)
                        .getString("player_package", "");
            }
            if (targetPkg == null || targetPkg.length() == 0) {
                BroadcastTrack bt = getBroadcastTrack();
                if (bt != null && bt.packageName.length() > 0) targetPkg = bt.packageName;
            }
            if (!dispatched || (targetPkg != null && targetPkg.length() > 0)) {
                Intent downIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
                downIntent.putExtra(Intent.EXTRA_KEY_EVENT, down);
                if (targetPkg != null && targetPkg.length() > 0) downIntent.setPackage(targetPkg);
                context.sendOrderedBroadcast(downIntent, null);

                Intent upIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
                upIntent.putExtra(Intent.EXTRA_KEY_EVENT, up);
                if (targetPkg != null && targetPkg.length() > 0) upIntent.setPackage(targetPkg);
                context.sendOrderedBroadcast(upIntent, null);
            }
        } catch (RuntimeException ignored) { }
    }

    private static String makeKey(StatusBarNotification sbn) {
        return sbn.getPackageName() + ":" + sbn.getId() + ":" +
                String.valueOf(sbn.getTag()) + ":" + sbn.getPostTime();
    }

    private String applicationLabel(String packageName) {
        try {
            android.content.pm.ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            CharSequence label = getPackageManager().getApplicationLabel(info);
            if (label != null && label.length() > 0) return label.toString();
        } catch (Exception ignored) { }
        return packageName;
    }

    private void addOrReplace(NotificationItem item) {
        removeByKey(item.key);
        if (item.media) {
            // Media players can post a second persistent transport notification
            // with another ID. Keep one current card per player package.
            for (int i = CACHE.size() - 1; i >= 0; i--) {
                NotificationItem existing = CACHE.get(i);
                if (existing.media && item.packageName.equals(existing.packageName)) CACHE.remove(i);
            }
        }
        CACHE.add(item);
    }

    private void removeByKey(String key) {
        for (int i = CACHE.size() - 1; i >= 0; i--) {
            if (CACHE.get(i).key.equals(key)) CACHE.remove(i);
        }
    }

    private void sortCache() {
        Collections.sort(CACHE, new Comparator<NotificationItem>() {
            @Override public int compare(NotificationItem left, NotificationItem right) {
                return left.postedAt == right.postedAt ? 0 :
                        (left.postedAt > right.postedAt ? -1 : 1);
            }
        });
    }

    private void notifyChanged() {
        Intent changed = new Intent(ACTION_CHANGED);
        changed.setPackage(getPackageName());
        sendBroadcast(changed);
    }
}
