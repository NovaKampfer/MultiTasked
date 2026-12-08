package com.example.multitasked.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.multitasked.ui.components.AppTextField
import com.example.multitasked.ui.components.AuroraBackground
import com.example.multitasked.ui.components.Avatar
import com.example.multitasked.ui.components.CircleIconButton
import com.example.multitasked.ui.components.GradientButton
import com.example.multitasked.ui.components.Pill
import com.example.multitasked.ui.components.SectionLabel
import com.example.multitasked.ui.theme.Brand
import com.example.multitasked.util.rememberDebounced

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var newName by remember(state.user?.name) { mutableStateOf(state.user?.name ?: "") }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = rememberDebounced(onBack))
                Spacer(Modifier.weight(1f))
                Text("Profile", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(44.dp))
            }

            Spacer(Modifier.height(28.dp))

            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.errorMessage != null -> Text(state.errorMessage!!, color = MaterialTheme.colorScheme.error)
                state.user != null -> {
                    val user = state.user!!
                    val display = user.name.ifBlank { user.email.substringBefore("@") }

                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        // Gradient ring around the avatar
                        Box(
                            Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .background(Brand.colors.gradient)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Avatar(display, size = 100.dp)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(display, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(8.dp))
                        Pill(user.email, color = MaterialTheme.colorScheme.secondary, icon = Icons.Filled.Email)
                    }

                    Spacer(Modifier.height(32.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel("Nickname")
                        Text(
                            "This is how teammates see you on shared boards.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.colors.textMuted
                        )
                        AppTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = "Your nickname",
                            leadingIcon = Icons.Filled.Person,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GradientButton(
                            "Save changes",
                            onClick = { viewModel.updateUserName(newName.trim()) },
                            enabled = newName.isNotBlank() && newName.trim() != user.name,
                            icon = Icons.Filled.Check,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
