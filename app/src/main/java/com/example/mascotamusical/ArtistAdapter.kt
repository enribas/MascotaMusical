package com.example.mascotamusical

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ArtistAdapter(
    private val scope: CoroutineScope,
    private val onClick: (Recommendation) -> Unit
) : RecyclerView.Adapter<ArtistAdapter.Holder>() {

    private var items: List<Recommendation> = emptyList()

    fun submit(list: List<Recommendation>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.img)
        val name: TextView = v.findViewById(R.id.name)
        val reason: TextView = v.findViewById(R.id.reason)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_artist, parent, false)
        return Holder(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: Holder, position: Int) {
        val item = items[position]
        h.name.text = item.name
        h.reason.text = "Porque escuchás a ${item.reason}"
        h.img.setImageDrawable(null)
        h.img.tag = item.pictureUrl
        item.pictureUrl?.let { url ->
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { ImageLoader.download(url) }
                if (bmp != null && h.img.tag == url) h.img.setImageBitmap(bmp)
            }
        }
        h.itemView.setOnClickListener { onClick(item) }
    }
}
