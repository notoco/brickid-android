package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.BuildConfig
import com.tomasz.brickscanner.R

private data class AboutLink(val label: String, val url: String)

private val ABOUT_LINKS = listOf(
    AboutLink("Brickognize", "https://brickognize.com"),
    AboutLink("BrickLink", "https://www.bricklink.com"),
    AboutLink("BrickOwl", "https://www.brickowl.com"),
    AboutLink("LEGO", "https://www.lego.com"),
    AboutLink("Rebrickable", "https://rebrickable.com"),
    AboutLink("BrickInstructions", "https://lego.brickinstructions.com"),
    AboutLink("Brickset", "https://brickset.com"),
    AboutLink("ToysPeriod", "https://www.toysperiod.com"),
    AboutLink("Let's Build It Again", "https://letsbuilditagain.com"),
    AboutLink("Peeron", "http://www.peeron.com"),
    AboutLink("WorldBricks", "https://www.worldbricks.com")
)

@Composable
fun AboutScreen(onOpenLink: (title: String, url: String, setId: String?) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.about_author, "notoco"))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        Text(stringResource(R.string.about_credit_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.about_credit_body))

        Spacer(Modifier.height(24.dp))

        Text(stringResource(R.string.about_disclaimer_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.about_disclaimer_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.about_lego_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        Text(stringResource(R.string.about_links_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ABOUT_LINKS.forEach { link ->
            Text(
                text = link.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLink(link.label, link.url, null) }
                    .padding(vertical = 10.dp)
            )
        }
    }
}
