package com.zjw.sdkdemo.ui.adapter

import android.content.Context
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseExpandableListAdapter
import android.widget.TextView
import androidx.annotation.RequiresApi
import com.zjw.sdkdemo.R
import com.zjw.sdkdemo.utils.FunButton
import com.zjw.sdkdemo.utils.FunButtonIndex

/** 搜索结果项：button 为 null 表示首页功能入口，否则为页内按钮。 */
data class FunItem(val labelRes: Int, val pathResIds: List<Int>, val button: FunButton?)

class MyExpandableAdapter(
    private val context: Context,
    private val groupList: MutableList<Int> = mutableListOf(),
    private var childMap: Map<Int, List<FunItem>>
) : BaseExpandableListAdapter() {

    constructor(context: Context, childMap: Map<Int, List<Int>>) : this(
        context,
        mutableListOf(),
        childMap.mapValues { (_, children) -> children.map { FunItem(it, listOf(it), null) } }
    )

    private val originMap = childMap.toMap()

    init {
        if (groupList.isEmpty()) {
            for ((groupResId) in childMap) {
                groupList.add(groupResId)
            }
        }
    }

    private fun hit(resId: Int?, keyword: String, withEntryName: Boolean = true): Boolean {
        if (resId == null) return false
        if (context.getString(resId).contains(keyword, true)) return true
        return withEntryName && context.resources.getResourceEntryName(resId).contains(keyword, true)
    }

    /** 同时匹配首页入口与页内按钮，按钮结果按页面标题/上下文拼出路径。 */
    fun filter(keyword: String) {
        val k = keyword.trim()
        if (k.isEmpty()) {
            childMap = originMap
        } else {
            val result = mutableMapOf<Int, MutableList<FunItem>>()
            originMap.forEach { (groupResId, items) ->
                val matched = if (hit(groupResId, k)) items else items.filter { hit(it.labelRes, k) }
                if (matched.isNotEmpty()) result.getOrPut(groupResId) { mutableListOf() }.addAll(matched)
            }
            FunButtonIndex.buttons.forEach { button ->
                if (hit(button.labelRes, k) || hit(button.pageRes, k) || hit(button.contextRes, k)) {
                    val path = buildList {
                        add(button.pageRes)
                        button.contextRes?.let { add(it) }
                        add(button.labelRes)
                    }
                    result.getOrPut(button.groupRes) { mutableListOf() }
                        .add(FunItem(button.labelRes, path, button))
                }
            }
            childMap = result
        }
        groupList.apply {
            clear()
            addAll(childMap.keys)
        }
        notifyDataSetChanged()
    }

    override fun getGroupCount(): Int = groupList.size

    override fun getChildrenCount(groupPosition: Int): Int {
        val group = groupList[groupPosition]
        return childMap[group]?.size ?: 0
    }

    override fun getGroup(groupPosition: Int): Int = groupList[groupPosition]

    override fun getChild(groupPosition: Int, childPosition: Int): FunItem {
        val group = groupList[groupPosition]
        return childMap[group]?.get(childPosition)!!
    }

    override fun getGroupId(groupPosition: Int): Long = groupPosition.toLong()

    override fun getChildId(groupPosition: Int, childPosition: Int): Long = childPosition.toLong()

    override fun hasStableIds(): Boolean = true

    @RequiresApi(Build.VERSION_CODES.M)
    override fun getGroupView(groupPosition: Int, isExpanded: Boolean, convertView: View?, parent: ViewGroup): View {
        val groupTextId = getGroup(groupPosition)
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.list_item_group, parent, false)
        val groupTextView = view.findViewById<TextView>(R.id.group_text)
        groupTextView.text = context.getString(groupTextId)

        if (isExpanded) {
            groupTextView.setTextColor(context.getColor(R.color.color_2A2A2C))
        } else {
            groupTextView.setTextColor(context.getColor(R.color.color_888888))
        }

        return view
    }

    override fun getChildView(groupPosition: Int, childPosition: Int, isLastChild: Boolean, convertView: View?, parent: ViewGroup): View {
        val item = getChild(groupPosition, childPosition)
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.list_item_child, parent, false)
        val childTextView = view.findViewById<TextView>(R.id.child_text)
        childTextView.text = if (item.pathResIds.size > 1) {
            item.pathResIds.joinToString(" / ") { context.getString(it) }
        } else {
            context.getString(item.labelRes)
        }
        return view
    }

    override fun isChildSelectable(groupPosition: Int, childPosition: Int): Boolean = true
}
