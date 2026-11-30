/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.activities.editor

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.fragment.app.FragmentContainerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.color.MaterialColors
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.tom.rv2ide.R
import com.tom.rv2ide.fragments.sidebar.ArtificialFragment

/**
 * SELFACS: the AI agent as a floating button at the bottom-right of the editor. Tapping it slides
 * the AI panel up over the lower part of the editor, so code stays visible above while typing.
 * Hiding the panel keeps the fragment alive, so a running AI request is not interrupted.
 */
class EditorAiDock(
    private val activity: AppCompatActivity,
    private val container: CoordinatorLayout,
    private val anchorId: Int,
) {
  private val dp = activity.resources.displayMetrics.density
  private lateinit var sheet: LinearLayout
  private lateinit var behavior: BottomSheetBehavior<LinearLayout>
  private lateinit var fab: FloatingActionButton
  private var tall = false
  private lateinit var sizeButton: ImageButton

  private val back = object : OnBackPressedCallback(false) {
    override fun handleOnBackPressed() = hide()
  }

  fun install() {
    if (container.findViewById<View>(R.id.selfacs_ai_dock_sheet) != null) return
    val surface = MaterialColors.getColor(container, com.google.android.material.R.attr.colorSurface)
    val onSurface = MaterialColors.getColor(container, com.google.android.material.R.attr.colorOnSurface)
    val outline = MaterialColors.getColor(container, com.google.android.material.R.attr.colorOutline)

    sheet = LinearLayout(activity).apply {
      id = R.id.selfacs_ai_dock_sheet
      orientation = LinearLayout.VERTICAL
      elevation = 16 * dp
      isClickable = true // do not pass touches to the editor below
      background = GradientDrawable().apply {
        setColor(surface)
        val r = 24 * dp
        cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
      }
    }

    // Header: handle, title, size toggle, close
    val header = LinearLayout(activity).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding((16 * dp).toInt(), (6 * dp).toInt(), (6 * dp).toInt(), 0)
    }
    header.addView(TextView(activity).apply {
      text = "AI Agent"
      textSize = 16f
      setTextColor(onSurface)
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    sizeButton = iconButton(android.R.drawable.arrow_up_float, "Larger / smaller", onSurface) { toggleSize() }
    header.addView(sizeButton)
    header.addView(iconButton(android.R.drawable.ic_menu_close_clear_cancel, "Close", onSurface) { hide() })

    val handle = View(activity).apply {
      background = GradientDrawable().apply { setColor(outline); cornerRadius = 2 * dp }
    }
    sheet.addView(FrameLayout(activity).apply {
      addView(handle, FrameLayout.LayoutParams((32 * dp).toInt(), (4 * dp).toInt(), Gravity.CENTER_HORIZONTAL).apply {
        topMargin = (8 * dp).toInt()
      })
    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (14 * dp).toInt()))
    sheet.addView(header)

    sheet.addView(FragmentContainerView(activity).apply { id = R.id.selfacs_ai_dock_container },
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

    container.addView(sheet, CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, sheetHeight()).apply {
      behavior = BottomSheetBehavior<LinearLayout>()
    })
    behavior = BottomSheetBehavior.from(sheet).apply {
      isHideable = true
      skipCollapsed = true
      isDraggable = false // chat content scrolls; close with the header button or Back
      state = BottomSheetBehavior.STATE_HIDDEN
      addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
        override fun onStateChanged(bottomSheet: View, newState: Int) {
          val open = newState != BottomSheetBehavior.STATE_HIDDEN
          back.isEnabled = open
          if (open) fab.hide() else fab.show()
        }
        override fun onSlide(bottomSheet: View, slideOffset: Float) = Unit
      })
    }

    fab = FloatingActionButton(activity).apply {
      setImageResource(R.drawable.ic_ai_agent)
      contentDescription = "AI Agent"
      setOnClickListener { show() }
    }
    container.addView(fab, CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
      anchorId = this@EditorAiDock.anchorId
      // Anchor point = top-end corner of the build sheet; the FAB sits above it and to its left.
      anchorGravity = Gravity.TOP or Gravity.END
      gravity = Gravity.TOP or Gravity.START
      val m = (16 * dp).toInt()
      setMargins(0, 0, m, m)
    })

    activity.onBackPressedDispatcher.addCallback(activity, back)
  }

  private fun iconButton(icon: Int, label: String, tint: Int, onClick: () -> Unit) =
      ImageButton(activity).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(tint)
        contentDescription = label
        background = null
        setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
        setOnClickListener { onClick() }
      }

  private fun sheetHeight(): Int =
      (activity.resources.displayMetrics.heightPixels * if (tall) 0.9f else 0.6f).toInt()

  private fun toggleSize() {
    tall = !tall
    sheet.layoutParams = sheet.layoutParams.apply { height = sheetHeight() }
    sizeButton.setImageResource(if (tall) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float)
  }

  fun show() {
    val fm = activity.supportFragmentManager
    if (fm.findFragmentByTag(TAG) == null) {
      fm.beginTransaction().replace(R.id.selfacs_ai_dock_container, ArtificialFragment(), TAG).commitNow()
    }
    behavior.state = BottomSheetBehavior.STATE_EXPANDED
  }

  fun hide() {
    behavior.state = BottomSheetBehavior.STATE_HIDDEN
    activity.currentFocus?.let { v ->
      (activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)
          ?.hideSoftInputFromWindow(v.windowToken, 0)
    }
  }

  companion object {
    private const val TAG = "selfacs_ai_dock"
  }
}
