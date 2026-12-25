package util.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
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

private const val TOAST_DURATION_MS = 2000L

@Composable
internal fun Toast(message: Message?) {
    var visible by remember { mutableStateOf<Message?>(null) }
    LaunchedEffect(message?.id) {
        visible = message
        delay(TOAST_DURATION_MS)
        visible = null
    }
    visible?.let {
        Text(
            text = it.text,
            color = Color.Black,
            modifier = Modifier
                .padding(16.dp)
                .height(48.dp)
                .background(Color(0xFFD7D7D7), RoundedCornerShape(50))
                .padding(16.dp),
        )
    }
}
