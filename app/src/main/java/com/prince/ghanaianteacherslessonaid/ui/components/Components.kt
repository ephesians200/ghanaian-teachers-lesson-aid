package com.prince.ghanaianteacherslessonaid.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.ghanaianteacherslessonaid.data.repository.FolderNode
import com.prince.ghanaianteacherslessonaid.domain.model.CatalogItem
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlueDark
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlueLight
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.PdfRed
import com.prince.ghanaianteacherslessonaid.ui.theme.TextDark
import com.prince.ghanaianteacherslessonaid.ui.theme.TextMuted
import com.prince.ghanaianteacherslessonaid.ui.theme.TileBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.TileGreen
import com.prince.ghanaianteacherslessonaid.ui.theme.TileOrange
import com.prince.ghanaianteacherslessonaid.ui.theme.TilePink
import com.prince.ghanaianteacherslessonaid.ui.theme.TilePurple
import com.prince.ghanaianteacherslessonaid.ui.theme.TileRed
import com.prince.ghanaianteacherslessonaid.ui.theme.TileTeal
import com.prince.ghanaianteacherslessonaid.ui.theme.TileYellow
import kotlinx.coroutines.delay
import java.text.NumberFormat

// ---------------------------------------------------------------------------------------------
// Folder styling: every folder button gets an icon + colour based on what it is called.
// ---------------------------------------------------------------------------------------------

class FolderStyle(val icon: ImageVector, colors: Pair<Color, Color>) {
    val start: Color = colors.first
    val end: Color = colors.second
    val brush: Brush get() = Brush.linearGradient(listOf(start, end))
}

private val cyclePalette = listOf(TileBlue, TileOrange, TileGreen, TilePurple, TileTeal, TilePink, TileYellow, TileRed)

fun folderStyle(name: String, index: Int): FolderStyle {
    val n = name.lowercase()
    return when {
        "bece" in n -> FolderStyle(Icons.Filled.Quiz, TileOrange)
        "curriculum" in n -> FolderStyle(Icons.Filled.MenuBook, TilePurple)
        "lesson plan" in n -> FolderStyle(Icons.Filled.Assignment, TileGreen)
        "scheme" in n -> FolderStyle(Icons.Filled.CalendarMonth, TileTeal)
        "kindergarten" in n || n.startsWith("kg") -> FolderStyle(Icons.Filled.ChildCare, TilePink)
        "junior" in n || "jhs" in n -> FolderStyle(Icons.Filled.School, TileBlue)
        "primary" in n -> FolderStyle(Icons.Filled.MenuBook, TileOrange)
        "term" in n -> FolderStyle(Icons.Filled.DateRange, cyclePalette[index % cyclePalette.size])
        "week" in n -> FolderStyle(Icons.Filled.Event, cyclePalette[index % cyclePalette.size])
        "math" in n -> FolderStyle(Icons.Filled.Calculate, TileBlue)
        "science" in n -> FolderStyle(Icons.Filled.Science, TileGreen)
        "english" in n -> FolderStyle(Icons.Filled.MenuBook, TileOrange)
        "french" in n || "ghanaian language" in n -> FolderStyle(Icons.Filled.Language, TilePink)
        "rme" in n || "religio" in n -> FolderStyle(Icons.Filled.Star, TileYellow)
        "ict" in n || "computing" in n -> FolderStyle(Icons.Filled.Computer, TileTeal)
        "art" in n || "creative" in n -> FolderStyle(Icons.Filled.Palette, TilePurple)
        "music" in n -> FolderStyle(Icons.Filled.MusicNote, TileRed)
        "physical" in n || "sport" in n -> FolderStyle(Icons.Filled.SportsSoccer, TileGreen)
        "social" in n || "history" in n || "geography" in n -> FolderStyle(Icons.Filled.Public, TileBlue)
        "agric" in n -> FolderStyle(Icons.Filled.Eco, TileGreen)
        else -> FolderStyle(Icons.Filled.Folder, cyclePalette[index % cyclePalette.size])
    }
}

// ---------------------------------------------------------------------------------------------
// Animation helpers
// ---------------------------------------------------------------------------------------------

