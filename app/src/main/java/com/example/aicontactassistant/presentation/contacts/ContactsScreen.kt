package com.example.aicontactassistant.presentation.contacts

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.theme.CyanAccent
import com.example.aicontactassistant.theme.GlassBorder
import com.example.aicontactassistant.theme.GlassWhite
import com.example.aicontactassistant.theme.NavyCard
import com.example.aicontactassistant.theme.NavyDeep
import com.example.aicontactassistant.theme.NavyElevated
import com.example.aicontactassistant.theme.PurpleLight
import com.example.aicontactassistant.theme.PurplePrimary
import com.example.aicontactassistant.theme.TextMuted
import com.example.aicontactassistant.theme.TextPrimary
import com.example.aicontactassistant.theme.TextSecondary
import com.example.aicontactassistant.utils.initials

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    onNavigateBack: () -> Unit,
    onContactClick: (Contact) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.nicknames.any { n -> n.contains(searchQuery, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("Contacts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${contacts.size} contacts", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep),
            windowInsets = WindowInsets(0)
        )

        // Search
        OutlinedTextField(
            value         = searchQuery,
            onValueChange = { searchQuery = it },
            modifier      = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder   = { Text("Search by name or nickname…", color = TextMuted) },
            leadingIcon   = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
            shape  = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor      = PurplePrimary,
                unfocusedBorderColor    = GlassBorder,
                focusedContainerColor   = NavyCard,
                unfocusedContainerColor = NavyCard,
                focusedTextColor        = TextPrimary,
                unfocusedTextColor      = TextPrimary,
                cursorColor             = CyanAccent
            ),
            singleLine = true
        )

        Spacer(Modifier.height(4.dp))

        LazyColumn(
            contentPadding  = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { contact ->
                ContactRow(contact = contact, onClick = { onContactClick(contact) })
            }
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NavyCard)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    brush = Brush.linearGradient(listOf(PurplePrimary, PurpleLight)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text  = contact.name.initials(),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text     = contact.name,
                style    = MaterialTheme.typography.bodyMedium,
                color    = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (contact.nicknames.isNotEmpty()) {
                Text(
                    text  = contact.nicknames.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text  = contact.phoneNumber.ifBlank { "No number" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1
                )
            }
        }

        if (contact.nicknames.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .background(PurplePrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text  = "${contact.nicknames.size} alias",
                    style = MaterialTheme.typography.labelSmall,
                    color = PurpleLight
                )
            }
        }
    }
}
