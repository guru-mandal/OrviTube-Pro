package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.widget.Toast;

import androidx.media3.common.Format;
import androidx.media3.exoplayer.ExoPlayer;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Local-only extras. Playback data is aggregated, not a list of watched videos. */
public final class JanuaryExtras {
    private static String lastId;
    private static long lastTick;
    private static boolean lastPlaying, lastSong;
    private static final String[] MOODS = {"Chill", "Workout", "Travel", "Sleep"};
    private JanuaryExtras() {}
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("orvi_january_extras", Context.MODE_PRIVATE); }
    private static SharedPreferences stats(Context c) { return c.getSharedPreferences("orvi_january_stats", Context.MODE_PRIVATE); }

    public static synchronized void record(Context c, String id, boolean playing, boolean song) {
        long now = SystemClock.elapsedRealtime();
        if (!GeneralData.instance(c).isHistorySaved()) id = null;
        if (id != null && id.equals(lastId) && lastPlaying && now >= lastTick) {
            long elapsed = Math.min(20000, now - lastTick);
            if (elapsed > 0) {
                String key = (lastSong ? "listen_" : "watch_") + UsageStats.day(0);
                SharedPreferences s = stats(c);
                s.edit().putLong(key, s.getLong(key, 0) + elapsed).apply();
                if (!s.contains("last_prune_" + UsageStats.day(0))) {
                    SharedPreferences.Editor e = s.edit();
                    String oldest = UsageStats.day(60);
                    for (String k : s.getAll().keySet()) {
                        int i = k.lastIndexOf('_');
                        if (i >= 0 && k.substring(i + 1).compareTo(oldest) < 0) e.remove(k);
                        if (k.startsWith("last_prune_")) e.remove(k);
                    }
                    e.putBoolean("last_prune_" + UsageStats.day(0), true).apply();
                }
            }
        }
        lastId = id; lastTick = now; lastPlaying = id != null && playing; lastSong = song;
    }
    public static synchronized void clearStats(Context c) {
        lastId = null; lastPlaying = false; stats(c).edit().clear().apply();
    }
    private static long sum(Context c, String kind, int days) {
        long total = 0; for (int i = 0; i < days; i++) total += stats(c).getLong(kind + UsageStats.day(i), 0);
        return total;
    }
    private static int streak(Context c) {
        int i = stats(c).getLong("listen_" + UsageStats.day(0), 0) >= 60000 ? 0 : 1;
        int result = 0;
        while (i < 60 && stats(c).getLong("listen_" + UsageStats.day(i++), 0) >= 60000) result++;
        return result;
    }
    private static MaterialAlertDialogBuilder dialog(Context c) {
        return new MaterialAlertDialogBuilder(c, R.style.MobileAlertDialog);
    }
    public static void show(Activity a) {
        String[] rows = {"Watch time dashboard", "Listening streak", "Favourite lyric lines", "Mood tags",
                "Quick launch", "Dynamic theme schedule: " + (ThemeMode.isScheduled(a) ? "On" : "Off"),
                "Ultra Lite profile: " + (BatterySaver.isManual(a) ? "On" : "Off"), "Advanced features"};
        dialog(a).setTitle("Orvi extras").setItems(rows, (d, index) -> {
            switch(index) {
                case 0: dashboard(a); break;
                case 1: dialog(a).setTitle("Listening streak").setMessage(streak(a) + " consecutive days\nAt least one minute of listening per day.").setPositiveButton("Done", null).show(); break;
                case 2: list(a, "Favourite lyric lines", "lyrics", false); break;
                case 3: dialog(a).setTitle("Mood tags").setItems(MOODS, (md, i) -> list(a, MOODS[i], "mood_" + MOODS[i], true)).show(); break;
                case 4: quickLaunch(a); break;
                case 5: dialog(a).setTitle("Day / night theme").setMessage("Light from 06:00 to 19:00, dark at night. Uses your local time.").setPositiveButton(ThemeMode.isScheduled(a) ? "Turn off" : "Turn on", (td, i) -> ThemeMode.setScheduled(a,!ThemeMode.isScheduled(a))).setNegativeButton("Cancel",null).show(); break;
                case 6: BatterySaver.setManual(a,!BatterySaver.isManual(a)); break;
                case 7: PriorityFeatures.show(a); break;
            }
        }).setNegativeButton("Close", null).show();
    }
    private static void dashboard(Context c) {
        StringBuilder b = new StringBuilder("Private playback is excluded. Tracking starts with this update.\n\n");
        String[] titles = {"Today", "Last 7 days", "Last 30 days"}; int[] days = {1,7,30};
        for (int i=0;i<days.length;i++) b.append(titles[i]).append("\nVideo  ").append(UsageStats.duration(sum(c,"watch_",days[i])))
                .append("  •  Music  ").append(UsageStats.duration(sum(c,"listen_",days[i]))).append("\n\n");
        dialog(c).setTitle("Watch time").setMessage(b.toString().trim()).setPositiveButton("Done", null).show();
    }
    public static void player(Activity a, ExoPlayer p, Video v) {
        ArrayList<String> rows = new ArrayList<>(); rows.add("Playback health");
        boolean usable = v != null && v.videoId != null && !v.isLocal() && !v.isRemote;
        if (usable) { rows.add("Remind me to watch later"); rows.add("Tag with mood"); rows.add("Save quick launch"); }
        rows.add("Watch time & extras");
        dialog(a).setTitle("Orvi extras").setItems(rows.toArray(new String[0]),(d,i)->{
            String choice=rows.get(i);
            if ("Playback health".equals(choice)) health(a,p);
            else if ("Remind me to watch later".equals(choice)) WatchReminder.choose(a,v);
            else if ("Tag with mood".equals(choice)) dialog(a).setTitle("Mood").setItems(MOODS,(md,m)->toggle(a,"mood_"+MOODS[m],v.videoId+"\n"+v.getTitle())).show();
            else if ("Save quick launch".equals(choice)) {
                if (v.channelId != null) dialog(a).setTitle("Quick launch").setItems(new String[]{"This video","This channel"},(sd,k)->toggle(a,"shortcuts",(k==0?"v:"+v.videoId:"c:"+v.channelId)+"\n"+(k==0?v.getTitle():v.getAuthor()))).show();
                else toggle(a,"shortcuts","v:"+v.videoId+"\n"+v.getTitle());
            } else show(a);
        }).setNegativeButton("Close",null).show();
    }
    private static void health(Activity a, ExoPlayer p) {
        if (p == null) return;
        android.widget.TextView content = new android.widget.TextView(a);
        int pad=(int)(24*a.getResources().getDisplayMetrics().density);
        content.setPadding(pad,pad,pad,pad); content.setTextSize(16);
        android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
        Runnable update=new Runnable(){ public void run(){
            if (!content.isAttachedToWindow()) return;
            try {
                Format v=p.getVideoFormat(), audio=p.getAudioFormat();
                androidx.media3.exoplayer.DecoderCounters counters=p.getVideoDecoderCounters();
                if(counters!=null)counters.ensureUpdated();
                content.setText("Resolution  "+(v==null?"Audio / unavailable":v.width+" × "+v.height)
                    +"\nVideo bitrate  "+rate(v)+"\nAudio bitrate  "+rate(audio)
                    +"\nBuffer ahead  "+Math.max(0,p.getBufferedPosition()-p.getCurrentPosition())/1000+" s"
                    +"\nDropped frames  "+(counters==null?"Unavailable":counters.droppedBufferCount)
                    +"\nState  "+(p.isPlaying()?"Playing":p.getPlaybackState()==androidx.media3.common.Player.STATE_BUFFERING?"Buffering":"Paused"));
            } catch (RuntimeException ex) { content.setText("Playback unavailable"); }
            handler.postDelayed(this,1000);
        }};
        androidx.appcompat.app.AlertDialog sheet=dialog(a).setTitle("Playback health").setView(content).setPositiveButton("Done",null).create();
        sheet.setOnDismissListener(d->handler.removeCallbacks(update));sheet.show(); content.post(update);
    }
    private static String rate(Format f){return f==null||f.bitrate<=0?"Unavailable":(f.bitrate/1000)+" kbps";}
    private static void toggle(Context c,String key,String entry) {
        Set<String> items = new HashSet<>(prefs(c).getStringSet(key,Collections.emptySet()));
        boolean added=items.add(entry); if(!added)items.remove(entry);
        prefs(c).edit().putStringSet(key,items).apply();
        Toast.makeText(c,added?"Saved":"Removed",Toast.LENGTH_SHORT).show();
    }
    public static void saveLyric(Context c,String title,String line){
        if(line.trim().isEmpty()) return;
        toggle(c,"lyrics",title+"\n"+line);
    }
    private static ArrayList<String> entries(Context c,String key){ArrayList<String> entries=new ArrayList<>(prefs(c).getStringSet(key,Collections.emptySet()));Collections.sort(entries);return entries;}
    private static String label(String item){int i=item.indexOf('\n');return i>=0?item.substring(i+1):item;}
    private static String id(String item){int i=item.indexOf('\n');return i>=0?item.substring(0,i):item;}
    private static void list(Activity a,String title,String key,boolean play){
        ArrayList<String> items=entries(a,key); String[] labels=new String[items.size()];
        for(int i=0;i<labels.length;i++)labels[i]=play?label(items.get(i)):items.get(i);
        if(items.isEmpty()){dialog(a).setTitle(title).setMessage("Nothing saved yet.").setPositiveButton("Done",null).show();return;}
        dialog(a).setTitle(title).setItems(labels,(d,i)->{
            String e=items.get(i);
            MaterialAlertDialogBuilder prompt=dialog(a).setTitle(labels[i]).setNegativeButton("Remove",(x,k)->toggle(a,key,e));
            if(play)prompt.setPositiveButton("Play",(x,k)->PlaybackPresenter.instance(a).openVideo(id(e)));else prompt.setPositiveButton("Close",null);
            prompt.show();
        }).setNegativeButton("Close",null).show();
    }
    public static void savePlaylistShortcut(Context c,String browseId,String title) {
        toggle(c,"shortcuts","p:"+browseId+"\n"+title);
    }
    public static void quickLaunch(Activity a){
        ArrayList<String> items=entries(a,"shortcuts");String[] labels=new String[items.size()+1];labels[0]="Settings";
        for(int i=0;i<items.size();i++)labels[i+1]=label(items.get(i));
        dialog(a).setTitle("Quick launch").setItems(labels,(d,i)->{
            if(i==0){a.startActivity(com.newtube.mobile.ui.settings.MobileSettingsActivity.intent(a,null));return;}
            String entry=items.get(i-1), target=id(entry);
            dialog(a).setTitle(label(entry)).setPositiveButton("Open",(x,k)->{
                if(target.startsWith("c:"))ChannelPresenter.instance(a).openChannel(target.substring(2));
                else if(target.startsWith("v:"))PlaybackPresenter.instance(a).openVideo(target.substring(2));
                else if(target.startsWith("p:"))com.newtube.mobile.ui.orvitune.OrviTuneActivity.openPlaylistShortcut(a,target.substring(2));
            }).setNegativeButton("Remove",(x,k)->toggle(a,"shortcuts",entry)).show();
        }).setNegativeButton("Close",null).show();
    }
}
