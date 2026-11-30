/*
 *  This file is part of SELFACS (derived from Android Code Studio / AndroidIDE).
 *  SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.tom.rv2ide.artificial.agentic

/**
 * One-shot "fix the failed build with AI" request from the editor (build-failed snackbar) to the
 * AI chat shown in the editor's AI panel. Main thread only.
 */
object AiFixRequests {
  private var pending = false
  private var listener: (() -> Unit)? = null

  fun request() {
    pending = true
    listener?.invoke()
  }

  /** Returns true once per request. */
  fun consume(): Boolean = pending.also { pending = false }

  fun register(l: () -> Unit) { listener = l }

  fun unregister(l: () -> Unit) { if (listener === l) listener = null }
}
