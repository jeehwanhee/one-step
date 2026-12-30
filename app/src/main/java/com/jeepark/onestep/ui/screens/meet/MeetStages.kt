package com.jeepark.onestep.ui.screens.meet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.domain.rules.MEET_COST
import com.jeepark.onestep.domain.rules.PET_NAME_MAX_LENGTH
import com.jeepark.onestep.domain.rules.limitPetName
import com.jeepark.onestep.domain.rules.pawPrintsNeeded
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.PixelSprite
import com.jeepark.onestep.ui.animal.SpriteImage
import com.jeepark.onestep.ui.components.ActionPillButton
import com.jeepark.onestep.ui.components.BackTitleBar
import com.jeepark.onestep.ui.components.ButtonShape
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PawPrintCount
import com.jeepark.onestep.ui.components.PersonalityBadge
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.park.BushSprite
import com.jeepark.onestep.ui.park.Meadow
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.PrimaryGreenShadow
import com.jeepark.onestep.ui.theme.SecondaryBorder
import kotlinx.coroutines.delay

// 새 친구 만나기 화면의 세 장면.

// ===== 고르기 =====

@Composable
internal fun ReadyContent(pawPrints: Int?, onBack: () -> Unit, onMeet: () -> Unit, onGoToQuest: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BackTitleBar("새 친구 만나기", onBack = onBack) { pawPrints?.let { PawPrintCount(it) } }
        Meadow(Modifier.fillMaxWidth().weight(1f)) {
            StandingSprite(BushSprite, width = BUSH_WIDTH, modifier = Modifier.offset(y = 32.dp))
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(top = 24.dp, bottom = 24.dp)
        ) {
            // 발자국 수를 아직 모르면 자리만 비워 둔다
            Title(pawPrints?.let(::readyTitle).orEmpty())
            LinearProgressIndicator(
                progress = { ((pawPrints ?: 0) / MEET_COST.toFloat()).coerceAtMost(1f) },
                color = PrimaryGreen,
                trackColor = SecondaryBorder,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.height(4.dp))
            ActionPillButton(
                text = "발자국 ${MEET_COST}개로 만나기",
                enabled = pawPrints != null && pawPrintsNeeded(pawPrints) == 0,
                onClick = onMeet,
            )
            SecondaryPillButton(text = "퀘스트 하러 가기", onClick = onGoToQuest, minHeight = 52.dp)
        }
    }
}

// ===== 덤불이 흔들리고 동물이 나옴 =====

/**
 * @param emerging 덤불에서 나올 동물. 아직 정해지지 않았으면 null이고 덤불만 흔들린다.
 * @param onEmerged 동물이 다 나와서 덤불이 사라졌을 때.
 */
@Composable
internal fun BushContent(emerging: Animal?, onSkip: () -> Unit, onEmerged: () -> Unit) {
    val shake by rememberShake()
    val progress = remember { Animatable(0f) }
    val currentOnEmerged by rememberUpdatedState(onEmerged)
    LaunchedEffect(emerging) {
        if (emerging == null) return@LaunchedEffect
        progress.animateTo(1f, tween(EMERGE_MILLIS, easing = FastOutSlowInEasing))
        delay(EMERGED_PAUSE_MILLIS)
        currentOnEmerged()
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "바로 보기",
                onClick = onSkip,
            )
            .padding(top = SCENE_TOP, bottom = 40.dp)
    ) {
        Meadow(Modifier.fillMaxWidth().weight(1f)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val bushBottom = maxHeight / 2 + BUSH_HEIGHT / 2 + 48.dp
                if (emerging != null) {
                    // 이름 짓기 장면에서 서 있을 자리까지 덤불 뒤에서 올라온다
                    val rise = (bushBottom - NAMING_FOOT).coerceAtLeast(24.dp)
                    StandingSprite(
                        sprite = emerging.sprite,
                        width = ANIMAL_SIZE,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = NAMING_FOOT - spriteHeight(emerging.sprite, ANIMAL_SIZE))
                            .graphicsLayer {
                                val size = 0.5f + 0.5f * progress.value
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                scaleX = size
                                scaleY = size
                                translationY = rise.toPx() * (1f - progress.value)
                                alpha = (progress.value * 4f).coerceAtMost(1f)
                            }
                    )
                }
                StandingSprite(
                    sprite = BushSprite,
                    width = BUSH_WIDTH,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = bushBottom - BUSH_HEIGHT)
                        .graphicsLayer { alpha = ((1f - progress.value) * 2f).coerceAtMost(1f) },
                    spriteModifier = Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        rotationZ = shake * (1f - progress.value)
                    }
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 28.dp).graphicsLayer { alpha = 1f - progress.value }
        ) {
            Title("바스락바스락…")
            Text(
                "화면을 누르면 바로 볼 수 있어요",
                fontSize = 13.sp,
                color = MutedText,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/** 바스락거리다 잠깐 멈추기를 되풀이하는 덤불의 기울기(도). */
@Composable
private fun rememberShake(): State<Float> = rememberInfiniteTransition(label = "bush").animateFloat(
    initialValue = 0f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = 800
            -5f at 80 using LinearEasing
            5f at 180 using LinearEasing
            -4f at 280 using LinearEasing
            3f at 380 using LinearEasing
            0f at 460
        },
        repeatMode = RepeatMode.Restart,
    ),
    label = "rustle",
)

