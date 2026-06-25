package com.example.aicontactassistant.utils

import android.Manifest
import androidx.compose.runtime.Composable
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.rememberMultiplePermissionsState

object PermissionHelper {
    /**
     * Required runtime permissions.
     * SEND_SMS is intentionally excluded — we use ACTION_SENDTO Intent
     * to open the default SMS app instead of sending directly, which
     * avoids the OS privacy restriction and works without this permission.
     */
    val REQUIRED_PERMISSIONS = listOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.RECORD_AUDIO
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberAppPermissionsState(
    onAllGranted: () -> Unit = {}
): MultiplePermissionsState {
    return rememberMultiplePermissionsState(
        permissions = PermissionHelper.REQUIRED_PERMISSIONS,
        onPermissionsResult = { results ->
            if (results.values.all { it }) onAllGranted()
        }
    )
}
