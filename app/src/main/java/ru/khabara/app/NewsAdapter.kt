package ru.khabara.app

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.SimpleDateFormat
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
                    size(720, 420)
                }
            }
            itemView.setOnClickListener { click(news) }
        }

        private fun formatDate(value: String): String {
            if (value.isBlank()) return ""
            for (pattern in DATE_PATTERNS) {
                try {
                    val parsed = SimpleDateFormat(pattern, Locale.US)
                        .apply { timeZone = TimeZone.getTimeZone("UTC") }
                        .parse(value) ?: continue
                    return DateUtils.getRelativeTimeSpanString(
                        parsed.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                    ).toString()
                } catch (_: Exception) { }
            }
            return value
        }
    }

    companion object {
        private val DATE_PATTERNS = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        private val DIFF = object : DiffUtil.ItemCallback<NewsItem>() {
            override fun areItemsTheSame(old: NewsItem, new: NewsItem) = old.id == new.id
            override fun areContentsTheSame(old: NewsItem, new: NewsItem) = old == new
        }
    }
}