// ===== 만나서 이름 짓기 =====

@Composable
internal fun MetContent(met: MeetStage.Met, onDone: (name: String) -> Unit) {
    val animal = met.friend.animal
    var name by rememberSaveable(met.friend.id) { mutableStateOf(met.friend.name) }
    // 뒤로 가도 친구는 이미 만났으므로, 적어 둔 이름을 저장하고 나간다
    BackHandler { onDone(name) }

    Column(Modifier.fillMaxSize().padding(bottom = 24.dp)) {
        Column(Modifier.weight(1f)) {
            // 풀밭은 정해진 높이로 두고, 키보드가 올라와 자리가 모자랄 때만 위쪽 여백과 함께 줄어든다
            Spacer(Modifier.weight(SCENE_TOP.value, fill = false).height(SCENE_TOP))
            Meadow(Modifier.fillMaxWidth().weight(NAMING_SCENE_HEIGHT.value, fill = false).height(NAMING_SCENE_HEIGHT)) {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    // 키보드가 올라와 자리가 좁아지면 동물도 작아진다
                    val animalSize = min(ANIMAL_SIZE, maxHeight * 0.5f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = maxHeight * NAMING_FOOT_GAP)
                    ) {
                        FlatCard(cornerRadius = 14.dp) {
                            Text(
                                "\"${met.friend.personality.messages.first()}\"",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = HeadingText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                        StandingSprite(animal.sprite, width = animalSize)
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        metBadge(animal.name, met.ordinal),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .background(if (met.ordinal <= 1) AmberText else MutedText, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                    PersonalityBadge(met.friend.personality)
                }
                Title(metTitle(animal.name, met.ordinal), Modifier.padding(top = 6.dp), fontSize = 22)
            }
            NameField(name, onNameChange = { name = limitPetName(it) })
        }
        Spacer(Modifier.height(24.dp))
        PrimaryPillButton(text = "앞으로 잘 부탁해!", onClick = { onDone(name) }, minHeight = 52.dp)
    }
}

@Composable
private fun NameField(name: String, onNameChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("이름을 지어 주세요", fontSize = 13.sp, color = MutedText, modifier = Modifier.padding(start = 4.dp))
        BasicTextField(
            value = name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 17.sp, color = HeadingText),
            cursorBrush = SolidColor(PrimaryGreen),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            decorationBox = { input ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CreamSurface, ButtonShape)
                        .border(2.dp, PrimaryGreen, ButtonShape)
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    Box(Modifier.weight(1f)) { input() }
                    Text("${name.length} / $PET_NAME_MAX_LENGTH", fontSize = 12.sp, color = MutedText)
                }
            }
        )
    }
}

// ===== 함께 쓰는 것 =====

@Composable
private fun Title(text: String, modifier: Modifier = Modifier, fontSize: Int = 17) = Text(
    text,
    fontSize = fontSize.sp,
    fontWeight = FontWeight.Bold,
    color = HeadingText,
    textAlign = TextAlign.Center,
    modifier = modifier.fillMaxWidth()
)

/** 긴 쪽이 [width]가 되게 그렸을 때 [sprite]의 높이. */
private fun spriteHeight(sprite: PixelSprite, width: Dp): Dp = width / maxOf(sprite.width, sprite.height) * sprite.height

/** 발밑에 그림자를 깔고 [sprite]를 세운다. 그림 아래쪽의 빈 줄은 빼고 발을 그림자에 맞춘다. */
@Composable
private fun StandingSprite(
    sprite: PixelSprite,
    width: Dp,
    modifier: Modifier = Modifier,
    spriteModifier: Modifier = Modifier,
) {
    val cell = width / maxOf(sprite.width, sprite.height)
    val emptyBelow = cell * (sprite.height - sprite.footRow)
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.offset(y = SHADOW_HEIGHT / 2 - emptyBelow).size(cell * sprite.width * 0.9f, SHADOW_HEIGHT)) {
            drawOval(PrimaryGreenShadow.copy(alpha = 0.35f))
        }
        SpriteImage(sprite, spriteModifier.size(cell * sprite.width, cell * sprite.height))
    }
}

private val BUSH_WIDTH = 240.dp
private val BUSH_HEIGHT = spriteHeight(BushSprite, BUSH_WIDTH)
private val ANIMAL_SIZE = 160.dp

/** 풀밭이 시작하는 높이. 제목 줄이 없는 장면도 있는 장면과 같은 곳에서 시작한다. */
private val SCENE_TOP = 76.dp
private val NAMING_SCENE_HEIGHT = 360.dp
private const val NAMING_FOOT_GAP = 0.08f

/** 이름 짓기 장면에서 동물 그림의 아래 끝이 놓이는, 풀밭 위쪽에서 잰 높이. */
private val NAMING_FOOT = NAMING_SCENE_HEIGHT * (1f - NAMING_FOOT_GAP)

private const val EMERGE_MILLIS = 1300
private const val EMERGED_PAUSE_MILLIS = 350L
private val SHADOW_HEIGHT = 16.dp
