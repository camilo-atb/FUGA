package com.fuga.demofeed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private const val CARD_COUNT = 200

// Neutral generated colors (hue steps), no brand colors.
private fun cardColor(index: Int): Color {
    val palette = listOf(
        Color(0xFFE3EEF7), Color(0xFFE8F3E6), Color(0xFFF6EFDD),
        Color(0xFFEFE6F3), Color(0xFFE4F1F0),
    )
    return palette[index % palette.size]
}

class FeedActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = stringResource(R.string.feed_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(16.dp),
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        ) {
                            items((1..CARD_COUNT).toList()) { n ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(cardColor(n))
                                        .padding(16.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.feed_item_title, n),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFF1B1B1B),
                                    )
                                    Text(
                                        text = stringResource(R.string.feed_item_body, n),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF1B1B1B),
                                        modifier = Modifier.height(64.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}