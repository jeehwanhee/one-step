package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBorder
import com.jeepark.onestep.ui.theme.WarningText

/**
 * 둥근 입력칸. 쓰는 중이면 테두리가 초록이 된다.
 * @param isDigit 숫자만 받는다.
 * @param unit 오른쪽 끝에 보여 줄 단위("번", "살" 등).
 * @param isError 쓸 수 없는 내용이면 테두리를 붉게 한다.
 */
@Composable
fun TextInput(
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
    placeholder: String,
    text: String = "",
    isDigit: Boolean = false,
    unit: String = "",
    isError: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor = when {
        isError -> WarningText
        isFocused -> PrimaryGreen
        else -> SecondaryBorder
    }
    BasicTextField(
        value = text,
        onValueChange = { newValue -> if (!isDigit || newValue.all { it.isDigit() }) onValueChange(newValue) },
        singleLine = true,
        textStyle = TextStyle(fontSize = 17.sp, color = HeadingText),
        cursorBrush = SolidColor(PrimaryGreen),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDigit) KeyboardType.Number else KeyboardType.Text,
            imeAction = ImeAction.Done
        ),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { input ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .background(CreamSurface, ButtonShape)
                    .border(2.dp, borderColor, ButtonShape)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) Text(placeholder, fontSize = 17.sp, color = MutedText.copy(alpha = 0.6f))
                    input()
                }
                if (unit.isNotEmpty()) {
                    Text(unit, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MutedText)
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewUnderlineTextField() {
    var text by remember { mutableStateOf("") }
    TextInput(
        text = text,
        onValueChange = { text = it },
        placeholder = "이름을 입력하세요"
    )
}