package app.nightnest

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** Opened by Health Connect to show why the app wants the sleep: the privacy policy, in the browser. */
class HealthPrivacy : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(URL))) }
        finish()
    }

    private companion object {
        const val URL = "https://github.com/bigdevwhale/nightnest/blob/main/PRIVACY.md"
    }
}
