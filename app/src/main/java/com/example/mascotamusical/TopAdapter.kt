package com.example.mascotamusical

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/** Lista de las canciones más escuchadas de un período. */
class TopAdapter : RecyclerView.Adapter<TopAdapter.Holder>() {

    private var items: List<PlayDb.TopSong> = emptyList()

    fun submit(list: List<PlayDb.TopSong>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val pos: TextView = v.findViewById(R.id.pos)
        val title: TextView = v.findViewById(R.id.songTitle)
        val artist: TextView = v.findViewById(R.id.songArtist)
        val count: TextView = v.findViewById(R.id.songCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_top, parent, false)
        return Holder(v)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: Holder, position: Int) {
        val s = items[position]
        h.pos.text = "${position + 1}"
        h.title.text = s.title
        h.artist.text = s.artist
        h.count.text = if (s.count == 1) "1 vez" else "${s.count} veces"
    }
}
