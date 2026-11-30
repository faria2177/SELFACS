/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.activities.editor

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentContainerView
import com.google.android.material.color.MaterialColors
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.tom.rv2ide.R
import com.tom.rv2ide.fragments.sidebar.ArtificialFragment
import kotlin.math.abs

/**
 * SELFACS: the AI agent as a floating, draggable button over the editor. Tap opens the AI panel
 * at the bottom (code stays visible above); drag moves the button anywhere (position is kept).
 * Hiding the panel keeps the fragment alive, so a running AI request is not interrupted.
 *
 * Deliberately simple: plain views on top of the editor (no BottomSheetBehavior / anchors, which
 * clash with the editor's own build-output sheet).
 */
class EditorAiDock(
    private val activity: AppCompatActivity,
    private val container: ViewGroup,
    @Suppress("unused") private val anchorId: Int = 0,
) {
  private val dp = activity.resources.displayMetrics.density
  private val prefs = activity.getSharedPreferences("selfacs_ai_dock", Context.MODE_PRIVATE)
  private lateinit var panel: LinearLayout
  private lateinit var fab: FloatingActionButton
  private lateinit var sizeButton: ImageButton
  private var tall = false

  private val back = object : OnBackPressedCallback(false) {
    override fun handleOnBackPressed() = hide()
  }

  fun install() {
    if (container.findViewById<View>(R.id.selfacs_ai_dock_sheet) != null) return
    val surface = MaterialColors.getColor(container, com.google.android.material.R.attr.colorSurface)
    val onSurface = MaterialColors.getColor(container, com.google.android.material.R.attr.colorOnSurface)
    val outline = MaterialColors.getColor(container, com.google.android.material.R.attr.colorOutline)

    // ---- Panel (hidden until the button is tapped) ----
    panel = LinearLayout(activity).apply {
      id = R.id.selfacs_ai_dock_sheet
      orientation = LinearLayout.VERTICAL
      visibility = View.GONE
      translationZ = 40 * dp
      isClickable = true // keep touches away from the editor below
      isFocusable = true
      background = GradientDrawable().apply {
        setColor(surface)
        val r = 24 * dp
        cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        setStroke((1 * dp).toInt(), outline)
      }
    }
    val header = LinearLayout(activity).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding((16 * dp).toInt(), (4 * dp).toInt(), (4 * dp).toInt(), 0)
    }
    header.addView(TextView(activity).apply {
      text = "AI Agent"
      textSize = 16f
      setTextColor(onSurface)
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    sizeButton = iconButton(android.R.drawable.arrow_up_float, "Larger / smaller", onSurface) { toggleSize() }
    header.addView(sizeButton)
    header.addView(iconButton(android.R.drawable.ic_menu_close_clear_cancel, "Close", onSurface) { hide() })
    panel.addView(header)
    panel.addView(FragmentContainerView(activity).apply { id = R.id.selfacs_ai_dock_container },
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    container.addView(panel, panelParams())

    // ---- Floating, draggable button ----
    fab = FloatingActionButton(activity).apply {
      setImageResource(R.drawable.ic_ai_agent)
      contentDescription = "AI Agent"
      translationZ = 48 * dp
    }
    val m = (16 * dp).toInt()
    container.addView(fab, frameLikeParams(Gravity.BOTTOM or Gravity.END).apply {
      setMargins(m, m, m, (96 * dp).toInt()) // default: above the build-status bar, bottom-right
    })
    restorePosition()
    enableDragAndTap()

    activity.onBackPressedDispatcher.addCallback(activity, back)
  }

  // CoordinatorLayout/FrameLayout both understand a gravity-based MarginLayoutParams subclass.
  private fun frameLikeParams(gravity: Int): ViewGroup.MarginLayoutParams =
      if (container is androidx.coordinatorlayout.widget.CoordinatorLayout) {
        androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { this.gravity = gravity }
      } else {
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, gravity)
      }

  private fun panelParams(): ViewGroup.LayoutParams =
      frameLikeParams(Gravity.BOTTOM).apply {
        width = ViewGroup.LayoutParams.MATCH_PARENT
        height = panelHeight()
      }

  private fun panelHeight(): Int =
      (activity.resources.displayMetrics.heightPixels * if (tall) 0.9f else 0.6f).toInt()

  @SuppressLint("ClickableViewAccessibility")
  private fun enableDragAndTap() {
    val slop = ViewConfiguration.get(activity).scaledTouchSlop
    var downX = 0f
    var downY = 0f
    var startTx = 0f
    var startTy = 0f
    var dragging = false
    fab.setOnTouchListener { v, e ->
      when (e.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          downX = e.rawX; downY = e.rawY
          startTx = v.translationX; startTy = v.translationY
          dragging = false
          v.isPressed = true
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = e.rawX - downX
          val dy = e.rawY - downY
          if (!dragging && (abs(dx) > slop || abs(dy) > slop)) dragging = true
          if (dragging) {
            v.translationX = startTx + dx
            v.translationY = startTy + dy
            clampIntoParent(v)
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          v.isPressed = false
          if (dragging) savePosition() else { v.performClick(); show() }
          true
        }
        MotionEvent.ACTION_CANCEL -> { v.isPressed = false; if (dragging) savePosition(); true }
        else -> false
      }
    }
  }

  /** Keeps the whole button on screen. */
  private fun clampIntoParent(v: View) {
    val parentW = container.width.toFloat()
    val parentH = container.height.toFloat()
    if (parentW <= 0 || parentH <= 0) return
    val left = v.left + v.translationX
    val top = v.top + v.translationY
    if (left < 0) v.translationX -= left
    if (top < 0) v.translationY -= top
    val right = v.left + v.translationX + v.width
    val bottom = v.top + v.translationY + v.height
    if (right > parentW) v.translationX -= right - parentW
    if (bottom > parentH) v.translationY -= bottom - parentH
  }

  private fun savePosition() {
    prefs.edit().putFloat("tx", fab.translationX).putFloat("ty", fab.translationY).apply()
  }

  private fun restorePosition() {
    fab.translationX = prefs.getFloat("tx", 0f)
    fab.translationY = prefs.getFloat("ty", 0f)
    // After layout, make sure a position saved on a bigger/rotated screen is still visible.
    fab.post { clampIntoParent(fab) }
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

  private fun toggleSize() {
    tall = !tall
    panel.layoutParams = panel.layoutParams.apply { height = panelHeight() }
    sizeButton.setImageResource(if (tall) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float)
  }

  fun show() {
    try {
      val fm = activity.supportFragmentManager
      if (fm.findFragmentByTag(TAG) == null) {
        fm.beginTransaction().replace(R.id.selfacs_ai_dock_container, ArtificialFragment(), TAG).commitNowAllowingStateLoss()
      }
      panel.visibility = View.VISIBLE
      panel.bringToFront()
      panel.translationY = panelHeight().toFloat()
      panel.animate().translationY(0f).setDuration(200).start()
      fab.visibility = View.GONE
      back.isEnabled = true
    } catch (e: Exception) {
      Log.e("EditorAiDock", "Could not open the AI panel", e)
      Toast.makeText(activity, "AI panel could not open: ${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
    }
  }

  fun hide() {
    back.isEnabled = false
    panel.animate().translationY(panel.height.toFloat()).setDuration(180).withEndAction {
      panel.visibility = View.GONE
      fab.visibility = View.VISIBLE
      fab.bringToFront()
    }.start()
    activity.currentFocus?.let { v ->
      (activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
          ?.hideSoftInputFromWindow(v.windowToken, 0)
    }
  }

  companion object {
    private const val TAG = "selfacs_ai_dock"
  }
}
