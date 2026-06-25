package com.example.aicontactassistant

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.domain.services.ActionResult
import com.example.aicontactassistant.presentation.MainViewModel
import com.example.aicontactassistant.presentation.contacts.ContactsScreen
import com.example.aicontactassistant.presentation.home.HomeScreen
import com.example.aicontactassistant.presentation.nickname.NicknameScreen
import com.example.aicontactassistant.presentation.nickname.NicknameViewModel
import com.example.aicontactassistant.theme.NavyDeep
import com.example.aicontactassistant.theme.PurplePrimary
import com.example.aicontactassistant.theme.TextPrimary
import com.example.aicontactassistant.theme.TextSecondary
import com.example.aicontactassistant.utils.rememberAppPermissionsState
import com.google.accompanist.permissions.ExperimentalPermissionsApi

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MainNavigation(
    viewModel: MainViewModel = hiltViewModel()
) {
    // Typed as NavKey so all routes can be added
    val backStack          = rememberNavBackStack(HomeRoute as NavKey)
    val conversationState  by viewModel.conversationState.collectAsStateWithLifecycle()
    val voiceState         by viewModel.voiceState.collectAsStateWithLifecycle()
    val uiState            by viewModel.uiState.collectAsStateWithLifecycle()
    val actionResult       by viewModel.actionResult.collectAsStateWithLifecycle()
    val activity           = LocalActivity.current

    val permissionsState = rememberAppPermissionsState(
        onAllGranted = { viewModel.onPermissionsGranted() }
    )

    val allGranted = permissionsState.revokedPermissions.isEmpty()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Handle automatic start when app comes to foreground
    DisposableEffect(lifecycleOwner, allGranted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (allGranted) {
                    viewModel.onPermissionsGranted()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!allGranted) {
            permissionsState.launchMultiplePermissionRequest()
        }
    }

    // Dispatch call or SMS intent to the Activity
    LaunchedEffect(actionResult) {
        val currentActivity = activity ?: return@LaunchedEffect
        when (val result = actionResult) {
            is ActionResult.CallIntent -> {
                try {
                    currentActivity.startActivity(result.intent)
                } catch (e: Exception) {
                    android.util.Log.e("Navigation", "Failed to start call intent", e)
                }
                viewModel.onActionDispatched()
            }
            is ActionResult.SmsIntent -> {
                try {
                    currentActivity.startActivity(result.intent)
                } catch (e: Exception) {
                    android.util.Log.e("Navigation", "Failed to start SMS intent", e)
                }
                viewModel.onActionDispatched()
            }
            else -> Unit
        }
    }

    if (!allGranted) {
        PermissionRationaleScreen(
            onRequestPermissions = { permissionsState.launchMultiplePermissionRequest() }
        )
        return
    }

    NavDisplay(
        backStack     = backStack,
        onBack        = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {

            entry<HomeRoute> {
                HomeScreen(
                    conversationState    = conversationState,
                    voiceState           = voiceState,
                    onTextInput          = { viewModel.processTextInput(it) },
                    onMicClick           = { viewModel.toggleListening() },
                    onMicRelease         = { viewModel.stopListening() },
                    onNavigateToContacts = { backStack.add(ContactsRoute) },
                    onRefreshContacts    = { viewModel.loadContacts() }
                )
            }

            entry<ContactsRoute> {
                ContactsScreen(
                    contacts       = uiState.contacts,
                    onNavigateBack = { backStack.removeLastOrNull() },
                    onContactClick = { contact ->
                        backStack.add(
                            NicknameRoute(
                                contactId   = contact.id,
                                contactName = contact.name,
                                phoneNumber = contact.phoneNumber
                            )
                        )
                    }
                )
            }

            entry<NicknameRoute> { entry ->
                val nicknameViewModel: NicknameViewModel = hiltViewModel()
                val contact = Contact(
                    id          = entry.contactId,
                    name        = entry.contactName,
                    phoneNumber = entry.phoneNumber
                )
                NicknameScreen(
                    contact            = contact,
                    nicknameRepository = nicknameViewModel.repository,
                    onNavigateBack     = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}

@Composable
private fun PermissionRationaleScreen(onRequestPermissions: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Permissions Required",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "AI Contact Assistant needs:\n\n" +
                "• Contacts — find who to call or message\n" +
                "• Phone — place calls\n" +
                "• Microphone — voice commands\n\n" +
                "Messages are sent via your default SMS app — no SMS permission needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) {
                Text(
                    "Grant Permissions",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}
