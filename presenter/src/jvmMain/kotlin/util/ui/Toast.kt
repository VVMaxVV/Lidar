package util.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import viewModel.Message

private const val MIN_DURATION_MS = 2_000L
private const val MAX_DURATION_MS = 15_000L

// About 17 characters a second, a calm reading speed
private const val MS_PER_CHARACTER = 60L

/** How long a message stays: the longer it is, the more time it takes to read. */
internal fun toastDurationMs(text: String): Long =
    (text.length * MS_PER_CHARACTER).coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

@Composable
internal fun Toast(message: Message?) {
    var visible by remember { mutableStateOf<Message?>(null) }
    LaunchedEffect(message?.id) {
        visible = message
        message?.let { delay(toastDurationMs(it.text)) }
        visible = null
    }
    visible?.let {
        Text(
            text = it.text,
            color = Color.Black,
            modifier = Modifier
                .padding(16.dp)
                // Grows with the text when it wraps
                .heightIn(min = 48.dp)
                .background(Color(0xFFD7D7D7), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}
