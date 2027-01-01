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
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.ViewCompat
import android.graphics.Color
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var adapter: NewsAdapter
    private lateinit var empty: View
    private lateinit var emptyTitle: TextView
    private lateinit var emptyMessage: TextView
    private var refreshJob: Job? = null
    private var hasLoadedNews = false
    private var pendingNewsLink: String? = null
    private var pendingNewsTitle: String? = null

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) Toast.makeText(this, "Уведомления включены", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        val root = findViewById<View>(R.id.rootLayout)
        val toolbarView = findViewById<MaterialToolbar>(R.id.toolbar)
        val newsListView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.newsList)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val density = resources.displayMetrics.density
            val lp = toolbarView.layoutParams as android.view.ViewGroup.MarginLayoutParams
            lp.topMargin = bars.top + (8 * density).toInt()
            toolbarView.layoutParams = lp
            val topContentInset = bars.top + toolbarView.layoutParams.height + (24 * density).toInt()
            newsListView.setPadding(newsListView.paddingLeft, topContentInset,
                newsListView.paddingRight, bars.bottom + (12 * density).toInt())
            insets
        }
        ViewCompat.requestApplyInsets(root)

        swipe = findViewById(R.id.swipeRefresh)
        empty = findViewById(R.id.emptyState)
        emptyTitle = findViewById(R.id.emptyTitle)
        emptyMessage = findViewById(R.id.emptyMessage)

        adapter = NewsAdapter(::openArticle)
        findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.newsList).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
            setHasFixedSize(false)
            itemAnimator = null
            setItemViewCacheSize(2)
        }

        swipe.setColorSchemeResources(R.color.brand_blue)
        swipe.setOnRefreshListener(::refresh)
        findViewById<MaterialButton>(R.id.retryButton).setOnClickListener { refresh() }
        toolbar.setOnMenuItemClickListener(::menu)

        NewsNotifications.schedule(applicationContext)
        askNotificationPermission()
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::swipe.isInitialized) refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(source: Intent?) {
        if (source?.action != NewsNotifications.ACTION_OPEN_NEWS) return
        pendingNewsLink = source.getStringExtra(NewsNotifications.EXTRA_NEWS_LINK)
            ?: source.dataString
        pendingNewsTitle = source.getStringExtra(NewsNotifications.EXTRA_NEWS_TITLE)
        scrollToPendingNews()
    }

    private fun scrollToPendingNews() {
        val link = pendingNewsLink ?: return
        if (!::adapter.isInitialized || adapter.currentList.isEmpty()) return

        val index = adapter.currentList.indexOfFirst { news ->
            news.link.equals(link, ignoreCase = true) ||
                (!pendingNewsTitle.isNullOrBlank() && news.title.equals(pendingNewsTitle, ignoreCase = true))
        }
        if (index >= 0) {
            findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.newsList)
                .post { findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.newsList).smoothScrollToPosition(index) }
            pendingNewsLink = null
            pendingNewsTitle = null
        } else {
            Toast.makeText(this, "Новость уже отсутствует в RSS-ленте", Toast.LENGTH_SHORT).show()
            pendingNewsLink = null
            pendingNewsTitle = null
        }
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    private fun menu(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_refresh -> { refresh(); true }
        R.id.action_update_version -> {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/jcrush2/khabara/releases")))
            true
        }
        R.id.action_about -> { about(); true }
        else -> false
    }

    private fun refresh() {
        if (refreshJob?.isActive == true) return
        swipe.isRefreshing = true
        refreshJob = lifecycleScope.launch {
            try {
                val news = RssRepository.load()
                adapter.submitList(news) { scrollToPendingNews() }
                hasLoadedNews = true
                empty.visibility = if (news.isEmpty()) View.VISIBLE else View.GONE
                if (news.isEmpty()) {
                    emptyTitle.text = "Пока нет новостей"
                    emptyMessage.text = "RSS-лента не содержит публикаций. Попробуйте позже."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!hasLoadedNews) {
                    empty.visibility = View.VISIBLE
                    emptyTitle.text = "Не удалось загрузить новости"
                    emptyMessage.text = "Проверьте подключение к интернету и попробуйте ещё раз."
                }
            } finally {
                swipe.isRefreshing = false
            }
        }
    }

    private fun openArticle(news: NewsItem) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(news.link))) }
            .onFailure { Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show() }
    }

    private fun about() {
        AlertDialog.Builder(this)
            .setTitle(R.string.about_title)
            .setIcon(R.drawable.logo_toolbar)
            .setMessage("Хабара — Новости Хабаровска\nВерсия: 0.0.7\nРазработчик: Jcrush\n\nНовости загружаются из RSS-ленты Khabara.Ru.")
            .setPositiveButton("Открыть сайт") { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://khabara.ru/")))
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
