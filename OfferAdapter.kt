package com.example.gpufinder

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class OfferAdapter(private val onClick: (Offer) -> Unit) : RecyclerView.Adapter<OfferAdapter.VH>() {
    private var items = listOf<Offer>()
    private var median = 0.0
    private var min = 0.0

    fun submit(list: List<Offer>) {
        items = list
        val prices = list.map { it.price }.sorted()
        min = prices.firstOrNull() ?: 0.0
        median = when {
            prices.isEmpty() -> 0.0
            prices.size % 2 == 1 -> prices[prices.size / 2]
            else -> (prices[prices.size / 2 - 1] + prices[prices.size / 2]) / 2
        }
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val store: TextView = v.findViewById(R.id.store)
        val tag: TextView = v.findViewById(R.id.tag)
        val title: TextView = v.findViewById(R.id.title)
        val price: TextView = v.findViewById(R.id.price)
        val delta: TextView = v.findViewById(R.id.delta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_offer, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val o = items[position]
        val ctx = h.itemView.context
        val density = ctx.resources.displayMetrics.density

        h.store.text = o.store.name.uppercase()
        h.store.background = GradientDrawable().apply {
            cornerRadius = 8 * density
            setColor(Color.parseColor(o.store.color))
        }
        h.title.text = o.title
        h.price.text = String.format(Locale.FRANCE, "%,.2f €", o.price)
        h.itemView.setOnClickListener { onClick(o) }

        // Étiquette meilleur prix / bonne affaire
        val enough = items.size >= 4
        when {
            o.price == min -> showTag(h, "MEILLEUR PRIX", R.color.good)
            enough && o.price <= median * 0.9 -> showTag(h, "BONNE AFFAIRE", R.color.deal)
            else -> h.tag.visibility = View.GONE
        }

        // Écart par rapport au prix médian
        if (enough && median > 0) {
            val pct = ((o.price - median) / median * 100).roundToInt()
            h.delta.visibility = View.VISIBLE
            when {
                pct <= -3 -> {
                    h.delta.text = "−${abs(pct)} % vs prix médian"
                    h.delta.setTextColor(ContextCompat.getColor(ctx, R.color.good))
                }
                pct >= 3 -> {
                    h.delta.text = "+$pct % vs prix médian"
                    h.delta.setTextColor(ContextCompat.getColor(ctx, R.color.bad))
                }
                else -> {
                    h.delta.text = "Autour du prix médian"
                    h.delta.setTextColor(ContextCompat.getColor(ctx, R.color.muted))
                }
            }
        } else {
            h.delta.visibility = View.GONE
        }
    }

    private fun showTag(h: VH, text: String, colorRes: Int) {
        h.tag.visibility = View.VISIBLE
        h.tag.text = text
        h.tag.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(h.itemView.context, colorRes))
    }
}
