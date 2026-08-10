package com.omerta.rootforge.ui.screens.mods

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.data.model.ModItem
import com.omerta.rootforge.data.repository.ModRepository
import com.omerta.rootforge.ui.components.OmertaScaffold

@Composable
fun ModsScreen(navController: NavHostController) {
    val vm: ModsViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.loadMods() }

    OmertaScaffold(navController, "Mods") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = state.selectedCategory == null, onClick = { vm.loadMods(null) }, label = { Text("All") })
                }
                items(ModRepository.CATEGORIES) { (id, label) ->
                    FilterChip(selected = state.selectedCategory == id, onClick = { vm.loadMods(id) }, label = { Text(label) })
                }
            }

            Spacer(Modifier.height(12.dp))
            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.mods) { mod -> ModCard(mod) }
            }
        }
    }
}

@Composable
private fun ModCard(mod: ModItem) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mod.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(mod.risk_level.uppercase()) })
            }
            Text(mod.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            Row(modifier = Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mod.requires_root) AssistChip(onClick = {}, label = { Text("Requires Root") })
                if (mod.requires_bootloader_unlock) AssistChip(onClick = {}, label = { Text("Requires Unlocked Bootloader") })
            }
        }
    }
}