/** Fades + slides an item up when it first appears; later items start slightly later. */
@Composable
fun Modifier.entrance(index: Int = 0, stepMillis: Int = 55): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 10) * stepMillis).toLong())
        progress.animateTo(1f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 40.dp.toPx()
    }
}

/** A pulsing alpha, used for "loading" placeholders. */
@Composable
fun pulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    return alpha
}

/** Counts up from 0 to [target] when first shown. */
@Composable
fun CountUpText(
    target: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
    color: Color = Color.Unspecified,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.toFloat(), tween(durationMillis = 1100, easing = FastOutSlowInEasing))
    }
    Text(
        text = NumberFormat.getIntegerInstance().format(anim.value.toInt()) + suffix,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight
    )
}

// ---------------------------------------------------------------------------------------------
// Buttons / cards
// ---------------------------------------------------------------------------------------------

/** A clickable surface that squishes and springs back when pressed. */
@Composable
fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    brush: Brush? = null,
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .background(brush ?: Brush.linearGradient(listOf(containerColor, containerColor)))
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick),
        content = content
    )
}

/** Big gradient header with softly floating bubbles, like the hero area of the reference UI. */
@Composable
fun GradientHeader(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "bubbles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.linearGradient(listOf(BrandBlueDark, BrandBlue, BrandBlueLight)))
            .drawBehind {
                drawCircle(
                    Color.White.copy(alpha = 0.09f), radius = 110.dp.toPx(),
                    center = Offset(size.width * 0.92f, 20.dp.toPx() + drift * 18.dp.toPx())
                )
                drawCircle(
                    Color.White.copy(alpha = 0.06f), radius = 70.dp.toPx(),
                    center = Offset(size.width * 0.05f, size.height * 0.85f - drift * 14.dp.toPx())
                )
                drawCircle(
                    BrandGreen.copy(alpha = 0.22f), radius = 34.dp.toPx(),
                    center = Offset(size.width * 0.74f, size.height * 0.92f - drift * 8.dp.toPx())
                )
            }
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            content = content
        )
    }
}

/** White rounded search pill used inside the blue header. */
@Composable
fun SearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {}),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark,
            cursorColor = BrandBlue,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedPlaceholderColor = TextMuted,
            unfocusedPlaceholderColor = TextMuted,
            focusedLeadingIconColor = BrandBlue,
            unfocusedLeadingIconColor = BrandBlue,
            focusedTrailingIconColor = TextMuted,
            unfocusedTrailingIconColor = TextMuted
        )
    )
}

/** Big colourful tile (used for the top-level collections and for compact grids of folders). */
@Composable
fun FolderTile(
    name: String,
    subtitle: String,
    style: FolderStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 130.dp
) {
    BouncyButton(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = RoundedCornerShape(24.dp),
        brush = style.brush,
        elevation = 8.dp
    ) {
        // soft decorative circle
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp)
                .size(86.dp)
                .background(Color.White.copy(alpha = 0.12f), CircleShape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(style.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(8.dp))
            Column {
                Text(
                    text = name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

/** Full-width folder button: coloured icon, name, how much is inside, chevron. */
@Composable
fun FolderRow(
    folder: FolderNode,
    style: FolderStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BouncyButton(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(54.dp)
                    .background(style.brush, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(style.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    folderSubtitle(folder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                Modifier
                    .size(34.dp)
                    .background(style.start.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = style.end
                )
            }
        }
    }
}

fun folderSubtitle(folder: FolderNode): String {
    val pdfs = if (folder.pdfCount == 1) "1 PDF" else "${NumberFormat.getIntegerInstance().format(folder.pdfCount)} PDFs"
    val subs = folder.folders.size
    return if (subs > 0) "$subs ${if (subs == 1) "folder" else "folders"}  •  $pdfs" else pdfs
}

/** A PDF in a list: red PDF badge, title, where it lives, green "Open" pill. */
@Composable
fun PdfCard(
    item: CatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPath: Boolean = false
) {
    BouncyButton(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), elevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(PdfRed.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", tint = PdfRed, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (showPath && item.breadcrumb.isNotEmpty()) {
                    Text(
                        item.breadcrumb,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .background(BrandGreen, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text("Open", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 20.dp),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(88.dp)
                .background(BrandBlue.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
