package ru.khabara.app
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
class NewsAdapter(private val click:(NewsItem)->Unit):RecyclerView.Adapter<NewsAdapter.Holder>(){
 private val items=mutableListOf<NewsItem>()
 fun submit(list:List<NewsItem>){items.clear();items.addAll(list);notifyDataSetChanged()}
 override fun onCreateViewHolder(p:ViewGroup,t:Int)=Holder(LayoutInflater.from(p.context).inflate(R.layout.item_news,p,false),click)
 override fun getItemCount()=items.size
 override fun onBindViewHolder(h:Holder,pos:Int)=h.bind(items[pos])
 class Holder(v:View,private val click:(NewsItem)->Unit):RecyclerView.ViewHolder(v){
  private val image=v.findViewById<ImageView>(R.id.newsImage);private val title=v.findViewById<TextView>(R.id.newsTitle);private val summary=v.findViewById<TextView>(R.id.newsSummary);private val date=v.findViewById<TextView>(R.id.newsDate)
  fun bind(n:NewsItem){title.text=n.title;summary.text=n.description.ifBlank{"Открыть новость на Khabara.Ru"};date.text=format(n.pubDate);if(!n.imageUrl.isNullOrBlank()){image.visibility=View.VISIBLE;image.load(n.imageUrl){crossfade(true);placeholder(R.drawable.news_placeholder);error(R.drawable.news_placeholder)}}else{image.visibility=View.GONE;image.setImageDrawable(null)};itemView.setOnClickListener{click(n)}}
  private fun format(s:String):String{if(s.isBlank())return "";for(f in listOf("EEE, dd MMM yyyy HH:mm:ss Z","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mm:ss'Z'","yyyy-MM-dd HH:mm:ss"))try{val d=SimpleDateFormat(f,Locale.US).apply{timeZone=TimeZone.getTimeZone("UTC")}.parse(s)?:continue;return DateUtils.getRelativeTimeSpanString(d.time,System.currentTimeMillis(),DateUtils.MINUTE_IN_MILLIS).toString()}catch(_:Exception){};return s}
 }
}