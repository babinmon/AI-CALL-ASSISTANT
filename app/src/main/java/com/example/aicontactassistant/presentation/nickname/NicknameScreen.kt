package com.example.aicontactassistant.presentation.nickname

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.aicontactassistant.data.local.NicknameEntity
import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.data.repository.NicknameRepository
import com.example.aicontactassistant.theme.CyanAccent
import com.example.aicontactassistant.theme.GlassBorder
import com.example.aicontactassistant.theme.NavyCard
import com.example.aicontactassistant.theme.NavyDeep
import com.example.aicontactassistant.theme.NavyElevated
import com.example.aicontactassistant.theme.PurpleLight
import com.example.aicontactassistant.theme.PurplePrimary
import com.example.aicontactassistant.theme.TextMuted
import com.example.aicontactassistant.theme.TextPrimary
import com.example.aicontactassistant.theme.TextSecondary
import com.example.aicontactassistant.utils.initials
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NicknameScreen(
    contact: Contact,
    nicknameRepository: NicknameRepository,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val nicknames by nicknameRepository.getNicknamesForContact(contact.id)
        .collectAsState(initial = emptyList())

    var newNickname by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = { Text("Nicknames", style = MaterialTheme.typography.titleMedium, color = TextPrimary) },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep),
            windowInsets = WindowInsets(0)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Contact header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NavyCard)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(PurplePrimary, PurpleLight)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(contact.name.initials(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary)
                }
                Column {
                    Text(contact.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(contact.phoneNumber.ifBlank { "No number" },
                        style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            // Current nicknames
            Text("Nicknames", style = MaterialTheme.typography.labelLarge, color = TextSecondary)

            if (nicknames.isEmpty()) {
                Text("No nicknames yet. Add one below.",
                    style = MaterialTheme.typography.bodySmall, color = TextMuted)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement   = Arrangement.spacedBy(8.dp)
                ) {
                    nicknames.forEach { entity ->
                        NicknameChip(entity = entity, onDelete = {
                            scope.launch { nicknameRepository.deleteNickname(entity) }
                        })
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Add new nickname
            Text("Add Nickname", style = MaterialTheme.typography.labelLarge, color = TextSecondary)

            OutlinedTextField(
                value         = newNickname,
                onValueChange = { newNickname = it; errorText = "" },
                modifier      = Modifier.fillMaxWidth(),
                placeholder   = { Text("e.g. macha, bro, project partner", color = TextMuted) },
                shape         = RoundedCornerShape(14.dp),
                isError       = errorText.isNotEmpty(),
                supportingText = if (errorText.isNotEmpty()) {{ Text(errorText, color = MaterialTheme.colorScheme.error) }} else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = PurplePrimary,
                    unfocusedBorderColor    = GlassBorder,
                    focusedContainerColor   = NavyCard,
                    unfocusedContainerColor = NavyCard,
                    focusedTextColor        = TextPrimary,
                    unfocusedTextColor      = TextPrimary,
                    cursorColor             = CyanAccent
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = {
                    val trimmed = newNickname.trim()
                    when {
                        trimmed.isEmpty() -> errorText = "Nickname cannot be empty"
                        nicknames.any { it.nickname.equals(trimmed, ignoreCase = true) } ->
                            errorText = "This nickname already exists"
                        else -> {
                            scope.launch {
                                nicknameRepository.addNickname(contact.id, contact.name, trimmed)
                                newNickname = ""
                            }
                        }
                    }
                }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null,
                            tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Text("Add Nickname", color = CyanAccent,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun NicknameChip(entity: NicknameEntity, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(PurplePrimary.copy(alpha = 0.15f))
            .border(1.dp, PurplePrimary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(entity.nickname, style = MaterialTheme.typography.bodySmall, color = PurpleLight)
        IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Remove",
                tint = TextMuted, modifier = Modifier.size(14.dp))
        }
    }
}
