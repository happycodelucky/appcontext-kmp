/*
 * appcontext — Android sample entry point.
 *
 * Demonstrates zero-boilerplate AppContext capture via AppContextInitializer
 * and opt-in resumed-Activity tracking via ActivityTracker.
 */
package com.happycodelucky.appcontext.example.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happycodelucky.appcontext.ActivityTracker
import com.happycodelucky.appcontext.AppContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityTracker.start()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContextSampleScreen()
                }
            }
        }
    }
}

@Composable
private fun AppContextSampleScreen() {
    val currentActivity by ActivityTracker.currentActivity.collectAsStateWithLifecycle()
    var tracking by remember { mutableStateOf(ActivityTracker.isStarted) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "AppContext initialized: ${AppContext.isInitialized}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Package: ${AppContext.contextOrNull?.packageName ?: "n/a"}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Current Activity: ${currentActivity?.javaClass?.simpleName ?: "none"}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(
            onClick = {
                if (tracking) {
                    ActivityTracker.stop()
                } else {
                    ActivityTracker.start()
                }
                tracking = ActivityTracker.isStarted
            },
        ) {
            Text(if (tracking) "Stop ActivityTracker" else "Start ActivityTracker")
        }
    }
}
