
package com.flashlightfamily

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class FlashlightDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(
        context: Context,
        intent: Intent
    ) {
        super.onEnabled(context, intent)

        Toast.makeText(
            context,
            "FlashlightFamily Device Admin aktif",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisabled(
        context: Context,
        intent: Intent
    ) {
        super.onDisabled(context, intent)

        Toast.makeText(
            context,
            "FlashlightFamily Device Admin nonaktif",
            Toast.LENGTH_SHORT
        ).show()
    }
}
