package io.github.revocx35.rubikon.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.revocx35.rubikon.R
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType

/* Building blocks mirroring the web UI's CSS classes (.btn, .panel, .badge, .field, …). */

/** The web's `--brand` gradient: red → orange at 45°. */
@Composable
fun brandBrush(): Brush {
    val c = Rubikon.colors
    return Brush.linearGradient(
        colorStops = arrayOf(0f to c.brandA, 0.55f to c.brandB, 1f to c.brandC),
        start = androidx.compose.ui.geometry.Offset.Zero,
        end = androidx.compose.ui.geometry.Offset(260f, 260f),
    )
}

/**
 * The product's mark, identical to the web UI's `.mark`: the RUBIKON logo on its #1a1a1a tile (the launcher icon
 * uses the same artwork).
 */
@Composable
fun BrandMark(size: Dp = 34.dp, corner: Dp = 10.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.brand_logo),
        contentDescription = "Rubikon",
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner)),
    )
}

@Composable
fun Spinner(size: Dp = 20.dp, modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = Rubikon.colors.brandA,
        trackColor = Rubikon.colors.brandA.copy(alpha = 0.25f),
        strokeWidth = 2.dp,
    )
}

@Composable
fun RubikonIcon(icon: ImageVector, size: Dp = 20.dp, tint: Color = androidx.compose.material3.LocalContentColor.current, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Icon(icon, contentDescription = contentDescription, modifier = modifier.size(size), tint = tint)
}

enum class BtnStyle { Default, Primary, Danger, Ghost }

/** `.btn` — rounded, 42 dp minimum; `Primary` is the brand gradient with dark ink, like the web. */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BtnStyle = BtnStyle.Default,
    enabled: Boolean = true,
    tiny: Boolean = false,
    block: Boolean = false,
    busy: Boolean = false,
    icon: ImageVector? = null,
) {
    val c = Rubikon.colors
    val fg = when (style) {
        BtnStyle.Primary -> c.onBrand
        BtnStyle.Danger -> c.dangerText
        BtnStyle.Ghost -> c.text
        BtnStyle.Default -> c.text
    }
    val shape = RoundedCornerShape(if (tiny) 8.dp else 10.dp)
    val backgroundModifier = when (style) {
        BtnStyle.Primary -> Modifier.background(brandBrush(), shape)
        BtnStyle.Danger -> Modifier.background(c.danger.copy(alpha = 0.1f), shape)
        else -> Modifier.background(c.panel2, shape)
    }
    val borderColor = when (style) {
        BtnStyle.Primary -> Color.Transparent
        BtnStyle.Danger -> c.danger.copy(alpha = 0.35f)
        else -> c.border
    }
    Row(
        modifier = modifier
            .then(if (block) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minHeight = if (tiny) 32.dp else 42.dp)
            .clip(shape)
            .then(backgroundModifier)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f)
            .padding(if (tiny) PaddingValues(horizontal = 10.dp, vertical = 5.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            Spinner(if (tiny) 14.dp else 18.dp)
        } else {
            if (icon != null) RubikonIcon(icon, if (tiny) 14.dp else 18.dp, fg)
            Text(text, color = fg, style = if (tiny) RubikonType.small else RubikonType.base, fontWeight = if (style == BtnStyle.Primary) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Round 40 dp icon button (used in headers and dialogs). */
@Composable
fun IconBtn(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, active: Boolean = false, size: Dp = 40.dp, iconSize: Dp = 22.dp, tint: Color = Rubikon.colors.muted, enabled: Boolean = true) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) Rubikon.colors.panel2 else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = contentDescription, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f),
        contentAlignment = Alignment.Center,
    ) {
        RubikonIcon(icon, iconSize, tint, contentDescription = contentDescription)
    }
}

@Composable
fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: TextStyle = RubikonType.small, color: Color = Rubikon.colors.accent, icon: ImageVector? = null) {
    Row(modifier.clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) RubikonIcon(icon, 14.dp, color)
        Text(text, style = style, color = color)
    }
}

enum class BadgeTone { Ok, Off, Run, Gray, Warn }

/** `.badge` with the web's ok / off / run colours. */
@Composable
fun Badge(text: String, tone: BadgeTone = BadgeTone.Gray, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = Rubikon.colors
    val (fg, border, bg) = when (tone) {
        BadgeTone.Ok -> Triple(c.okText, c.ok.copy(alpha = 0.35f), c.ok.copy(alpha = 0.08f))
        BadgeTone.Off -> Triple(c.dangerText, c.danger.copy(alpha = 0.3f), c.danger.copy(alpha = 0.08f))
        BadgeTone.Run -> Triple(c.run, c.brandB.copy(alpha = 0.35f), c.brandB.copy(alpha = 0.1f))
        BadgeTone.Warn -> Triple(c.warn, c.warn.copy(alpha = 0.3f), c.warn.copy(alpha = 0.08f))
        BadgeTone.Gray -> Triple(c.muted, c.border, Color.White.copy(alpha = 0.03f))
    }
    Row(
        modifier.clip(RoundedCornerShape(999.dp)).background(bg).border(1.dp, border, RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) RubikonIcon(icon, 11.dp, fg)
        Text(text, style = RubikonType.tiny, color = fg, maxLines = 1)
    }
}

