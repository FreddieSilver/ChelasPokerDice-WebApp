package chepd.repositoryJdbi

import chepd.repository.LobbyRepository
import org.jdbi.v3.core.Handle

abstract class RepositoryLobbyJdbi(
    private val handle: Handle
):LobbyRepository {

    //TODO
}