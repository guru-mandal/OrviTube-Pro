package com.newtube.mobile.ui.common;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import java.util.concurrent.TimeUnit;

public final class WatchReminder extends Worker {
    private static final String CHANNEL="orvi_watch_later";
    public WatchReminder(@NonNull Context c,@NonNull WorkerParameters p){super(c,p);}
    public static void choose(Context c,Video v) {
        if(!NotificationManagerCompat.from(c).areNotificationsEnabled()){
            Toast.makeText(c,"Enable app notifications to receive reminders.",Toast.LENGTH_LONG).show();return;
        }
        int[] minutes={60,1440,10080};
        new MaterialAlertDialogBuilder(c,R.style.MobileAlertDialog).setTitle("Remind me")
            .setItems(new String[]{"In 1 hour","Tomorrow","In 7 days","Cancel reminder"},(d,i)->{
                WorkManager w=WorkManager.getInstance(c);String name=CHANNEL+"_"+v.videoId;
                if(i==3){w.cancelUniqueWork(name);Toast.makeText(c,"Reminder cancelled",Toast.LENGTH_SHORT).show();return;}
                w.enqueueUniqueWork(name,ExistingWorkPolicy.REPLACE,new OneTimeWorkRequest.Builder(WatchReminder.class)
                    .setInputData(new Data.Builder().putString("id",v.videoId).putString("title",v.getTitle()).build())
                    .setInitialDelay(minutes[i],TimeUnit.MINUTES).build());
                Toast.makeText(c,"Reminder scheduled",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Close",null).show();
    }
    @NonNull @Override public Result doWork(){
        Context c=getApplicationContext();String id=getInputData().getString("id");
        if(id==null || !NotificationManagerCompat.from(c).areNotificationsEnabled())return Result.success();
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Watch later reminders",NotificationManager.IMPORTANCE_DEFAULT));
        Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/watch?v="+Uri.encode(id))).setPackage(c.getPackageName()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent tap=PendingIntent.getActivity(c,id.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try {
            NotificationManagerCompat.from(c).notify(CHANNEL,id.hashCode(),new NotificationCompat.Builder(c,CHANNEL)
                .setSmallIcon(R.drawable.ic_notification_play).setContentTitle("Watch later")
                .setContentText(getInputData().getString("title")).setContentIntent(tap).setAutoCancel(true).build());
        } catch(SecurityException ignored){}
        return Result.success();
    }
}
