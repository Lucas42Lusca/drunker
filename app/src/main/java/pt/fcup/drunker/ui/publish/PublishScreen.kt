@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pt.fcup.drunker.ui.publish

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import pt.fcup.drunker.ui.AppViewModelProvider
import kotlin.math.abs

@Composable
fun PublishScreen(
    onPublished: (Int) -> Unit,
    viewModel: PublishViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()

    // O endereço onde a câmara vai gravar. rememberSaveable: sobrevive se o Android
    // destruir a nossa Activity enquanto a app da câmara está aberta.
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) viewModel.onPhotoTaken(Uri.parse(uri))
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }
    val askLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (results.values.any { it }) viewModel.fetchLocation() else viewModel.locationDenied()
    }

    // Se a permissão já foi dada antes, vamos logo buscar a localização.
    LaunchedEffect(Unit) { if (viewModel.hasLocationPermission()) viewModel.fetchLocation() }
    LaunchedEffect(state.publishedId) { state.publishedId?.let(onPublished) }

    Scaffold(topBar = { TopAppBar(title = { Text("Nova publicação") }) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- 1. a foto ----------
            if (state.photo != null) {
                AsyncImage(
                    model = state.photo,
                    contentDescription = "Foto escolhida",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                )
                Text(
                    if (state.source == "CAMERA") "📷 Tirada agora (ao vivo)" else "🖼️ Da galeria (dados guardados)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (viewModel.hasCamera && viewModel.hasAccelerometer) {
                val tilt by viewModel.tilt.collectAsStateWithLifecycle()
                BubbleLevel(tilt)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (viewModel.hasCamera) {      // sem câmara (ex.: tablet antigo) o botão some
                    FilledTonalButton(onClick = {
                        val uri = viewModel.prepareCamera()
                        cameraUri = uri.toString()
                        takePicture.launch(uri)
                    }) {
                        Icon(Icons.Outlined.PhotoCamera, null); Spacer(Modifier.width(6.dp)); Text("Tirar foto")
                    }
                }
                OutlinedButton(onClick = {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Outlined.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text("Galeria")
                }
            }

            // ---------- 2. texto e categoria ----------
            OutlinedTextField(
                value = state.title, onValueChange = viewModel::onTitleChange,
                label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.description, onValueChange = viewModel::onDescriptionChange,
                label = { Text("Descrição (opcional)") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
            Text("Categoria", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.categories.forEach { category ->
                    FilterChip(
                        selected = state.category == category,
                        onClick = { viewModel.onCategoryChange(category) },
                        label = { Text(category) },
                    )
                }
            }

            // ---------- 3. localização (GPS) ----------
            when {
                state.locating -> Text("📍 A obter localização...")
                state.latitude != null -> Text(
                    "📍 Local: ${"%.5f".format(state.latitude)}, ${"%.5f".format(state.longitude)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                else -> {
                    Text(
                        "Queres juntar o local onde estás? Usamos o GPS só agora, uma vez.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = {
                        askLocation.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                        )
                    }) {
                        Icon(Icons.Outlined.MyLocation, null); Spacer(Modifier.width(6.dp)); Text("Adicionar localização")
                    }
                }
            }
            state.locationMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            // ---------- 4. publicar ----------
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!network.online) {
                Text(
                    "Sem ligação: podes preparar tudo, mas só dá para publicar quando a Internet voltar.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = viewModel::publish,
                enabled = network.online && !state.publishing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.publishing) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Publicar")
            }
        }
    }
}

/** Nível de bolha: a bolinha mexe-se com a inclinação e fica verde quando está direito. */
@Composable
private fun BubbleLevel(tilt: Float) {
    val straight = abs(tilt) < 3f
    val clamped = tilt.coerceIn(-30f, 30f)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.width(200.dp).height(24.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.offset(x = (clamped / 30f * 88f).dp).size(20.dp)
                    .background(if (straight) Color(0xFF2E9E6A) else Color(0xFFD9603B), CircleShape),
            )
        }
        Text(
            if (straight) "Nível: ${"%.0f".format(tilt)}° — direitinho ✓" else "Nível: ${"%.0f".format(tilt)}°",
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
