package com.firatnexus.vitrin

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.firatnexus.vitrin.ui.VitrinRoot
import com.firatnexus.vitrin.work.Notifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val openRepo = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as VitrinApp).container
        handle(intent)
        setContent {
            VitrinRoot(container, openRepo) { openRepo.value = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        // Installed versions can change outside Vitrin (uninstall, manual install).
        val c = (application as VitrinApp).container
        lifecycleScope.launch { c.catalog.refreshInstalled() }
    }

    private fun handle(intent: Intent?) {
        intent?.getStringExtra(Notifications.EXTRA_OPEN_REPO)?.let { openRepo.value = it }
        intent?.removeExtra(Notifications.EXTRA_OPEN_REPO)
    }
}
