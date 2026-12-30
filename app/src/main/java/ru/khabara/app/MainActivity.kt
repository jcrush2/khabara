package ru.khabara.app
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
class MainActivity:AppCompatActivity(){
 private lateinit var swipe:SwipeRefreshLayout;private lateinit var adapter:NewsAdapter;private lateinit var empty:View;private lateinit var emptyTitle:TextView;private lateinit var emptyMessage:TextView;private var loaded:List<NewsItem> = emptyList()
 private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()){ok->if(ok)Toast.makeText(this,"Уведомления включены",Toast.LENGTH_SHORT).show()}
 override fun onCreate(saved:Bundle?){super.onCreate(saved);setContentView(R.layout.activity_main);setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar));swipe=findViewById(R.id.swipeRefresh);empty=findViewById(R.id.emptyState);emptyTitle=findViewById(R.id.emptyTitle);emptyMessage=findViewById(R.id.emptyMessage);adapter=NewsAdapter(::openArticle);findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.newsList).apply{layoutManager=LinearLayoutManager(this@MainActivity);adapter=this@MainActivity.adapter};swipe.setColorSchemeResources(R.color.brand_blue);swipe.setOnRefreshListener{refresh()};findViewById<MaterialButton>(R.id.retryButton).setOnClickListener{refresh()};findViewById<MaterialToolbar>(R.id.toolbar).setOnMenuItemClickListener{menu(it)};NewsNotifications.schedule(applicationContext);askPermission();refresh()}
 override fun onCreateOptionsMenu(menu:android.view.Menu):Boolean{menuInflater.inflate(R.menu.main_menu,menu);return true}
 private fun menu(item:MenuItem)=when(item.itemId){R.id.action_refresh->{refresh();true};R.id.action_about->{about();true};else->false}
 private fun refresh(){swipe.isRefreshing=true;lifecycleScope.launch{try{val news=RssRepository.load();loaded=news;adapter.submit(news);empty.visibility=if(news.isEmpty())View.VISIBLE else View.GONE;emptyTitle.text=if(news.isEmpty())"Пока нет новостей" else "";emptyMessage.text=if(news.isEmpty())"RSS-лента не содержит публикаций. Попробуйте позже." else ""}catch(e:Exception){if(loaded.isEmpty()){empty.visibility=View.VISIBLE;emptyTitle.text="Не удалось загрузить новости";emptyMessage.text="Проверьте подключение к интернету и попробуйте ещё раз."};Toast.makeText(this@MainActivity,"Ошибка загрузки RSS: ${e.localizedMessage?: "нет соединения"}",Toast.LENGTH_LONG).show()}finally{swipe.isRefreshing=false}}}
 private fun openArticle(n:NewsItem){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(n.link)))}catch(_:Exception){Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show()}}
 private fun about(){AlertDialog.Builder(this).setTitle(R.string.about_title).setIcon(R.drawable.logo_toolbar).setMessage(R.string.about_text).setPositiveButton("Открыть сайт"){_,_->startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://khabara.ru/")))}.setNegativeButton("Закрыть",null).show()}
 private fun askPermission(){if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)}
}