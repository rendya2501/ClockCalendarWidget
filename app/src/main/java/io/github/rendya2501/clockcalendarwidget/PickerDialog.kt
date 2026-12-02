package io.github.rendya2501.clockcalendarwidget

import android.app.Activity
import android.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowInsets
import android.widget.ArrayAdapter
import android.widget.CheckedTextView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView

/**
 * 選択画面(都市・アプリ共通)の1行。
 * value が null のものは「既定」(都市なら「端末の設定に従う」)。
 * pinned の行は、一覧の外(検索欄の下)に固定して、スクロールや検索で動かないようにする。
 * searchKey は、画面に出ない検索用の文字(英語の都市名やパッケージ名など)。
 */
internal data class PickerItem(
    val value: String?,
    val title: String,
    val searchKey: String = "",
    val pinned: Boolean = false,
)

/**
 * 都市・アプリで共通の選択画面。上に検索欄、その下に固定する行、その下に一覧、下にキャンセルボタン。
 * 選択中の行にはチェックが付く。
 * 固定する行(pinned。「既定」「何もしない」など)は一覧の外に置くので、スクロールしても、検索しても動かない。
 * 検索は、画面に見える名前に含まれる文字で探す。画面に出ないパッケージ名やIDは、3文字以上のときだけ、
 * 名前でヒットしたものの後ろに足す(「q」と打っただけで、名前に関係ないものが出ないように)。
 * @param selected いま選ばれている value(null = 既定)
 */
internal fun Activity.showPicker(
    title: String,
    searchHint: String,
    items: List<PickerItem>,
    selected: String?,
    onPicked: (String?) -> Unit,
) {
    val view = layoutInflater.inflate(R.layout.dialog_zone_picker, null)
    val search = view.requireViewById<EditText>(R.id.picker_search)
    val pinnedGroup = view.requireViewById<LinearLayout>(R.id.picker_pinned_group)
    val pinnedBox = view.requireViewById<LinearLayout>(R.id.picker_pinned)
    val list = view.requireViewById<ListView>(R.id.picker_list)
    search.hint = searchHint
    list.choiceMode = ListView.CHOICE_MODE_SINGLE

    val dialog = AlertDialog.Builder(this)
        .setTitle(title)
        .setView(view)
        .setNegativeButton(android.R.string.cancel, null)
        .create()

    val pinned = items.filter { it.pinned }
    val scrolling = items.filter { !it.pinned }

    val density = resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()
    val pinnedRowHeight = 40   // 固定する行の高さ(dp)。標準の約48dpより細くして、一覧に高さを回す

    // 固定する行
    pinnedGroup.visibility = if (pinned.isEmpty()) View.GONE else View.VISIBLE
    pinned.forEach { item ->
        val row = layoutInflater.inflate(android.R.layout.simple_list_item_checked, pinnedBox, false) as CheckedTextView
        row.text = item.title
        row.isChecked = item.value == selected
        row.minHeight = dp(pinnedRowHeight)
        row.minimumHeight = dp(pinnedRowHeight)
        row.setOnClickListener {
            onPicked(item.value)
            dialog.dismiss()
        }
        pinnedBox.addView(row)
    }

    // キーボードが出ている間は、固定する行を隠して、一覧に高さを回す(隠すのは、検索中は選ばないと割り切っているため)。
    // 一覧の高さは、固定する行があるときは、その分だけ縮める。
    var imeVisible = false
    fun applyLayout() {
        val listHeight = if (imeVisible) 144 else 320 - pinnedRowHeight * pinned.size
        list.layoutParams = list.layoutParams.apply { height = dp(listHeight) }
        pinnedGroup.visibility = if (pinned.isEmpty() || imeVisible) View.GONE else View.VISIBLE
    }
    applyLayout()
    dialog.setOnShowListener {
        val decor = dialog.window?.decorView ?: return@setOnShowListener
        decor.setOnApplyWindowInsetsListener { v, insets ->
            val visible = insets.isVisible(WindowInsets.Type.ime())
            if (visible != imeVisible) {
                imeVisible = visible
                applyLayout()
            }
            v.onApplyWindowInsets(insets)
        }
        decor.requestApplyInsets()
    }

    var shown: List<PickerItem> = scrolling

    fun render(query: String) {
        val q = query.trim().lowercase()
        shown = if (q.isEmpty()) {
            scrolling
        } else {
            val (byName, others) = scrolling.partition { it.title.lowercase().contains(q) }
            byName + if (q.length >= 3) others.filter { it.searchKey.contains(q) } else emptyList()
        }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_checked, shown.map { it.title })
        val checked = shown.indexOfFirst { it.value == selected }
        if (checked >= 0) {
            list.setItemChecked(checked, true)
            list.setSelection(checked)   // 選択中の行が見える位置までスクロール
        }
    }

    render("")
    search.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) = render(s?.toString().orEmpty())
    })
    list.setOnItemClickListener { _, _, position, _ ->
        onPicked(shown[position].value)
        dialog.dismiss()
    }
    dialog.show()
}
