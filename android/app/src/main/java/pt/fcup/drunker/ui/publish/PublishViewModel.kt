package pt.fcup.drunker.ui.publish

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.fcup.drunker.data.repository.Categories
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.NewPublication
import pt.fcup.drunker.device.ConnectivityObserver
import pt.fcup.drunker.device.DeviceInfo
import pt.fcup.drunker.device.LocationProvider
import pt.fcup.drunker.device.NetStatus
import pt.fcup.drunker.device.PhotoTools
import pt.fcup.drunker.device.TiltSensor

data class PublishUiState(
    val photo: Uri? = null,
    val source: String? = null,          // "CAMERA" ou "GALLERY"
    val tiltAtCapture: Float? = null,    // inclinação quando se carregou em "Tirar foto"
    val title: String = "",
    val description: String = "",
    val category: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locating: Boolean = false,
    val locationMessage: String? = null,
    val publishing: Boolean = false,
    val error: String? = null,
    val publishedId: Int? = null,        // ≠ null → publicado! O ecrã abre o detalhe.
)

/** As regras antes de publicar. null = pode publicar. */
fun validatePublication(state: PublishUiState): String? = when {
    state.photo == null -> "Escolhe ou tira uma foto."
    state.title.isBlank() -> "Dá um título à publicação."
    state.title.length > 80 -> "O título pode ter no máximo 80 caracteres."
    state.category == null -> "Escolhe uma categoria."
    else -> null
}

class PublishViewModel(
    private val contents: ContentRepository,
    private val location: LocationProvider,
    private val tiltSensor: TiltSensor,
    private val photoTools: PhotoTools,
    private val deviceInfo: DeviceInfo,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val _state = MutableStateFlow(PublishUiState())
    val state: StateFlow<PublishUiState> = _state.asStateFlow()

    val network: StateFlow<NetStatus> = connectivity.status
    val categories: List<String> = Categories.DEFAULT
    val hasCamera: Boolean = deviceInfo.hasCamera
    val hasAccelerometer: Boolean = tiltSensor.isAvailable

    /** Inclinação ao vivo. O sensor só liga enquanto o ecrã está visível (e 5 s depois). */
    val tilt: StateFlow<Float> = tiltSensor.tiltDegrees()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    private var tiltWhenCameraOpened: Float? = null

    fun hasLocationPermission() = location.hasPermission()

    /** Chamado ao tocar em "Tirar foto": guarda a inclinação e cria o ficheiro para a câmara. */
    fun prepareCamera(): Uri {
        tiltWhenCameraOpened = if (hasAccelerometer) tilt.value else null
        return photoTools.newCameraUri()
    }

    fun onPhotoTaken(uri: Uri) =
        _state.update { it.copy(photo = uri, source = "CAMERA", tiltAtCapture = tiltWhenCameraOpened) }

    fun onPhotoPicked(uri: Uri) =
        _state.update { it.copy(photo = uri, source = "GALLERY", tiltAtCapture = null) }

    fun onTitleChange(text: String) = _state.update { it.copy(title = text) }
    fun onDescriptionChange(text: String) = _state.update { it.copy(description = text) }
    fun onCategoryChange(category: String) = _state.update { it.copy(category = category) }

    fun fetchLocation() {
        viewModelScope.launch {
            _state.update { it.copy(locating = true, locationMessage = null) }
            val here = location.currentLocation()
            _state.update {
                if (here == null) {
                    it.copy(locating = false, locationMessage = "Não foi possível obter a localização (GPS desligado?).")
                } else {
                    it.copy(locating = false, latitude = here.latitude, longitude = here.longitude)
                }
            }
        }
    }

    fun locationDenied() = _state.update {
        it.copy(locationMessage = "Sem permissão de localização: a publicação vai sem local (e não faz mal).")
    }

    fun publish() {
        val current = _state.value
        val problem = validatePublication(current)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        val photo = current.photo ?: return
        viewModelScope.launch {
            _state.update { it.copy(publishing = true, error = null) }
            val spec = deviceInfo.uploadSpec(metered = network.value.metered)
            val bytes = withContext(Dispatchers.IO) { photoTools.prepareForUpload(photo, spec) }
            if (bytes == null) {
                _state.update { it.copy(publishing = false, error = "Não consegui ler a foto. Tenta outra.") }
                return@launch
            }
            val publication = NewPublication(
                title = current.title.trim(),
                description = current.description.trim(),
                category = current.category ?: "Outro",
                source = current.source ?: "GALLERY",
                imageBytes = bytes,
                latitude = current.latitude,
                longitude = current.longitude,
                tilt = current.tiltAtCapture?.toDouble(),
            )
            contents.publish(publication)
                .onSuccess { created -> _state.update { it.copy(publishing = false, publishedId = created.id) } }
                .onFailure { e -> _state.update { it.copy(publishing = false, error = e.message) } }
        }
    }
}
