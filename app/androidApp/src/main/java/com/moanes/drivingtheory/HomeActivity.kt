package com.moanes.drivingtheory

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.drivingtheory.platform.AndroidSettingsStore
import com.moanes.drivingtheory.ui.theme.Dimen
import com.moanes.drivingtheory.ui.theme.DrivingTheoryTheme

class HomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = AndroidSettingsStore(this)
        val questionLanguage = settings.questionLanguage()?.code ?: "-"
        val licenseClass = settings.licenseClass() ?: "-"

        setContent {
            DrivingTheoryTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(questionLanguage, licenseClass)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(questionLanguage: String, licenseClass: String) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.home_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimen.screenPaddingCompact)
                .widthIn(max = Dimen.contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(Dimen.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                ) {
                    Text(
                        stringResource(R.string.home_summary, questionLanguage, licenseClass),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}
