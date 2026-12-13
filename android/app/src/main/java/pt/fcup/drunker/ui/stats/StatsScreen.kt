@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.fcup.drunker.data.remote.StatsDto
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.oneDecimal

@Composable
fun StatsScreen(
    onBack: () -> Unit,
    onOpenContent: (Int) -> Unit,
    viewModel: StatsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("As minhas estatísticas") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { padding ->
        val stats = state.stats
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            stats == null -> MessageBox(
                state.error ?: "Sem dados.", Modifier.padding(padding),
                actionLabel = "Tentar de novo", onAction = viewModel::load,
            )
            else -> Dashboard(stats, onOpenContent, Modifier.padding(padding))
        }
    }
}

@Composable
private fun Dashboard(stats: StatsDto, onOpenContent: (Int) -> Unit, modifier: Modifier) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---------- totais ----------
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Publicações", "${stats.totalContents}", Modifier.weight(1f))
                StatCard("Visualizações", "${stats.totalViews}", Modifier.weight(1f))
                StatCard("Comentários", "${stats.totalComments}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Avaliações", "${stats.totalRatings}", Modifier.weight(1f))
                StatCard("Média", "${oneDecimal(stats.avgRating)} ★", Modifier.weight(1f))
            }
        }
        // ---------- histograma das avaliações ----------
        item {
            Column {
                Text("Histograma de avaliações", style = MaterialTheme.typography.titleMedium)
                Histogram(stats.histogram)
            }
        }
        // ---------- por categoria ----------
        if (stats.byCategory.isNotEmpty()) {
            item {
                Column {
                    Text("Publicações por categoria", style = MaterialTheme.typography.titleMedium)
                    val max = stats.byCategory.values.max()
                    stats.byCategory.forEach { (category, count) ->
                        HorizontalBar(category, count, max)
                    }
                }
            }
        }
        // ---------- tabela por publicação ----------
        item { Text("Cada publicação", style = MaterialTheme.typography.titleMedium) }
        if (stats.contents.isEmpty()) item { MessageBox("Ainda não publicaste nada.") }
        items(stats.contents, key = { it.id }) { c ->
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenContent(c.id) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("👁 ${c.views}  💬 ${c.commentCount}  ★ ${oneDecimal(c.avgRating)} (${c.ratingCount})",
                        style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 5 barras verticais (1★ a 5★). A altura de cada uma é proporcional à maior. */
@Composable
private fun Histogram(histogram: List<Int>) {
    val max = (histogram.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(160.dp).padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        histogram.forEachIndexed { index, count ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
                Text("$count", style = MaterialTheme.typography.labelSmall)
                Box(Modifier.weight(1f).width(32.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(32.dp)
                            .fillMaxHeight(count.toFloat() / max)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                    )
                }
                Text("${index + 1}★", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun HorizontalBar(label: String, value: Int, max: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(90.dp), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.weight(1f).height(14.dp)) {
            Box(
                Modifier.fillMaxWidth(value.toFloat() / max).fillMaxHeight()
                    .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(7.dp)),
            )
        }
        Text("  $value", style = MaterialTheme.typography.bodySmall)
    }
}
