package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

private data class NavigationColors(val background: Color, val card: Color, val text: Color, val accent: Color, val active: Color)
@Composable private fun navigationColors(theme: ThemeMode): NavigationColors {
    val dark = theme == ThemeMode.DARK || (theme == ThemeMode.SYSTEM && isSystemInDarkTheme())
    return if (dark) NavigationColors(Color(0xFF19191B),Color(0xFF262629),Color(0xFFF7EEF3),Color(0xFFF5C4DC),Color(0xFF493A44))
    else NavigationColors(Color(0xFFFCF4F9),Color(0xFFFFFAFD),Color(0xFF2C2028),Color(0xFF9B3260),Color(0xFFF8D9E9))
}
private data class Destination(val screen: Screen,val label: String,val icon: ImageVector,val tint: Color = Color.Unspecified)
@Composable
internal fun NativePrimaryNavigation(active: Screen, theme: ThemeMode, navigate: (Screen)->Unit) {
    val palette = navigationColors(theme)
    val entries = listOf(
        Destination(Screen.CHAT, "Chat", Icons.AutoMirrored.Rounded.Chat),
        Destination(Screen.COMPANION, "Companion", Icons.Rounded.FavoriteBorder),
        Destination(Screen.MENU, "More", Icons.Rounded.GridView),
    )
    Row(Modifier.fillMaxWidth().background(palette.background).navigationBarsPadding().padding(horizontal=30.dp, vertical=5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly) {
        for (entry in entries) {
            val selected = active == entry.screen
            Box(Modifier.size(width=74.dp,height=48.dp).clip(CircleShape)
                .background(if(selected) palette.active else Color.Transparent)
                .semantics { this.selected = selected }
                .springClick(role=Role.Tab,onClick={navigate(entry.screen)}),contentAlignment=Alignment.Center) {
                Icon(entry.icon,contentDescription=entry.label,tint=if(selected) palette.accent else palette.text,modifier=Modifier.size(25.dp))
            }
        }
    }
}
@Composable
internal fun NativeMore(
    themeMode: ThemeMode,
    onClose: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onNewConversation: () -> Unit,
) {
    val palette = navigationColors(themeMode)
    val cards = listOf(
        Destination(Screen.CONVERSATIONS,tr("title.conversations"),Icons.Rounded.History,Color(0xFF5650AF)),
        Destination(Screen.PLUGINS,"Plugins",Icons.Rounded.Extension,Color(0xFF21896B)),
        Destination(Screen.CHARACTER,tr("title.character"),Icons.Rounded.Checkroom,Color(0xFF9B3260)),
        Destination(Screen.MEMORY,tr("title.memories"),Icons.Rounded.Psychology,Color(0xFF7448A2)),
        Destination(Screen.SCENES,tr("title.scenes"),Icons.Rounded.Image,Color(0xFF386FAC)),
        Destination(Screen.VOICE,tr("title.voice"),Icons.AutoMirrored.Rounded.VolumeUp,Color(0xFFBA612A)),
        Destination(Screen.STATUS,tr("title.status"),Icons.Rounded.BarChart,Color(0xFF487958)),
    )
    Column(Modifier.fillMaxSize().background(palette.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=15.dp,vertical=8.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            SpringIconButton(onClick=onClose) { Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription="Chat", tint=palette.text) }
            Text("More",fontWeight=FontWeight.SemiBold,fontSize=21.sp,color=palette.text)
            SpringIconButton(onClick={onNavigate(Screen.SETTINGS)}) { Icon(Icons.Rounded.Settings,contentDescription=tr("title.settings"),tint=palette.text) }
        }
        LazyVerticalGrid(columns=GridCells.Adaptive(140.dp),contentPadding=PaddingValues(16.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            item(span={GridItemSpan(maxLineSpan)}) {
                SpringTextButton(onClick=onNewConversation) {
                    Icon(Icons.Rounded.Add,null,tint=palette.accent)
                    Text(tr("menu.newChat"),modifier=Modifier.padding(start=6.dp),color=palette.accent)
                }
            }
            items(cards,key={it.screen.name}) { card ->
                val cardPress=rememberVivianControlPress()
                Card(interactionSource=cardPress.interactions, modifier=cardPress.visual, onClick={cardPress.bounce();onNavigate(card.screen)},shape=RoundedCornerShape(24.dp),
                    colors=CardDefaults.cardColors(containerColor=palette.card,contentColor=palette.text)) {
                    Column(Modifier.fillMaxWidth().height(99.dp).padding(14.dp),verticalArrangement=Arrangement.SpaceBetween) {
                        Text(card.label,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Medium,maxLines=2)
                        Icon(card.icon,null,tint=card.tint,modifier=Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}
