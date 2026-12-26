package com.jeepark.onestep.ui.components


import android.R.attr.onClick
import android.R.attr.text
import android.view.View
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults.contentPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.text_Bold_20

@Composable
fun SelectButton(
    leftText: String,
    rightText: String,
    leftOnClick: () -> Unit,
    rightOnClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectedLeft: Boolean = true,

) {
    Row(modifier = modifier.fillMaxWidth().clip(ButtonShape)) {
        Button(
            onClick = leftOnClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 69.dp),
            shape = RectangleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSelectedLeft) PrimaryGreen else SecondaryBackground,
                contentColor = if (isSelectedLeft) Color.White else HeadingText,
            ),
            contentPadding = PaddingValues(10.dp),

        ) {
            Text(
                text = leftText,
                style = text_Bold_20
            )
        }
        Button(
            onClick = rightOnClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 69.dp),
            shape = RectangleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (!isSelectedLeft) PrimaryGreen else SecondaryBackground,
                contentColor = if (!isSelectedLeft) Color.White else HeadingText,
            ),
            contentPadding = PaddingValues(10.dp),
        ) {
            Text(
                text = rightText,
                style = text_Bold_20
            )
        }
    }
}

@Preview
@Composable
private fun PrevSelectButton() {
    var selectedByMe by remember { mutableStateOf(true) }

    SelectButton(
        leftText = "남자",
        rightText = "여자",
        leftOnClick = {selectedByMe = true},
        rightOnClick = {selectedByMe = false},
        isSelectedLeft = selectedByMe
        )
}