package com.codingplus.app.workprofile

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.UserManager

data class WorkProfileStatus(
    val thisAppIsProfileOwner: Boolean,
    val runningInsideManagedProfile: Boolean,
    val managedProfileAvailableToThisApp: Boolean,
    val explanation: String
)

object WorkProfileStatusReader {
    fun read(context: Context): WorkProfileStatus {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
        val owner = runCatching { dpm.isProfileOwnerApp(context.packageName) }.getOrDefault(false)
        val managed = runCatching { userManager.isManagedProfile }.getOrDefault(false)
        return WorkProfileStatus(
            thisAppIsProfileOwner = owner,
            runningInsideManagedProfile = managed,
            managedProfileAvailableToThisApp = owner || managed,
            explanation = when {
                owner -> "CODING PLUS is the profile owner in this managed profile."
                managed -> "CODING PLUS is running inside an Android managed profile, but is not its profile owner."
                else -> "No managed-profile privileges are available to this installation. A normal app cannot silently create or control a Work Profile; provisioning requires a compatible Android Enterprise management flow and user/admin consent."
            }
        )
    }
}
