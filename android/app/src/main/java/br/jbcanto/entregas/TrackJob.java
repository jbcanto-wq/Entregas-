package br.jbcanto.entregas;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.util.Calendar;

/** Roda a cada 2h, mesmo com o app fechado. */
public class TrackJob extends JobService {
    static void schedule(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (s.getPendingJob(1) != null) return; // reagendar zeraria a contagem
        s.schedule(new JobInfo.Builder(1, new ComponentName(c, TrackJob.class))
                .setPeriodic(2 * 60 * 60 * 1000L)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 7 || hour >= 23) return false; // sem aviso de madrugada
        new Thread(() -> {
            Tracker.refresh(getApplicationContext(), null);
            jobFinished(p, false);
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
