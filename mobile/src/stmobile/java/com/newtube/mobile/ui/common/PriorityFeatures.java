package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.EditText;
import android.widget.Toast;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Explicitly saved, on-device bookmarks, series, and feed controls. */
public final class PriorityFeatures {
    private PriorityFeatures() {}
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("orvi_priority_extras",Context.MODE_PRIVATE); }
    private static MaterialAlertDialogBuilder dialog(Context c) { return new MaterialAlertDialogBuilder(c,R.style.MobileAlertDialog); }
    private static JSONArray array(Context c,String key) {
        try { return new JSONArray(prefs(c).getString(key,"[]")); } catch(JSONException e) { return new JSONArray(); }
    }
    private static void save(Context c,String key,JSONArray arr){prefs(c).edit().putString(key,arr.toString()).apply();}
    private static void toast(Context c,String message){Toast.makeText(c,message,Toast.LENGTH_SHORT).show();}
    private static String time(long ms) {
        long seconds=Math.max(0,ms/1000);
        return String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
    }
    public static void bookmark(Activity a,Video v,long position){
        if(v==null||v.videoId==null||v.incognito||v.isLocal()||v.isRemote||v.isLive)return;
        EditText note=new EditText(a);note.setHint("Optional note");note.setSingleLine(true);
        dialog(a).setTitle("Save timestamp · "+time(position)).setView(note).setPositiveButton("Save",(d,i)->{
            JSONArray arr=array(a,"bookmarks");
            try{
                arr.put(new JSONObject().put("id",v.videoId).put("title",v.getTitle()).put("pos",position).put("note",note.getText().toString()));
                while(arr.length()>500)arr.remove(0);
                save(a,"bookmarks",arr);toast(a,"Bookmark saved");
            }catch(JSONException ignored){}
        }).setNegativeButton("Cancel",null).show();
    }
    public static void showBookmarks(Activity a){
        JSONArray arr=array(a,"bookmarks");String[] labels=new String[arr.length()];
        for(int i=0;i<arr.length();i++){JSONObject e=arr.optJSONObject(i);labels[i]=e==null?"":e.optString("title")+" · "+time(e.optLong("pos"))+"\n"+e.optString("note");}
        if(labels.length==0){dialog(a).setTitle("Video bookmarks").setMessage("Save a timestamp from the player.").setPositiveButton("OK",null).show();return;}
        dialog(a).setTitle("Video bookmarks").setItems(labels,(d,i)->{
            JSONObject e=arr.optJSONObject(i);if(e==null)return;
            dialog(a).setTitle(labels[i]).setPositiveButton("Play",(x,k)->PlaybackPresenter.instance(a).openVideo(e.optString("id"),false,e.optLong("pos"),false))
                    .setNegativeButton("Remove",(x,k)->{arr.remove(i);save(a,"bookmarks",arr);}).show();
        }).setNegativeButton("Close",null).show();
    }
    public static void trackSeries(Activity a,Video v,long position){
        if(v==null||v.playlistId==null||v.videoId==null||v.incognito||v.isLive)return;
        EditText label=new EditText(a);label.setHint("Series name");label.setSingleLine(true);
        dialog(a).setTitle("Track this playlist as a series").setView(label).setPositiveButton("Track",(d,i)->{
            String name=label.getText().toString().trim();if(name.isEmpty())name=v.getTitle();
            JSONArray arr=array(a,"series");
            for(int j=arr.length()-1;j>=0;j--){JSONObject e=arr.optJSONObject(j);if(e!=null&&v.playlistId.equals(e.optString("playlist")))arr.remove(j);}
            try{arr.put(new JSONObject().put("playlist",v.playlistId).put("name",name).put("id",v.videoId).put("episode",v.getTitle()).put("pos",Math.max(0,position)));save(a,"series",arr);toast(a,"Series saved");}catch(JSONException ignored){}
        }).setNegativeButton("Cancel",null).show();
    }
    private static String lastDay,lastId;
    /** Existing playback heartbeat supplies an actual playing item, never private playback. */
    public static synchronized void playback(Context c,Video v,long position,boolean playing){
        if(v==null||v.videoId==null||!GeneralData.instance(c).isHistorySaved()){lastId=null;return;}
        if(!playing)return;
        String day=UsageStats.day(0);SharedPreferences p=prefs(c);
        boolean music=com.newtube.mobile.ui.orvitune.OrviTune.isMusic(v);
        if(!music && (!v.videoId.equals(lastId) || !day.equals(lastDay))){
            p.edit().putInt("count_"+day,p.getInt("count_"+day,0)+1).apply();lastId=v.videoId;lastDay=day;
        }
        if(v.playlistId==null)return;
        JSONArray arr=array(c,"series");
        for(int i=0;i<arr.length();i++){JSONObject e=arr.optJSONObject(i);
            if(e!=null&&v.playlistId.equals(e.optString("playlist"))){
                try{e.put("id",v.videoId).put("episode",v.getTitle()).put("pos",Math.max(0,position));save(c,"series",arr);}catch(JSONException ignored){}
                break;
            }
        }
    }
    public static void showSeries(Activity a){
        JSONArray arr=array(a,"series");String[] labels=new String[arr.length()];
        for(int i=0;i<arr.length();i++){JSONObject e=arr.optJSONObject(i);labels[i]=e==null?"":e.optString("name")+"\n"+e.optString("episode")+" · "+time(e.optLong("pos"));}
        if(labels.length==0){dialog(a).setTitle("Tracked series").setMessage("Open a playlist video and choose Track series.").setPositiveButton("OK",null).show();return;}
        dialog(a).setTitle("Tracked series").setItems(labels,(d,i)->{
            JSONObject e=arr.optJSONObject(i);if(e==null)return;
            dialog(a).setTitle(labels[i]).setPositiveButton("Continue",(x,k)->{
                Video v=Video.from(e.optString("id"));v.playlistId=e.optString("playlist");v.startTimeSeconds=(int)(e.optLong("pos")/1000);
                PlaybackPresenter.instance(a).openVideo(v);
            }).setNegativeButton("Remove",(x,k)->{arr.remove(i);save(a,"series",arr);}).show();
        }).setNegativeButton("Close",null).show();
    }
    private static final String[] GROUPS={"Music","Gaming","News","Education","Personal","Work","Entertainment"};
    private static Set<String> members(Context c,String group){return new HashSet<>(prefs(c).getStringSet("group_"+group,Collections.emptySet()));}
    public static void channelGroup(Activity a,Video v){
        if(v==null||v.channelId==null||v.incognito)return;
        boolean[] chosen=new boolean[GROUPS.length];for(int i=0;i<GROUPS.length;i++)chosen[i]=members(a,GROUPS[i]).contains(v.channelId);
        dialog(a).setTitle("Groups for "+v.getAuthor()).setMultiChoiceItems(GROUPS,chosen,(d,i,on)->chosen[i]=on)
            .setPositiveButton("Save",(d,w)->{
                SharedPreferences.Editor e=prefs(a).edit();for(int i=0;i<GROUPS.length;i++){Set<String> set=members(a,GROUPS[i]);if(chosen[i])set.add(v.channelId);else set.remove(v.channelId);e.putStringSet("group_"+GROUPS[i],set);}e.apply();toast(a,"Channel groups saved");
            }).setNegativeButton("Cancel",null).show();
    }
    public static void whitelist(Activity a,Video v){
        if(v==null||v.channelId==null||v.incognito)return;
        Set<String> set=members(a,"allow");boolean added=set.add(v.channelId);if(!added)set.remove(v.channelId);
        prefs(a).edit().putStringSet("group_allow",set).apply();toast(a,added?"Channel allowed":"Channel removed from allowlist");
    }
    private static void selectGroup(Activity a){
        String[] options=new String[GROUPS.length+1];options[0]="All channels";System.arraycopy(GROUPS,0,options,1,GROUPS.length);
        String selected=prefs(a).getString("active_group","");int current=0;
        for(int i=0;i<GROUPS.length;i++)if(GROUPS[i].equals(selected))current=i+1;
        dialog(a).setTitle("Subscription folders / profiles").setSingleChoiceItems(options,current,(d,i)->{
            prefs(a).edit().putString("active_group",i==0?"":options[i]).apply();d.dismiss();toast(a,"Refresh your subscriptions feed");
        }).setNegativeButton("Cancel",null).show();
    }
    public static List<Video> filterFeed(Context c,List<Video> videos,boolean subs) {
        SharedPreferences p=prefs(c);
        String group=subs?p.getString("active_group",""):"";
        boolean whitelist=p.getBoolean("allow_enabled",false);
        Set<String> grouped=group.isEmpty()?null:members(c,group), allowed=whitelist?members(c,"allow"):null;
        if(grouped==null&&allowed==null)return videos;
        List<Video> result=new ArrayList<>();
        for(Video v:videos)if(v!=null&&v.channelId!=null&&(grouped==null||grouped.contains(v.channelId))&&(allowed==null||allowed.contains(v.channelId)))result.add(v);
        return result;
    }
    public static boolean dailyLimitReached(Context c) {
        SharedPreferences p=prefs(c);int max=p.getInt("daily_limit",0);
        return max>0&&p.getInt("count_"+UsageStats.day(0),0)>=max;
    }
    private static void limit(Activity a){
        String[] labels={"Off","5 videos","10 videos","20 videos","50 videos"};int[] limits={0,5,10,20,50};int current=0;
        for(int i=0;i<limits.length;i++)if(limits[i]==prefs(a).getInt("daily_limit",0))current=i;
        dialog(a).setTitle("Daily video limit · "+prefs(a).getInt("count_"+UsageStats.day(0),0)+" watched today").setSingleChoiceItems(labels,current,(d,i)->{prefs(a).edit().putInt("daily_limit",limits[i]).apply();d.dismiss();toast(a,"Limit updated; refresh feed to apply");}).setNegativeButton("Cancel",null).show();
    }
    public static void clearHistory(Context c) {
        SharedPreferences p=prefs(c);SharedPreferences.Editor e=p.edit();
        for(String k:p.getAll().keySet())if(k.startsWith("count_"))e.remove(k);
        e.apply();lastId=null;
    }
    public static void show(Activity a){
        String[] options={"Video bookmarks","Tracked series","Subscription folders / profiles","Channel allowlist: "+(prefs(a).getBoolean("allow_enabled",false)?"On":"Off"),"Daily video limit"};
        dialog(a).setTitle("Orvi advanced").setItems(options,(d,i)->{
            switch(i){case 0:showBookmarks(a);break;case 1:showSeries(a);break;case 2:selectGroup(a);break;case 3:
                boolean on=prefs(a).getBoolean("allow_enabled",false);
                if(!on&&members(a,"allow").isEmpty()){toast(a,"Add channels from a video's advanced menu first");return;}
                prefs(a).edit().putBoolean("allow_enabled",!on).apply();toast(a,"Refresh feed to apply");break;
            case 4:limit(a);break;}
        }).setNegativeButton("Close",null).show();
    }
}
