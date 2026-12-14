package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun SubcategoryDropdownSelector(
    subcategories: List<String>,
    selectedSubcategory: String,
    onSubcategorySelected: (String) -> Unit,
    onRenameSubcategoryRequest: ((String) -> Unit)? = null,
    onAddNewSubcategoryRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LightCardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier
                .height(48.dp)
                .testTag("subcategory_dropdown_trigger")
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filter Subcategory",
                    tint = GoldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.Center) {
                    Text("SUBCATEGORY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary, letterSpacing = 0.5.sp)
                    Text(
                        text = if (selectedSubcategory.equals("ALL", ignoreCase = true)) "All Subcategories" else selectedSubcategory,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = TextDarkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 220.dp)
                .background(Color.White)
        ) {
            subcategories.forEach { sub ->
                val isSelected = selectedSubcategory.equals(sub, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (sub.equals("ALL", ignoreCase = true)) "All Subcategories" else sub,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) GoldPrimary else Color(0xFF0F172A)
                            )
                            if (!sub.equals("ALL", ignoreCase = true) && onRenameSubcategoryRequest != null) {
                                IconButton(
                                    onClick = {
                                        expanded = false
                                        onRenameSubcategoryRequest(sub)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Rename $sub",
                                        tint = TextGrayMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    },
                    onClick = {
                        onSubcategorySelected(sub)
                        expanded = false
                    },
                    leadingIcon = {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        } else {
                            Spacer(modifier = Modifier.size(16.dp))
                        }
                    },
                    modifier = Modifier.testTag("dropdown_item_$sub")
                )
            }
            if (onAddNewSubcategoryRequest != null) {
                HorizontalDivider(color = LightCardBorder)
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Text("Add Custom Subcategory", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        }
                    },
                    onClick = {
                        expanded = false
                        onAddNewSubcategoryRequest()
                    },
                    modifier = Modifier.testTag("dropdown_item_add_new")
                )
            }
        }
    }
}