/** A job state as its badge. */
@Composable
fun StateBadge(state: String, modifier: Modifier = Modifier) {
    val tone = when (state) {
        "succeeded" -> BadgeTone.Ok
        "running", "starting", "queued" -> BadgeTone.Run
        "failed", "cancelled" -> BadgeTone.Off
        else -> BadgeTone.Gray
    }
    Badge(state, tone, modifier)
}

@Composable
fun ErrorNote(error: String?, modifier: Modifier = Modifier) {
    if (error.isNullOrBlank()) return
    Text(error, color = Rubikon.colors.dangerText, style = RubikonType.small, modifier = modifier.padding(vertical = 6.dp))
}

/** `.hint` / `.muted` */
@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, style: TextStyle = RubikonType.small, textAlign: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) {
    Text(text, modifier, color = Rubikon.colors.muted, style = style, textAlign = textAlign, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** `.note`: small explanatory box. */
@Composable
fun Note(text: String, icon: ImageVector? = RubikonIcons.shield, modifier: Modifier = Modifier) {
    val c = Rubikon.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.panel2).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) RubikonIcon(icon, 16.dp, c.brandA)
        Text(text, style = RubikonType.small, color = c.text2)
    }
}

/** `.panel`: the 14 px card with a gradient top and an uppercase micro-title. */
@Composable
fun Panel(modifier: Modifier = Modifier, title: String? = null, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = Rubikon.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(c.panelTop.copy(alpha = 0.95f), c.panel.copy(alpha = 0.95f))))
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null || trailing != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (title != null) {
                    Text(title.uppercase(), style = RubikonType.sectionTitle, color = c.muted, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                trailing?.invoke()
            }
        }
        content()
    }
}

/** `.page-head`: h1 + muted description. */
@Composable
fun PageHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = RubikonType.pageTitle, color = Rubikon.colors.text)
            if (subtitle != null) MutedText(subtitle)
        }
        trailing?.invoke()
    }
}

/** `.field > label + input` */
@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onIme: (() -> Unit)? = null,
    enabled: Boolean = true,
    placeholder: String? = null,
    mono: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    singleLine: Boolean = true,
) {
    val c = Rubikon.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label.uppercase(), style = RubikonType.label, color = c.muted)
        val shape = RoundedCornerShape(10.dp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = RubikonType.base.copy(color = c.text).let { if (mono) it.merge(RubikonType.mono) else it },
            cursorBrush = SolidColor(c.brandA),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (password) KeyboardType.Password else keyboardType,
                imeAction = imeAction,
                autoCorrectEnabled = false,
                capitalization = capitalization,
            ),
            keyboardActions = KeyboardActions(onAny = { onIme?.invoke() }),
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.6f)
                .background(c.panel2, shape)
                .border(BorderStroke(if (focused) 2.dp else 1.dp, if (focused) c.brandB.copy(alpha = 0.6f) else c.border), shape)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder != null) Text(placeholder, style = RubikonType.base, color = c.muted, maxLines = 1)
                    inner()
                }
            },
        )
    }
}

/** `.modal`: centred card with a title row and a close button. */
@Composable
fun DialogCard(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val c = Rubikon.colors
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .shadow(17.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(c.panel),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = RubikonType.base.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium), color = c.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconBtn(RubikonIcons.close, "Close", onClose)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
fun SwitchRow(checked: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, description: String? = null) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = Rubikon.colors.brandB, checkedThumbColor = Color.White, uncheckedTrackColor = Rubikon.colors.panel2, uncheckedBorderColor = Rubikon.colors.muted, uncheckedThumbColor = Rubikon.colors.muted),
        )
        Column(Modifier.weight(1f)) {
            Text(label, style = RubikonType.base, color = Rubikon.colors.text)
            if (description != null) MutedText(description, style = RubikonType.tiny)
        }
    }
}

@Composable
fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, role = Role.Checkbox) { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled, colors = CheckboxDefaults.colors(checkedColor = Rubikon.colors.brandB, checkmarkColor = Color.White, uncheckedColor = Rubikon.colors.muted), modifier = Modifier.padding(8.dp))
        Text(label, style = RubikonType.small, color = Rubikon.colors.text)
    }
}

/** `.stat`: big number over an uppercase label. */
@Composable
fun StatCard(number: String, label: String, modifier: Modifier = Modifier, tone: Color = Rubikon.colors.text) {
    val c = Rubikon.colors
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.panel)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(number, style = RubikonType.statNum, color = tone, maxLines = 1)
        Text(label.uppercase(), style = RubikonType.label, color = c.muted, maxLines = 1)
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(1.dp).background(Rubikon.colors.border))
}

/** Empty-state block (the web's `.empty` table cell). */
@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, body: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = RubikonType.base, color = Rubikon.colors.text2, textAlign = TextAlign.Center)
        if (body != null) MutedText(body, textAlign = TextAlign.Center)
    }
}

/** Fills the screen with a spinner (used while the first probe is in flight). */
@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize().background(Rubikon.colors.bg), contentAlignment = Alignment.Center) { Spinner(28.dp) }
}

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))
