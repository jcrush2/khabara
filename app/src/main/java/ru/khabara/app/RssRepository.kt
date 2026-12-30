package ru.khabara.app
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

data class NewsItem(val id:String,val title:String,val description:String,val link:String,val imageUrl:String?,val pubDate:String)
object RssRepository {
 const val FEED_URL="https://khabara.ru/rss.xml"
 suspend fun load():List<NewsItem> = withContext(Dispatchers.IO) {
  val c=(URL(FEED_URL).openConnection() as HttpURLConnection).apply { connectTimeout=15000;readTimeout=20000;instanceFollowRedirects=true;setRequestProperty("User-Agent","KhabaraAndroid/0.0.1");setRequestProperty("Accept","application/rss+xml, application/xml, text/xml, */*") }
  try { c.inputStream.use { input ->
   val p=Xml.newPullParser().apply { setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);setInput(input,"UTF-8") }
   val out=mutableListOf<NewsItem>();var e=p.eventType;var active=false
   var title="";var desc="";var link="";var guid="";var date="";var image:String?=null
   fun reset(){title="";desc="";link="";guid="";date="";image=null}
   while(e!=XmlPullParser.END_DOCUMENT){
    when(e){
     XmlPullParser.START_TAG -> { val tag=p.name.substringAfter(':').lowercase()
      if(tag=="item"||tag=="entry"){active=true;reset()}
      else if(active) when(tag){
       "title" -> title=p.nextText().trim()
       "description","encoded","summary","content" -> { val u=p.getAttributeValue(null,"url");if(!u.isNullOrBlank()&&image==null)image=u;val v=p.nextText().trim();if(desc.isBlank())desc=v;if(image==null)image=findImage(v) }
       "link" -> {val h=p.getAttributeValue(null,"href");val v=if(!h.isNullOrBlank())h else p.nextText().trim();if(link.isBlank())link=v}
       "guid","id" -> guid=p.nextText().trim()
       "pubdate","published","updated","date" -> date=p.nextText().trim()
       "thumbnail" -> {val u=p.getAttributeValue(null,"url")?:p.getAttributeValue(null,"href");if(!u.isNullOrBlank()&&image==null)image=u}
      }
     }
     XmlPullParser.END_TAG -> {val t=p.name.substringAfter(':').lowercase();if((t=="item"||t=="entry")&&active){val stable=guid.ifBlank{link}.ifBlank{"$title|$date"};if(title.isNotBlank()&&link.startsWith("http"))out+=NewsItem(stable,title.unescape().strip(),desc.unescape().strip(),link,image?.let(::absolute),date);active=false}}
    };e=p.next()
   };out
  }} finally {c.disconnect()}
 }
 private fun absolute(s:String)=when {s.startsWith("//")->"https:$s";s.startsWith("/") ->"https://khabara.ru$s";else->s}
 private fun findImage(s:String):String?=listOf(Regex("<img[^>]+src=[\\\"']([^\\\"']+)[\\\"']",RegexOption.IGNORE_CASE),Regex("<(?:media:)?content[^>]+url=[\\\"']([^\\\"']+)[\\\"']",RegexOption.IGNORE_CASE),Regex("<(?:media:)?thumbnail[^>]+url=[\\\"']([^\\\"']+)[\\\"']",RegexOption.IGNORE_CASE)).firstNotNullOfOrNull{it.find(s)?.groupValues?.get(1)}
 private fun String.strip()=replace(Regex("<[^>]*>")," ").replace(Regex("\\s+")," ").trim()
 private fun String.unescape(): String = this
  .replace("&amp;", "&", ignoreCase = true)
  .replace("&quot;", "\"" , ignoreCase = true)
  .replace("&#39;", "'", ignoreCase = true)
  .replace("&apos;", "'", ignoreCase = true)
  .replace("&lt;", "<", ignoreCase = true)
  .replace("&gt;", ">", ignoreCase = true)
}