package com.hendri.callblocker.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Helper around the "call screening" role. On Android 10+ (API 29) an app can only screen
 * calls if the user grants it [RoleManager.ROLE_CALL_SCREENING]; on API 24-28 the system
 * binds to any declared CallScreeningService automatically, so no role request is required.
 */
object CallScreeningRole {

    /** True when the role concept exists on this device (API 29+). */
    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /** True when this app currently holds the call-screening role (or the OS doesn't need it). */
    fun isHeld(context: Context): Boolean {
        if (!isSupported()) return true
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    /** Intent that opens the system dialog asking the user to grant the role. Null if N/A. */
    fun requestIntent(context: Context): Intent? {
        if (!isSupported()) return null
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) return null
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
    }
}
