package com.yizhizuo.app

import android.content.Intent
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var repository: ItemRepository
    private lateinit var adapter: ItemAdapter
    private lateinit var emptyView: TextView
    private lateinit var topTitle: TextView
    private lateinit var catBar: LinearLayout

    private var currentKind: String = KIND_TODO
    private var currentFilter: String = ALL_CAT
    private var active: List<ItemEntity> = emptyList()
    private var catPool: List<String> = emptyList()
    private var collectJob: Job? = null
    private var isSettings = false

    private lateinit var homePane: LinearLayout
    private lateinit var settingsPane: ScrollView
    private lateinit var settingsList: LinearLayout

    private var sortMode = false
    private var sortSnapshot: Map<String, Int?> = emptyMap()
    private lateinit var sortBar: LinearLayout

    companion object {
        const val KIND_TODO = "todo"
        const val KIND_NOTE = "note"
        const val KIND_WORK = "work"
        const val ALL_CAT = "__all__"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            repository = ItemRepository(AppDb.get(this).itemDao(), AppDb.get(this).catMetaDao())

            val list = findViewById<RecyclerView>(R.id.list)
            list.layoutManager = LinearLayoutManager(this)
            adapter = ItemAdapter(
                onClick = { openEditor(it.id) },
                onToggleDone = { item, checked ->
                    lifecycleScope.launch { repository.toggleDone(item, checked) }
                },
                onMove = { id, dir -> moveRow(id, dir) }
            )
            list.adapter = adapter

            emptyView = findViewById(R.id.empty_view)
            topTitle = findViewById(R.id.top_title)
            catBar = findViewById(R.id.cat_bar)
            sortBar = findViewById(R.id.sort_bar)
            homePane = findViewById(R.id.home_pane)
            settingsPane = findViewById(R.id.settings_pane)
            settingsList = findViewById(R.id.settings_list)

            buildSettingsRows()

            findViewById<ImageButton>(R.id.btn_add).setOnClickListener {
                startActivity(
                    Intent(this, EditorActivity::class.java)
                        .putExtra(EditorActivity.EXTRA_KIND, currentKind)
                        .putExtra(EditorActivity.EXTRA_CATEGORY, currentFilter)
                )
            }
            findViewById<ImageButton>(R.id.btn_manage).setOnClickListener {
                openCatManager()
            }

            val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
            nav.itemIconTintList = null
            nav.elevation = 0f
            nav.setOnItemSelectedListener { item ->
                if (item.itemId == R.id.nav_settings) {
                    isSettings = true
                    switchPane()
                    return@setOnItemSelectedListener true
                }
                isSettings = false
                resetSort()
                currentKind = when (item.itemId) {
                    R.id.nav_todo -> KIND_TODO
                    R.id.nav_note -> KIND_NOTE
                    R.id.nav_work -> KIND_WORK
                    else -> KIND_TODO
                }
                currentFilter = ALL_CAT
                applyTitle()
                refresh()
                switchPane()
                true
            }

            applyTitle()
            applyNavOrder(nav)
            refresh()
            switchPane()
            checkConsent()
        } catch (t: Throwable) {
            CrashReport.showDialog(this, t)
            val fallback = android.widget.TextView(this).apply {
                text = "启动出错：\n" + android.util.Log.getStackTraceString(t).take(1500)
                setTextIsSelectable(true)
                setPadding(60, 160, 60, 60)
                setTextColor(0xff0d0d0d.toInt())
                textSize = 13f
            }
            setContentView(fallback)
        }
    }

    private fun checkConsent() {
        lifecycleScope.launch {
            if (PrefsStore.hasConsent(this@MainActivity)) return@launch
            AlertDialog.Builder(this@MainActivity)
                .setTitle(R.string.setting_privacy)
                .setMessage(R.string.privacy_summary)
                .setCancelable(false)
                .setPositiveButton(R.string.consent_agree) { _, _ ->
                    lifecycleScope.launch { PrefsStore.setConsentAgreed(this@MainActivity, true) }
                }
                .setNegativeButton(R.string.consent_decline) { _, _ ->
                    Toast.makeText(this@MainActivity, R.string.consent_decline_notice, Toast.LENGTH_SHORT).show()
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            repository.pruneExpiredDone()
            repository.ensurePinnedPerCategory()
        }
        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        val id = if (isSettings) R.id.nav_settings else navItemId(currentKind)
        nav.menu.findItem(id)?.isChecked = true
    }

    private fun switchPane() {
        homePane.visibility = if (isSettings) View.GONE else View.VISIBLE
        settingsPane.visibility = if (isSettings) View.VISIBLE else View.GONE
        val addBtn = findViewById<ImageButton>(R.id.btn_add)
        val manageBtn = findViewById<ImageButton>(R.id.btn_manage)
        if (isSettings) {
            topTitle.setText(R.string.nav_settings)
            addBtn.visibility = View.GONE
            manageBtn.visibility = View.GONE
        } else {
            applyTitle()
            addBtn.visibility = View.VISIBLE
            manageBtn.visibility = View.VISIBLE
        }
    }

    private fun applyTitle() {
        topTitle.setText(
            when (currentKind) {
                KIND_NOTE -> R.string.nav_note
                KIND_WORK -> R.string.nav_work
                else -> R.string.nav_todo
            }
        )
    }

    private fun buildSettingsRows() {
        addLangRow()
        addSettingRow(R.drawable.ic_set_navorder, R.string.setting_navOrder) { showNavOrderPicker() }
        addSettingRow(R.drawable.ic_set_backup, R.string.setting_backup) {
            startActivity(Intent(this, BackupActivity::class.java))
        }
        addSettingRow(R.drawable.ic_set_trash, R.string.setting_trash) {
            startActivity(Intent(this, TrashActivity::class.java))
        }
        addSettingRow(R.drawable.ic_set_sponsor, R.string.setting_sponsor) {
            startActivity(Intent(this, SponsorActivity::class.java))
        }
        addSettingRow(R.drawable.ic_set_privacy, R.string.setting_privacy) {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
        addSettingRow(R.drawable.ic_set_about, R.string.setting_about) {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun addSettingRow(iconRes: Int, labelRes: Int, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = getDrawable(R.drawable.input_box)
            val hPad = dp(16)
            setPadding(hPad, dp(14), hPad, dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            layoutParams = lp
            setOnClickListener { action() }
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply {
                marginEnd = dp(8)
            }
        }
        val label = TextView(this).apply {
            text = getString(labelRes)
            textSize = 14f
            setTextColor(getColor(R.color.text))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val arrow = ImageView(this).apply {
            setImageResource(R.drawable.ic_arrow_down)
            rotation = -90f
            imageTintList = android.content.res.ColorStateList.valueOf(0xffb8b8b8.toInt())
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
        }
        row.addView(icon)
        row.addView(label)
        row.addView(arrow)
        settingsList.addView(row)
    }

    /** 语言行：内嵌三语直选按钮，选中黑底白字。 */
    private fun addLangRow() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = getDrawable(R.drawable.input_box)
            val hPad = dp(16)
            setPadding(hPad, dp(14), hPad, dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = dp(10)
            layoutParams = lp
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_set_language)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(8) }
        }
        val label = TextView(this).apply {
            text = getString(R.string.setting_language)
            textSize = 14f
            setTextColor(getColor(R.color.text))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        top.addView(icon)
        top.addView(label)

        val group = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            val glp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            glp.topMargin = dp(10)
            layoutParams = glp
        }
        val opts = listOf(
            LangPrefs.KEY_ZH to R.string.lang_zh_s,
            LangPrefs.KEY_ZH_TW to R.string.lang_tw_s,
            LangPrefs.KEY_EN to R.string.lang_en
        )
        opts.forEachIndexed { i, (key, res) ->
            val active = LangPrefs.current == key
            val b = TextView(this).apply {
                text = getString(res)
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setTextColor(if (active) getColor(R.color.panel) else getColor(R.color.muted))
                background = getDrawable(if (active) R.drawable.lang_opt_active else R.drawable.lang_opt_inactive)
                setPadding(dp(10), dp(5), dp(10), dp(5))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { if (i > 0) marginStart = dp(6) }
                setOnClickListener {
                    lifecycleScope.launch {
                        PrefsStore.saveLang(this@MainActivity, key)
                        LangPrefs.current = key
                        recreate()
                    }
                }
            }
            group.addView(b)
        }
        root.addView(top)
        root.addView(group)
        settingsList.addView(root)
    }

    private fun showLangPicker() {
        val keys = listOf(LangPrefs.KEY_SYSTEM, LangPrefs.KEY_ZH, LangPrefs.KEY_ZH_TW, LangPrefs.KEY_EN)
        val labels = listOf(
            getString(R.string.lang_system), getString(R.string.lang_zh),
            getString(R.string.lang_zh_tw), getString(R.string.lang_en)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.setting_language)
            .setItems(labels.toTypedArray()) { _, which ->
                val chosen = keys[which]
                lifecycleScope.launch {
                    PrefsStore.saveLang(this@MainActivity, chosen)
                    LangPrefs.current = chosen
                    recreate()
                }
            }
            .show()
    }

    private fun navLabel(key: String): String = when (key) {
        "note" -> getString(R.string.nav_note)
        "work" -> getString(R.string.nav_work)
        else -> getString(R.string.nav_todo)
    }

    private fun showNavOrderPicker() {
        lifecycleScope.launch {
            val keys = PrefsStore.loadNavOrder(this@MainActivity).toMutableList()
            val dialog = android.app.Dialog(this@MainActivity)
            dialog.setContentView(R.layout.nav_order_dialog)
            dialog.setCanceledOnTouchOutside(true)
            dialog.window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT)
                val lp = attributes
                lp.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT
                lp.gravity = android.view.Gravity.BOTTOM
                attributes = lp
            }
            val list = dialog.findViewById<LinearLayout>(R.id.no_list)

            renderNavOrderRows(list, keys)

            dialog.findViewById<ImageButton>(R.id.no_close).setOnClickListener { dialog.dismiss() }
            dialog.findViewById<androidx.appcompat.widget.AppCompatButton>(R.id.no_done).setOnClickListener {
                lifecycleScope.launch {
                    PrefsStore.saveNavOrder(this@MainActivity, keys)
                    applyNavOrder(findViewById(R.id.bottom_nav))
                }
                dialog.dismiss()
            }
            dialog.show()
        }
    }

    private fun renderNavOrderRows(list: LinearLayout, keys: MutableList<String>) {
        list.removeAllViews()
        keys.forEachIndexed { idx, key ->
            val row = LayoutInflater.from(this).inflate(R.layout.nav_order_item, list, false)
            row.findViewById<TextView>(R.id.no_name).text = navLabel(key)
            val up = row.findViewById<ImageButton>(R.id.no_up)
            val down = row.findViewById<ImageButton>(R.id.no_down)
            up.isEnabled = idx > 0
            down.isEnabled = idx < keys.size - 1
            up.alpha = if (idx > 0) 1f else 0.35f
            down.alpha = if (idx < keys.size - 1) 1f else 0.35f
            up.setOnClickListener { moveNavItem(keys, list, idx, -1) }
            down.setOnClickListener { moveNavItem(keys, list, idx, 1) }
            list.addView(row)
        }
    }

    private fun moveNavItem(keys: MutableList<String>, list: LinearLayout, idx: Int, dir: Int) {
        val j = idx + dir
        if (j < 0 || j >= keys.size) return
        val t = keys[idx]; keys[idx] = keys[j]; keys[j] = t
        renderNavOrderRows(list, keys)
    }

    private fun navItemId(key: String): Int = when (key) {
        "note" -> R.id.nav_note
        "work" -> R.id.nav_work
        else -> R.id.nav_todo
    }

    private fun navLabelRes(key: String): Int = when (key) {
        "note" -> R.string.nav_note
        "work" -> R.string.nav_work
        else -> R.string.nav_todo
    }

    private fun navIcon(key: String): Int = when (key) {
        "note" -> R.drawable.ic_tab_notes
        "work" -> R.drawable.ic_tab_work
        else -> R.drawable.ic_tab_home
    }

    private fun applyNavOrder(nav: BottomNavigationView) {
        lifecycleScope.launch {
            val order = PrefsStore.loadNavOrder(this@MainActivity)
            val menu = nav.menu
            menu.clear()
            order.forEachIndexed { idx, key ->
                menu.add(android.view.Menu.NONE, navItemId(key), idx, navLabelRes(key))
                    .setIcon(navIcon(key))
            }
            menu.add(android.view.Menu.NONE, R.id.nav_settings, order.size, R.string.nav_settings)
                .setIcon(R.drawable.ic_tab_settings)
            val selId = if (isSettings) R.id.nav_settings else navItemId(currentKind)
            nav.menu.findItem(selId)?.isChecked = true
        }
    }

    private fun refresh() {
        collectJob?.cancel()
        collectJob = null
        collectJob = lifecycleScope.launch {
            repository.observeActive(currentKind).collectLatest { rows ->
                active = rows
                renderCatBar()
                renderList()
                launch {
                    catPool = repository.orderedCatPool(currentKind)
                    renderCatBar()
                }
            }
        }
    }

    /** 左侧竖向分类栏：首要总览 + 标配/现有分类。 */
    private fun renderCatBar() {
        catBar.removeAllViews()
        val cats = catPool.ifEmpty {
            val preset = ItemRepository.presetCats(currentKind)
            val existing = active.map { it.category }.filter { it.isNotBlank() }.distinct()
            LinkedHashSet<String>().apply { addAll(preset); addAll(existing) }.toList()
        }

        addCatItem(getString(R.string.cat_all), ALL_CAT, currentFilter == ALL_CAT)
        cats.forEach { c ->
            addCatItem(CatLabels.label(this, c), c, currentFilter == c)
        }
    }

    private fun addCatItem(label: String, key: String, selected: Boolean) {
        val view = LayoutInflater.from(this)
            .inflate(R.layout.cat_item, catBar, false)
        val name = view.findViewById<TextView>(R.id.cat_name)
        val icon = view.findViewById<ImageView>(R.id.cat_icon)
        name.text = label
        icon.setImageResource(
            if (key == ALL_CAT) R.drawable.ic_cat_all else CatIcons.res(key)
        )
        if (selected) {
            if (key == ALL_CAT) {
                view.background = getDrawable(R.drawable.cat_item_all_active)
                name.setTextColor(getColor(R.color.panel))
                icon.imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.panel))
            } else {
                view.background = getDrawable(R.drawable.cat_item_active)
                name.setTextColor(getColor(R.color.brand))
                icon.imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.brand))
            }
        } else {
            view.background = null
            name.setTextColor(getColor(R.color.muted))
        }
        view.setOnClickListener {
            resetSort()
            currentFilter = key
            renderCatBar(); renderList()
        }
        catBar.addView(view)
    }

    /** 总览：每分类取排序后首条（且该分类存在未完成）；具体分类：展示该分类全部。 */
    private fun visibleRows(): List<ItemEntity> {
        if (currentFilter != ALL_CAT) {
            return active.filter { it.category == currentFilter }
        }
        val byCat = active.groupBy { it.category.ifBlank { getString(R.string.cat_uncat) } }
        val rows = mutableListOf<ItemEntity>()
        byCat.forEach { (_, arr) ->
            val sorted = arr.sortedWith(Comparator { a, b -> sortCmp(a, b) })
            if (arr.any { !it.done }) rows.add(sorted.first())
        }
        return rows
    }

    private fun renderList() {
        val rows = visibleRows()
        adapter.submit(rows, currentFilter == ALL_CAT, sortMode)
        emptyView.text = if (currentFilter == ALL_CAT) getString(R.string.empty) else getString(R.string.empty_cat)
        emptyView.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        renderSortBar(rows)
    }

    /** 排序栏：仅具体分类可排序；可排序记录多于一条才显示入口。 */
    private fun renderSortBar(rows: List<ItemEntity>) {
        sortBar.removeAllViews()
        if (currentFilter == ALL_CAT) {
            sortBar.visibility = View.GONE
            return
        }
        if (!sortMode) {
            val movable = rows.count { !it.pinned && !it.done }
            if (movable <= 1) {
                sortBar.visibility = View.GONE
                return
            }
            sortBar.visibility = View.VISIBLE
            sortBar.addView(sortEntryButton())
            return
        }
        sortBar.visibility = View.VISIBLE
        sortBar.addView(sortCancelButton())
        sortBar.addView(sortDoneButton())
    }

    private fun sortEntryButton(): TextView {
        val b = TextView(this)
        b.text = getString(R.string.sort_adjust)
        b.textSize = 12f
        b.setTextColor(getColor(R.color.text))
        b.background = getDrawable(R.drawable.btn_sort_entry)
        b.setPadding(dp(10), dp(5), dp(10), dp(5))
        b.setOnClickListener { enterSort() }
        return b
    }

    private fun sortCancelButton(): TextView {
        val b = TextView(this)
        b.text = getString(R.string.sort_cancel)
        b.textSize = 13f
        b.setTextColor(getColor(R.color.text))
        b.background = getDrawable(R.drawable.btn_normal)
        b.setPadding(dp(14), dp(9), dp(14), dp(9))
        b.minHeight = dp(36)
        b.gravity = android.view.Gravity.CENTER
        b.setOnClickListener { cancelSort() }
        return b
    }

    private fun sortDoneButton(): TextView {
        val b = TextView(this)
        b.text = getString(R.string.sort_done)
        b.textSize = 13f
        b.setTextColor(getColor(R.color.panel))
        b.background = getDrawable(R.drawable.btn_primary)
        b.setPadding(dp(14), dp(9), dp(14), dp(9))
        b.minHeight = dp(36)
        b.gravity = android.view.Gravity.CENTER
        b.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(6) }
        b.setOnClickListener { commitSort() }
        return b
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun resetSort() {
        sortMode = false
        sortSnapshot = emptyMap()
    }

    private fun enterSort() {
        sortSnapshot = active.associate { it.id to it.sortOrder }
        sortMode = true
        renderList()
    }

    private fun cancelSort() {
        lifecycleScope.launch {
            repository.restoreOrder(sortSnapshot)
            resetSort()
            refresh()
        }
    }

    private fun commitSort() {
        resetSort()
        renderList()
    }

    private fun moveRow(id: String, dir: Int) {
        val rows = visibleRows()
        val i = rows.indexOfFirst { it.id == id }
        if (i < 0) return
        val item = rows[i]
        if (item.pinned || item.done) return
        val j = i + dir
        if (j < 0 || j >= rows.size) return
        val other = rows[j]
        if (other.pinned || other.done) return
        lifecycleScope.launch {
            repository.swapOrder(item, other)
        }
    }

    private fun openEditor(id: String?) {
        val intent = Intent(this, EditorActivity::class.java).putExtra(EditorActivity.EXTRA_KIND, currentKind)
        if (!id.isNullOrBlank()) intent.putExtra(EditorActivity.EXTRA_ID, id)
        startActivity(intent)
    }

    /** 当前页分类池：标配分类 + 记录中已出现的自定义分类。 */
    private fun catPool(): List<String> {
        val preset = ItemRepository.presetCats(currentKind)
        val existing = active.map { it.category }.filter { it.isNotBlank() }.distinct()
        return LinkedHashSet<String>().apply { addAll(preset); addAll(existing) }.toList()
    }

    private fun openCatManager() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.cat_manager)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            val lp = attributes
            lp.width = android.view.WindowManager.LayoutParams.MATCH_PARENT
            lp.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT
            lp.gravity = android.view.Gravity.BOTTOM
            attributes = lp
        }
        val list = dialog.findViewById<LinearLayout>(R.id.cm_list)
        val input = dialog.findViewById<EditText>(R.id.cm_input)

        dialog.findViewById<ImageButton>(R.id.cm_close).setOnClickListener { dialog.dismiss() }
        dialog.findViewById<Button>(R.id.cm_done).setOnClickListener { dialog.dismiss() }

        val pool = (catPool.ifEmpty { catPool() }).toMutableList()
        var redraw: () -> Unit = {}

        fun moveCat(idx: Int, dir: Int) {
            val j = idx + dir
            if (j < 0 || j >= pool.size) return
            val t = pool[idx]; pool[idx] = pool[j]; pool[j] = t
            redraw()
            lifecycleScope.launch {
                repository.persistCatOrder(currentKind, pool.toList())
                refresh()
            }
        }

        fun renderList() {
            list.removeAllViews()
            pool.forEachIndexed { idx, c ->
                val row = LayoutInflater.from(this)
                    .inflate(R.layout.cm_item, list, false)
                row.findViewById<TextView>(R.id.cm_name).text = CatLabels.label(this, c)
                val up = row.findViewById<ImageButton>(R.id.cm_up)
                val down = row.findViewById<ImageButton>(R.id.cm_down)
                up.isEnabled = idx > 0
                down.isEnabled = idx < pool.size - 1
                up.alpha = if (idx > 0) 1f else 0.35f
                down.alpha = if (idx < pool.size - 1) 1f else 0.35f
                up.setOnClickListener { moveCat(idx, -1) }
                down.setOnClickListener { moveCat(idx, 1) }
                row.findViewById<ImageButton>(R.id.cm_rename).setOnClickListener { renameCat(c) }
                row.findViewById<ImageButton>(R.id.cm_del).setOnClickListener { deleteCat(c, pool.toList()) }
                list.addView(row)
            }
        }
        redraw = { renderList() }

        dialog.findViewById<Button>(R.id.cm_add).setOnClickListener {
            val name = input.text.toString().trim()
            if (name.isBlank()) {
                toast(R.string.toast_name_empty); return@setOnClickListener
            }
            if (pool.any { it == name || CatLabels.label(this, it) == name }) {
                toast(R.string.toast_cat_exists); return@setOnClickListener
            }
            lifecycleScope.launch {
                repository.addCustomCat(currentKind, name)
                input.setText("")
                pool.clear()
                pool.addAll(repository.orderedCatPool(currentKind))
                refresh(); renderList()
            }
        }

        lifecycleScope.launch {
            pool.clear()
            pool.addAll(repository.orderedCatPool(currentKind))
            renderList()
        }
        renderList()
        dialog.show()
    }

    private fun renameCat(from: String) {
        val current = CatLabels.label(this, from)
        val dlg = Dialog(this)
        dlg.setContentView(R.layout.dialog_modal)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0x00000000))
        dlg.window?.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        dlg.window?.attributes?.horizontalMargin = 0.08f
        val title = dlg.findViewById<TextView>(R.id.modal_title)
        val input = dlg.findViewById<EditText>(R.id.modal_input)
        val cancel = dlg.findViewById<Button>(R.id.modal_cancel)
        val ok = dlg.findViewById<Button>(R.id.modal_ok)
        title.setText(R.string.modal_rename_cat)
        input.visibility = View.VISIBLE
        input.setText(current)
        input.setSelection(current.length)
        cancel.setOnClickListener { dlg.dismiss() }
        ok.setOnClickListener {
            val to = input.text.toString().trim()
            if (to.isBlank()) { toast(R.string.toast_name_empty); return@setOnClickListener }
            if (to == from || to == current) { dlg.dismiss(); return@setOnClickListener }
            if (catPool().any { it == to || CatLabels.label(this, it) == to }) {
                toast(R.string.toast_cat_exists); return@setOnClickListener
            }
            lifecycleScope.launch {
                repository.renameCategory(currentKind, from, to)
                repository.renameCatMeta(currentKind, from, to)
                if (currentFilter == from) currentFilter = to
                toast(R.string.toast_renamed)
                refresh()
            }
            dlg.dismiss()
        }
        dlg.show()
    }

    private fun deleteCat(cat: String, cats: List<String>) {
        if (cats.size <= 1) { toast(R.string.toast_one_cat); return }
        val fallback = cats.first { it != cat }
        AlertDialog.Builder(this)
            .setTitle(R.string.modal_del_cat)
            .setMessage(getString(R.string.trash_forever_msg))
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    repository.deleteCategory(currentKind, cat, fallback)
                    repository.deleteCatMeta(currentKind, cat, ItemRepository.presetCats(currentKind))
                    if (currentFilter == cat) currentFilter = ALL_CAT
                    toast(R.string.toast_cat_deleted)
                    refresh()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun toast(res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

    private fun sortCmp(a: ItemEntity, b: ItemEntity): Int {
        if (a.done != b.done) return if (a.done) 1 else -1
        if (a.pinned != b.pinned) return if (b.pinned) 1 else -1
        if (a.sortOrder != b.sortOrder) return a.sortOrder - b.sortOrder
        return a.updatedAt.compareTo(b.updatedAt)
    }
}
