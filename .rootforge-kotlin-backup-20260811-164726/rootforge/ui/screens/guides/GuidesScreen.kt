package com.omerta.rootforge.ui.screens.guides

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
import com.omerta.rootforge.data.model.GuideItem
import com.omerta.rootforge.data.repository.GuideRepository
import com.omerta.rootforge.ui.components.OmertaScaffold

@Composable
fun GuidesScreen(navController: NavHostController) {
    val vm: GuidesViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.loadGuides() }

    OmertaScaffold(navController, "Guides") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { vm.loadGuides(null) },
                        label = { Text("All") },
                    )
                }
                items(GuideRepository.CATEGORIES) { (id, label) ->
                    FilterChip(
                        selected = state.selectedCategory == id,
                        onClick = { vm.loadGuides(id) },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.guides) { guide -> GuideCard(guide, state.expandedGuideId == guide.id) { vm.toggleExpanded(guide.id) } }
            }
        }
    }
}

@Composable
private fun GuideCard(guide: GuideItem, expanded: Boolean, onToggle: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = onToggle) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(guide.title, style = MaterialTheme.typography.titleMedium)
                    Text("${guide.manufacturer} • ${guide.estimated_time}", style = MaterialTheme.typography.bodySmall)
                }
                RiskBadge(guide.risk_level)
            }
            Text(guide.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                guide.steps.sortedBy { it.order }.forEach { step ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text("${step.order}. ${step.instruction}", style = MaterialTheme.typography.bodyMedium)
                        step.command?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                modifier = Modifier.padding(top = 2.dp))
                        }
                        step.warning?.let {
                            Text("⚠ $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskBadge(risk: String) {
    val color = when (risk) {
        "low" -> MaterialTheme.colorScheme.primary
        "medium" -> MaterialTheme.colorScheme.tertiary
        "high" -> MaterialTheme.colorScheme.error
        "critical" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outline
    }
    AssistChip(onClick = {}, label = { Text(risk.uppercase()) }, colors = AssistChipDefaults.assistChipColors(labelColor = color))
}
