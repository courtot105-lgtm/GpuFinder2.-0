package com.example.gpufinder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private var allOffers = listOf<Offer>()
    private val checked = BooleanArray(Stores.all.size) { true }
    private var ascending = true
    private var brand: Brand? = null
    private var searched = false

    private val adapter = OfferAdapter { offer ->
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(offer.url)))
    }

    private lateinit var queryInput: TextInputEditText
    private lateinit var maxInput: TextInputEditText
    private lateinit var searchBtn: MaterialButton
    private lateinit var progress: LinearProgressIndicator
    private lateinit var status: TextView
    private lateinit var emptyState: LinearLayout
    private lateinit var emptyTitle: TextView
    private lateinit var emptyHint: TextView
    private lateinit var sortChip: Chip

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        queryInput = findViewById(R.id.queryInput)
        maxInput = findViewById(R.id.maxInput)
        searchBtn = findViewById(R.id.searchBtn)
        progress = findViewById(R.id.progress)
        status = findViewById(R.id.status)
        emptyState = findViewById(R.id.emptyState)
        emptyTitle = findViewById(R.id.emptyTitle)
        emptyHint = findViewById(R.id.emptyHint)
        sortChip = findViewById(R.id.sortChip)

        findViewById<RecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        queryInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { search(); true } else false
        }
        searchBtn.setOnClickListener { search() }
        findViewById<MaterialButton>(R.id.storesBtn).setOnClickListener { pickStores() }

        findViewById<ChipGroup>(R.id.brandGroup).setOnCheckedStateChangeListener { _, ids ->
            brand = when (ids.firstOrNull()) {
                R.id.chipNvidia -> Brand.NVIDIA
                R.id.chipAmd -> Brand.AMD
                R.id.chipIntel -> Brand.INTEL
                else -> null
            }
            render()
        }

        sortChip.setOnClickListener {
            ascending = !ascending
            sortChip.text = if (ascending) "Prix ↑" else "Prix ↓"
            render()
        }

        val suggestions = findViewById<ChipGroup>(R.id.suggestions)
        listOf("RTX 5090", "RTX 5080", "RTX 5070", "RTX 4060", "RX 9070", "RX 7800 XT", "Arc B580").forEach { name ->
            suggestions.addView(Chip(this).apply {
                text = name
                setOnClickListener { queryInput.setText(name); search() }
            })
        }
    }

    private fun pickStores() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Boutiques à interroger")
            .setMultiChoiceItems(Stores.all.map { it.name }.toTypedArray(), checked) { _, i, c -> checked[i] = c }
            .setPositiveButton("OK", null)
            .show()
    }

    private fun search() {
        val q = queryInput.text?.toString()?.trim().orEmpty()
        if (q.isEmpty()) { queryInput.error = "Entre un modèle"; return }
        val max = maxInput.text?.toString()?.toDoubleOrNull() ?: Double.MAX_VALUE
        val active = Stores.all.filterIndexed { i, _ -> checked[i] }
        if (active.isEmpty()) { showStatus("Choisis au moins une boutique.", R.color.warn); return }

        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(queryInput.windowToken, 0)

        searched = true
        searchBtn.isEnabled = false
        progress.visibility = View.VISIBLE
        showStatus("Recherche sur ${active.size} boutiques…", R.color.muted)
        allOffers = emptyList(); render()
        emptyState.visibility = View.GONE

        Thread {
            val pool = Executors.newFixedThreadPool(active.size)
            val futures = active.map { s ->
                pool.submit<Pair<Store, Result<List<Offer>>>> { s to runCatching { Scraper.search(s, q) } }
            }
            val found = mutableListOf<Offer>()
            val failed = mutableListOf<String>()
            for (f in futures) {
                val (store, res) = f.get()
                res.onSuccess { found.addAll(it) }.onFailure { failed.add(store.name) }
            }
            pool.shutdown()
            val result = found.filter { it.price <= max }.distinctBy { it.url }

            runOnUiThread {
                allOffers = result
                render()
                progress.visibility = View.INVISIBLE
                searchBtn.isEnabled = true
                val ok = active.size - failed.size
                val msg = "${result.size} offres · $ok/${active.size} boutiques" +
                    if (failed.isNotEmpty()) "\nInjoignables : ${failed.joinToString()}" else ""
                showStatus(msg, if (failed.isEmpty()) R.color.muted else R.color.warn)
            }
        }.start()
    }

    private fun render() {
        val filtered = allOffers.filter { brand == null || it.brand == brand }
        adapter.submit(if (ascending) filtered.sortedBy { it.price } else filtered.sortedByDescending { it.price })

        val empty = filtered.isEmpty() && progress.visibility != View.VISIBLE
        emptyState.visibility = if (empty) View.VISIBLE else View.GONE
        if (empty && searched) {
            emptyTitle.text = "Aucune offre trouvée"
            emptyHint.text = "Essaie un autre modèle, retire le filtre de marque ou vérifie les boutiques."
        }
    }

    private fun showStatus(text: String, colorRes: Int) {
        status.visibility = View.VISIBLE
        status.text = text
        status.setTextColor(ContextCompat.getColor(this, colorRes))
    }
}
