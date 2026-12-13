package pt.fcup.drunker.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pt.fcup.drunker.AppContainer
import pt.fcup.drunker.DrunkerApp
import pt.fcup.drunker.ui.auth.AuthViewModel
import pt.fcup.drunker.ui.detail.DetailViewModel
import pt.fcup.drunker.ui.explore.ExploreViewModel
import pt.fcup.drunker.ui.home.HomeViewModel
import pt.fcup.drunker.ui.lists.ListDetailViewModel
import pt.fcup.drunker.ui.lists.ListsViewModel
import pt.fcup.drunker.ui.messages.ChatViewModel
import pt.fcup.drunker.ui.messages.ConversationsViewModel
import pt.fcup.drunker.ui.notifications.NotificationsViewModel
import pt.fcup.drunker.ui.people.PeopleViewModel
import pt.fcup.drunker.ui.profile.EditProfileViewModel
import pt.fcup.drunker.ui.profile.ProfileViewModel
import pt.fcup.drunker.ui.publish.PublishViewModel
import pt.fcup.drunker.ui.stats.StatsViewModel

/**
 * A "fábrica" de ViewModels: diz, para cada ViewModel, como construí-lo
 * (que repositórios e ferramentas do AppContainer lhe entregar).
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { AuthViewModel(container().userRepository) }
        initializer {
            val c = container()
            HomeViewModel(c.contentRepository, c.userRepository, c.socialRepository, c.notificationRepository, c.session)
        }
        initializer { ExploreViewModel(container().contentRepository, container().userRepository) }
        initializer {
            val c = container()
            DetailViewModel(
                createSavedStateHandle(), c.contentRepository, c.socialRepository,
                c.userRepository, c.session, c.connectivity,
            )
        }
        initializer {
            val c = container()
            PublishViewModel(c.contentRepository, c.locationProvider, c.tiltSensor, c.photoTools, c.deviceInfo, c.connectivity)
        }
        initializer {
            val c = container()
            ProfileViewModel(createSavedStateHandle(), c.userRepository, c.contentRepository, c.socialRepository, c.session)
        }
        initializer { EditProfileViewModel(container().userRepository) }
        initializer { StatsViewModel(container().contentRepository) }
        initializer { ListsViewModel(container().socialRepository) }
        initializer { ListDetailViewModel(createSavedStateHandle(), container().socialRepository) }
        initializer { ConversationsViewModel(container().socialRepository) }
        initializer { ChatViewModel(createSavedStateHandle(), container().socialRepository, container().session) }
        initializer { NotificationsViewModel(container().notificationRepository) }
        initializer { PeopleViewModel(createSavedStateHandle(), container().socialRepository) }
    }
}

/** Vai buscar o AppContainer à Application (as CreationExtras trazem-na). */
private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as DrunkerApp).container
