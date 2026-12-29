package com.powerplayx.powertv.ui.screens

/**
 * Lets MainActivity deliver remote keys to the YouTube player even while the
 * WebView owns native focus. The player reports [onKey] only for the keys it
 * consumes (MENU/INFO to enter its toolbar, then D-pad/OK/BACK while active).
 * The guide and other screens keep the normal key path.
 */
internal object PlayerRemoteToolbar {
    @Volatile
    var onKey: ((Int, Int) -> Boolean)? = null
}
