package ru.khabara.app
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
object NewsNotifications {
 const val ACTION_OPEN_NEWS = "ru.khabara.app.action.OPEN_NEWS"
 const val EXTRA_NEWS_LINK = "ru.khabara.app.extra.NEWS_LINK"
 const val EXTRA_NEWS_TITLE = "ru.khabara.app.extra.NEWS_TITLE"
 private const val CHANNEL="khabara_news";private const val WORK="khabara_rss_check"
 fun schedule(c:Context){createChannel(c);WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK,ExistingPeriodicWorkPolicy.UPDATE,PeriodicWorkRequestBuilder<RssCheckWorker>(15,TimeUnit.MINUTES).build())}
 fun createChannel(c:Context){if(Build.VERSION.SDK_INT>=26)c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"Новые новости",NotificationManager.IMPORTANCE_DEFAULT).apply{description="Новые публикации Khabara.Ru"})}
 fun show(c:Context,n:NewsItem){if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
  val i=Intent(c,MainActivity::class.java).apply{action=ACTION_OPEN_NEWS;data=android.net.Uri.parse(n.link);putExtra(EXTRA_NEWS_LINK,n.link);putExtra(EXTRA_NEWS_TITLE,n.title);flags=Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP}
  val p=PendingIntent.getActivity(c,n.id.hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  NotificationManagerCompat.from(c).notify(n.id.hashCode(),NotificationCompat.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_stat_news).setContentTitle(n.title).setContentText("Новая новость на Khabara.Ru").setStyle(NotificationCompat.BigTextStyle().bigText(n.description.ifBlank{n.title})).setContentIntent(p).setAutoCancel(true).build())
 }
}
class RssCheckWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p){
 override suspend fun doWork():Result=try{val prefs=applicationContext.getSharedPreferences("rss_notifications",Context.MODE_PRIVATE);val current=RssRepository.load().take(20);val old=prefs.getStringSet("known_ids",null);if(old==null)prefs.edit().putStringSet("known_ids",current.map{it.id}.toSet()).apply() else {val known=old.toSet();current.filter{it.id !in known}.take(5).reversed().forEach{NewsNotifications.show(applicationContext,it)};prefs.edit().putStringSet("known_ids",(known+current.map{it.id}).take(100).toSet()).apply()};Result.success()}catch(_:Exception){Result.retry()}
}