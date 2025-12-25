package lk.kdu.ac.mc.sachithtodoapp.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import java.time.format.DateTimeFormatter

@Composable
fun TodoItemCard(
    item: TodoItem,
    position: Int,
    onItemClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
    val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a")

    // Add state for showing confirmation dialog
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    // State for swipe and press animations
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    // Animated values
    val elevation by animateDpAsState(
        targetValue = if (pressed) 6.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "elevationAnimation"
    )

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(150),
        label = "scaleAnimation"
    )

    // Animate card color based on completion status
    val cardColor by animateColorAsState(
        targetValue = if (item.isCompleted)
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        else
            MaterialTheme.colorScheme.surface,
        animationSpec = tween(300),
        label = "cardColorAnimation"
    )

    // Category color mapping with Material You colors
    val categoryColor = when (item.category?.lowercase()) {
        "work" -> MaterialTheme.colorScheme.primary
        "personal" -> MaterialTheme.colorScheme.tertiary
        "shopping" -> MaterialTheme.colorScheme.secondary
        "health" -> MaterialTheme.colorScheme.error
        "education" -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiary
    }

    // Determine if the task is due soon or overdue
    val isOverdue = false // Replace with actual logic using item.dueDate
    val isDueSoon = false // Replace with actual logic using item.dueDate

    // Add confirmation dialog
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Task") },
            text = {
                Text("Are you sure you want to delete \"${item.taskName}\"? This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteClick()
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(elevation, RoundedCornerShape(20.dp), spotColor = categoryColor.copy(alpha = 0.2f))
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null // Custom indication handled by scale animation
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onItemClick()
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        colors = CardDefaults.cardColors(
            containerColor = cardColor
        ),
        shape = RoundedCornerShape(20.dp),
        border = if (!item.isCompleted && (isOverdue || isDueSoon)) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = if (isOverdue)
                        listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
                    else
                        listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
                )
            )
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top row with category indicator, position, and completed status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left category indicator bar
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(categoryColor)
                        .padding(end = 8.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Task position indicator
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (item.isCompleted)
                                categoryColor.copy(alpha = 0.3f)
                            else
                                categoryColor.copy(alpha = 0.7f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = position.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Task title with completion status
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.taskName.takeIf { it.isNotBlank() } ?: "No title",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (item.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (item.isCompleted)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        else
                            MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (item.isCompleted)
                            TextDecoration.LineThrough
                        else
                            TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Only show description preview if not completed
                    if (!item.isCompleted && !item.description.isNullOrBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                // Priority indicator if applicable
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isOverdue -> MaterialTheme.colorScheme.error
                                isDueSoon -> MaterialTheme.colorScheme.tertiary
                                else -> Color.Transparent
                            }
                        )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Middle section - full description if available
            if (!item.isCompleted && !item.description.isNullOrBlank() && item.description.length > 30) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 52.dp, end = 8.dp, bottom = 12.dp)
                )
            }

            // Category and date row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category pill
                if (item.category != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = categoryColor.copy(alpha = 0.15f),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            // Category icon
                            getCategoryIcon(item.category)?.let { icon ->
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = categoryColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }

                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Due date and time with status indicator
                item.dueDate?.let { date ->
                    val dateText = date.format(dateFormatter)
                    val timeText = item.dueTime?.format(timeFormatter) ?: ""

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (isOverdue)
                                MaterialTheme.colorScheme.error
                            else if (isDueSoon)
                                MaterialTheme.colorScheme.tertiary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = if (timeText.isNotEmpty()) "$dateText · $timeText" else dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue)
                                MaterialTheme.colorScheme.error
                            else if (isDueSoon)
                                MaterialTheme.colorScheme.tertiary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Only show controls when not completed
            if (!item.isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))

                // Controls row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reordering controls
                    if (onMoveUp != null || onMoveDown != null) {
                        Row {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveUp?.invoke()
                                },
                                enabled = onMoveUp != null,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Move Up",
                                    tint = if (onMoveUp != null)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveDown?.invoke()
                                },
                                enabled = onMoveDown != null,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Move Down",
                                    tint = if (onMoveDown != null)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }

                    // Delete button with animation
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showDeleteConfirmation = true
                        },
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun getCategoryIcon(category: String): ImageVector? {
    return when (category.lowercase()) {
        "work" -> Icons.Rounded.Work
        "personal" -> Icons.Rounded.Person
        "shopping" -> Icons.Rounded.ShoppingCart
        "health" -> Icons.Rounded.Favorite
        "finance" -> Icons.Rounded.CreditCard
        "education" -> Icons.Rounded.School
        "home" -> Icons.Rounded.Home
        else -> null
    }
}
