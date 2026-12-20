package com.celestiasora.vivian.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

// Exact vector silhouettes from Lucide v1.67.0. See res/raw/lucide_license.txt.
private const val bubble = "M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719"
private const val heart = "M7.828 13.07A3 3 0 0 1 12 8.764a3 3 0 0 1 5.004 2.224 3 3 0 0 1-.832 2.083l-3.447 3.62a1 1 0 0 1-1.45-.001z"
private val primaryScreens = listOf(Screen.CHAT, Screen.COMPANION, Screen.MENU)

@Composable
internal fun VivianParityRail(active: Screen, theme: ThemeMode, navigate: (Screen) -> Unit) {
    val index = when (active) {
        Screen.CHAT -> 0
        Screen.COMPANION -> 1
        else -> 2
    }
    val dark = theme == ThemeMode.DARK || theme == ThemeMode.SYSTEM && isSystemInDarkTheme()
    val page = if (dark) Color(0xFF19191B) else Color(0xFFFFF6FA)
    val tint = if (dark) Color(0xFFF5C4DC) else Color(0xFFA33567)
    val subdued = if (dark) Color(0xFFE0CED7) else Color(0xFF57394A)
    val selectedBackground = if (dark) Color(0xFF493A44) else Color(0xFFF8D9E9)
    val lang = LocalUiLang.current.name
    val labels = when (lang) {
        "TH" -> listOf("แชต", "เพื่อนคู่ใจ", "เพิ่มเติม")
        "JA" -> listOf("チャット", "コンパニオン", "その他")
        "KO" -> listOf("채팅", "컴패니언", "더 보기")
        "ZH" -> listOf("聊天", "陪伴", "更多")
        else -> listOf("Chat", "Companion", "More")
    }
    val view = LocalView.current
    val puck = remember { Animatable(index.toFloat()) }
    LaunchedEffect(index) {
        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
            puck.animateTo(index.toFloat(), tween(420, easing=CubicBezierEasing(.22f, 1.38f, .42f, 1f)))
        } else puck.snapTo(index.toFloat())
    }
    Box(Modifier.fillMaxWidth().background(page).navigationBarsPadding().height(60.dp), contentAlignment=Alignment.Center) {
        Box(Modifier.width(226.dp).height(44.dp)) {
            Box(Modifier.offset(x=(puck.value*80f).dp).size(width=66.dp,height=44.dp).background(selectedBackground,CircleShape))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                for ((i, screen) in primaryScreens.withIndex()) {
                    val interactions=remember { MutableInteractionSource() }
                    val pressed by interactions.collectIsPressedAsState()
                    val scale=if (pressed && android.animation.ValueAnimator.areAnimatorsEnabled()) .91f else 1f
                    Box(Modifier.size(width=66.dp,height=44.dp).selectable(
                        selected=i==index, role=Role.Tab, interactionSource=interactions, indication=null,
                        onClick={ if(i!=index){view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);navigate(screen)} }
                    ).semantics { contentDescription=labels[i] },contentAlignment=Alignment.Center) {
                        VivianNavGlyph(i,if(i==index) tint else subdued, if(i==index) 2.35f else 1.85f,
                            Modifier.size(25.dp).graphicsLayer { scaleX=scale;scaleY=scale })
                    }
                }
            }
        }
    }
}
@Composable
private fun VivianNavGlyph(index:Int,color:Color,weight:Float,modifier:Modifier){
    val frame=remember { PathParser().parsePathString(bubble).toPath() }
    val inside=remember { PathParser().parsePathString(heart).toPath() }
    Canvas(modifier){
        scale(size.width/24f,size.height/24f,pivot=Offset.Zero){
            val pen=Stroke(width=weight,cap=StrokeCap.Round,join=StrokeJoin.Round)
            if(index==2){
                drawRoundRect(color,Offset(3f,3f),Size(18f,18f),CornerRadius(2f),style=pen)
                drawLine(color,Offset(12f,3f),Offset(12f,21f),weight,StrokeCap.Round)
                drawLine(color,Offset(3f,12f),Offset(21f,12f),weight,StrokeCap.Round)
            } else {
                drawPath(frame,color,style=pen)
                if(index==1)drawPath(inside,color,style=pen)
            }
        }
    }
}
