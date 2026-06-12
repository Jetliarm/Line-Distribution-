package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A toggle button that shows active/inactive state with highlight color styling.
 */
@Composable
fun ToggleButton(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) highlightColor else Color(0xFF222222),
            contentColor = if (isActive) Color.Black else Color.White
        ),
        modifier = modifier
    ) {
        Text(label, fontSize = 8.sp)
    }
}

/**
 * A row of two option buttons representing a binary choice (e.g., dynamic/static).
 */
@Composable
fun OptionButtonRow(
    label: String,
    option1Id: String,
    option1Label: String,
    option2Id: String,
    option2Label: String,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(label, color = Color.Gray, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { onOptionSelected(option1Id) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedOption == option1Id) highlightColor else Color(0xFF222222),
                    contentColor = if (selectedOption == option1Id) Color.Black else Color.White
                )
            ) {
                Text(option1Label, fontSize = 8.sp)
            }
            Button(
                onClick = { onOptionSelected(option2Id) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedOption == option2Id) highlightColor else Color(0xFF222222),
                    contentColor = if (selectedOption == option2Id) Color.Black else Color.White
                )
            ) {
                Text(option2Label, fontSize = 8.sp)
            }
        }
    }
}

/**
 * A labeled slider with a header showing the current value.
 */
@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, color = Color.Gray, fontSize = 8.sp)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = highlightColor)
        )
    }
}

/**
 * A toolbar-style icon button with consistent dark background and border styling.
 */
@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .background(Color(0xFF1A1A1A), RoundedCornerShape(4.dp))
            .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
            .size(36.dp)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}
