package ru.khabara.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class NewsAdapter(private val click: (NewsItem) -> Unit) :
    ListAdapter<NewsItem, NewsAdapter.Holder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_news, parent, false), click)

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(view: View, private val click: (NewsItem) -> Unit) : RecyclerView.ViewHolder(view) {
        private val image = view.findViewById<ImageView>(R.id.newsImage)
        private val title = view.findViewById<TextView>(R.id.newsTitle)
        private val summary = view.findViewById<TextView>(R.id.newsSummary)
        private val date = view.findViewById<TextView>(R.id.newsDate)

        fun bind(news: NewsItem) {
            title.text = news.title
            summary.text = news.description.ifBlank { "Открыть новость на Khabara.Ru" }
            date.text = formatDate(news.pubDate)
            val imageUrl = news.imageUrl
            if (imageUrl.isNullOrBlank()) {
                image.visibility = View.GONE
                image.setImageDrawable(null)
            } else {
                image.visibility = View.VISIBLE
                image.load(imageUrl) {
                    crossfade(false)
                    placeholder(R.drawable.news_placeholder)
                    error(R.drawable.news_placeholder)
                    size(480, 280)
                    allowHardware(true)
                }
            }
            itemView.setOnClickListener { click(news) }
        }
    }

    companion object {
        private val HABAROVSK = TimeZone.getTimeZone("Asia/Vladivostok")
        private val UTC = TimeZone.getTimeZone("UTC")
        private val outputFormat = ThreadLocal.withInitial {
            SimpleDateFormat("HH:mm, MMM yyyy", Locale("ru", "RU")).apply {
                timeZone = HABAROVSK
            }
        }
        private val inputFormats = listOf(
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss", Locale.US).apply { timeZone = HABAROVSK },
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm", Locale.US).apply { timeZone = HABAROVSK },
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm Z", Locale.US),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = HABAROVSK },
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US).apply { timeZone = HABAROVSK },
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = UTC },
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = HABAROVSK },
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = HABAROVSK }
        ).onEach { it.isLenient = false }

        private fun formatDate(value: String): String {
            if (value.isBlank()) return ""
            val original = value.trim()
            // RSS pubDate offsets such as +0300 are intentionally ignored:
            // keep the clock time written in the feed and label it as Khabarovsk time.
            val text = original.replace(Regex("\\s+[+-]\\d{4}$"), "")
            for (format in inputFormats) {
                synchronized(format) {
                    val position = ParsePosition(0)
                    val parsed = format.parse(text, position)
                    if (parsed != null && position.index == text.length) {
                        return outputFormat.get()!!.format(Date(parsed.time)).replace(".", "").replace(Regex(", ([а-яё])")) { match -> ", " + match.groupValues[1].uppercase(Locale("ru", "RU")) }
                    }
                }
            }
            return text
        }

        private val DIFF = object : DiffUtil.ItemCallback<NewsItem>() {
            override fun areItemsTheSame(old: NewsItem, new: NewsItem) = old.id == new.id
            override fun areContentsTheSame(old: NewsItem, new: NewsItem) = old == new
        }
    }
}
