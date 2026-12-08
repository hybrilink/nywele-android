package com.hybrilink.fikisha.natif;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/** Notifications du téléphone (nouvelle commande, coiffeur en route, message…). */
final class Notifs {

    static final String CANAL_URGENT = "commandes";
    static final String CANAL_INFOS = "suivi";
    private static final int ID_URGENT = 1;
    private static final int ID_INFOS = 2;

    private Notifs() {
    }

    static void creerCanaux(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel urgent = new NotificationChannel(CANAL_URGENT,
                c.getString(R.string.canal_urgent), NotificationManager.IMPORTANCE_HIGH);
        urgent.setDescription(c.getString(R.string.canal_urgent_desc));
        urgent.enableVibration(true);
        urgent.setVibrationPattern(new long[]{0, 900, 400, 900});
        NotificationChannel infos = new NotificationChannel(CANAL_INFOS,
                c.getString(R.string.canal_infos), NotificationManager.IMPORTANCE_DEFAULT);
        infos.setDescription(c.getString(R.string.canal_infos_desc));
        nm.createNotificationChannel(urgent);
        nm.createNotificationChannel(infos);
    }

    static void montrer(Context c, String titre, String texte, boolean urgent) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManagerCompat nm = NotificationManagerCompat.from(c);
        if (!nm.areNotificationsEnabled()) return;

        Intent ouvrir = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, ouvrir,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder n = new NotificationCompat.Builder(c, urgent ? CANAL_URGENT : CANAL_INFOS)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(ContextCompat.getColor(c, R.color.accent))
                .setContentTitle(titre)
                .setContentText(texte)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texte))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(urgent ? NotificationCompat.PRIORITY_HIGH : NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(urgent ? NotificationCompat.CATEGORY_CALL : NotificationCompat.CATEGORY_MESSAGE);
        try {
            nm.notify(urgent ? ID_URGENT : ID_INFOS, n.build());
        } catch (SecurityException ignore) {
        }
    }

    static void effacer(Context c) {
        NotificationManagerCompat.from(c).cancelAll();
    }
}
