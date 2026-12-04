package com.example.tasklink.data.repository

import com.example.tasklink.util.AppRole
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

data class AdminAccount(
    val uid: String,
    val role: AppRole,
    val active: Boolean,
    val displayName: String? = null
) {
    val label: String
        get() = displayName?.takeIf { it.isNotBlank() } ?: uid
}

data class AdminAccountsPage(
    val accounts: List<AdminAccount>,
    val page: Int,
    val totalElements: Long,
    val totalPages: Int
)

data class AdminAccountResponse(
    val uid: String? = null,
    val rol: String? = null,
    val active: Boolean? = null,
    val displayName: String? = null
)

data class AdminAccountsPageResponse(
    val content: List<AdminAccountResponse>? = null,
    val page: Int? = null,
    val size: Int? = null,
    val totalElements: Long? = null,
    val totalPages: Int? = null
)

interface AdminAccountsApi {

    @GET("admin/accounts")
    suspend fun accounts(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Response<AdminAccountsPageResponse>
}

interface AdminAccountsRepository {

    suspend fun loadPage(page: Int): AdminAccountsPage
}

class AdminAccountsException(
    message: String
) : Exception(message)

class RetrofitAdminAccountsRepository(
    private val api: AdminAccountsApi
) : AdminAccountsRepository {

    override suspend fun loadPage(page: Int): AdminAccountsPage {
        val response = api.accounts(
            page = page,
            size = 20
        )

        if (!response.isSuccessful) {
            val message = when (response.code()) {
                401 ->
                    "La sesión no pudo validarse. Vuelve a iniciar sesión."

                403 ->
                    "Tu cuenta no tiene permiso para consultar usuarios."

                else ->
                    "No se pudo consultar la lista de usuarios."
            }

            throw AdminAccountsException(message)
        }

        val body = response.body() ?: invalidResponse()
        val content = body.content ?: invalidResponse()
        val pageNumber = body.page ?: invalidResponse()
        val totalElements = body.totalElements ?: invalidResponse()
        val totalPages = body.totalPages ?: invalidResponse()

        if (
            pageNumber != page ||
            totalElements < 0 ||
            totalPages < 0
        ) {
            invalidResponse()
        }

        val accounts = content.map { account ->
            val uid = account.uid
                ?.takeIf { it.isNotBlank() }
                ?: invalidResponse()

            val role = AppRole.fromValue(account.rol)
                ?: invalidResponse()

            val active = account.active ?: invalidResponse()

            AdminAccount(
                uid = uid,
                role = role,
                active = active,
                displayName = account.displayName
            )
        }

        if (accounts.map { it.uid }.distinct().size != accounts.size) {
            invalidResponse()
        }

        return AdminAccountsPage(
            accounts = accounts,
            page = pageNumber,
            totalElements = totalElements,
            totalPages = totalPages
        )
    }

    private fun invalidResponse(): Nothing {
        throw AdminAccountsException(
            "El servidor devolvió una lista de usuarios no válida."
        )
    }

    internal suspend fun AdminAccountsRepository.loadActiveAccountsByRole(
        role: AppRole
    ): List<AdminAccount> {
        val accounts = mutableListOf<AdminAccount>()
        var page = 0

        while (true) {
            val result = loadPage(page)
            accounts.addAll(result.accounts.filter { it.role == role && it.active })

            if (page + 1 >= result.totalPages) {
                return accounts.distinctBy { it.uid }
            }

            page++
        }
    }
}
